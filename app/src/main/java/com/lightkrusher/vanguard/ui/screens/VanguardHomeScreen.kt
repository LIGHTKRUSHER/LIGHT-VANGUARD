package com.lightkrusher.vanguard.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.i18n.UiStrings
import com.lightkrusher.vanguard.model.MotionMode
import com.lightkrusher.vanguard.model.TelemetrySnapshot
import com.lightkrusher.vanguard.model.TweakItem
import com.lightkrusher.vanguard.ui.components.EmergencyResetButton
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class VanguardDeviceSpec(
    val deviceName: String,
    val modelCode: String,
    val socName: String,
    val gpuName: String,
    val refreshHz: Int,
    val androidVersion: String,
    val apiLevel: Int,
    val totalRamGb: Int
)

private fun readDeviceSpec(context: Context): VanguardDeviceSpec {
    val manufacturer = Build.MANUFACTURER.orEmpty()
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    val model = Build.MODEL.orEmpty()
    val fullName = if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model".trim()
    val code = Build.DEVICE.orEmpty().uppercase(Locale.getDefault())

    val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !Build.SOC_MODEL.isNullOrBlank()) {
        Build.SOC_MODEL
    } else {
        Build.BOARD.orEmpty().ifBlank { Build.HARDWARE.orEmpty() }
    }

    val gpu = runCatching {
        val clazz = Class.forName("android.os.SystemProperties")
        val getMethod = clazz.getMethod("get", String::class.java, String::class.java)
        (getMethod.invoke(null, "ro.hardware.egl", "") as? String)
            ?.takeIf { it.isNotBlank() }
            ?: (getMethod.invoke(null, "ro.board.platform", "Adreno / Mali GPU") as? String)
            ?: "Adreno / Mali GPU"
    }.getOrDefault("Adreno / Mali GPU")

    val hz = runCatching {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        wm.defaultDisplay?.refreshRate?.roundToInt() ?: 60
    }.getOrDefault(60)

    val ramGb = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        ((info.totalMem / (1024.0 * 1024.0 * 1024.0)) + 0.4).toInt().coerceAtLeast(1)
    }.getOrDefault(6)

    return VanguardDeviceSpec(
        deviceName = fullName.ifBlank { "Android Device" },
        modelCode = code.ifBlank { "VANGUARD" },
        socName = soc.ifBlank { "SoC Unknown" },
        gpuName = gpu,
        refreshHz = hz,
        androidVersion = Build.VERSION.RELEASE ?: "14",
        apiLevel = Build.VERSION.SDK_INT,
        totalRamGb = ramGb
    )
}

private fun readBatteryTempC(context: Context): Float {
    return runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 350) ?: 350
        tenths / 10f
    }.getOrDefault(35.0f)
}

