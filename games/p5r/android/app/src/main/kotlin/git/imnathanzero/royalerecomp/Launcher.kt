package git.imnathanzero.royalerecomp

import android.app.NativeActivity
import android.content.ClipData
import android.content.Context
import android.content.Intent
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
import android.provider.OpenableColumns
import android.provider.Settings
import android.system.Os
import android.view.Surface
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import java.util.regex.Pattern
import java.util.zip.ZipInputStream

class Launcher : ComponentActivity() {

    companion object {
        const val DATA = "RoyaleRecomp"

        private val KNOWN_BUILDS = arrayOf(
            "708BCACA873EA32B", // US
            "B78A03E489E5BD92", // EU
            "6E1F4CAE92A28C91", // JP
            "2F2253ACD6BE5D87"  // Asia
        )

        fun dataDir(): File = File(Environment.getExternalStorageDirectory(), DATA)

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
            0, isSwitch = true, switchOnValue = "1"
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
    private val prepareLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refresh()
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
                    "Setup",
                    Icons.Filled.Folder,
                    Icons.Outlined.Folder
                ),
                NavDestination(
                    "Display",
                    Icons.Filled.DisplaySettings,
                    Icons.Outlined.DisplaySettings
                ),
                NavDestination(
                    "Controls",
                    Icons.Filled.SportsEsports,
                    Icons.Outlined.SportsEsports
                ),
                NavDestination(
                    "Mods",
                    Icons.Filled.Extension,
                    Icons.Outlined.Extension
                ),
                NavDestination(
                    "Data",
                    Icons.Filled.Tune,
                    Icons.Outlined.Tune
                )
            )
        }

        val pagerState = rememberPagerState(
            initialPage = savedTab.coerceIn(0, navItems.lastIndex),
            pageCount = { navItems.size }
        )
        var programmaticTargetTab by remember { mutableStateOf<Int?>(null) }
        val activeNavTab by remember(pagerState) {
            derivedStateOf { programmaticTargetTab ?: pagerState.targetPage }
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

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 640.dp
            val wideScreenWidth = maxWidth

            Scaffold(
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = if (isWide) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = if (isWide) {
                            Modifier.windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
                },
                bottomBar = {
                    if (!isWide) {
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
                }
            ) { innerPadding ->
                if (isWide) {
                    val safePadding = WindowInsets.safeDrawing.asPaddingValues()
                    val safeTop = safePadding.calculateTopPadding()
                    val safeBottom = safePadding.calculateBottomPadding()
                    val safeEnd = safePadding.calculateEndPadding(layoutDirection)
                    val heroWidth = if (wideScreenWidth >= 840.dp) 310.dp else 276.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            windowInsets = WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Vertical + WindowInsetsSides.Start
                            ),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            val selectedTab = activeNavTab
                            Spacer(Modifier.weight(1f))
                            navItems.forEachIndexed { idx, item ->
                                val selected = selectedTab == idx
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { onSelectTab(idx) },
                                    icon = {
                                        Icon(
                                            if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = null
                                        )
                                    },
                                    label = {
                                        Text(
                                            item.shortLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .width(heroWidth)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = 16.dp,
                                    end = 12.dp,
                                    top = safeTop + 16.dp,
                                    bottom = safeBottom + 16.dp
                                )
                        ) {
                            LaunchHeroCard()
                        }
                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clipToBounds()
                        ) {
                            TabPagerContent(
                                pagerState = pagerState,
                                isWide = true,
                                topContentPadding = safeTop + 8.dp,
                                endContentPadding = safeEnd + 16.dp,
                                bottomBarInset = safeBottom,
                                bottomContentPadding = safeBottom + 24.dp,
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxSize()
                            )
                        }
                    }
                } else {
                    val startPad = innerPadding.calculateStartPadding(layoutDirection)
                    val endPad = innerPadding.calculateEndPadding(layoutDirection)
                    val topPad = innerPadding.calculateTopPadding()
                    val bottomInset = innerPadding.calculateBottomPadding()
                    val bottomContentPadding = bottomInset + 24.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = startPad, top = topPad, end = endPad)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                            ) {
                                CompactLaunchStrip()
                            }
                        }
                        TabPagerContent(
                            pagerState = pagerState,
                            isWide = false,
                            topContentPadding = 4.dp,
                            endContentPadding = 16.dp,
                            bottomBarInset = bottomInset,
                            bottomContentPadding = bottomContentPadding,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clipToBounds()
                        )
                    }
                }
            }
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

    @Composable
    private fun LaunchHeroCard() {
        val ext = LocalP5rColors.current
        val heroSummary = if (isReady) "Persona 5 Royal" else statusMessage
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .drawBehind {
                        // Persona 5 Royal diagonal crimson slash motif along the top-right edge.
                        val slash = Path().apply {
                            moveTo(size.width * 0.68f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width, size.height * 0.62f)
                            lineTo(size.width * 0.84f, size.height * 0.62f)
                            close()
                        }
                        drawPath(slash, color = ext.heroSlash)
                    }
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "RoyaleRecomp",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() }
                    )
                    StatusPill(
                        text = if (isReady) "Ready" else "Setup needed",
                        tone = if (isReady) StatusTone.READY else StatusTone.WARNING
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = heroSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                Spacer(Modifier.height(16.dp))
                ExpressivePrimaryButton(
                    text = playLabel,
                    onClick = { onPlayClick() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    @Composable
    private fun CompactLaunchStrip() {
        val ext = LocalP5rColors.current
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val slash = Path().apply {
                            moveTo(size.width * 0.72f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width, size.height)
                            lineTo(size.width * 0.86f, size.height)
                            close()
                        }
                        drawPath(slash, color = ext.heroSlash)
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RoyaleRecomp",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(Modifier.height(4.dp))
                    StatusPill(
                        text = if (isReady) "Ready" else "Setup needed",
                        tone = if (isReady) StatusTone.READY else StatusTone.WARNING
                    )
                }
                ExpressivePrimaryButton(
                    text = playLabel,
                    compact = true,
                    onClick = { onPlayClick() }
                )
            }
        }
    }

    @Composable
    private fun SetupStatusCard(message: String) {
        val ext = LocalP5rColors.current
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(ext.vividPrimary)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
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

    @Composable
    private fun TabPagerContent(
        pagerState: PagerState,
        isWide: Boolean,
        topContentPadding: Dp,
        endContentPadding: Dp,
        bottomBarInset: Dp,
        bottomContentPadding: Dp,
        modifier: Modifier = Modifier
    ) {
        val touchOn = optionMap["NX_TOUCH_SHOW"]?.isOn(picks["NX_TOUCH_SHOW"] ?: 0) ?: true
        val surfaceColor = MaterialTheme.colorScheme.surface

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 4,
            modifier = modifier.clipToBounds()
        ) { tab ->
            val listState = rememberLazyListState()
            val showBottomFade by remember(listState) { derivedStateOf { listState.canScrollForward } }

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
                        top = topContentPadding,
                        bottom = bottomContentPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                when (tab) {
                    0 -> {
                        val showStatusNote = !isWide && !isReady && statusMessage.isNotBlank()
                        if (showStatusNote) {
                            item(key = "setup_status") { SetupStatusCard(statusMessage) }
                        }
                        item {
                            SectionSubheading(
                                text = "Game files",
                                topPadding = if (showStatusNote) 12.dp else 6.dp
                            )
                        }
                        item(key = "game_files_group") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    ActionItemContent(
                                        title = "Game file (.nsp / .xci)",
                                        subtitle = gameSubtitle,
                                        primaryLabel = "Choose game",
                                        onPrimaryClick = { pickGameLauncher.launch(openDocIntent("*/*")) },
                                        inlineActions = isWide,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                    )
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                    ActionItemContent(
                                        title = "Keys (prod.keys)",
                                        subtitle = keysSubtitle,
                                        primaryLabel = "Choose keys",
                                        onPrimaryClick = { pickKeysLauncher.launch(openDocIntent("*/*", multiple = true)) },
                                        inlineActions = isWide,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                        item { SectionSubheading("Shortcut") }
                        item(key = "shortcut_icon") {
                            ActionItemCard(
                                title = "Icon",
                                subtitle = "Create a home-screen shortcut with your own image",
                                primaryLabel = "Choose a picture",
                                onPrimaryClick = { pickIconLauncher.launch(openDocIntent("image/*")) },
                                inlineActions = isWide,
                                index = 0,
                                count = 1
                            )
                        }
                    }
                    1 -> {
                        if (!storageGranted) {
                            item(key = "display_perm") { PermissionBannerCard() }
                        }
                        item {
                            SectionSubheading(
                                text = "Appearance and output",
                                topPadding = if (storageGranted) 6.dp else 12.dp
                            )
                        }
                        item(key = "app_theme") {
                            ConnectedChoiceCard(
                                title = "App theme",
                                labels = listOf(
                                    "Dark",
                                    "Light",
                                    "System default"
                                ),
                                selectedIndex = themeMode.ordinal,
                                enabled = true,
                                index = 0,
                                count = 5,
                                onSelect = { idx ->
                                    val chosen = AppThemeMode.entries[idx]
                                    themeMode = chosen
                                    AppThemeMode.save(this@Launcher, chosen)
                                }
                            )
                        }
                        val g1 = listOf("RESOLUTION", "NX_HUD_1080", "NX_STRETCH", "NX_FSR")
                        g1.forEachIndexed { idx, key ->
                            item(key = key) { OptionCardItem(key, idx + 1, g1.size + 1, enabled = storageGranted) }
                        }
                        item { SectionSubheading("Graphics and performance") }
                        val g2 = listOf(
                            "GRAPHICS", "NX_FPS_CAP", "NX_SHADOWS",
                            "NX_NO_CROWD", "NX_DISABLE_BLOOM", "NX_SHOW_FPS", "NX_SKIP_INTRO"
                        )
                        g2.forEachIndexed { idx, key ->
                            item(key = key) { OptionCardItem(key, idx, g2.size, enabled = storageGranted) }
                        }
                    }
                    2 -> {
                        if (!storageGranted) {
                            item(key = "controls_perm") { PermissionBannerCard() }
                        }
                        item {
                            SectionSubheading(
                                text = "Touch layout",
                                topPadding = if (storageGranted) 6.dp else 12.dp
                            )
                        }
                        val g1 = listOf("NX_TOUCH_SHOW", "NX_TOUCH_HIDE", "NX_TOUCH_SIZE", "NX_TOUCH_OPACITY")
                        g1.forEachIndexed { idx, key ->
                            val itemEnabled = storageGranted && (key == "NX_TOUCH_SHOW" || touchOn)
                            item(key = key) { OptionCardItem(key, idx, g1.size + 1, enabled = itemEnabled) }
                        }
                        item(key = "controls_position") {
                            ActionItemCard(
                                title = "Controls position",
                                primaryLabel = "Move",
                                primaryEnabled = storageGranted && touchOn,
                                onPrimaryClick = {
                                    if (!hasAccess()) askAccess()
                                    else {
                                        save()
                                        controlsEditorLauncher.launch(Intent(this@Launcher, ControlsEditor::class.java))
                                    }
                                },
                                inlineActions = isWide,
                                index = g1.size,
                                count = g1.size + 1
                            )
                        }
                        item { SectionSubheading("Sensitivity and gamepad") }
                        val g2 = listOf("NX_STICK_SENSITIVITY", "NX_CAMERA_SENSITIVITY", "NX_GAMEPAD_LAYOUT")
                        g2.forEachIndexed { idx, key ->
                            val itemEnabled = storageGranted && (key == "NX_GAMEPAD_LAYOUT" || touchOn)
                            item(key = key) { OptionCardItem(key, idx, g2.size, enabled = itemEnabled) }
                        }
                        item { SectionSubheading("Six-axis motion") }
                        val motionOn = optionMap["NX_MOTION_ENABLE"]?.isOn(picks["NX_MOTION_ENABLE"] ?: 1) ?: true
                        val g3 = listOf(
                            "NX_MOTION_ENABLE",
                            "NX_MOTION_SOURCE",
                            "NX_MOTION_SENSITIVITY"
                        )
                        g3.forEachIndexed { idx, key ->
                            val itemEnabled = storageGranted && (key == "NX_MOTION_ENABLE" || motionOn)
                            item(key = key) { OptionCardItem(key, idx, g3.size + 1, enabled = itemEnabled) }
                        }
                        item(key = "motion_calibrate") {
                            ActionItemCard(
                                title = "Calibrate & recenter gyro",
                                subtitle = motionCalStatus,
                                primaryLabel = if (calibratingMotion) "Calibrating..." else "Calibrate",
                                primaryEnabled = storageGranted && motionOn && !calibratingMotion,
                                onPrimaryClick = { calibrateMotionGyro() },
                                secondaryLabel = "Reset",
                                secondaryEnabled = storageGranted && motionOn && !calibratingMotion,
                                onSecondaryClick = { resetMotionCalibration() },
                                inlineActions = isWide,
                                index = g3.size,
                                count = g3.size + 1
                            )
                        }
                    }
                    3 -> {
                        if (!storageGranted) {
                            item(key = "mods_perm") { PermissionBannerCard() }
                        }
                        item {
                            SectionSubheading(
                                text = "Modloader (Experimental)",
                                topPadding = if (storageGranted) 6.dp else 12.dp
                            )
                        }
                        val enabledMods = modList.count { it.enabled }
                        val activeLooseCpk = modList.filter { it.enabled }.sumOf { it.looseCpkFiles }
                        val activeRomfs = modList.filter { it.enabled }.sumOf { it.romfsFiles }
                        val activeExefs = modList.filter { it.enabled }.sumOf { it.exefsPatches }
                        val summaryTitle = when {
                            !storageGranted -> "Storage access required"
                            isScanningMods && modList.isEmpty() -> "Scanning mods folder..."
                            modList.isEmpty() -> "No mods installed"
                            else -> "$enabledMods of ${modList.size} mods enabled"
                        }
                        val summarySub = when {
                            !storageGranted -> "Grant all-files access to scan Internal storage/$DATA/mods/"
                            isScanningMods && modList.isEmpty() -> "Checking Internal storage/$DATA/mods/"
                            modList.isEmpty() ->
                                "Drop experimental Aemulus loose-file packages, Reloaded-II CPK mods, RomFS overlays, or ExeFS patches into Internal storage/$DATA/mods/<ModName>/"
                            else -> {
                                val counts = buildList {
                                    if (activeLooseCpk > 0) add("$activeLooseCpk Aemulus CPK files")
                                    if (activeRomfs > 0) add("$activeRomfs RomFS files")
                                    if (activeExefs > 0) add("$activeExefs ExeFS patches")
                                    if (isEmpty()) add("0 active override files")
                                }.joinToString(" · ")
                                val runNote = when {
                                    modsModifiedSinceRun -> "Changes apply on next launch"
                                    modLastRun != null ->
                                        "Last launch verified ${modLastRun!!.enabledModsCount} active (${modLastRun!!.activeCpkOverrides} CPK overrides)"
                                    else -> "Ready for next game launch"
                                }
                                "$counts · $runNote"
                            }
                        }
                        val overviewCardCount = if (modList.isNotEmpty()) 2 else 1
                        item(key = "mods_overview") {
                            ActionItemCard(
                                title = summaryTitle,
                                subtitle = summarySub,
                                primaryLabel = "Import .zip",
                                primaryEnabled = storageGranted && !isScanningMods,
                                onPrimaryClick = {
                                    if (!hasAccess()) askAccess()
                                    else pickModZipLauncher.launch(openDocIntent("*/*"))
                                },
                                secondaryLabel = "Refresh",
                                secondaryEnabled = storageGranted && !isScanningMods,
                                onSecondaryClick = { refresh() },
                                inlineActions = isWide,
                                index = 0,
                                count = overviewCardCount
                            )
                        }
                        if (modList.isNotEmpty()) {
                            val allOn = enabledMods == modList.size
                            val anyOn = enabledMods > 0
                            item(key = "mods_bulk_toggle") {
                                ActionItemCard(
                                    title = "Quick toggle",
                                    subtitle = "Folder: Internal storage/$DATA/mods/",
                                    primaryLabel = "Enable all",
                                    primaryEnabled = storageGranted && !allOn,
                                    primaryTonal = false,
                                    onPrimaryClick = { setAllMods(true) },
                                    secondaryLabel = "Disable all",
                                    secondaryEnabled = storageGranted && anyOn,
                                    onSecondaryClick = { setAllMods(false) },
                                    inlineActions = isWide,
                                    index = 1,
                                    count = overviewCardCount
                                )
                            }
                            item {
                                SectionSubheading("Load order (top overrides bottom)")
                            }
                            modList.forEachIndexed { idx, mod ->
                                item(key = "mod_${mod.id}") {
                                    ModPackageCard(
                                        mod = mod,
                                        priorityRank = idx + 1,
                                        index = idx,
                                        count = modList.size,
                                        enabled = storageGranted,
                                        pendingReload = modsModifiedSinceRun,
                                        canMoveUp = idx > 0,
                                        canMoveDown = idx < modList.lastIndex,
                                        onToggle = { on -> toggleMod(mod.id, on) },
                                        onMoveUp = { moveMod(idx, -1) },
                                        onMoveDown = { moveMod(idx, +1) }
                                    )
                                }
                            }
                        }
                    }
                    4 -> {
                        item {
                            SectionSubheading(
                                text = "Saves",
                                topPadding = 6.dp
                            )
                        }
                        item(key = "saves_card") {
                            ActionItemCard(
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
                                inlineActions = isWide,
                                index = 0,
                                count = 1
                            )
                        }
                        item { SectionSubheading("System and tools") }
                        item(key = "gpu_driver_card") {
                            ActionItemCard(
                                title = "GPU driver",
                                subtitle = driverSubtitle,
                                primaryLabel = "Import",
                                onPrimaryClick = { pickDriverLauncher.launch(openDocIntent("*/*")) },
                                secondaryLabel = "Remove",
                                secondaryEnabled = hasCustomDriver,
                                onSecondaryClick = { removeDriver() },
                                inlineActions = isWide,
                                index = 0,
                                count = 3
                            )
                        }
                        item(key = "debug_logs_card") {
                            ActionItemCard(
                                title = "Debug logs",
                                primaryLabel = "Export logs",
                                onPrimaryClick = {
                                    if (!hasAccess()) askAccess() else exportLogs()
                                },
                                inlineActions = isWide,
                                index = 1,
                                count = 3
                            )
                        }
                        item(key = "ota_update_card") {
                            val currentVer = remember { appVersionName() }
                            val (otaSub, otaBtn, otaEnabled) = when (val st = otaState) {
                                is OtaState.Idle -> Triple("Current: v$currentVer", "Check", true)
                                is OtaState.Checking -> Triple("Current: v$currentVer · Checking…", "Checking…", false)
                                is OtaState.UpToDate -> Triple("Current: v$currentVer · Up to date", "Check", true)
                                is OtaState.Available -> Triple("Current: v$currentVer · ${st.release.tagName} available", "Update", true)
                                is OtaState.Downloading -> Triple("Downloading ${st.release.tagName} (${st.progressPct}%)", "${st.progressPct}%", false)
                                is OtaState.Error -> Triple("Current: v$currentVer · ${st.message}", "Retry", true)
                            }
                            ActionItemCard(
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
                                inlineActions = isWide,
                                index = 2,
                                count = 3
                            )
                        }
                    }
                }
                }
                if (showBottomFade) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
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
            }
        }
    }

    @Composable
    private fun OptionCardItem(key: String, index: Int, count: Int, enabled: Boolean = true) {
        val def = optionMap[key] ?: return
        val pick = picks[key] ?: def.defaultPick
        val title = remember(key) { def.en }
        val sub = remember(key) { def.subtitleEn }
        val labels = remember(key) { def.labels() }

        when {
            def.isSwitch -> SwitchSettingCard(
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
            def.values.size <= 4 -> ConnectedChoiceCard(
                title = title,
                subtitle = sub,
                labels = labels,
                selectedIndex = pick,
                enabled = enabled,
                index = index,
                count = count,
                columnsPerRow = def.columnsPerRow,
                onSelect = { selected ->
                    picks[key] = selected
                    save()
                }
            )
            else -> PickerSettingCard(
                title = title,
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
        if (!hasAccess()) {
            askAccess()
            return
        }
        if (gameUri() != null) {
            when {
                !gameReadableState -> pickGameLauncher.launch(openDocIntent("*/*"))
                !hasKeys() -> pickKeysLauncher.launch(openDocIntent("*/*", multiple = true))
                !prepared() -> prepare()
                openGameForRuntime() -> {
                    save()
                    startActivity(Intent(this, NativeActivity::class.java))
                }
                else -> tell("The game could not be opened", gameName())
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
        startActivity(Intent(this, NativeActivity::class.java))
    }

    private fun refresh() {
        val gen = refreshGen.incrementAndGet()
        val access = hasAccess()
        storageGranted = access
        if (access) load()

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

            runOnUiThread {
                if (refreshGen.get() != gen || isFinishing || isDestroyed) return@runOnUiThread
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
                    slotCount > 0 -> Lang.f("%d save slots", slotCount)
                    else -> "system settings only"
                }

                var ready = false
                when {
                    !access -> {
                        statusMessage = "All-files access is needed to read the game data."
                        playLabel = "Grant access"
                    }
                    gameUri() != null && !readable -> {
                        statusMessage = Lang.f("The game file can no longer be read (%s): choose it again.", gameName())
                        playLabel = "Choose the game"
                    }
                    gameUri() != null && !hasKeys() -> {
                        statusMessage = "Your prod.keys file is missing."
                        playLabel = "Choose prod.keys"
                    }
                    gameUri() != null && !isPrep -> {
                        statusMessage = Lang.f("Game: %s. It needs preparing: once, a few minutes.", gameName())
                        playLabel = "Prepare the game"
                    }
                    gameUri() != null -> {
                        statusMessage = Lang.f("Game ready: %s", gameName())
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

    private fun prepare() {
        val i = Intent(this, ImportActivity::class.java).apply {
            putExtra(ImportActivity.EXTRA_URI, gameUri())
            putExtra(ImportActivity.EXTRA_NAME, gameName())
        }
        prepareLauncher.launch(i)
    }

    private fun openGameForRuntime(): Boolean = try {
        val uri = gameUri() ?: return false
        val pfd = contentResolver.openFileDescriptor(Uri.parse(uri), "r") ?: return false
        Os.setenv("NX_GAME_FD", pfd.detachFd().toString(), true)
        Os.setenv("NX_GAME_NAME", gameName(), true)
        Os.setenv("NX_KEYS", keysFile(this, "prod.keys").path, true)
        val tk = keysFile(this, "title.keys")
        if (tk.exists()) Os.setenv("NX_TITLE_KEYS", tk.path, true)
        true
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
        writeConfig(File(dataDir(), "config.txt"), config)
    }

    private fun calibrateMotionGyro() {
        val sm = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val gyro = sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        if (sm == null || gyro == null) {
            motionCalStatus = "No device gyroscope found — virtual stick/touch fallback will be used"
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
                        motionCalStatus = "Calibrated (bias $bias) — L3+R3 recenters in-game"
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
        motionCalStatus = "Calibration reset — L3+R3 recenters in-game"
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
