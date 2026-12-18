package git.imnathanzero.royalerecomp

import android.app.Dialog
import android.app.NativeActivity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.system.Os
import android.view.Gravity
import android.view.KeyEvent
import android.view.PixelCopy
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Isolated ":game" process NativeActivity hosting libp5r.so and the docked
 * Material 3 Expressive in-game slide-out sidebar overlay.
 */
class GameActivity : NativeActivity(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    companion object {
        const val EXTRA_GAME_URI = "game_uri"
        const val EXTRA_GAME_NAME = "game_name"
        const val EXTRA_KEYS_PATH = "keys_path"
        const val EXTRA_TITLE_KEYS_PATH = "title_keys_path"
        private const val REQ_CONTROLS_EDITOR = 401
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val mainHandler = Handler(Looper.getMainLooper())

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private var menuOpen by mutableStateOf(false)
    private var showExitConfirm by mutableStateOf(false)
    private var editingControls by mutableStateOf(false)
    private var batteryPct by mutableIntStateOf(100)

    private var fpsMeterOn by mutableStateOf(false)
    private var fsrOn by mutableStateOf(false)
    private var bloomOn by mutableStateOf(true)
    private var touchShowOn by mutableStateOf(true)
    private var touchOpacity by mutableFloatStateOf(85f)
    private var audioMuted by mutableStateOf(false)

    private var menuDialog: Dialog? = null
    private var menuComposeView: ComposeView? = null
    private var backCallback: OnBackInvokedCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        savedStateController.performRestore(savedInstanceState)
        applyLaunchEnvFromIntent()
        loadInitialSidebarState()
        super.onCreate(savedInstanceState)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@GameActivity)
            setViewTreeViewModelStoreOwner(this@GameActivity)
            setViewTreeSavedStateRegistryOwner(this@GameActivity)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                P5rMd3eTheme(themeMode = AppThemeMode.DARK) {
                    GameOverlay()
                }
            }
        }
        menuComposeView = composeView

        val dialog = Dialog(this, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen).apply {
            setCancelable(true)
            setCanceledOnTouchOutside(false)
            setContentView(
                composeView,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            window?.let { w ->
                w.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.addFlags(
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    w.attributes = w.attributes.apply {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
            }
            setOnCancelListener {
                if (showExitConfirm) {
                    showExitConfirm = false
                } else {
                    menuOpen = false
                }
                syncDialogAndPause()
            }
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                    handleBackToggle()
                    true
                } else {
                    false
                }
            }
        }
        menuDialog = dialog

        if (Build.VERSION.SDK_INT >= 33) {
            val cb = OnBackInvokedCallback { handleBackToggle() }
            backCallback = cb
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                cb
            )
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
    }

    override fun onResume() {
        super.onResume()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        refreshBattery()
        syncPauseState()
    }

    override fun onPause() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        super.onPause()
    }

    override fun onStop() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onStop()
    }

    override fun onDestroy() {
        menuDialog?.dismiss()
        menuDialog = null
        menuComposeView = null
        if (Build.VERSION.SDK_INT >= 33) {
            backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
            backCallback = null
        }
        mainHandler.removeCallbacksAndMessages(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CONTROLS_EDITOR) {
            editingControls = false
            if (resultCode == RESULT_OK) {
                try {
                    GameBridge.nativeReloadTouchLayout()
                } catch (_: UnsatisfiedLinkError) {
                }
                Toast.makeText(this, "Touch layout updated", Toast.LENGTH_SHORT).show()
            }
            syncDialogAndPause()
        }
    }

    @Suppress("unused")
    fun onNativeBackPressed() {
        runOnUiThread {
            handleBackToggle()
        }
    }

    private fun handleBackToggle() {
        if (showExitConfirm) {
            showExitConfirm = false
        } else {
            menuOpen = !menuOpen
            if (menuOpen) refreshBattery()
        }
        syncDialogAndPause()
    }

    private fun syncPauseState() {
        syncDialogAndPause()
    }

    private fun syncDialogAndPause() {
        val showDialog = menuOpen || showExitConfirm
        val d = menuDialog
        if (d != null) {
            if (showDialog && !d.isShowing && !isFinishing && !isDestroyed) {
                d.show()
            } else if (!showDialog && d.isShowing) {
                d.dismiss()
            }
        }
        try {
            GameBridge.nativeSetPaused(menuOpen || showExitConfirm || editingControls)
        } catch (_: UnsatisfiedLinkError) {
        }
    }

    private fun applyLaunchEnvFromIntent() {
        val uriStr = intent.getStringExtra(EXTRA_GAME_URI).orEmpty()
        if (uriStr.isNotBlank()) {
            try {
                contentResolver.openFileDescriptor(Uri.parse(uriStr), "r")?.let { pfd ->
                    Os.setenv("NX_GAME_FD", pfd.detachFd().toString(), true)
                }
            } catch (_: Exception) {
            }
        }
        intent.getStringExtra(EXTRA_GAME_NAME)?.takeIf { it.isNotBlank() }?.let {
            Os.setenv("NX_GAME_NAME", it, true)
        }
        intent.getStringExtra(EXTRA_KEYS_PATH)?.takeIf { it.isNotBlank() }?.let {
            Os.setenv("NX_KEYS", it, true)
        }
        intent.getStringExtra(EXTRA_TITLE_KEYS_PATH)?.takeIf { it.isNotBlank() }?.let {
            Os.setenv("NX_TITLE_KEYS", it, true)
        }
    }

    private fun configFile(): File = File(Launcher.dataDir(), "config.txt")

    private fun loadInitialSidebarState() {
        val cfg = Launcher.readConfig(configFile())
        fpsMeterOn = cfg["NX_SHOW_FPS"] == "1"
        fsrOn = cfg["NX_FSR"] == "1"
        bloomOn = cfg["NX_DISABLE_BLOOM"] != "1"
        touchShowOn = cfg["NX_TOUCH_SHOW"] != "0"
        touchOpacity = (cfg["NX_TOUCH_OPACITY"]?.toIntOrNull() ?: 85).coerceIn(10, 100).toFloat()
        refreshBattery()
    }

    private fun persistConfigKey(key: String, value: String) {
        val f = configFile()
        val cfg = Launcher.readConfig(f)
        cfg[key] = value
        Launcher.writeConfig(f, cfg)
    }

    private fun refreshBattery() {
        val bm = getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        if (pct in 0..100) batteryPct = pct
    }

    private fun appVersionName(): String = try {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0).versionName ?: "0.0.0"
    } catch (_: Exception) {
        "0.0.0"
    }

    private fun captureScreenshotAfterHide() {
        menuOpen = false
        syncPauseState()
        mainHandler.postDelayed({
            val decor = window?.decorView ?: return@postDelayed
            if (decor.width <= 0 || decor.height <= 0) return@postDelayed
            val bmp = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            PixelCopy.request(window, bmp, { result ->
                if (result == PixelCopy.SUCCESS) {
                    Thread {
                        val saved = saveBitmapToPictures(bmp)
                        bmp.recycle()
                        mainHandler.post {
                            val msg = if (saved) "Saved to Pictures/RoyaleRecomp" else "Screenshot save failed"
                            Toast.makeText(this@GameActivity, msg, Toast.LENGTH_SHORT).show()
                        }
                    }.start()
                } else {
                    bmp.recycle()
                    Toast.makeText(this@GameActivity, "Screenshot failed ($result)", Toast.LENGTH_SHORT).show()
                }
            }, mainHandler)
        }, 260)
    }

    private fun saveBitmapToPictures(bmp: Bitmap): Boolean = try {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "RoyaleRecomp_$stamp.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/RoyaleRecomp")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        val ok = contentResolver.openOutputStream(uri)?.use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            contentResolver.update(uri, values, null, null)
        }
        ok
    } catch (_: Exception) {
        false
    }

    private fun exitToLauncher() {
        showExitConfirm = false
        menuOpen = false
        try {
            GameBridge.nativePrepareExit()
        } catch (_: UnsatisfiedLinkError) {
        }
        finish()
    }

    @Composable
    private fun GameOverlay() {
        val ext = LocalP5rColors.current
        val version = remember { appVersionName() }

        LaunchedEffect(menuOpen, showExitConfirm, editingControls) {
            syncPauseState()
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = menuOpen,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            menuOpen = false
                            syncPauseState()
                        }
                )
            }

            AnimatedVisibility(
                visible = menuOpen,
                enter = slideInHorizontally(tween(220)) { -it } + fadeIn(tween(180)),
                exit = slideOutHorizontally(tween(180)) { -it } + fadeOut(tween(140)),
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Surface(
                    shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.37f)
                        .widthIn(min = 300.dp, max = 360.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .displayCutoutPadding()
                            .safeDrawingPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "Persona 5 Royal",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "In-Game Menu · Battery $batteryPct% · v$version",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    menuOpen = false
                                    syncPauseState()
                                },
                                shape = ActionButtonShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.heroFabBg,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Resume", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showExitConfirm = true },
                                shape = ActionButtonShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Exit", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            }
                        }

                        SectionHeader("Display & performance", topPadding = 16.dp, bottomPadding = 6.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SegmentedSwitchRow(
                                icon = Icons.Outlined.Speed,
                                title = "FPS meter",
                                checked = fpsMeterOn,
                                index = 0,
                                count = 3,
                                onCheckedChange = { on ->
                                    fpsMeterOn = on
                                    try { GameBridge.nativeSetFpsOverlay(on) } catch (_: UnsatisfiedLinkError) {}
                                    persistConfigKey("NX_SHOW_FPS", if (on) "1" else "0")
                                }
                            )
                            SegmentedSwitchRow(
                                icon = Icons.Outlined.AutoAwesome,
                                title = "Super resolution (FSR 1.0)",
                                checked = fsrOn,
                                index = 1,
                                count = 3,
                                onCheckedChange = { on ->
                                    fsrOn = on
                                    try { GameBridge.nativeSetFsr(on) } catch (_: UnsatisfiedLinkError) {}
                                    persistConfigKey("NX_FSR", if (on) "1" else "0")
                                }
                            )
                            SegmentedSwitchRow(
                                icon = Icons.Outlined.WbSunny,
                                title = "Post-processing (bloom)",
                                checked = bloomOn,
                                index = 2,
                                count = 3,
                                onCheckedChange = { on ->
                                    bloomOn = on
                                    try { GameBridge.nativeSetBloomDisabled(!on) } catch (_: UnsatisfiedLinkError) {}
                                    persistConfigKey("NX_DISABLE_BLOOM", if (on) "0" else "1")
                                }
                            )
                        }

                        SectionHeader("Controls & motion", topPadding = 16.dp, bottomPadding = 6.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SegmentedSwitchRow(
                                icon = Icons.Outlined.Gamepad,
                                title = "On-screen controls",
                                checked = touchShowOn,
                                index = 0,
                                count = 4,
                                onCheckedChange = { on ->
                                    touchShowOn = on
                                    try { GameBridge.nativeSetTouchEnabled(on) } catch (_: UnsatisfiedLinkError) {}
                                    persistConfigKey("NX_TOUCH_SHOW", if (on) "1" else "0")
                                }
                            )
                            Surface(
                                shape = segmentedCardShape(1, 4),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Opacity,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Text(
                                            text = "Button opacity",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${touchOpacity.roundToInt()}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = touchOpacity,
                                        onValueChange = { v ->
                                            touchOpacity = v
                                            try {
                                                GameBridge.nativeSetTouchOpacity(v.roundToInt())
                                            } catch (_: UnsatisfiedLinkError) {
                                            }
                                        },
                                        onValueChangeFinished = {
                                            persistConfigKey("NX_TOUCH_OPACITY", touchOpacity.roundToInt().toString())
                                        },
                                        valueRange = 10f..100f,
                                        enabled = touchShowOn,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            SegmentedActionRow(
                                icon = Icons.Outlined.OpenWith,
                                title = "Edit control layout",
                                showChevron = true,
                                enabled = touchShowOn,
                                onRowClick = {
                                    menuOpen = false
                                    editingControls = true
                                    syncPauseState()
                                    @Suppress("DEPRECATION")
                                    startActivityForResult(
                                        Intent(this@GameActivity, ControlsEditor::class.java),
                                        REQ_CONTROLS_EDITOR
                                    )
                                },
                                index = 2,
                                count = 4
                            )
                            SegmentedActionRow(
                                icon = Icons.Outlined.MyLocation,
                                title = "Recenter gyro",
                                showChevron = true,
                                onRowClick = {
                                    try { GameBridge.nativeRecenterGyro() } catch (_: UnsatisfiedLinkError) {}
                                    Toast.makeText(this@GameActivity, "Gyro recentered", Toast.LENGTH_SHORT).show()
                                },
                                index = 3,
                                count = 4
                            )
                        }

                        SectionHeader("Tools", topPadding = 16.dp, bottomPadding = 6.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SegmentedSwitchRow(
                                icon = Icons.Outlined.VolumeOff,
                                title = "Mute audio",
                                checked = audioMuted,
                                index = 0,
                                count = 2,
                                onCheckedChange = { m ->
                                    audioMuted = m
                                    try { GameBridge.nativeSetMuted(m) } catch (_: UnsatisfiedLinkError) {}
                                }
                            )
                            SegmentedActionRow(
                                icon = Icons.Outlined.PhotoCamera,
                                title = "Screenshot",
                                showChevron = true,
                                onRowClick = { captureScreenshotAfterHide() },
                                index = 1,
                                count = 2
                            )
                        }
                    }
                }
            }

            if (showExitConfirm) {
                AlertDialog(
                    onDismissRequest = { showExitConfirm = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(28.dp),
                    title = {
                        Text(
                            text = "Exit game?",
                            modifier = Modifier.semantics { heading() }
                        )
                    },
                    text = {
                        Text(
                            text = "Unsaved progress since your last in-game save will be lost.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { exitToLauncher() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Exit")
                        }
                    },
                    dismissButton = {
                        OutlinedButton(
                            onClick = { showExitConfirm = false },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}
