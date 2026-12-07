package com.bothost.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object BotColors {
    val BgObsidian = Color(0xFF0B0F17)
    val SurfaceCard = Color(0xFF141B26)
    val SurfaceElevated = Color(0xFF1B2433)
    val BorderSubtle = Color(0xFF263244)
    val AccentEmerald = Color(0xFF00E5A3)
    val AccentSky = Color(0xFF38BDF8)
    val AccentAmber = Color(0xFFF59E0B)
    val DangerCoral = Color(0xFFF43F5E)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextMuted = Color(0xFF94A3B8)
    val ConsoleBg = Color(0xFF070A10)
    val LogError = Color(0xFFFB7185)
    val LogWarn = Color(0xFFFBBF24)
    val LogSystem = Color(0xFF7DD3FC)
    val LogDefault = Color(0xFFC9D1D9)
}

private val DarkScheme = darkColorScheme(
    primary = BotColors.AccentEmerald,
    onPrimary = Color(0xFF041F16),
    primaryContainer = Color(0xFF0A3B2F),
    onPrimaryContainer = BotColors.AccentEmerald,
    secondary = BotColors.AccentSky,
    onSecondary = Color(0xFF051926),
    secondaryContainer = Color(0xFF1F3B4D),
    onSecondaryContainer = BotColors.TextPrimary,
    background = BotColors.BgObsidian,
    onBackground = BotColors.TextPrimary,
    surface = BotColors.SurfaceCard,
    onSurface = BotColors.TextPrimary,
    surfaceVariant = BotColors.SurfaceElevated,
    onSurfaceVariant = BotColors.TextMuted,
    outline = BotColors.BorderSubtle,
    outlineVariant = BotColors.BorderSubtle,
    error = BotColors.DangerCoral
)

@Composable
fun BotHostTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
