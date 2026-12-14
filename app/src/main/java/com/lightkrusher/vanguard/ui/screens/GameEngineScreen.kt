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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.model.DEFAULT_GAME_PACKAGE
import com.lightkrusher.vanguard.ui.components.HighRiskConfirmDialog
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Helper Auto-Deteksi Bahasa Sistem HP jika user memakai mode "auto" atau belum memilih manual,
 * sambil tetap mempertahankan bahasa manual yang sudah dipilih di aplikasi.
 */
fun resolveEffectiveLang(langCode: String): String {
    val supported = setOf("id", "en", "ja", "zh", "es", "pt", "ru")
    if (langCode in supported) return langCode
    val sysLang = Locale.getDefault().language.lowercase(Locale.ROOT)
    return if (sysLang in supported) sysLang else "en"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameEngineScreen(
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
    val userAppsList = remember(context) {
    runCatching {
        val pm = context.packageManager
        pm.getInstalledApplications(0)
            .filter { (it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0 }
            .map { (pm.getApplicationLabel(it)?.toString() ?: it.packageName) to it.packageName }
            .sortedBy { it.first.lowercase() }
    }.getOrDefault(emptyList())
}
    
    var targetPkg by remember {
        mutableStateOf(prefs.getString("vg_target_game_pkg", DEFAULT_GAME_PACKAGE) ?: DEFAULT_GAME_PACKAGE)
    }
    var showAppPicker by remember { mutableStateOf(false) }
    var appFilter by remember { mutableStateOf("") }

    // Parameter Per-Game
    var downscaleRatio by remember {
        mutableFloatStateOf(prefs.getFloat("vg_game_scale_$targetPkg", 1.0f))
    }
    var gameMode by remember {
        mutableStateOf(prefs.getString("vg_game_mode_$targetPkg", "performance") ?: "performance")
    }
    var dexoptMode by remember { mutableStateOf("speed") }

    // Status Read Confirmation Audit (Gaya VOID)
    var auditBadge by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    // Overlay & Blocker States (tersimpan di SharedPreferences agar dibaca Overlay Service)
    var crosshairEnabled by remember {
        mutableStateOf(prefs.getBoolean("vg_ov_crosshair", false))
    }
    var crosshairShape by remember {
        mutableStateOf(prefs.getString("vg_ov_crosshair_shape", "CROSS") ?: "CROSS")
    }
    var crosshairSize by remember {
        mutableFloatStateOf(prefs.getFloat("vg_ov_crosshair_size", 22f))
    }
    var crosshairOffsetX by remember {
        mutableIntStateOf(prefs.getInt("vg_ov_crosshair_x", 0))
    }
    var crosshairOffsetY by remember {
        mutableIntStateOf(prefs.getInt("vg_ov_crosshair_y", 0))
    }

    var hudEnabled by remember {
        mutableStateOf(prefs.getBoolean("vg_ov_hud", false))
    }
    var blackScreenEnabled by remember {
        mutableStateOf(prefs.getBoolean("vg_ov_blackscreen", false))
    }
    var headsUpBlocked by remember {
        mutableStateOf(prefs.getBoolean("vg_game_block_headsup", false))
    }

    // Dialog Konfirmasi Bahaya untuk SurfaceFlinger
    var pendingHighRiskAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    fun ensureOverlayPermission(): Boolean {
        if (Settings.canDrawOverlays(context)) return true
        // Coba izinkan otomatis via Shizuku appops jika siap, atau buka Settings Overlay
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Lapisan 2 Keamanan: Banner Panduan Tab
        TabSafetyBanner(
            title = if (isId) "GAME ENGINE • Panduan & Keamanan" else "GAME ENGINE • Guide & Safety",
            guideText = if (isId) {
                "Pilih paket game target terlebih dahulu agar Downscale, Game Mode, dan DexOpt bekerja presisi. " +
                    "SurfaceFlinger Tuner memiliki konfirmasi ganda karena memodifikasi compositor layar."
            } else {
                "Select your target game package first so Downscale, Game Mode, and DexOpt apply accurately. " +
                    "SurfaceFlinger Tuner requires double confirmation as it modifies the display compositor."
            }
        )

        // 1. TARGET GAME SELECTOR & PER-GAME PROFILE
        EngineSectionCard(
            icon = Icons.Rounded.PlayArrow,
            title = if (isId) "Target Game & Profil Per-Game" else "Target Game & Per-Game Profile",
            subtitle = if (isId) "Simpan setelan khusus untuk tiap paket game" else "Save isolated tuning per game package"
        ) {
            OutlinedTextField(
                value = targetPkg,
                onValueChange = { pkg ->
                    targetPkg = pkg
                    prefs.edit().putString("vg_target_game_pkg", pkg).apply()
                    downscaleRatio = prefs.getFloat("vg_game_scale_$pkg", 1.0f)
                    gameMode = prefs.getString("vg_game_mode_$pkg", "performance") ?: "performance"
                },
                singleLine = true,
                label = {
                    Text(
                        text = if (isId) "Package Name Game" else "Game Package Name",
                        fontSize = 11.sp
                    )
                },
                shape = RoundedCornerShape(12.dp),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAppPicker = !showAppPicker },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent.copy(alpha = 0.16f),
                        contentColor = colors.accent
                    )
                ) {
                    Text(
                        text = if (showAppPicker) {
                          if (isId) "Tutup Daftar Game" else "Close App List"
} else {
if (isId) "Pilih dari Aplikasi (${userAppsList.size})" else "Pick Installed App (${userAppsList.size})"
},
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
}
if (showAppPicker) {
OutlinedTextField(
value = appFilter,
onValueChange = { appFilter = it },
singleLine = true,
placeholder = {
Text(
text = if (isId) "Cari nama atau package..." else "Search app or package...",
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
val filtered = remember(userAppsList, appFilter) {
    val q = appFilter.trim().lowercase()
    userAppsList.filter { (label, pkg) ->
        q.isEmpty() || label.lowercase().contains(q) || pkg.lowercase().contains(q)
    }.take(8)
}

Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    filtered.forEach { (label, pkg) ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .clickable {
                    targetPkg = pkg
                    prefs.edit().putString("vg_target_game_pkg", pkg).apply()
                    downscaleRatio = prefs.getFloat("vg_game_scale_$pkg", 1.0f)
                    gameMode = prefs.getString("vg_game_mode_$pkg", "performance") ?: "performance"
                    showAppPicker = false
                    onNotify("Target: $label")
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = pkg, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(text = if (isId) "PILIH" else "SELECT", color = colors.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }
    }
    }
}
// 2. GAME DOWNSCALE (0.50x - 1.00x) & GAME MODE INTERVENTION
EngineSectionCard(
icon = Icons.Rounded.Settings,
title = if (isId) "Downscale & Game Mode Intervention" else "Downscale & Game Mode Intervention",
subtitle = "cmd game downscale & mode (Android 12+)"
) {
val formattedScale = String.format(Locale.US, "%.2f", downscaleRatio)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = if (isId) "Rasio Render Resolusi" else "Render Resolution Scale",
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Text(
text = "${formattedScale}x",
color = colors.accent,
fontSize = 13.sp,
fontWeight = FontWeight.ExtraBold
)
}
Slider(
value = downscaleRatio,
onValueChange = { raw ->
downscaleRatio = ((raw * 20f).roundToInt() / 20f).coerceIn(0.50f, 1.00f)
},
valueRange = 0.50f..1.00f,
colors = SliderDefaults.colors(
thumbColor = colors.accent,
activeTrackColor = colors.accent,
inactiveTrackColor = Color.White.copy(alpha = 0.14f)
)
)
// Preset cepat downscale
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf(0.50f, 0.70f, 0.85f, 1.00f).forEach { preset ->
val label = String.format(Locale.US, "%.2fx", preset)
val selected = kotlin.math.abs(downscaleRatio - preset) < 0.01f
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (selected) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(
1.dp,
if (selected) colors.accent else colors.cardBorder,
RoundedCornerShape(10.dp)
)
.clickable { downscaleRatio = preset }
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (selected) colors.accent else colors.text,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
Spacer(Modifier.height(4.dp))
Text(
text = if (isId) "Profil Game Intervention" else "Game Mode Intervention",
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
listOf("standard" to "Standard", "performance" to "Performance", "battery" to "Battery").forEach { (modeId, label) ->
val selected = gameMode == modeId
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (selected) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(
1.dp,
if (selected) colors.accent else colors.cardBorder,
RoundedCornerShape(10.dp)
)
.clickable { gameMode = modeId }
.padding(vertical = 8.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (selected) colors.accent else colors.text,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
Button(
onClick = {
val pkg = targetPkg.trim()
if (pkg.isEmpty()) return@Button
val scaleStr = String.format(Locale.US, "%.2f", downscaleRatio)
prefs.edit()
.putFloat("vg_game_scale_$pkg", downscaleRatio)
.putString("vg_game_mode_$pkg", gameMode)
.apply()
val scaleCmd = if (downscaleRatio >= 0.99f) {
"cmd game downscale disable $pkg"
} else {
"cmd game downscale $scaleStr $pkg"
}
backend.runShellCommand(scaleCmd)
backend.runShellCommand("cmd game mode $gameMode $pkg")
// Read Confirmation Audit (Gaya VOID)
backend.runShellCommand("dumpsys game | grep -A 3 $pkg")
auditBadge = ("SENT TO SHELL • $gameMode ($scaleStr)") to true
onNotify("Game Engine applied -> $pkg ($scaleStr / $gameMode)")
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = if (isId) "Terapkan ke Game Target" else "Apply to Target Game",
fontSize = 12.5.sp,
fontWeight = FontWeight.Bold
)
}
// Badge Hasil Read Confirmation Audit
auditBadge?.let { (msg, ok) ->
val badgeTint = if (ok) colors.ok else colors.warn
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(badgeTint.copy(alpha = 0.12f))
.border(1.dp, badgeTint.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
.padding(horizontal = 10.dp, vertical = 7.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Icon(
imageVector = Icons.Rounded.CheckCircle,
contentDescription = null,
tint = badgeTint,
modifier = Modifier.size(16.dp)
)
Text(
text = msg,
color = badgeTint,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
// 3. ART COMPILER / DEXOPT BOOSTER
EngineSectionCard(
icon = Icons.Rounded.Build,
title = "ART Compiler / DexOpt Booster",
subtitle = if (isId) "Kompilasi kode game agar loading & frame pacing lebih mulus" else "Ahead-of-time compile game bytecode for faster execution"
) {
FlowRow(
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
listOf(
"speed-profile" to "Speed-Profile (Fast)",
"speed" to "Speed (Recommended)",
"everything" to "Everything (Max)"
).forEach { (mode, label) ->
val selected = dexoptMode == mode
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(if (selected) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(
1.dp,
if (selected) colors.accent else colors.cardBorder,
RoundedCornerShape(10.dp)
)
.clickable { dexoptMode = mode }
.padding(horizontal = 12.dp, vertical = 8.dp)
) {
Text(
text = label,
color = if (selected) colors.accent else colors.text,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
Button(
onClick = {
val pkg = targetPkg.trim()
if (pkg.isEmpty()) return@Button
backend.runShellCommand("cmd package compile -m $dexoptMode -f $pkg")
onNotify("DexOpt $dexoptMode dijalankan.")
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color(0xFF1E293B),
contentColor = colors.accent
)
) {
Text(
text = if (isId) "Jalankan Kompilasi DexOpt ($dexoptMode)" else "Compile Package ($dexoptMode)",
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
}
// 4. SURFACEFLINGER & VSYNC FRAME PACING (WAJIB KONFIRMASI ZONA BAHAYA)
EngineSectionCard(
icon = Icons.Rounded.Warning,
title = "SurfaceFlinger & Frame Pacing Tuner",
subtitle = if (isId) "Zona Bahaya • Atur compositor & kurangi input latency" else "High-Risk Zone • Tune display compositor & input latency"
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Button(
onClick = {
pendingHighRiskAction = "SurfaceFlinger Low-Latency Tune" to {
backend.runShellCommand("service call SurfaceFlinger 1008 i32 1")
backend.runShellCommand("setprop debug.sf.latch_unsignaled 1")
backend.runShellCommand("setprop debug.egl.swapinterval 0")
onNotify("SurfaceFlinger Low-Latency Tune aktif.")
}
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.danger.copy(alpha = 0.18f),
contentColor = colors.danger
)
) {
Text(
text = if (isId) "Tune Compositor" else "Tune Compositor",
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
Button(
onClick = {
backend.runShellCommand("service call SurfaceFlinger 1008 i32 0")
backend.runShellCommand("setprop debug.sf.latch_unsignaled 0")
onNotify("SurfaceFlinger dikembalikan ke default.")
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.06f),
contentColor = colors.text
)
) {
Text(
text = if (isId) "Reset Compositor" else "Reset Compositor",
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
// 5. IN-GAME OVERLAYS & DISTRACTION BLOCKER (POIN 7 - 10)
EngineSectionCard(
icon = Icons.Rounded.Notifications,
title = if (isId) "In-Game Overlay & Blocker" else "In-Game Overlays & Blocker",
subtitle = if (isId) "Crosshair, FPS/Thermal HUD, Black Screen AFK, & DND" else "Crosshair, FPS/Thermal HUD, AFK Black Screen, & DND"
) {
// 7. Crosshair & Aim Assist Overlay
ToggleFeatureRow(
title = "Crosshair & Aim Assist Overlay",
desc = if (isId) "Titik bidik melayang di tengah layar (anti-sentuh)" else "Floating custom reticle overlay (pass-through touch)",
checked = crosshairEnabled,
onCheckedChange = { enabled ->
if (enabled && !ensureOverlayPermission()) return@ToggleFeatureRow
crosshairEnabled = enabled
prefs.edit().putBoolean("vg_ov_crosshair", enabled).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
onNotify(if (enabled) "Crosshair Overlay ON" else "Crosshair Overlay OFF")
}
)
if (crosshairEnabled) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf("DOT", "CROSS", "CIRCLE").forEach { shape ->
val picked = crosshairShape == shape
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(8.dp))
.background(if (picked) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) colors.accent else colors.cardBorder, RoundedCornerShape(8.dp))
.clickable {
crosshairShape = shape
prefs.edit().putString("vg_ov_crosshair_shape", shape).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
}
.padding(vertical = 6.dp),
contentAlignment = Alignment.Center
) {
Text(shape, color = if (picked) colors.accent else colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
}
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "Offset X: $crosshairOffsetX px • Y: $crosshairOffsetY px",
color = colors.muted,
fontSize = 11.sp
)
Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
MiniStepChip("X-") {
crosshairOffsetX -= 2
prefs.edit().putInt("vg_ov_crosshair_x", crosshairOffsetX).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
}
MiniStepChip("X+") {
crosshairOffsetX += 2
prefs.edit().putInt("vg_ov_crosshair_x", crosshairOffsetX).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
}
MiniStepChip("Y-") {
crosshairOffsetY -= 2
prefs.edit().putInt("vg_ov_crosshair_y", crosshairOffsetY).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
}
MiniStepChip("Y+") {
crosshairOffsetY += 2
prefs.edit().putInt("vg_ov_crosshair_y", crosshairOffsetY).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
}
}
}
}
// 8. Real-Time FPS, CPU & Thermal HUD
ToggleFeatureRow(
title = "Real-Time FPS, RAM & Thermal HUD",
desc = if (isId) "Monitor FPS & suhu melayang di pojok layar" else "Floating real-time FPS & battery temp monitor",
checked = hudEnabled,
onCheckedChange = { enabled ->
if (enabled && !ensureOverlayPermission()) return@ToggleFeatureRow
hudEnabled = enabled
prefs.edit().putBoolean("vg_ov_hud", enabled).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
onNotify(if (enabled) "Floating HUD ON" else "Floating HUD OFF")
}
)
// 9. Black Screen Auto-Farming (AMOLED Saver)
ToggleFeatureRow(
title = "Black Screen Auto-Farming (AMOLED)",
desc = if (isId) "Layar hitam pekat 0% saat AFK tanpa menutup game" else "Pure #000000 AMOLED overlay for AFK farming",
checked = blackScreenEnabled,
onCheckedChange = { enabled ->
if (enabled && !ensureOverlayPermission()) return@ToggleFeatureRow
blackScreenEnabled = enabled
prefs.edit().putBoolean("vg_ov_blackscreen", enabled).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
onNotify(if (enabled) "AMOLED AFK Screen aktif (ketuk 2x layar untuk buka)" else "AMOLED AFK Screen dimatikan")
}
)
// 10. Heads-Up Notification & Call Blocker
ToggleFeatureRow(
title = "Heads-Up Notification & Call Blocker",
desc = if (isId) "Blokir banner notifikasi melayang saat bermain" else "Suppress floating heads-up banners during gameplay",
checked = headsUpBlocked,
onCheckedChange = { blocked ->
headsUpBlocked = blocked
prefs.edit().putBoolean("vg_game_block_headsup", blocked).apply()
val v = if (blocked) "0" else "1"
backend.runShellCommand("settings put global heads_up_notifications_enabled $v")
onNotify(if (blocked) "Heads-Up Notif diblokir" else "Heads-Up Notif dipulihkan")
}
)
}
}
// Dialog Konfirmasi Bahaya SurfaceFlinger
pendingHighRiskAction?.let { (name, action) ->
HighRiskConfirmDialog(
featureName = name,
warningDetail = if (isId) {
"Peringatan: Kesalahan pengaturan SurfaceFlinger dapat menyebabkan layar berkedip atau freeze sementara. Pastikan Anda paham sebelum melanjutkan."
} else {
"Warning: Incorrect SurfaceFlinger parameters may cause display flicker or temporary freeze. Make sure you understand before proceeding."
},
langCode = effLang,
onConfirm = action,
onDismiss = { pendingHighRiskAction = null }
)
}
}
}
@Composable
private fun EngineSectionCard(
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
private fun ToggleFeatureRow(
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
private fun MiniStepChip(label: String, onClick: () -> Unit) {
val colors = LocalVanguardColors.current
Box(
modifier = Modifier
.clip(RoundedCornerShape(6.dp))
.background(colors.accent.copy(alpha = 0.16f))
.clickable { onClick() }
.padding(horizontal = 7.dp, vertical = 4.dp)
) {
Text(
text = label,
color = colors.accent,
fontSize = 10.sp,
fontWeight = FontWeight.Bold
)
}
}
