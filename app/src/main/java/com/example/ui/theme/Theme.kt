package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SuvarnaLightColorScheme = lightColorScheme(
    primary = ChampagneGold,
    onPrimary = PureSurface,
    primaryContainer = PureSurface,
    onPrimaryContainer = TextPrimary,
    secondary = LavenderAccent,
    onSecondary = PureSurface,
    secondaryContainer = PureSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = ChampagneGoldBright,
    onTertiary = PureSurface,
    background = PureSurface,
    onBackground = TextPrimary,
    surface = PureSurface,
    onSurface = TextPrimary,
    surfaceVariant = PureSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = PureSurface,
    surfaceContainerLow = PureSurface,
    surfaceContainer = PureSurface,
    surfaceContainerHigh = PureSurface,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = StatusNegative,
    onError = PureSurface,
    errorContainer = PureSurface,
    onErrorContainer = StatusNegative,
)

val SuvarnaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SuvarnaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SuvarnaLightColorScheme,
        typography = SuvarnaTypography,
        shapes = SuvarnaShapes,
        content = content,
    )
}