@Composable
fun VanguardUniverseHome(
    langCode: String,
    strings: UiStrings,
    backend: VanguardBackend,
    activeProfile: String,
    catalog: List<TweakItem>,
    telemetry: TelemetrySnapshot,
    motionMode: MotionMode,
    onSelectPreset: (String) -> Unit,
    onOpenDetailTab: () -> Unit,
    onOpenTweakItem: (TweakItem) -> Unit,
    onEmergencyReset: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalVanguardColors.current
    val prefs = remember(context) {
        context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    }

    val spec = remember { readDeviceSpec(context) }
    var searchQuery by remember { mutableStateOf("") }
    var filterTag by remember { mutableStateOf("All") }
    var batteryTemp by remember { mutableFloatStateOf(readBatteryTempC(context)) }
    var detectedUid by remember { mutableIntStateOf(-1) }

    LaunchedEffect(telemetry.accessState) {
        batteryTemp = readBatteryTempC(context)
        if (telemetry.accessState == "SHIZUKU_READY") {
            val out = runCatching { backend.runShellCommand("id -u") }.getOrDefault("").trim()
            detectedUid = out.toIntOrNull() ?: 2000
        } else {
            detectedUid = -1
        }
    }

    val isShizukuReady = telemetry.accessState == "SHIZUKU_READY"
    val activeCount = remember(catalog) { catalog.count { it.active } }

    // Daftar tweak yang di-pin sebagai Favorit
    val favoriteItems = remember(catalog) {
        catalog.filter { item ->
            val normKey = item.id.lowercase().replace(Regex("[^a-z0-9]+"), "")
            prefs.getBoolean("vg_fav_$normKey", false) || item.active
        }.take(6)
    }

    // Hasil pencarian cepat dari Global Search Bar
    val searchMatches = remember(searchQuery, filterTag, catalog) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty() && filterTag == "All") emptyList()
        else {
            catalog.filter { item ->
                val matchQuery = q.isEmpty() ||
                    item.id.lowercase().contains(q) ||
                    item.category.lowercase().contains(q)
                val matchTag = when (filterTag) {
                    "Active" -> item.active
                    "All" -> true
                    else -> item.category.equals(filterTag, ignoreCase = true)
                }
                matchQuery && matchTag
            }.take(6)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. HEADER DENGAN PLANET BERCINCIN 2.5D BERCAHAYA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
        ) {
            // Planet Bercincin di pojok kanan atas
            GlowingSaturnMoonArt(
                accent = colors.accent,
                accent2 = colors.accent2,
                reducedMotion = motionMode == MotionMode.REDUCED,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(118.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "LIGHT VANGUARD",
                          color = colors.text,
fontSize = 24.sp,
fontWeight = FontWeight.ExtraBold,
letterSpacing = 0.8.sp
)
Text(
text = if (langCode == "en") "Game & performance" else "Game & performa",
color = colors.muted,
fontSize = 12.5.sp,
fontWeight = FontWeight.Medium
)
}
// Tombol Pill "Detail >"
Surface(
shape = RoundedCornerShape(99.dp),
color = colors.accent.copy(alpha = 0.14f),
border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.38f)),
modifier = Modifier.clickable { onOpenDetailTab() }
) {
Row(
modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(2.dp)
) {
Text(
text = "Detail",
color = colors.accent,
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
Icon(
imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(16.dp)
)
}
}
}
// 2. GLOBAL SEARCH BAR + FILTER CHIP BULAT ("All")
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalAlignment = Alignment.CenterVertically
) {
OutlinedTextField(
value = searchQuery,
onValueChange = { searchQuery = it },
singleLine = true,
leadingIcon = {
Icon(
imageVector = Icons.Rounded.Search,
contentDescription = null,
tint = colors.muted,
modifier = Modifier.size(18.dp)
)
},
trailingIcon = {
if (searchQuery.isNotEmpty()) {
Icon(
imageVector = Icons.Rounded.Close,
contentDescription = null,
tint = colors.muted,
modifier = Modifier
.size(18.dp)
.clickable { searchQuery = "" }
)
}
},
  placeholder = {
Text(
text = "Search: lag, heat, aim...",
color = colors.muted,
fontSize = 12.5.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
},
shape = RoundedCornerShape(99.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedBorderColor = colors.accent,
unfocusedBorderColor = colors.cardBorder,
focusedContainerColor = Color(0xCC0D1324),
unfocusedContainerColor = Color(0xCC0D1324),
focusedTextColor = colors.text,
unfocusedTextColor = colors.text
),
modifier = Modifier.weight(1f)
)
val filterOptions = listOf("All", "Active", "CPU", "GPU", "TOUCH", "RAM")
Surface(
shape = CircleShape,
color = colors.accent.copy(alpha = 0.16f),
border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.42f)),
modifier = Modifier
.size(48.dp)
.clickable {
val nextIdx = (filterOptions.indexOf(filterTag) + 1) % filterOptions.size
filterTag = filterOptions[nextIdx]
}
) {
Box(contentAlignment = Alignment.Center) {
Text(
text = filterTag,
color = colors.accent,
fontSize = 11.sp,
fontWeight = FontWeight.Bold,
maxLines = 1
)
}
}
}
}
}
// Hasil Pencarian Cepat (jika user mengetik di Search Bar)
if (searchMatches.isNotEmpty()) {
Surface(
shape = RoundedCornerShape(18.dp),
color = colors.card,
border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
modifier = Modifier.fillMaxWidth()
) {
Column(
modifier = Modifier.padding(12.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
Text(
text = if (langCode == "en") "Quick Search Results" else "Hasil Pencarian Cepat",
color = colors.accent,
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
searchMatches.forEach { item ->
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(Color.White.copy(alpha = 0.04f))
.clickable { onOpenTweakItem(item) }
.padding(horizontal = 10.dp, vertical = 8.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(
text = item.id,
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Text(
text = item.category,
color = colors.muted,
fontSize = 10.sp
)
}
Text(
text = if (item.active) "ON" else "DETAIL ›",
color = if (item.active) colors.ok else colors.accent,
fontSize = 10.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
// 3. DEVICE HERO CARD + CIRCULAR HZ GAUGE (GAYA VOID)
Surface(
shape = RoundedCornerShape(22.dp),
color = colors.card,
border = BorderStroke(1.dp, colors.cardBorder),
modifier = Modifier.fillMaxWidth()
) {
Column(
modifier = Modifier.padding(14.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(12.dp),
modifier = Modifier.weight(1f)
) {
Box(
modifier = Modifier
.size(44.dp)
.clip(CircleShape)
.background(colors.accent.copy(alpha = 0.15f))
.border(1.dp, colors.accent.copy(alpha = 0.38f), CircleShape),
contentAlignment = Alignment.Center
) {
Icon(
imageVector = Icons.Rounded.PhoneAndroid,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(22.dp)
)
}
Column {
Text(
text = spec.deviceName,
color = colors.text,
fontSize = 16.sp,
fontWeight = FontWeight.Bold,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
Text(
text = spec.modelCode,
color = colors.muted,
fontSize = 11.5.sp,
fontWeight = FontWeight.Medium
)
}
}
// Circular Hz Gauge bergerigi di kanan atas
CircularHzGauge(
hz = spec.refreshHz,
accent = colors.accent,
textColor = colors.text,
mutedColor = colors.muted
)
}
// Grid 2x2: GPU, Layar, Android, RAM
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
MiniSpecTile(
label = "GPU",
value = spec.gpuName,
modifier = Modifier.weight(1f)
)
MiniSpecTile(
label = if (langCode == "en") "Display" else "Layar",
value = "${spec.refreshHz} Hz",
modifier = Modifier.weight(1f)
)
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
MiniSpecTile(
label = "Android",
value = "${spec.androidVersion} • API ${spec.apiLevel}",
modifier = Modifier.weight(1f)
)
MiniSpecTile(
label = "RAM",
value = "${spec.totalRamGb} GB",
modifier = Modifier.weight(1f)
)
}
}
}
// 4. LIVE TELEMETRY ROWS (Connection, Chip, Temperature, Mode)
val connTitle = when {
isShizukuReady && detectedUid == 0 -> "Shizuku Root (UID 0)"
isShizukuReady -> "Shizuku Shell (UID 2000)"
else -> if (langCode == "en") "Tap to authorize" else "Ketuk untuk izinkan"
}
val connSub = if (isShizukuReady) {
if (detectedUid == 0) "Kernel & Shell full privileges active"
else "ADB Shell privileges active (Non-Root)"
} else {
if (langCode == "en") "Tap to connect Shizuku service" else "Ketuk untuk menghubungkan Shizuku"
}
val (connBadge, connColor) = when {
isShizukuReady && detectedUid == 0 -> "UID 0" to colors.ok
isShizukuReady -> "UID 2000" to colors.accent
else -> (if (langCode == "en") "Waiting" else "Menunggu") to colors.warn
}
TelemetryStatusRow(
icon = Icons.Rounded.Settings,
category = "Connection",
title = connTitle,
subtitle = connSub,
badgeText = connBadge,
badgeColor = connColor,
onClick = { backend.requestShizukuPermission() }
)
TelemetryStatusRow(
icon = Icons.Rounded.Build,
category = "Chip",
title = spec.socName,
subtitle = spec.gpuName,
badgeText = null,
badgeColor = colors.accent
)
val isThrottling = batteryTemp >= 38.0f
TelemetryStatusRow(
icon = Icons.Rounded.Notifications,
category = "Temperature",
title = String.format(Locale.US, "%.1f °C • battery", batteryTemp),
subtitle = if (isThrottling) {
if (langCode == "en") "Thermal limit active / warm" else "Android mulai membatasi suhu"
} else {
if (langCode == "en") "Optimal thermal headroom" else "Suhu aman & stabil"
},
badgeText = if (isThrottling) "Throttling" else "Optimal",
badgeColor = if (isThrottling) colors.danger else colors.ok
)
TelemetryStatusRow(
icon = Icons.Rounded.Refresh,
category = "Mode",
title = activeProfile,
subtitle = "$activeCount / ${catalog.size} active tweaks",
badgeText = if (activeCount > 0) "Aktif" else "Mati",
badgeColor = if (activeCount > 0) colors.ok else colors.warn
)
// Banner Warning jika Shizuku belum diizinkan
if (!isShizukuReady) {
Surface(
shape = RoundedCornerShape(16.dp),
color = colors.warn.copy(alpha = 0.11f),
border = BorderStroke(1.dp, colors.warn.copy(alpha = 0.45f)),
modifier = Modifier
.fillMaxWidth()
.clickable { backend.requestShizukuPermission() }
) {
Row(
modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
Icon(
imageVector = Icons.Rounded.Warning,
contentDescription = null,
tint = colors.warn,
modifier = Modifier.size(18.dp)
)
Text(
text = if (langCode == "en") {
"Shizuku is running, but LIGHT Vanguard is not authorized yet."
} else {
"Shizuku menyala, tetapi LIGHT Vanguard belum diizinkan."
},
color = Color(0xFFFDE68A),
fontSize = 11.5.sp,
modifier = Modifier.weight(1f)
)
Surface(
shape = RoundedCornerShape(99.dp),
color = colors.warn.copy(alpha = 0.22f)
) {
Text(
text = if (langCode == "en") "Grant" else "Izinkan",
color = colors.warn,
fontSize = 11.sp,
fontWeight = FontWeight.Bold,
modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
)
}
}
}
}
// 5. READY PROFILES (3 KARTU SEJAJAR DENGAN SEGMENTED BAR)
Text(
text = "Ready profiles",
color = colors.text,
fontSize = 13.5.sp,
fontWeight = FontWeight.Bold,
modifier = Modifier.padding(top = 2.dp)
)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
ReadyProfileCard(
title = "Battery",
subtitle = "Cooler, lower Hz",
fpsBars = 2,
batteryBars = 5,
coolBars = 5,
selected = activeProfile.equals("Battery", ignoreCase = true) ||
activeProfile.equals("Power Save", ignoreCase = true),
onClick = { onSelectPreset("Battery") },
modifier = Modifier.weight(1f)
)
ReadyProfileCard(
title = "Balance",
subtitle = "FPS and battery together",
fpsBars = 4,
batteryBars = 4,
coolBars = 4,
selected = activeProfile.equals("Balanced", ignoreCase = true) ||
activeProfile.equals("Balance", ignoreCase = true),
onClick = { onSelectPreset("Balanced") },
modifier = Modifier.weight(1f)
)
ReadyProfileCard(
title = "Maximum",
subtitle = "Most FPS, heat guarded",
fpsBars = 5,
batteryBars = 2,
coolBars = 2,
selected = activeProfile.equals("Maximum", ignoreCase = true) ||
activeProfile.equals("Esports", ignoreCase = true),
onClick = { onSelectPreset("Maximum") },
modifier = Modifier.weight(1f)
)
}
// Catatan Custom Profile
Surface(
shape = RoundedCornerShape(14.dp),
color = colors.card,
border = BorderStroke(1.dp, colors.cardBorder),
modifier = Modifier.fillMaxWidth()
) {
Text(
text = if (langCode == "en") {
"Custom: you modified individual tweaks. Tap a profile card above to switch back."
} else {
"Kustom: kamu mengubah fungsi sendiri. Pilih profil di atas untuk kembali."
},
color = colors.muted,
fontSize = 11.5.sp,
lineHeight = 16.sp,
modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)
)
}
// 6. BAGIAN FAVORIT
Text(
text = if (langCode == "en") "Favorites" else "Favorit",
color = colors.text,
fontSize = 13.5.sp,
fontWeight = FontWeight.Bold
)
if (favoriteItems.isEmpty()) {
Surface(
shape = RoundedCornerShape(14.dp),
color = colors.card,
border = BorderStroke(1.dp, colors.cardBorder),
modifier = Modifier.fillMaxWidth()
) {
Row(
modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Icon(
imageVector = Icons.Rounded.Star,
contentDescription = null,
tint = colors.muted,
modifier = Modifier.size(16.dp)
)
Text(
text = if (langCode == "en") {
"Open any tweak detail and tap ☆ to pin it here."
} else {
"Buka detail kartu mana pun lalu ketuk ☆ untuk menyematkan."
},
color = colors.muted,
fontSize = 11.5.sp
)
}
}
} else {
Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
favoriteItems.forEach { fav ->
Surface(
shape = RoundedCornerShape(12.dp),
color = colors.card,
border = BorderStroke(1.dp, colors.cardBorder),
modifier = Modifier
.fillMaxWidth()
.clickable { onOpenTweakItem(fav) }
) {
Row(
modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp),
modifier = Modifier.weight(1f)
) {
Icon(
imageVector = Icons.Rounded.Star,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(15.dp)
)
Text(
text = fav.id,
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
Text(
text = if (fav.active) "ON" else "OFF",
color = if (fav.active) colors.ok else colors.muted,
fontSize = 10.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
// 7. FLOATING SHIZUKU ACTION CARD & STATUS FOOTER
Surface(
shape = RoundedCornerShape(18.dp),
color = colors.accent.copy(alpha = 0.16f),
border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.48f)),
modifier = Modifier
.fillMaxWidth()
.clickable {
if (!isShizukuReady) backend.requestShizukuPermission()
else onSelectPreset("Maximum")
}
) {
Row(
modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(12.dp)
) {
Box(
modifier = Modifier
.size(40.dp)
.clip(CircleShape)
.background(colors.accent.copy(alpha = 0.22f)),
contentAlignment = Alignment.Center
) {
Icon(
imageVector = Icons.Rounded.Info,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(22.dp)
)
}
Column(modifier = Modifier.weight(1f)) {
Text(
text = if (isShizukuReady) "LIGHT Vanguard Engine Ready" else "Hubungkan Shizuku",
color = colors.text,
fontSize = 13.5.sp,
fontWeight = FontWeight.Bold
)
Text(
text = if (isShizukuReady) {
"Siap • $activeCount tweak diterapkan"
} else {
"Hubungkan Shizuku untuk mengaktifkan • KETUK UNTUK IZINKAN"
},
color = colors.accent,
fontSize = 10.5.sp,
fontWeight = FontWeight.SemiBold
)
}
Icon(
imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(20.dp)
)
}
}
// Tombol Darurat Anti-Bootloop + Panduan Singkat
EmergencyResetButton(
langCode = langCode,
onEmergencyReset = onEmergencyReset
)
TabSafetyBanner(
title = "LIGHT Vanguard v1.0 • Developed by LIGHT KRUSHER",
guideText = if (langCode == "en") {
"All tweaks run with automatic snapshot backup. Use Emergency Reset All anytime to restore factory defaults."
} else {
"Semua tweak dilindungi cadangan snapshot otomatis. Gunakan Emergency Reset All kapan saja untuk kembali ke setelan pabrik."
}
)
}
}
@Composable
private fun GlowingSaturnMoonArt(
accent: Color,
accent2: Color,
reducedMotion: Boolean,
modifier: Modifier = Modifier
) {
var phase by remember { mutableFloatStateOf(0f) }
LaunchedEffect(reducedMotion) {
if (reducedMotion) return@LaunchedEffect
var start = 0L
while (true) {
withFrameNanos { now ->
if (start == 0L) start = now
phase = ((now - start) / 1_000_000_000f) * 0.45f
}
}
}
Canvas(modifier = modifier) {
val cx = size.width * 0.56f
val cy = size.height * 0.44f
val planetRadius = size.minDimension * 0.25f
// Halo cahaya neon lembut
drawCircle(
brush = Brush.radialGradient(
colors = listOf(
accent.copy(alpha = 0.28f),
accent2.copy(alpha = 0.10f),
Color.Transparent
),
center = Offset(cx, cy),
radius = planetRadius * 2.2f
),
radius = planetRadius * 2.2f,
center = Offset(cx, cy)
)
// Bola bulan / planet bercahaya
drawCircle(
brush = Brush.linearGradient(
colors = listOf(accent, accent2),
start = Offset(cx - planetRadius, cy - planetRadius),
end = Offset(cx + planetRadius, cy + planetRadius)
),
radius = planetRadius,
center = Offset(cx, cy)
)
// Cincin planet miring (-28 derajat)
rotate(degrees = -28f, pivot = Offset(cx, cy)) {
drawOval(
color = accent.copy(alpha = 0.65f),
topLeft = Offset(cx - planetRadius * 1.75f, cy - planetRadius * 0.42f),
size = Size(planetRadius * 3.5f, planetRadius * 0.84f),
style = Stroke(width = 2.4.dp.toPx())
)
drawOval(
color = Color.White.copy(alpha = 0.35f),
topLeft = Offset(cx - planetRadius * 1.50f, cy - planetRadius * 0.30f),
size = Size(planetRadius * 3.0f, planetRadius * 0.60f),
style = Stroke(width = 1.dp.toPx())
)
}
// Partikel bintang di sekitar planet
val stars = listOf(
Offset(0.18f, 0.22f),
Offset(0.86f, 0.16f),
Offset(0.88f, 0.72f),
Offset(0.24f, 0.78f),
Offset(0.50f, 0.10f)
)
stars.forEachIndexed { idx, pos ->
val pulse = if (reducedMotion) 0.7f else (0.45f + 0.45f * sin(phase * 3f + idx))
drawCircle(
color = accent.copy(alpha = pulse.coerceIn(0.2f, 0.95f)),
radius = (1.5f + (idx % 2) * 0.8f).dp.toPx(),
center = Offset(size.width * pos.x, size.height * pos.y)
)
}
}
}
@Composable
private fun CircularHzGauge(
hz: Int,
accent: Color,
textColor: Color,
mutedColor: Color
) {
val activeTicks = ((hz.coerceIn(60, 144) / 144f) * 28).roundToInt()
Box(
modifier = Modifier.size(64.dp),
contentAlignment = Alignment.Center
) {
Canvas(modifier = Modifier.fillMaxSize()) {
val center = Offset(size.width / 2f, size.height / 2f)
val outerR = size.minDimension / 2f - 2.dp.toPx()
val innerR = outerR - 6.dp.toPx()
val totalTicks = 28
for (i in 0 until totalTicks) {
val angleDeg = -225f + (i * (270f / totalTicks))
val rad = Math.toRadians(angleDeg.toDouble())
val start = Offset(
center.x + (innerR * cos(rad)).toFloat(),
center.y + (innerR * sin(rad)).toFloat()
)
val end = Offset(
center.x + (outerR * cos(rad)).toFloat(),
center.y + (outerR * sin(rad)).toFloat()
)
drawLine(
color = if (i < activeTicks) accent else Color.White.copy(alpha = 0.15f),
start = start,
end = end,
strokeWidth = 2.dp.toPx(),
cap = StrokeCap.Round
)
}
}
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Text(
text = "$hz",
color = textColor,
fontSize = 15.sp,
fontWeight = FontWeight.ExtraBold
)
Text(
text = "Hz",
color = mutedColor,
fontSize = 9.5.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
@Composable
private fun MiniSpecTile(
label: String,
value: String,
modifier: Modifier = Modifier
) {
val colors = LocalVanguardColors.current
Column(
modifier = modifier
.clip(RoundedCornerShape(14.dp))
.background(Color.White.copy(alpha = 0.04f))
.padding(horizontal = 12.dp, vertical = 9.dp),
verticalArrangement = Arrangement.spacedBy(2.dp)
) {
Text(
text = label,
color = colors.muted,
fontSize = 10.5.sp,
fontWeight = FontWeight.Medium
)
Text(
text = value,
color = colors.text,
fontSize = 12.5.sp,
fontWeight = FontWeight.Bold,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
}
@Composable
private fun TelemetryStatusRow(
icon: ImageVector,
category: String,
title: String,
subtitle: String,
badgeText: String?,
badgeColor: Color,
onClick: (() -> Unit)? = null
) {
val colors = LocalVanguardColors.current
Surface(
shape = RoundedCornerShape(18.dp),
color = colors.card,
border = BorderStroke(1.dp, colors.cardBorder),
modifier = Modifier
.fillMaxWidth()
.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
) {
Row(
modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(12.dp)
) {
Box(
modifier = Modifier
.size(38.dp)
.clip(CircleShape)
.background(colors.accent.copy(alpha = 0.14f)),
contentAlignment = Alignment.Center
) {
Icon(
imageVector = icon,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(19.dp)
)
}
Column(
modifier = Modifier.weight(1f),
verticalArrangement = Arrangement.spacedBy(1.dp)
) {
Text(
text = category,
color = colors.muted,
fontSize = 10.5.sp,
fontWeight = FontWeight.Medium
)
Text(
text = title,
color = colors.text,
fontSize = 13.sp,
fontWeight = FontWeight.Bold,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
Text(
text = subtitle,
color = colors.muted,
fontSize = 11.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
if (badgeText != null) {
Surface(
shape = RoundedCornerShape(99.dp),
color = badgeColor.copy(alpha = 0.16f),
border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
) {
Text(
text = badgeText,
color = badgeColor,
fontSize = 10.5.sp,
fontWeight = FontWeight.Bold,
modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
)
}
}
}
}
}
@Composable
private fun ReadyProfileCard(
title: String,
subtitle: String,
fpsBars: Int,
batteryBars: Int,
coolBars: Int,
selected: Boolean,
onClick: () -> Unit,
modifier: Modifier = Modifier
) {
val colors = LocalVanguardColors.current
Surface(
shape = RoundedCornerShape(18.dp),
color = if (selected) colors.accent.copy(alpha = 0.14f) else colors.card,
border = BorderStroke(
width = if (selected) 1.4.dp else 1.dp,
color = if (selected) colors.accent else colors.cardBorder
),
modifier = modifier.clickable { onClick() }
) {
Column(
modifier = Modifier.padding(11.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
Box(
modifier = Modifier
.size(28.dp)
.clip(RoundedCornerShape(8.dp))
.background(colors.accent.copy(alpha = 0.16f)),
contentAlignment = Alignment.Center
) {
Icon(
imageVector = Icons.Rounded.Settings,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(16.dp)
)
}
Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
Text(
text = title,
color = colors.text,
fontSize = 13.sp,
fontWeight = FontWeight.Bold,
maxLines = 1
)
Text(
text = subtitle,
color = colors.muted,
fontSize = 10.sp,
lineHeight = 13.sp,
maxLines = 2,
overflow = TextOverflow.Ellipsis
)
}
Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
MiniSegmentedRow(label = "FPS", filled = fpsBars, accent = colors.accent)
MiniSegmentedRow(label = "Baterai", filled = batteryBars, accent = colors.accent)
MiniSegmentedRow(label = "Dingin", filled = coolBars, accent = colors.accent)
}
}
}
}
@Composable
private fun MiniSegmentedRow(
label: String,
filled: Int,
accent: Color
) {
val colors = LocalVanguardColors.current
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = label,
color = colors.muted,
fontSize = 9.sp,
fontWeight = FontWeight.Medium
)
Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
for (i in 1..5) {
Box(
modifier = Modifier
.width(6.5.dp)
.height(3.dp)
.clip(RoundedCornerShape(99.dp))
.background(if (i <= filled) accent else Color.White.copy(alpha = 0.14f))
)
}
}
}
}
