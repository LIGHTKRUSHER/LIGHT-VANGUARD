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
import com.lightkrusher.vanguard.data.PRESET_TWEAK_IDS
import com.lightkrusher.vanguard.i18n.UiStrings
import com.lightkrusher.vanguard.i18n.stringsFor
import com.lightkrusher.vanguard.model.MotionMode
import com.lightkrusher.vanguard.model.TweakItem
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

private val HOME_COPY_BY_LANG = mapOf(
        "ja" to mapOf(
            "gamePerformance" to "ゲームとパフォーマンス",
            "searchResults" to "検索結果",
            "display" to "画面",
            "tapAuthorize" to "タップして許可",
            "tapConnect" to "タップして Shizuku に接続",
            "waiting" to "待機中",
            "thermalActive" to "温度上限に接近",
            "thermalOptimal" to "温度に余裕があります",
            "throttling" to "性能制限中",
            "optimal" to "最適",
            "notAuthorized" to "Shizuku は起動していますが、LIGHT Vanguard はまだ許可されていません。",
            "grant" to "許可",
            "customProfile" to "個別の最適化項目を変更しました。上のプロファイルを選ぶと戻せます。",
            "favorites" to "お気に入り",
            "favoriteHint" to "最適化項目の詳細を開き、☆ をタップして追加します。",
            "safetyGuide" to "各項目は自動バックアップで保護されます。緊急リセットですべて初期設定に戻せます。"
        ),
        "zh" to mapOf(
            "gamePerformance" to "游戏与性能",
            "searchResults" to "搜索结果",
            "display" to "显示",
            "tapAuthorize" to "点击授权",
            "tapConnect" to "点击连接 Shizuku",
            "waiting" to "等待中",
            "thermalActive" to "温度较高，性能可能受限",
            "thermalOptimal" to "温度状态良好",
            "throttling" to "性能受限",
            "optimal" to "最佳",
            "notAuthorized" to "Shizuku 已运行，但 LIGHT Vanguard 尚未获得授权。",
            "grant" to "授权",
            "customProfile" to "你修改了单项优化设置。点击上方配置卡片即可切换回来。",
            "favorites" to "收藏",
            "favoriteHint" to "打开任意优化项详情，点击 ☆ 即可收藏。",
            "safetyGuide" to "所有优化项均有自动快照备份。可随时使用紧急重置恢复默认设置。"
        ),
        "es" to mapOf(
            "gamePerformance" to "Juegos y rendimiento",
            "searchResults" to "Resultados de búsqueda",
            "display" to "Pantalla",
            "tapAuthorize" to "Toca para autorizar",
            "tapConnect" to "Toca para conectar Shizuku",
            "waiting" to "En espera",
            "thermalActive" to "Límite térmico activo / temperatura alta",
            "thermalOptimal" to "Temperatura dentro del margen óptimo",
            "throttling" to "Rendimiento limitado",
            "optimal" to "Óptimo",
            "notAuthorized" to "Shizuku está activo, pero LIGHT Vanguard aún no tiene autorización.",
            "grant" to "Autorizar",
            "customProfile" to "Has modificado ajustes individuales. Toca un perfil arriba para volver a él.",
            "favorites" to "Favoritos",
            "favoriteHint" to "Abre el detalle de un ajuste y pulsa ☆ para guardarlo aquí.",
            "safetyGuide" to "Los ajustes tienen una copia de seguridad automática. Usa el reinicio de emergencia para restaurar los valores predeterminados."
        ),
        "pt" to mapOf(
            "gamePerformance" to "Jogos e desempenho",
            "searchResults" to "Resultados da busca",
            "display" to "Tela",
            "tapAuthorize" to "Toque para autorizar",
            "tapConnect" to "Toque para conectar ao Shizuku",
            "waiting" to "Aguardando",
            "thermalActive" to "Limite térmico ativo / aparelho quente",
            "thermalOptimal" to "Temperatura dentro da faixa ideal",
            "throttling" to "Desempenho limitado",
            "optimal" to "Ideal",
            "notAuthorized" to "O Shizuku está ativo, mas o LIGHT Vanguard ainda não foi autorizado.",
            "grant" to "Autorizar",
            "customProfile" to "Você alterou ajustes individuais. Toque em um perfil acima para voltar.",
            "favorites" to "Favoritos",
            "favoriteHint" to "Abra os detalhes de um ajuste e toque em ☆ para salvá-lo aqui.",
            "safetyGuide" to "Os ajustes têm backup automático. Use a redefinição de emergência para restaurar os padrões."
        ),
        "ru" to mapOf(
            "gamePerformance" to "Игры и производительность",
            "searchResults" to "Результаты поиска",
            "display" to "Экран",
            "tapAuthorize" to "Нажмите, чтобы разрешить",
            "tapConnect" to "Нажмите, чтобы подключить Shizuku",
            "waiting" to "Ожидание",
            "thermalActive" to "Высокая температура / ограничение производительности",
            "thermalOptimal" to "Температурный запас в норме",
            "throttling" to "Ограничение частоты",
            "optimal" to "Оптимально",
            "notAuthorized" to "Shizuku запущен, но LIGHT Vanguard ещё не получил разрешение.",
            "grant" to "Разрешить",
            "customProfile" to "Изменены отдельные настройки. Выберите профиль выше, чтобы вернуться.",
            "favorites" to "Избранное",
            "favoriteHint" to "Откройте настройки любого твика и нажмите ☆, чтобы добавить его сюда.",
            "safetyGuide" to "Перед изменениями создаётся резервная копия. Для возврата к настройкам по умолчанию используйте аварийный сброс."
        ),
        "en" to mapOf(
            "gamePerformance" to "Game & performance",
            "searchResults" to "Quick Search Results",
            "display" to "Display",
            "tapAuthorize" to "Tap to authorize",
            "tapConnect" to "Tap to connect Shizuku service",
            "waiting" to "Waiting",
            "thermalActive" to "Thermal limit active / warm",
            "thermalOptimal" to "Optimal thermal headroom",
            "throttling" to "Throttling",
            "optimal" to "Optimal",
            "notAuthorized" to "Shizuku is running, but LIGHT Vanguard is not authorized yet.",
            "grant" to "Grant",
            "customProfile" to "Custom: you modified individual tweaks. Tap a profile card above to switch back.",
            "favorites" to "Favorites",
            "favoriteHint" to "Open any tweak detail and tap ☆ to pin it here.",
            "safetyGuide" to "All tweaks run with automatic snapshot backup. Use Emergency Reset All anytime to restore factory defaults."
        ),
        "id" to mapOf(
            "gamePerformance" to "Game & performa",
            "searchResults" to "Hasil Pencarian Cepat",
            "display" to "Layar",
            "tapAuthorize" to "Ketuk untuk izinkan",
            "tapConnect" to "Ketuk untuk menghubungkan Shizuku",
            "waiting" to "Menunggu",
            "thermalActive" to "Android mulai membatasi suhu",
            "thermalOptimal" to "Suhu aman & stabil",
            "throttling" to "Pembatasan",
            "optimal" to "Optimal",
            "notAuthorized" to "Shizuku menyala, tetapi LIGHT Vanguard belum diizinkan.",
            "grant" to "Izinkan",
            "customProfile" to "Kustom: kamu mengubah fungsi sendiri. Pilih profil di atas untuk kembali.",
            "favorites" to "Favorit",
            "favoriteHint" to "Buka detail kartu mana pun lalu ketuk ☆ untuk menyematkan.",
            "safetyGuide" to "Semua tweak dilindungi cadangan otomatis. Gunakan Emergency Reset All untuk mengembalikan setelan awal."
        )
)

