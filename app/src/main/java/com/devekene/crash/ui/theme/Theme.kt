package com.devekene.crash.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CrashDarkColorScheme = darkColorScheme(
    primary = RacingCrimson,
    onPrimary = CrispWhite,
    primaryContainer = RacingCrimsonDark,
    onPrimaryContainer = CrispWhite,
    secondary = NitroCyan,
    onSecondary = MidnightAsphalt,
    tertiary = HazardAmber,
    onTertiary = MidnightAsphalt,
    background = MidnightAsphalt,
    onBackground = CrispWhite,
    surface = DeepRoadSurface,
    onSurface = CrispWhite,
    surfaceVariant = ElevatedRoadCard,
    onSurfaceVariant = MutedSlate,
    outline = SubtleBorder,
    error = CrashFlashRed,
    onError = CrispWhite
)

private val CrashShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun CrashTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CrashDarkColorScheme,
        typography = CrashTypography,
        shapes = CrashShapes,
        content = content
    )
}
