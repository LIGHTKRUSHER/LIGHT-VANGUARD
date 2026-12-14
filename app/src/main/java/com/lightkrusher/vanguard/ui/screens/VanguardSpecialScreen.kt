package com.lightkrusher.vanguard.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.ui.components.HighRiskConfirmDialog
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import java.util.Locale

private data class HiddenSettingEntry(
    val namespace: String, // "system", "secure", "global"
    val key: String,
    val title: String,
    val hintValues: String
)

private val HIDDEN_SETTINGS_CATALOG = listOf(
    HiddenSettingEntry("global", "animator_duration_scale", "Animator Duration Scale", "0.0 / 0.5 / 1.0"),
    HiddenSettingEntry("global", "window_animation_scale", "Window Animation Scale", "0.0 / 0.5 / 1.0"),
    HiddenSettingEntry("global", "transition_animation_scale", "Transition Animation Scale", "0.0 / 0.5 / 1.0"),
    HiddenSettingEntry("system", "peak_refresh_rate", "Peak Refresh Rate (Hz)", "60 / 90 / 120 / 144"),
    HiddenSettingEntry("system", "min_refresh_rate", "Min Refresh Rate (Hz)", "60 / 90 / 120"),
    HiddenSettingEntry("global", "cached_apps_freezer", "Cached Apps Freezer", "enabled / disabled"),
    HiddenSettingEntry("global", "ram_expand_size_list", "RAM Plus / Virtual RAM", "0 / 2048 / 4096"),
    HiddenSettingEntry("global", "heads_up_notifications_enabled", "Heads-Up Popups", "0 / 1"),
    HiddenSettingEntry("secure", "tap_duration_threshold", "Tap Duration Threshold (ms)", "25 / 50 / 80"),
    HiddenSettingEntry("secure", "long_press_timeout", "Long Press Timeout (ms)", "200 / 300 / 400"),
    HiddenSettingEntry("system", "pointer_speed", "Pointer Sensitivity Speed", "-7 .. 7"),
    HiddenSettingEntry("global", "private_dns_mode", "Private DNS Mode", "off / opportunistic / hostname"),
    HiddenSettingEntry("global", "wifi_scan_always_enabled", "Wi-Fi Background Scanning", "0 / 1"),
    HiddenSettingEntry("global", "ble_scan_always_enabled", "Bluetooth Background Scanning", "0 / 1"),
    HiddenSettingEntry("global", "low_power", "System Battery Saver", "0 / 1"),
    HiddenSettingEntry("system", "screen_off_timeout", "Screen Timeout (ms)", "30000 / 60000 / 300000")
)

