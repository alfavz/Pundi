package id.pundi.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import id.pundi.app.model.PresetTint
import id.pundi.app.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2D6A4F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8EAD9),
    onPrimaryContainer = Color(0xFF143828),
    secondary = Color(0xFF52796F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3ECE6),
    onSecondaryContainer = Color(0xFF1E352E),
    tertiary = Color(0xFFC15F3C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF6DFD5),
    onTertiaryContainer = Color(0xFF542211),
    background = Color(0xFFF6F3EC),
    onBackground = Color(0xFF1C1F1D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1F1D),
    surfaceVariant = Color(0xFFEDE9DF),
    onSurfaceVariant = Color(0xFF5F6661),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF8F3),
    surfaceContainer = Color(0xFFF2EFE7),
    surfaceContainerHigh = Color(0xFFEBE7DD),
    outline = Color(0xFFD8D2C5),
    outlineVariant = Color(0xFFE6E2D8),
    error = Color(0xFFB33F2A),
    onError = Color(0xFFFFFFFF),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF74C69D),
    onPrimary = Color(0xFF0E291D),
    primaryContainer = Color(0xFF204535),
    onPrimaryContainer = Color(0xFFCDE9D9),
    secondary = Color(0xFF95B8AC),
    onSecondary = Color(0xFF162C25),
    secondaryContainer = Color(0xFF263832),
    onSecondaryContainer = Color(0xFFD6E6DF),
    tertiary = Color(0xFFE07A5F),
    onTertiary = Color(0xFF33140A),
    tertiaryContainer = Color(0xFF4F2B20),
    onTertiaryContainer = Color(0xFFF7DCD3),
    background = Color(0xFF161816),
    onBackground = Color(0xFFECE9E0),
    surface = Color(0xFF1F221F),
    onSurface = Color(0xFFECE9E0),
    surfaceVariant = Color(0xFF292D29),
    onSurfaceVariant = Color(0xFFA0A69E),
    surfaceContainerLowest = Color(0xFF1A1C1A),
    surfaceContainerLow = Color(0xFF1F221F),
    surfaceContainer = Color(0xFF252825),
    surfaceContainerHigh = Color(0xFF2C302C),
    outline = Color(0xFF3B403A),
    outlineVariant = Color(0xFF2D312D),
    error = Color(0xFFE5735C),
    onError = Color(0xFF380F08),
)

data class PundiExtraColors(
    val deposit: Color,
    val withdraw: Color,
    val cardBorder: Color,
    val softTrack: Color,
    val warmGold: Color,
    val warmGoldSoft: Color,
    val sageBannerBg: Color,
    val isDark: Boolean,
) {
    fun presetContainerColor(tint: PresetTint): Color = if (isDark) {
        when (tint) {
            PresetTint.SAGE -> Color(0xFF203B2F)
            PresetTint.TERRACOTTA -> Color(0xFF422820)
            PresetTint.SAND -> Color(0xFF383223)
            PresetTint.OLIVE -> Color(0xFF2E3824)
            PresetTint.SLATE -> Color(0xFF263138)
            PresetTint.CLAY -> Color(0xFF3D2B2C)
        }
    } else {
        when (tint) {
            PresetTint.SAGE -> Color(0xFFE2EFE5)
            PresetTint.TERRACOTTA -> Color(0xFFF5E3DC)
            PresetTint.SAND -> Color(0xFFF4ECD8)
            PresetTint.OLIVE -> Color(0xFFE8EEDB)
            PresetTint.SLATE -> Color(0xFFE3EAEF)
            PresetTint.CLAY -> Color(0xFFF2E2E0)
        }
    }

    fun presetContentColor(tint: PresetTint): Color = if (isDark) {
        when (tint) {
            PresetTint.SAGE -> Color(0xFF8CD3AE)
            PresetTint.TERRACOTTA -> Color(0xFFE89B82)
            PresetTint.SAND -> Color(0xFFE2CA8A)
            PresetTint.OLIVE -> Color(0xFFB8CE8E)
            PresetTint.SLATE -> Color(0xFF9EC0D4)
            PresetTint.CLAY -> Color(0xFFDDA2A4)
        }
    } else {
        when (tint) {
            PresetTint.SAGE -> Color(0xFF265A43)
            PresetTint.TERRACOTTA -> Color(0xFFA0492B)
            PresetTint.SAND -> Color(0xFF8C691F)
            PresetTint.OLIVE -> Color(0xFF4B6328)
            PresetTint.SLATE -> Color(0xFF37566B)
            PresetTint.CLAY -> Color(0xFF8A4346)
        }
    }
}

private val LightExtra = PundiExtraColors(
    deposit = Color(0xFF2D6A4F),
    withdraw = Color(0xFFC15F3C),
    cardBorder = Color(0xFFE4DFD4),
    softTrack = Color(0xFFE5E6DF),
    warmGold = Color(0xFFB5892D),
    warmGoldSoft = Color(0xFFFBF2DB),
    sageBannerBg = Color(0xFFEBF2EC),
    isDark = false,
)

private val DarkExtra = PundiExtraColors(
    deposit = Color(0xFF74C69D),
    withdraw = Color(0xFFE07A5F),
    cardBorder = Color(0xFF2F332E),
    softTrack = Color(0xFF2D322E),
    warmGold = Color(0xFFD9B45B),
    warmGoldSoft = Color(0xFF332A16),
    sageBannerBg = Color(0xFF203329),
    isDark = true,
)

val LocalPundiColors = staticCompositionLocalOf { LightExtra }

private val PundiTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun PundiTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extraColors = if (useDark) DarkExtra else LightExtra

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalPundiColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PundiTypography,
            content = content,
        )
    }
}
