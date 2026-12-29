package git.imnathanzero.royalerecomp

import android.app.ActivityManager
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import android.provider.OpenableColumns
import android.provider.Settings
import android.system.Os
import android.view.Surface
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.RandomAccessFile
import java.text.NumberFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import java.util.regex.Pattern
import java.util.zip.ZipInputStream

class Launcher : ComponentActivity() {

    companion object {
        const val DATA = "RoyaleRecomp"

        private val KNOWN_BUILDS = arrayOf(
            "708BCACA873EA32B", // US 1.0.0
            "D4B150B29A931CD3", // US 1.0.2 (v131072)
            "B78A03E489E5BD92", // EU 1.0.0
            "6E1F4CAE92A28C91", // JP 1.0.0
            "2F2253ACD6BE5D87"  // Asia 1.0.0
        )

        fun dataDir(): File = File(Environment.getExternalStorageDirectory(), DATA)

        fun ensureNomedia() {
            try {
                val dir = dataDir()
                if (!dir.exists()) dir.mkdirs()
                if (dir.isDirectory) {
                    val nomedia = File(dir, ".nomedia")
                    if (!nomedia.exists()) nomedia.createNewFile()
                }
            } catch (_: Exception) {
            }
        }

        fun keysFile(c: Context, name: String): File = File(File(c.filesDir, "keys"), name)

        fun readConfig(f: File): MutableMap<String, String> {
            val out = LinkedHashMap<String, String>()
            if (!f.canRead()) return out
            try {
                BufferedReader(FileReader(f)).use { r ->
                    while (true) {
                        val line = r.readLine()?.trim() ?: break
                        val eq = line.indexOf('=')
                        if (eq > 0) out[line.substring(0, eq)] = line.substring(eq + 1)
                    }
                }
            } catch (_: Exception) {
            }
            return out
        }

        fun writeConfig(f: File, config: Map<String, String>): Boolean = try {
            FileWriter(f).use { w ->
                for ((k, v) in config) w.write("$k=$v\n")
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private data class NavDestination(
        val shortLabel: String,
        val selectedIcon: ImageVector,
        val unselectedIcon: ImageVector
    )

    private data class OptionDef(
        val key: String,
        val en: String,
        val values: List<String>,
        val labelsEn: List<String>,
        val defaultPick: Int,
        val isSwitch: Boolean = false,
        val switchOnValue: String? = null,
        val subtitleEn: String? = null,
        val columnsPerRow: Int? = null
    ) {
        fun labels(): List<String> = labelsEn
        fun labelAt(idx: Int): String = labelsEn[idx]
        fun isOn(pick: Int): Boolean = isSwitch && switchOnValue != null && switchOnValue == values[pick]
        fun pickFor(on: Boolean): Int {
            for (i in values.indices) {
                if ((values[i] == switchOnValue) == on) return i
            }
            return defaultPick
        }
    }

    private enum class SettingsRoute { ROOT, DISPLAY, CONTROLS, DATA }

    private sealed interface ShaderTranslationState {
        data object Idle : ShaderTranslationState
        data class Translating(val phase: Int = 1, val done: Int = 0, val total: Int = 0) : ShaderTranslationState
        data class Failed(val error: String) : ShaderTranslationState
    }

    private data class DialogMessage(val title: String, val message: String)

    private val optionDefs = listOf(
        OptionDef(
            "RESOLUTION", "Resolution",
            listOf("360p", "480p", "720p", "1080p"),
            listOf("360p", "480p", "720p", "1080p"),
            2
        ),
        OptionDef(
            "NX_STRETCH", "Fullscreen (stretch)",
            listOf("0", "1"), listOf("Off", "On"),
            0, isSwitch = true, switchOnValue = "1"
        ),
        OptionDef(
            "NX_P5R_DIST_CULL", "Distance culling",
            listOf("0", "1"), listOf("Off", "On"),
            0, isSwitch = true, switchOnValue = "1",
            subtitleEn = "Skip distant off-screen 3D meshes for extra FPS"
        ),
        OptionDef(
            "NX_FSR", "Super resolution (FSR 1.0)",
            listOf("0", "1"), listOf("Off", "On"),
            0, isSwitch = true, switchOnValue = "1"
        ),
        OptionDef(
            "NX_HUD_1080", "Interface",
            listOf("0", "1"),
            listOf("720p (faster)", "1080p (sharp text)"),
            0
        ),
        OptionDef(
            "GRAPHICS", "Graphics",
            listOf("low", "medium", "high"),
            listOf("Low", "Medium", "High"),
            0
        ),
        OptionDef(
            "NX_FPS_CAP", "Frame rate",
            listOf("30", "60"),
            listOf("30 fps", "60 fps (experimental)"),
            0
        ),
        OptionDef(
            "NX_SHADOWS", "Shadows",
            listOf("0", "low", "1"),
            listOf("Off", "Low", "High"),
            0
        ),
        OptionDef(
            "NX_SHOW_FPS", "FPS counter",
            listOf("0", "1"), listOf("Off", "On"),
            0, isSwitch = true, switchOnValue = "1",
            subtitleEn = "Show native FPS and frametime capsule"
        ),
        OptionDef(
            "NX_HUD_POS", "FPS position",
            listOf("tl", "tc", "tr", "bl", "bc", "br"),
            listOf("Top-Left", "Top-Center", "Top-Right", "Bottom-Left", "Bottom-Center", "Bottom-Right"),
            0
        ),
        OptionDef(
            "NX_SKIP_INTRO", "Skip intro",
            listOf("0", "1"), listOf("Off", "On"),
            0, isSwitch = true, switchOnValue = "1",
            subtitleEn = "Skip startup logos and opening movie to the title screen"
        ),
        OptionDef(
            "NX_TOUCH_SHOW", "On-screen controls",
            listOf("1", "0"), listOf("On", "Off"),
            0, isSwitch = true, switchOnValue = "1",
            subtitleEn = "Show and respond to touch controls in game"
        ),
        OptionDef(
            "NX_TOUCH_HIDE", "Hide controls",
            listOf("0", "1"), listOf("No (visible)", "Yes (invisible)"),
            0, isSwitch = true, switchOnValue = "1",
            subtitleEn = "Keep touch areas active while buttons stay invisible"
        ),
        OptionDef(
            "NX_TOUCH_SIZE", "Button size",
            listOf("80", "100", "125"),
            listOf("Small", "Normal", "Large"),
            1
        ),
        OptionDef(
            "NX_TOUCH_OPACITY", "Button opacity",
            listOf("50", "85", "100"),
            listOf("Low", "Normal", "High"),
            1
        ),
        OptionDef(
            "NX_NO_CROWD", "Crowd NPCs",
            listOf("0", "1"),
            listOf("Enabled (normal)", "Disabled (more FPS)"),
            0, isSwitch = true, switchOnValue = "0"
        ),
        OptionDef(
            "NX_DISABLE_BLOOM", "Post-processing (bloom)",
            listOf("0", "1"),
            listOf("Enabled (normal)", "Disabled (more FPS)"),
            0, isSwitch = true, switchOnValue = "0"
        ),
        OptionDef(
            "NX_GAMEPAD_LAYOUT", "Physical gamepad buttons",
            listOf("0", "1"),
            listOf("Nintendo (A right, B down)", "Xbox / PC (A down, B right)"),
            0
        ),
        OptionDef(
            "NX_STICK_SENSITIVITY", "Touch stick sensitivity",
            listOf("50", "75", "100", "125", "150", "200", "250"),
            listOf("50%", "75%", "100%", "125%", "150%", "200%", "250%"),
            2
        ),
        OptionDef(
            "NX_CAMERA_SENSITIVITY", "Touch camera sensitivity",
            listOf("50", "75", "100", "125", "150", "200", "250"),
            listOf("50%", "75%", "100%", "125%", "150%", "200%", "250%"),
            2
        ),
        OptionDef(
            "NX_MOTION_ENABLE", "Six-axis motion",
            listOf("0", "1"), listOf("Off", "On"),
            1, isSwitch = true, switchOnValue = "1",
            subtitleEn = "Enable six-axis gyroscope and accelerometer input"
        ),
        OptionDef(
            "NX_MOTION_SOURCE", "Motion input source",
            listOf("0", "1", "2", "3"),
            listOf(
                "Auto\n(Controller → Device)",
                "Device sensors\n(Gyro + Accel)",
                "Bluetooth\nController gyro",
                "Virtual\n(Stick / Touch drag)"
            ),
            0,
            columnsPerRow = 2
        ),
        OptionDef(
            "NX_MOTION_SENSITIVITY", "Motion sensitivity",
            listOf("50", "75", "100", "125", "150", "200", "250"),
            listOf("50%", "75%", "100%", "125%", "150%", "200%", "250%"),
            2
        )
    )

    private val optionMap = optionDefs.associateBy { it.key }
    private val picks = mutableStateMapOf<String, Int>()
    private val config = LinkedHashMap<String, String>()
    private val refreshGen = AtomicInteger(0)

    private var themeMode by mutableStateOf(AppThemeMode.DARK)
    private var savedTab: Int = 0
    private var storageGranted by mutableStateOf(false)
    private var isReady by mutableStateOf(false)
    private var gameReadableState by mutableStateOf(false)
    private var statusMessage by mutableStateOf("")
    private var playLabel by mutableStateOf("")
    private var gameSubtitle by mutableStateOf("")
    private var updateSubtitle by mutableStateOf("None (base 1.0.0)")
    private var shadersPrepared by mutableStateOf(false)
    private var installedAvailable by mutableStateOf(false)
    private var playMode by mutableStateOf("direct")
    private var showPlayModeDialog by mutableStateOf(false)
    private var pendingImportMode = "shaders"
    private var keysSubtitle by mutableStateOf("")
    private var driverSubtitle by mutableStateOf("")
    private var hasCustomDriver by mutableStateOf(false)
    private var savesSubtitle by mutableStateOf("")
    private var hasSaves by mutableStateOf(false)
    private var modList by mutableStateOf<List<ModManager.ModItem>>(emptyList())
    private var modLastRun by mutableStateOf<ModManager.LoadedRuntimeReport?>(null)
    private var modsModifiedSinceRun by mutableStateOf(false)
    private var isScanningMods by mutableStateOf(false)

    private var busyMessage by mutableStateOf<String?>(null)
    private var motionCalStatus by mutableStateOf("Place device still, then tap Calibrate (L3+R3 recenters in-game)")
    private var calibratingMotion by mutableStateOf(false)
    private var activeMessage by mutableStateOf<DialogMessage?>(null)
    private var snackbarMessage by mutableStateOf<String?>(null)
    private var showSaveImportDialog by mutableStateOf(false)
    private var otaState by mutableStateOf<OtaState>(OtaState.Idle)
    private var pendingOtaDialog by mutableStateOf<OtaReleaseInfo?>(null)
    private var heroGameTitle by mutableStateOf("Persona 5 Royal")
    private var heroGameSubtitle by mutableStateOf("Nintendo Switch")
    private var heroCoverTick by mutableStateOf(0)
    private var controlExtractUri by mutableStateOf<String?>(null)
    private var shaderState by mutableStateOf<ShaderTranslationState>(ShaderTranslationState.Idle)
    private val isTranslating: Boolean get() = shaderState is ShaderTranslationState.Translating
    private var importBound = false
    private var importServiceMessenger: Messenger? = null

    private val importReplyHandler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            when (msg.what) {
                ImportService.MSG_PROGRESS -> {
                    if (shaderState !is ShaderTranslationState.Translating) return
                    val d = msg.data
                    shaderState = ShaderTranslationState.Translating(
                        phase = d.getInt(ImportService.KEY_PHASE, msg.arg1),
                        done = d.getInt(ImportService.KEY_DONE, 0),
                        total = d.getInt(ImportService.KEY_TOTAL, 0)
                    )
                }
                ImportService.MSG_DONE -> {
                    val rc = msg.arg1
                    val err = msg.data.getString(ImportService.KEY_ERROR).orEmpty()
                    unbindImportService()
                    updateKeepScreenOn(false)
                    if (rc == 0) {
                        shaderState = ShaderTranslationState.Idle
                        if (pendingImportMode == "install") {
                            prefs().edit().putString("play_mode", "installed").apply()
                            notifySnack("Extracted to Android/data (you can now delete the NSP/XCI)")
                            refresh()
                        } else {
                            refresh()
                            launchGameActivity()
                        }
                    } else {
                        shaderState = ShaderTranslationState.Failed(
                            err.ifBlank { if (pendingImportMode == "install") "Extraction failed" else "Shader translation failed" }
                        )
                        refresh()
                    }
                }
                else -> super.handleMessage(msg)
            }
        }
    }

    private val importReplyMessenger = Messenger(importReplyHandler)

    private val importConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (shaderState !is ShaderTranslationState.Translating) {
                unbindImportService()
                return
            }
            val svc = Messenger(service)
            importServiceMessenger = svc
            val keys = keysFile(this@Launcher, "prod.keys")
            val titleKeys = keysFile(this@Launcher, "title.keys")
            val startMsg = Message.obtain(null, ImportService.MSG_START).apply {
                replyTo = importReplyMessenger
                data = Bundle().apply {
                    putString(ImportService.KEY_URI, gameUri().orEmpty())
                    putString(ImportService.KEY_NAME, gameName())
                    putString(ImportService.KEY_UPDATE_URI, updateUri().orEmpty())
                    putString(ImportService.KEY_UPDATE_NAME, updateName())
                    putString(ImportService.KEY_MODE, pendingImportMode)
                    putString(ImportService.KEY_INSTALL_DIR, installedDir().path)
                    putString(ImportService.KEY_KEYS, keys.path)
                    putString(ImportService.KEY_TITLE_KEYS, if (titleKeys.exists()) titleKeys.path else "")
                    putString(ImportService.KEY_DATA_DIR, dataDir().path)
                    putString(ImportService.KEY_WORK_DIR, File(cacheDir, "import").path)
                    putInt(ImportService.KEY_JOBS, maxOf(2, Runtime.getRuntime().availableProcessors()))
                }
            }
            try {
                svc.send(startMsg)
            } catch (_: Exception) {
                unbindImportService()
                updateKeepScreenOn(false)
                shaderState = ShaderTranslationState.Failed("Could not start shader worker")
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            importServiceMessenger = null
            importBound = false
            if (shaderState is ShaderTranslationState.Translating) {
                updateKeepScreenOn(false)
                shaderState = ShaderTranslationState.Failed("Shader worker stopped unexpectedly")
            }
        }
    }

