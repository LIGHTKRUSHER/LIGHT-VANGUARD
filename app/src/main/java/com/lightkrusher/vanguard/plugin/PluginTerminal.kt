package com.lightkrusher.vanguard.plugin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun PluginTerminalDialog(
    title: String,
    lines: List<String>,
    running: Boolean,
    doneLabel: String,
    closeLabel: String,
    onClose: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(lines.size - 1) }
        }
    }

    Dialog(
        onDismissRequest = { if (!running) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF070C18),
            border = BorderStroke(1.dp, Color(0x5522D3EE)),
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ">_ $title",
                        color = Color(0xFFEEF6FF),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    Text(
                        text = if (running) "...running" else doneLabel,
                        color = if (running) Color(0xFF22D3EE) else Color(0xFF10B981),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (running) {
                    LinearProgressIndicator(
                        color = Color(0xFF22D3EE),
                        trackColor = Color(0x2222D3EE),
                        modifier = Modifier.fillMaxWidth().height(2.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 340.dp)
                        .background(Color(0xFF03060D), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
                        itemsIndexed(lines) { _, line ->
                            Text(
                                text = line.ifEmpty { " " },
                                color = when {
                                    line.startsWith("!") || line.startsWith("[FAILED]") || line.startsWith("[ERR]") -> Color(0xFFFCA5A5)
                                    line.startsWith(">") || line.startsWith("[OK]") -> Color(0xFF67E8F9)
                                    else -> Color(0xFFC7F9E5)
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (running) Color(0xFF1B2438) else Color(0xFF22D3EE),
                        modifier = Modifier.clickable(enabled = !running) { onClose() }
                    ) {
                        Text(
                            text = closeLabel,
                            color = if (running) Color(0xFF8EA4C8) else Color(0xFF04121B),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PluginMiniButton(
    label: String,
    color: Color,
    filled: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> Color(0xFF1B2438)
        filled -> color
        else -> color.copy(alpha = 0.12f)
    }
    val fg = when {
        !enabled -> Color(0xFF66779A)
        filled -> Color(0xFF04121B)
        else -> color
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = if (filled) null else BorderStroke(1.dp, color.copy(alpha = if (enabled) 0.45f else 0.15f)),
        modifier = Modifier.clickable(enabled = enabled) { onClick() }
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}
