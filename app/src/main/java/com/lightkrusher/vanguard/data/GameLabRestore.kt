package com.lightkrusher.vanguard.data

import android.content.Context
import org.json.JSONObject

internal val GAME_SESSION_SETTINGS = listOf(
    "low_power_trigger_level",
    "dynamic_power_savings_enabled",
    "adaptive_battery_management_enabled",
    "automatic_power_save_mode",
    "wifi_scan_always_enabled",
    "ble_scan_always_enabled"
)

internal fun restoreSettingCommand(namespace: String, key: String, value: String): String {
    return if (value.matches(Regex("""-?\d+(\.\d+)?"""))) {
        "settings put $namespace $key $value"
    } else {
        "settings delete $namespace $key"
    }
}

internal data class GameLabRestoreResult(val restored: Int, val attempted: Int)

internal fun restoreSavedGameLabSettings(
    context: Context,
    backend: VanguardBackend
): GameLabRestoreResult {
    val prefs = context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    var restored = 0
    var attempted = 0

    val sessionSnapshot = prefs.getString("vg_lab_session_snapshot", null)
    if (sessionSnapshot != null || prefs.getBoolean("vg_lab_session_active", false)) {
        val values = sessionSnapshot?.let { runCatching { JSONObject(it) }.getOrNull() }
        val keysToRestore = values?.keys()?.asSequence()?.toList()?.takeIf { it.isNotEmpty() }
            ?: GAME_SESSION_SETTINGS
        val sessionCommands = keysToRestore.mapNotNull { key ->
            values?.let { restoreSettingCommand("global", key, it.optString(key, "null")) }
        }
        attempted += sessionCommands.size
        val sessionRestored = sessionCommands.count { command ->
            backend.runShellCommand(command)
        }
        restored += sessionRestored
        if (sessionRestored == sessionCommands.size) {
            prefs.edit()
                .remove("vg_lab_session_snapshot")
                .putBoolean("vg_lab_session_active", false)
                .apply()
        }
    }

    val previousPeak = prefs.getString("vg_lab_previous_peak_refresh", null)
    val previousMin = prefs.getString("vg_lab_previous_min_refresh", null)
    if (previousPeak != null || previousMin != null || prefs.getBoolean("vg_lab_refresh_active", false)) {
        val refreshCommands = buildList {
            if (previousPeak != null) add(restoreSettingCommand("system", "peak_refresh_rate", previousPeak))
            if (previousMin != null) add(restoreSettingCommand("system", "min_refresh_rate", previousMin))
        }
        attempted += refreshCommands.size
        val refreshRestored = refreshCommands.count { backend.runShellCommand(it) }
        restored += refreshRestored
        if (refreshRestored == refreshCommands.size) {
            prefs.edit()
                .remove("vg_lab_previous_peak_refresh")
                .remove("vg_lab_previous_min_refresh")
                .putBoolean("vg_lab_refresh_active", false)
                .apply()
        }
    }

    return GameLabRestoreResult(restored, attempted)
}
