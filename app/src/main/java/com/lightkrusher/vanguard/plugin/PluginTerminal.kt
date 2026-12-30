package com.lightkrusher.vanguard.plugin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    copyLabel: String,
    copiedLabel: String,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(lines.size - 1) }
        }
    }
    LaunchedEffect(copied) {
        if (copied) {
            kotlinx.coroutines.delay(1600)
            copied = false
        }
    }

    Dialog(
        onDismissRequest = { if (!running) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF070C18),
                border = BorderStroke(1.dp, Color(0x6622D3EE)),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ">_ $title",
                            color = Color(0xFFEEF6FF),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (running) Color(0x2222D3EE) else Color(0x2210B981)
                        ) {
                            Text(
                                text = if (running) "...running" else doneLabel,
                                color = if (running) Color(0xFF22D3EE) else Color(0xFF10B981),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (running) {
                        LinearProgressIndicator(
                            color = Color(0xFF22D3EE),
                            trackColor = Color(0x2222D3EE),
                            modifier = Modifier.fillMaxWidth().height(3.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color(0xFF03060D), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        if (lines.isEmpty()) {
                            Text(
                                text = if (running) "..." else " ",
                                color = Color(0xFF8EA4C8),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        } else {
                            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                                itemsIndexed(lines) { _, line ->
                                    val lineColor = when {
                                        line.startsWith("!") || line.startsWith("[FAILED]") || line.startsWith("[ERR]") -> Color(0xFFFCA5A5)
                                        line.startsWith(">") || line.startsWith("[OK]") -> Color(0xFF67E8F9)
                                        else -> Color(0xFFC7F9E5)
                                    }
                                    Text(
                                        text = line.ifEmpty { " " },
                                        color = lineColor,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF101A2E),
                            border = BorderStroke(1.dp, Color(0x5522D3EE)),
                            modifier = Modifier.clickable(enabled = lines.isNotEmpty()) {
                                runCatching {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText(title, lines.joinToString("\n")))
                                    copied = true
                                }
                            }
                        ) {
                            Text(
                                text = if (copied) "✓ $copiedLabel" else copyLabel,
                                color = Color(0xFF67E8F9),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (running) Color(0xFF1B2438) else Color(0xFF22D3EE),
                            modifier = Modifier.clickable(enabled = !running) { onClose() }
                        ) {
                            Text(
                                text = closeLabel,
                                color = if (running) Color(0xFF8EA4C8) else Color(0xFF04121B),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp)
                            )
                        }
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
