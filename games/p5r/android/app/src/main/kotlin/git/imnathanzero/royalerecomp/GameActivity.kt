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
import android.os.PowerManager
import android.provider.MediaStore
import android.system.Os
import android.util.Log
import android.view.KeyEvent
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Toast
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets as ComposeWindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.delay
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * Material 3 Expressive in-game slide-out sidebar inside an immersive ComposeView overlay.
 */
class GameActivity : NativeActivity(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    companion object {
        const val EXTRA_GAME_URI = "game_uri"
        const val EXTRA_GAME_NAME = "game_name"
        const val EXTRA_UPDATE_URI = "update_uri"
        const val EXTRA_UPDATE_NAME = "update_name"
        const val EXTRA_INSTALLED_DIR = "installed_dir"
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
    private var hudPos by mutableStateOf("tl")
    private var targetFps by mutableIntStateOf(30)
    private var fsrOn by mutableStateOf(false)
    private var bloomOn by mutableStateOf(true)
    private var touchShowOn by mutableStateOf(true)
    private var touchOpacity by mutableFloatStateOf(85f)
    private var audioMuted by mutableStateOf(false)

    private var menuDialog: Dialog? = null
    private var menuComposeView: ComposeView? = null
    private var hudDialog: Dialog? = null
    private var hudComposeView: ComposeView? = null
    private var backCallback: OnBackInvokedCallback? = null
    private val dismissDialogRunnable = Runnable {
        if (!menuOpen && !showExitConfirm) {
            menuDialog?.takeIf { it.isShowing }?.dismiss()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        savedStateController.performRestore(savedInstanceState)
        applyLaunchEnvFromIntent()
        loadInitialSidebarState()
        super.onCreate(savedInstanceState)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        applyImmersiveBars(window)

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
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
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
                if (showExitConfirm) showExitConfirm = false else closeMenuSmoothly()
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

        val hudCv = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@GameActivity)
            setViewTreeViewModelStoreOwner(this@GameActivity)
            setViewTreeSavedStateRegistryOwner(this@GameActivity)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                P5rMd3eTheme(themeMode = AppThemeMode.DARK) {
                    if (!menuOpen && !editingControls) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val density = LocalDensity.current
                            val layoutDir = LocalLayoutDirection.current
                            val margin = 14.dp
                            val vpLeft = ((maxWidth - maxHeight * (16f / 9f)) / 2f).coerceAtLeast(0.dp)
                            val vpRight = vpLeft
                            val vpTop = ((maxHeight - maxWidth * (9f / 16f)) / 2f).coerceAtLeast(0.dp)
                            val vpBottom = vpTop
                            val cutout = ComposeWindowInsets.displayCutout
                            val cutoutLeft = with(density) { cutout.getLeft(this, layoutDir).toDp() }
                            val cutoutRight = with(density) { cutout.getRight(this, layoutDir).toDp() }
                            val cutoutTop = with(density) { cutout.getTop(this).toDp() }
                            val cutoutBottom = with(density) { cutout.getBottom(this).toDp() }
                            val padStart = vpLeft + (cutoutLeft - vpLeft).coerceAtLeast(0.dp) + margin
                            val padEnd = vpRight + (cutoutRight - vpRight).coerceAtLeast(0.dp) + margin
                            val padTop = vpTop + (cutoutTop - vpTop).coerceAtLeast(0.dp) + margin
                            val padBottom = vpBottom + (cutoutBottom - vpBottom).coerceAtLeast(0.dp) + margin

                            val fpsAlign = when (hudPos) {
                                "tc" -> Alignment.TopCenter
                                "tr" -> Alignment.TopEnd
                                "bl" -> Alignment.BottomStart
                                "bc" -> Alignment.BottomCenter
                                "br" -> Alignment.BottomEnd
                                else -> Alignment.TopStart
                            }
                            val osdAlign = if (fpsMeterOn && hudPos == "bl") Alignment.BottomEnd else Alignment.BottomStart

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = padStart, top = padTop, end = padEnd, bottom = padBottom)
                            ) {
                                if (fpsMeterOn) {
                                    FpsMeterOsd(
                                        targetFps = targetFps,
                                        modifier = Modifier.align(fpsAlign)
                                    )
                                }
                                ShaderCacheOsd(
                                    modifier = Modifier.align(osdAlign)
                                )
                            }
                        }
                    }
                }
            }
        }
        hudComposeView = hudCv

        hudDialog = Dialog(this, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen).apply {
            setCancelable(false)
            setCanceledOnTouchOutside(false)
            setContentView(
                hudCv,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            window?.let { w ->
                w.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.addFlags(
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                        WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    w.attributes = w.attributes.apply {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
            }
        }
        syncHudWindow()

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
        applyImmersiveBars(window)
        refreshBattery()
        syncPauseState()
        syncHudWindow()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveBars(window)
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
        mainHandler.removeCallbacks(dismissDialogRunnable)
        hudDialog?.dismiss()
        hudDialog = null
        hudComposeView = null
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

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                handleBackToggle()
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CONTROLS_EDITOR) {
            editingControls = false
            if (resultCode == RESULT_OK) {
                runBridge("reloadTouchLayout") { GameBridge.nativeReloadTouchLayout() }
                Toast.makeText(this, "Touch layout updated", Toast.LENGTH_SHORT).show()
            }
            applyImmersiveBars(window)
            syncPauseState()
        }
    }

    @Suppress("unused")
    fun onNativeBackPressed() {
        runOnUiThread {
            handleBackToggle()
        }
    }

    private fun applyImmersiveBars(w: Window?) {
        if (w == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            w.insetsController?.let { ctrl ->
                ctrl.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                ctrl.hide(WindowInsets.Type.systemBars())
            }
        } else {
            @Suppress("DEPRECATION")
            w.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                )
        }
    }

    private fun syncHudWindow() {
        val d = hudDialog ?: return
        val want = !menuOpen && !editingControls && !isFinishing && !isDestroyed
        if (want) {
            if (!d.isShowing) {
                d.show()
                applyImmersiveBars(d.window)
            }
        } else if (d.isShowing) {
            d.dismiss()
        }
    }

    private fun showMenuSmoothly() {
        mainHandler.removeCallbacks(dismissDialogRunnable)
        refreshBattery()
        val d = menuDialog
        if (d != null && !d.isShowing && !isFinishing && !isDestroyed) {
            // Add FLAG_NOT_FOCUSABLE before show() so WindowManager never flashes system bars
            d.window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            d.show()
            applyImmersiveBars(d.window)
            d.window?.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        }
        mainHandler.post {
            menuOpen = true
            syncPauseState()
            syncHudWindow()
        }
    }

    private fun closeMenuSmoothly() {
        menuOpen = false
        syncPauseState()
        syncHudWindow()
        mainHandler.removeCallbacks(dismissDialogRunnable)
        mainHandler.postDelayed(dismissDialogRunnable, 260)
    }

    private fun handleBackToggle() {
        if (showExitConfirm) {
            showExitConfirm = false
            syncPauseState()
            if (!menuOpen) {
                mainHandler.postDelayed(dismissDialogRunnable, 260)
            }
        } else if (menuOpen) {
            closeMenuSmoothly()
        } else {
            showMenuSmoothly()
        }
    }

    private fun runBridge(op: String, block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            Log.e("p5r", "GameBridge.$op failed", t)
        }
    }

    private fun syncPauseState() {
        runBridge("setPaused") {
            GameBridge.nativeSetPaused(menuOpen || showExitConfirm || editingControls)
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
        val updUriStr = intent.getStringExtra(EXTRA_UPDATE_URI).orEmpty()
        if (updUriStr.isNotBlank()) {
            try {
                contentResolver.openFileDescriptor(Uri.parse(updUriStr), "r")?.let { pfd ->
                    Os.setenv("NX_UPDATE_FD", pfd.detachFd().toString(), true)
                }
            } catch (_: Exception) {
            }
        }
        intent.getStringExtra(EXTRA_UPDATE_NAME)?.takeIf { it.isNotBlank() }?.let {
            Os.setenv("NX_UPDATE_NAME", it, true)
        }
        intent.getStringExtra(EXTRA_INSTALLED_DIR)?.takeIf { it.isNotBlank() }?.let {
            Os.setenv("NX_INSTALLED_DIR", it, true)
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
        hudPos = cfg["NX_HUD_POS"] ?: "tl"
        targetFps = if (cfg["NX_FPS_CAP"] == "60") 60 else 30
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
        closeMenuSmoothly()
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
        }, 280)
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
        runBridge("prepareExit") { GameBridge.nativePrepareExit() }
        finish()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun GameOverlay() {
        val ext = LocalP5rColors.current
        val version = remember { appVersionName() }
        val scrollState = rememberScrollState()
        val haptic = LocalHapticFeedback.current
        val density = LocalDensity.current
        val layoutDir = LocalLayoutDirection.current
        val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
        val startCutoutDp = with(density) {
            ComposeWindowInsets.displayCutout.getLeft(this, layoutDir).toDp()
        }
        val baseContentWidth = (screenWidthDp * 0.39f).coerceIn(330.dp, 350.dp).coerceAtMost(screenWidthDp * 0.44f)
        val totalDrawerWidth = (baseContentWidth + startCutoutDp).coerceAtMost(screenWidthDp * 0.48f)
        var drawerWidthPx by remember { mutableFloatStateOf(0f) }
        var dragOffsetPx by remember { mutableFloatStateOf(0f) }
        var isDragging by remember { mutableStateOf(false) }

        val animatedDragOffset by animateFloatAsState(
            targetValue = dragOffsetPx,
            animationSpec = if (isDragging) {
                spring(stiffness = Spring.StiffnessHigh)
            } else {
                spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
            },
            label = "drawer_drag_offset"
        )

        LaunchedEffect(menuOpen) {
            if (menuOpen) dragOffsetPx = 0f
        }

        LaunchedEffect(menuOpen, showExitConfirm, editingControls) {
            syncPauseState()
        }

        LaunchedEffect(menuOpen, editingControls, fpsMeterOn) {
            runBridge("setFpsOverlay") {
                GameBridge.nativeSetFpsOverlay(fpsMeterOn && !menuOpen && !editingControls)
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = menuOpen,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(220))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { closeMenuSmoothly() }
                )
            }

            AnimatedVisibility(
                visible = menuOpen,
                enter = slideInHorizontally(
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    initialOffsetX = { -it }
                ),
                exit = slideOutHorizontally(
                    animationSpec = spring(
                        dampingRatio = 0.92f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    targetOffsetX = { -it }
                ),
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Surface(
                    shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                    color = Color(0xFF111415).copy(alpha = 0.98f),
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(totalDrawerWidth)
                        .onSizeChanged { drawerWidthPx = it.width.toFloat() }
                        .offset { IntOffset(animatedDragOffset.roundToInt(), 0) }
                        .pointerInput(menuOpen) {
                            detectHorizontalDragGestures(
                                onDragStart = { isDragging = true },
                                onDragEnd = {
                                    isDragging = false
                                    if (drawerWidthPx > 0f && -dragOffsetPx > drawerWidthPx * 0.30f) {
                                        closeMenuSmoothly()
                                    } else {
                                        dragOffsetPx = 0f
                                    }
                                },
                                onDragCancel = {
                                    isDragging = false
                                    dragOffsetPx = 0f
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtMost(0f)
                                }
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .drawWithContent {
                            drawContent()
                            val strokeW = 1.dp.toPx()
                            val half = strokeW / 2f
                            val r = 24.dp.toPx().coerceAtMost(size.height / 2f)
                            val w = size.width - half
                            val h = size.height - half
                            val trailingBorder = Path().apply {
                                moveTo((w - r).coerceAtLeast(0f), half)
                                quadraticTo(w, half, w, (half + r).coerceAtMost(h))
                                lineTo(w, (h - r).coerceAtLeast(half))
                                quadraticTo(w, h, (w - r).coerceAtLeast(0f), h)
                            }
                            drawPath(
                                path = trailingBorder,
                                color = Color.White.copy(alpha = 0.08f),
                                style = Stroke(width = strokeW)
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(
                                ComposeWindowInsets.displayCutout.only(
                                    WindowInsetsSides.Start + WindowInsetsSides.Vertical
                                )
                            )
                            .padding(start = 6.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        // Sticky header pinned above scrollable settings
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 15.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Persona 5 Royal",
                                    fontSize = 18.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics { heading() }
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Outlined.BatteryStd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = "$batteryPct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { closeMenuSmoothly() },
                                    shape = ActionButtonShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ext.heroFabBg,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("Resume", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { showExitConfirm = true },
                                    shape = ActionButtonShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("Exit", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                        }

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = Color.White.copy(alpha = 0.08f)
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .drawWithContent {
                                    drawContent()
                                    val fadePx = 14.dp.toPx().coerceAtMost(size.height * 0.15f)
                                    if (fadePx > 0f && size.height > fadePx * 2f) {
                                        if (scrollState.canScrollBackward) {
                                            drawRect(
                                                brush = Brush.verticalGradient(
                                                    colors = listOf(Color.Transparent, Color.Black),
                                                    startY = 0f,
                                                    endY = fadePx
                                                ),
                                                topLeft = Offset.Zero,
                                                size = size.copy(height = fadePx),
                                                blendMode = BlendMode.DstIn
                                            )
                                        }
                                        if (scrollState.canScrollForward) {
                                            drawRect(
                                                brush = Brush.verticalGradient(
                                                    colors = listOf(Color.Black, Color.Transparent),
                                                    startY = size.height - fadePx,
                                                    endY = size.height
                                                ),
                                                topLeft = Offset(0f, size.height - fadePx),
                                                size = size.copy(height = fadePx),
                                                blendMode = BlendMode.DstIn
                                            )
                                        }
                                    }
                                }
                                .verticalScroll(scrollState)
                                .padding(horizontal = 15.dp)
                                .padding(top = 12.dp, bottom = 22.dp)
                        ) {
                            SectionHeader("Display & performance", topPadding = 0.dp, bottomPadding = 6.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                SegmentedSwitchRow(
                                    icon = Icons.Outlined.Speed,
                                    title = "FPS meter",
                                    checked = fpsMeterOn,
                                    index = 0,
                                    count = 3,
                                    minHeight = 48.dp,
                                    verticalPadding = 8.dp,
                                    horizontalPadding = 14.dp,
                                    switchScale = 0.85f,
                                    onCheckedChange = { on ->
                                        fpsMeterOn = on
                                        runBridge("setFpsOverlay") { GameBridge.nativeSetFpsOverlay(on && !menuOpen && !editingControls) }
                                        persistConfigKey("NX_SHOW_FPS", if (on) "1" else "0")
                                    }
                                )
                                SegmentedSwitchRow(
                                    icon = Icons.Outlined.AutoAwesome,
                                    title = "FSR 1.0",
                                    checked = fsrOn,
                                    index = 1,
                                    count = 3,
                                    minHeight = 48.dp,
                                    verticalPadding = 8.dp,
                                    horizontalPadding = 14.dp,
                                    switchScale = 0.85f,
                                    onCheckedChange = { on ->
                                        fsrOn = on
                                        runBridge("setFsr") { GameBridge.nativeSetFsr(on) }
                                        persistConfigKey("NX_FSR", if (on) "1" else "0")
                                    }
                                )
                                SegmentedSwitchRow(
                                    icon = Icons.Outlined.WbSunny,
                                    title = "Bloom",
                                    checked = bloomOn,
                                    index = 2,
                                    count = 3,
                                    minHeight = 48.dp,
                                    verticalPadding = 8.dp,
                                    horizontalPadding = 14.dp,
                                    switchScale = 0.85f,
                                    onCheckedChange = { on ->
                                        bloomOn = on
                                        runBridge("setBloomDisabled") { GameBridge.nativeSetBloomDisabled(!on) }
                                        persistConfigKey("NX_DISABLE_BLOOM", if (on) "0" else "1")
                                    }
                                )
                            }

                            SectionHeader("Controls & motion", topPadding = 16.dp, bottomPadding = 6.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                SegmentedSwitchRow(
                                    icon = Icons.Outlined.Gamepad,
                                    title = "On-screen controls",
                                    checked = touchShowOn,
                                    index = 0,
                                    count = if (touchShowOn) 3 else 1,
                                    minHeight = 48.dp,
                                    verticalPadding = 8.dp,
                                    horizontalPadding = 14.dp,
                                    switchScale = 0.85f,
                                    onCheckedChange = { on ->
                                        touchShowOn = on
                                        runBridge("setTouchEnabled") { GameBridge.nativeSetTouchEnabled(on) }
                                        persistConfigKey("NX_TOUCH_SHOW", if (on) "1" else "0")
                                    }
                                )
                                AnimatedVisibility(
                                    visible = touchShowOn,
                                    enter = expandVertically(
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                    ) + fadeIn(tween(150)),
                                    exit = shrinkVertically(
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                    ) + fadeOut(tween(120))
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Surface(
                                            shape = segmentedCardShape(1, 3),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            val sliderInteraction = remember { MutableInteractionSource() }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Opacity,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Text(
                                                    text = "Opacity",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                val primaryColor = MaterialTheme.colorScheme.primary
                                                val trackBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                                val fraction = ((touchOpacity - 10f) / 90f).coerceIn(0f, 1f)
                                                BoxWithConstraints(
                                                    contentAlignment = Alignment.CenterStart,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(28.dp)
                                                        .pointerInput(Unit) {
                                                            detectTapGestures(
                                                                onPress = { offset ->
                                                                    val press = PressInteraction.Press(offset)
                                                                    sliderInteraction.emit(press)
                                                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                                                    val next = (10f + (offset.x / w).coerceIn(0f, 1f) * 90f)
                                                                    touchOpacity = next
                                                                    runBridge("setTouchOpacity") {
                                                                        GameBridge.nativeSetTouchOpacity(next.roundToInt())
                                                                    }
                                                                    tryAwaitRelease()
                                                                    sliderInteraction.emit(PressInteraction.Release(press))
                                                                    persistConfigKey(
                                                                        "NX_TOUCH_OPACITY",
                                                                        touchOpacity.roundToInt().toString()
                                                                    )
                                                                }
                                                            )
                                                        }
                                                        .pointerInput(Unit) {
                                                            detectHorizontalDragGestures(
                                                                onDragEnd = {
                                                                    persistConfigKey(
                                                                        "NX_TOUCH_OPACITY",
                                                                        touchOpacity.roundToInt().toString()
                                                                    )
                                                                },
                                                                onDragCancel = {
                                                                    persistConfigKey(
                                                                        "NX_TOUCH_OPACITY",
                                                                        touchOpacity.roundToInt().toString()
                                                                    )
                                                                },
                                                                onHorizontalDrag = { change, _ ->
                                                                    change.consume()
                                                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                                                    val next = (10f + (change.position.x / w).coerceIn(0f, 1f) * 90f)
                                                                    touchOpacity = next
                                                                    runBridge("setTouchOpacity") {
                                                                        GameBridge.nativeSetTouchOpacity(next.roundToInt())
                                                                    }
                                                                }
                                                            )
                                                        }
                                                ) {
                                                    val thumbSize = 14.dp
                                                    val travel = (maxWidth - thumbSize).coerceAtLeast(0.dp)
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(4.dp)
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(trackBg)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth(fraction)
                                                                .height(4.dp)
                                                                .clip(RoundedCornerShape(999.dp))
                                                                .background(primaryColor)
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .offset(x = travel * fraction)
                                                            .size(thumbSize)
                                                            .shadow(2.dp, CircleShape)
                                                            .indication(
                                                                interactionSource = sliderInteraction,
                                                                indication = ripple(bounded = false, radius = 14.dp)
                                                            )
                                                            .background(primaryColor, CircleShape)
                                                    )
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = "${touchOpacity.roundToInt()}%",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        SegmentedActionRow(
                                            icon = Icons.Outlined.OpenWith,
                                            title = "Edit control layout",
                                            showChevron = true,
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
                                            count = 3,
                                            minHeight = 48.dp,
                                            verticalPadding = 8.dp,
                                            horizontalPadding = 14.dp
                                        )
                                    }
                                }
                            }

                            SectionHeader("Quick tools", topPadding = 16.dp, bottomPadding = 6.dp)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val tileShape = RoundedCornerShape(14.dp)
                                Surface(
                                    shape = tileShape,
                                    color = if (audioMuted) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = if (audioMuted) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(tileShape)
                                        .clickable {
                                            val next = !audioMuted
                                            audioMuted = next
                                            runBridge("setMuted") { GameBridge.nativeSetMuted(next) }
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (audioMuted) {
                                                Icons.AutoMirrored.Outlined.VolumeOff
                                            } else {
                                                Icons.AutoMirrored.Outlined.VolumeUp
                                            },
                                            contentDescription = null,
                                            tint = if (audioMuted) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Mute",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (audioMuted) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Surface(
                                    shape = tileShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(tileShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            runBridge("recenterGyro") { GameBridge.nativeRecenterGyro() }
                                            Toast.makeText(
                                                this@GameActivity,
                                                "Gyro recentered",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.MyLocation,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Recenter",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Surface(
                                    shape = tileShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(tileShape)
                                        .clickable { captureScreenshotAfterHide() }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PhotoCamera,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Capture",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "RoyaleRecomp · v$version",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                maxLines = 1,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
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

    @Composable
    private fun osdTextStyle() = MaterialTheme.typography.labelSmall.copy(
        fontFamily = FontFamily.Monospace,
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )

    @Composable
    private fun GameOsdPill(
        borderColor: Color,
        leading: @Composable () -> Unit,
        content: @Composable () -> Unit,
        modifier: Modifier = Modifier
    ) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF101318).copy(alpha = 0.86f),
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                leading()
                content()
            }
        }
    }

    @Composable
    private fun FpsMeterOsd(targetFps: Int, modifier: Modifier = Modifier) {
        val raw = remember { LongArray(2) }
        var fps by remember { mutableIntStateOf(0) }
        var msTenths by remember { mutableIntStateOf(0) }
        var hasSample by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            while (true) {
                val ok = try {
                    GameBridge.nativeGetFpsStats(raw)
                } catch (_: Throwable) {
                    false
                }
                if (ok && raw[0] >= 0L && raw[1] > 0L) {
                    fps = raw[0].toInt().coerceIn(0, 999)
                    msTenths = raw[1].toInt().coerceIn(0, 9999)
                    hasSample = true
                }
                delay(350L)
            }
        }

        val cap = targetFps.coerceAtLeast(1)
        val dotColor = when {
            !hasSample -> Color(0xFF66BB6A)
            fps * 100 >= cap * 90 -> Color(0xFF66BB6A)
            fps * 100 >= cap * 55 -> Color(0xFFFBBF24)
            else -> Color(0xFFF87171)
        }
        val label = buildAnnotatedString {
            append(String.format(Locale.US, "%d FPS", fps))
            withStyle(SpanStyle(color = Color(0xFFECEFF1).copy(alpha = 0.55f))) {
                append(" · ")
            }
            append(String.format(Locale.US, "%.1f ms", msTenths / 10f))
        }

        GameOsdPill(
            borderColor = dotColor.copy(alpha = 0x44 / 255f),
            leading = {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(dotColor, RoundedCornerShape(50))
                )
            },
            content = {
                Text(
                    text = label,
                    style = osdTextStyle(),
                    color = Color(0xFFECEFF1)
                )
            },
            modifier = modifier
        )
    }

    @Composable
    private fun ShaderCacheOsd(modifier: Modifier = Modifier) {
        val raw = remember { LongArray(3) }
        var compiling by remember { mutableStateOf(0L) }
        var compiled by remember { mutableStateOf(0L) }
        var visible by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            var lastCompiled = 0L
            var lastActiveMs = 0L
            while (true) {
                val ok = try {
                    GameBridge.nativeGetShaderStats(raw)
                } catch (_: Throwable) {
                    false
                }
                if (ok) {
                    val nowCompiling = raw[0]
                    val nowCompiled = raw[1]
                    val nowMs = android.os.SystemClock.uptimeMillis()
                    if (nowCompiling > 0L || nowCompiled > lastCompiled) {
                        lastCompiled = nowCompiled
                        lastActiveMs = nowMs
                        visible = true
                    } else if (visible && (nowMs - lastActiveMs) >= 1600L) {
                        visible = false
                    }
                    compiling = nowCompiling
                    compiled = nowCompiled
                }
                delay(120L)
            }
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(260)),
            modifier = modifier
        ) {
            val active = compiling > 0L
            GameOsdPill(
                borderColor = if (active) Color(0x66FFCA28) else Color(0x4466BB6A),
                leading = {
                    if (active) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.8.dp,
                            color = Color(0xFFFFCA28),
                            trackColor = Color(0x33FFCA28)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(Color(0xFF66BB6A), RoundedCornerShape(50))
                        )
                    }
                },
                content = {
                    Text(
                        text = if (active) {
                            if (compiled > 0L) "Compiling shaders… ($compiled)" else "Compiling shaders…"
                        } else {
                            "Compiled $compiled shader${if (compiled == 1L) "" else "s"}"
                        },
                        style = osdTextStyle(),
                        color = Color(0xFFECEFF1)
                    )
                }
            )
        }
    }
}
