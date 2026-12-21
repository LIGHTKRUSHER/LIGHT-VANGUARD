package com.lightkrusher.vanguard.ui.screens

import android.content.Context
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import android.view.Display
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.R
import com.lightkrusher.vanguard.data.GAME_SESSION_SETTINGS
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.data.restoreSettingCommand
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import com.lightkrusher.vanguard.ui.theme.VanguardColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.roundToInt

private sealed interface WifiStatus {
    data object Disconnected : WifiStatus
    data class Connected(
        val rssi: Int?,
        val frequencyMhz: Int?,
        val linkSpeedMbps: Int?
    ) : WifiStatus
}

@Suppress("DEPRECATION")
private fun readWifiStatus(context: Context): WifiStatus {
    val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val activeNetwork = cm?.activeNetwork
    val capabilities = activeNetwork?.let { cm.getNetworkCapabilities(it) }
    val hasWifiTransport = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

    val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (capabilities?.transportInfo as? WifiInfo)
            ?: (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.connectionInfo
    } else {
        (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.connectionInfo
    }

    if (!hasWifiTransport && (wifiInfo == null || wifiInfo.networkId == -1)) {
        return WifiStatus.Disconnected
    }

    val rssi = wifiInfo?.rssi?.takeIf { it in -126..-1 }
    val freq = wifiInfo?.frequency?.takeIf { it > 0 }
    val linkSpeed = wifiInfo?.linkSpeed?.takeIf { it > 0 }

    return WifiStatus.Connected(
        rssi = rssi,
        frequencyMhz = freq,
        linkSpeedMbps = linkSpeed
    )
}

private fun readThermalStatus(context: Context): Int? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return null
    return powerManager.currentThermalStatus
}

private fun readSupportedRefreshOptions(context: Context): List<Int> {
    val baseline = listOf(30, 60, 90, 120)
    val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
    val detected = display?.supportedModes
        ?.map { it.refreshRate.roundToInt() }
        ?.filter { it >= 30 }
        ?.distinct()
        .orEmpty()
    val extras = detected.filter { it > 120 }
    return (baseline + extras).distinct().sorted()
}

