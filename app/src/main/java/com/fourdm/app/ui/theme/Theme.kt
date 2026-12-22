package com.fourdm.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fourdm.app.data.SettingsRepository

/**
 * The flat 4DM palette. Screens read the active palette through
 * [FourDmColors], which follows the light/dark setting.
 */
data class FourDmPalette(
    val Purple: Color,
    val PurpleAction: Color,
    val Yellow: Color,
    val Teal: Color,
    val White: Color,
    val Page: Color,
    val CompletedRow: Color,
    val BrowserPage: Color,
    val DrawerHeader: Color,
    val DrawerActive: Color,
    val Divider: Color,
    val TextPrimary: Color,
    val TextSecondary: Color,
    val Icon: Color,
    val ResumeYes: Color,
    val DialogWarning: Color,
    val UnselectedTab: Color,
    val MenuSurface: Color,
    val DrawerSurface: Color,
    val ToolbarSurface: Color,
    val DialogSurface: Color,
    val OnAccent: Color,
)

private val LightPalette = FourDmPalette(
    Purple = Color(0xFF5E35B1),
    PurpleAction = Color(0xFF7E57C2),
    Yellow = Color(0xFFFFCA28),
    Teal = Color(0xFF80CBC4),
    White = Color(0xFFFFFFFF),
    Page = Color(0xFFFFFFFF),
    CompletedRow = Color(0xFFDDDDDD),
    BrowserPage = Color(0xFFF3F4F6),
    DrawerHeader = Color(0xFFE0E0E0),
    DrawerActive = Color(0xFFF0F0F0),
    Divider = Color(0xFFCCCCCC),
    TextPrimary = Color(0xFF212121),
    TextSecondary = Color(0xFF666666),
    Icon = Color(0xFF6E6E6E),
    ResumeYes = Color(0xFF8A9A34),
    DialogWarning = Color(0xFFEF6C3A),
    UnselectedTab = Color(0x8CFFFFFF),
    MenuSurface = Color(0xFFFFFFFF),
    DrawerSurface = Color(0xFFFFFFFF),
    ToolbarSurface = Color(0xFFFFFFFF),
    DialogSurface = Color(0xFFFFFFFF),
    OnAccent = Color(0xFFFFFFFF),
)

private val DarkPalette = FourDmPalette(
    Purple = Color(0xFF212121),
    PurpleAction = Color(0xFF80CBC4),
    Yellow = Color(0xFFFFCA28),
    Teal = Color(0xFF80CBC4),
    White = Color(0xFFEEEEEE),
    Page = Color(0xFF1A1A1A),
    CompletedRow = Color(0xFF2F4A46),
    BrowserPage = Color(0xFF1A1A1A),
    DrawerHeader = Color(0xFF424242),
    DrawerActive = Color(0xFF4A4A4A),
    Divider = Color(0xFF555555),
    TextPrimary = Color(0xFFEEEEEE),
    TextSecondary = Color(0xFF9E9E9E),
    Icon = Color(0xFF9E9E9E),
    ResumeYes = Color(0xFF80CBC4),
    DialogWarning = Color(0xFFEF6C3A),
    UnselectedTab = Color(0x8CEEEEEE),
    MenuSurface = Color(0xFF424242),
    DrawerSurface = Color(0xFF424242),
    ToolbarSurface = Color(0xFF212121),
    DialogSurface = Color(0xFF424242),
    OnAccent = Color(0xFF003733),
)

val LocalFourDmPalette = staticCompositionLocalOf { LightPalette }

val FourDmColors: FourDmPalette
    @Composable get() = LocalFourDmPalette.current

