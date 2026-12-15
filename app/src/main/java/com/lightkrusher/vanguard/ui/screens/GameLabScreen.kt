package com.lightkrusher.vanguard.ui.screens

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.net.wifi.WifiManager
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
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import com.lightkrusher.vanguard.ui.theme.VanguardColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private data class WifiSnapshot(
    val rssi: Int,
    val frequencyMhz: Int,
    val linkSpeedMbps: Int
)

private val GAME_SESSION_SETTINGS = listOf(
    "low_power_trigger_level",
    "dynamic_power_savings_enabled",
    "adaptive_battery_management_enabled",
    "automatic_power_save_mode",
    "master_sync_enabled",
    "wifi_scan_always_enabled",
    "ble_scan_always_enabled"
)

@Suppress("DEPRECATION")
private fun readWifiSnapshot(context: Context): WifiSnapshot? {
    val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        ?: return null
    val info = wifiManager.connectionInfo ?: return null
    if (info.networkId == -1) return null
    return WifiSnapshot(
        rssi = info.rssi,
        frequencyMhz = info.frequency,
        linkSpeedMbps = info.linkSpeed
    )
}

private fun restoreSettingCommand(namespace: String, key: String, value: String): String {
    return if (value.matches(Regex("""\d+(\.\d+)?"""))) {
        "settings put $namespace $key $value"
    } else {
        "settings delete $namespace $key"
    }
}

