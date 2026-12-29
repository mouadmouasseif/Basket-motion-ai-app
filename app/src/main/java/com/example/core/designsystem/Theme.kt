package com.example.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorContainerGold = androidx.compose.ui.graphics.Color(0xFF2E1404)
private val ColorContainerCyan = androidx.compose.ui.graphics.Color(0xFF232630)

private val BasketMotionColorScheme = darkColorScheme(
    primary = CourtGold,
    onPrimary = ObsidianBg,
    primaryContainer = ColorContainerGold,
    onPrimaryContainer = CourtGold,
    secondary = ElectricCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = ColorContainerCyan,
    onSecondaryContainer = ElectricCyan,
    tertiary = CourtAmber,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = CharcoalElevated,
    outline = BorderSubtle,
    error = CrimsonAlert,
    onError = TextPrimary
)

val BasketMotionShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BasketMotionTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BasketMotionColorScheme,
        typography = BasketMotionTypography,
        shapes = BasketMotionShapes,
        content = content
    )
}