@Composable
fun VanguardSpecialScreen(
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

    // 1. Mode Banco (Banking Safety Guard)
    var bancoModeActive by remember { mutableStateOf(prefs.getBoolean("vg_banco_mode", false)) }
    var bancoAuditStatus by remember { mutableStateOf("") }

    // 2. Battery Health Analyzer
    var batteryHealthPct by remember { mutableStateOf("--") }
    var batteryChargeCounter by remember { mutableStateOf("--") }
    var batteryTempVolt by remember { mutableStateOf("--") }

    // 3. Hidden Settings Catalog
    var settingSearch by remember { mutableStateOf("") }
    var selectedSetting by remember { mutableStateOf(HIDDEN_SETTINGS_CATALOG.first()) }
    var settingValueInput by remember { mutableStateOf("") }

    // 4. Boot-Persist Guard & Shell Terminal
    var bootPersistEnabled by remember {
        mutableStateOf(prefs.getBoolean("vg_boot_persist_enabled", true))
    }
    var shellCmdInput by remember { mutableStateOf("getprop ro.build.version.release") }
    var shellCmdOutput by remember { mutableStateOf("") }
    var pendingShellConfirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    fun refreshBatteryTelemetry() {
        val dump = runCatching { backend.runShellCommand("dumpsys battery") }.getOrDefault("")
        val level = Regex("level:\\s*(\\d+)").find(dump)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val counterUah = Regex("Charge counter:\\s*(\\d+)").find(dump)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        val tempTenth = Regex("temperature:\\s*(\\d+)").find(dump)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val voltMv = Regex("voltage:\\s*(\\d+)").find(dump)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

        if (level > 0 && counterUah > 0L) {
            val currentMah = counterUah / 1000.0
            val estimatedFullMah = (currentMah / (level / 100.0)).toInt()
            // Estimasi kesehatan relatif terhadap 5000 mAh jika kapasitas desain tidak diekspos kernel
            val designGuess = if (estimatedFullMah > 5200) 6000 else if (estimatedFullMah > 4200) 5000 else 4500
            val health = ((estimatedFullMah.toFloat() / designGuess) * 100f).coerceIn(50f, 100f)
            batteryHealthPct = String.format(Locale.US, "~%.0f%% (%d mAh)", health, estimatedFullMah)
            batteryChargeCounter = "${currentMah.toInt()} mAh ($level%)"
        } else {
            batteryHealthPct = if (isId) "Terbaca ($level%)" else "Detected ($level%)"
            batteryChargeCounter = "$level%"
        }
        batteryTempVolt = String.format(Locale.US, "%.1f°C • %.2fV", tempTenth / 10f, voltMv / 1000f)
    }

    LaunchedEffect(Unit) {
        refreshBatteryTelemetry()
        val currentVal = runCatching {
            backend.runShellCommand("settings get ${selectedSetting.namespace} ${selectedSetting.key}")
        }.getOrDefault("").trim()
        settingValueInput = if (currentVal == "null") "" else currentVal
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = if (isId) "VANGUARD SPECIAL • Mode Banco, Baterai & Labs" else "VANGUARD SPECIAL • Banco Mode, Battery & Labs",
            guideText = if (isId) {
                "Aktifkan Mode Banco sebelum membuka aplikasi M-Banking agar semua overlay layar dimatikan sementara. " +
                    "Boot-Persist Guard akan otomatis membatalkan penerapan ulang jika HP mengalami restart mendadak."
            } else {
                "Enable Banco Mode before opening banking apps to temporarily suspend all screen overlays. " +
                    "Boot-Persist Guard automatically cancels re-apply if an unexpected reboot occurs."
            }
        )

        // 1. MODE BANCO (BANKING & M-BANKING SAFETY GUARD)
        SpecialCard(
            icon = Icons.Rounded.Lock,
            title = "Mode Banco (Banking & E-Wallet Safety)",
            subtitle = if (isId) "Matikan semua overlay sementara & audit keamanan sebelum M-Banking" else "Temporarily disable all overlays & audit environment for banking apps"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (bancoModeActive) colors.ok.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
                    .border(
                        1.dp,
                        if (bancoModeActive) colors.ok.copy(alpha = 0.45f) else colors.cardBorder,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        val next = !bancoModeActive
                        bancoModeActive = next
                        prefs.edit().putBoolean("vg_banco_mode", next).apply()
                        if (next) {
                            // Matikan semua overlay sementara agar M-Banking tidak mendeteksi overlay
                            prefs.edit()
                                .putBoolean("vg_ov_crosshair", false)
                                .putBoolean("vg_ov_hud", false)
                                .putBoolean("vg_ov_blackscreen", false)
                                .putBoolean("vg_ui_dynamic_pill", false)
.putBoolean("vg_ui_ios_cc", false)
.putBoolean("vg_ui_assistive", false)
.putBoolean("vg_ui_standby", false)
.putBoolean("vg_ui_edge_light", false)
.apply()
context.sendBroadcast(
Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName)
)
val devOpt = backend.runShellCommand("settings get global development_settings_enabled").trim()
bancoAuditStatus = if (devOpt == "1") {
if (isId) "Overlay DIMATIKAN • Catatan: Developer Options masih aktif"
else "Overlays DISABLED • Note: Developer Options still ON"
} else {
if (isId) "AMAN • Semua overlay dimatikan & siap M-Banking"
else "SAFE • All overlays disabled & ready for banking"
}
onNotify("Mode Banco AKTIF!")
} else {
bancoAuditStatus = ""
onNotify("Mode Banco dimatikan.")
}
}
.padding(horizontal = 12.dp, vertical = 10.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text(
text = if (isId) "Aktifkan Mode Banco Aman" else "Enable Safe Banco Mode",
color = colors.text,
fontSize = 12.5.sp,
fontWeight = FontWeight.Bold
)
Text(
text = if (isId) "Hentikan Crosshair, Pill, HUD & AssistiveTouch seketika" else "Instantly stop Crosshair, Pill, HUD & AssistiveTouch",
color = colors.muted,
fontSize = 10.5.sp
)
}
Switch(
checked = bancoModeActive,
onCheckedChange = null,
colors = SwitchDefaults.colors(
checkedThumbColor = Color(0xFF040812),
checkedTrackColor = colors.ok
)
)
}
if (bancoAuditStatus.isNotBlank()) {
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
Icon(
imageVector = Icons.Rounded.CheckCircle,
contentDescription = null,
tint = colors.ok,
modifier = Modifier.size(15.dp)
)
Text(
text = bancoAuditStatus,
color = colors.ok,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
// 2. BATTERY HEALTH & CHARGE CYCLE ANALYZER
SpecialCard(
icon = Icons.Rounded.Refresh,
title = "Battery Health & Telemetry Analyzer",
subtitle = if (isId) "Estimasi kapasitas aktual baterai, voltase & suhu kernel" else "Real-time battery capacity estimate, voltage & thermal telemetry"
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
StatBox(
label = if (isId) "Kesehatan" else "Est. Health",
value = batteryHealthPct,
modifier = Modifier.weight(1f)
)
StatBox(
label = if (isId) "Suhu & Volt" else "Temp & Volt",
value = batteryTempVolt,
modifier = Modifier.weight(1f)
)
}
Button(
onClick = {
refreshBatteryTelemetry()
onNotify(if (isId) "Telemetri baterai diperbarui." else "Battery telemetry refreshed.")
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent.copy(alpha = 0.16f),
contentColor = colors.accent
)
) {
Text(
text = if (isId) "Pindai Ulang Kesehatan Baterai" else "Re-Scan Battery Health",
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
}
// 3. HIDDEN ANDROID SETTINGS DATABASE EXPLORER
SpecialCard(
icon = Icons.Rounded.Search,
title = "Hidden Android Settings Explorer",
subtitle = if (isId) "Baca & ubah parameter tersembunyi system / secure / global" else "Inspect & edit hidden system / secure / global keys"
) {
OutlinedTextField(
value = settingSearch,
onValueChange = { settingSearch = it },
singleLine = true,
placeholder = {
Text(
text = if (isId) "Cari parameter (misal: refresh_rate, animator)..." else "Search key (e.g. refresh_rate, animator)...",
fontSize = 11.sp,
color = colors.muted
)
},
shape = RoundedCornerShape(10.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedBorderColor = colors.accent,
unfocusedBorderColor = colors.cardBorder,
focusedContainerColor = Color(0xFF0A0F1D),
unfocusedContainerColor = Color(0xFF0A0F1D),
focusedTextColor = colors.text,
unfocusedTextColor = colors.text
),
modifier = Modifier.fillMaxWidth()
)
val filteredSettings = remember(settingSearch) {
val q = settingSearch.trim().lowercase()
HIDDEN_SETTINGS_CATALOG.filter {
q.isEmpty() || it.key.lowercase().contains(q) || it.title.lowercase().contains(q)
}.take(5)
}
Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
filteredSettings.forEach { item ->
val picked = selectedSetting.key == item.key
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(9.dp))
.background(if (picked) colors.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.03f))
.border(1.dp, if (picked) colors.accent else Color.Transparent, RoundedCornerShape(9.dp))
.clickable {
selectedSetting = item
val cur = runCatching {
backend.runShellCommand("settings get ${item.namespace} ${item.key}")
}.getOrDefault("").trim()
settingValueInput = if (cur == "null") "" else cur
}
.padding(horizontal = 10.dp, vertical = 7.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(item.title, color = colors.text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
Text("${item.namespace} • ${item.key}", color = colors.muted, fontSize = 9.5.sp)
}
Text(item.hintValues, color = colors.accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
}
}
}Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalAlignment = Alignment.CenterVertically
) {
OutlinedTextField(
value = settingValueInput,
onValueChange = { settingValueInput = it },
singleLine = true,
label = { Text(selectedSetting.key, fontSize = 10.sp) },
shape = RoundedCornerShape(10.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedBorderColor = colors.accent,
unfocusedBorderColor = colors.cardBorder,
focusedContainerColor = Color(0xFF0A0F1D),
unfocusedContainerColor = Color(0xFF0A0F1D),
focusedTextColor = colors.text,
unfocusedTextColor = colors.text
),
modifier = Modifier.weight(1f)
)
Button(
onClick = {
val v = settingValueInput.trim()
if (v.isEmpty()) return@Button
backend.runShellCommand("settings put ${selectedSetting.namespace} ${selectedSetting.key} $v")
onNotify("Updated ${selectedSetting.key} = $v")
},
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text("Write", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
}
}
}
// 4. BOOT-PERSIST GUARD & INTERACTIVE SHELL LABS
SpecialCard(
icon = Icons.Rounded.Build,
title = "Boot-Persist Guard & Shell Terminal",
subtitle = if (isId) "Pemulihan otomatis pasca-boot & terminal perintah langsung" else "Safe post-boot restoration & interactive shell runner"
) {
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(Color.White.copy(alpha = 0.03f))
.clickable {
bootPersistEnabled = !bootPersistEnabled
prefs.edit().putBoolean("vg_boot_persist_enabled", bootPersistEnabled).apply()
onNotify(if (bootPersistEnabled) "Boot-Persist Guard AKTIF" else "Boot-Persist Guard nonaktif")
}
.padding(horizontal = 10.dp, vertical = 7.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(
text = if (isId) "Auto-Restore Aman Saat Boot" else "Safe Auto-Restore on Boot",
color = colors.text,
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
Text(
text = if (isId) "Otomatis batal jika terdeteksi boot tidak normal" else "Auto-aborts if abnormal reboot is detected",
color = colors.muted,
fontSize = 10.sp
)
}
Switch(
checked = bootPersistEnabled,
onCheckedChange = null,
colors = SwitchDefaults.colors(
checkedThumbColor = Color(0xFF040812),
checkedTrackColor = colors.accent
)
)
}
OutlinedTextField(
value = shellCmdInput,
onValueChange = { shellCmdInput = it },
singleLine = true,
label = { Text("Shell Command (UID 2000 / UID 0)", fontSize = 10.5.sp) },
shape = RoundedCornerShape(10.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedBorderColor = colors.accent,
unfocusedBorderColor = colors.cardBorder,
focusedContainerColor = Color(0xFF0A0F1D),
unfocusedContainerColor = Color(0xFF0A0F1D),
focusedTextColor = colors.text,
unfocusedTextColor = colors.text
),
modifier = Modifier.fillMaxWidth()
)
Button(
onClick = {
val cmd = shellCmdInput.trim()
if (cmd.isEmpty()) return@Button
val lower = cmd.lowercase()
if (lower.contains("rm -rf") || lower.contains("mkfs") || lower.contains("reboot bootloader")) {
onNotify(if (isId) "DIBLOKIR: Perintah destruktif dilarang!" else "BLOCKED: Destructive command rejected!")
return@Button
}
pendingShellConfirm = cmd to {
val out = backend.runShellCommand(cmd)
shellCmdOutput = out.ifBlank { "(exit 0 • no output)" }
}
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color(0xFF1E293B),
contentColor = colors.accent
)
) {
Text(
text = if (isId) "Jalankan Perintah Shell" else "Execute Shell Command",
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
if (shellCmdOutput.isNotBlank()) {
Box(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(Color(0xFF050811))
.border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
.padding(10.dp)
) {
Text(
text = shellCmdOutput,
color = colors.accent,
fontSize = 10.5.sp,
fontFamily = FontFamily.Monospace
)
}
}
}
}
pendingShellConfirm?.let { (cmd, action) ->
HighRiskConfirmDialog(
featureName = "Shell: $cmd",
warningDetail = if (isId) {
"Perintah shell dijalankan langsung dengan hak akses Shizuku/Root Anda. Pastikan sintaks perintah sudah benar."
} else {
"This shell command runs directly under your Shizuku/Root privileges. Ensure the syntax is valid."
},
langCode = effLang,
onConfirm = action,
onDismiss = { pendingShellConfirm = null }
)
}
}
@Composable
private fun SpecialCard(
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
private fun StatBox(
label: String,
value: String,
modifier: Modifier = Modifier
) {
val colors = LocalVanguardColors.current
Column(
modifier = modifier
.clip(RoundedCornerShape(10.dp))
.background(Color.White.copy(alpha = 0.04f))
.padding(horizontal = 10.dp, vertical = 8.dp)
) {
Text(text = label, color = colors.muted, fontSize = 10.sp)
Text(text = value, color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
}
