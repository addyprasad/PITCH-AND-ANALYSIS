package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BroadcastDarkColorScheme = darkColorScheme(
    primary = PitchEmerald,
    onPrimary = OnPitchEmerald,
    primaryContainer = PitchEmeraldContainer,
    onPrimaryContainer = PitchEmerald,
    secondary = FloodlightGold,
    onSecondary = OnFloodlightGold,
    secondaryContainer = FloodlightGoldContainer,
    onSecondaryContainer = FloodlightGold,
    tertiary = SeamCrimson,
    onTertiary = OnSeamCrimson,
    tertiaryContainer = SeamCrimsonContainer,
    onTertiaryContainer = SeamCrimson,
    background = StadiumNight,
    onBackground = TextPrimary,
    surface = PitchSlate,
    onSurface = TextPrimary,
    surfaceVariant = TurfContainer,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = StadiumNight,
    surfaceContainerLow = PitchSlate,
    surfaceContainer = TurfContainer,
    surfaceContainerHigh = TurfContainerHigh,
    surfaceContainerHighest = TurfOutline,
    outline = TurfOutline,
    outlineVariant = TurfOutlineSubtle,
    error = SeamCrimson,
    onError = OnSeamCrimson,
)

private val SunlitLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightSurface,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = LightOnBg,
    secondary = FloodlightGold,
    onSecondary = OnFloodlightGold,
    tertiary = SeamCrimson,
    onTertiary = LightSurface,
    background = LightBg,
    onBackground = LightOnBg,
    surface = LightSurface,
    onSurface = LightOnBg,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TurfOutline,
    outline = LightOutline,
    outlineVariant = LightSurfaceVariant,
)

val PitchShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PitchAnalysisTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BroadcastDarkColorScheme else SunlitLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PitchShapes,
        content = content,
    )
}
