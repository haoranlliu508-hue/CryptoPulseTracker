package com.cryptopulse.tracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0B0E14)
val CardSurface = Color(0xFF141923)
val CardSurfaceAlt = Color(0xFF1B2230)
val BullGreen = Color(0xFF00C087)
val BearRed = Color(0xFFF6465D)
val AccentGold = Color(0xFFF0B90B)
val AccentBlue = Color(0xFF3B82F6)
val TextPrimary = Color(0xFFF1F5F9)
val TextMuted = Color(0xFF94A3B8)
val DividerDark = Color(0xFF232B3A)

private val DarkPalette = darkColorScheme(
    primary = AccentGold,
    secondary = AccentBlue,
    background = BgDark,
    surface = CardSurface,
    surfaceVariant = CardSurfaceAlt,
    onPrimary = BgDark,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextMuted
)

@Composable
fun CryptoPulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkPalette,
        content = content
    )
}
