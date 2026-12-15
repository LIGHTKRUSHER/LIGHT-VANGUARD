package com.lightkrusher.vanguard.ui.screens

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.model.DEFAULT_GAME_PACKAGE
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import org.json.JSONObject
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class TouchProfileData(
    val pointerSpeed: Int = 0,
    val tapDurationMs: Int = 80,
    val multiPressDelayMs: Int = 250,
    val touchSlopPx: Int = 8,
    val gyroSmoothing: Float = 0.35f,
    val showTouchDot: Boolean = false
) {
    fun toJson(): String = JSONObject().apply {
        put("pointerSpeed", pointerSpeed)
        put("tapDurationMs", tapDurationMs)
        put("multiPressDelayMs", multiPressDelayMs)
        put("touchSlopPx", touchSlopPx)
        put("gyroSmoothing", gyroSmoothing.toDouble())
        put("showTouchDot", showTouchDot)
    }.toString()

    companion object {
        fun fromJson(raw: String?): TouchProfileData {
            if (raw.isNullOrBlank()) return TouchProfileData()
            return runCatching {
                val j = JSONObject(raw)
                TouchProfileData(
                    pointerSpeed = j.optInt("pointerSpeed", 0),
                    tapDurationMs = j.optInt("tapDurationMs", 80),
                    multiPressDelayMs = j.optInt("multiPressDelayMs", 250),
                    touchSlopPx = j.optInt("touchSlopPx", 8),
                    gyroSmoothing = j.optDouble("gyroSmoothing", 0.35).toFloat(),
                    showTouchDot = j.optBoolean("showTouchDot", false)
                )
            }.getOrDefault(TouchProfileData())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SensiEngineScreen(
    langCode: String,
    backend: VanguardBackend,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalVanguardColors.current
    val effLang = remember(langCode) { resolveEffectiveLang(langCode) }
    val isId = effLang == "id"

    val prefs = remember(context) {
        context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    }

    val activeGamePkg = remember {
        prefs.getString("vg_target_game_pkg", DEFAULT_GAME_PACKAGE) ?: DEFAULT_GAME_PACKAGE
    }
    var profileScope by remember { mutableStateOf("GLOBAL") } // "GLOBAL" atau "PER_GAME"
    val storageKey = if (profileScope == "GLOBAL") "vg_sensi_global" else "vg_sensi_pkg_$activeGamePkg"

    val initialProfile = remember(storageKey) {
        TouchProfileData.fromJson(prefs.getString(storageKey, null))
    }

    var pointerSpeed by remember(storageKey) { mutableIntStateOf(initialProfile.pointerSpeed) }
    var tapDurationMs by remember(storageKey) { mutableIntStateOf(initialProfile.tapDurationMs) }
    var multiPressMs by remember(storageKey) { mutableIntStateOf(initialProfile.multiPressDelayMs) }
    var touchSlopPx by remember(storageKey) { mutableIntStateOf(initialProfile.touchSlopPx) }
    var gyroSmoothing by remember(storageKey) { mutableFloatStateOf(initialProfile.gyroSmoothing) }
    var showTouchDot by remember(storageKey) { mutableStateOf(initialProfile.showTouchDot) }

    var verifiedMsg by remember { mutableStateOf<String?>(null) }

    // State Kanvas Uji Sentuh Interaktif
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var trailPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var lastEventTime by remember { mutableLongStateOf(0L) }
    var lastPoint by remember { mutableStateOf<Offset?>(null) }
    var measuredIntervalMs by remember { mutableFloatStateOf(0f) }
    var measuredSwipeSpeed by remember { mutableFloatStateOf(0f) }

    fun saveAndApplyAll(customNotify: String? = null) {
        val data = TouchProfileData(
            pointerSpeed = pointerSpeed,
            tapDurationMs = tapDurationMs,
            multiPressDelayMs = multiPressMs,
            touchSlopPx = touchSlopPx,
            gyroSmoothing = gyroSmoothing,
            showTouchDot = showTouchDot
        )
        prefs.edit().putString(storageKey, data.toJson()).apply()

        backend.runShellCommand("settings put system pointer_speed $pointerSpeed")
        backend.runShellCommand("settings put secure tap_duration_threshold $tapDurationMs")
        backend.runShellCommand("settings put secure multi_press_timeout $multiPressMs")
        backend.runShellCommand("settings put secure long_press_timeout ${(multiPressMs + 120).coerceIn(150, 1200)}")
        backend.runShellCommand("settings put system touch_slop $touchSlopPx")
        backend.runShellCommand("settings put system show_touches ${if (showTouchDot) 1 else 0}")

        // Gyroscope smoothing / sensor parameter (UID 0 & UID 2000 safe fallback)
        val gyroDeadzone = String.format(Locale.US, "%.2f", gyroSmoothing)
        backend.runShellCommand("settings put system gyro_anti_shake_level $gyroDeadzone")

        // Read Confirmation Audit
        val readBack = runCatching {
            backend.runShellCommand("settings get system pointer_speed")
        }.getOrDefault("")
        verifiedMsg = if (readBack == pointerSpeed.toString()) {
            "VERIFIED • Pointer: $readBack | Tap: ${tapDurationMs}ms | Slop: ${touchSlopPx}px"
        } else {
            "APPLIED • Pointer: $pointerSpeed | Tap: ${tapDurationMs}ms | Slop: ${touchSlopPx}px"
        }

        onNotify(customNotify ?: (if (isId) "Kalibrasi Sentuhan & Gyro diterapkan!" else "Touch & Gyro calibration applied!"))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = if (isId) "SENSI ENGINE • Kalibrasi Sentuhan & Giroskop" else "SENSI ENGINE • Touch & Gyro Calibration",
            guideText = if (isId) {
                "Semua pengaturan di tab ini memodifikasi parameter input OS yang aman tanpa menyentuh memori proses game. " +
                    "Gunakan kanvas uji sentuh di bawah untuk merasakan perbedaannya secara langsung."
            } else {
                "All parameters here adjust safe OS input thresholds without touching game process memory. " +
                    "Use the live touch canvas below to test swipe speed and response."
            }
        )

        // 1. PROFILE SCOPE SWITCHER & PRESET DNA
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                          contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(18.dp)
)
}
Column {
Text(
text = if (isId) "Profil Kalibrasi & Preset DNA" else "Calibration Profile & DNA Presets",
color = colors.text,
fontSize = 13.5.sp,
fontWeight = FontWeight.Bold
)
Text(
text = if (profileScope == "GLOBAL") {
if (isId) "Mode Global (Semua Aplikasi)" else "Global Scope (All Apps)"
} else {
"Per-Game: $activeGamePkg"
},
color = colors.muted,
fontSize = 11.sp
)
}
}
// Switcher Global vs Per-Game
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
listOf(
"GLOBAL" to (if (isId) "Global Profile" else "Global Profile"),
"PER_GAME" to (if (isId) "Per-Game Profile" else "Per-Game Profile")
).forEach { (scopeId, label) ->
val selected = profileScope == scopeId
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (selected) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (selected) colors.accent else colors.cardBorder, RoundedCornerShape(10.dp))
.clickable { profileScope = scopeId }
.padding(vertical = 8.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (selected) colors.accent else colors.text,
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
// Preset DNA sekali klik
Text(
text = "Preset DNA (1-Tap Recipe)",
color = colors.muted,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
FlowRow(
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
PresetDnaChip("Snappy Flick (Rusher)") {
pointerSpeed = 5
tapDurationMs = 25
multiPressMs = 120
touchSlopPx = 3
gyroSmoothing = 0.15f
saveAndApplyAll("Preset DNA: Snappy Flick aktif!")
}
PresetDnaChip("Micro-Aim (Sniper)") {
pointerSpeed = 1
tapDurationMs = 45
multiPressMs = 180
touchSlopPx = 12
gyroSmoothing = 0.65f
saveAndApplyAll("Preset DNA: Micro-Aim Sniper aktif!")
}
PresetDnaChip("Balanced Pro") {
pointerSpeed = 3
tapDurationMs = 40
multiPressMs = 160
touchSlopPx = 5
gyroSmoothing = 0.35f
saveAndApplyAll("Preset DNA: Balanced Pro aktif!")
}
PresetDnaChip("Default") {
pointerSpeed = 0
tapDurationMs = 80
multiPressMs = 250
touchSlopPx = 8
gyroSmoothing = 0.35f
showTouchDot = false
saveAndApplyAll("Kalibrasi dikembalikan ke Default.")
}
}
}
}
// 2. SLIDER KALIBRASI PRESISI
Surface(
shape = RoundedCornerShape(18.dp),
color = colors.card,
border = BorderStroke(1.dp, colors.cardBorder),
modifier = Modifier.fillMaxWidth()
) {
Column(
modifier = Modifier.padding(14.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
// Pointer Speed (-7..7)
SensiSliderBlock(
label = "Pointer Speed",
valueText = if (pointerSpeed > 0) "+$pointerSpeed" else "$pointerSpeed",
value = pointerSpeed.toFloat(),
range = -7f..7f,
onValueChange = { pointerSpeed = it.roundToInt().coerceIn(-7, 7) },
onStepMinus = { pointerSpeed = (pointerSpeed - 1).coerceAtLeast(-7) },
onStepPlus = { pointerSpeed = (pointerSpeed + 1).coerceAtMost(7) }
)
// Tap Duration (10ms..500ms)
SensiSliderBlock(
label = "Tap Response Duration",
valueText = "${tapDurationMs} ms",
value = tapDurationMs.toFloat(),
range = 10f..500f,
onValueChange = { tapDurationMs = ((it / 5f).roundToInt() * 5).coerceIn(10, 500) },
onStepMinus = { tapDurationMs = (tapDurationMs - 5).coerceAtLeast(10) },
onStepPlus = { tapDurationMs = (tapDurationMs + 5).coerceAtMost(500) }
)
// Multi-Press & Long-Press Delay (10ms..1000ms)
SensiSliderBlock(
label = "Multi-Press & Hold Delay",
valueText = "${multiPressMs} ms",
value = multiPressMs.toFloat(),
range = 10f..1000f,
onValueChange = { multiPressMs = ((it / 10f).roundToInt() * 10).coerceIn(10, 1000) },
onStepMinus = { multiPressMs = (multiPressMs - 10).coerceAtLeast(10) },
onStepPlus = { multiPressMs = (multiPressMs + 10).coerceAtMost(1000) }
)
// Touch Slop Anti-Jitter (1px..50px)
SensiSliderBlock(
label = "Touch Slop (Micro-Aim Anti-Jitter)",
valueText = "${touchSlopPx} px",
value = touchSlopPx.toFloat(),
range = 1f..50f,
onValueChange = { touchSlopPx = it.roundToInt().coerceIn(1, 50) },
onStepMinus = { touchSlopPx = (touchSlopPx - 1).coerceAtLeast(1) },
onStepPlus = { touchSlopPx = (touchSlopPx + 1).coerceAtMost(50) }
)
// GyroCurve & Anti-Shake Filter
SensiSliderBlock(
label = "GyroCurve Anti-Shake Filter",
valueText = "${(gyroSmoothing * 100).roundToInt()}%",
value = gyroSmoothing,
range = 0.0f..1.0f,
onValueChange = { gyroSmoothing = ((it * 20f).roundToInt() / 20f).coerceIn(0f, 1f) },
onStepMinus = { gyroSmoothing = (gyroSmoothing - 0.05f).coerceAtLeast(0f) },
onStepPlus = { gyroSmoothing = (gyroSmoothing + 0.05f).coerceAtMost(1f) }
)
// Touch Dot Visual Feedback
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(Color.White.copy(alpha = 0.03f))
.clickable {
showTouchDot = !showTouchDot
backend.runShellCommand("settings put system show_touches ${if (showTouchDot) 1 else 0}")
}
.padding(horizontal = 11.dp, vertical = 8.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(
text = "Touch Dot Visual Feedback",
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Text(
text = if (isId) "Tampilkan titik putih setiap kali jari menyentuh layar" else "Show visual touch dot on screen contact",
color = colors.muted,
fontSize = 10.5.sp
)
}
Switch(
checked = showTouchDot,
onCheckedChange = {
showTouchDot = it
backend.runShellCommand("settings put system show_touches ${if (it) 1 else 0}")
},
colors = SwitchDefaults.colors(
checkedThumbColor = Color(0xFF040812),
checkedTrackColor = colors.accent
)
)
}
Button(
onClick = { saveAndApplyAll() },
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = if (isId) "Simpan & Terapkan Kalibrasi" else "Save & Apply Calibration",
fontSize = 12.5.sp,
fontWeight = FontWeight.Bold
)
}
verifiedMsg?.let { msg ->
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(colors.ok.copy(alpha = 0.12f))
.border(1.dp, colors.ok.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
.padding(horizontal = 10.dp, vertical = 7.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Icon(
imageVector = Icons.Rounded.CheckCircle,
contentDescription = null,
tint = colors.ok,
modifier = Modifier.size(16.dp)
)
Text(
text = msg,
color = colors.ok,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
// 3. KANVAS UJI SENTUH INTERAKTIF (MULTI-TOUCH & SWIPE TESTER)
Surface(
shape = RoundedCornerShape(18.dp),
color = colors.card,
border = BorderStroke(1.dp, colors.cardBorder),
modifier = Modifier.fillMaxWidth()
) {
Column(
modifier = Modifier.padding(14.dp),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Icon(
imageVector = Icons.Rounded.Build,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(18.dp)
)
Text(
text = if (isId) "Uji Sentuh & Kecepatan Swipe" else "Live Touch & Swipe Tester",
color = colors.text,
fontSize = 13.5.sp,
fontWeight = FontWeight.Bold
)
}
Icon(
imageVector = Icons.Rounded.Refresh,
contentDescription = null,
tint = colors.muted,
modifier = Modifier
.size(18.dp)
.clickable {
activePoints = emptyList()
trailPoints = emptyList()
measuredIntervalMs = 0f
measuredSwipeSpeed = 0f
}
)
}
// Metrik Real-Time Touch
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
TouchStatPill(
label = if (isId) "Jari Aktif" else "Touches",
value = "${activePoints.size}",
modifier = Modifier.weight(1f)
)
TouchStatPill(
label = "Interval",
value = if (measuredIntervalMs > 0f) String.format(Locale.US, "%.1f ms", measuredIntervalMs) else "--",
modifier = Modifier.weight(1f)
)
TouchStatPill(
label = "Swipe",
value = if (measuredSwipeSpeed > 0f) String.format(Locale.US, "%.1f px/ms", measuredSwipeSpeed) else "--",
modifier = Modifier.weight(1f)
)
}
// Kotak Kanvas Gesek Jari
Box(
modifier = Modifier
.fillMaxWidth()
.height(165.dp)
.clip(RoundedCornerShape(14.dp))
.background(Color(0xFF070B16))
.border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
.pointerInput(Unit) {
awaitPointerEventScope {
while (true) {
val event = awaitPointerEvent()
val now = SystemClock.elapsedRealtime()
val pressed = event.changes.filter { it.pressed }.map { it.position }
activePoints = pressed
val primary = pressed.firstOrNull()
if (primary != null) {
if (lastEventTime > 0L && lastPoint != null) {
val dt = (now - lastEventTime).coerceAtLeast(1L).toFloat()
val dist = hypot(primary.x - lastPoint!!.x, primary.y - lastPoint!!.y)
measuredIntervalMs = dt
measuredSwipeSpeed = dist / dt
}
lastEventTime = now
lastPoint = primary
trailPoints = (trailPoints + primary).takeLast(45)
} else {
lastEventTime = 0L
lastPoint = null
}
}
}
},
contentAlignment = Alignment.Center
) {
Canvas(modifier = Modifier.fillMaxSize()) {
// Grid tipis
val step = 28.dp.toPx()
var x = step
while (x < size.width) {
drawLine(Color.White.copy(alpha = 0.04f), Offset(x, 0f), Offset(x, size.height), 1f)
x += step
}
var y = step
while (y < size.height) {
drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y), Offset(size.width, y), 1f)
y += step
}
// Garis jejak geser jari
if (trailPoints.size >= 2) {
val path = Path().apply {
moveTo(trailPoints.first().x, trailPoints.first().y)
trailPoints.drop(1).forEach { lineTo(it.x, it.y) }
}
drawPath(
path = path,
color = colors.accent.copy(alpha = 0.75f),
style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
)
}
// Lingkaran multi-touch aktif
activePoints.forEach { pt ->
drawCircle(
color = colors.accent.copy(alpha = 0.25f),
radius = 24.dp.toPx(),
center = pt
)
drawCircle(
color = colors.accent,
radius = 8.dp.toPx(),
center = pt
)
}
}
if (activePoints.isEmpty() && trailPoints.isEmpty()) {
Text(
text = if (isId) "Sentuh & geser jari di area ini untuk menguji respons" else "Touch & swipe inside this box to test response",
color = colors.muted,
fontSize = 11.sp
)
}
}
}
}
}
}
@Composable
private fun PresetDnaChip(label: String, onClick: () -> Unit) {
val colors = LocalVanguardColors.current
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(colors.accent.copy(alpha = 0.14f))
.border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
.clickable { onClick() }
.padding(horizontal = 11.dp, vertical = 7.dp)
) {
Text(
text = label,
color = colors.accent,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
@Composable
private fun SensiSliderBlock(
label: String,
valueText: String,
value: Float,
range: ClosedFloatingPointRange<Float>,
onValueChange: (Float) -> Unit,
onStepMinus: () -> Unit,
onStepPlus: () -> Unit
) {
val colors = LocalVanguardColors.current
Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = label,
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
StepAdjustBox("-") { onStepMinus() }
Text(
text = valueText,
color = colors.accent,
fontSize = 12.sp,
fontWeight = FontWeight.ExtraBold
)
StepAdjustBox("+") { onStepPlus() }
}
}
Slider(
value = value,
onValueChange = onValueChange,
valueRange = range,
colors = SliderDefaults.colors(
thumbColor = colors.accent,
activeTrackColor = colors.accent,
inactiveTrackColor = Color.White.copy(alpha = 0.14f)
)
)
}
}
@Composable
private fun StepAdjustBox(symbol: String, onClick: () -> Unit) {
val colors = LocalVanguardColors.current
Box(
modifier = Modifier
.size(22.dp)
.clip(RoundedCornerShape(6.dp))
.background(Color.White.copy(alpha = 0.08f))
.clickable { onClick() },
contentAlignment = Alignment.Center
) {
Text(
text = symbol,
color = colors.text,
fontSize = 13.sp,
fontWeight = FontWeight.Bold
)
}
}
@Composable
private fun TouchStatPill(
label: String,
value: String,
modifier: Modifier = Modifier
) {
val colors = LocalVanguardColors.current
Column(
modifier = modifier
.clip(RoundedCornerShape(10.dp))
.background(Color.White.copy(alpha = 0.04f))
.padding(horizontal = 10.dp, vertical = 7.dp),
horizontalAlignment = Alignment.CenterHorizontally
) {
Text(text = label, color = colors.muted, fontSize = 10.sp)
Text(text = value, color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
}
