package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StreamTvDarkColorScheme = darkColorScheme(
    primary = CinemaCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF47060A),
    onPrimaryContainer = Color(0xFFFFD9DC),
    secondary = ShieldEmerald,
    onSecondary = Color(0xFF002419),
    secondaryContainer = ShieldEmeraldDark,
    onSecondaryContainer = Color(0xFFB3FFE4),
    tertiary = AmberWarning,
    onTertiary = Color(0xFF2E1A00),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF22283A)
)

@Composable
fun StreamTvTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StreamTvDarkColorScheme,
        typography = StreamTvTypography,
        content = content
    )
}
