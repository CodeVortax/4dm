package com.fourdm.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fourdm.app.data.SettingsRepository

/**
 * The flat 4DM palette. Screens use these tokens directly when a Material role
 * does not exist for a one-off surface (for example the completed download row).
 */
object FourDmPalette {
    val Purple = Color(0xFF5E35B1)
    val PurpleAction = Color(0xFF7E57C2)
    val Yellow = Color(0xFFFFCA28)
    val Teal = Color(0xFF80CBC4)
    val White = Color(0xFFFFFFFF)
    val Page = Color(0xFFFFFFFF)
    val CompletedRow = Color(0xFFDDDDDD)
    val BrowserPage = Color(0xFFF3F4F6)
    val DrawerHeader = Color(0xFFE0E0E0)
    val DrawerActive = Color(0xFFF0F0F0)
    val Divider = Color(0xFFCCCCCC)
    val TextPrimary = Color(0xFF212121)
    val TextSecondary = Color(0xFF666666)
    val Icon = Color(0xFF6E6E6E)
    val ResumeYes = Color(0xFF8A9A34)
    val DialogWarning = Color(0xFFEF6C3A)
    val UnselectedTab = Color(0x8CFFFFFF)
}

private val LightColors = lightColorScheme(
    primary = FourDmPalette.Purple,
    onPrimary = FourDmPalette.White,
    primaryContainer = FourDmPalette.PurpleAction,
    onPrimaryContainer = FourDmPalette.White,
    inversePrimary = Color(0xFFD1C4E9),
    secondary = FourDmPalette.PurpleAction,
    onSecondary = FourDmPalette.White,
    secondaryContainer = FourDmPalette.DrawerHeader,
    onSecondaryContainer = FourDmPalette.TextPrimary,
    tertiary = FourDmPalette.Yellow,
    onTertiary = FourDmPalette.TextPrimary,
    tertiaryContainer = Color(0xFFFFE082),
    onTertiaryContainer = FourDmPalette.TextPrimary,
    background = FourDmPalette.Page,
    onBackground = FourDmPalette.TextPrimary,
    surface = FourDmPalette.Page,
    onSurface = FourDmPalette.TextPrimary,
    surfaceVariant = FourDmPalette.DrawerActive,
    onSurfaceVariant = FourDmPalette.TextSecondary,
    surfaceTint = FourDmPalette.Purple,
    inverseSurface = FourDmPalette.TextPrimary,
    inverseOnSurface = FourDmPalette.Page,
    error = FourDmPalette.DialogWarning,
    onError = FourDmPalette.White,
    errorContainer = Color(0xFFFDE7E1),
    onErrorContainer = Color(0xFF5A1A00),
    outline = FourDmPalette.Divider,
    outlineVariant = FourDmPalette.DrawerHeader,
    scrim = Color(0xFF000000),
    surfaceBright = FourDmPalette.White,
    surfaceContainer = FourDmPalette.White,
    surfaceContainerHigh = FourDmPalette.DrawerActive,
    surfaceContainerHighest = FourDmPalette.DrawerHeader,
    surfaceContainerLow = FourDmPalette.White,
    surfaceContainerLowest = FourDmPalette.White,
    surfaceDim = FourDmPalette.CompletedRow,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD1C4E9),
    onPrimary = Color(0xFF311B92),
    primaryContainer = FourDmPalette.Purple,
    onPrimaryContainer = FourDmPalette.White,
    inversePrimary = FourDmPalette.PurpleAction,
    secondary = Color(0xFFB39DDB),
    onSecondary = Color(0xFF1A0A3C),
    secondaryContainer = Color(0xFF3A3A3A),
    onSecondaryContainer = Color(0xFFF5F5F5),
    tertiary = FourDmPalette.Yellow,
    onTertiary = FourDmPalette.TextPrimary,
    tertiaryContainer = Color(0xFF5C4A00),
    onTertiaryContainer = Color(0xFFFFF3C4),
    background = Color(0xFF121212),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFBDBDBD),
    surfaceTint = Color(0xFFD1C4E9),
    inverseSurface = Color(0xFFF5F5F5),
    inverseOnSurface = Color(0xFF121212),
    error = Color(0xFFFFB4A2),
    onError = Color(0xFF5A1A00),
    errorContainer = Color(0xFF7A2E00),
    onErrorContainer = Color(0xFFFFDBCF),
    outline = Color(0xFF555555),
    outlineVariant = Color(0xFF3A3A3A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2C2C2C),
    surfaceContainer = Color(0xFF1E1E1E),
    surfaceContainerHigh = Color(0xFF2A2A2A),
    surfaceContainerHighest = Color(0xFF333333),
    surfaceContainerLow = Color(0xFF181818),
    surfaceContainerLowest = Color(0xFF0D0D0D),
    surfaceDim = Color(0xFF0D0D0D),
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

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = FourDmTypography,
        shapes = FourDmShapes,
        content = content,
    )
}
