package com.lightkrusher.vanguard

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.lightkrusher.vanguard.data.ShizukuVanguardBackend
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.i18n.stringsFor
import com.lightkrusher.vanguard.model.GlowTheme
import com.lightkrusher.vanguard.model.MotionMode
import com.lightkrusher.vanguard.model.TweakItem
import com.lightkrusher.vanguard.service.VanguardOverlayController
import com.lightkrusher.vanguard.ui.components.AboutCommunityCard
import com.lightkrusher.vanguard.ui.components.CompatibilityNoticeCard
import com.lightkrusher.vanguard.ui.components.LearnMoreDialog
import com.lightkrusher.vanguard.ui.components.VanguardSafetyWhitelist
import com.lightkrusher.vanguard.ui.components.VanguardOrbBackground
import com.lightkrusher.vanguard.ui.screens.AboutScreen
import com.lightkrusher.vanguard.ui.screens.GameEngineScreen
import com.lightkrusher.vanguard.ui.screens.GameLabScreen
import com.lightkrusher.vanguard.ui.screens.gameLabText
import com.lightkrusher.vanguard.ui.screens.LogsScreen
import com.lightkrusher.vanguard.ui.screens.SensiEngineScreen
import com.lightkrusher.vanguard.ui.screens.SystemNetScreen
import com.lightkrusher.vanguard.ui.screens.SystemScreen
import com.lightkrusher.vanguard.ui.screens.TweaksScreen
import com.lightkrusher.vanguard.ui.screens.VanguardSpecialScreen
import com.lightkrusher.vanguard.ui.screens.VanguardUniverseHome
import com.lightkrusher.vanguard.ui.screens.VisualUiScreen
import com.lightkrusher.vanguard.ui.screens.XposedShellScreen
import com.lightkrusher.vanguard.plugin.PluginsScreen
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import com.lightkrusher.vanguard.ui.theme.VanguardTheme
import com.google.firebase.messaging.FirebaseMessaging
import com.lightkrusher.vanguard.update.EXTRA_OPEN_UPDATE_VERSION
import com.lightkrusher.vanguard.update.ReleaseUpdate
import com.lightkrusher.vanguard.update.checkLatestRelease
import com.lightkrusher.vanguard.update.downloadAndInstallApk
import com.lightkrusher.vanguard.update.isNewerVersion
import com.lightkrusher.vanguard.update.logUpdateCheckFailure
import com.lightkrusher.vanguard.update.releaseNotesFor
import com.lightkrusher.vanguard.update.saveUpdateCheckTime
import com.lightkrusher.vanguard.update.schedulePeriodicUpdateCheck
import com.lightkrusher.vanguard.update.shouldCheckOnResume
import com.lightkrusher.vanguard.update.updateDialogCopy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    private val resumeTick = mutableIntStateOf(0)
    private val forceUpdateTick = mutableIntStateOf(0)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        schedulePeriodicUpdateCheck(this)
        window.decorView.post { maybeRequestNotificationPermissionOnce() }
        runCatching { FirebaseMessaging.getInstance().subscribeToTopic("vanguard_releases") }
        if (intent?.hasExtra(EXTRA_OPEN_UPDATE_VERSION) == true) {
            forceUpdateTick.intValue += 1
        }
        val backend: VanguardBackend = ShizukuVanguardBackend(this)
        setContent {
            VanguardApp(
                backend = backend,
                resumeTick = resumeTick.intValue,
                forceUpdateTick = forceUpdateTick.intValue
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra(EXTRA_OPEN_UPDATE_VERSION)) {
            forceUpdateTick.intValue += 1
        }
    }

    override fun onResume() {
        super.onResume()
        VanguardOverlayController.syncAll(this)
        resumeTick.intValue += 1
    }

    /**
     * Asks for the Android 13+ notification permission once on first launch so FCM release
     * alerts are never missed. Users can still re-enable it later from About.
     */
    private fun maybeRequestNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) return
        val prefs = getSharedPreferences("vanguard_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("vg_notif_permission_asked", false)) return
        prefs.edit().putBoolean("vg_notif_permission_asked", true).apply()
        runCatching {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
fun VanguardApp(
    backend: VanguardBackend,
    resumeTick: Int = 0,
    forceUpdateTick: Int = 0
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    }

    var langCode by remember { mutableStateOf(prefs.getString("vg_lang", "auto") ?: "auto") }
    var theme by remember {
        val saved = prefs.getString("vg_theme", "cyan")
        mutableStateOf(GlowTheme.entries.firstOrNull { it.id == saved } ?: GlowTheme.CYAN)
    }
    var motionMode by remember {
        val saved = prefs.getString("vg_motion", "full")
        mutableStateOf(if (saved == "reduced") MotionMode.REDUCED else MotionMode.FULL)
    }
    var activeTabIndex by remember { mutableIntStateOf(0) }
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
    var availableUpdate by remember { mutableStateOf<ReleaseUpdate?>(null) }

    val systemLanguage = configuration.locales[0]?.language ?: java.util.Locale.getDefault().language
    val effectiveLegacyLang = remember(langCode, systemLanguage) {
        resolveEffectiveLang(langCode, systemLanguage)
    }
    val strings = remember(effectiveLegacyLang) { stringsFor(effectiveLegacyLang) }

    LaunchedEffect(Unit) {
        try {
            val installedVersion = context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName ?: return@LaunchedEffect
            val seenVersion = prefs.getString("vg_seen_release_notes", null)
            val release = withContext(Dispatchers.IO) {
                checkLatestRelease(installedVersion)
            }
            saveUpdateCheckTime(context)
            if (release != null &&
                (release.updateAvailable || (seenVersion != installedVersion && !isNewerVersion(installedVersion, release.version)))
            ) {
                availableUpdate = release
            }
        } catch (error: Exception) {
            logUpdateCheckFailure(error)
        }
    }

    LaunchedEffect(resumeTick, forceUpdateTick) {
        val triggeredByNotification = forceUpdateTick > 0
        val triggeredByResume = resumeTick > 1 && shouldCheckOnResume(context)
        if (!triggeredByNotification && !triggeredByResume) return@LaunchedEffect
        try {
            val installedVersion = context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName ?: return@LaunchedEffect
            val release = withContext(Dispatchers.IO) {
                checkLatestRelease(installedVersion)
            }
            saveUpdateCheckTime(context)
            if (release != null && release.updateAvailable) {
                availableUpdate = release
            }
        } catch (error: Exception) {
            logUpdateCheckFailure(error)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            sessionSeconds += 1
        }
    }

    LaunchedEffect(activeTabIndex) {
        if (activeTabIndex == 9) logs = backend.getLogs()
        while (activeTabIndex == 0) {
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
"SHIZUKU_READY" -> colors.ok to strings.shizukuReady
"PERMISSION_REQUIRED" -> colors.warn to strings.grantAccess
else -> colors.danger to strings.offline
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
.padding(start = 11.dp, end = 11.dp, top = 10.dp, bottom = 88.dp)
) {
when (activeTabIndex) {
0 -> VanguardUniverseHome(
langCode = effectiveLegacyLang,
backend = backend,
shizukuReady = telemetry.accessState == "SHIZUKU_READY",
onNavigateTab = { target ->
if (target in 0..12) activeTabIndex = target
},
onNotify = { toastText = it }
)
1 -> GameEngineScreen(
langCode = effectiveLegacyLang,
backend = backend,
onNotify = { toastText = it }
)
2 -> SensiEngineScreen(
langCode = effectiveLegacyLang,
backend = backend,
onNotify = { toastText = it }
)
3 -> VisualUiScreen(
langCode = effectiveLegacyLang,
backend = backend,
onNotify = { toastText = it }
)
4 -> XposedShellScreen(
langCode = effectiveLegacyLang,
backend = backend,
onNotify = { toastText = it }
)
5 -> SystemNetScreen(
langCode = effectiveLegacyLang,
backend = backend,
onNotify = { toastText = it }
)
6 -> VanguardSpecialScreen(
langCode = effectiveLegacyLang,
backend = backend,
onNotify = { toastText = it }
)
7 -> TweaksScreen(
langCode = effectiveLegacyLang,
strings = strings,
catalog = catalog,
onToggleTweak = { item, checked ->
val ok = backend.toggleTweak(item.id, checked)
catalog = catalog.map {
if (it.id == item.id) it.copy(active = if (ok) checked else it.active) else it
}
toastText = if (ok) "${strings.applied}${item.id}" else strings.applyFailed
},
onOpenLearnMore = { item, title, desc ->
dialogTarget = Triple(item, title, desc)
}
)
8 -> SystemScreen(
strings = strings,
langCode = langCode,
theme = theme,
motionMode = motionMode,
presetJson = presetJson,
installedApps = installedApps,
onPresetJsonChange = { presetJson = it },
onRestoreAll = {
val result = VanguardSafetyWhitelist.executeEmergencyResetAll(context, backend)
catalog = backend.getCatalog()
if (result.complete) {
    activeProfile = "Default"
    toastText = strings.restoreComplete
} else {
    toastText = strings.restorePartial
}
},
onExportPreset = {
presetJson = backend.exportPresetJson(activeProfile)
toastText = strings.exportPreset
},
onImportPreset = {
val raw = presetJson.trim()
if (raw.isEmpty()) {
toastText = strings.importPreset
} else {
backend.importPresetJson(raw)
.onSuccess { ids ->
catalog = catalog.map { it.copy(active = it.id in ids) }
toastText = "${strings.presetApplied}${ids.size}"
}
.onFailure {
    catalog = backend.getCatalog()
    toastText = strings.presetFailed
}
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
9 -> LogsScreen(
langCode = effectiveLegacyLang,
strings = strings,
logs = logs,
onClearLogs = {
backend.clearLogs()
logs = backend.getLogs()
}
)
10 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
AboutScreen(
    langCode = effectiveLegacyLang,
    resumeTick = resumeTick,
    onUpdateFound = { availableUpdate = it }
)
AboutCommunityCard(langCode = effectiveLegacyLang)
CompatibilityNoticeCard(langCode = effectiveLegacyLang)
}
11 -> GameLabScreen(
langCode = effectiveLegacyLang,
backend = backend,
onNotify = { toastText = it }
)
12 -> PluginsScreen(
langCode = effectiveLegacyLang,
shizukuReady = telemetry.accessState == "SHIZUKU_READY",
onNotify = { toastText = it }
)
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
availableUpdate?.let { release ->
    val copy = updateDialogCopy(effectiveLegacyLang)
    val notes = releaseNotesFor(release.notesBody, effectiveLegacyLang, copy.fallbackNotes)
    var isDownloadingApk by remember(release.version) { mutableStateOf(false) }
    var downloadProgress by remember(release.version) { mutableIntStateOf(0) }
    val dismissReleaseNotice = {
        if (!isDownloadingApk) {
            if (!release.updateAvailable) {
                prefs.edit().putString("vg_seen_release_notes", release.version).apply()
            }
            availableUpdate = null
        }
    }
    AlertDialog(
        onDismissRequest = dismissReleaseNotice,
        title = { Text(if (release.updateAvailable) copy.updateTitle else copy.whatsNewTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    (if (release.updateAvailable) copy.available else copy.whatsNew)
                        .replace("%s", release.version)
                )
                Text(notes)
                if (isDownloadingApk) {
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accent,
                        trackColor = colors.cardBorder
                    )
                    Text(
                        text = copy.downloading.replace("%d", "$downloadProgress"),
                        fontSize = 12.sp,
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            if (release.updateAvailable) {
                Button(
                    enabled = !isDownloadingApk,
                    onClick = {
                        if (isDownloadingApk) return@Button
                        isDownloadingApk = true
                        downloadProgress = 0
                        coroutineScope.launch {
                            val result = downloadAndInstallApk(context, release.apkUrl) { pct ->
                                downloadProgress = pct
                            }
                            isDownloadingApk = false
                            if (result.isSuccess) {
                                availableUpdate = null
                            } else {
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(release.apkUrl))
                                    )
                                    availableUpdate = null
                                } catch (_: ActivityNotFoundException) {
                                    toastText = copy.openFailed
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color(0xFF041018)
                    )
                ) {
                    Text(
                        if (isDownloadingApk) copy.downloading.replace("%d", "$downloadProgress")
                        else copy.download
                    )
                }
            } else {
                Button(
                    onClick = dismissReleaseNotice,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = colors.text
                    )
                ) {
                    Text(copy.close)
                }
            }
        },
        dismissButton = {
            if (release.updateAvailable && !isDownloadingApk) {
                Button(
                    onClick = { availableUpdate = null },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = colors.text
                    )
                ) {
                    Text(copy.later)
                }
            }
        },
        containerColor = colors.card,
        titleContentColor = colors.text,
        textContentColor = colors.muted
    )
}
val tabs = listOf(
0 to strings.navHome,
1 to strings.navGame,
2 to strings.navSensi,
3 to strings.navVisualUi,
4 to strings.navXposed,
5 to strings.navSystemNet,
6 to strings.navSpecial,
7 to strings.navTweaks,
8 to strings.navSystem,
9 to strings.navLogs,
10 to strings.navAbout,
11 to gameLabText(effectiveLegacyLang, "tab")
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
modifier = Modifier
.horizontalScroll(rememberScrollState())
.padding(6.dp),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
tabs.forEach { (idx, label) ->
val selected = idx == activeTabIndex
Box(
modifier = Modifier
.clip(RoundedCornerShape(13.dp))
.background(
if (selected) colors.accent.copy(alpha = 0.16f) else Color.Transparent
)
.clickable { activeTabIndex = idx }
.padding(horizontal = 12.dp, vertical = 8.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
fontSize = 11.sp,
fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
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
langCode = effectiveLegacyLang,
strings = strings,
onToggleFavorite = {
isFav = !isFav
prefs.edit().putBoolean("vg_fav_$normKey", isFav).apply()
},
onApplyManual = { value, command ->
if (command.isNotEmpty() && backend.runShellCommand(command)) {
prefs.edit().putString("vg_val_$normKey", value).apply()
catalog = catalog.map {
    if (it.id == item.id) it.copy(active = true) else it
}
toastText = "${strings.applied}$value"
} else {
toastText = if (command.isEmpty()) {
    strings.commandUnavailable
} else {
    strings.applyFailed
}
}
},
onDismiss = { dialogTarget = null }
)
}
}
}
}
