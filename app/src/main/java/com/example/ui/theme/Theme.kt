package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val GojeyLightColorScheme = lightColorScheme(
    primary = DarkGreen,
    onPrimary = Color.White,
    primaryContainer = LightGreenSoft,
    onPrimaryContainer = DarkGreen,
    secondary = LightGreen,
    onSecondary = Color.White,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = InkDark,
    tertiary = GoldPrimary,
    onTertiary = DeepForest,
    tertiaryContainer = GoldSoft,
    onTertiaryContainer = GoldDeep,
    background = CreamBackground,
    onBackground = InkDark,
    surface = CreamCard,
    onSurface = InkDark,
    surfaceVariant = CreamSurface,
    onSurfaceVariant = InkMuted,
    outline = CreamBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerSoft,
    onErrorContainer = DangerRed
)

val GojeyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GojeyEqubTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GojeyLightColorScheme,
        typography = GojeyTypography,
        shapes = GojeyShapes,
        content = content
    )
}
