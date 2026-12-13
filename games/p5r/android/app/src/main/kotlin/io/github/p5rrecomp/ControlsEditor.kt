package io.github.p5rrecomp

import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.io.File
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pure codec and layout model for NX_TOUCH_LAYOUT so every control's (x, y, radius)
 * can be freely adjusted, serialized, and validated against runtime/src/touch_layout.cpp.
 */
object TouchLayoutCodec {
    val NAMES = arrayOf(
        "A", "B", "X", "Y", "R", "ZR", "L", "ZL", "MINUS", "PLUS",
        "UP", "DOWN", "LEFT", "RIGHT", "STICK", "L3", "R3"
    )
    val LABELS = arrayOf(
        "A", "B", "X", "Y", "R", "ZR", "L", "ZL", "−", "+",
        "▲", "▼", "◀", "▶", "", "L3", "R3"
    )
    val DEFAULTS = arrayOf(
        floatArrayOf(0.940f, 0.66f, 0.068f), floatArrayOf(0.875f, 0.80f, 0.068f),
        floatArrayOf(0.875f, 0.52f, 0.068f), floatArrayOf(0.810f, 0.66f, 0.068f),
        floatArrayOf(0.945f, 0.08f, 0.052f), floatArrayOf(0.945f, 0.24f, 0.052f),
        floatArrayOf(0.055f, 0.08f, 0.052f), floatArrayOf(0.055f, 0.24f, 0.052f),
        floatArrayOf(0.445f, 0.90f, 0.045f), floatArrayOf(0.555f, 0.90f, 0.045f),
        floatArrayOf(0.135f, 0.31f, 0.048f), floatArrayOf(0.135f, 0.49f, 0.048f),
        floatArrayOf(0.085f, 0.40f, 0.048f), floatArrayOf(0.185f, 0.40f, 0.048f),
        floatArrayOf(0.150f, 0.76f, 0.120f),
        floatArrayOf(0.340f, 0.90f, 0.046f), floatArrayOf(0.660f, 0.90f, 0.046f)
    )
    // Optional cluster IDs used ONLY when the user toggles "Link D-pad / ABXY" on.
    val CLUSTER = intArrayOf(0, 0, 0, 0, 1, 2, 3, 4, 5, 6, 7, 7, 7, 7, 8, 9, 10)
    const val STICK = 14
    const val MIN_RADIUS = 0.025f
    const val MAX_VISUAL_RADIUS = 0.220f

    fun maxRadiusFor(index: Int, sizeScale: Float): Float {
        val scale = if (index == STICK) 1f else sizeScale.coerceIn(0.5f, 1.6f)
        return (MAX_VISUAL_RADIUS / scale).coerceIn(MIN_RADIUS + 0.01f, 0.28f)
    }

    fun sizePercent(index: Int, radius: Float): Int {
        if (index !in DEFAULTS.indices) return 100
        return ((radius / DEFAULTS[index][2]) * 100f).roundToInt()
    }

    fun defaults(mirrored: Boolean = false): Array<FloatArray> {
        val out = Array(NAMES.size) { DEFAULTS[it].clone() }
        if (mirrored) out[STICK][0] = 1f - out[STICK][0]
        return out
    }

    fun copyOf(src: Array<FloatArray>): Array<FloatArray> =
        Array(src.size) { src[it].clone() }

    fun parse(layout: String?, target: Array<FloatArray>) {
        if (layout == null) return
        for (item in layout.split(";")) {
            val colon = item.indexOf(':')
            if (colon < 0) continue
            val v = item.substring(colon + 1).split(",")
            if (v.size != 3) continue
            val idx = NAMES.indexOf(item.substring(0, colon))
            if (idx >= 0) {
                try {
                    val x = v[0].toFloat().coerceIn(0f, 1f)
                    val y = v[1].toFloat().coerceIn(0f, 1f)
                    val r = v[2].toFloat().coerceIn(MIN_RADIUS, 0.28f)
                    target[idx] = floatArrayOf(x, y, r)
                } catch (_: NumberFormatException) {
                }
            }
        }
    }

