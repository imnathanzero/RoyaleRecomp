package git.imnathanzero.royalerecomp

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppThemeMode(val prefValue: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromPref(value: String?): AppThemeMode = when (value) {
            "light" -> LIGHT
            "system" -> SYSTEM
            else -> DARK
        }

        fun load(context: Context): AppThemeMode =
            fromPref(context.getSharedPreferences("game", Context.MODE_PRIVATE).getString("app_theme", "dark"))

        fun save(context: Context, mode: AppThemeMode) {
            context.getSharedPreferences("game", Context.MODE_PRIVATE)
                .edit()
                .putString("app_theme", mode.prefValue)
                .apply()
        }
    }
}

@Immutable
data class P5rExtendedColors(
    val isDark: Boolean,
    val vividPrimary: Color,
    val onVividPrimary: Color,
    val progressAccent: Color,
    val disabledText: Color,
    val readyBg: Color,
    val readyFg: Color,
    val infoBg: Color,
    val infoFg: Color,
    val warnBg: Color,
    val warnFg: Color,
    val heroSlash: Color,
)

object P5rColors {
    // Dark palette (Phantom Crimson)
    val Surface = Color(0xFF1A1112)
    val SurfaceLow = Color(0xFF22191A)
    val SurfaceContainer = Color(0xFF271D1E)
    val SurfaceHigh = Color(0xFF322829)
    val SurfaceHighest = Color(0xFF3D3233)

    val Primary = Color(0xFFFFB3B4)
    val OnPrimary = Color(0xFF680008)
    val PrimaryContainer = Color(0xFF93000E)
    val OnPrimaryContainer = Color(0xFFFFDAD8)
    val VividPrimary = Color(0xFFC80014)
    val ProgressAccentDark = Color(0xFFFF5C67)

    val Secondary = Color(0xFFE7BDBB)
    val OnSecondary = Color(0xFF442929)
    val SecondaryContainer = Color(0xFF5D3F3E)
    val OnSecondaryContainer = Color(0xFFFFDAD8)

    val OnSurface = Color(0xFFF1DFDF)
    val OnSurfaceVariant = Color(0xFFD7C1C1)
    val DisabledText = Color(0xFFA69393)
    val Outline = Color(0xFFA89494)
    val OutlineVariant = Color(0xFF8A7676)

    val ReadyBg = Color(0xFF1D3A24)
    val ReadyFg = Color(0xFFC3F0C8)
    val InfoBg = Color(0xFF1E304F)
    val InfoFg = Color(0xFFD6E3FF)
    val WarnBg = Color(0xFF5E161B)
    val WarnFg = Color(0xFFFFDAD8)

    // Light palette (Shujin Ivory)
    val LightSurface = Color(0xFFFFF8F7)
    val LightSurfaceLow = Color(0xFFFCF1F1)
    val LightSurfaceContainer = Color(0xFFF7EBEB)
    val LightSurfaceHigh = Color(0xFFF1E2E2)
    val LightSurfaceHighest = Color(0xFFEADADA)

    val LightPrimary = Color(0xFFA80010)
    val LightOnPrimary = Color(0xFFFFFFFF)
    val LightPrimaryContainer = Color(0xFFFFDAD8)
    val LightOnPrimaryContainer = Color(0xFF410003)
    val LightVividPrimary = Color(0xFFB80012)

    val LightSecondary = Color(0xFF775655)
    val LightOnSecondary = Color(0xFFFFFFFF)
    val LightSecondaryContainer = Color(0xFFF9D6D5)
    val LightOnSecondaryContainer = Color(0xFF2C1515)

    val LightOnSurface = Color(0xFF22191A)
    val LightOnSurfaceVariant = Color(0xFF534343)
    val LightDisabledText = Color(0xFF6E5B5B)
    val LightOutline = Color(0xFF6C5858)
    val LightOutlineVariant = Color(0xFF7E6969)

    val LightReadyBg = Color(0xFFCBEFD0)
    val LightReadyFg = Color(0xFF103D1B)
    val LightInfoBg = Color(0xFFD6E3FF)
    val LightInfoFg = Color(0xFF132E59)
    val LightWarnBg = Color(0xFFFFDAD8)
    val LightWarnFg = Color(0xFF5E0B12)
}