private fun readThermalStatus(context: Context): Int? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return null
    return powerManager.currentThermalStatus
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
    var wifi by remember { mutableStateOf(readWifiSnapshot(context)) }
    var pingRunning by remember { mutableStateOf(false) }
    var pingResult by remember { mutableStateOf<String?>(null) }
    var targetFps by remember { mutableIntStateOf(60) }
    var refreshProfileActive by remember {
        mutableStateOf(prefs.getBoolean("vg_lab_refresh_active", false))
    }
    var sessionSettingsActive by remember {
        mutableStateOf(prefs.getBoolean("vg_lab_session_active", false))
    }
    var batteryTemp by remember { mutableStateOf(backend.getTelemetry().batteryTempC) }
    var thermalStatus by remember { mutableStateOf(readThermalStatus(context)) }

    fun restoreSessionSettings(): Boolean {
        val snapshot = prefs.getString("vg_lab_session_snapshot", null)
            ?: return false
        val previousValues = runCatching { JSONObject(snapshot) }
            .getOrElse {
                onNotify(text("readSettingError").replaceFirst("%s", text("sessionSettings")).replaceFirst("%s", it.message ?: ""))
                return false
            }
        val restoreCommands = GAME_SESSION_SETTINGS.map { key ->
            val value = previousValues.optString(key, "null")
            restoreSettingCommand("global", key, value)
        }
        var restored = true
        restoreCommands.forEach { command ->
            if (!backend.runShellCommand(command)) restored = false
        }
        if (!restored) {
            onNotify(text("sessionRestoreFailed"))
            return false
        }

        prefs.edit()
            .remove("vg_lab_session_snapshot")
            .putBoolean("vg_lab_session_active", false)
            .apply()
        sessionSettingsActive = false
        return true
    }

    fun startSessionSettings() {
        if (sessionSettingsActive) return
        val previousValues = JSONObject()
        GAME_SESSION_SETTINGS.forEach { key ->
            val value = backend.runShellCommandOutput("settings get global $key")
                .getOrElse {
                    onNotify(text("readSettingError").replaceFirst("%s", key).replaceFirst("%s", it.message ?: ""))
                    return
                }.trim()
            previousValues.put(key, value)
        }

        prefs.edit()
            .putString("vg_lab_session_snapshot", previousValues.toString())
            .putBoolean("vg_lab_session_active", true)
            .apply()
        sessionSettingsActive = true
        val applied = backend.runShellCommand(
            GAME_SESSION_SETTINGS.joinToString(" && ") { "settings put global $it 0" }
        )
        if (!applied) {
            val rollbackSucceeded = restoreSessionSettings()
            onNotify(
                if (rollbackSucceeded) {
                    text("sessionPartiallyRejected")
                } else {
                    text("sessionRollbackIncomplete")
                }
            )
            return
        }

        onNotify(text("sessionStarted"))
    }

    fun applyRefreshProfile() {
        if (refreshProfileActive) return
        val previousPeak = backend.runShellCommandOutput("settings get system peak_refresh_rate")
            .getOrElse {
                onNotify(text("readPeakError").replaceFirst("%s", it.message ?: ""))
                return
            }.trim()
        val previousMin = backend.runShellCommandOutput("settings get system min_refresh_rate")
            .getOrElse {
                onNotify(text("readMinError").replaceFirst("%s", it.message ?: ""))
                return
            }.trim()

        prefs.edit()
            .putString("vg_lab_previous_peak_refresh", previousPeak)
            .putString("vg_lab_previous_min_refresh", previousMin)
            .putBoolean("vg_lab_refresh_active", true)
            .apply()
        refreshProfileActive = true

        val applied = backend.runShellCommand(
            "settings put system peak_refresh_rate $targetFps && settings put system min_refresh_rate $targetFps"
        )
        if (!applied) {
            val peakRestored = backend.runShellCommand(restoreSettingCommand("system", "peak_refresh_rate", previousPeak))
            val minRestored = backend.runShellCommand(restoreSettingCommand("system", "min_refresh_rate", previousMin))
            if (peakRestored && minRestored) {
                prefs.edit()
                    .remove("vg_lab_previous_peak_refresh")
                    .remove("vg_lab_previous_min_refresh")
                    .putBoolean("vg_lab_refresh_active", false)
                    .apply()
                refreshProfileActive = false
                onNotify(text("refreshApplyFailed"))
            } else {
                onNotify(text("refreshRollbackIncomplete"))
            }
            return
        }

        onNotify(text("refreshApplied").replaceFirst("%s", targetFps.toString()))
    }

    fun restoreRefreshProfile() {
        val previousPeak = prefs.getString("vg_lab_previous_peak_refresh", null)
        val previousMin = prefs.getString("vg_lab_previous_min_refresh", null)
        if (previousPeak == null || previousMin == null) {
            onNotify(text("refreshNoSnapshot"))
            return
        }

        val peakRestored = backend.runShellCommand(restoreSettingCommand("system", "peak_refresh_rate", previousPeak))
        val minRestored = backend.runShellCommand(restoreSettingCommand("system", "min_refresh_rate", previousMin))
        val restored = peakRestored && minRestored
        if (!restored) {
            onNotify(text("refreshRestoreFailed"))
            return
        }

        prefs.edit()
            .remove("vg_lab_previous_peak_refresh")
            .remove("vg_lab_previous_min_refresh")
            .putBoolean("vg_lab_refresh_active", false)
            .apply()
        refreshProfileActive = false
        onNotify(text("refreshRestored"))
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
            val currentWifi = wifi
            if (currentWifi == null) {
                Text(
                    text = text("wifiDisconnected"),
                    color = colors.muted,
                    fontSize = 11.sp
                )
            } else {
                Text(
                    text = "RSSI ${currentWifi.rssi} dBm  •  ${currentWifi.frequencyMhz} MHz  •  ${currentWifi.linkSpeedMbps} Mbps",
                    color = colors.text,
                    fontSize = 11.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabButton(
                    label = text("refreshSignal"),
                    colors = colors,
                    modifier = Modifier.weight(1f),
                    onClick = { wifi = readWifiSnapshot(context) }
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
                                onFailure = { "${text("pingFailed")}: ${it.message}" }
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
                listOf(30, 60, 90, 120).forEach { fps ->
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
                            .clickable(enabled = !refreshProfileActive) { targetFps = fps }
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
                label = if (refreshProfileActive) {
                    text("refreshRestore")
                } else {
                    text("refreshApply").replaceFirst("%s", targetFps.toString())
                },
                colors = colors,
                modifier = Modifier.fillMaxWidth(),
                onClick = { if (refreshProfileActive) restoreRefreshProfile() else applyRefreshProfile() }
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
                label = if (sessionSettingsActive) {
                    text("sessionRestore")
                } else {
                    text("sessionStart")
                },
                colors = colors,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (sessionSettingsActive) {
                        if (restoreSessionSettings()) {
                            onNotify(text("sessionRestored"))
                        }
                    } else {
                        startSessionSettings()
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
