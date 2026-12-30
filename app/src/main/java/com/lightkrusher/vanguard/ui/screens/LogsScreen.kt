package com.lightkrusher.vanguard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.i18n.UiStrings
import com.lightkrusher.vanguard.ui.components.AccentPanelCard
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors

@Composable
fun LogsScreen(
    langCode: String = "id",
    strings: UiStrings,
    logs: List<String>,
    onClearLogs: () -> Unit
) {
    val colors = LocalVanguardColors.current
    val emptyLogText = when (langCode) {
        "en" -> "[INFO] No execution logs yet."
        "ja" -> "[INFO] 実行ログはまだありません。"
        "zh" -> "[INFO] 暂无执行日志。"
        "es" -> "[INFO] Aún no hay registros de ejecución."
        "pt" -> "[INFO] Ainda não há logs de execução."
        "ru" -> "[INFO] Логов выполнения пока нет."
        "fil" -> "[INFO] Wala pang mga execution log."
        "vi" -> "[INFO] Chưa có nhật ký thực thi."
        else -> "[INFO] Belum ada log eksekusi."
    }
    AccentPanelCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.logsTitle, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Button(
                onClick = onClearLogs,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color(0xFF041018)
                )
            ) {
                Text(strings.clearLogs, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (logs.isEmpty()) emptyLogText else logs.joinToString("\n"),
            fontSize = 11.5.sp,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFFB8D0F2),
            lineHeight = 17.sp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xEB04070F))
                .verticalScroll(rememberScrollState())
                .padding(12.dp)
        )
    }
}