    private val displayOptionKeys = listOf(
        "RESOLUTION", "NX_HUD_1080", "GRAPHICS", "NX_FPS_CAP", "NX_SHADOWS",
        "NX_STRETCH", "NX_P5R_DIST_CULL", "NX_NO_CROWD",
        "NX_DISABLE_BLOOM", "NX_SHOW_FPS", "NX_HUD_POS"
    )
    private val controlsOptionKeys = listOf(
        "NX_TOUCH_HIDE", "NX_TOUCH_SIZE", "NX_TOUCH_OPACITY",
        "NX_STICK_SENSITIVITY", "NX_CAMERA_SENSITIVITY", "NX_GAMEPAD_LAYOUT",
        "NX_MOTION_ENABLE", "NX_MOTION_SOURCE", "NX_MOTION_SENSITIVITY"
    )

    private fun resetSettingsRoute(route: SettingsRoute) {
        if (!hasAccess()) {
            askAccess()
            return
        }
        when (route) {
            SettingsRoute.DISPLAY -> {
                for (key in displayOptionKeys) {
                    optionMap[key]?.let { picks[key] = it.defaultPick }
                }
                save()
                notifySnack("Resolution & Graphics reset to defaults")
            }
            SettingsRoute.CONTROLS -> {
                for (key in controlsOptionKeys) {
                    optionMap[key]?.let { picks[key] = it.defaultPick }
                }
                config.remove("NX_MOTION_BIAS")
                motionCalStatus = "Place device still, then tap Calibrate (L3+R3 recenters in-game)"
                save()
                notifySnack("Touch & Six-axis motion reset to defaults")
            }
            else -> Unit
        }
    }

