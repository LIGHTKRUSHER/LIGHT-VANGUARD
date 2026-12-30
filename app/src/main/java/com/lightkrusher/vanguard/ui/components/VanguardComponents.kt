package com.lightkrusher.vanguard.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lightkrusher.vanguard.i18n.UiStrings
import com.lightkrusher.vanguard.model.DEFAULT_GAME_PACKAGE
import com.lightkrusher.vanguard.model.MotionMode
import com.lightkrusher.vanguard.model.compatNoteFor
import com.lightkrusher.vanguard.model.manualSpecFor
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors

@Composable
fun VanguardOrbBackground(motionMode: MotionMode) {
    val colors = LocalVanguardColors.current
    var tick by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(motionMode) {
        if (motionMode == MotionMode.REDUCED) return@LaunchedEffect
        var start = 0L
        while (true) {
            withFrameNanos { now ->
                if (start == 0L) start = now
                tick = (now - start) / 1_000_000_000f
            }
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0D1B36), colors.bg0),
                    center = Offset(180f, 120f),
                    radius = 1200f
                )
            )
    ) {
        if (motionMode == MotionMode.REDUCED) return@Canvas
        for (i in 0 until 14) {
            val baseX = (i * 0.19f) % 1f
            val baseY = (i * 0.31f) % 1f
            val vx = (if (i % 2 == 0) 1f else -1f) * (0.011f + (i % 5) * 0.0024f)
            val vy = (if (i % 3 == 0) 1f else -1f) * (0.0085f + (i % 4) * 0.0018f)
            val rawX = ((baseX + vx * tick) % 2f + 2f) % 2f
            val rawY = ((baseY + vy * tick) % 2f + 2f) % 2f
            val x = if (rawX > 1f) 2f - rawX else rawX
            val y = if (rawY > 1f) 2f - rawY else rawY
            val radius = (1.4f + (i % 4) * 0.7f).dp.toPx()
            drawCircle(
                color = colors.accent.copy(alpha = 0.24f),
                radius = radius,
                center = Offset(x * size.width, y * size.height)
            )
        }
    }
}

@Composable
fun AccentPanelCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalVanguardColors.current
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .drawBehind {
                drawRect(
                    color = colors.accent,
                    topLeft = Offset.Zero,
                    size = Size(3.dp.toPx(), size.height)
                )
            },
        shape = shape,
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp), content = content)
    }
}