internal val DarkExtendedColors = P5rExtendedColors(
    isDark = true,
    vividPrimary = P5rColors.VividPrimary,
    onVividPrimary = Color.White,
    progressAccent = P5rColors.ProgressAccentDark,
    disabledText = P5rColors.DisabledText,
    readyBg = P5rColors.ReadyBg,
    readyFg = P5rColors.ReadyFg,
    infoBg = P5rColors.InfoBg,
    infoFg = P5rColors.InfoFg,
    warnBg = P5rColors.WarnBg,
    warnFg = P5rColors.WarnFg,
    heroSlash = Color(0x2EC80014),
)

internal val LightExtendedColors = P5rExtendedColors(
    isDark = false,
    vividPrimary = P5rColors.LightVividPrimary,
    onVividPrimary = Color.White,
    progressAccent = P5rColors.LightVividPrimary,
    disabledText = P5rColors.LightDisabledText,
    readyBg = P5rColors.LightReadyBg,
    readyFg = P5rColors.LightReadyFg,
    infoBg = P5rColors.LightInfoBg,
    infoFg = P5rColors.LightInfoFg,
    warnBg = P5rColors.LightWarnBg,
    warnFg = P5rColors.LightWarnFg,
    heroSlash = Color(0x1AB80012),
)

val LocalP5rColors = staticCompositionLocalOf { DarkExtendedColors }

internal val P5rDarkColorScheme = darkColorScheme(
    primary = P5rColors.Primary,
    onPrimary = P5rColors.OnPrimary,
    primaryContainer = P5rColors.PrimaryContainer,
    onPrimaryContainer = P5rColors.OnPrimaryContainer,
    secondary = P5rColors.Secondary,
    onSecondary = P5rColors.OnSecondary,
    secondaryContainer = P5rColors.SecondaryContainer,
    onSecondaryContainer = P5rColors.OnSecondaryContainer,
    background = P5rColors.Surface,
    onBackground = P5rColors.OnSurface,
    surface = P5rColors.Surface,
    onSurface = P5rColors.OnSurface,
    surfaceVariant = P5rColors.SurfaceHigh,
    onSurfaceVariant = P5rColors.OnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF140C0D),
    surfaceContainerLow = P5rColors.SurfaceLow,
    surfaceContainer = P5rColors.SurfaceContainer,
    surfaceContainerHigh = P5rColors.SurfaceHigh,
    surfaceContainerHighest = P5rColors.SurfaceHighest,
    outline = P5rColors.Outline,
    outlineVariant = P5rColors.OutlineVariant
)

internal val P5rLightColorScheme = lightColorScheme(
    primary = P5rColors.LightPrimary,
    onPrimary = P5rColors.LightOnPrimary,
    primaryContainer = P5rColors.LightPrimaryContainer,
    onPrimaryContainer = P5rColors.LightOnPrimaryContainer,
    secondary = P5rColors.LightSecondary,
    onSecondary = P5rColors.LightOnSecondary,
    secondaryContainer = P5rColors.LightSecondaryContainer,
    onSecondaryContainer = P5rColors.LightOnSecondaryContainer,
    background = P5rColors.LightSurface,
    onBackground = P5rColors.LightOnSurface,
    surface = P5rColors.LightSurface,
    onSurface = P5rColors.LightOnSurface,
    surfaceVariant = P5rColors.LightSurfaceHigh,
    onSurfaceVariant = P5rColors.LightOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = P5rColors.LightSurfaceLow,
    surfaceContainer = P5rColors.LightSurfaceContainer,
    surfaceContainerHigh = P5rColors.LightSurfaceHigh,
    surfaceContainerHighest = P5rColors.LightSurfaceHighest,
    outline = P5rColors.LightOutline,
    outlineVariant = P5rColors.LightOutlineVariant
)

private val DisplayFamily = FontFamily.SansSerif

private val P5rExpressiveTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.Black,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.6).sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

private val P5rExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun P5rMd3eTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val scheme = if (dark) P5rDarkColorScheme else P5rLightColorScheme
    val extended = if (dark) DarkExtendedColors else LightExtendedColors
    CompositionLocalProvider(LocalP5rColors provides extended) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            typography = P5rExpressiveTypography,
            shapes = P5rExpressiveShapes,
            content = content
        )
    }
}