private fun homeText(langCode: String, key: String): String =
    HOME_COPY_BY_LANG[langCode]?.getValue(key) ?: HOME_COPY_BY_LANG.getValue("id").getValue(key)

@Composable
fun VanguardUniverseHome(
    langCode: String,
    backend: VanguardBackend,
    shizukuReady: Boolean,
    onNavigateTab: (Int) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalVanguardColors.current
    val strings = remember(langCode) { stringsFor(langCode) }
    val prefs = remember(context) {
        context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    }

    val spec = remember { readDeviceSpec(context) }
    var searchQuery by remember { mutableStateOf("") }
    var filterTag by remember { mutableStateOf("All") }
    var batteryTemp by remember { mutableFloatStateOf(readBatteryTempC(context)) }
    var activeProfile by remember { mutableStateOf("Balanced") }
    var catalog by remember { mutableStateOf(backend.getCatalog()) }
    val motionMode = MotionMode.FULL

    LaunchedEffect(shizukuReady) {
        batteryTemp = readBatteryTempC(context)
    }

    val isShizukuReady = shizukuReady
    val detectedUid = if (shizukuReady) 2000 else -1
    val activeCount = remember(catalog) { catalog.count { it.active } }

    fun onOpenDetailTab() = onNavigateTab(7)
    fun onOpenTweakItem(item: TweakItem) = onNavigateTab(7)
    fun onSelectPreset(preset: String) {
        val targetIds = PRESET_TWEAK_IDS[preset]
        if (targetIds == null) {
            onNotify(strings.presetFailed)
            return
        }
        if (!isShizukuReady) {
            onNotify(strings.shizukuRequired)
            return
        }
        backend.applyPreset(preset)
            .onSuccess { ids ->
                catalog = catalog.map { it.copy(active = it.id in ids) }
                if (ids == targetIds) {
                    activeProfile = preset
                    onNotify(strings.presetApplied + preset)
                } else {
                    onNotify(strings.presetFailed)
                }
            }
            .onFailure {
                catalog = backend.getCatalog()
                onNotify(strings.presetFailed)
            }
    }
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
text = homeText(langCode, "gamePerformance"),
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
text = homeText(langCode, "searchResults"),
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
imageVector = Icons.Rounded.Star,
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
label = homeText(langCode, "display"),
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
else -> homeText(langCode, "tapAuthorize")
}
val connSub = if (isShizukuReady) {
if (detectedUid == 0) "Kernel & Shell full privileges active"
else "ADB Shell privileges active (Non-Root)"
} else {
homeText(langCode, "tapConnect")
}
val (connBadge, connColor) = when {
isShizukuReady && detectedUid == 0 -> "UID 0" to colors.ok
isShizukuReady -> "UID 2000" to colors.accent
else -> homeText(langCode, "waiting") to colors.warn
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
homeText(langCode, "thermalActive")
} else {
homeText(langCode, "thermalOptimal")
},
badgeText = if (isThrottling) homeText(langCode, "throttling") else homeText(langCode, "optimal"),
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
text = homeText(langCode, "notAuthorized"),
color = Color(0xFFFDE68A),
fontSize = 11.5.sp,
modifier = Modifier.weight(1f)
)
Surface(
shape = RoundedCornerShape(99.dp),
color = colors.warn.copy(alpha = 0.22f)
) {
Text(
text = homeText(langCode, "grant"),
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
text = homeText(langCode, "customProfile"),
color = colors.muted,
fontSize = 11.5.sp,
lineHeight = 16.sp,
modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)
)
}
// 6. BAGIAN FAVORIT
Text(
text = homeText(langCode, "favorites"),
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
text = homeText(langCode, "favoriteHint"),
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
TabSafetyBanner(
title = "LIGHT Vanguard v1.0 • Developed by LIGHT KRUSHER",
guideText = homeText(langCode, "safetyGuide")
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
