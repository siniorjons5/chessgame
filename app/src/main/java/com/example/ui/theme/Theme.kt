package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOnJade = androidx.compose.ui.graphics.Color(0xFF042216)

private val RoyalChessColorScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = OnGoldDark,
    primaryContainer = AntiqueGoldDark,
    onPrimaryContainer = WarmIvory,
    secondary = JadeEmerald,
    onSecondary = ColorOnJade,
    secondaryContainer = JadeContainer,
    onSecondaryContainer = WarmIvory,
    tertiary = AntiqueGoldLight,
    background = EspressoBg,
    onBackground = WarmIvory,
    surface = WalnutSurface,
    onSurface = WarmIvory,
    surfaceVariant = WalnutElevated,
    onSurfaceVariant = WarmIvoryMuted,
    surfaceContainerHigh = WalnutContainer,
    outline = WalnutOutline,
    error = RubyCrimson,
    onError = WarmIvory,
    errorContainer = RubyContainer,
    onErrorContainer = WarmIvory
)

private val ChessShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WifiChessTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoyalChessColorScheme,
        typography = Typography,
        shapes = ChessShapes,
        content = content
    )
}
