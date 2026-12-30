package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NewHollandColorScheme = darkColorScheme(
    primary = NewHollandBlue,
    onPrimary = TextPrimary,
    primaryContainer = NewHollandBlueDeep,
    onPrimaryContainer = ChromeSilver,
    secondary = HarvestGold,
    onSecondary = CockpitCarbon,
    secondaryContainer = CockpitSurfaceElevated,
    onSecondaryContainer = HarvestGold,
    tertiary = FieldEmerald,
    onTertiary = TextPrimary,
    background = CockpitCarbon,
    onBackground = TextPrimary,
    surface = CockpitSurface,
    onSurface = TextPrimary,
    surfaceVariant = CockpitSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = CockpitOutline,
    error = DieselRed,
    onError = TextPrimary,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun NewHollandTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NewHollandColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}
