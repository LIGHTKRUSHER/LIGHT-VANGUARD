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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.ui.components.AutoRevertResolutionDialog
import com.lightkrusher.vanguard.ui.components.HighRiskConfirmDialog
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.components.VanguardSafetyWhitelist
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemNetScreen(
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

    val isRootUid0 = remember {
        runCatching {
            Runtime.getRuntime().exec(arrayOf("su", "-c", "id -u")).inputStream.bufferedReader().readText().trim() == "0"
        }.getOrDefault(false)
    }

    val userAppsList = remember(context) {
        runCatching {
            val pm = context.packageManager
            pm.getInstalledApplications(0)
                .filter { (it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0 }
                .map { (pm.getApplicationLabel(it)?.toString() ?: it.packageName) to it.packageName }
                .sortedBy { it.first.lowercase() }
        }.getOrDefault(emptyList())
    }

    // 1. Custom Resolution & DPI
    var customWidth by remember { mutableStateOf("1080") }
    var customHeight by remember { mutableStateOf("2400") }
    var customDpi by remember { mutableStateOf("420") }
    var pendingAutoRevertSummary by remember { mutableStateOf<String?>(null) }

    // 2. Smart Debloater & No-Root Firewall
    var appQuery by remember { mutableStateOf("") }
    var selectedPkg by remember { mutableStateOf("") }
    var pendingDebloatAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    // 3. Battery & Thermal
    var spoofBatteryPct by remember { mutableIntStateOf(100) }

    // 4. Private DNS
    var activeDnsHost by remember {
        mutableStateOf(prefs.getString("vg_net_dns", "default") ?: "default")
    }

    // 5. Camera & Mic Privacy Kill Switch
    var camBlocked by remember { mutableStateOf(prefs.getBoolean("vg_priv_cam_off", false)) }
    var micBlocked by remember { mutableStateOf(prefs.getBoolean("vg_priv_mic_off", false)) }

    // 6. SonicPulse EQ & Bluetooth Codec
    var selectedAudioPreset by remember { mutableStateOf("FOOTSTEP") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = if (isId) "SYSTEM, NETWORK & AUDIO • Kontrol Tingkat Lanjut" else "SYSTEM, NETWORK & AUDIO • Advanced Control",
            guideText = if (isId) {
                "Perubahan Resolusi/DPI dilindungi timer Auto-Revert 15 detik agar layar tidak terkunci. " +
                    "Paket inti Android dikunci otomatis dari Smart Debloater demi mencegah bootloop."
            } else {
                "Resolution/DPI changes are protected by a 15-second Auto-Revert timer. " +
                    "Core Android packages are automatically locked from Smart Debloater to prevent bootloop."
            }
        )

        // 1. CUSTOM RESOLUTION & DPI CHANGER (AUTO-REVERT 15 DETIK)
        SysSectionCard(
            icon = Icons.Rounded.Settings,
            title = if (isId) "Custom Resolution & DPI (15s Auto-Revert)" else "Custom Resolution & DPI (15s Auto-Revert)",
            subtitle = if (isId) "Ubah skala layar & kepadatan piksel dengan perlindungan mundur otomatis" else "Change screen size & density with automatic 15s rollback"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = customWidth,
                    onValueChange = { customWidth = it.filter { c -> c.isDigit() } },
                    singleLine = true,
                    label = { Text("Width", fontSize = 10.sp) },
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
                OutlinedTextField(
                    value = customHeight,
                    onValueChange = { customHeight = it.filter { c -> c.isDigit() } },
                    singleLine = true,
                    label = { Text("Height", fontSize = 10.sp) },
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
                OutlinedTextField(
                    value = customDpi,
                    onValueChange = { customDpi = it.filter { c -> c.isDigit() } },
                    singleLine = true,
                    label = { Text("DPI", fontSize = 10.sp) },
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
            }

            // Preset cepat Resolusi/DPI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("720p Lite", "720x1600", "320"),
                    Triple("1080p Crisp", "1080x2400", "440"),
                    Triple("Compact 480", "1080x2400", "480")
                ).forEach { (label, res, dpi) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .clickable {
                                val parts = res.split("x")
                                customWidth = parts[0]
                                customHeight = parts[1]
                                customDpi = dpi
                            }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = colors.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val w = customWidth.toIntOrNull() ?: 0
                        val h = customHeight.toIntOrNull() ?: 0
                        val d = customDpi.toIntOrNull() ?: 0
                        if (w !in 480..2560 || h !in 800..4096 || d !in 160..720) {
onNotify(if (isId) "Nilai Resolusi/DPI di luar batas aman!" else "Resolution/DPI values out of safe range!")
return@Button
}
backend.runShellCommand("wm size ${w}x${h}")
backend.runShellCommand("wm density $d")
pendingAutoRevertSummary = "${w}x${h} @ ${d} DPI"
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = if (isId) "Terapkan DPI/Res" else "Apply DPI/Res",
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
Button(
onClick = {
backend.runShellCommand("wm size reset")
backend.runShellCommand("wm density reset")
onNotify(if (isId) "Resolusi & DPI dikembalikan ke pabrik." else "Display size & density reset to factory.")
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.08f),
contentColor = colors.text
)
) {
Text(
text = if (isId) "Reset Pabrik" else "Factory Reset",
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
// 2. SMART DEBLOATER, FREEZER & NO-ROOT APP FIREWALL
SysSectionCard(
icon = Icons.Rounded.Warning,
title = if (isId) "Smart Debloater, Freezer & App Firewall" else "Smart Debloater, Freezer & App Firewall",
subtitle = if (isId) "Kelola bloatware, bekukan aplikasi, & blokir internet per-aplikasi" else "Freeze bloatware, restore packages & block per-app internet"
) {
OutlinedTextField(
value = appQuery,
onValueChange = { appQuery = it },
singleLine = true,
placeholder = {
Text(
text = if (isId) "Cari aplikasi atau ketik package..." else "Search app or type package...",
fontSize = 11.5.sp,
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
val matchedApps = remember(userAppsList, appQuery) {
val q = appQuery.trim().lowercase()
if (q.isEmpty()) userAppsList.take(4)
else userAppsList.filter { (label, pkg) ->
label.lowercase().contains(q) || pkg.lowercase().contains(q)
}.take(5)
}
Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
matchedApps.forEach { (label, pkg) ->
val protected = VanguardSafetyWhitelist.isProtectedPackage(pkg)
val isSelected = selectedPkg == pkg
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(
if (isSelected) colors.accent.copy(alpha = 0.16f)
else Color.White.copy(alpha = 0.03f)
)
.border(
1.dp,
if (isSelected) colors.accent else Color.Transparent,
RoundedCornerShape(10.dp)
)
.clickable { selectedPkg = pkg }
.padding(horizontal = 10.dp, vertical = 7.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(
text = label,
color = colors.text,
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
Text(
text = pkg,
color = colors.muted,
fontSize = 9.5.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
if (protected) {
Text(
text = "PROTECTED",
color = colors.warn,
fontSize = 9.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
val activePkg = selectedPkg.ifBlank { appQuery.trim() }
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
Button(
onClick = {
if (activePkg.isEmpty()) return@Button
if (VanguardSafetyWhitelist.isProtectedPackage(activePkg)) {
onNotify(if (isId) "DIBLOKIR: Paket inti sistem dilindungi!" else "BLOCKED: Core system package is protected!")
return@Button
}
pendingDebloatAction = "Freeze / Disable $activePkg" to {
backend.runShellCommand("pm disable-user --user 0 $activePkg")
onNotify("Frozen: $activePkg")
}
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.danger.copy(alpha = 0.2f),
contentColor = colors.danger
)
) {
Text("Freeze", fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
Button(
onClick = {
if (activePkg.isEmpty()) return@Button
backend.runShellCommand("pm enable $activePkg")
backend.runShellCommand("cmd package install-existing --user 0 $activePkg")
onNotify("Restored: $activePkg")
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.ok.copy(alpha = 0.18f),
contentColor = colors.ok
)
) {
Text("Restore", fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
Button(
onClick = {
if (activePkg.isEmpty()) return@Button
backend.runShellCommand("cmd connectivity set-package-networking-enabled false $activePkg")
onNotify("Firewall Blocked Net -> $activePkg")
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent.copy(alpha = 0.16f),
contentColor = colors.accent
)
) {
Text("Block Net", fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
}
}
// 3. DEEP DOZE, TRIM CACHE & BATTERY SPOOFER
SysSectionCard(
icon = Icons.Rounded.Refresh,
title = if (isId) "Deep Doze, Cache Cleaner & Battery Spoofer" else "Deep Doze, Cache Cleaner & Battery Spoofer",
subtitle = if (isId) "Hemat baterai ekstrem, bersihkan cache & simulasi status baterai" else "Force idle doze, trim app caches & spoof battery status"
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Button(
onClick = {
backend.runShellCommand("dumpsys deviceidle force-idle")
onNotify("Deep Doze Force-Idle diaktifkan!")
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent.copy(alpha = 0.16f),
contentColor = colors.accent
)
) {
Text("Force Deep Doze", fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
Button(
onClick = {
backend.runShellCommand("pm trim-caches 999999999999")
onNotify(if (isId) "Cache seluruh aplikasi dibersihkan!" else "Global app caches trimmed!")
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.08f),
contentColor = colors.text
)
) {
Text("Trim All Cache", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "Fake Battery Level: $spoofBatteryPct%",
color = colors.text,
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
MiniChipBtn("Set $spoofBatteryPct%") {
backend.runShellCommand("dumpsys battery set level $spoofBatteryPct")
onNotify("Battery level spoofed -> $spoofBatteryPct%")
}
MiniChipBtn("Reset") {
backend.runShellCommand("dumpsys battery reset")
onNotify("Battery telemetry reset to real hardware.")
}
}
}
Slider(
value = spoofBatteryPct.toFloat(),
onValueChange = { spoofBatteryPct = it.roundToInt().coerceIn(1, 100) },
valueRange = 1f..100f,
colors = SliderDefaults.colors(
thumbColor = colors.accent,
activeTrackColor = colors.accent
)
)
}
// 4. PRIVATE DNS ADBLOCKER & 5G/LTE RADIOINFO
SysSectionCard(
icon = Icons.Rounded.Settings,
title = if (isId) "Private DNS AdBlocker & 5G/LTE Band Lock" else "Private DNS AdBlocker & 5G/LTE Band Lock",
subtitle = if (isId) "Blokir iklan sistem tanpa VPN & buka menu tersembunyi RadioInfo" else "System-wide adblock via Private DNS & hidden RadioInfo"
) {
FlowRow(
horizontalArrangement = Arrangement.spacedBy(6.dp),
verticalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf(
"default" to "Off / Auto",
"adguard-dns.com" to "AdGuard DNS",
"one.one.one.one" to "Cloudflare 1.1.1.1",
"dns.quad9.net" to "Quad9 Security"
).forEach { (host, label) ->
val picked = activeDnsHost == host
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (picked) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) colors.accent else colors.cardBorder, RoundedCornerShape(8.dp))
.clickable {
activeDnsHost = host
prefs.edit().putString("vg_net_dns", host).apply()
if (host == "default") {
backend.runShellCommand("settings put global private_dns_mode opportunistic")
backend.runShellCommand("settings delete global private_dns_specifier")
} else {
backend.runShellCommand("settings put global private_dns_mode hostname")
backend.runShellCommand("settings put global private_dns_specifier $host")
}
onNotify("Private DNS: $label")
}
.padding(horizontal = 10.dp, vertical = 6.dp)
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
Button(
onClick = {
backend.runShellCommand("am start -n com.android.phone/.settings.RadioInfo")
backend.runShellCommand("am start -n com.android.settings/.RadioInfo")
onNotify(if (isId) "Membuka menu tersembunyi 5G/LTE RadioInfo..." else "Opening hidden 5G/LTE RadioInfo...")
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color(0xFF1E293B),
contentColor = colors.accent
)
) {
Text(
text = if (isId) "Buka Secret 5G / LTE Only (RadioInfo)" else "Open Secret 5G / LTE Only (RadioInfo)",
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
}
// 5. SONICPULSE AUDIO EQ & PRIVACY SENSOR KILL SWITCH
SysSectionCard(
icon = Icons.Rounded.Lock,
title = if (isId) "SonicPulse EQ & Hardware Privacy Kill Switch" else "SonicPulse EQ & Hardware Privacy Kill Switch",
subtitle = if (isId) "Profil audio langkah kaki (FPS) & blokir Kamera/Mikrofon global" else "Footstep EQ presets & hardware Camera/Mic sensor kill switch"
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf(
"FOOTSTEP" to "FPS Footstep",
"BASS" to "Deep Bass",
"VOCAL" to "Clear Voice"
).forEach { (preset, label) ->
val picked = selectedAudioPreset == preset
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(8.dp))
.background(if (picked) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) colors.accent else colors.cardBorder, RoundedCornerShape(8.dp))
.clickable {
selectedAudioPreset = preset
prefs.edit().putString("vg_audio_eq_preset", preset).apply()
context.sendBroadcast(
Intent("com.lightkrusher.vanguard.UPDATE_AUDIO_EQ").setPackage(context.packageName)
)
onNotify("SonicPulse EQ: $label")
}
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(label, color = if (picked) colors.accent else colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
}
}
}
// Camera Kill Switch
SysToggleRow(
title = if (isId) "Matikan Sensor Kamera Global" else "Disable Camera Sensor Globally",
desc = "cmd sensor_privacy enable 0 camera",
checked = camBlocked,
onCheckedChange = { off ->
camBlocked = off
prefs.edit().putBoolean("vg_priv_cam_off", off).apply()
val action = if (off) "enable" else "disable"
backend.runShellCommand("cmd sensor_privacy $action 0 camera")
onNotify(if (off) "Sensor Kamera DIMATIKAN" else "Sensor Kamera DIAKTIFKAN")
}
)
// Mic Kill Switch
SysToggleRow(
title = if (isId) "Matikan Sensor Mikrofon Global" else "Disable Microphone Sensor Globally",
desc = "cmd sensor_privacy enable 0 microphone",
checked = micBlocked,
onCheckedChange = { off ->
micBlocked = off
prefs.edit().putBoolean("vg_priv_mic_off", off).apply()
val action = if (off) "enable" else "disable"
backend.runShellCommand("cmd sensor_privacy $action 0 microphone")
onNotify(if (off) "Sensor Mikrofon DIMATIKAN" else "Sensor Mikrofon DIAKTIFKAN")
}
)
}
// 6. ZRAM / SWAP MANAGER (ROOT UID 0)
SysSectionCard(
icon = Icons.Rounded.Build,
title = "ZRAM & Virtual Swap Optimizer (Root UID 0)",
subtitle = if (isId) "Atur swappiness kernel & bersihkan halaman memori" else "Tune kernel vm.swappiness & drop clean page caches"
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Button(
onClick = {
backend.runShellCommand("sysctl -w vm.swappiness=20")
backend.runShellCommand("sync && echo 3 > /proc/sys/vm/drop_caches")
onNotify("ZRAM Swappiness=20 & Cache Cleared (Root)!")
},
enabled = isRootUid0,
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text("Gaming ZRAM (20)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
Button(
onClick = {
backend.runShellCommand("sysctl -w vm.swappiness=60")
onNotify("ZRAM Swappiness dikembalikan ke 60.")
},
enabled = isRootUid0,
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.08f),
contentColor = colors.text
)
) {
Text("Default (60)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
}
}
}
}
// Lapisan 4A: Dialog Auto-Revert 15 Detik setelah ubah Resolusi/DPI
pendingAutoRevertSummary?.let { summary ->
AutoRevertResolutionDialog(
appliedSummary = summary,
langCode = effLang,
onKeepChanges = {
pendingAutoRevertSummary = null
onNotify(if (isId) "Konfigurasi layar disimpan: $summary" else "Display configuration saved: $summary")
},
onRevertNow = {
backend.runShellCommand("wm size reset")
backend.runShellCommand("wm density reset")
pendingAutoRevertSummary = null
onNotify(if (isId) "Layar otomatis dikembalikan ke resolusi pabrik." else "Display reverted to factory default.")
}
)
}
// Lapisan 3: Dialog Konfirmasi Zona Bahaya untuk Freeze/Debloat
pendingDebloatAction?.let { (name, action) ->
HighRiskConfirmDialog(
featureName = name,
warningDetail = if (isId) {
"Membekukan aplikasi yang terhubung dengan layanan sistem dapat menyebabkan aplikasi lain berhenti. Anda bisa memulihkannya kapan saja dengan tombol Restore."
} else {
"Freezing an app linked to system services may cause dependent apps to stop. You can restore it anytime using the Restore button."
},
langCode = effLang,
onConfirm = action,
onDismiss = { pendingDebloatAction = null }
)
}
}
@Composable
private fun SysSectionCard(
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
private fun SysToggleRow(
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
fontSize = 10.sp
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
private fun MiniChipBtn(label: String, onClick: () -> Unit) {
val colors = LocalVanguardColors.current
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(colors.accent.copy(alpha = 0.16f))
.clickable { onClick() }
.padding(horizontal = 9.dp, vertical = 5.dp)
) {
Text(
text = label,
color = colors.accent,
fontSize = 10.5.sp,
fontWeight = FontWeight.Bold
)
}
}
