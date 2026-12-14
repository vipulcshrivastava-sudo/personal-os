package com.vipul.personalos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ObsidianColors {
    val Background = Color(0xFF090C10)
    val CardSurface = Color(0xFF141A23)
    val ElevatedCard = Color(0xFF1C2431)
    val BorderHairline = Color(0xFF263042)
    val NeonEmerald = Color(0xFF00E676)
    val ElectricCyan = Color(0xFF00B0FF)
    val WarmAmber = Color(0xFFFFAB00)
    val TextPrimary = Color(0xFFF0F6FC)
    val MutedText = Color(0xFF8B949E)
    val DangerRed = Color(0xFFFF5252)
}

private val ObsidianColorScheme = darkColorScheme(
    primary = ObsidianColors.NeonEmerald,
    onPrimary = Color(0xFF04140B),
    secondary = ObsidianColors.ElectricCyan,
    onSecondary = Color(0xFF03131C),
    tertiary = ObsidianColors.WarmAmber,
    background = ObsidianColors.Background,
    onBackground = ObsidianColors.TextPrimary,
    surface = ObsidianColors.CardSurface,
    onSurface = ObsidianColors.TextPrimary,
    surfaceVariant = ObsidianColors.ElevatedCard,
    onSurfaceVariant = ObsidianColors.MutedText,
    outline = ObsidianColors.BorderHairline
)

@Composable
fun PersonalOSTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ObsidianColorScheme,
        content = content
    )
}
