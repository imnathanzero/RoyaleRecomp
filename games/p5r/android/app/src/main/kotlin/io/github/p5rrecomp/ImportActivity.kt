package io.github.p5rrecomp

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Prepares the game once in its isolated ":import" process: validates the selected NSP/XCI
 * with prod.keys and translates its Maxwell shaders into Internal storage/Persona 5 Royal/spirv.
 */
class ImportActivity : ComponentActivity() {
    companion object {
        const val EXTRA_URI = "uri"
        const val EXTRA_NAME = "name"
        private val importInFlight = AtomicBoolean(false)
    }

    private val ui = Handler(Looper.getMainLooper())
    private var themeMode by mutableStateOf(AppThemeMode.DARK)
    private var running by mutableStateOf(true)
    private var succeeded by mutableStateOf(false)
    private var failed by mutableStateOf(false)
    private var progressFraction by mutableFloatStateOf(0.02f)
    private var statusText by mutableStateOf("")

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (!running || isFinishing || isDestroyed) return
            val p = Importer.progress()
            val phase = p[0]
            val done = p[1]
            val total = maxOf(1, p[2])
            val share = minOf(done, total).toDouble() / total
            val value = when {
                phase <= 1 -> 20
                phase == 2 -> 50 + (200 * share).toInt()
                phase == 3 -> 250 + (730 * share).toInt()
                else -> 990
            }
            progressFraction = value / 1000f
            when (phase) {
                2 -> statusText = Lang.f(
                    "Extrayendo los shaders del juego (%d de %d)…",
                    "Extracting the game's shaders (%d of %d)…",
                    done,
                    total
                )
                3 -> statusText = Lang.f(
                    "Traduciendo los shaders (%d de %d)…",
                    "Translating the shaders (%d of %d)…",
                    done,
                    total
                )
                4 -> statusText = t("Terminando…", "Finishing…")
            }
            ui.postDelayed(this, 500)
        }
    }

    private fun t(es: String, en: String): String = Lang.t(es, en)

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        themeMode = AppThemeMode.load(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        statusText = t("Abriendo el juego…", "Opening the game…")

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
                val ext = LocalP5rColors.current
                val reducedMotion = rememberReducedMotion()
                BackHandler(enabled = running) { }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 540.dp)
                        ) {
                            Column(modifier = Modifier.padding(24.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = t("Preparando el juego", "Preparing the game"),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .semantics { heading() }
                                    )
                                    StatusPill(
                                        text = when {
                                            succeeded -> t("Listo", "Done")
                                            failed -> t("Error", "Error")
                                            else -> t("Preparando", "Preparing")
                                        },
                                        tone = when {
                                            succeeded -> StatusTone.READY
                                            failed -> StatusTone.WARNING
                                            else -> StatusTone.WORKING
                                        }
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = t(
                                        "Solo hace falta una vez. Deja la app abierta hasta que termine (unos minutos).",
                                        "This is needed only once. Keep the app open until it ends (a few minutes)."
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(22.dp))
                                LinearWavyProgressIndicator(
                                    progress = { progressFraction },
                                    color = if (failed) ext.warnFg else ext.progressAccent,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    amplitude = { if (running && !reducedMotion) 1f else 0f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .semantics { liveRegion = LiveRegionMode.Polite }
                                    )
                                    Text(
                                        text = "${(progressFraction * 100f).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 12.dp)
                                    )
                                }
                                if (!running) {
                                    Spacer(Modifier.height(20.dp))
                                    if (failed) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            OutlinedButton(
                                                onClick = { finish() },
                                                shapes = ButtonDefaults.shapes(),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 52.dp)
                                            ) {
                                                Text(t("Volver", "Back"))
                                            }
                                            ExpressivePrimaryButton(
                                                text = t("Reintentar", "Retry"),
                                                onClick = { startImport() },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    } else {
                                        ExpressivePrimaryButton(
                                            text = t("Volver", "Back"),
                                            onClick = { finish() },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        startImport()
    }

    override fun onDestroy() {
        ui.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun startImport() {
        if (!importInFlight.compareAndSet(false, true)) {
            ui.removeCallbacks(pollRunnable)
            ui.postDelayed(pollRunnable, 500)
            return
        }
        running = true
        succeeded = false
        failed = false
        progressFraction = 0.02f
        statusText = t("Abriendo el juego…", "Opening the game…")

        val uri = Uri.parse(intent.getStringExtra(EXTRA_URI) ?: "")
        val name = intent.getStringExtra(EXTRA_NAME) ?: ""
        val keys = Launcher.keysFile(this, "prod.keys")
        val titleKeys = Launcher.keysFile(this, "title.keys")
        val data = Launcher.dataDir()
        val work = File(cacheDir, "import")

        Thread {
            var rc: Int
            var error = ""
            try {
                contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    val jobs = maxOf(2, Runtime.getRuntime().availableProcessors())
                    rc = Importer.run(
                        pfd.fd,
                        name,
                        keys.path,
                        if (titleKeys.exists()) titleKeys.path else "",
                        data.path,
                        work.path,
                        jobs
                    )
                    if (rc != 0) error = Importer.error().ifBlank { t("Error desconocido", "Unknown error") }
                } ?: run {
                    rc = 1
                    error = t("No se pudo abrir el archivo del juego seleccionado", "Cannot open selected game file")
                }
            } catch (e: Exception) {
                rc = 1
                error = e.message?.takeIf { it.isNotBlank() } ?: t("Error desconocido", "Unknown error")
            } finally {
                importInFlight.set(false)
            }
            val result = rc
            val message = error
            ui.post {
                ui.removeCallbacks(pollRunnable)
                running = false
                if (result == 0) {
                    progressFraction = 1f
                    succeeded = true
                    statusText = t("Listo. Ya puedes jugar.", "Done. You can play now.")
                    setResult(RESULT_OK)
                } else {
                    failed = true
                    progressFraction = 0f
                    statusText = t("No se pudo preparar el juego: ", "The game could not be prepared: ") + message
                }
            }
        }.start()

        ui.removeCallbacks(pollRunnable)
        ui.postDelayed(pollRunnable, 500)
    }
}
