package be.ap.nowaste.ui.theme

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

// Dynamic color is off on purpose: the app always uses the NoWaste palette.
private val LightColors = lightColorScheme(
    primary = DarkTeal,
    onPrimary = Color.White,
    primaryContainer = PaleGreen,
    onPrimaryContainer = DeepGreen,
    secondary = DarkTeal,
    onSecondary = Color.White,
    secondaryContainer = LightGreen,
    onSecondaryContainer = DeepGreen,
    tertiary = Teal,
    onTertiary = Color.White,
    tertiaryContainer = Lime,
    onTertiaryContainer = DeepGreen,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightBackground,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceTint = DarkTeal,
    inverseSurface = DarkSurfaceContainerHigh,
    inverseOnSurface = DarkOnSurface,
    inversePrimary = Emerald,
    outline = LightOutline,
    outlineVariant = LightSurfaceVariant,
    surfaceBright = LightBackground,
    surfaceDim = LightSurfaceContainerHighest,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
)

private val DarkColors = darkColorScheme(
    primary = Emerald,
    onPrimary = DarkOnPrimary,
    primaryContainer = DeepBlue,
    onPrimaryContainer = Lime,
    secondary = LightGreen,
    onSecondary = DarkOnPrimary,
    secondaryContainer = Navy,
    onSecondaryContainer = Lime,
    tertiary = Lime,
    onTertiary = DarkOnPrimary,
    tertiaryContainer = Blue,
    onTertiaryContainer = Color.White,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkBackground,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = Emerald,
    inverseSurface = LightSurfaceContainerHigh,
    inverseOnSurface = LightOnSurface,
    inversePrimary = DarkTeal,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant,
    surfaceBright = DarkSurfaceContainerHighest,
    surfaceDim = DarkBackground,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
)

// Bolder titles and rounder cards than the Material defaults
private val DefaultTypography = Typography()
private val NoWasteTypography = DefaultTypography.copy(
    headlineSmall = DefaultTypography.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = DefaultTypography.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = DefaultTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)
private val NoWasteShapes = Shapes(medium = RoundedCornerShape(16.dp))

@Composable
fun NoWasteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = NoWasteTypography,
        shapes = NoWasteShapes,
        content = content,
    )
}
