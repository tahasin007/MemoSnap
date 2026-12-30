package com.android.memosnap.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Plain surfaces and one blue accent, so that the colors of the notes stand out. Every role is set:
// the ones left out would fall back to the purple Material default.

internal val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1F5FBF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E3FF),
    onPrimaryContainer = Color(0xFF0A2A5E),
    inversePrimary = Color(0xFFA8C8FF),
    secondary = Color(0xFF4F6180),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8E4F8),
    onSecondaryContainer = Color(0xFF142440),
    tertiary = Color(0xFF6B5778),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF0DEFA),
    onTertiaryContainer = Color(0xFF2C1B38),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1B1C1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1C1F),
    surfaceVariant = Color(0xFFDFE6F3),
    onSurfaceVariant = Color(0xFF434956),
    surfaceTint = Color(0xFF1F5FBF),
    inverseSurface = Color(0xFF303134),
    inverseOnSurface = Color(0xFFF2F2F5),
    outline = Color(0xFF727885),
    outlineVariant = Color(0xFFC3CAD8),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD6DDEA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F8FF),
    surfaceContainer = Color(0xFFEEF4FF),
    surfaceContainerHigh = Color(0xFFE7EFFE),
    surfaceContainerHighest = Color(0xFFDFE9FC)
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C8FF),
    onPrimary = Color(0xFF0B305F),
    primaryContainer = Color(0xFF1F4A87),
    onPrimaryContainer = Color(0xFFD3E3FF),
    inversePrimary = Color(0xFF1F5FBF),
    secondary = Color(0xFFB9C8E3),
    onSecondary = Color(0xFF22314A),
    secondaryContainer = Color(0xFF374863),
    onSecondaryContainer = Color(0xFFD8E4F8),
    tertiary = Color(0xFFD7BEE4),
    onTertiary = Color(0xFF3B2948),
    tertiaryContainer = Color(0xFF533F5F),
    onTertiaryContainer = Color(0xFFF0DEFA),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF131416),
    onBackground = Color(0xFFE4E4E8),
    surface = Color(0xFF131416),
    onSurface = Color(0xFFE4E4E8),
    surfaceVariant = Color(0xFF46484E),
    onSurfaceVariant = Color(0xFFC6C7CD),
    surfaceTint = Color(0xFFA8C8FF),
    inverseSurface = Color(0xFFE4E4E8),
    inverseOnSurface = Color(0xFF303134),
    outline = Color(0xFF90929A),
    outlineVariant = Color(0xFF46484E),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF393A3D),
    surfaceDim = Color(0xFF131416),
    surfaceContainerLowest = Color(0xFF0E0F11),
    surfaceContainerLow = Color(0xFF1B1C1F),
    surfaceContainer = Color(0xFF1F2023),
    surfaceContainerHigh = Color(0xFF2A2B2E),
    surfaceContainerHighest = Color(0xFF353639)
)

internal val ColorScheme.isLight: Boolean
    get() = surface.luminance() > 0.5f
