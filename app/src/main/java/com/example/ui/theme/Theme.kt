package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CandyNovaColorScheme = darkColorScheme(
    primary = NovaPink,
    onPrimary = TextPrimary,
    primaryContainer = NovaCardElevated,
    onPrimaryContainer = TextPrimary,
    secondary = NovaCyan,
    onSecondary = NovaDeepSpace,
    secondaryContainer = NovaCardSurface,
    onSecondaryContainer = NovaCyan,
    tertiary = NovaGold,
    onTertiary = NovaDeepSpace,
    background = NovaDeepSpace,
    onBackground = TextPrimary,
    surface = NovaPlumSurface,
    onSurface = TextPrimary,
    surfaceVariant = NovaCardSurface,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    error = NovaCoral,
    onError = TextPrimary
)

val CandyNovaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun CandyNovaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CandyNovaColorScheme,
        typography = CandyNovaTypography,
        shapes = CandyNovaShapes,
        content = content
    )
}