private val LightColors = lightColorScheme(
    primary = LightPalette.Purple,
    onPrimary = LightPalette.White,
    primaryContainer = LightPalette.PurpleAction,
    onPrimaryContainer = LightPalette.White,
    inversePrimary = Color(0xFFD1C4E9),
    secondary = LightPalette.PurpleAction,
    onSecondary = LightPalette.White,
    secondaryContainer = LightPalette.DrawerHeader,
    onSecondaryContainer = LightPalette.TextPrimary,
    tertiary = LightPalette.Yellow,
    onTertiary = LightPalette.TextPrimary,
    tertiaryContainer = Color(0xFFFFE082),
    onTertiaryContainer = LightPalette.TextPrimary,
    background = LightPalette.Page,
    onBackground = LightPalette.TextPrimary,
    surface = LightPalette.Page,
    onSurface = LightPalette.TextPrimary,
    surfaceVariant = LightPalette.DrawerActive,
    onSurfaceVariant = LightPalette.TextSecondary,
    surfaceTint = LightPalette.Purple,
    inverseSurface = LightPalette.TextPrimary,
    inverseOnSurface = LightPalette.Page,
    error = LightPalette.DialogWarning,
    onError = LightPalette.White,
    errorContainer = Color(0xFFFDE7E1),
    onErrorContainer = Color(0xFF5A1A00),
    outline = LightPalette.Divider,
    outlineVariant = LightPalette.DrawerHeader,
    scrim = Color(0xFF000000),
    surfaceBright = LightPalette.White,
    surfaceContainer = LightPalette.White,
    surfaceContainerHigh = LightPalette.White,
    surfaceContainerHighest = LightPalette.White,
    surfaceContainerLow = LightPalette.White,
    surfaceContainerLowest = LightPalette.White,
    surfaceDim = LightPalette.CompletedRow,
)

private val DarkColors = darkColorScheme(
    primary = DarkPalette.Teal,
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF2F4A46),
    onPrimaryContainer = Color(0xFFA7F3EC),
    inversePrimary = Color(0xFF5E35B1),
    secondary = DarkPalette.Teal,
    onSecondary = Color(0xFF003733),
    secondaryContainer = DarkPalette.DrawerHeader,
    onSecondaryContainer = DarkPalette.TextPrimary,
    tertiary = DarkPalette.Yellow,
    onTertiary = Color(0xFF212121),
    tertiaryContainer = Color(0xFF5C4A00),
    onTertiaryContainer = Color(0xFFFFF3C4),
    background = DarkPalette.Page,
    onBackground = DarkPalette.TextPrimary,
    surface = DarkPalette.Page,
    onSurface = DarkPalette.TextPrimary,
    surfaceVariant = Color(0xFF424242),
    onSurfaceVariant = DarkPalette.TextSecondary,
    surfaceTint = DarkPalette.Teal,
    inverseSurface = DarkPalette.TextPrimary,
    inverseOnSurface = Color(0xFF212121),
    error = DarkPalette.DialogWarning,
    onError = Color(0xFF1A1A1A),
    errorContainer = Color(0xFF5A1A00),
    onErrorContainer = Color(0xFFFFDBCF),
    outline = DarkPalette.Divider,
    outlineVariant = DarkPalette.Divider,
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2A2A2A),
    surfaceContainer = Color(0xFF424242),
    surfaceContainerHigh = Color(0xFF424242),
    surfaceContainerHighest = Color(0xFF424242),
    surfaceContainerLow = Color(0xFF242424),
    surfaceContainerLowest = Color(0xFF1A1A1A),
    surfaceDim = Color(0xFF121212),
)

private val FourDmTypography = Typography().let { base ->
    base.copy(
        titleLarge = base.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Light),
        titleMedium = base.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.copy(fontSize = 16.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 15.sp),
        labelLarge = base.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
        labelMedium = base.labelMedium.copy(fontSize = 12.sp),
        labelSmall = base.labelSmall.copy(fontSize = 11.sp),
    )
}

private val FourDmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(2.dp),
)

@Composable
fun FourDmTheme(
    themeMode: String,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        SettingsRepository.THEME_DARK -> true
        SettingsRepository.THEME_LIGHT -> false
        else -> isSystemInDarkTheme()
    }

    CompositionLocalProvider(
        LocalFourDmPalette provides if (darkTheme) DarkPalette else LightPalette,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = FourDmTypography,
            shapes = FourDmShapes,
            content = content,
        )
    }
}
