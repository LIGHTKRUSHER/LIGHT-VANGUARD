package com.lightkrusher.vanguard.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.lightkrusher.vanguard.model.GlowTheme

@Immutable
data class VanguardColors(
    val bg0: Color = Color(0xFF050811),
    val bg1: Color = Color(0xFF0B1122),
    val card: Color = Color(0xC70E162A),
    val cardBorder: Color,
    val text: Color = Color(0xFFEEF6FF),
    val muted: Color = Color(0xFF8EA4C8),
    val accent: Color,
    val accent2: Color,
    val danger: Color = Color(0xFFF43F5E),
    val ok: Color = Color(0xFF10B981),
    val warn: Color = Color(0xFFF59E0B)
)

val LocalVanguardColors = staticCompositionLocalOf {
    VanguardColors(
        cardBorder = Color(0x386EE7FF),
        accent = Color(0xFF22D3EE),
        accent2 = Color(0xFF3B82F6)
    )
}

@Composable
fun VanguardTheme(theme: GlowTheme, content: @Composable () -> Unit) {
    val colors = when (theme) {
        GlowTheme.CYAN -> VanguardColors(
            cardBorder = Color(0x386EE7FF),
            accent = Color(0xFF22D3EE),
            accent2 = Color(0xFF3B82F6)
        )
        GlowTheme.EMERALD -> VanguardColors(
            cardBorder = Color(0x3D10B981),
            accent = Color(0xFF10B981),
            accent2 = Color(0xFF14B8A6)
        )
        GlowTheme.AMBER -> VanguardColors(
            cardBorder = Color(0x3DF59E0B),
            accent = Color(0xFFF59E0B),
            accent2 = Color(0xFFF97316)
        )
    }
    CompositionLocalProvider(LocalVanguardColors provides colors) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = colors.accent,
                secondary = colors.accent2,
                background = colors.bg0,
                surface = colors.bg1,
                onBackground = colors.text,
                onSurface = colors.text,
                error = colors.danger
            ),
            content = content
        )
    }
}
