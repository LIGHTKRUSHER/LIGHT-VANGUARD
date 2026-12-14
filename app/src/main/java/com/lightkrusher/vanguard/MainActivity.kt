package com.lightkrusher.vanguard

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.lightkrusher.vanguard.service.VanguardOverlayController
import com.lightkrusher.vanguard.ui.components.AboutCommunityCard
import com.lightkrusher.vanguard.ui.screens.GameEngineScreen
import com.lightkrusher.vanguard.ui.screens.SensiEngineScreen
import com.lightkrusher.vanguard.ui.screens.SystemNetScreen
import com.lightkrusher.vanguard.ui.screens.VanguardHomeScreen
import com.lightkrusher.vanguard.ui.screens.VanguardSpecialScreen
import com.lightkrusher.vanguard.ui.screens.VisualUiScreen
import com.lightkrusher.vanguard.ui.screens.XposedShellScreen
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import com.lightkrusher.vanguard.ui.theme.VanguardTheme
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.sin

    class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val backend: VanguardBackend = ShizukuVanguardBackend(this)
        setContent {
            VanguardApp(backend = backend)
        }
    }

    override fun onResume() {
        super.onResume()
        VanguardOverlayController.syncAll(this)
    }
}

@Composable
fun VanguardApp(backend: VanguardBackend) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    }

    var langCode by remember { mutableStateOf(prefs.getString("vg_lang", "id") ?: "id") }
    var theme by remember {
        val saved = prefs.getString("vg_theme", "cyan")
        mutableStateOf(GlowTheme.entries.firstOrNull { it.id == saved } ?: GlowTheme.CYAN)
    }
    var motionMode by remember {
        val saved = prefs.getString("vg_motion", "full")
        mutableStateOf(if (saved == "reduced") MotionMode.REDUCED else MotionMode.FULL)
    }
    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var activeProfile by remember { mutableStateOf("Balanced") }
    var catalog by remember { mutableStateOf(backend.getCatalog()) }
    var telemetry by remember { mutableStateOf(backend.getTelemetry()) }
    var logs by remember { mutableStateOf(backend.getLogs()) }
    var installedApps by remember { mutableStateOf(backend.getInstalledApps()) }
    var presetJson by remember { mutableStateOf("") }
    var toastText by remember { mutableStateOf<String?>(null) }
    var musicPlaying by remember { mutableStateOf(false) }
    var sessionSeconds by remember { mutableIntStateOf(0) }
    var dialogTarget by remember { mutableStateOf<Triple<TweakItem, String, String>?>(null) }

    val strings = remember(langCode) { stringsFor(langCode) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            sessionSeconds += 1
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == AppTab.LOGS) logs = backend.getLogs()
        while (activeTab == AppTab.HOME) {
            telemetry = backend.getTelemetry()
            delay(2500L)
        }
    }

    LaunchedEffect(toastText) {
        if (toastText != null) {
            delay(2200L)
            toastText = null
        }
    }

    DisposableEffect(musicPlaying) {
        val running = AtomicBoolean(musicPlaying)
        if (musicPlaying) {
            thread(isDaemon = true, name = "vg-synth") {
                val sampleRate = 22050
                val notes = doubleArrayOf(220.0, 261.63, 329.63, 293.66, 246.94, 329.63)
                val noteSamples = (sampleRate * 0.54).toInt()
                val buf = ShortArray(noteSamples)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buf.size * 2)
                    .build()
                track.play()
                var step = 0
                while (running.get()) {
                    val freq = notes[step % notes.size]
                    step += 1
                    for (i in buf.indices) {
                        val t = i.toDouble() / sampleRate
                        val tri = 2.0 / PI * asin(sin(2.0 * PI * freq * t))
                        val env = (1.0 - i.toDouble() / buf.size) * 0.08
                        buf[i] = (tri * env * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(buf, 0, buf.size)
                }
                track.stop()
                track.release()
            }
        }
        onDispose { running.set(false) }
    }

    VanguardTheme(theme = theme) {
        val colors = LocalVanguardColors.current
        Box(modifier = Modifier.fillMaxSize()) {
            VanguardOrbBackground(motionMode = motionMode)

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xC2050811))
                        .padding(WindowInsets.statusBars.asPaddingValues())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(colors.accent, colors.accent2))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("⚡", fontSize = 15.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("LIGHT Vanguard", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
                            Text(strings.subtitle, fontSize = 10.5.sp, color = colors.muted)
                        }
                    }

                    val (dotColor, pillText) = when (telemetry.accessState) {
                        "SHIZUKU_READY" -> colors.ok to "Shizuku Ready"
                        "PERMISSION_REQUIRED" -> colors.warn to "Grant Access"
                        else -> colors.danger to "Offline"
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xD90B1122),
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.clickable {
                            backend.requestShizukuPermission()
                            telemetry = backend.getTelemetry()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
Box(
modifier = Modifier
.size(8.dp)
.clip(CircleShape)
.background(dotColor)
)
Text(pillText, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
}
}
}
Column(
modifier = Modifier
.weight(1f)
.verticalScroll(rememberScrollState())
.padding(start = 11.dp, end = 11.dp, top = 10.dp, bottom = 84.dp)
) {
when (activeTab) {
AppTab.HOME -> HomeScreen(
langCode = langCode,
strings = strings,
activeProfile = activeProfile,
activeCount = catalog.count { it.active },
totalCount = catalog.size,
telemetry = telemetry,
musicPlaying = musicPlaying,
sessionSeconds = sessionSeconds,
onSelectPreset = { preset ->
activeProfile = preset
val ids = backend.applyPreset(preset)
catalog = catalog.map { it.copy(active = it.id in ids) }
toastText = "Preset $preset: ${ids.size}/${catalog.size}"
},
onToggleMusic = { musicPlaying = !musicPlaying }
)
AppTab.TWEAKS -> TweaksScreen(
langCode = langCode,
strings = strings,
catalog = catalog,
onToggleTweak = { item, checked ->
val ok = backend.toggleTweak(item.id, checked)
catalog = catalog.map {
if (it.id == item.id) it.copy(active = if (ok) checked else it.active) else it
}
toastText = if (ok) "OK: ${item.id}" else "Gagal: ${item.id}"
},
onOpenLearnMore = { item, title, desc ->
dialogTarget = Triple(item, title, desc)
}
)
AppTab.SYSTEM -> SystemScreen(
strings = strings,
langCode = langCode,
theme = theme,
motionMode = motionMode,
presetJson = presetJson,
installedApps = installedApps,
onPresetJsonChange = { presetJson = it },
onRestoreAll = {
val count = backend.restoreAll()
activeProfile = "Default"
catalog = catalog.map { it.copy(active = false) }
toastText = "Restore selesai ($count)"
},
onExportPreset = {
presetJson = backend.exportPresetJson(activeProfile)
toastText = "Preset JSON siap disalin."
},
onImportPreset = {
val raw = presetJson.trim()
if (raw.isEmpty()) {
toastText = "Tempel JSON preset dulu."
} else {
backend.importPresetJson(raw)
.onSuccess { ids ->
catalog = catalog.map { it.copy(active = it.id in ids) }
toastText = "Import OK (${ids.size} tweak)"
}
.onFailure { toastText = it.message ?: "Import gagal" }
}
},
    onSelectLang = {
langCode = it
prefs.edit().putString("vg_lang", it).apply()
},
onSelectTheme = {
theme = it
prefs.edit().putString("vg_theme", it.id).apply()
},
onSelectMotion = {
motionMode = it
prefs.edit().putString("vg_motion", it.id).apply()
},
onRescanApps = { installedApps = backend.getInstalledApps() }
)
AppTab.LOGS -> LogsScreen(
langCode = langCode,
strings = strings,
logs = logs,
onClearLogs = {
backend.clearLogs()
logs = backend.getLogs()
}
)
AppTab.ABOUT -> AboutScreen()
}
}
}
toastText?.let { msg ->
Surface(
shape = RoundedCornerShape(99.dp),
color = Color(0xF0080F1E),
border = BorderStroke(1.dp, colors.accent),
modifier = Modifier
.align(Alignment.TopCenter)
.padding(WindowInsets.statusBars.asPaddingValues())
.padding(top = 60.dp)
) {
Text(
text = msg,
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold,
modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
)
}
}
val tabs = listOf(
AppTab.HOME to strings.navHome,
AppTab.TWEAKS to strings.navTweaks,
AppTab.SYSTEM to strings.navSystem,
AppTab.LOGS to strings.navLogs,
AppTab.ABOUT to strings.navAbout
)
Surface(
shape = RoundedCornerShape(18.dp),
color = Color(0xE6070C18),
border = BorderStroke(1.dp, colors.cardBorder),
modifier = Modifier
.align(Alignment.BottomCenter)
.fillMaxWidth()
.padding(WindowInsets.navigationBars.asPaddingValues())
.padding(horizontal = 10.dp, vertical = 8.dp)
) {
Row(
modifier = Modifier.padding(6.dp),
horizontalArrangement = Arrangement.spacedBy(4.dp)
) {
tabs.forEach { (tab, label) ->
val selected = tab == activeTab
Column(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(13.dp))
.background(
if (selected) colors.accent.copy(alpha = 0.12f) else Color.Transparent
)
.clickable { activeTab = tab }
.padding(vertical = 8.dp),
horizontalAlignment = Alignment.CenterHorizontally
) {
Text(
text = label,
fontSize = 10.5.sp,
fontWeight = FontWeight.SemiBold,
color = if (selected) colors.accent else colors.muted,
maxLines = 1
)
}
}
}
}
dialogTarget?.let { (item, title, desc) ->
val normKey = remember(title) {
title.lowercase().replace(Regex("[^a-z0-9]+"), "")
}
var isFav by remember(normKey) {
mutableStateOf(prefs.getBoolean("vg_fav_$normKey", false))
}
val currentItem = catalog.firstOrNull { it.id == item.id } ?: item
LearnMoreDialog(
tweakId = item.id,
title = title,
desc = desc,
isOn = currentItem.active,
isFavorite = isFav,
initialManualValue = prefs.getString("vg_val_$normKey", null),
langCode = langCode,
strings = strings,
onToggleFavorite = {
isFav = !isFav
prefs.edit().putBoolean("vg_fav_$normKey", isFav).apply()
},
onApplyManual = { value, command ->
prefs.edit().putString("vg_val_$normKey", value).apply()
if (command.isNotEmpty()) backend.runShellCommand(command)
catalog = catalog.map {
if (it.id == item.id) it.copy(active = true) else it
}
toastText = "${strings.applied}$value"
},
onDismiss = { dialogTarget = null }
)
}
}
}
}
