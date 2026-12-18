package git.imnathanzero.royalerecomp

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    val heroSlashSecondary: Color,
    val heroCrimsonStart: Color,
    val heroCrimsonEnd: Color,
    val heroFabBg: Color,
    val heroSubtitleFg: Color,
    val heroStatusFg: Color,
    val heroBadgeBg: Color,
    val heroChipBg: Color,
    val heroChipBorder: Color,
    val heroButtonBg: Color,
    val heroButtonFg: Color,
)

object P5rColors {
    // Dark fallback palette: Deep Dark Slate + Pastel Cyan-Teal
    val Surface = Color(0xFF111415)
    val SurfaceLow = Color(0xFF171B1D)
    val SurfaceContainer = Color(0xFF1E2325)
    val SurfaceHigh = Color(0xFF262C2E)
    val SurfaceHighest = Color(0xFF30373A)

    val Primary = Color(0xFF80D4DF)
    val OnPrimary = Color(0xFF00363D)
    val PrimaryContainer = Color(0xFF004F58)
    val OnPrimaryContainer = Color(0xFFA6EEFA)
    val VividPrimary = Color(0xFF006874)
    val ProgressAccentDark = Color(0xFF80D4DF)

    val Secondary = Color(0xFFB1CBD0)
    val OnSecondary = Color(0xFF1C3438)
    val SecondaryContainer = Color(0xFF334B4F)
    val OnSecondaryContainer = Color(0xFFCDE7EC)

    val OnSurface = Color(0xFFE1E3E4)
    val OnSurfaceVariant = Color(0xFFBFC8CA)
    val DisabledText = Color(0xFF939C9E)
    val Outline = Color(0xFF899294)
    val OutlineVariant = Color(0xFF6E7779)

    val ReadyBg = Color(0xFF143822)
    val ReadyFg = Color(0xFFB8F3C8)
    val InfoBg = Color(0xFF163344)
    val InfoFg = Color(0xFFCBEFFF)
    val WarnBg = Color(0xFF53181D)
    val WarnFg = Color(0xFFFFDAD8)

    // Light fallback palette: Crisp Slate-White + Cyan-Teal
    val LightSurface = Color(0xFFF6FAFB)
    val LightSurfaceLow = Color(0xFFF0F4F5)
    val LightSurfaceContainer = Color(0xFFE9EEF0)
    val LightSurfaceHigh = Color(0xFFE2E8EA)
    val LightSurfaceHighest = Color(0xFFDADFE2)

    val LightPrimary = Color(0xFF006874)
    val LightOnPrimary = Color(0xFFFFFFFF)
    val LightPrimaryContainer = Color(0xFFA6EEFA)
    val LightOnPrimaryContainer = Color(0xFF001F24)
    val LightVividPrimary = Color(0xFF006874)

    val LightSecondary = Color(0xFF4A6267)
    val LightOnSecondary = Color(0xFFFFFFFF)
    val LightSecondaryContainer = Color(0xFFCDE7EC)
    val LightOnSecondaryContainer = Color(0xFF051F23)

    val LightOnSurface = Color(0xFF171C1E)
    val LightOnSurfaceVariant = Color(0xFF3F484A)
    val LightDisabledText = Color(0xFF5D6668)
    val LightOutline = Color(0xFF5E6769)
    val LightOutlineVariant = Color(0xFF6F787A)

    val LightReadyBg = Color(0xFFC9EFD1)
    val LightReadyFg = Color(0xFF0E3C19)
    val LightInfoBg = Color(0xFFCBEFFF)
    val LightInfoFg = Color(0xFF003246)
    val LightWarnBg = Color(0xFFFFDAD8)
    val LightWarnFg = Color(0xFF5E0B12)

    // Locked Persona Crimson Hero Tokens (invariant across Monet wallpapers)
    val HeroCrimsonStart = Color(0xFF8E0012)
    val HeroCrimsonEnd = Color(0xFFC8001A)
    val HeroFabBg = Color(0xFFD91E2A)
    val HeroSlash = Color(0x38FF4D5E)
    val HeroSlashSecondary = Color(0x26FFFFFF)
    val HeroSubtitleFg = Color(0xFFFFD6DA)
    val HeroStatusFg = Color(0xFFFFE5E8)
    val HeroBadgeBg = Color(0x2EFFFFFF)
    val HeroChipBg = Color(0x24FFFFFF)
    val HeroChipBorder = Color(0x3DFFFFFF)
    val HeroButtonBg = Color(0xFFFFF1F2)
    val HeroButtonFg = Color(0xFF7D000E)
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
    heroSlash = P5rColors.HeroSlash,
    heroSlashSecondary = P5rColors.HeroSlashSecondary,
    heroCrimsonStart = P5rColors.HeroCrimsonStart,
    heroCrimsonEnd = P5rColors.HeroCrimsonEnd,
    heroFabBg = P5rColors.HeroFabBg,
    heroSubtitleFg = P5rColors.HeroSubtitleFg,
    heroStatusFg = P5rColors.HeroStatusFg,
    heroBadgeBg = P5rColors.HeroBadgeBg,
    heroChipBg = P5rColors.HeroChipBg,
    heroChipBorder = P5rColors.HeroChipBorder,
    heroButtonBg = P5rColors.HeroButtonBg,
    heroButtonFg = P5rColors.HeroButtonFg,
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
    heroSlash = P5rColors.HeroSlash,
    heroSlashSecondary = P5rColors.HeroSlashSecondary,
    heroCrimsonStart = P5rColors.HeroCrimsonStart,
    heroCrimsonEnd = P5rColors.HeroCrimsonEnd,
    heroFabBg = P5rColors.HeroFabBg,
    heroSubtitleFg = P5rColors.HeroSubtitleFg,
    heroStatusFg = P5rColors.HeroStatusFg,
    heroBadgeBg = P5rColors.HeroBadgeBg,
    heroChipBg = P5rColors.HeroChipBg,
    heroChipBorder = P5rColors.HeroChipBorder,
    heroButtonBg = P5rColors.HeroButtonBg,
    heroButtonFg = P5rColors.HeroButtonFg,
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
    surfaceContainerLowest = Color(0xFF0C0E0F),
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
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

private val P5rExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun P5rMd3eTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (useDark) P5rDarkColorScheme else P5rLightColorScheme
    }
    val baseExtended = if (useDark) DarkExtendedColors else LightExtendedColors
    val extended = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        baseExtended.copy(
            vividPrimary = scheme.primary,
            onVividPrimary = scheme.onPrimary,
            progressAccent = scheme.primary
        )
    } else {
        baseExtended
    }
    CompositionLocalProvider(LocalP5rColors provides extended) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            shapes = P5rExpressiveShapes,
            typography = P5rExpressiveTypography,
            content = content
        )
    }
}
