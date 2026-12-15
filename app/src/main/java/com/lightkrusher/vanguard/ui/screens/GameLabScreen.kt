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
    val isIndonesian = langCode == "id"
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
                onNotify("Could not read the saved game-session settings: ${it.message}")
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
            onNotify(if (isIndonesian) "Pemulihan pengaturan sesi gagal; periksa tab Logs." else "Session settings restore failed; check Logs.")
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
                    onNotify("Could not read $key: ${it.message}")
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
                    if (isIndonesian) "Sebagian pengaturan sesi ditolak ROM; nilai awal dipulihkan." else "The ROM rejected some session settings; previous values were restored."
                } else {
                    if (isIndonesian) "Pemulihan tidak lengkap; coba pulihkan lagi dan periksa tab Logs." else "Restore was incomplete; try again and check Logs."
                }
            )
            return
        }

        onNotify(if (isIndonesian) "Mode sesi aktif. Pulihkan pengaturan setelah bermain." else "Session mode is active. Restore settings after playing.")
    }

    fun applyRefreshProfile() {
        if (refreshProfileActive) return
        val previousPeak = backend.runShellCommandOutput("settings get system peak_refresh_rate")
            .getOrElse {
                onNotify("Could not read the current peak refresh rate: ${it.message}")
                return
            }.trim()
        val previousMin = backend.runShellCommandOutput("settings get system min_refresh_rate")
            .getOrElse {
                onNotify("Could not read the current minimum refresh rate: ${it.message}")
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
                onNotify(if (isIndonesian) "Batas refresh rate gagal; nilai awal dipulihkan." else "Refresh cap failed; previous values were restored.")
            } else {
                onNotify(if (isIndonesian) "Batas gagal diterapkan dan pemulihan belum lengkap; gunakan Pulihkan." else "Apply failed and restore was incomplete; use Restore.")
            }
            return
        }

        onNotify(if (isIndonesian) "Profil refresh $targetFps Hz diterapkan." else "$targetFps Hz refresh profile applied.")
    }

    fun restoreRefreshProfile() {
        val previousPeak = prefs.getString("vg_lab_previous_peak_refresh", null)
        val previousMin = prefs.getString("vg_lab_previous_min_refresh", null)
        if (previousPeak == null || previousMin == null) {
            onNotify(if (isIndonesian) "Data pemulihan refresh rate tidak ditemukan." else "Refresh restore data was not found.")
            return
        }

        val peakRestored = backend.runShellCommand(restoreSettingCommand("system", "peak_refresh_rate", previousPeak))
        val minRestored = backend.runShellCommand(restoreSettingCommand("system", "min_refresh_rate", previousMin))
        val restored = peakRestored && minRestored
        if (!restored) {
            onNotify(if (isIndonesian) "Pemulihan refresh rate gagal; periksa tab Logs." else "Refresh restore failed; check Logs.")
            return
        }

        prefs.edit()
            .remove("vg_lab_previous_peak_refresh")
            .remove("vg_lab_previous_min_refresh")
            .putBoolean("vg_lab_refresh_active", false)
            .apply()
        refreshProfileActive = false
        onNotify(if (isIndonesian) "Nilai refresh rate awal dipulihkan." else "Previous refresh values restored.")
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = if (isIndonesian) "GAME LAB • Fitur Eksperimental" else "GAME LAB • Experimental Tools",
            guideText = if (isIndonesian) {
                "Fitur baru ini terpisah dari kontrol yang sudah ada dan hanya berjalan saat kamu menekannya."
            } else {
                "These additions are separate from existing controls and only run when you tap them."
            }
        )

        LabCard(
            icon = R.drawable.ic_lab_wifi,
            title = if (isIndonesian) "Diagnostik Wi-Fi" else "Wi-Fi Diagnostics",
            subtitle = if (isIndonesian) "Sinyal, frekuensi, dan uji latensi jaringan" else "Signal, frequency, and network latency test",
            colors = colors
        ) {
            val currentWifi = wifi
            if (currentWifi == null) {
                Text(
                    text = if (isIndonesian) "Tidak tersambung ke jaringan Wi-Fi." else "Not connected to Wi-Fi.",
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
                    label = if (isIndonesian) "Perbarui sinyal" else "Refresh signal",
                    colors = colors,
                    modifier = Modifier.weight(1f),
                    onClick = { wifi = readWifiSnapshot(context) }
                )
                LabButton(
                    label = if (pingRunning) {
                        if (isIndonesian) "Menguji…" else "Testing…"
                    } else {
                        if (isIndonesian) "Uji ping" else "Test ping"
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
                                onSuccess = { it.lines().takeLast(2).joinToString(" ").ifBlank { "Ping completed." } },
                                onFailure = { "${if (isIndonesian) "Uji ping gagal" else "Ping test failed"}: ${it.message}" }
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
                text = if (isIndonesian) {
                    "Tes ping memakai Shizuku ke 1.1.1.1; tidak berjalan di latar belakang."
                } else {
                    "The ping test uses Shizuku to reach 1.1.1.1 and does not run in the background."
                },
                color = colors.muted,
                fontSize = 10.sp
            )
        }

        LabCard(
            icon = R.drawable.ic_lab_refresh,
            title = if (isIndonesian) "Profil Refresh Game" else "Game Refresh Profile",
            subtitle = if (isIndonesian) "Batasi refresh rate sementara sesuai target FPS" else "Temporarily match display refresh to an FPS target",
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
                    if (isIndonesian) "Profil aktif; gunakan Pulihkan untuk mengembalikan nilai awal." else "Profile active; use Restore to return to the previous values."
                } else {
                    if (isIndonesian) "Simpan nilai awal, lalu pulihkan secara manual setelah bermain." else "Saves the original values; restore manually after playing."
                },
                color = colors.muted,
                fontSize = 10.5.sp
            )
            LabButton(
                label = if (refreshProfileActive) {
                    if (isIndonesian) "Pulihkan refresh rate" else "Restore refresh rate"
                } else {
                    if (isIndonesian) "Terapkan $targetFps Hz" else "Apply $targetFps Hz"
                },
                colors = colors,
                modifier = Modifier.fillMaxWidth(),
                onClick = { if (refreshProfileActive) restoreRefreshProfile() else applyRefreshProfile() }
            )
        }

        LabCard(
            icon = R.drawable.ic_lab_refresh,
            title = if (isIndonesian) "Kontrol Sesi Game" else "Game Session Controls",
            subtitle = if (isIndonesian) "Simpan lalu pulihkan pengaturan otomatis sistem" else "Save and restore automatic system settings",
            colors = colors
        ) {
            Text(
                text = if (sessionSettingsActive) {
                    if (isIndonesian) {
                        "Sync akun, pemindaian Wi-Fi/Bluetooth latar, dan pemicu hemat baterai otomatis sedang dijeda."
                    } else {
                        "Account sync, background Wi-Fi/Bluetooth scans, and automatic battery-saver triggers are paused."
                    }
                } else {
                    if (isIndonesian) {
                        "Saat dimulai, nilai saat ini disimpan. Ini dapat menunda email, kontak, dan sinkronisasi sampai dipulihkan."
                    } else {
                        "Starting saves current values. This may delay email, contacts, and sync until settings are restored."
                    }
                },
                color = colors.muted,
                fontSize = 10.5.sp
            )
            LabButton(
                label = if (sessionSettingsActive) {
                    if (isIndonesian) "Pulihkan pengaturan sesi" else "Restore session settings"
                } else {
                    if (isIndonesian) "Mulai mode sesi" else "Start session mode"
                },
                colors = colors,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (sessionSettingsActive) {
                        if (restoreSessionSettings()) {
                            onNotify(if (isIndonesian) "Pengaturan sistem awal dipulihkan." else "Previous system settings restored.")
                        }
                    } else {
                        startSessionSettings()
                    }
                }
            )
        }

        LabCard(
            icon = R.drawable.ic_lab_thermal,
            title = if (isIndonesian) "Status Thermal Android" else "Android Thermal Status",
            subtitle = if (isIndonesian) "Status sistem dan suhu baterai aktual" else "System thermal state and actual battery temperature",
            colors = colors
        ) {
            val temperature = batteryTemp
            Text(
                text = if (temperature > 0) {
                    "${if (isIndonesian) "Suhu baterai" else "Battery temperature"}: ${"%.1f".format(java.util.Locale.US, temperature)} °C"
                } else {
                    if (isIndonesian) "Data suhu baterai belum tersedia." else "Battery temperature is not available."
                },
                color = colors.text,
                fontSize = 11.sp
            )
            Text(
                text = when (thermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> if (isIndonesian) "Sistem melaporkan kondisi thermal normal." else "The system reports normal thermal conditions."
                    PowerManager.THERMAL_STATUS_LIGHT -> if (isIndonesian) "Sistem mendeteksi beban thermal ringan." else "The system reports light thermal load."
                    PowerManager.THERMAL_STATUS_MODERATE -> if (isIndonesian) "Sistem mendeteksi beban thermal sedang." else "The system reports moderate thermal load."
                    PowerManager.THERMAL_STATUS_SEVERE -> if (isIndonesian) "Beban thermal tinggi; pertimbangkan jeda atau kurangi beban game." else "High thermal load; consider taking a break or reducing game load."
                    PowerManager.THERMAL_STATUS_CRITICAL,
                    PowerManager.THERMAL_STATUS_EMERGENCY,
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> if (isIndonesian) "Kondisi thermal kritis; hentikan sesi dan biarkan perangkat mendingin." else "Critical thermal state; stop the session and let the device cool."
                    else -> if (isIndonesian) "Status thermal sistem tidak tersedia pada versi Android ini." else "System thermal status is not available on this Android version."
                },
                color = colors.muted,
                fontSize = 10.5.sp
            )
            LabButton(
                label = if (isIndonesian) "Perbarui suhu" else "Refresh temperature",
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
