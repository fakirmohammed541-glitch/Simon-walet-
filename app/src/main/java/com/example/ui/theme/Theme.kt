package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SimonLightColorScheme = lightColorScheme(
    primary = SimonGreen,
    onPrimary = PureWhite,
    primaryContainer = SimonMintSoft,
    onPrimaryContainer = SimonDarkGreen,
    secondary = SimonDarkGreen,
    onSecondary = PureWhite,
    secondaryContainer = SimonMintSurface,
    onSecondaryContainer = SimonDeepForest,
    tertiary = SimonEmeraldLight,
    onTertiary = PureWhite,
    background = SoftWhiteBg,
    onBackground = InkDark,
    surface = PureWhite,
    onSurface = InkDark,
    surfaceVariant = SimonMintSurface,
    onSurfaceVariant = InkMuted,
    outline = SimonBorderGreen,
    outlineVariant = ColorTokens.SubtleDivider,
    error = StatusRejectedFg,
    onError = PureWhite,
    errorContainer = StatusRejectedBg,
    onErrorContainer = StatusRejectedFg
)

private val SimonDarkColorScheme = darkColorScheme(
    primary = DarkMintAccent,
    onPrimary = SimonDeepForest,
    primaryContainer = SimonDarkGreen,
    onPrimaryContainer = PureWhite,
    secondary = SimonEmeraldLight,
    onSecondary = PureWhite,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = SimonMintSoft,
    tertiary = SimonGreen,
    onTertiary = PureWhite,
    background = DarkBg,
    onBackground = PureWhite,
    surface = DarkSurface,
    onSurface = PureWhite,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = ColorTokens.DarkMutedText,
    outline = SimonGreen,
    outlineVariant = DarkSurfaceVariant
)

private object ColorTokens {
    val SubtleDivider = androidx.compose.ui.graphics.Color(0xFFE0EDE6)
    val DarkMutedText = androidx.compose.ui.graphics.Color(0xFFA8C6B4)
}

val SimonShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SimonWalletTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SimonDarkColorScheme else SimonLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SimonTypography,
        shapes = SimonShapes,
        content = content
    )
}
