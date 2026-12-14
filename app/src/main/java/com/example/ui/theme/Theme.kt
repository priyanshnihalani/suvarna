package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SuvarnaColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = DeepForest,
    primaryContainer = SecondaryForest,
    onPrimaryContainer = MintHighlight,
    secondary = GoldAccent,
    onSecondary = DeepForest,
    secondaryContainer = ElevatedForest,
    onSecondaryContainer = GoldAccent,
    tertiary = MintHighlight,
    onTertiary = DeepForest,
    background = DeepForest,
    onBackground = TextPrimary,
    surface = DarkEmerald,
    onSurface = TextPrimary,
    surfaceVariant = SecondaryForest,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = DeepForest,
    surfaceContainerLow = DarkEmerald,
    surfaceContainer = SecondaryForest,
    surfaceContainerHigh = ElevatedForest,
    outline = GlassBorder,
    outlineVariant = GlassSecondary,
    error = StatusNegative,
    onError = DeepForest,
    errorContainer = StatusNegativeContainer,
    onErrorContainer = StatusNegative,
)

val SuvarnaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SuvarnaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SuvarnaColorScheme,
        typography = SuvarnaTypography,
        shapes = SuvarnaShapes,
        content = content,
    )
}
