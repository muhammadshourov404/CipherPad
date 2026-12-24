package com.shourov.cipherpad.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Obsidian = Color(0xFF0D0F12)
val Surface1 = Color(0xFF151A20)
val Surface2 = Color(0xFF1C232B)
val TextPrimary = Color(0xFFE6EDF3)
val TextMuted = Color(0xFF8B949E)
val Accent = Color(0xFF3FB950)
val OutlineColor = Color(0xFF30363D)

private val CipherScheme = darkColorScheme(
    primary = Accent,
    onPrimary = Obsidian,
    background = Obsidian,
    onBackground = TextPrimary,
    surface = Surface1,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextMuted,
    outline = OutlineColor,
    secondaryContainer = Surface2,
    onSecondaryContainer = Accent
)

@Composable
fun CipherPadTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = CipherScheme, content = content)
}