@Composable
fun PipMeterRow(label: String, filled: Int) {
    val colors = LocalVanguardColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 8.5.sp, color = colors.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (i in 1..5) {
                Box(
                    modifier = Modifier
                        .width(7.dp)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (i <= filled) colors.accent else Color.White.copy(alpha = 0.14f)
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnMoreDialog(
    title: String,
    desc: String,
    isOn: Boolean,
    tweakId: String,
    isFavorite: Boolean,
    initialManualValue: String?,
    langCode: String,
    strings: UiStrings,
    onToggleFavorite: () -> Unit,
    onApplyManual: (value: String, command: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVanguardColors.current
        val spec = remember(tweakId, title, langCode) {
        manualSpecFor(tweakId, langCode) ?: manualSpecFor(title, langCode)
    }
    val savedParts = remember(initialManualValue) {
        initialManualValue?.split("|", limit = 2).orEmpty()
    }
    var picked by remember(title, initialManualValue) {
        mutableStateOf(
            savedParts.firstOrNull()?.takeIf { it.isNotEmpty() }
                ?: spec?.options?.firstOrNull().orEmpty()
        )
    }
    var targetPkg by remember(title, initialManualValue) {
        mutableStateOf(
            savedParts.getOrNull(1)?.takeIf { it.isNotEmpty() }
                ?: DEFAULT_GAME_PACKAGE
        )
    }
    val targetPkgLabel = remember(langCode) {
        when (langCode) {
            "en" -> "Target game package"
            "ja" -> "対象ゲームパッケージ"
            "zh" -> "目标游戏包名"
            "es" -> "Paquete de juego objetivo"
            "pt" -> "Pacote de jogo alvo"
            "ru" -> "Целевой пакет игры"
            "fil" -> "Target na package ng laro"
            "vi" -> "Gói trò chơi mục tiêu"
            else -> "Paket game target"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99000000))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .clickable(enabled = false, onClick = {}),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = Color(0xFF15161B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(WindowInsets.navigationBars.asPaddingValues())
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.accent.copy(alpha = 0.18f))
                                    .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("⚡", fontSize = 24.sp)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = title,
                                    color = Color(0xFFF3F4F6),
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
text = if (isOn) "ON" else "OFF",
fontSize = 11.sp,
fontWeight = FontWeight.Bold,
color = if (isOn) Color(0xFF34D399) else Color(0xFF9CA3AF),
modifier = Modifier
.clip(RoundedCornerShape(99.dp))
.background(
if (isOn) Color(0x2E10B981) else Color(0x2E9CA3AF)
)
.padding(horizontal = 10.dp, vertical = 3.dp)
)
}
}
Text(
text = desc,
color = Color(0xFFE5E7EB),
fontSize = 13.5.sp,
fontWeight = FontWeight.SemiBold,
lineHeight = 19.sp
)
InfoSection(strings.hChange, desc, Color(0xFF9CA3AF), Color(0xFFE5E7EB))
InfoSection(strings.hFeel, strings.feelTxt, Color(0xFF9CA3AF), Color(0xFFE5E7EB))
InfoSection(strings.hWhen, strings.whenTxt, Color(0xFF9CA3AF), Color(0xFFE5E7EB))
InfoSection(strings.hWarn, strings.warnTxt, Color(0xFFF59E0B), Color(0xFFE5E7EB))
InfoSection(strings.hUndo, strings.undoTxt, Color(0xFF9CA3AF), Color(0xFFE5E7EB))
Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
Text(
text = strings.hEffect,
fontSize = 12.5.sp,
color = Color(0xFF9CA3AF),
fontWeight = FontWeight.SemiBold
)
Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
EffectChip(strings.fx1)
EffectChip(strings.fx2)
}
}
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(16.dp))
.background(Color(0x2EB45309))
.border(1.dp, Color(0x66F59E0B), RoundedCornerShape(16.dp))
.padding(horizontal = 14.dp, vertical = 12.dp),
horizontalArrangement = Arrangement.spacedBy(10.dp),
verticalAlignment = Alignment.Top
) {
Text("💡", fontSize = 15.sp)
Text(
text = compatNoteFor("$tweakId $title", strings.noteTxt, langCode),
fontSize = 12.5.sp,
color = Color(0xFFFDE68A),
lineHeight = 18.sp
)
}
Box(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(16.dp))
.background(Color.White.copy(alpha = 0.03f))
.border(
1.dp,
if (isFavorite) colors.accent else colors.accent.copy(alpha = 0.45f),
RoundedCornerShape(16.dp)
)
.clickable { onToggleFavorite() }
.padding(vertical = 13.dp),
contentAlignment = Alignment.Center
) {
Text(
text = if (isFavorite) strings.favOn else strings.favAdd,
fontSize = 13.sp,
fontWeight = FontWeight.SemiBold,
color = colors.accent
)
}
if (spec != null && spec.needsPackage) {
Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
Text(
text = targetPkgLabel,
fontSize = 12.sp,
color = Color(0xFF9CA3AF),
fontWeight = FontWeight.SemiBold
)
OutlinedTextField(
value = targetPkg,
onValueChange = { targetPkg = it },
singleLine = true,
placeholder = {
Text(DEFAULT_GAME_PACKAGE, fontSize = 12.sp, color = Color(0xFF6B7280))
},
shape = RoundedCornerShape(12.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedBorderColor = colors.accent,
unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
focusedContainerColor = Color(0xFF23252D),
unfocusedContainerColor = Color(0xFF23252D),
focusedTextColor = Color(0xFFF3F4F6),
unfocusedTextColor = Color(0xFFF3F4F6)
),
modifier = Modifier.fillMaxWidth()
)
}
}
if (spec != null && spec.options.isNotEmpty()) {
Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
Text(
text = strings.hManual,
fontSize = 12.sp,
color = Color(0xFF9CA3AF),
fontWeight = FontWeight.SemiBold
)
FlowRow(
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
spec.options.forEach { opt ->
val selected = opt == picked
Box(
modifier = Modifier
.clip(RoundedCornerShape(12.dp))
.background(
if (selected) colors.accent.copy(alpha = 0.2f)
else Color(0xFF23252D)
)
.border(
1.dp,
if (selected) colors.accent else Color.White.copy(alpha = 0.1f),
RoundedCornerShape(12.dp)
)
.clickable {
picked = opt
val persisted = if (spec.needsPackage) "$opt|$targetPkg" else opt
onApplyManual(persisted, spec.buildCommand(opt, targetPkg))
}
.padding(horizontal = 12.dp, vertical = 8.dp)
) {
Text(
text = opt,
fontSize = 12.sp,
fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
color = if (selected) colors.accent else Color(0xFFE5E7EB)
)
}
}
}
}
}
}
Spacer(Modifier.height(14.dp))
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
Button(
onClick = onDismiss,
modifier = Modifier
.weight(1f)
.height(48.dp),
shape = RoundedCornerShape(99.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color(0xFF2B2D35),
contentColor = Color(0xFFF3F4F6)
)
) {
Text(strings.close, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
}
Button(
onClick = {
if (spec != null && picked.isNotEmpty()) {
val persisted = if (spec.needsPackage) "$picked|$targetPkg" else picked
onApplyManual(persisted, spec.buildCommand(picked, targetPkg))
}
onDismiss()
},
modifier = Modifier
.weight(1f)
.height(48.dp),
shape = RoundedCornerShape(99.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color(0xFF2B2D35),
contentColor = Color(0xFFF3F4F6)
)
) {
Text(strings.apply, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
}
}
}
}
}
}
}
@Composable
private fun InfoSection(label: String, body: String, labelColor: Color, bodyColor: Color) {
Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = labelColor)
Text(body, fontSize = 13.sp, color = bodyColor, lineHeight = 19.sp)
}
}
@Composable
private fun EffectChip(text: String) {
Text(
text = text,
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold,
color = Color(0xFF34D399),
modifier = Modifier
.clip(RoundedCornerShape(99.dp))
.background(Color(0x2610B981))
.border(1.dp, Color(0x6634D399), RoundedCornerShape(99.dp))
.padding(horizontal = 12.dp, vertical = 5.dp)
)
}
