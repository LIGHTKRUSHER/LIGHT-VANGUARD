package com.lightkrusher.vanguard.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.audio.LoFiSynthEngine
import com.lightkrusher.vanguard.data.ShizukuVanguardBackend
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.i18n.stringsFor
import com.lightkrusher.vanguard.model.AppTab
import com.lightkrusher.vanguard.model.GlowTheme
import com.lightkrusher.vanguard.model.MotionMode
import com.lightkrusher.vanguard.model.TweakItem
import com.lightkrusher.vanguard.ui.components.LearnMoreDialog
import com.lightkrusher.vanguard.ui.components.VanguardOrbBackground
import com.lightkrusher.vanguard.ui.screens.AboutScreen
import com.lightkrusher.vanguard.ui.screens.HomeScreen
import com.lightkrusher.vanguard.ui.screens.LogsScreen
import com.lightkrusher.vanguard.ui.screens.SystemScreen
import com.lightkrusher.vanguard.ui.screens.TweaksScreen
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import com.lightkrusher.vanguard.ui.theme.paletteFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun VanguardApp(
    backend: VanguardBackend? = null
) {
    val context = LocalContext.current
    val resolvedBackend = remember(backend) { backend ?: ShizukuVanguardBackend(context) }
    val prefs = remember { context.getSharedPreferences("vanguard_ui_prefs", Context.MODE_PRIVATE) }
    val synth = remember { LoFiSynthEngine() }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var langCode by remember { mutableStateOf(prefs.getString("lang", "id") ?: "id") }
    var glowTheme by remember {
        mutableStateOf(
            runCatching { GlowTheme.valueOf(prefs.getString("theme", "CYAN") ?: "CYAN") }
                .getOrDefault(GlowTheme.CYAN)
        )
    }
    var motionMode by remember {
        mutableStateOf(
            runCatching { MotionMode.valueOf(prefs.getString("motion", "SMOOTH") ?: "SMOOTH") }
                .getOrDefault(MotionMode.SMOOTH)
        )
    }
    var selectedPreset by remember { mutableStateOf(prefs.getString("preset", "Balanced") ?: "Balanced") }
    var catalog by remember { mutableStateOf(resolvedBackend.getCatalog()) }
    var telemetry by remember { mutableStateOf(resolvedBackend.getTelemetry()) }
    var logs by remember { mutableStateOf(resolvedBackend.getLogs()) }
    val installedApps = remember { resolvedBackend.getInstalledApps() }

    val favorites = remember {
        mutableStateOf(prefs.getStringSet("favorites", emptySet()).orEmpty().toSet())
    }
    val manualValues = remember {
        mutableStateMapOf<String, String>().apply {
            prefs.all.forEach { (k, v) ->
                if (k.startsWith("manual_") && v is String) {
                    put(k.removePrefix("manual_"), v)
                }
            }
        }
    }

    var learnMoreTarget by remember { mutableStateOf<Triple<TweakItem, String, String>?>(null) }
    var musicPlaying by remember { mutableStateOf(false) }
    var sessionSeconds by remember { mutableIntStateOf(0) }

    val strings = remember(langCode) { stringsFor(langCode) }
    val palette = remember(glowTheme) { paletteFor(glowTheme) }

    fun refreshAll() {
        val rawCatalog = resolvedBackend.getCatalog()
        catalog = rawCatalog.map { item ->
            item.copy(active = item.active || manualValues.containsKey(item.id))
        }
        telemetry = resolvedBackend.getTelemetry()
        logs = resolvedBackend.getLogs()
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2500L)
            telemetry = resolvedBackend.getTelemetry()
            logs = resolvedBackend.getLogs()
        }
    }

    LaunchedEffect(musicPlaying) {
        while (musicPlaying) {
            delay(1000L)
            sessionSeconds += 1
        }
    }

    DisposableEffect(Unit) {
        onDispose { synth.stop() }
    }

    CompositionLocalProvider(LocalVanguardColors provides palette) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            containerColor = palette.bg0,
            bottomBar = {
                VanguardBottomNav(
                    currentTab = currentTab,
                    labels = listOf(
                        AppTab.HOME to strings.navHome,
                        AppTab.TWEAKS to strings.navTweaks,
                        AppTab.SYSTEM to strings.navSystem,
                        AppTab.LOGS to strings.navLogs,
                        AppTab.ABOUT to strings.navAbout
                    ),
                    onSelect = { currentTab = it }
                )
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                VanguardOrbBackground(motionMode = motionMode)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                            bottom = innerPadding.calculateBottomPadding()
                        )
                ) {
                    VanguardTopBar(
                        subtitle = strings.subtitle,
                        accessState = telemetry.accessState,
                        activeCount = catalog.count { it.active },
                        totalCount = catalog.size,
                        onRequestPermission = {
                            resolvedBackend.requestShizukuPermission()
                            refreshAll()
                        }
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        when (currentTab) {
                            AppTab.HOME -> HomeScreen(
                                langCode = langCode,
                                strings = strings,
                                telemetry = telemetry,
                                catalog = catalog,
                                selectedPreset = selectedPreset,
                                musicPlaying = musicPlaying,
                                sessionSeconds = sessionSeconds,
                                onSelectPreset = { preset ->
                                    selectedPreset = preset
                                    prefs.edit().putString("preset", preset).apply()
                                    resolvedBackend.applyPreset(preset)
                                    refreshAll()
                                },
                                onToggleMusic = {
                                    if (musicPlaying) {
                                        synth.stop()
                                        musicPlaying = false
                                    } else {
                                        synth.start()
                                        musicPlaying = true
                                    }
                                }
                            )

                            AppTab.TWEAKS -> TweaksScreen(
                              langCode = langCode,
strings = strings,
catalog = catalog,
onToggleTweak = { item, checked ->
if (!checked) {
manualValues.remove(item.id)
prefs.edit().remove("manual_${item.id}").apply()
}
resolvedBackend.toggleTweak(item.id, checked)
refreshAll()
},
onOpenLearnMore = { item, title, desc ->
learnMoreTarget = Triple(item, title, desc)
}
)
AppTab.SYSTEM -> SystemScreen(
strings = strings,
langCode = langCode,
glowTheme = glowTheme,
motionMode = motionMode,
installedApps = installedApps,
onSelectLang = { code ->
langCode = code
prefs.edit().putString("lang", code).apply()
},
onSelectTheme = { theme ->
glowTheme = theme
prefs.edit().putString("theme", theme.name).apply()
},
onSelectMotion = { mode ->
motionMode = mode
prefs.edit().putString("motion", mode.name).apply()
},
onRestoreAll = {
val keys = prefs.all.keys.filter { it.startsWith("manual_") }
prefs.edit().apply { keys.forEach { remove(it) } }.apply()
manualValues.clear()
val n = resolvedBackend.restoreAll()
refreshAll()
scope.launch { snackbar.showSnackbar("${strings.msgRestored} ($n)") }
},
onExportJson = { profileName ->
resolvedBackend.exportPresetJson(profileName)
},
onImportJson = { raw ->
resolvedBackend.importPresetJson(raw)
.onSuccess {
refreshAll()
scope.launch { snackbar.showSnackbar(strings.msgImported) }
}
.onFailure {
scope.launch { snackbar.showSnackbar(strings.msgImportErr) }
}
}
)
AppTab.LOGS -> LogsScreen(
strings = strings,
logs = logs,
onClearLogs = {
resolvedBackend.clearLogs()
refreshAll()
}
)
AppTab.ABOUT -> AboutScreen()
}
}
}
}
}
learnMoreTarget?.let { (item, title, desc) ->
val currentItem = catalog.firstOrNull { it.id == item.id } ?: item
LearnMoreDialog(
title = title,
desc = desc,
isOn = currentItem.active || manualValues.containsKey(item.id),
isFavorite = item.id in favorites.value,
initialManualValue = manualValues[item.id],
strings = strings,
onToggleFavorite = {
val next = favorites.value.toMutableSet().apply {
if (!add(item.id)) remove(item.id)
}
favorites.value = next
prefs.edit().putStringSet("favorites", next).apply()
},
onApplyManual = { value, command ->
manualValues[item.id] = value
prefs.edit().putString("manual_${item.id}", value).apply()
resolvedBackend.runShellCommand(command)
catalog = catalog.map {
if (it.id == item.id) it.copy(active = true) else it
}
refreshAll()
scope.launch { snackbar.showSnackbar("${strings.msgApplied}: $value") }
},
onDismiss = { learnMoreTarget = null }
)
}
}
}
@Composable
private fun VanguardTopBar(
subtitle: String,
accessState: String,
activeCount: Int,
totalCount: Int,
onRequestPermission: () -> Unit
) {
val colors = LocalVanguardColors.current
val ready = accessState == "SHIZUKU_READY"
Row(
modifier = Modifier
.fillMaxWidth()
.background(Color(0xEB070C18))
.border(1.dp, colors.cardBorder)
.padding(horizontal = 14.dp, vertical = 10.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
Box(
modifier = Modifier
.size(34.dp)
.clip(RoundedCornerShape(10.dp))
.background(Brush.linearGradient(listOf(colors.accent, colors.accentAlt))),
contentAlignment = Alignment.Center
) {
Text("⚡", fontSize = 15.sp, color = Color(0xFF041018), fontWeight = FontWeight.Bold)
}
Column {
Text("LIGHT Vanguard", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = colors.text)
Text(subtitle, fontSize = 9.5.sp, color = colors.muted)
}
}
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
Row(
modifier = Modifier
.clip(RoundedCornerShape(99.dp))
.background(Color.White.copy(alpha = 0.04f))
.border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(99.dp))
.clickable(onClick = onRequestPermission)
.padding(horizontal = 9.dp, vertical = 4.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(5.dp)
) {
Box(
modifier = Modifier
.size(7.dp)
.clip(CircleShape)
.background(if (ready) Color(0xFF22C55E) else Color(0xFFF59E0B))
)
Text(
text = if (ready) "Shizuku Ready" else accessState,
fontSize = 9.5.sp,
color = colors.text,
fontWeight = FontWeight.Medium
)
}
Text(
text = "$activeCount/$totalCount",
fontSize = 9.5.sp,
fontWeight = FontWeight.SemiBold,
color = colors.accent,
modifier = Modifier
.clip(RoundedCornerShape(99.dp))
.background(colors.accent.copy(alpha = 0.14f))
.padding(horizontal = 8.dp, vertical = 4.dp)
)
}
}
}
@Composable
private fun VanguardBottomNav(
currentTab: AppTab,
labels: List<Pair<AppTab, String>>,
onSelect: (AppTab) -> Unit
) {
val colors = LocalVanguardColors.current
Surface(
color = Color(0xF5070C18),
modifier = Modifier.fillMaxWidth()
) {
  Row(
modifier = Modifier
.fillMaxWidth()
.padding(WindowInsets.navigationBars.asPaddingValues())
.padding(horizontal = 8.dp, vertical = 6.dp),
horizontalArrangement = Arrangement.spacedBy(4.dp)
) {
labels.forEach { (tab, label) ->
val selected = tab == currentTab
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (selected) colors.accent else Color.Transparent)
.clickable { onSelect(tab) }
.padding(vertical = 8.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
fontSize = 10.sp,
fontWeight = FontWeight.SemiBold,
color = if (selected) Color(0xFF041018) else colors.muted
)
}
}
}
}
}