@Composable
fun GameLabScreen(
    langCode: String,
    backend: VanguardBackend,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalVanguardColors.current
    val text: (String) -> String = { key -> gameLabText(langCode, key) }
    val prefs = remember(context) {
        context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    }
    val scope = rememberCoroutineScope()
    var wifi by remember { mutableStateOf(readWifiStatus(context)) }
    var pingRunning by remember { mutableStateOf(false) }
    var pingResult by remember { mutableStateOf<String?>(null) }
    val refreshOptions = remember(context) { readSupportedRefreshOptions(context) }
    var targetFps by remember { mutableIntStateOf(60) }
    var refreshProfileActive by remember {
        mutableStateOf(prefs.getBoolean("vg_lab_refresh_active", false))
    }
    var refreshBusy by remember { mutableStateOf(false) }
    var sessionSettingsActive by remember {
        mutableStateOf(prefs.getBoolean("vg_lab_session_active", false))
    }
    var sessionBusy by remember { mutableStateOf(false) }
    var batteryTemp by remember { mutableStateOf(backend.getTelemetry().batteryTempC) }
    var thermalStatus by remember { mutableStateOf(readThermalStatus(context)) }

    fun friendlyError(err: Throwable?): String {
        return when (err?.message) {
            "SHIZUKU_NOT_RUNNING" -> text("shizukuNotRunning")
            "PERMISSION_REQUIRED" -> text("shizukuPermissionRequired")
            else -> err?.message ?: "Unknown error"
        }
    }

    fun restoreSessionSettingsAsync() {
        if (sessionBusy) return
        val snapshot = prefs.getString("vg_lab_session_snapshot", null)
        val previousValues = if (snapshot != null) {
            runCatching { JSONObject(snapshot) }.getOrElse {
                onNotify(
                    text("readSettingError")
                        .replaceFirst("%s", text("sessionSettings"))
                        .replaceFirst("%s", it.message ?: "")
                )
                return
            }
        } else {
            JSONObject()
        }
        val keysToRestore = previousValues.keys().asSequence().toList()
            .takeIf { it.isNotEmpty() } ?: GAME_SESSION_SETTINGS
        val restoreCommands = keysToRestore.map { key ->
            val value = previousValues.optString(key, "null")
            restoreSettingCommand("global", key, value)
        }

        sessionBusy = true
        scope.launch {
            val allRestored = withContext(Dispatchers.IO) {
                var ok = true
                restoreCommands.forEach { command ->
                    if (!backend.runShellCommand(command)) ok = false
                }
                ok
            }
            if (allRestored) {
                prefs.edit()
                    .remove("vg_lab_session_snapshot")
                    .putBoolean("vg_lab_session_active", false)
                    .apply()
                sessionSettingsActive = false
                onNotify(text("sessionRestored"))
            } else {
                onNotify(text("sessionRestoreFailed"))
            }
            sessionBusy = false
        }
    }

    fun startSessionSettingsAsync() {
        if (sessionSettingsActive || sessionBusy) return
        sessionBusy = true
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                val appliedPrevious = JSONObject()
                var firstAuthError: Throwable? = null
                for (key in GAME_SESSION_SETTINGS) {
                    val readRes = backend.runShellCommandOutput("settings get global $key")
                    if (readRes.isFailure) {
                        val err = readRes.exceptionOrNull()
                        if (err?.message == "SHIZUKU_NOT_RUNNING" || err?.message == "PERMISSION_REQUIRED") {
                            firstAuthError = err
                            break
                        }
                        continue
                    }
                    val previousVal = readRes.getOrNull()?.trim() ?: "null"
                    if (backend.runShellCommand("settings put global $key 0")) {
                        appliedPrevious.put(key, previousVal)
                    }
                }
                firstAuthError to appliedPrevious
            }
            val (authError, appliedPrevious) = outcome
            if (authError != null) {
                onNotify(
                    text("readSettingError")
                        .replaceFirst("%s", text("sessionSettings"))
                        .replaceFirst("%s", friendlyError(authError))
                )
            } else if (appliedPrevious.length() == 0) {
                onNotify(text("sessionAllRejected"))
            } else {
                prefs.edit()
                    .putString("vg_lab_session_snapshot", appliedPrevious.toString())
                    .putBoolean("vg_lab_session_active", true)
                    .apply()
                sessionSettingsActive = true
                if (appliedPrevious.length() == GAME_SESSION_SETTINGS.size) {
                    onNotify(text("sessionStarted"))
                } else {
                    onNotify(
                        text("sessionPartialSuccess")
                            .replaceFirst("%s", "${appliedPrevious.length()}/${GAME_SESSION_SETTINGS.size}")
                    )
                }
            }
            sessionBusy = false
        }
    }

    fun applyRefreshProfileAsync() {
        if (refreshProfileActive || refreshBusy) return
        refreshBusy = true
        scope.launch {
            val (peakRes, minRes) = withContext(Dispatchers.IO) {
                backend.runShellCommandOutput("settings get system peak_refresh_rate") to
                    backend.runShellCommandOutput("settings get system min_refresh_rate")
            }
            if (peakRes.isFailure) {
                onNotify(text("readPeakError").replaceFirst("%s", friendlyError(peakRes.exceptionOrNull())))
                refreshBusy = false
                return@launch
            }
            if (minRes.isFailure) {
                onNotify(text("readMinError").replaceFirst("%s", friendlyError(minRes.exceptionOrNull())))
                refreshBusy = false
                return@launch
            }

            val previousPeak = peakRes.getOrNull()?.trim() ?: "null"
            val previousMin = minRes.getOrNull()?.trim() ?: "null"

            val (applied, peakRestored, minRestored) = withContext(Dispatchers.IO) {
                val ok = backend.runShellCommand(
                    "settings put system peak_refresh_rate $targetFps && settings put system min_refresh_rate $targetFps"
                )
                if (ok) {
                    Triple(true, true, true)
                } else {
                    val pRestored = backend.runShellCommand(restoreSettingCommand("system", "peak_refresh_rate", previousPeak))
                    val mRestored = backend.runShellCommand(restoreSettingCommand("system", "min_refresh_rate", previousMin))
                    Triple(false, pRestored, mRestored)
                }
            }

            if (applied) {
                prefs.edit()
                    .putString("vg_lab_previous_peak_refresh", previousPeak)
                    .putString("vg_lab_previous_min_refresh", previousMin)
                    .putBoolean("vg_lab_refresh_active", true)
                    .apply()
                refreshProfileActive = true
                onNotify(text("refreshApplied").replaceFirst("%s", targetFps.toString()))
            } else if (peakRestored && minRestored) {
                prefs.edit()
                    .remove("vg_lab_previous_peak_refresh")
                    .remove("vg_lab_previous_min_refresh")
                    .putBoolean("vg_lab_refresh_active", false)
                    .apply()
                refreshProfileActive = false
                onNotify(text("refreshApplyFailed"))
            } else {
                prefs.edit()
                    .putString("vg_lab_previous_peak_refresh", previousPeak)
                    .putString("vg_lab_previous_min_refresh", previousMin)
                    .putBoolean("vg_lab_refresh_active", true)
                    .apply()
                refreshProfileActive = true
                onNotify(text("refreshRollbackIncomplete"))
            }
            refreshBusy = false
        }
    }

    fun restoreRefreshProfileAsync() {
        if (refreshBusy) return
        val previousPeak = prefs.getString("vg_lab_previous_peak_refresh", null)
        val previousMin = prefs.getString("vg_lab_previous_min_refresh", null)
        if (previousPeak == null && previousMin == null) {
            prefs.edit().putBoolean("vg_lab_refresh_active", false).apply()
            refreshProfileActive = false
            onNotify(text("refreshNoSnapshot"))
            return
        }

        refreshBusy = true
        scope.launch {
            val restored = withContext(Dispatchers.IO) {
                val peakOk = previousPeak == null ||
                    backend.runShellCommand(restoreSettingCommand("system", "peak_refresh_rate", previousPeak))
                val minOk = previousMin == null ||
                    backend.runShellCommand(restoreSettingCommand("system", "min_refresh_rate", previousMin))
                peakOk && minOk
            }
            if (restored) {
                prefs.edit()
                    .remove("vg_lab_previous_peak_refresh")
                    .remove("vg_lab_previous_min_refresh")
                    .putBoolean("vg_lab_refresh_active", false)
                    .apply()
                refreshProfileActive = false
                onNotify(text("refreshRestored"))
            } else {
                onNotify(text("refreshRestoreFailed"))
            }
            refreshBusy = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(title = text("bannerTitle"), guideText = text("bannerGuide"))

        LabCard(
            icon = R.drawable.ic_lab_wifi,
            title = text("wifiTitle"),
            subtitle = text("wifiSubtitle"),
            colors = colors
        ) {
            when (val currentWifi = wifi) {
                is WifiStatus.Disconnected -> {
                    Text(
                        text = text("wifiDisconnected"),
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                }
                is WifiStatus.Connected -> {
                    val metricsText = buildList {
                        currentWifi.rssi?.let { add("RSSI $it dBm") }
                        currentWifi.frequencyMhz?.let { add("$it MHz") }
                        currentWifi.linkSpeedMbps?.let { add("$it Mbps") }
                    }.joinToString("  •  ")
                    Text(
                        text = metricsText.ifEmpty { text("wifiConnectedLimited") },
                        color = if (metricsText.isEmpty()) colors.muted else colors.text,
                        fontSize = 11.sp
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabButton(
                    label = text("refreshSignal"),
                    colors = colors,
                    modifier = Modifier.weight(1f),
                    onClick = { wifi = readWifiStatus(context) }
                )
                LabButton(
                    label = if (pingRunning) {
                        text("testing")
                    } else {
                        text("testPing")
                    },
                    colors = colors,
                    modifier = Modifier.weight(1f),
                    enabled = !pingRunning,
                    onClick = {
                        pingRunning = true
                        pingResult = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                backend.runShellCommandOutput("ping -c 4 -W 2 1.1.1.1")
                            }
                            pingResult = result.fold(
                                onSuccess = { it.lines().takeLast(2).joinToString(" ").ifBlank { text("pingCompleted") } },
                                onFailure = { "${text("pingFailed")}: ${friendlyError(it)}" }
                            )
                            pingRunning = false
                        }
                    }
                )
            }
            pingResult?.let {
                Text(text = it, color = colors.muted, fontSize = 10.5.sp)
            }
            Text(
                text = text("pingDescription"),
                color = colors.muted,
                fontSize = 10.sp
            )
        }

        LabCard(
            icon = R.drawable.ic_lab_refresh,
            title = text("refreshTitle"),
            subtitle = text("refreshSubtitle"),
            colors = colors
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                refreshOptions.forEach { fps ->
                    val selected = targetFps == fps
                    Text(
                        text = "$fps Hz",
                        color = if (selected) colors.accent else colors.text,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) colors.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                            .border(1.dp, if (selected) colors.accent else colors.cardBorder, RoundedCornerShape(9.dp))
                            .clickable(enabled = !refreshProfileActive && !refreshBusy) { targetFps = fps }
                            .padding(vertical = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            Text(
                text = if (refreshProfileActive) {
                    text("refreshActive")
                } else {
                    text("refreshInactive")
                },
                color = colors.muted,
                fontSize = 10.5.sp
            )
            LabButton(
                label = when {
                    refreshBusy -> text("working")
                    refreshProfileActive -> text("refreshRestore")
                    else -> text("refreshApply").replaceFirst("%s", targetFps.toString())
                },
                colors = colors,
                enabled = !refreshBusy,
                modifier = Modifier.fillMaxWidth(),
                onClick = { if (refreshProfileActive) restoreRefreshProfileAsync() else applyRefreshProfileAsync() }
            )
        }

        LabCard(
            icon = R.drawable.ic_lab_session,
            title = text("sessionTitle"),
            subtitle = text("sessionSubtitle"),
            colors = colors
        ) {
            Text(
                text = if (sessionSettingsActive) {
                    text("sessionPaused")
                } else {
                    text("sessionIdle")
                },
                color = colors.muted,
                fontSize = 10.5.sp
            )
            LabButton(
                label = when {
                    sessionBusy -> text("working")
                    sessionSettingsActive -> text("sessionRestore")
                    else -> text("sessionStart")
                },
                colors = colors,
                enabled = !sessionBusy,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (sessionSettingsActive) {
                        restoreSessionSettingsAsync()
                    } else {
                        startSessionSettingsAsync()
                    }
                }
            )
        }

        LabCard(
            icon = R.drawable.ic_lab_thermal,
            title = text("thermalTitle"),
            subtitle = text("thermalSubtitle"),
            colors = colors
        ) {
            val temperature = batteryTemp
            Text(
                text = if (temperature > 0) {
                    "${text("batteryTemperature")}: ${"%.1f".format(java.util.Locale.US, temperature)} °C"
                } else {
                    text("temperatureUnavailable")
                },
                color = colors.text,
                fontSize = 11.sp
            )
            Text(
                text = when (thermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> text("thermalNone")
                    PowerManager.THERMAL_STATUS_LIGHT -> text("thermalLight")
                    PowerManager.THERMAL_STATUS_MODERATE -> text("thermalModerate")
                    PowerManager.THERMAL_STATUS_SEVERE -> text("thermalSevere")
                    PowerManager.THERMAL_STATUS_CRITICAL,
                    PowerManager.THERMAL_STATUS_EMERGENCY,
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> text("thermalCritical")
                    else -> text("thermalUnavailable")
                },
                color = colors.muted,
                fontSize = 10.5.sp
            )
            LabButton(
                label = text("refreshTemperature"),
                colors = colors,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    batteryTemp = backend.getTelemetry().batteryTempC
                    thermalStatus = readThermalStatus(context)
                }
            )
        }
    }
}

@Composable
private fun LabCard(
    icon: Int,
    title: String,
    subtitle: String,
    colors: VanguardColors,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.cardBorder),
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
                Image(
                    painter = painterResource(icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.accent),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f))
                        .padding(8.dp)
                )
                Column {
                    Text(title, color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    Text(subtitle, color = colors.muted, fontSize = 10.5.sp)
                }
            }
            content()
        }
    }
}

@Composable
private fun LabButton(
    label: String,
    colors: VanguardColors,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent.copy(alpha = 0.16f),
            contentColor = colors.accent,
            disabledContainerColor = Color.White.copy(alpha = 0.04f),
            disabledContentColor = colors.muted
        )
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
