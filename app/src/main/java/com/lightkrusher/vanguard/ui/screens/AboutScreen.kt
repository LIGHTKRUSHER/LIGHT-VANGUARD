package com.lightkrusher.vanguard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.ui.components.AccentPanelCard
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors

@Composable
fun AboutScreen() {
    val colors = LocalVanguardColors.current
    AccentPanelCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("LIGHT Vanguard v1.0.0", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Text("Developer: LightKrusher", fontSize = 12.sp, color = colors.muted)
            Text("Telegram: t.me/lightkrushercommunity", fontSize = 12.sp, color = colors.accent)
            Text("MagiskModule: https://magiskmodule.com", fontSize = 12.sp, color = colors.accent)
        }
    }
}