    fun serialize(pos: Array<FloatArray>): String = NAMES.indices.joinToString(";") { i ->
        String.format(
            Locale.US,
            "%s:%.4f,%.4f,%.4f",
            NAMES[i],
            pos[i][0].coerceIn(0f, 1f),
            pos[i][1].coerceIn(0f, 1f),
            pos[i][2].coerceIn(MIN_RADIUS, 0.28f)
        )
    }

    fun indicesToMove(index: Int, linkClusters: Boolean): List<Int> {
        if (index !in NAMES.indices) return emptyList()
        if (!linkClusters) return listOf(index)
        val c = CLUSTER[index]
        return NAMES.indices.filter { CLUSTER[it] == c }
    }

    /**
     * Hit-tests touch controls, prioritizing the currently selected control first so
     * overlapping controls can be easily separated.
     */
    fun hitControl(
        xPx: Float,
        yPx: Float,
        w: Float,
        h: Float,
        pos: Array<FloatArray>,
        sizeScale: Float,
        preferredIndex: Int
    ): Int {
        if (w <= 0f || h <= 0f) return -1
        fun normDist(i: Int): Float {
            val r = maxOf(1f, pos[i][2] * (if (i == STICK) 1f else sizeScale) * h)
            return hypot((xPx - pos[i][0] * w).toDouble(), (yPx - pos[i][1] * h).toDouble()).toFloat() / r
        }
        if (preferredIndex in NAMES.indices && normDist(preferredIndex) < 1.25f) {
            return preferredIndex
        }
        var bestIdx = -1
        var bestDist = Float.MAX_VALUE
        for (i in NAMES.indices) {
            val d = normDist(i)
            if (d < 1.35f && d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        return bestIdx
    }
}

/**
 * Full-screen Material 3 Expressive virtual gamepad editor for NX_TOUCH_LAYOUT in config.txt.
 * Uses a unified zero-slop gesture loop for 1:1 free positioning, per-button relative % sizing,
 * undo history, unsaved-change protection, and a dockable (top/bottom) collapsible toolbar.
 */
class ControlsEditor : ComponentActivity() {
    companion object {
        private const val MAX_UNDO = 30
        private const val STATE_LAYOUT = "layout"
        private const val STATE_INITIAL = "initial"
        private const val STATE_SELECTED = "selected"
        private const val STATE_LINK = "link"
        private const val STATE_BOTTOM = "toolbar_bottom"
    }

    private var pos = TouchLayoutCodec.defaults(false)
    private var initialSerialized = ""
    private var mirrored = false
    private var sizeScale = 1f
    private val undoStack = ArrayDeque<Array<FloatArray>>()
    private var pendingResizeSnapshot: Array<FloatArray>? = null

    private var themeMode by mutableStateOf(AppThemeMode.DARK)
    private var canvasSize by mutableStateOf(IntSize.Zero)
    private var selectedIndex by mutableIntStateOf(-1)
    private var dragging by mutableStateOf(false)
    private var linkClusters by mutableStateOf(false)
    private var toolbarExpanded by mutableStateOf(true)
    private var toolbarBottom by mutableStateOf(false)
    private var canUndo by mutableStateOf(false)
    private var dirty by mutableStateOf(false)
    private var overlapState by mutableIntStateOf(0)
    private var saving by mutableStateOf(false)
    private var showDiscardDialog by mutableStateOf(false)
    private var saveError by mutableStateOf<String?>(null)

    // Scoped invalidation counters: canvasTick redraws Canvas only; infoTick updates selected readout.
    private var canvasTick by mutableIntStateOf(0)
    private var infoTick by mutableIntStateOf(0)

    private fun t(es: String, en: String): String = Lang.t(es, en)
    private fun configFile(): File = File(Launcher.dataDir(), "config.txt")

    private fun displayLabel(i: Int): String =
        if (i == TouchLayoutCodec.STICK) t("Palanca", "Stick") else TouchLayoutCodec.NAMES[i]

    private fun radiusPx(i: Int, height: Float): Float =
        pos[i][2] * (if (i == TouchLayoutCodec.STICK) 1f else sizeScale) * height

    private fun touches(i: Int, w: Float, h: Float): Boolean {
        if (w <= 0f || h <= 0f) return false
        for (j in TouchLayoutCodec.NAMES.indices) {
            if (j == i) continue
            if (linkClusters && TouchLayoutCodec.CLUSTER[j] == TouchLayoutCodec.CLUSTER[i]) continue
            val dist = hypot(
                ((pos[i][0] - pos[j][0]) * w).toDouble(),
                ((pos[i][1] - pos[j][1]) * h).toDouble()
            )
            if (dist < radiusPx(i, h) + radiusPx(j, h)) return true
        }
        return false
    }

    private fun recomputeStatus() {
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        overlapState = if (w > 0f && h > 0f) TouchLayoutCodec.NAMES.indices.count { touches(it, w, h) } else 0
        dirty = TouchLayoutCodec.serialize(pos) != initialSerialized
    }

    private fun pushUndoSnapshot(snapshot: Array<FloatArray>) {
        if (undoStack.size >= MAX_UNDO) undoStack.removeFirst()
        undoStack.addLast(snapshot)
        canUndo = undoStack.isNotEmpty()
    }

    private fun undo() {
        if (undoStack.isEmpty()) return
        pos = undoStack.removeLast()
        canUndo = undoStack.isNotEmpty()
        recomputeStatus()
        canvasTick++
        infoTick++
    }

    private fun activeTargets(index: Int): List<Int> =
        TouchLayoutCodec.indicesToMove(index, linkClusters)

    private fun moveSelection(targetIndex: Int, dx: Float, dy: Float, updateStatusNow: Boolean = true) {
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        if (w <= 0f || h <= 0f || targetIndex !in TouchLayoutCodec.NAMES.indices) return
        val targets = activeTargets(targetIndex)
        var cdx = dx
        var cdy = dy
        for (i in targets) {
            val rx = (radiusPx(i, h) / w).coerceAtMost(0.49f)
            val ry = (radiusPx(i, h) / h).coerceAtMost(0.49f)
            cdx = cdx.coerceIn(rx - pos[i][0], 1f - rx - pos[i][0])
            cdy = cdy.coerceIn(ry - pos[i][1], 1f - ry - pos[i][1])
        }
        for (i in targets) {
            pos[i][0] = (pos[i][0] + cdx).coerceIn(0f, 1f)
            pos[i][1] = (pos[i][1] + cdy).coerceIn(0f, 1f)
        }
        canvasTick++
        if (updateStatusNow) {
            recomputeStatus()
            infoTick++
        }
    }

    private fun setSelectionRadius(targetIndex: Int, newRadius: Float, recordImmediateUndo: Boolean = false) {
        if (targetIndex !in TouchLayoutCodec.NAMES.indices) return
        if (recordImmediateUndo) {
            pushUndoSnapshot(TouchLayoutCodec.copyOf(pos))
        } else if (pendingResizeSnapshot == null) {
            pendingResizeSnapshot = TouchLayoutCodec.copyOf(pos)
        }
        val targets = activeTargets(targetIndex)
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        for (i in targets) {
            val maxR = TouchLayoutCodec.maxRadiusFor(i, sizeScale)
            pos[i][2] = newRadius.coerceIn(TouchLayoutCodec.MIN_RADIUS, maxR)
            if (w > 0f && h > 0f) {
                val rx = (radiusPx(i, h) / w).coerceAtMost(0.49f)
                val ry = (radiusPx(i, h) / h).coerceAtMost(0.49f)
                pos[i][0] = pos[i][0].coerceIn(rx, 1f - rx)
                pos[i][1] = pos[i][1].coerceIn(ry, 1f - ry)
            }
        }
        recomputeStatus()
        canvasTick++
        infoTick++
    }

    private fun commitPendingResizeUndo() {
        val snap = pendingResizeSnapshot ?: return
        pendingResizeSnapshot = null
        if (TouchLayoutCodec.serialize(snap) != TouchLayoutCodec.serialize(pos)) {
            pushUndoSnapshot(snap)
        }
    }

    private fun resetAll() {
        val snap = TouchLayoutCodec.copyOf(pos)
        pos = TouchLayoutCodec.defaults(mirrored)
        if (TouchLayoutCodec.serialize(snap) != TouchLayoutCodec.serialize(pos)) {
            pushUndoSnapshot(snap)
        }
        recomputeStatus()
        canvasTick++
        infoTick++
    }

    private fun resetSelected() {
        if (selectedIndex !in TouchLayoutCodec.NAMES.indices) return
        val snap = TouchLayoutCodec.copyOf(pos)
        val defs = TouchLayoutCodec.defaults(mirrored)
        for (i in activeTargets(selectedIndex)) {
            pos[i] = defs[i].clone()
        }
        if (TouchLayoutCodec.serialize(snap) != TouchLayoutCodec.serialize(pos)) {
            pushUndoSnapshot(snap)
        }
        recomputeStatus()
        canvasTick++
        infoTick++
    }

    private fun requestClose() {
        if (dirty) showDiscardDialog = true else finish()
    }

    private fun saveAsync() {
        if (saving) return
        saving = true
        val payload = TouchLayoutCodec.serialize(pos)
        val cfgFile = configFile()
        Thread {
            val cur = Launcher.readConfig(cfgFile)
            cur["NX_TOUCH_LAYOUT"] = payload
            val ok = Launcher.writeConfig(cfgFile, cur)
            runOnUiThread {
                saving = false
                if (ok) {
                    setResult(RESULT_OK)
                    finish()
                } else {
                    saveError = t("No se pudo guardar config.txt", "Could not write config.txt")
                }
            }
        }.start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_LAYOUT, TouchLayoutCodec.serialize(pos))
        outState.putString(STATE_INITIAL, initialSerialized)
        outState.putInt(STATE_SELECTED, selectedIndex)
        outState.putBoolean(STATE_LINK, linkClusters)
        outState.putBoolean(STATE_BOTTOM, toolbarBottom)
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        themeMode = AppThemeMode.load(this)
        val cfg = Launcher.readConfig(configFile())
        sizeScale = (cfg["NX_TOUCH_SIZE"]?.toIntOrNull()?.coerceIn(50, 160) ?: 100) / 100f
        mirrored = cfg["NX_TOUCH_MIRROR"] == "1"

        pos = TouchLayoutCodec.defaults(mirrored)
        TouchLayoutCodec.parse(cfg["NX_TOUCH_LAYOUT"], pos)
        initialSerialized = TouchLayoutCodec.serialize(pos)

        if (savedInstanceState != null) {
            savedInstanceState.getString(STATE_INITIAL)?.let { initialSerialized = it }
            TouchLayoutCodec.parse(savedInstanceState.getString(STATE_LAYOUT), pos)
            selectedIndex = savedInstanceState.getInt(STATE_SELECTED, -1)
            linkClusters = savedInstanceState.getBoolean(STATE_LINK, false)
            toolbarBottom = savedInstanceState.getBoolean(STATE_BOTTOM, false)
            dirty = TouchLayoutCodec.serialize(pos) != initialSerialized
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }

        setContent {
            val useDark = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            SideEffect {
                val ctrl = WindowCompat.getInsetsController(window, window.decorView)
                ctrl.isAppearanceLightStatusBars = !useDark
                ctrl.isAppearanceLightNavigationBars = !useDark
            }
            P5rMd3eTheme(themeMode = themeMode) {
                BackHandler(enabled = dirty) { showDiscardDialog = true }

                val colorScheme = MaterialTheme.colorScheme
                val ext = LocalP5rColors.current
                val canvasDesc = t("Lienzo de disposición de controles táctiles", "Touch controls layout canvas")

                Surface(color = colorScheme.surface, modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ControlsCanvas(
                            labelPaint = labelPaint,
                            canvasDesc = canvasDesc,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Dockable (Top by default, clear of bottom MINUS/PLUS/L3/R3), auto-ghosted while dragging.
                        Box(
                            modifier = Modifier
                                .align(if (toolbarBottom) Alignment.BottomCenter else Alignment.TopCenter)
                                .safeDrawingPadding()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .alpha(if (dragging) 0.14f else 1f)
                        ) {
                            if (!toolbarExpanded) {
                                FilledTonalButton(
                                    onClick = { toolbarExpanded = true },
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text(t("Mostrar barra", "Show toolbar"))
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = colorScheme.surfaceContainer.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .widthIn(max = 700.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        @Suppress("UNUSED_VARIABLE")
                                        val readTick = infoTick
                                        val sel = selectedIndex
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            val headerText = if (sel in TouchLayoutCodec.NAMES.indices) {
                                                val xp = (pos[sel][0] * 100f).roundToInt()
                                                val yp = (pos[sel][1] * 100f).roundToInt()
                                                val sp = TouchLayoutCodec.sizePercent(sel, pos[sel][2])
                                                "${Lang.f("Seleccionado: %s", "Selected: %s", displayLabel(sel))}  ($xp%, $yp% · $sp%)"
                                            } else {
                                                t(
                                                    "Toca y arrastra cualquier control libremente. Usa el deslizador para cambiar tamaño.",
                                                    "Tap and drag any control freely. Drag slider to resize selected control."
                                                )
                                            }
                                            Text(
                                                text = headerText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colorScheme.onSurface,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .semantics { liveRegion = LiveRegionMode.Polite }
                                            )
                                            if (overlapState > 0) {
                                                StatusPill(
                                                    text = Lang.f("Superpuestos: %d", "Overlapping controls: %d", overlapState),
                                                    tone = StatusTone.WARNING,
                                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                                                )
                                            }
                                        }

                                        if (sel in TouchLayoutCodec.NAMES.indices) {
                                            Spacer(Modifier.height(6.dp))
                                            val maxR = TouchLayoutCodec.maxRadiusFor(sel, sizeScale)
                                            val curR = pos[sel][2].coerceIn(TouchLayoutCodec.MIN_RADIUS, maxR)
                                            val sliderState = remember(sel, maxR) {
                                                SliderState(curR, 0, TouchLayoutCodec.MIN_RADIUS..maxR)
                                            }
                                            LaunchedEffect(curR) {
                                                if (kotlin.math.abs(sliderState.value - curR) > 0.0005f) {
                                                    sliderState.value = curR
                                                }
                                            }
                                            val resizeDesc = Lang.f("Cambiar tamaño de %s", "Resize %s", displayLabel(sel))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = t("Tamaño", "Size"),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = colorScheme.onSurfaceVariant
                                                )
                                                Slider(
                                                    state = sliderState,
                                                    onValueChange = { v ->
                                                        sliderState.value = v
                                                        setSelectionRadius(sel, v, recordImmediateUndo = false)
                                                    },
                                                    onValueChangeFinished = { commitPendingResizeUndo() },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .semantics { contentDescription = resizeDesc }
                                                )
                                                Text(
                                                    text = "${TouchLayoutCodec.sizePercent(sel, curR)}%",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colorScheme.primary
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(8.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            FilterChip(
                                                selected = linkClusters,
                                                onClick = {
                                                    linkClusters = !linkClusters
                                                    recomputeStatus()
                                                    canvasTick++
                                                },
                                                label = {
                                                    Text(
                                                        if (linkClusters) {
                                                            t("Agrupar cruceta / ABXY", "Link D-pad / ABXY")
                                                        } else {
                                                            t("Movimiento libre", "Free move")
                                                        }
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (linkClusters) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                            OutlinedButton(
                                                onClick = { toolbarBottom = !toolbarBottom },
                                                shapes = ButtonDefaults.shapes(),
                                                border = BorderStroke(1.dp, colorScheme.outline),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SwapVert,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.size(6.dp))
                                                Text(t("Mover barra", "Move bar"))
                                            }
                                            OutlinedButton(
                                                onClick = { toolbarExpanded = false },
                                                shapes = ButtonDefaults.shapes(),
                                                border = BorderStroke(1.dp, colorScheme.outline),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VisibilityOff,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.size(6.dp))
                                                Text(t("Ocultar", "Hide bar"))
                                            }
                                            OutlinedButton(
                                                onClick = { undo() },
                                                enabled = canUndo,
                                                shapes = ButtonDefaults.shapes(),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (canUndo) colorScheme.outline else colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.size(6.dp))
                                                Text(t("Deshacer", "Undo"))
                                            }
                                            if (sel in TouchLayoutCodec.NAMES.indices) {
                                                OutlinedButton(
                                                    onClick = { resetSelected() },
                                                    shapes = ButtonDefaults.shapes(),
                                                    border = BorderStroke(1.dp, colorScheme.outline),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text(t("Restablecer botón", "Reset button"))
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { resetAll() },
                                                shapes = ButtonDefaults.shapes(),
                                                border = BorderStroke(1.dp, colorScheme.outline),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text(t("Restablecer", "Reset"))
                                            }
                                            FilledTonalButton(
                                                onClick = { requestClose() },
                                                shapes = ButtonDefaults.shapes(),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text(t("Cancelar", "Cancel"))
                                            }
                                            ExpressivePrimaryButton(
                                                text = if (saving) t("Guardando…", "Saving…") else t("Guardar", "Save"),
                                                enabled = !saving,
                                                compact = true,
                                                onClick = { saveAsync() }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showDiscardDialog) {
                            AlertDialog(
                                onDismissRequest = { showDiscardDialog = false },
                                containerColor = colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(28.dp),
                                title = {
                                    Text(
                                        t("¿Descartar cambios sin guardar?", "Discard unsaved changes?"),
                                        modifier = Modifier.semantics { heading() }
                                    )
                                },
                                text = {
                                    Text(
                                        t(
                                            "Tus cambios en la posición de los controles todavía no se han guardado.",
                                            "Your control layout changes have not been saved yet."
                                        ),
                                        color = colorScheme.onSurfaceVariant
                                    )
                                },
                                confirmButton = {
                                    ExpressivePrimaryButton(
                                        text = t("Descartar", "Discard"),
                                        compact = true,
                                        onClick = {
                                            showDiscardDialog = false
                                            finish()
                                        }
                                    )
                                },
                                dismissButton = {
                                    OutlinedButton(
                                        onClick = { showDiscardDialog = false },
                                        shapes = ButtonDefaults.shapes(),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(t("Seguir editando", "Keep editing"))
                                    }
                                }
                            )
                        }

                        saveError?.let { err ->
                            AlertDialog(
                                onDismissRequest = { saveError = null },
                                containerColor = colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(28.dp),
                                title = {
                                    Text(
                                        t("Error", "Error"),
                                        modifier = Modifier.semantics { heading() }
                                    )
                                },
                                text = { Text(err, color = colorScheme.onSurfaceVariant) },
                                confirmButton = {
                                    FilledTonalButton(
                                        onClick = { saveError = null },
                                        shapes = ButtonDefaults.shapes(),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(t("Aceptar", "OK"))
                                    }
                                }
                            )
                        }

                        if (saving) {
                            BusyDialog(t("Guardando…", "Saving…"))
                        }
                    }
                }
            }
        }
        hideSystemBars()
    }

    @Composable
    private fun ControlsCanvas(
        labelPaint: Paint,
        canvasDesc: String,
        modifier: Modifier = Modifier
    ) {
        val colorScheme = MaterialTheme.colorScheme
        val ext = LocalP5rColors.current
        val stickText = t("Palanca", "Stick")

        Canvas(
            modifier = modifier
                .semantics { contentDescription = canvasDesc }
                .onSizeChanged {
                    canvasSize = it
                    recomputeStatus()
                    canvasTick++
                }
                .pointerInput(Unit) {
                    // Unified zero-slop gesture loop: instant 1:1 tracking on touch-down with zero jump/snap.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val hit = TouchLayoutCodec.hitControl(
                            down.position.x,
                            down.position.y,
                            w,
                            h,
                            pos,
                            sizeScale,
                            selectedIndex
                        )
                        if (hit < 0) {
                            if (selectedIndex != -1) {
                                selectedIndex = -1
                                canvasTick++
                                infoTick++
                            }
                            return@awaitEachGesture
                        }

                        selectedIndex = hit
                        val startSnapshot = TouchLayoutCodec.copyOf(pos)
                        var lastPos = down.position
                        var moved = false
                        dragging = true
                        down.consume()
                        canvasTick++
                        infoTick++

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                if (change.positionChanged()) {
                                    val delta = change.position - lastPos
                                    lastPos = change.position
                                    change.consume()
                                    if (w > 0f && h > 0f) {
                                        moved = true
                                        moveSelection(hit, delta.x / w, delta.y / h, updateStatusNow = false)
                                    }
                                }
                            }
                        } finally {
                            dragging = false
                            if (moved && TouchLayoutCodec.serialize(startSnapshot) != TouchLayoutCodec.serialize(pos)) {
                                pushUndoSnapshot(startSnapshot)
                            }
                            recomputeStatus()
                            canvasTick++
                            infoTick++
                        }
                    }
                }
        ) {
            // Read scoped canvasTick inside draw block so dragging does NOT recompose toolbar UI.
            @Suppress("UNUSED_VARIABLE")
            val tick = canvasTick
            val w = size.width
            val h = size.height
            val dash = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))
            val guideDash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
            val activeList = activeTargets(selectedIndex)
            val activeSet = activeList.toSet()

            // Subtle vertical split guide at x = 0.5 (left-stick / camera half boundary in touch_layout.cpp).
            drawLine(
                color = colorScheme.outlineVariant.copy(alpha = 0.35f),
                start = Offset(w * 0.5f, 0f),
                end = Offset(w * 0.5f, h),
                strokeWidth = 1.dp.toPx(),
                pathEffect = guideDash
            )

            // Purely visual alignment crosshair through the actively dragged control (zero snapping).
            if (dragging && selectedIndex in TouchLayoutCodec.NAMES.indices) {
                val sx = pos[selectedIndex][0] * w
                val sy = pos[selectedIndex][1] * h
                val crossColor = colorScheme.primary.copy(alpha = 0.45f)
                drawLine(crossColor, Offset(sx, 0f), Offset(sx, h), strokeWidth = 1.dp.toPx(), pathEffect = guideDash)
                drawLine(crossColor, Offset(0f, sy), Offset(w, sy), strokeWidth = 1.dp.toPx(), pathEffect = guideDash)
            }

            // Draw unselected controls first, then active/selected controls on top (z-order lift).
            val drawOrder = TouchLayoutCodec.NAMES.indices.filter { it !in activeSet } + activeList
            for (i in drawOrder) {
                val cx = pos[i][0] * w
                val cy = pos[i][1] * h
                val r = radiusPx(i, h)
                val bad = touches(i, w, h)
                val held = i in activeSet

                if (held) {
                    drawCircle(
                        color = colorScheme.primary.copy(alpha = 0.22f),
                        radius = r + 6.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }

                drawCircle(
                    color = when {
                        bad -> colorScheme.primaryContainer
                        held -> colorScheme.secondaryContainer
                        else -> colorScheme.surfaceContainerHighest
                    },
                    radius = r,
                    center = Offset(cx, cy)
                )
                // High-contrast overlap outline: onPrimaryContainer over primaryContainer (>= 7.2:1 dark, 13.2:1 light).
                drawCircle(
                    color = when {
                        bad -> colorScheme.onPrimaryContainer
                        held -> colorScheme.primary
                        else -> colorScheme.outline
                    },
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(
                        width = (if (held) 3.dp else 2.dp).toPx(),
                        pathEffect = if (bad) dash else null
                    )
                )

                labelPaint.color = when {
                    bad -> colorScheme.onPrimaryContainer
                    held -> colorScheme.onSecondaryContainer
                    else -> colorScheme.onSurface
                }.toArgb()
                labelPaint.textSize = if (i == TouchLayoutCodec.STICK) r * 0.34f else r * 0.72f
                val text = if (i == TouchLayoutCodec.STICK) stickText else TouchLayoutCodec.LABELS[i]
                drawContext.canvas.nativeCanvas.drawText(
                    text,
                    cx,
                    cy - (labelPaint.ascent() + labelPaint.descent()) / 2f,
                    labelPaint
                )

                if (bad) {
                    val br = maxOf(9.dp.toPx(), r * 0.28f)
                    val bx = cx + r * 0.72f
                    val by = cy - r * 0.72f
                    drawCircle(color = colorScheme.onPrimaryContainer, radius = br, center = Offset(bx, by))
                    drawCircle(
                        color = colorScheme.surface,
                        radius = br,
                        center = Offset(bx, by),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    labelPaint.color = colorScheme.primaryContainer.toArgb()
                    labelPaint.textSize = br * 1.45f
                    drawContext.canvas.nativeCanvas.drawText(
                        "!",
                        bx,
                        by - (labelPaint.ascent() + labelPaint.descent()) / 2f,
                        labelPaint
                    )
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (selectedIndex >= 0) {
                selectedIndex = -1
                canvasTick++
                infoTick++
            } else {
                requestClose()
            }
            return true
        }
        val total = TouchLayoutCodec.NAMES.size
        when (keyCode) {
            // Gamepad shoulders & bracket keys cycle controls without hijacking Tab focus on toolbar buttons.
            KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_RIGHT_BRACKET -> {
                selectedIndex = (selectedIndex + 1) % total
                canvasTick++
                infoTick++
                return true
            }
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_LEFT_BRACKET -> {
                selectedIndex = if (selectedIndex <= 0) total - 1 else selectedIndex - 1
                canvasTick++
                infoTick++
                return true
            }
        }
        // Only intercept D-pad nudging when the toolbar is collapsed (or Shift is held) so toolbar focus stays reachable.
        if (selectedIndex >= 0 && (!toolbarExpanded || event.isShiftPressed)) {
            val step = if (event.isShiftPressed) 0.025f else 0.008f
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    pushUndoSnapshot(TouchLayoutCodec.copyOf(pos))
                    moveSelection(selectedIndex, -step, 0f)
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    pushUndoSnapshot(TouchLayoutCodec.copyOf(pos))
                    moveSelection(selectedIndex, step, 0f)
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    pushUndoSnapshot(TouchLayoutCodec.copyOf(pos))
                    moveSelection(selectedIndex, 0f, -step)
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    pushUndoSnapshot(TouchLayoutCodec.copyOf(pos))
                    moveSelection(selectedIndex, 0f, step)
                }
                KeyEvent.KEYCODE_PLUS, KeyEvent.KEYCODE_EQUALS ->
                    setSelectionRadius(selectedIndex, pos[selectedIndex][2] + 0.005f, recordImmediateUndo = true)
                KeyEvent.KEYCODE_MINUS ->
                    setSelectionRadius(selectedIndex, pos[selectedIndex][2] - 0.005f, recordImmediateUndo = true)
                else -> return super.onKeyDown(keyCode, event)
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