    private fun appVersionName(): String {
        return try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName ?: "0.0.0"
        } catch (_: Exception) {
            "0.0.0"
        }
    }

    private fun checkOtaUpdates(interactive: Boolean) {
        if (otaState is OtaState.Checking || otaState is OtaState.Downloading) return
        otaState = OtaState.Checking
        val current = appVersionName()
        Thread {
            try {
                val release = OtaUpdater.checkLatestRelease()
                runOnUiThread {
                    if (release != null && OtaUpdater.isNewerVersion(release.tagName, current)) {
                        otaState = OtaState.Available(release)
                        if (interactive) pendingOtaDialog = release
                    } else {
                        otaState = OtaState.UpToDate
                        if (interactive) snackbarMessage = "You're on the latest version (v$current)"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    otaState = if (interactive) {
                        OtaState.Error(e.message ?: "Update check failed")
                    } else {
                        OtaState.Idle
                    }
                }
            }
        }.start()
    }

    private fun downloadAndInstallOta(release: OtaReleaseInfo) {
        if (otaState is OtaState.Downloading) return
        if (!OtaUpdater.canRequestPackageInstalls(this)) {
            snackbarMessage = "Allow \"Install unknown apps\" for RoyaleRecomp, then tap Update again"
            OtaUpdater.openInstallPermissionSettings(this)
            return
        }
        otaState = OtaState.Downloading(release, 0)
        Thread {
            try {
                val apkFile = OtaUpdater.downloadApk(this, release) { pct ->
                    runOnUiThread { otaState = OtaState.Downloading(release, pct) }
                }
                runOnUiThread {
                    otaState = OtaState.Available(release)
                    OtaUpdater.installApk(this, apkFile)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    otaState = OtaState.Error(e.message ?: "Download failed")
                    snackbarMessage = "Update failed: ${e.message ?: "unknown error"}"
                }
            }
        }.start()
    }

    private val pickGameLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) res.data?.data?.let { onGamePicked(it) }
        refresh()
    }
    private val pickUpdateLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) res.data?.data?.let { onUpdatePicked(it) }
        refresh()
    }
    private val pickKeysLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) res.data?.let { onKeysPicked(it) }
        else refresh()
    }
    private val pickIconLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) res.data?.data?.let { onIconPicked(it) }
    }
    private val pickDriverLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) res.data?.data?.let { importDriver(it) }
    }
    private val pickZipLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) res.data?.data?.let { importSaves(it, isZip = true) }
    }
    private val pickFolderLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) res.data?.data?.let { importSaves(it, isZip = false) }
    }
    private val pickModZipLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) res.data?.data?.let { importModZip(it) }
    }
    private val controlsEditorLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) {
            notifySnack("Controls saved")
        }
        refresh()
    }
    private fun safeErr(e: Throwable): String =
        e.message?.takeIf { it.isNotBlank() } ?: "Unknown error"

    private fun prefs(): SharedPreferences = getSharedPreferences("game", MODE_PRIVATE)
    private fun gameUri(): String? = prefs().getString("uri", null)
    private fun gameName(): String = prefs().getString("name", "") ?: ""
    private fun updateUri(): String? = prefs().getString("update_uri", null)
    private fun updateName(): String = prefs().getString("update_name", "") ?: ""
    private fun installedDir(): File = File(getExternalFilesDir(null) ?: dataDir(), "installed")
    private fun hasInstalledGame(): Boolean = File(installedDir(), "exefs/main").canRead()
    private fun useInstalledMode(): Boolean =
        prefs().getString("play_mode", "direct") == "installed" && hasInstalledGame()
    private fun hasKeys(): Boolean = keysFile(this, "prod.keys").length() > 0

    private fun hasAccess(): Boolean {
        if (Build.VERSION.SDK_INT < 30) {
            return checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
        return Environment.isExternalStorageManager()
    }

    private fun checkGameReadableBlocking(): Boolean = try {
        val uri = gameUri() ?: return false
        contentResolver.openFileDescriptor(Uri.parse(uri), "r")?.use { true } ?: false
    } catch (_: Exception) {
        false
    }

    private fun prepared(): Boolean {
        val note = File(dataDir(), "spirv/import.txt")
        if (!note.canRead()) return false
        return try {
            BufferedReader(FileReader(note)).use { gameName() == it.readLine() }
        } catch (_: Exception) {
            false
        }
    }

    private fun hasData(): Boolean =
        File(dataDir(), "exefs/main").canRead() || File(dataDir(), "analysis/main.bin").canRead()

    private fun wrongBuild(): String? {
        val main = File(dataDir(), "exefs/main")
        if (!main.canRead()) return null
        val id = ByteArray(8)
        try {
            RandomAccessFile(main, "r").use { f ->
                f.seek(0x40)
                f.readFully(id)
            }
        } catch (_: IOException) {
            return "?"
        }
        val have = id.joinToString("") { "%02X".format(it.toInt() and 0xFF) }
        return if (have in KNOWN_BUILDS) null else have
    }

    private fun displayName(uri: Uri): String {
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0) ?: ""
            }
        } catch (_: Exception) {
        }
        val last = uri.lastPathSegment ?: return ""
        return last.substring(last.lastIndexOf('/') + 1)
    }

    private fun openDocIntent(type: String, multiple: Boolean = false): Intent =
        Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            this.type = type
            if (multiple) putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        themeMode = AppThemeMode.load(this)
        for (o in optionDefs) picks[o.key] = o.defaultPick
        if (savedInstanceState != null) savedTab = savedInstanceState.getInt("tab", 0)
        refresh()

        setContent {
            val useDark = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            SideEffect {
                val barStyle = if (useDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                    window.isStatusBarContrastEnforced = false
                }
                val ctrl = WindowCompat.getInsetsController(window, window.decorView)
                ctrl.isAppearanceLightStatusBars = !useDark
                ctrl.isAppearanceLightNavigationBars = !useDark
            }
            P5rMd3eTheme(themeMode = themeMode) {
                LauncherScreen()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", savedTab)
    }

    override fun onResume() {
        super.onResume()
        themeMode = AppThemeMode.load(this)
        refresh()
    }

    override fun onDestroy() {
        if (importBound || isTranslating) {
            cancelShaderTranslation(refreshUi = false)
        }
        updateKeepScreenOn(false)
        importReplyHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun updateKeepScreenOn(keepOn: Boolean) {
        if (keepOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun LauncherScreen() {
        val snackbarHostState = remember { SnackbarHostState() }
        val reducedMotion = rememberReducedMotion()
        val coroutineScope = rememberCoroutineScope()
        val layoutDirection = LocalLayoutDirection.current
        val navItems = remember {
            listOf(
                NavDestination(
                    "Home",
                    Icons.Filled.Home,
                    Icons.Outlined.Home
                ),
                NavDestination(
                    "Mods",
                    Icons.Filled.Extension,
                    Icons.Outlined.Extension
                ),
                NavDestination(
                    "Settings",
                    Icons.Filled.Settings,
                    Icons.Outlined.Settings
                )
            )
        }

        val pagerState = rememberPagerState(
            initialPage = savedTab.coerceIn(0, navItems.lastIndex),
            pageCount = { navItems.size }
        )
        var programmaticTargetTab by remember { mutableStateOf<Int?>(null) }
        var settingsRoute by remember { mutableStateOf(SettingsRoute.ROOT) }
        val activeNavTab by remember(pagerState) {
            derivedStateOf { programmaticTargetTab ?: pagerState.targetPage }
        }

        BackHandler(enabled = isTranslating) {
            cancelShaderTranslation()
        }
        BackHandler(enabled = !isTranslating && activeNavTab == 2 && settingsRoute != SettingsRoute.ROOT) {
            settingsRoute = SettingsRoute.ROOT
        }

        LaunchedEffect(pagerState.settledPage) {
            savedTab = pagerState.settledPage
        }

        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                if (otaState is OtaState.Idle) {
                    checkOtaUpdates(interactive = false)
                }
            }
        }

        val onSelectTab: (Int) -> Unit = remember(pagerState, reducedMotion) {
            { idx ->
                if (idx in navItems.indices) {
                    savedTab = idx
                    if (pagerState.currentPage != idx || pagerState.currentPageOffsetFraction != 0f) {
                        programmaticTargetTab = idx
                        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                            try {
                                if (reducedMotion) {
                                    pagerState.scrollToPage(idx)
                                } else {
                                    pagerState.animateScrollToPage(
                                        page = idx,
                                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                                    )
                                }
                            } finally {
                                if (programmaticTargetTab == idx) {
                                    programmaticTargetTab = null
                                }
                            }
                        }
                    } else {
                        programmaticTargetTab = null
                    }
                }
            }
        }

        LaunchedEffect(snackbarMessage) {
            val msg = snackbarMessage ?: return@LaunchedEffect
            snackbarHostState.showSnackbar(msg)
            if (snackbarMessage == msg) snackbarMessage = null
        }

        val ext = LocalP5rColors.current

        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            floatingActionButton = {
                when (activeNavTab) {
                    0 -> {
                        val fabMode = when (shaderState) {
                            is ShaderTranslationState.Translating -> "translating"
                            is ShaderTranslationState.Failed -> "failed"
                            ShaderTranslationState.Idle -> if (isReady) "ready" else "setup"
                        }
                        AnimatedContent(
                            targetState = fabMode,
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                }
                            },
                            label = "home_fab_morph"
                        ) { mode ->
                            when (mode) {
                                "translating" -> {
                                    ExtendedFloatingActionButton(
                                        onClick = { cancelShaderTranslation() },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = "Cancel",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(18.dp)
                                        )
                                    )
                                }
                                "failed" -> {
                                    ExtendedFloatingActionButton(
                                        onClick = { prepare() },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = "Retry",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        },
                                        containerColor = ext.heroFabBg,
                                        contentColor = Color.White,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                }
                                "ready" -> {
                                    ExtendedFloatingActionButton(
                                        onClick = { onPlayClick() },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.SportsEsports,
                                                contentDescription = null
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = "Play",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        },
                                        containerColor = ext.heroFabBg,
                                        contentColor = Color.White,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                }
                                else -> {
                                    val (fabIcon, fabText) = when {
                                        !storageGranted -> Icons.Rounded.FolderOpen to "Grant access"
                                        gameUri() != null && !gameReadableState -> Icons.Outlined.Description to "Choose game"
                                        gameUri() != null && !hasKeys() -> Icons.Outlined.Key to "Choose keys"
                                        !hasData() -> Icons.Outlined.Description to "Choose game"
                                        else -> Icons.Rounded.Tune to "Setup needed"
                                    }
                                    ExtendedFloatingActionButton(
                                        onClick = { onPlayClick() },
                                        icon = {
                                            Icon(
                                                imageVector = fabIcon,
                                                contentDescription = null
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = fabText,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        },
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        if (!isTranslating) {
                            FloatingActionButton(
                                onClick = {
                                    if (!hasAccess()) askAccess()
                                    else pickModZipLauncher.launch(openDocIntent("*/*"))
                                },
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Import mod ZIP")
                            }
                        }
                    }
                }
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState)
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    val selectedTab = activeNavTab
                    navItems.forEachIndexed { idx, item ->
                        PillClippedNavBarItem(
                            selected = selectedTab == idx,
                            onClick = { onSelectTab(idx) },
                            selectedIcon = item.selectedIcon,
                            unselectedIcon = item.unselectedIcon,
                            label = item.shortLabel,
                            reducedMotion = reducedMotion
                        )
                    }
                }
            }
        ) { innerPadding ->
            val safePadding = WindowInsets.safeDrawing.asPaddingValues()
            val startPad = safePadding.calculateStartPadding(layoutDirection)
            val endPad = safePadding.calculateEndPadding(layoutDirection)
            val topPad = safePadding.calculateTopPadding()
            val bottomInset = innerPadding.calculateBottomPadding()
            val bottomContentPadding = bottomInset + 24.dp

            TabPagerContent(
                pagerState = pagerState,
                isWide = false,
                topContentPadding = topPad + 12.dp,
                endContentPadding = endPad + 16.dp,
                bottomBarInset = bottomInset,
                bottomContentPadding = bottomContentPadding,
                settingsRoute = settingsRoute,
                onSettingsRouteChange = { settingsRoute = it },
                onSelectTab = onSelectTab,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = startPad)
                    .clipToBounds()
            )
        }

        // Save import source chooser dialog (stacked actions).
        if (showSaveImportDialog) {
            AlertDialog(
                onDismissRequest = { showSaveImportDialog = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(28.dp),
                title = {
                    Text(
                        "Import saves",
                        modifier = Modifier.semantics { heading() }
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Pick a ZIP file or a folder with Persona 5 Royal saves (the DATA01, DATA02... and SYSTEM folders, " +
                                    "as JKSV or Checkpoint export them, or the ZIP the Export button makes). Your current saves " +
                                    "are copied aside first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        ExpressivePrimaryButton(
                            text = "ZIP file",
                            onClick = {
                                showSaveImportDialog = false
                                val i = openDocIntent("*/*").apply {
                                    putExtra(
                                        Intent.EXTRA_MIME_TYPES,
                                        arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                                    )
                                }
                                pickZipLauncher.launch(i)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        FilledTonalButton(
                            onClick = {
                                showSaveImportDialog = false
                                pickFolderLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE))
                            },
                            shapes = ButtonDefaults.shapes(
                                shape = ActionButtonShape,
                                pressedShape = ActionButtonPressedShape
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Folder")
                        }
                        OutlinedButton(
                            onClick = { showSaveImportDialog = false },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Cancel")
                        }
                    }
                },
                confirmButton = {}
            )
        }

        pendingOtaDialog?.let { release ->
            val sizeMb = if (release.sizeBytes > 0) {
                String.format(Locale.US, " (%.1f MB)", release.sizeBytes / (1024.0 * 1024.0))
            } else {
                ""
            }
            AlertDialog(
                onDismissRequest = { pendingOtaDialog = null },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(28.dp),
                title = {
                    Text(
                        "Update available: ${release.tagName}",
                        modifier = Modifier.semantics { heading() }
                    )
                },
                text = {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .heightIn(max = 280.dp)
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "${release.apkName}$sizeMb",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            release.changelog.ifBlank { "No release notes provided." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    FilledTonalButton(
                        onClick = {
                            pendingOtaDialog = null
                            downloadAndInstallOta(release)
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Download & Install")
                    }
                },
                dismissButton = {
                    FilledTonalButton(
                        onClick = { pendingOtaDialog = null },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Later")
                    }
                }
            )
        }

        if (showPlayModeDialog) {
            val canExtract = gameUri() != null && gameReadableState && hasKeys() && storageGranted && !isTranslating
            AlertDialog(
                onDismissRequest = { showPlayModeDialog = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(28.dp),
                title = { Text("Play mode", modifier = Modifier.semantics { heading() }) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (installedAvailable) {
                                "Installed copy found in Android/data (${installedDir().path}). Choose whether to run from it or directly from your NSP/XCI."
                            } else {
                                "Direct mode runs straight from your .nsp/.xci with on-demand shaders (no extraction). Or extract to Android/data so you can delete the .nsp/.xci."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        FilledTonalButton(
                            onClick = {
                                showPlayModeDialog = false
                                prefs().edit().putString("play_mode", "direct").apply()
                                notifySnack("Play mode: Direct NSP/XCI")
                                refresh()
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(if (playMode != "installed") "Direct NSP/XCI (Active)" else "Use Direct NSP/XCI")
                        }
                        if (installedAvailable) {
                            FilledTonalButton(
                                onClick = {
                                    showPlayModeDialog = false
                                    prefs().edit().putString("play_mode", "installed").apply()
                                    notifySnack("Play mode: Installed (Android/data)")
                                    refresh()
                                },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text(if (playMode == "installed") "Installed in Android/data (Active)" else "Use Installed (Android/data)")
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                showPlayModeDialog = false
                                startInstallToAndroidData()
                            },
                            enabled = canExtract,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(if (installedAvailable) "Re-extract to Android/data" else "Extract to Android/data")
                        }
                        if (installedAvailable) {
                            TextButton(
                                onClick = {
                                    showPlayModeDialog = false
                                    busyMessage = "Removing installed files…"
                                    Thread {
                                        try { installedDir().deleteRecursively() } catch (_: Exception) {}
                                        prefs().edit().putString("play_mode", "direct").apply()
                                        runOnUiThread {
                                            busyMessage = null
                                            notifySnack("Removed installed copy from Android/data")
                                            refresh()
                                        }
                                    }.start()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Delete installed copy", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPlayModeDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }

        // Standard MD3E alert message dialog.
        activeMessage?.let { msg ->
            AlertDialog(
                onDismissRequest = { activeMessage = null },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(28.dp),
                title = { Text(msg.title, modifier = Modifier.semantics { heading() }) },
                text = { Text(msg.message, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                confirmButton = {
                    FilledTonalButton(
                        onClick = { activeMessage = null },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("OK")
                    }
                }
            )
        }

        busyMessage?.let { BusyDialog(it) }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun LaunchHeroCard(
        onOpenGraphics: () -> Unit,
        onOpenMods: () -> Unit
    ) {
        val ext = LocalP5rColors.current
        val enabledMods = remember(modList) { modList.count { it.enabled } }
        val fpsLabel = if (optionValue("NX_FPS_CAP") == "60") "60 FPS" else "30 FPS"
        val resLabel = optionLabel("RESOLUTION")
        val fsrOn = optionMap["NX_FSR"]?.isOn(picks["NX_FSR"] ?: 0) ?: false
        val coverBitmap = remember(heroCoverTick) {
            listOf(
                File(dataDir(), "hero_cover.jpg"),
                File(filesDir, "hero_cover.jpg"),
                File(filesDir, "hero_cover.png"),
                File(dataDir(), "cover.jpg"),
                File(dataDir(), "cover.png")
            ).firstOrNull { it.isFile && it.canRead() }?.let { f ->
                try {
                    BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF24060A),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 172.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF24060A), Color(0xFF380810))
                        )
                    )
            ) {
                if (coverBitmap != null) {
                    Box(modifier = Modifier.matchParentSize()) {
                        Image(
                            bitmap = coverBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.CenterEnd,
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.54f)
                                .align(Alignment.CenterEnd)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color(0xFF24060A).copy(alpha = 0.96f),
                                        0.45f to Color(0xFF380810).copy(alpha = 0.92f),
                                        0.68f to Color(0xFF380810).copy(alpha = 0.56f),
                                        1.0f to Color(0xFF1A0408).copy(alpha = 0.16f)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.58f to Color.Transparent,
                                        1.0f to Color.Black.copy(alpha = 0.56f)
                                    )
                                )
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawBehind {
                                val slash1 = Path().apply {
                                    moveTo(size.width * 0.58f, 0f)
                                    lineTo(size.width, 0f)
                                    lineTo(size.width, size.height)
                                    lineTo(size.width * 0.78f, size.height)
                                    close()
                                }
                                drawPath(slash1, color = ext.heroSlash)
                                val slash2 = Path().apply {
                                    moveTo(size.width * 0.74f, 0f)
                                    lineTo(size.width, 0f)
                                    lineTo(size.width, size.height * 0.62f)
                                    close()
                                }
                                drawPath(slash2, color = ext.heroSlashSecondary)
                            }
                    )
                }
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 172.dp)
                        .padding(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp)
                            ) {
                                Text(
                                    text = heroGameTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF8FAFC),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = heroGameSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val heroState = shaderState
                            val pillState = when (heroState) {
                                is ShaderTranslationState.Translating -> "translating"
                                is ShaderTranslationState.Failed -> "failed"
                                ShaderTranslationState.Idle -> if (isReady) "ready" else "setup"
                            }
                            val pillBg = if (pillState == "ready") {
                                Color(0xFF0D1410).copy(alpha = 0.72f)
                            } else {
                                Color(0xFF120608).copy(alpha = 0.72f)
                            }
                            val pillBorder = when (pillState) {
                                "ready" -> Color(0xFF4ADE80).copy(alpha = 0.28f)
                                "failed" -> Color(0xFFF87171).copy(alpha = 0.35f)
                                else -> Color.White.copy(alpha = 0.16f)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = pillBg,
                                border = BorderStroke(1.dp, pillBorder),
                                modifier = Modifier
                                    .align(Alignment.Top)
                                    .heightIn(min = 28.dp)
                            ) {
                                AnimatedContent(
                                    targetState = pillState,
                                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                    label = "hero_status_pill"
                                ) { stateKey ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        if (stateKey == "ready") {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color(0xFF4ADE80),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = when (stateKey) {
                                                "translating" -> "Translating"
                                                "failed" -> "Failed"
                                                "ready" -> "Ready"
                                                else -> "Setup needed"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFF8FAFC),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (shaderState is ShaderTranslationState.Idle && !isReady && statusMessage.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.heroStatusFg,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    val numFmt = remember { NumberFormat.getIntegerInstance() }
                    val bottomSlotKey = when (shaderState) {
                        is ShaderTranslationState.Translating -> "translating"
                        is ShaderTranslationState.Failed -> "failed"
                        ShaderTranslationState.Idle -> "chips"
                    }
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 38.dp)
                    ) {
                        AnimatedContent(
                            targetState = bottomSlotKey,
                            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                            label = "hero_bottom_slot"
                        ) { slot ->
                            when (slot) {
                                "translating" -> {
                                    val st = shaderState as? ShaderTranslationState.Translating
                                        ?: ShaderTranslationState.Translating()
                                    val progressLabel = when {
                                        st.phase == 2 && st.total > 0 ->
                                            "Extracting shaders · ${numFmt.format(st.done.coerceAtMost(st.total))} / ${numFmt.format(st.total)}"
                                        st.phase == 3 && st.total > 0 ->
                                            "Translating shaders · ${numFmt.format(st.done.coerceAtMost(st.total))} / ${numFmt.format(st.total)}"
                                        st.phase >= 4 -> "Finishing shaders…"
                                        else -> "Preparing shaders…"
                                    }
                                    val rawTarget = if (st.total > 0 && (st.phase == 2 || st.phase == 3)) {
                                        (st.done.toFloat() / st.total.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    val animatedProgress by animateFloatAsState(
                                        targetValue = rawTarget,
                                        animationSpec = tween(durationMillis = 260),
                                        label = "shader_progress"
                                    )
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = progressLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.heroStatusFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                                        )
                                        if (st.total > 0 && (st.phase == 2 || st.phase == 3)) {
                                            LinearProgressIndicator(
                                                progress = { animatedProgress },
                                                color = Color.White,
                                                trackColor = Color.White.copy(alpha = 0.25f),
                                                strokeCap = StrokeCap.Round,
                                                gapSize = 0.dp,
                                                drawStopIndicator = {},
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                            )
                                        } else {
                                            LinearProgressIndicator(
                                                color = Color.White,
                                                trackColor = Color.White.copy(alpha = 0.25f),
                                                strokeCap = StrokeCap.Round,
                                                gapSize = 0.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                            )
                                        }
                                    }
                                }
                                "failed" -> {
                                    val errMsg = (shaderState as? ShaderTranslationState.Failed)?.error
                                        ?: "Shader translation failed"
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.heroStatusFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                                    )
                                }
                                else -> {
                                    val dockItems = buildList {
                                        add(Triple(fpsLabel, Icons.Outlined.Bolt, onOpenGraphics))
                                        add(Triple(resLabel, Icons.Outlined.Tv, onOpenGraphics))
                                        if (fsrOn) {
                                            add(Triple("FSR 1.0", Icons.Outlined.AutoAwesome, onOpenGraphics))
                                        }
                                        add(
                                            Triple(
                                                "$enabledMods ${if (enabledMods == 1) "Mod" else "Mods"}",
                                                Icons.Outlined.Extension,
                                                onOpenMods
                                            )
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF100709).copy(alpha = 0.68f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 38.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp)
                                        ) {
                                            dockItems.forEachIndexed { idx, (label, icon, action) ->
                                                if (idx > 0) {
                                                    Text(
                                                        text = "·",
                                                        fontSize = 12.sp,
                                                        color = Color.White.copy(alpha = 0.32f),
                                                        maxLines = 1
                                                    )
                                                }
                                                HeroDockItem(
                                                    text = label,
                                                    icon = icon,
                                                    onClick = action
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun HeroDockItem(
        text: String,
        icon: ImageVector,
        onClick: () -> Unit
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFF8FAFC),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFF8FAFC),
                maxLines = 1,
                softWrap = false
            )
        }
    }

    @Composable
    private fun SystemEnvironmentCard() {
        val envInfo = remember {
            val vulkanFeat = packageManager.systemAvailableFeatures.firstOrNull {
                it.name == PackageManager.FEATURE_VULKAN_HARDWARE_VERSION
            }
            val vulkanVer = if (vulkanFeat != null && vulkanFeat.version != 0) {
                val major = vulkanFeat.version ushr 22
                val minor = (vulkanFeat.version ushr 12) and 0x3FF
                "$major.$minor"
            } else {
                "1.1+"
            }
            val socLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN } ?: Build.HARDWARE
            } else {
                Build.HARDWARE
            }
            val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
            val abiLabel = if (primaryAbi.contains("64")) "64-bit" else primaryAbi
            "Android ${Build.VERSION.RELEASE} · Vulkan $vulkanVer" to "$socLabel · $abiLabel · v${appVersionName()}"
        }
        SegmentedActionRow(
            icon = Icons.Outlined.Info,
            title = envInfo.first,
            subtitle = envInfo.second,
            index = 0,
            count = 1
        )
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun PermissionBannerCard() {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = LocalP5rColors.current.warnBg,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Grant all-files access first so settings can be saved.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalP5rColors.current.warnFg,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = { askAccess() },
                    shapes = ButtonDefaults.shapes(
                        shape = ActionButtonShape,
                        pressedShape = ActionButtonPressedShape
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Grant access")
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun TabPagerContent(
        pagerState: PagerState,
        isWide: Boolean,
        topContentPadding: Dp,
        endContentPadding: Dp,
        bottomBarInset: Dp,
        bottomContentPadding: Dp,
        settingsRoute: SettingsRoute,
        onSettingsRouteChange: (SettingsRoute) -> Unit,
        onSelectTab: (Int) -> Unit,
        modifier: Modifier = Modifier
    ) {
        val touchOn = optionMap["NX_TOUCH_SHOW"]?.isOn(picks["NX_TOUCH_SHOW"] ?: 0) ?: true
        val motionOn = optionMap["NX_MOTION_ENABLE"]?.isOn(picks["NX_MOTION_ENABLE"] ?: 1) ?: true
        val surfaceColor = MaterialTheme.colorScheme.surface
        val enabledMods = remember(modList) { modList.count { it.enabled } }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 2,
            modifier = modifier.clipToBounds()
        ) { tab ->
            when (tab) {
                0 -> {
                    val listState = rememberLazyListState()
                    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
                    val showBottomFade by remember(listState) { derivedStateOf { listState.canScrollForward } }
                    Scaffold(
                        containerColor = surfaceColor,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = {
                            MediumTopAppBar(
                                title = { Text("RoyaleRecomp") },
                                scrollBehavior = scrollBehavior,
                                windowInsets = TopAppBarDefaults.windowInsets,
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = surfaceColor,
                                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                    ) { innerTopPad ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(surfaceColor)
                                .clipToBounds()
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = endContentPadding,
                                    top = innerTopPad.calculateTopPadding() + 4.dp,
                                    bottom = bottomContentPadding + 96.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (!isWide) {
                                    item(key = "home_hero") {
                                        LaunchHeroCard(
                                            onOpenGraphics = {
                                                onSettingsRouteChange(SettingsRoute.DISPLAY)
                                                onSelectTab(2)
                                            },
                                            onOpenMods = { onSelectTab(1) }
                                        )
                                    }
                                }
                                item {
                                    SectionHeader(
                                        text = "Game status",
                                        topPadding = if (!isWide) 18.dp else 4.dp
                                    )
                                }
                                item(key = "home_game_file") {
                                    SegmentedActionRow(
                                        icon = Icons.Outlined.Description,
                                        title = "Game file (.nsp / .xci)",
                                        subtitle = gameSubtitle,
                                        enabled = !isTranslating,
                                        showChevron = true,
                                        onRowClick = { pickGameLauncher.launch(openDocIntent("*/*")) },
                                        index = 0,
                                        count = 7
                                    )
                                }
                                item(key = "home_update_file") {
                                    SegmentedActionRow(
                                        icon = Icons.Rounded.Build,
                                        title = "Update file (1.0.2 .nsp, optional)",
                                        subtitle = updateSubtitle,
                                        enabled = !isTranslating,
                                        showChevron = true,
                                        onRowClick = {
                                            if (updateUri() != null) {
                                                prefs().edit().remove("update_uri").remove("update_name").apply()
                                                notifySnack("Update removed (using base 1.0.0)")
                                                refresh()
                                            } else {
                                                pickUpdateLauncher.launch(openDocIntent("*/*"))
                                            }
                                        },
                                        index = 1,
                                        count = 7
                                    )
                                }
                                item(key = "home_keys") {
                                    SegmentedActionRow(
                                        icon = Icons.Outlined.Key,
                                        title = "Keys (prod.keys)",
                                        subtitle = keysSubtitle,
                                        enabled = !isTranslating,
                                        showChevron = true,
                                        onRowClick = { pickKeysLauncher.launch(openDocIntent("*/*", multiple = true)) },
                                        index = 2,
                                        count = 7
                                    )
                                }
                                item(key = "home_play_mode") {
                                    val modeSub = when {
                                        installedAvailable && playMode == "installed" ->
                                            "Installed in Android/data (tap to switch or remove)"
                                        installedAvailable ->
                                            "Direct NSP/XCI · Installed copy in Android/data"
                                        else ->
                                            "Direct NSP/XCI · Tap to extract to Android/data"
                                    }
                                    SegmentedActionRow(
                                        icon = Icons.Rounded.Tune,
                                        title = "Play mode",
                                        subtitle = modeSub,
                                        enabled = !isTranslating,
                                        showChevron = true,
                                        onRowClick = { showPlayModeDialog = true },
                                        index = 3,
                                        count = 7
                                    )
                                }
                                item(key = "home_driver") {
                                    SegmentedActionRow(
                                        icon = Icons.Outlined.Memory,
                                        title = "GPU driver",
                                        subtitle = driverSubtitle,
                                        enabled = !isTranslating,
                                        showChevron = true,
                                        onRowClick = {
                                            onSettingsRouteChange(SettingsRoute.DATA)
                                            onSelectTab(2)
                                        },
                                        index = 4,
                                        count = 7
                                    )
                                }
                                item(key = "home_mods") {
                                    val modsSub = when {
                                        !storageGranted -> "Grant storage access to scan mods"
                                        modList.isEmpty() -> "No mods installed"
                                        else -> "$enabledMods of ${modList.size} mods active"
                                    }
                                    SegmentedActionRow(
                                        icon = Icons.Outlined.Extension,
                                        title = "Active mods",
                                        subtitle = modsSub,
                                        enabled = !isTranslating,
                                        showChevron = true,
                                        onRowClick = { onSelectTab(1) },
                                        index = 5,
                                        count = 7
                                    )
                                }
                                item(key = "home_shortcut") {
                                    SegmentedActionRow(
                                        icon = Icons.Outlined.AddToHomeScreen,
                                        title = "Home-screen shortcut",
                                        subtitle = "Create shortcut with custom icon",
                                        showChevron = true,
                                        onRowClick = { pickIconLauncher.launch(openDocIntent("image/*")) },
                                        index = 6,
                                        count = 7
                                    )
                                }
                                if (!isWide) {
                                    item { SectionHeader("System & environment") }
                                    item(key = "home_system_env") { SystemEnvironmentCard() }
                                }
                            }
                            BottomScrollFade(showBottomFade, isWide, bottomBarInset, surfaceColor, Modifier.align(Alignment.BottomCenter))
                        }
                    }
                }
                1 -> {
                    val listState = rememberLazyListState()
                    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
                    val showBottomFade by remember(listState) { derivedStateOf { listState.canScrollForward } }
                    val density = LocalDensity.current
                    val haptics = LocalHapticFeedback.current
                    val itemSpacingPx = with(density) { 2.dp.toPx() }
                    val shadowPx = with(density) { 12.dp.toPx() }
                    val edgeZonePx = with(density) { 72.dp.toPx() }
                    val maxScrollPxPerSec = with(density) { 760.dp.toPx() }

                    var activeDragList by remember { mutableStateOf<List<ModManager.ModItem>?>(null) }
                    var draggingId by remember { mutableStateOf<String?>(null) }
                    var dragOffsetY by remember { mutableStateOf(0f) }
                    val displayedMods = activeDragList ?: modList

                    fun trySwapDraggedItem() {
                        val dragId = draggingId ?: return
                        val list = activeDragList ?: return
                        val curIdx = list.indexOfFirst { it.id == dragId }
                        if (curIdx < 0) return
                        val visible = listState.layoutInfo.visibleItemsInfo
                        val draggedInfo = visible.firstOrNull { it.key == "mod_$dragId" } ?: return
                        val draggedCenterY = draggedInfo.offset + dragOffsetY + draggedInfo.size / 2f

                        if (curIdx > 0) {
                            val prevMod = list[curIdx - 1]
                            val prevInfo = visible.firstOrNull { it.key == "mod_${prevMod.id}" }
                            if (prevInfo != null) {
                                val prevMid = prevInfo.offset + prevInfo.size / 2f
                                if (draggedCenterY < prevMid) {
                                    val mutable = list.toMutableList()
                                    val item = mutable.removeAt(curIdx)
                                    mutable.add(curIdx - 1, item)
                                    activeDragList = mutable
                                    dragOffsetY += prevInfo.size + itemSpacingPx
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    return
                                }
                            }
                        }
                        if (curIdx < list.lastIndex) {
                            val nextMod = list[curIdx + 1]
                            val nextInfo = visible.firstOrNull { it.key == "mod_${nextMod.id}" }
                            if (nextInfo != null) {
                                val nextMid = nextInfo.offset + nextInfo.size / 2f
                                if (draggedCenterY > nextMid) {
                                    val mutable = list.toMutableList()
                                    val item = mutable.removeAt(curIdx)
                                    mutable.add(curIdx + 1, item)
                                    activeDragList = mutable
                                    dragOffsetY -= nextInfo.size + itemSpacingPx
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    }

                    LaunchedEffect(draggingId) {
                        val dragId = draggingId ?: return@LaunchedEffect
                        var lastNanos = 0L
                        while (draggingId == dragId) {
                            withFrameNanos { frameNanos ->
                                val dt = if (lastNanos == 0L) 0f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                                lastNanos = frameNanos
                                val layout = listState.layoutInfo
                                val draggedInfo = layout.visibleItemsInfo.firstOrNull { it.key == "mod_$dragId" }
                                if (draggedInfo != null && dt > 0f) {
                                    val centerY = draggedInfo.offset + dragOffsetY + draggedInfo.size / 2f
                                    val vpTop = layout.viewportStartOffset.toFloat()
                                    val vpBottom = layout.viewportEndOffset.toFloat()
                                    val scrollDelta = when {
                                        centerY < vpTop + edgeZonePx && listState.canScrollBackward -> {
                                            val proximity = ((vpTop + edgeZonePx - centerY) / edgeZonePx).coerceIn(0f, 1f)
                                            -maxScrollPxPerSec * proximity * dt
                                        }
                                        centerY > vpBottom - edgeZonePx && listState.canScrollForward -> {
                                            val proximity = ((centerY - (vpBottom - edgeZonePx)) / edgeZonePx).coerceIn(0f, 1f)
                                            maxScrollPxPerSec * proximity * dt
                                        }
                                        else -> 0f
                                    }
                                    if (scrollDelta != 0f) {
                                        val consumed = listState.dispatchRawDelta(scrollDelta)
                                        dragOffsetY += consumed
                                        trySwapDraggedItem()
                                    }
                                }
                            }
                        }
                    }

                    val cpkFiles = displayedMods.sumOf { it.looseCpkFiles }
                    val totalFiles = displayedMods.sumOf { it.totalModFiles }
                    val runOverrides = modLastRun?.activeCpkOverrides ?: 0
                    val displayedEnabled = displayedMods.count { it.enabled }
                    val summaryCounts = buildString {
                        if (displayedMods.isEmpty()) {
                            append("Place Aemulus / Reloaded-II mods or import a .zip")
                        } else {
                            append("$cpkFiles CPK ${if (cpkFiles == 1) "file" else "files"}")
                            if (totalFiles > cpkFiles) append(" · ${totalFiles - cpkFiles} RomFS/ExeFS")
                            if (!modsModifiedSinceRun && modLastRun != null) {
                                append(" · $runOverrides overrides")
                            } else if (modsModifiedSinceRun) {
                                append(" · Changes apply on next launch")
                            }
                        }
                    }
                    var selectedModForSheet by remember { mutableStateOf<ModManager.ModItem?>(null) }
                    var pendingDeleteMod by remember { mutableStateOf<ModManager.ModItem?>(null) }

                    Scaffold(
                        containerColor = surfaceColor,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = {
                            LargeTopAppBar(
                                title = { Text("Mods") },
                                scrollBehavior = scrollBehavior,
                                windowInsets = TopAppBarDefaults.windowInsets,
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = surfaceColor,
                                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                    ) { innerTopPad ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(surfaceColor)
                                .clipToBounds()
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = endContentPadding,
                                    top = innerTopPad.calculateTopPadding() + 4.dp,
                                    bottom = bottomContentPadding + 96.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item(key = "mods_summary_card") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(18.dp)
                                        ) {
                                            Text(
                                                text = if (displayedMods.isEmpty()) {
                                                    "No mods installed"
                                                } else {
                                                    "$displayedEnabled of ${displayedMods.size} mods active"
                                                },
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = summaryCounts,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Internal storage/$DATA/mods/",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = LocalP5rColors.current.disabledText,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                            Spacer(Modifier.height(14.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                OutlinedButton(
                                                    onClick = { refresh() },
                                                    enabled = storageGranted && !isScanningMods && !isTranslating,
                                                    shape = ActionButtonShape,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                                    modifier = Modifier.heightIn(min = 44.dp)
                                                ) {
                                                    Text("Refresh", style = MaterialTheme.typography.labelLarge)
                                                }
                                                if (displayedMods.isNotEmpty()) {
                                                    val allOn = displayedEnabled == displayedMods.size
                                                    FilledTonalButton(
                                                        onClick = { setAllMods(!allOn) },
                                                        enabled = storageGranted && !isScanningMods && !isTranslating,
                                                        shape = ActionButtonShape,
                                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                                        modifier = Modifier.heightIn(min = 44.dp)
                                                    ) {
                                                        Text(
                                                            text = if (allOn) "Disable all" else "Enable all",
                                                            style = MaterialTheme.typography.labelLarge
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (displayedMods.isNotEmpty()) {
                                    item(key = "mods_load_order_header") { SectionHeader("Load order") }
                                    displayedMods.forEachIndexed { idx, mod ->
                                        item(key = "mod_${mod.id}") {
                                            val isDragging = draggingId == mod.id
                                            val warning = when {
                                                storageGranted && mod.totalModFiles == 0 -> "Empty"
                                                mod.enabled && mod.conflictCount > 0 ->
                                                    "${mod.conflictCount} ${if (mod.conflictCount == 1) "conflict" else "conflicts"}"
                                                else -> null
                                            }
                                            val rowMod = if (isDragging) {
                                                Modifier
                                                    .zIndex(1f)
                                                    .graphicsLayer {
                                                        translationY = dragOffsetY
                                                        scaleX = 1.02f
                                                        scaleY = 1.02f
                                                        shadowElevation = shadowPx
                                                    }
                                            } else {
                                                Modifier.animateItem()
                                            }
                                            val dragMod = Modifier.pointerInput(mod.id, storageGranted, isTranslating) {
                                                if (!storageGranted || isTranslating) return@pointerInput
                                                detectDragGestures(
                                                    onDragStart = {
                                                        activeDragList = modList
                                                        draggingId = mod.id
                                                        dragOffsetY = 0f
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    },
                                                    onDragEnd = {
                                                        activeDragList?.let { persistModOrder(it) }
                                                        activeDragList = null
                                                        draggingId = null
                                                        dragOffsetY = 0f
                                                    },
                                                    onDragCancel = {
                                                        activeDragList?.let { persistModOrder(it) }
                                                        activeDragList = null
                                                        draggingId = null
                                                        dragOffsetY = 0f
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffsetY += dragAmount.y
                                                        trySwapDraggedItem()
                                                    }
                                                )
                                            }
                                            SegmentedModRow(
                                                mod = mod,
                                                priorityRank = idx + 1,
                                                index = idx,
                                                count = displayedMods.size,
                                                enabled = storageGranted && !isTranslating,
                                                warningText = warning,
                                                canMoveUp = idx > 0,
                                                canMoveDown = idx < displayedMods.lastIndex,
                                                onToggle = { on -> toggleMod(mod.id, on) },
                                                onMoveUp = { moveMod(idx, -1) },
                                                onMoveDown = { moveMod(idx, +1) },
                                                onOpenDetails = { selectedModForSheet = mod },
                                                rowModifier = rowMod,
                                                dragHandleModifier = dragMod,
                                                isDragging = isDragging
                                            )
                                        }
                                    }
                                }
                            }
                            BottomScrollFade(showBottomFade, isWide, bottomBarInset, surfaceColor, Modifier.align(Alignment.BottomCenter))
                        }
                    }

                    selectedModForSheet?.let { sheetMod ->
                        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                        ModalBottomSheet(
                            onDismissRequest = { selectedModForSheet = null },
                            sheetState = sheetState,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .padding(bottom = 28.dp)
                            ) {
                                Text(
                                    text = sheetMod.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.semantics { heading() }
                                )
                                val authorVer = buildList {
                                    if (sheetMod.author.isNotBlank()) add("By ${sheetMod.author}")
                                    if (sheetMod.version.isNotBlank()) {
                                        val v = sheetMod.version.trim()
                                        add(if (v.startsWith("v", ignoreCase = true)) v else "v$v")
                                    }
                                }.joinToString(" · ")
                                if (authorVer.isNotEmpty()) {
                                    Text(
                                        text = authorVer,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Mod ID: ${sheetMod.id}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Internal storage/$DATA/mods/${sheetMod.id}/",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = sheetMod.summaryLine(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (sheetMod.enabled && sheetMod.conflictCount > 0) {
                                        Text(
                                            text = "${sheetMod.conflictCount} file ${if (sheetMod.conflictCount == 1) "conflict" else "conflicts"} with another enabled mod",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = LocalP5rColors.current.warnFg
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = {
                                        val modToDelete = sheetMod
                                        selectedModForSheet = null
                                        pendingDeleteMod = modToDelete
                                    },
                                    enabled = storageGranted && !isScanningMods && !isTranslating,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    shape = ActionButtonShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Delete mod", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    pendingDeleteMod?.let { modToDelete ->
                        AlertDialog(
                            onDismissRequest = { pendingDeleteMod = null },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(28.dp),
                            title = {
                                Text(
                                    text = "Delete mod?",
                                    modifier = Modifier.semantics { heading() }
                                )
                            },
                            text = {
                                Text(
                                    text = "Remove \"${modToDelete.displayName}\" and its files from Internal storage/$DATA/mods/${modToDelete.id}/? This cannot be undone.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        pendingDeleteMod = null
                                        deleteMod(modToDelete)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Delete")
                                }
                            },
                            dismissButton = {
                                OutlinedButton(
                                    onClick = { pendingDeleteMod = null },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                }
                2 -> {
                    AnimatedContent(
                        targetState = settingsRoute,
                        transitionSpec = {
                            val forward = targetState != SettingsRoute.ROOT
                            (slideInHorizontally(tween(220)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(180)))
                                .togetherWith(slideOutHorizontally(tween(200)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(150)))
                        },
                        label = "settingsSubScreen",
                        modifier = Modifier
                            .fillMaxSize()
                            .background(surfaceColor)
                            .clipToBounds()
                    ) { route ->
                        val listState = rememberLazyListState()
                        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
                        val showBottomFade by remember(listState) { derivedStateOf { listState.canScrollForward } }
                        val barTitle = when (route) {
                            SettingsRoute.ROOT -> "Settings"
                            SettingsRoute.DISPLAY -> "Resolution & Graphics"
                            SettingsRoute.CONTROLS -> "Touch & Six-axis motion"
                            SettingsRoute.DATA -> "Data & Saves"
                        }

                        val hasResetAction = route == SettingsRoute.DISPLAY || route == SettingsRoute.CONTROLS
                        var showSettingsOverflow by remember(route) { mutableStateOf(false) }
                        var confirmResetRoute by remember(route) { mutableStateOf<SettingsRoute?>(null) }

                        Scaffold(
                            containerColor = surfaceColor,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            topBar = {
                                if (route == SettingsRoute.ROOT) {
                                    LargeTopAppBar(
                                        title = { Text(barTitle) },
                                        scrollBehavior = scrollBehavior,
                                        windowInsets = TopAppBarDefaults.windowInsets,
                                        colors = TopAppBarDefaults.topAppBarColors(
                                            containerColor = surfaceColor,
                                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                    )
                                } else {
                                    MediumTopAppBar(
                                        title = { Text(barTitle) },
                                        navigationIcon = {
                                            IconButton(onClick = { onSettingsRouteChange(SettingsRoute.ROOT) }) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                    contentDescription = "Back"
                                                )
                                            }
                                        },
                                        actions = {
                                            if (hasResetAction) {
                                                Box {
                                                    IconButton(onClick = { showSettingsOverflow = true }) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.MoreVert,
                                                            contentDescription = "More options"
                                                        )
                                                    }
                                                    DropdownMenu(
                                                        expanded = showSettingsOverflow,
                                                        onDismissRequest = { showSettingsOverflow = false },
                                                        shape = RoundedCornerShape(16.dp),
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                                    ) {
                                                        DropdownMenuItem(
                                                            text = { Text("Reset to defaults") },
                                                            enabled = storageGranted,
                                                            onClick = {
                                                                showSettingsOverflow = false
                                                                confirmResetRoute = route
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        scrollBehavior = scrollBehavior,
                                        windowInsets = TopAppBarDefaults.windowInsets,
                                        colors = TopAppBarDefaults.topAppBarColors(
                                            containerColor = surfaceColor,
                                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(scrollBehavior.nestedScrollConnection)
                        ) { innerTopPad ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(surfaceColor)
                                    .clipToBounds()
                            ) {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = endContentPadding,
                                        top = innerTopPad.calculateTopPadding() + 4.dp,
                                        bottom = bottomContentPadding
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    when (route) {
                                        SettingsRoute.ROOT -> {
                                            if (!storageGranted) {
                                                item(key = "settings_perm") { PermissionBannerCard() }
                                            }
                                            item {
                                                SectionHeader(
                                                    text = "Display",
                                                    topPadding = 6.dp
                                                )
                                            }
                                            item(key = "settings_theme") {
                                                SegmentedDropdownRow(
                                                    icon = Icons.Rounded.Palette,
                                                    title = "App theme",
                                                    labels = listOf("Dark", "Light", "System default"),
                                                    selectedIndex = themeMode.ordinal,
                                                    index = 0,
                                                    count = 4,
                                                    onSelect = { idx ->
                                                        val chosen = AppThemeMode.entries[idx]
                                                        themeMode = chosen
                                                        AppThemeMode.save(this@Launcher, chosen)
                                                    }
                                                )
                                            }
                                            item(key = "settings_res_gfx_nav") {
                                                val resVal = optionLabel("RESOLUTION")
                                                val gfxVal = optionLabel("GRAPHICS")
                                                val fpsVal = if (optionValue("NX_FPS_CAP") == "60") "60 fps" else "30 fps"
                                                SegmentedActionRow(
                                                    icon = Icons.Rounded.DisplaySettings,
                                                    title = "Resolution & Graphics",
                                                    subtitle = "$resVal · $gfxVal · $fpsVal",
                                                    showChevron = true,
                                                    onRowClick = { onSettingsRouteChange(SettingsRoute.DISPLAY) },
                                                    index = 1,
                                                    count = 4
                                                )
                                            }
                                            item(key = "settings_fsr") {
                                                OptionSegmentedRow(
                                                    key = "NX_FSR",
                                                    icon = Icons.Rounded.HighQuality,
                                                    subtitleOverride = "Upscale game output cleanly",
                                                    enabled = storageGranted,
                                                    index = 2,
                                                    count = 4
                                                )
                                            }
                                            item(key = "settings_skip_intro") {
                                                OptionSegmentedRow(
                                                    key = "NX_SKIP_INTRO",
                                                    icon = Icons.Rounded.FastForward,
                                                    subtitleOverride = "Jump straight to the title screen",
                                                    enabled = storageGranted,
                                                    index = 3,
                                                    count = 4
                                                )
                                            }

                                            item { SectionHeader("Controls & Motion") }
                                            item(key = "settings_touch_show") {
                                                OptionSegmentedRow(
                                                    key = "NX_TOUCH_SHOW",
                                                    icon = Icons.Rounded.TouchApp,
                                                    subtitleOverride = "Show and respond to touch controls",
                                                    enabled = storageGranted,
                                                    index = 0,
                                                    count = 2
                                                )
                                            }
                                            item(key = "settings_controls_nav") {
                                                val srcLabel = when (optionValue("NX_MOTION_SOURCE")) {
                                                    "1" -> "Device"
                                                    "2" -> "Bluetooth"
                                                    "3" -> "Virtual"
                                                    else -> "Auto"
                                                }
                                                val sensLabel = optionLabel("NX_MOTION_SENSITIVITY")
                                                val motionSummary = if (motionOn) {
                                                    "$srcLabel · $sensLabel sensitivity"
                                                } else {
                                                    "Touch layout · Motion off"
                                                }
                                                SegmentedActionRow(
                                                    icon = Icons.Rounded.Sensors,
                                                    title = "Touch & Six-axis motion",
                                                    subtitle = motionSummary,
                                                    showChevron = true,
                                                    onRowClick = { onSettingsRouteChange(SettingsRoute.CONTROLS) },
                                                    index = 1,
                                                    count = 2
                                                )
                                            }

                                            item { SectionHeader("Data & Saves") }
                                            item(key = "settings_data_nav") {
                                                SegmentedActionRow(
                                                    icon = Icons.Rounded.Save,
                                                    title = "Saves & Debug logs",
                                                    subtitle = "$savesSubtitle · Export logs",
                                                    showChevron = true,
                                                    onRowClick = { onSettingsRouteChange(SettingsRoute.DATA) },
                                                    index = 0,
                                                    count = 2
                                                )
                                            }
                                            item(key = "settings_ota") {
                                                val currentVer = remember { appVersionName() }
                                                val (otaSub, otaBtn, otaEnabled) = when (val st = otaState) {
                                                    is OtaState.Idle -> Triple("Current: v$currentVer", "Check", true)
                                                    is OtaState.Checking -> Triple("Current: v$currentVer · Checking…", "Checking…", false)
                                                    is OtaState.UpToDate -> Triple("Current: v$currentVer · Up to date", "Check", true)
                                                    is OtaState.Available -> Triple("Current: v$currentVer · ${st.release.tagName} available", "Update", true)
                                                    is OtaState.Downloading -> Triple("Downloading ${st.release.tagName} (${st.progressPct}%)", "${st.progressPct}%", false)
                                                    is OtaState.Error -> Triple("Current: v$currentVer · ${st.message}", "Retry", true)
                                                }
                                                SegmentedActionRow(
                                                    icon = Icons.Rounded.SystemUpdate,
                                                    title = "App updates",
                                                    subtitle = otaSub,
                                                    primaryLabel = otaBtn,
                                                    primaryEnabled = otaEnabled,
                                                    onPrimaryClick = {
                                                        when (val st = otaState) {
                                                            is OtaState.Available -> pendingOtaDialog = st.release
                                                            else -> checkOtaUpdates(interactive = true)
                                                        }
                                                    },
                                                    index = 1,
                                                    count = 2
                                                )
                                            }
                                        }
                                        SettingsRoute.DISPLAY -> {
                                            item { SectionHeader("Output", topPadding = 6.dp) }
                                            item(key = "sub_res") {
                                                OptionSegmentedRow("RESOLUTION", Icons.Rounded.AspectRatio, enabled = storageGranted, index = 0, count = 5)
                                            }
                                            item(key = "sub_hud") {
                                                OptionSegmentedRow("NX_HUD_1080", Icons.Rounded.Tv, enabled = storageGranted, index = 1, count = 5)
                                            }
                                            item(key = "sub_gfx") {
                                                OptionSegmentedRow("GRAPHICS", Icons.Rounded.HighQuality, titleOverride = "Graphics quality", enabled = storageGranted, index = 2, count = 5)
                                            }
                                            item(key = "sub_fps") {
                                                OptionSegmentedRow("NX_FPS_CAP", Icons.Rounded.Speed, enabled = storageGranted, index = 3, count = 5)
                                            }
                                            item(key = "sub_shadows") {
                                                OptionSegmentedRow("NX_SHADOWS", Icons.Rounded.BrightnessMedium, enabled = storageGranted, index = 4, count = 5)
                                            }
                                            item { SectionHeader("Effects & Performance") }
                                            item(key = "sub_stretch") {
                                                OptionSegmentedRow("NX_STRETCH", Icons.Rounded.OpenWith, enabled = storageGranted, index = 0, count = 5)
                                            }
                                            item(key = "sub_dist_cull") {
                                                OptionSegmentedRow("NX_P5R_DIST_CULL", Icons.Rounded.Tune, enabled = storageGranted, index = 1, count = 5)
                                            }
                                            item(key = "sub_crowd") {
                                                OptionSegmentedRow("NX_NO_CROWD", Icons.Rounded.Groups, enabled = storageGranted, index = 2, count = 5)
                                            }
                                            item(key = "sub_bloom") {
                                                OptionSegmentedRow("NX_DISABLE_BLOOM", Icons.Rounded.WbSunny, enabled = storageGranted, index = 3, count = 5)
                                            }
                                            item(key = "sub_show_fps") {
                                                OptionSegmentedRow("NX_SHOW_FPS", Icons.Rounded.Timer, enabled = storageGranted, index = 4, count = 5)
                                            }
                                            val hudOn = optionMap["NX_SHOW_FPS"]?.isOn(picks["NX_SHOW_FPS"] ?: 0) ?: false
                                            if (hudOn) {
                                                item(key = "sub_hud_pos") {
                                                    OptionSegmentedRow("NX_HUD_POS", Icons.Rounded.OpenWith, enabled = storageGranted, index = 0, count = 1)
                                                }
                                            }
                                        }
                                        SettingsRoute.CONTROLS -> {
                                            item { SectionHeader("Touch layout", topPadding = 6.dp) }
                                            item(key = "sub_touch_hide") {
                                                OptionSegmentedRow("NX_TOUCH_HIDE", Icons.Rounded.VisibilityOff, enabled = storageGranted && touchOn, index = 0, count = 6)
                                            }
                                            item(key = "sub_touch_size") {
                                                OptionSegmentedRow("NX_TOUCH_SIZE", Icons.Rounded.FormatSize, enabled = storageGranted && touchOn, index = 1, count = 6)
                                            }
                                            item(key = "sub_touch_opacity") {
                                                OptionSegmentedRow("NX_TOUCH_OPACITY", Icons.Rounded.Opacity, enabled = storageGranted && touchOn, index = 2, count = 6)
                                            }
                                            item(key = "sub_controls_pos") {
                                                SegmentedActionRow(
                                                    icon = Icons.Rounded.OpenWith,
                                                    title = "Controls position",
                                                    subtitle = "Move and resize individual touch buttons",
                                                    primaryLabel = "Move",
                                                    primaryOutlined = true,
                                                    primaryEnabled = storageGranted && touchOn,
                                                    onPrimaryClick = {
                                                        if (!hasAccess()) askAccess()
                                                        else {
                                                            save()
                                                            controlsEditorLauncher.launch(Intent(this@Launcher, ControlsEditor::class.java))
                                                        }
                                                    },
                                                    enabled = storageGranted && touchOn,
                                                    index = 3,
                                                    count = 6
                                                )
                                            }
                                            item(key = "sub_stick_sens") {
                                                OptionSegmentedRow("NX_STICK_SENSITIVITY", Icons.Rounded.Gamepad, enabled = storageGranted && touchOn, index = 4, count = 6)
                                            }
                                            item(key = "sub_cam_sens") {
                                                OptionSegmentedRow("NX_CAMERA_SENSITIVITY", Icons.Rounded.ScreenRotation, enabled = storageGranted && touchOn, index = 5, count = 6)
                                            }
                                            item { SectionHeader("Gamepad") }
                                            item(key = "sub_gamepad_layout") {
                                                OptionSegmentedRow("NX_GAMEPAD_LAYOUT", Icons.Rounded.SportsEsports, enabled = storageGranted, index = 0, count = 1)
                                            }
                                            item { SectionHeader("Six-axis motion") }
                                            item(key = "sub_motion_enable") {
                                                OptionSegmentedRow("NX_MOTION_ENABLE", Icons.Rounded.Sensors, enabled = storageGranted, index = 0, count = 4)
                                            }
                                            item(key = "sub_motion_source") {
                                                OptionSegmentedRow(
                                                    key = "NX_MOTION_SOURCE",
                                                    icon = Icons.Rounded.Tune,
                                                    labelsOverride = listOf(
                                                        "Auto (Controller → Device)",
                                                        "Device sensors (Gyro + Accel)",
                                                        "Bluetooth controller gyro",
                                                        "Virtual (Stick / Touch drag)"
                                                    ),
                                                    enabled = storageGranted && motionOn,
                                                    index = 1,
                                                    count = 4
                                                )
                                            }
                                            item(key = "sub_motion_sens") {
                                                OptionSegmentedRow("NX_MOTION_SENSITIVITY", Icons.Rounded.Speed, enabled = storageGranted && motionOn, index = 2, count = 4)
                                            }
                                            item(key = "sub_motion_cal") {
                                                SegmentedActionRow(
                                                    icon = Icons.Rounded.MyLocation,
                                                    title = "Calibrate & recenter gyro",
                                                    subtitle = "Place device still · L3+R3 recenters in-game",
                                                    primaryLabel = if (calibratingMotion) "Calibrating…" else "Calibrate",
                                                    primaryEnabled = storageGranted && motionOn && !calibratingMotion,
                                                    onPrimaryClick = { calibrateMotionGyro() },
                                                    secondaryLabel = "Reset",
                                                    secondaryEnabled = storageGranted && motionOn && !calibratingMotion,
                                                    onSecondaryClick = { resetMotionCalibration() },
                                                    enabled = storageGranted && motionOn,
                                                    index = 3,
                                                    count = 4
                                                )
                                            }
                                        }
                                        SettingsRoute.DATA -> {
                                            item { SectionHeader("Saves & System", topPadding = 6.dp) }
                                            item(key = "sub_saves") {
                                                SegmentedActionRow(
                                                    icon = Icons.Rounded.Save,
                                                    title = "Saves",
                                                    subtitle = savesSubtitle,
                                                    primaryLabel = "Import",
                                                    onPrimaryClick = {
                                                        if (!hasAccess()) askAccess() else showSaveImportDialog = true
                                                    },
                                                    secondaryLabel = "Export",
                                                    secondaryEnabled = storageGranted && hasSaves,
                                                    onSecondaryClick = {
                                                        if (!hasAccess()) askAccess() else exportSaves()
                                                    },
                                                    index = 0,
                                                    count = 3
                                                )
                                            }
                                            item(key = "sub_driver") {
                                                SegmentedActionRow(
                                                    icon = Icons.Rounded.Memory,
                                                    title = "GPU driver",
                                                    subtitle = driverSubtitle,
                                                    enabled = !isTranslating,
                                                    primaryLabel = "Import",
                                                    onPrimaryClick = { pickDriverLauncher.launch(openDocIntent("*/*")) },
                                                    secondaryLabel = "Remove",
                                                    secondaryEnabled = hasCustomDriver && !isTranslating,
                                                    onSecondaryClick = { removeDriver() },
                                                    index = 1,
                                                    count = 3
                                                )
                                            }
                                            item(key = "sub_logs") {
                                                SegmentedActionRow(
                                                    icon = Icons.Rounded.BugReport,
                                                    title = "Debug logs",
                                                    subtitle = "Share runtime logs for troubleshooting",
                                                    primaryLabel = "Export logs",
                                                    onPrimaryClick = {
                                                        if (!hasAccess()) askAccess() else exportLogs()
                                                    },
                                                    index = 2,
                                                    count = 3
                                                )
                                            }
                                        }
                                    }
                                }
                                BottomScrollFade(showBottomFade, isWide, bottomBarInset, surfaceColor, Modifier.align(Alignment.BottomCenter))
                            }
                        }

                        confirmResetRoute?.let { resetTarget ->
                            val targetLabel = if (resetTarget == SettingsRoute.DISPLAY) {
                                "Resolution & Graphics"
                            } else {
                                "Touch & Six-axis motion"
                            }
                            AlertDialog(
                                onDismissRequest = { confirmResetRoute = null },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(28.dp),
                                title = {
                                    Text(
                                        text = "Reset $targetLabel?",
                                        modifier = Modifier.semantics { heading() }
                                    )
                                },
                                text = {
                                    Text(
                                        text = "Restore settings on this screen to their recommended defaults. Other preferences, mods, and game files will not be changed.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                confirmButton = {
                                    FilledTonalButton(
                                        onClick = {
                                            confirmResetRoute = null
                                            resetSettingsRoute(resetTarget)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Reset")
                                    }
                                },
                                dismissButton = {
                                    OutlinedButton(
                                        onClick = { confirmResetRoute = null },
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
        }
    }

    @Composable
    private fun SubScreenTopBar(title: String, onBack: () -> Unit) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
        }
    }

    @Composable
    private fun BottomScrollFade(
        visible: Boolean,
        isWide: Boolean,
        bottomBarInset: Dp,
        surfaceColor: Color,
        modifier: Modifier = Modifier
    ) {
        if (!visible) return
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = if (isWide) 0.dp else bottomBarInset)
                .height(if (isWide) 28.dp + bottomBarInset else 28.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, surfaceColor)
                    )
                )
        )
    }

    private fun optionValue(key: String): String {
        val def = optionMap[key] ?: return ""
        val pick = picks[key] ?: def.defaultPick
        return def.values.getOrElse(pick) { "" }
    }

    private fun optionLabel(key: String): String {
        val def = optionMap[key] ?: return ""
        val pick = picks[key] ?: def.defaultPick
        return def.labelAt(pick).replace("\n", " ")
    }

    @Composable
    private fun OptionSegmentedRow(
        key: String,
        icon: ImageVector,
        titleOverride: String? = null,
        subtitleOverride: String? = null,
        labelsOverride: List<String>? = null,
        enabled: Boolean = true,
        index: Int,
        count: Int
    ) {
        val def = optionMap[key] ?: return
        val pick = picks[key] ?: def.defaultPick
        val title = titleOverride ?: remember(key) { def.en }
        val sub = subtitleOverride ?: remember(key) { def.subtitleEn }
        val labels = labelsOverride ?: remember(key) { def.labels().map { it.replace("\n", " ") } }

        if (def.isSwitch) {
            SegmentedSwitchRow(
                icon = icon,
                title = title,
                subtitle = sub,
                checked = def.isOn(pick),
                enabled = enabled,
                index = index,
                count = count,
                onCheckedChange = { checked ->
                    picks[key] = def.pickFor(checked)
                    save()
                }
            )
        } else {
            SegmentedDropdownRow(
                icon = icon,
                title = title,
                subtitle = sub,
                labels = labels,
                selectedIndex = pick,
                enabled = enabled,
                index = index,
                count = count,
                onSelect = { selected ->
                    picks[key] = selected
                    save()
                }
            )
        }
    }

    private fun onPlayClick() {
        if (isTranslating) return
        if (!hasAccess()) {
            askAccess()
            return
        }
        if (useInstalledMode() || (hasInstalledGame() && (gameUri() == null || !gameReadableState))) {
            save()
            startActivity(gameIntent())
            return
        }
        if (gameUri() != null) {
            when {
                !gameReadableState -> pickGameLauncher.launch(openDocIntent("*/*"))
                !hasKeys() -> pickKeysLauncher.launch(openDocIntent("*/*", multiple = true))
                else -> launchGameActivity()
            }
            return
        }
        if (!hasData()) {
            pickGameLauncher.launch(openDocIntent("*/*"))
            return
        }
        val bad = wrongBuild()
        if (bad != null) {
            refresh()
            tell(
                "Build still incompatible",
                Lang.f("Internal storage/%s/exefs/main is not Persona 5 Royal 1.0.0 (build %s). Copy the exefs of the base game, without the update.", DATA, bad)
            )
            return
        }
        save()
        startActivity(gameIntent())
    }

    private fun refresh() {
        val gen = refreshGen.incrementAndGet()
        val access = hasAccess()
        storageGranted = access
        if (access) {
            ensureNomedia()
            load()
        }

        for (o in optionDefs) {
            var v = config[o.key]
            if (o.key == "NX_SHADOWS" && v == "1" && config["NX_SHADOW_SCALE"] == "0.5") {
                v = "low"
            }
            if (o.key == "RESOLUTION" && v == null) {
                val hh = config["NX_HANDHELD"]
                v = if (hh == "0") "1080p" else {
                    val r = config["resolution"]
                    when {
                        r != null && r.contains("360") -> "360p"
                        r != null && r.contains("480") -> "480p"
                        else -> "720p"
                    }
                }
            }
            val idx = if (v != null) o.values.indexOf(v) else -1
            if (idx >= 0) picks[o.key] = idx
        }

        val gn = gameName()
        gameSubtitle = if (gameUri() != null && gn.isNotEmpty()) gn else "Not selected"
        val un = updateName()
        updateSubtitle = if (updateUri() != null && un.isNotEmpty()) "$un (tap to clear)" else "None (base 1.0.0)"
        keysSubtitle = if (hasKeys()) "Installed" else "Missing"
        showDriver()
        if (access) isScanningMods = true
        else {
            modList = emptyList()
            modLastRun = null
            modsModifiedSinceRun = false
            isScanningMods = false
        }

        Thread {
            val readable = if (gameUri() != null) checkGameReadableBlocking() else false
            val isPrep = if (access && gameUri() != null) prepared() else false
            val dataPresent = if (access) hasData() else false
            val badBuild = if (access && dataPresent) wrongBuild() else null
            val modSnap = if (access) ModManager.scan() else null
            val saveDir = SaveFiles.saveDir()
            val slotCount = if (access && saveDir.isDirectory) {
                saveDir.listFiles()?.count { it.isDirectory && it.name.startsWith("DATA") } ?: 0
            } else 0
            val anySaveFiles = if (access && saveDir.isDirectory) {
                (saveDir.listFiles()?.any { it.isFile || (it.isDirectory && !(it.listFiles().isNullOrEmpty())) }) == true
            } else false
            val (metaTitle, metaSubtitle) = if (access) {
                val coverFile = File(dataDir(), "hero_cover.jpg")
                val metaFile = File(dataDir(), "game_meta.txt")
                val curUri = gameUri()
                if (readable && hasKeys() && curUri != null &&
                    (!coverFile.isFile || !metaFile.isFile) && controlExtractUri != curUri
                ) {
                    controlExtractUri = curUri
                    try {
                        contentResolver.openFileDescriptor(Uri.parse(curUri), "r")?.use { pfd ->
                            val tk = keysFile(this, "title.keys")
                            Importer.extractControl(
                                pfd.fd,
                                gameName(),
                                keysFile(this, "prod.keys").absolutePath,
                                if (tk.length() > 0) tk.absolutePath else "",
                                dataDir().absolutePath
                            )
                        }
                    } catch (_: Exception) {
                    }
                }
                if (metaFile.isFile && metaFile.canRead()) {
                    val m = readConfig(metaFile)
                    val t = m["title"].orEmpty().ifBlank { "Persona 5 Royal" }
                    val tid = m["title_id"].orEmpty().trim()
                    val v = m["version"].orEmpty().trim()
                    val sub = when {
                        tid.isNotEmpty() -> tid
                        v.isNotEmpty() -> "Nintendo Switch · v$v"
                        else -> "Nintendo Switch"
                    }
                    t to sub
                } else "Persona 5 Royal" to "Nintendo Switch"
            } else "Persona 5 Royal" to "Nintendo Switch"

            runOnUiThread {
                if (refreshGen.get() != gen || isFinishing || isDestroyed) return@runOnUiThread
                heroGameTitle = metaTitle
                heroGameSubtitle = metaSubtitle
                heroCoverTick++
                gameReadableState = readable
                hasSaves = anySaveFiles
                isScanningMods = false
                if (modSnap != null) {
                    modList = modSnap.mods
                    modLastRun = modSnap.lastRun
                    modsModifiedSinceRun = modSnap.manifestModifiedAfterRun
                }
                savesSubtitle = when {
                    !anySaveFiles -> "No saves yet"
                    slotCount == 1 -> "1 save slot"
                    slotCount > 1 -> Lang.f("%d save slots", slotCount)
                    else -> "System settings only"
                }

                shadersPrepared = isPrep
                val instReady = hasInstalledGame()
                installedAvailable = instReady
                playMode = prefs().getString("play_mode", "direct") ?: "direct"
                val runInstalled = (playMode == "installed" && instReady) || (instReady && (gameUri() == null || !readable))
                var ready = false
                when {
                    !access -> {
                        statusMessage = "All-files access is needed to read the game data."
                        playLabel = "Grant access"
                    }
                    runInstalled -> {
                        statusMessage = "Ready: Installed in Android/data (on-demand shaders)"
                        playLabel = "Play"
                        ready = true
                    }
                    gameUri() != null && !readable -> {
                        statusMessage = Lang.f("The game file can no longer be read (%s): choose it again.", gameName())
                        playLabel = "Choose the game"
                    }
                    gameUri() != null && !hasKeys() -> {
                        statusMessage = "Your prod.keys file is missing."
                        playLabel = "Choose prod.keys"
                    }
                    gameUri() != null -> {
                        val shaderNote = if (isPrep) "pre-translated shaders" else "on-demand shaders"
                        val updNote = if (updateUri() != null && updateName().isNotEmpty()) " + ${updateName()}" else ""
                        statusMessage = Lang.f("Ready: %s%s (%s)", gameName(), updNote, shaderNote)
                        playLabel = "Play"
                        ready = true
                    }
                    !dataPresent -> {
                        statusMessage = "Choose your game file (a Persona 5 Royal 1.0.0 .nsp or .xci) and your prod.keys."
                        playLabel = "Choose the game"
                    }
                    badBuild != null -> {
                        statusMessage = Lang.f("Internal storage/%s/exefs/main is not Persona 5 Royal 1.0.0 (build %s). Copy the exefs of the base game, without the update.", DATA, badBuild)
                        playLabel = "Look again"
                    }
                    else -> {
                        statusMessage = Lang.f("Data ready: %s", dataDir().path)
                        playLabel = "Play"
                        ready = true
                    }
                }
                isReady = ready
            }
        }.start()
    }

    private fun tell(title: String, message: String) {
        if (!isFinishing && !isDestroyed) activeMessage = DialogMessage(title, message)
    }

    private fun notifySnack(message: String) {
        if (!isFinishing && !isDestroyed) snackbarMessage = message
    }

    private fun onGamePicked(uri: Uri) {
        val name = displayName(uri)
        val lower = name.lowercase(Locale.ROOT)
        if (!lower.endsWith(".nsp") && !lower.endsWith(".xci")) {
            tell(
                "Not a game file",
                "Choose the base game's .nsp or .xci file (not the update's)."
            )
            return
        }
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
        }
        prefs().edit().putString("uri", uri.toString()).putString("name", name).apply()
    }

    private fun onUpdatePicked(uri: Uri) {
        val name = displayName(uri)
        val lower = name.lowercase(Locale.ROOT)
        if (!lower.endsWith(".nsp") && !lower.endsWith(".xci")) {
            tell(
                "Not an update file",
                "Choose the Persona 5 Royal 1.0.2 update .nsp file."
            )
            return
        }
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
        }
        prefs().edit().putString("update_uri", uri.toString()).putString("update_name", name).apply()
        notifySnack("Update selected: $name")
    }

    private fun onKeysPicked(data: Intent) {
        val uris = mutableListOf<Uri>()
        val clip = data.clipData
        if (clip != null) {
            for (k in 0 until clip.itemCount) uris.add(clip.getItemAt(k).uri)
        } else {
            data.data?.let { uris.add(it) }
        }
        if (uris.isEmpty()) {
            refresh()
            return
        }
        busyMessage = "Processing keys…"
        Thread {
            var installedAny = false
            for (uri in uris) {
                val name = displayName(uri).lowercase(Locale.ROOT)
                val target = if (name.contains("title")) "title.keys" else "prod.keys"
                try {
                    contentResolver.openInputStream(uri)?.use { inp ->
                        val buf = ByteArray(1 shl 20)
                        var n = 0
                        while (n < buf.size) {
                            val r = inp.read(buf, n, buf.size - n)
                            if (r <= 0) break
                            n += r
                        }
                        val text = String(buf, 0, n, Charsets.UTF_8)
                        if (target == "prod.keys" && !text.contains("header_key") && !text.contains("master_key_00")) {
                            return@use
                        }
                        val f = keysFile(this, target)
                        f.parentFile?.mkdirs()
                        FileOutputStream(f).use { it.write(buf, 0, n) }
                        installedAny = true
                    }
                } catch (_: Exception) {
                }
            }
            runOnUiThread {
                busyMessage = null
                refresh()
                if (!installedAny) {
                    tell(
                        "Not a keys file",
                        "That file has no keys (header_key). Choose your console's prod.keys."
                    )
                } else {
                    notifySnack("Keys installed")
                }
            }
        }.start()
    }

    private fun unbindImportService() {
        if (importBound) {
            try {
                unbindService(importConnection)
            } catch (_: Exception) {
            }
            importBound = false
        }
        importServiceMessenger = null
        try {
            stopService(Intent(this, ImportService::class.java))
        } catch (_: Exception) {
        }
    }

    private fun killImportWorkerProcess() {
        try {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
            val targetName = "$packageName:import"
            am.runningAppProcesses?.forEach { proc ->
                if (proc.processName == targetName) {
                    Process.killProcess(proc.pid)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun startInstallToAndroidData() {
        pendingImportMode = "install"
        prepare()
    }

    private fun prepare() {
        if (isTranslating) return
        if (!hasAccess()) {
            askAccess()
            return
        }
        shaderState = ShaderTranslationState.Translating(phase = 1, done = 0, total = 0)
        updateKeepScreenOn(true)
        val intent = Intent(this, ImportService::class.java)
        val bound = try {
            bindService(intent, importConnection, Context.BIND_AUTO_CREATE)
        } catch (_: Exception) {
            false
        }
        importBound = bound
        if (!bound) {
            updateKeepScreenOn(false)
            shaderState = ShaderTranslationState.Failed("Could not bind shader worker")
        }
    }

    private fun cancelShaderTranslation(refreshUi: Boolean = true) {
        val svc = importServiceMessenger
        if (svc != null) {
            try {
                svc.send(Message.obtain(null, ImportService.MSG_CANCEL))
            } catch (_: Exception) {
            }
        }
        shaderState = ShaderTranslationState.Idle
        updateKeepScreenOn(false)
        unbindImportService()
        killImportWorkerProcess()
        val work = File(cacheDir, "import")
        val partial = File(dataDir(), "spirv.new")
        Thread {
            try {
                work.deleteRecursively()
                partial.deleteRecursively()
            } catch (_: Exception) {
            }
        }.start()
        if (refreshUi) refresh()
    }

    private fun gameIntent(): Intent = Intent(this, GameActivity::class.java).apply {
        val instReady = hasInstalledGame()
        val runInstalled = useInstalledMode() || (instReady && (gameUri() == null || !openGameForRuntime()))
        if (runInstalled) {
            putExtra(GameActivity.EXTRA_INSTALLED_DIR, installedDir().path)
            return@apply
        }
        val uri = gameUri()
        if (!uri.isNullOrBlank()) {
            putExtra(GameActivity.EXTRA_GAME_URI, uri)
            putExtra(GameActivity.EXTRA_GAME_NAME, gameName())
            val uUri = updateUri()
            if (!uUri.isNullOrBlank()) {
                putExtra(GameActivity.EXTRA_UPDATE_URI, uUri)
                putExtra(GameActivity.EXTRA_UPDATE_NAME, updateName())
            }
            putExtra(GameActivity.EXTRA_KEYS_PATH, keysFile(this@Launcher, "prod.keys").path)
            val tk = keysFile(this@Launcher, "title.keys")
            if (tk.exists()) putExtra(GameActivity.EXTRA_TITLE_KEYS_PATH, tk.path)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun launchGameActivity() {
        if (!openGameForRuntime()) {
            tell("The game could not be opened", gameName())
            return
        }
        save()
        startActivity(gameIntent())
    }

    private fun openGameForRuntime(): Boolean = try {
        val uri = gameUri() ?: return false
        contentResolver.openFileDescriptor(Uri.parse(uri), "r")?.use { true } ?: false
    } catch (_: Exception) {
        false
    }

    private fun onIconPicked(uri: Uri) {
        busyMessage = "Preparing icon…"
        Thread {
            try {
                val src = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: throw IllegalArgumentException("not a picture")
                val side = minOf(src.width, src.height)
                val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
                val icon = Bitmap.createScaledBitmap(square, 432, 432, true)
                if (square != src) square.recycle()
                src.recycle()
                runOnUiThread {
                    busyMessage = null
                    val sm = getSystemService(ShortcutManager::class.java)
                    if (sm == null || !sm.isRequestPinShortcutSupported) {
                        icon.recycle()
                        tell(
                            "Icon",
                            "Your home screen does not support shortcuts."
                        )
                        return@runOnUiThread
                    }
                    val launch = Intent(this, Launcher::class.java).setAction(Intent.ACTION_MAIN)
                    val info = ShortcutInfo.Builder(this, "picture_${System.currentTimeMillis()}")
                        .setShortLabel("RoyaleRecomp")
                        .setLongLabel("RoyaleRecomp")
                        .setIcon(Icon.createWithAdaptiveBitmap(icon))
                        .setIntent(launch)
                        .build()
                    sm.requestPinShortcut(info, null)
                    tell(
                        "Icon",
                        "Accept the prompt to put the shortcut with your picture on the home screen. The icon in the app " +
                                "drawer stays: Android does not let an app change its own."
                    )
                }
            } catch (_: Exception) {
                runOnUiThread {
                    busyMessage = null
                    tell("Icon", "That picture could not be used.")
                }
            }
        }.start()
    }

    private fun askAccess() {
        if (Build.VERSION.SDK_INT < 30) {
            requestPermissions(
                arrayOf(
                    android.Manifest.permission.READ_EXTERNAL_STORAGE,
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                ),
                100
            )
            return
        }
        try {
            startActivity(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
            )
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }

    private fun load() {
        config.clear()
        config.putAll(readConfig(File(dataDir(), "config.txt")))
    }

    private fun save() {
        if (!hasAccess()) return
        dataDir().mkdirs()
        ensureNomedia()
        if (!dataDir().isDirectory) return
        load()
        for (o in optionDefs) {
            val pick = picks[o.key] ?: o.defaultPick
            config[o.key] = o.values[pick]
        }
        when (config["RESOLUTION"]) {
            "360p" -> {
                config["NX_HANDHELD"] = "1"; config["resolution"] = "360p"
                config["NX_RENDER_RES"] = "360p"; config["NX_RES"] = "360p"
            }
            "480p" -> {
                config["NX_HANDHELD"] = "1"; config["resolution"] = "480p"
                config["NX_RENDER_RES"] = "480p"; config["NX_RES"] = "480p"
            }
            "1080p" -> {
                config["NX_HANDHELD"] = "0"; config["resolution"] = "1080p"
                config["NX_RENDER_RES"] = "1080p"; config["NX_RES"] = "1080p"
            }
            else -> {
                config["NX_HANDHELD"] = "1"; config["resolution"] = "720p"
                config["NX_RENDER_RES"] = "720p"; config["NX_RES"] = "720p"
            }
        }
        config.remove("NX_SHADOW_SCALE")
        if (config["NX_SHADOWS"] == "low") {
            config["NX_SHADOWS"] = "1"
            config["NX_SHADOW_SCALE"] = "0.5"
        }
        listOf("RENDER_SCALE", "NX_ANISO_MAX", "NX_MAX_ANISO", "NX_LOD_BIAS").forEach { config.remove(it) }
        when (config["GRAPHICS"]) {
            "low" -> {
                config["NX_LOD_BIAS"] = "1"
                config["NX_MAX_ANISO"] = "1"
            }
            "medium" -> {
                config["NX_LOD_BIAS"] = "0.5"
                config["NX_MAX_ANISO"] = "4"
            }
        }
        config.remove("NX_ULTRAWIDE")
        writeConfig(File(dataDir(), "config.txt"), config)
    }

    private fun calibrateMotionGyro() {
        val sm = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val gyro = sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        if (sm == null || gyro == null) {
            motionCalStatus = "No device gyroscope found: virtual stick/touch fallback will be used"
            return
        }
        calibratingMotion = true
        motionCalStatus = "Hold device completely still..."
        val rot = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.rotation ?: Surface.ROTATION_90
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay?.rotation ?: Surface.ROTATION_90
        }
        var sumX = 0.0
        var sumY = 0.0
        var sumZ = 0.0
        var count = 0
        val targetSamples = 40
        lateinit var listener: SensorEventListener
        listener = object : SensorEventListener {
            override fun onSensorChanged(ev: SensorEvent) {
                if (ev.values.size < 3) return
                val ax = ev.values[0].toDouble()
                val ay = ev.values[1].toDouble()
                val az = ev.values[2].toDouble()
                val sx: Double
                val sy: Double
                when (rot and 3) {
                    Surface.ROTATION_90 -> { sx = -ay; sy = ax }
                    Surface.ROTATION_180 -> { sx = -ax; sy = -ay }
                    Surface.ROTATION_270 -> { sx = ay; sy = -ax }
                    else -> { sx = ax; sy = ay }
                }
                sumX += sx
                sumY += -az
                sumZ += sy
                count++
                if (count >= targetSamples) {
                    sm.unregisterListener(listener)
                    val bx = sumX / count
                    val by = sumY / count
                    val bz = sumZ / count
                    val bias = String.format(java.util.Locale.US, "%.5f,%.5f,%.5f", bx, by, bz)
                    runOnUiThread {
                        config["NX_MOTION_BIAS"] = bias
                        save()
                        calibratingMotion = false
                        motionCalStatus = "Calibrated (bias $bias). L3+R3 recenters in-game"
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, gyro, SensorManager.SENSOR_DELAY_GAME)
    }

    private fun resetMotionCalibration() {
        config.remove("NX_MOTION_BIAS")
        save()
        motionCalStatus = "Calibration reset. L3+R3 recenters in-game"
    }

    private fun driverDir(): File = File(filesDir, "gpu_driver").apply { if (!exists()) mkdirs() }

    private fun activeDriver(): String = try {
        BufferedReader(FileReader(File(driverDir(), "active.txt"))).use { it.readLine()?.trim() ?: "" }
    } catch (_: Exception) {
        ""
    }

    private fun showDriver() {
        val active = activeDriver()
        hasCustomDriver = active.isNotEmpty()
        driverSubtitle = if (hasCustomDriver) active else "System"
    }

    private fun removeDriver() {
        if (activeDriver().isEmpty()) return
        driverDir().listFiles()?.forEach { it.delete() }
        showDriver()
        notifySnack("System driver restored")
    }

    private fun copyStream(inp: InputStream, dest: File) {
        FileOutputStream(dest).use { out ->
            val buf = ByteArray(65536)
            while (true) {
                val n = inp.read(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
            }
        }
    }

    private fun importDriver(uri: Uri) {
        busyMessage = "Importing driver..."
        Thread {
            val stageDir = File(filesDir, "gpu_driver_stage")
            try {
                if (stageDir.exists()) stageDir.deleteRecursively()
                stageDir.mkdirs()

                val picked = displayName(uri)
                val libName: String? = if (picked.lowercase(Locale.ROOT).endsWith(".zip")) {
                    var soEntry: String? = null
                    var wanted: String? = null
                    ZipInputStream(
                        contentResolver.openInputStream(uri)
                            ?: throw IOException("Cannot open selected game file")
                    ).use { zin ->
                        while (true) {
                            val e = zin.nextEntry ?: break
                            if (e.isDirectory) continue
                            val base = File(e.name).name
                            if (base == "meta.json") {
                                val bo = ByteArrayOutputStream()
                                val buf = ByteArray(8192)
                                while (true) {
                                    val n = zin.read(buf)
                                    if (n <= 0) break
                                    bo.write(buf, 0, n)
                                }
                                val m = Pattern.compile("\"libraryName\"\\s*:\\s*\"([^\"]+)\"")
                                    .matcher(bo.toString("UTF-8"))
                                if (m.find()) wanted = m.group(1)
                            } else if (base.endsWith(".so")) {
                                copyStream(zin, File(stageDir, base))
                                if (soEntry == null) soEntry = base
                            }
                        }
                    }
                    if (wanted != null && File(stageDir, wanted).exists()) wanted else soEntry
                } else {
                    val name = if (picked.endsWith(".so")) picked else "$picked.so"
                    val inp = contentResolver.openInputStream(uri)
                        ?: throw IOException("Cannot open selected game file")
                    inp.use { copyStream(it, File(stageDir, name)) }
                    name
                }
                if (libName == null) throw IOException("No .so file inside")
                FileWriter(File(stageDir, "active.txt")).use { it.write("$libName\n") }

                // Replace active driver atomically only after staging succeeded.
                val targetDir = driverDir()
                targetDir.listFiles()?.forEach { it.delete() }
                stageDir.listFiles()?.forEach { f -> f.renameTo(File(targetDir, f.name)) }
                stageDir.deleteRecursively()

                runOnUiThread {
                    busyMessage = null
                    showDriver()
                    tell(
                        "Driver imported",
                        Lang.f("%s\n\nClose the game completely and start it again. To go back to the system driver press Remove.", libName)
                    )
                }
            } catch (e: Exception) {
                stageDir.deleteRecursively()
                runOnUiThread {
                    busyMessage = null
                    tell("Driver import failed", safeErr(e))
                }
            }
        }.start()
    }

    private fun toggleMod(id: String, enabled: Boolean) {
        if (!hasAccess()) {
            askAccess()
            return
        }
        val updated = ModManager.setEnabled(modList, id, enabled)
        modList = updated
        modsModifiedSinceRun = true
        if (!ModManager.writeManifest(updated)) {
            tell("Modloader", "Could not save Internal storage/$DATA/mods/mods.txt.")
        }
    }

    private fun setAllMods(enabled: Boolean) {
        if (!hasAccess()) {
            askAccess()
            return
        }
        val updated = ModManager.setAllEnabled(modList, enabled)
        modList = updated
        modsModifiedSinceRun = true
        if (ModManager.writeManifest(updated)) {
            notifySnack(if (enabled) "Enabled all mods" else "Disabled all mods")
        } else {
            tell("Modloader", "Could not save Internal storage/$DATA/mods/mods.txt.")
        }
    }

    private fun persistModOrder(ordered: List<ModManager.ModItem>) {
        if (!hasAccess()) return
        modList = ordered
        modsModifiedSinceRun = true
        ModManager.writeManifest(ordered)
    }

    private fun moveMod(index: Int, delta: Int) {
        if (!hasAccess()) {
            askAccess()
            return
        }
        val updated = ModManager.movePriority(modList, index, delta)
        if (updated === modList) return
        modList = updated
        modsModifiedSinceRun = true
        ModManager.writeManifest(updated)
    }

    private fun deleteMod(mod: ModManager.ModItem) {
        if (!hasAccess()) {
            askAccess()
            return
        }
        busyMessage = "Deleting mod..."
        Thread {
            val deleted = ModManager.deleteMod(mod.id)
            if (!deleted) {
                runOnUiThread {
                    busyMessage = null
                    tell("Modloader", "Could not delete \"${mod.displayName}\".")
                }
                return@Thread
            }
            val snap = ModManager.scan()
            ModManager.writeManifest(snap.mods)
            runOnUiThread {
                busyMessage = null
                modList = snap.mods
                modLastRun = snap.lastRun
                modsModifiedSinceRun = true
                notifySnack("Deleted mod: ${mod.displayName}")
            }
        }.start()
    }

    private fun importModZip(uri: Uri) {
        val name = displayName(uri).ifBlank { "ImportedMod.zip" }
        busyMessage = "Importing mod..."
        Thread {
            try {
                val folderName = ModManager.importZip(
                    inputFn = { contentResolver.openInputStream(uri) },
                    zipDisplayName = name
                )
                val snap = ModManager.scan()
                // Place newly imported mod at priority #1 and write manifest
                val imported = snap.mods.firstOrNull { it.id == folderName }
                val reordered = if (imported != null) {
                    listOf(imported.copy(enabled = true)) + snap.mods.filter { it.id != folderName }
                } else {
                    snap.mods
                }
                ModManager.writeManifest(reordered)
                runOnUiThread {
                    busyMessage = null
                    modList = reordered
                    modsModifiedSinceRun = true
                    val filesCount = imported?.totalModFiles ?: 0
                    if (filesCount > 0) {
                        notifySnack("Imported mod: ${imported?.displayName ?: folderName} ($filesCount files)")
                    } else {
                        tell(
                            "Mod imported",
                            "Extracted to Internal storage/$DATA/mods/$folderName, " +
                                "but no recognized P5R CPK, RomFS, or ExeFS files were detected inside."
                        )
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    busyMessage = null
                    tell("Import mod", safeErr(e))
                }
            }
        }.start()
    }

    private fun importSaves(uri: Uri, isZip: Boolean) {
        busyMessage = "Importing saves..."
        Thread {
            try {
                val r = if (isZip) SaveFiles.importZip(contentResolver, uri)
                else SaveFiles.importTree(contentResolver, uri)
                runOnUiThread {
                    busyMessage = null
                    refresh()
                    if (r == null) {
                        tell(
                            "No saves found",
                            "No Persona 5 Royal saves there: look for the DATA01, DATA02... or SYSTEM folders."
                        )
                    } else {
                        val slots = if (r.slots.isEmpty()) "system settings only"
                        else Lang.f("slots %s", r.slots.joinToString(", "))
                        val kept = if (r.backup == null) "" else Lang.f("\n\nYour previous saves are in user/%s.", r.backup)
                        tell(
                            "Saves imported",
                            Lang.f("%d files (%s). Open them from Load Game.", r.files, slots) + kept
                        )
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    busyMessage = null
                    tell("Import failed", safeErr(e))
                }
            }
        }.start()
    }

    private fun exportSaves() {
        busyMessage = "Exporting saves..."
        Thread {
            try {
                val out = SaveFiles.export()
                if (out != null) MediaScannerConnection.scanFile(this, arrayOf(out.path), null, null)
                runOnUiThread {
                    busyMessage = null
                    if (out == null) {
                        tell("No saves", "There are no saves yet.")
                    } else {
                        tell(
                            "Saves exported",
                            Lang.f("Saved to Download/%s. The Import button takes it back as is.", out.name)
                        )
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    busyMessage = null
                    tell("Export failed", safeErr(e))
                }
            }
        }.start()
    }

    private fun exportLogs() {
        busyMessage = "Exporting logs..."
        Thread {
            try {
                val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!dl.exists()) dl.mkdirs()
                val out = File(dl, "royalerecomp-log.txt")
                val sb = StringBuilder()
                sb.append("=== RoyaleRecomp Log Export ===\n")
                sb.append("Device: ${Build.MANUFACTURER} ${Build.MODEL}\n")
                sb.append("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n")
                sb.append("Date: ${Date()}\n\n")

                try {
                    val p = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "500"))
                    BufferedReader(InputStreamReader(p.inputStream)).use { br ->
                        while (true) {
                            val line = br.readLine() ?: break
                            sb.append(line).append('\n')
                        }
                    }
                } catch (e: Exception) {
                    sb.append("logcat capture error: ${safeErr(e)}\n")
                }

                for (name in listOf("nx.log", "nx.log.prev")) {
                    val logFile = File(dataDir(), name)
                    if (logFile.exists()) {
                        sb.append("\n=== $name ===\n")
                        BufferedReader(FileReader(logFile)).use { br ->
                            while (true) {
                                val line = br.readLine() ?: break
                                sb.append(line).append('\n')
                            }
                        }
                    }
                }

                FileWriter(out).use { it.write(sb.toString()) }
                runOnUiThread {
                    busyMessage = null
                    if (!isFinishing && !isDestroyed) {
                        notifySnack(
                            "Logs exported to Download/royalerecomp-log.txt"
                        )
                        val logUri = Uri.parse("content://$packageName.logprovider${out.absolutePath}")
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_STREAM, logUri)
                            putExtra(Intent.EXTRA_SUBJECT, "RoyaleRecomp Debug Log")
                            clipData = ClipData.newRawUri("Log", logUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivity(Intent.createChooser(share, "Share log file"))
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    busyMessage = null
                    tell(
                        "Debug logs",
                        Lang.f("Error exporting logs: %s", safeErr(e))
                    )
                }
            }
        }.start()
    }
}
