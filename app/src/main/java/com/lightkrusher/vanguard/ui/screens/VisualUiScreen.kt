package com.lightkrusher.vanguard.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.ui.components.HighRiskConfirmDialog
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualUiScreen(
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

    // Deteksi Root (UID 0) untuk fitur Font & Emoji Switcher
    var isRootUid0 by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val uidOut = runCatching { backend.runShellCommand("id -u") }.getOrDefault("").trim()
        isRootUid0 = uidOut == "0"
    }

    // 1. iOS-Style Overlays
    var dynamicPillOn by remember { mutableStateOf(prefs.getBoolean("vg_ui_dynamic_pill", false)) }
    var pillWidthScale by remember { mutableFloatStateOf(prefs.getFloat("vg_ui_pill_width", 1.0f)) }
    var pillOffsetY by remember { mutableIntStateOf(prefs.getInt("vg_ui_pill_y", 10)) }

    var iosControlCenterOn by remember { mutableStateOf(prefs.getBoolean("vg_ui_ios_cc", false)) }
    var assistiveTouchOn by remember { mutableStateOf(prefs.getBoolean("vg_ui_assistive", false)) }
    var standByClockOn by remember { mutableStateOf(prefs.getBoolean("vg_ui_standby", false)) }
    var edgeLightingOn by remember { mutableStateOf(prefs.getBoolean("vg_ui_edge_light", false)) }

    // 2. Monet & Pitch Black AMOLED
    var pitchBlackAmoled by remember { mutableStateOf(prefs.getBoolean("vg_ui_amoled_black", false)) }
    var selectedMonetHex by remember {
        mutableStateOf(prefs.getString("vg_ui_monet_hex", "#38BDF8") ?: "#38BDF8")
    }

    // 3. Status Bar & Immersive Controller
    var hideBatteryIcon by remember { mutableStateOf(prefs.getBoolean("vg_sb_hide_battery", false)) }
    var hideWifiIcon by remember { mutableStateOf(prefs.getBoolean("vg_sb_hide_wifi", false)) }
    var hideAlarmIcon by remember { mutableStateOf(prefs.getBoolean("vg_sb_hide_alarm", false)) }
    var immersiveMode by remember {
        mutableStateOf(prefs.getString("vg_sb_immersive", "NONE") ?: "NONE")
    }

    var pendingRootConfirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    fun broadcastOverlaySync() {
        context.sendBroadcast(
            Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName)
        )
    }

    fun ensureOverlayPermission(): Boolean {
        if (Settings.canDrawOverlays(context)) return true
        runCatching {
            backend.runShellCommand("appops set ${context.packageName} SYSTEM_ALERT_WINDOW allow")
        }
        if (Settings.canDrawOverlays(context)) return true
        runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
        onNotify(if (isId) "Izinkan Overlay ('Display over other apps') dulu." else "Please grant Draw Over Other Apps permission first.")
        return false
    }

    fun applyIconBlacklist() {
        val list = mutableListOf<String>()
        if (hideBatteryIcon) list.add("battery")
        if (hideWifiIcon) list.add("wifi")
        if (hideAlarmIcon) list.add("alarm_clock")
        if (list.isEmpty()) {
            backend.runShellCommand("settings delete secure icon_blacklist")
        } else {
            backend.runShellCommand("settings put secure icon_blacklist ${list.joinToString(",")}")
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = if (isId) "iOS & VISUAL UI • Kustomisasi Antarmuka" else "iOS & VISUAL UI • Interface Customization",
            guideText = if (isId) {
                "Dynamic Pill, Control Center iOS, AssistiveTouch, dan Edge Lighting berjalan aman via Overlay tanpa memodifikasi SystemUI. " +
                    "Penggantian Font/Emoji hanya aktif pada perangkat Root (UID 0)."
            } else {
                "Dynamic Pill, iOS Control Center, AssistiveTouch, and Edge Lighting run safely via Overlays without altering SystemUI. " +
                    "Font/Emoji replacement requires Root (UID 0)."
            }
        )

        // 1. DYNAMIC PILL (LIVE ACTIVITIES)
        VisualSectionCard(
            icon = Icons.Rounded.Notifications,
            title = "Dynamic Pill (Live Activities)",
            subtitle = if (isId) "Kapsul interaktif di area kamera depan (Musik, Cas, Timer)" else "Interactive notch pill for Media, Charging & Timer"
        ) {
            VisualToggleItem(
                title = if (isId) "Aktifkan Dynamic Pill" else "Enable Dynamic Pill",
                desc = if (isId) "Ketuk kapsul untuk kontrol musik & info pengisian daya" else "Tap pill to control media & view charging status",
                checked = dynamicPillOn,
                onCheckedChange = { on ->
                    if (on && !ensureOverlayPermission()) return@VisualToggleItem
                    dynamicPillOn = on
                    prefs.edit().putBoolean("vg_ui_dynamic_pill", on).apply()
                    broadcastOverlaySync()
                    onNotify(if (on) "Dynamic Pill aktif!" else "Dynamic Pill dimatikan.")
                }
            )

            if (dynamicPillOn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isId) "Lebar Kapsul" else "Pill Width Scale",
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${(pillWidthScale * 100).roundToInt()}%",
                        color = colors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = pillWidthScale,
                    onValueChange = {
                        pillWidthScale = it
                        prefs.edit().putFloat("vg_ui_pill_width", it).apply()
                        broadcastOverlaySync()
                    },
                    valueRange = 0.75f..1.35f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Posisi Vertikal (Y): ${pillOffsetY}dp",
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
SmallPillBtn("-2dp") {
pillOffsetY = (pillOffsetY - 2).coerceAtLeast(0)
prefs.edit().putInt("vg_ui_pill_y", pillOffsetY).apply()
broadcastOverlaySync()
}
SmallPillBtn("+2dp") {
pillOffsetY = (pillOffsetY + 2).coerceAtMost(60)
prefs.edit().putInt("vg_ui_pill_y", pillOffsetY).apply()
broadcastOverlaySync()
}
}
}
}
}
// 2. iOS CONTROL CENTER, ASSISTIVETOUCH, STANDBY & EDGE LIGHTING
VisualSectionCard(
icon = Icons.Rounded.PhoneAndroid,
title = if (isId) "iOS Control Center, AssistiveTouch & StandBy" else "iOS Control Center, AssistiveTouch & StandBy",
subtitle = if (isId) "Panel cepat transparan, bola pintas, jam meja & lampu tepi" else "Translucent quick panel, floating ball, desk clock & edge glow"
) {
VisualToggleItem(
title = "iOS Control Center + Volume Slider",
desc = if (isId) "Panel kontrol melayang (Wi-Fi, Senter, Kecerahan & Volume)" else "Floating iOS-style toggles, brightness & volume sliders",
checked = iosControlCenterOn,
onCheckedChange = { on ->
if (on && !ensureOverlayPermission()) return@VisualToggleItem
iosControlCenterOn = on
prefs.edit().putBoolean("vg_ui_ios_cc", on).apply()
broadcastOverlaySync()
onNotify(if (on) "iOS Control Center trigger aktif!" else "iOS Control Center dimatikan.")
}
)
VisualToggleItem(
title = "iOS AssistiveTouch (Floating Ball)",
desc = if (isId) "Bola pintas melayang: Screenshot, Lock Screen, Home & Back" else "Floating shortcut orb: Screenshot, Lock Screen, Home & Back",
checked = assistiveTouchOn,
onCheckedChange = { on ->
if (on && !ensureOverlayPermission()) return@VisualToggleItem
assistiveTouchOn = on
prefs.edit().putBoolean("vg_ui_assistive", on).apply()
broadcastOverlaySync()
onNotify(if (on) "AssistiveTouch aktif!" else "AssistiveTouch dimatikan.")
}
)
VisualToggleItem(
title = "StandBy Desk Clock Mode",
desc = if (isId) "Jam meja AMOLED full-screen dengan indikator baterai saat dicas" else "Full-screen AMOLED nightstand clock & battery widget",
checked = standByClockOn,
onCheckedChange = { on ->
if (on && !ensureOverlayPermission()) return@VisualToggleItem
standByClockOn = on
prefs.edit().putBoolean("vg_ui_standby", on).apply()
broadcastOverlaySync()
onNotify(if (on) "StandBy Mode aktif (ketuk 2x layar untuk tutup)" else "StandBy Mode ditutup.")
}
)
VisualToggleItem(
title = "Edge Lighting & Notification Glow",
desc = if (isId) "Cahaya neon berputar mengelilingi tepi layar" else "Animated neon border glow around screen edges",
checked = edgeLightingOn,
onCheckedChange = { on ->
if (on && !ensureOverlayPermission()) return@VisualToggleItem
edgeLightingOn = on
prefs.edit().putBoolean("vg_ui_edge_light", on).apply()
broadcastOverlaySync()
onNotify(if (on) "Edge Lighting aktif!" else "Edge Lighting dimatikan.")
}
)
}
// 3. MONET ENGINE & AMOLED PITCH BLACK INJECTOR
VisualSectionCard(
icon = Icons.Rounded.Star,
title = "Monet Engine & AMOLED Pitch Black",
subtitle = if (isId) "Suntik palet aksen Material You & mode gelap pekat" else "Inject Material You accent seed & pitch-black dark mode"
) {
val swatches = listOf(
"#38BDF8" to "Cyan",
"#A855F7" to "Violet",
"#10B981" to "Emerald",
"#F43F5E" to "Crimson",
"#F59E0B" to "Amber"
)
FlowRow(
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
swatches.forEach { (hex, name) ->
val swatchColor = Color(android.graphics.Color.parseColor(hex))
val picked = selectedMonetHex.equals(hex, ignoreCase = true)
Row(
modifier = Modifier
.clip(RoundedCornerShape(99.dp))
.background(if (picked) swatchColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) swatchColor else colors.cardBorder, RoundedCornerShape(99.dp))
.clickable {
selectedMonetHex = hex
prefs.edit().putString("vg_ui_monet_hex", hex).apply()
val cleanHex = hex.removePrefix("#")
backend.runShellCommand(
"settings put secure theme_customization_overlay_packages " +
"'{"android.theme.customization.system_palette":"$cleanHex"," +
""android.theme.customization.accent_color":"$cleanHex"}'"
)
onNotify("Monet Accent ($name) diterapkan!")
}
.padding(horizontal = 11.dp, vertical = 6.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
Box(
modifier = Modifier
.size(12.dp)
.clip(CircleShape)
.background(swatchColor)
)
Text(
text = name,
color = colors.text,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
VisualToggleItem(
title = "AMOLED Pitch Black & Blur Control",
desc = if (isId) "Paksa mode malam sistem + matikan blur berat demi hemat baterai" else "Force system night mode + disable heavy window blurs",
checked = pitchBlackAmoled,
onCheckedChange = { on ->
pitchBlackAmoled = on
prefs.edit().putBoolean("vg_ui_amoled_black", on).apply()
if (on) {
backend.runShellCommand("cmd uimode night yes")
backend.runShellCommand("settings put global disable_window_blurs 1")
} else {
backend.runShellCommand("settings put global disable_window_blurs 0")
}
onNotify(if (on) "AMOLED Pitch Black aktif!" else "Window blur dikembalikan.")
}
)
}
// 4. STATUS BAR & IMMERSIVE FULLSCREEN CONTROLLER
VisualSectionCard(
icon = Icons.Rounded.Settings,
title = if (isId) "Status Bar & Immersive Fullscreen" else "Status Bar & Immersive Fullscreen",
subtitle = "icon_blacklist & policy_control"
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
SmallToggleChip(
label = if (isId) "Sembunyi Baterai" else "Hide Battery",
active = hideBatteryIcon,
modifier = Modifier.weight(1f)
) {
hideBatteryIcon = !hideBatteryIcon
prefs.edit().putBoolean("vg_sb_hide_battery", hideBatteryIcon).apply()
applyIconBlacklist()
onNotify("Status Bar icon updated.")
}
SmallToggleChip(
label = if (isId) "Sembunyi Wi-Fi" else "Hide Wi-Fi",
active = hideWifiIcon,
modifier = Modifier.weight(1f)
) {
hideWifiIcon = !hideWifiIcon
prefs.edit().putBoolean("vg_sb_hide_wifi", hideWifiIcon).apply()
applyIconBlacklist()
onNotify("Status Bar icon updated.")
}
SmallToggleChip(
label = if (isId) "Sembunyi Alarm" else "Hide Alarm",
active = hideAlarmIcon,
modifier = Modifier.weight(1f)
) {
hideAlarmIcon = !hideAlarmIcon
prefs.edit().putBoolean("vg_sb_hide_alarm", hideAlarmIcon).apply()
applyIconBlacklist()
onNotify("Status Bar icon updated.")
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf(
"NONE" to "Normal",
"STATUS" to "Hide Status",
"FULL" to "Full Immersive"
).forEach { (mode, label) ->
val picked = immersiveMode == mode
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (picked) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) colors.accent else colors.cardBorder, RoundedCornerShape(10.dp))
.clickable {
immersiveMode = mode
prefs.edit().putString("vg_sb_immersive", mode).apply()
val cmd = when (mode) {
"STATUS" -> "settings put global policy_control immersive.status="
"FULL" -> "settings put global policy_control immersive.full="
else -> "settings delete global policy_control"
}
backend.runShellCommand(cmd)
onNotify("Immersive Mode: $label")
}
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (picked) colors.accent else colors.text,
fontSize = 10.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
// 5. CUSTOM FONT & EMOJI SWITCHER (KHUSUS ROOT UID 0)
VisualSectionCard(
icon = if (isRootUid0) Icons.Rounded.Build else Icons.Rounded.Warning,
title = "Custom Font & iOS Emoji Switcher (Root UID 0)",
subtitle = if (isRootUid0) {
if (isId) "Akses Root terdeteksi • Siap injeksi font aman" else "Root access detected • Safe font injection ready"
} else {
if (isId) "Terkunci: Membutuhkan akses Root (UID 0)" else "Locked: Requires Root access (UID 0)"
}
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Button(
onClick = {
pendingRootConfirm = "iOS San Francisco & Emoji Patch" to {
backend.runShellCommand("cmd font update-family --dry-run || true")
onNotify(
if (isId) "Jalur Font Root siap! Letakkan file .ttf di /sdcard/Vanguard/fonts/"
else "Root Font slot ready! Place .ttf files in /sdcard/Vanguard/fonts/"
)
}
},
enabled = isRootUid0,
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = if (isId) "Terapkan Font/Emoji" else "Apply Font/Emoji",
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
Button(
onClick = {
backend.runShellCommand("cmd font clear || true")
onNotify(if (isId) "Font bawaan dipulihkan." else "Default font restored.")
},
enabled = isRootUid0,
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.08f),
contentColor = colors.text
)
) {
Text(
text = if (isId) "Restore Default" else "Restore Default",
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
}
pendingRootConfirm?.let { (name, action) ->
HighRiskConfirmDialog(
featureName = name,
warningDetail = if (isId) {
"Penggantian font sistem hanya berjalan aman jika file .ttf valid. Gunakan tombol Restore Default jika terjadi masalah tampilan teks."
} else {
"System font replacement requires valid .ttf font files. Use Restore Default if text rendering issues occur."
},
langCode = effLang,
onConfirm = action,
onDismiss = { pendingRootConfirm = null }
)
}
}
@Composable
private fun VisualSectionCard(
icon: ImageVector,
title: String,
subtitle: String,
content: @Composable () -> Unit
) {
val colors = LocalVanguardColors.current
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
imageVector = icon,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(18.dp)
)
}
Column {
Text(
text = title,
color = colors.text,
fontSize = 13.5.sp,
fontWeight = FontWeight.Bold
)
Text(
text = subtitle,
color = colors.muted,
fontSize = 11.sp
)
}
}
content()
}
}
}
@Composable
private fun VisualToggleItem(
title: String,
desc: String,
checked: Boolean,
onCheckedChange: (Boolean) -> Unit
) {
val colors = LocalVanguardColors.current
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(Color.White.copy(alpha = 0.03f))
.clickable { onCheckedChange(!checked) }
.padding(horizontal = 11.dp, vertical = 8.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text(
text = title,
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Text(
text = desc,
color = colors.muted,
fontSize = 10.5.sp,
lineHeight = 14.sp
)
}
Switch(
checked = checked,
onCheckedChange = onCheckedChange,
colors = SwitchDefaults.colors(
checkedThumbColor = Color(0xFF040812),
checkedTrackColor = colors.accent
)
)
}
}
@Composable
private fun SmallPillBtn(label: String, onClick: () -> Unit) {
val colors = LocalVanguardColors.current
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(colors.accent.copy(alpha = 0.16f))
.clickable { onClick() }
.padding(horizontal = 9.dp, vertical = 4.dp)
) {
Text(
text = label,
color = colors.accent,
fontSize = 10.5.sp,
fontWeight = FontWeight.Bold
)
}
}
@Composable
private fun SmallToggleChip(
label: String,
active: Boolean,
modifier: Modifier = Modifier,
onClick: () -> Unit
) {
val colors = LocalVanguardColors.current
Box(
modifier = modifier
.clip(RoundedCornerShape(10.dp))
.background(if (active) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (active) colors.accent else colors.cardBorder, RoundedCornerShape(10.dp))
.clickable { onClick() }
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (active) colors.accent else colors.text,
fontSize = 10.sp,
fontWeight = FontWeight.Bold
)
}
}
