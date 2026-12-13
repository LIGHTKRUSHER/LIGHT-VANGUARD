package com.lightkrusher.vanguard.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import com.lightkrusher.vanguard.model.TelemetryState
import com.lightkrusher.vanguard.model.TweakItem
import org.json.JSONArray
import org.json.JSONObject
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ShizukuVanguardBackend(private val context: Context) : VanguardBackend {
    private val prefs = context.getSharedPreferences("vanguard_state", Context.MODE_PRIVATE)
    private val activeIds = prefs.getStringSet("active_tweaks", emptySet()).orEmpty().toMutableSet()
    private val logs = mutableListOf<String>()
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    init {
        addLog("INFO", "Katalog ${VANGUARD_TWEAKS.size} tweak siap (${accessState()}).")
    }

    private fun addLog(tag: String, message: String) {
        synchronized(logs) {
            logs.add(0, "[${timeFmt.format(Date())}] [$tag] $message")
            if (logs.size > 120) logs.removeAt(logs.lastIndex)
        }
    }

    private fun saveActive() {
        prefs.edit().putStringSet("active_tweaks", activeIds.toSet()).apply()
    }

    private fun accessState(): String = try {
        if (!Shizuku.pingBinder()) {
            "SHIZUKU_NOT_RUNNING"
        } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            "SHIZUKU_READY"
        } else {
            "PERMISSION_REQUIRED"
        }
    } catch (_: Throwable) {
        "SHIZUKU_NOT_RUNNING"
    }

    private fun execShell(cmd: String): Pair<Boolean, String> {
        val state = accessState()
        if (state != "SHIZUKU_READY") {
            addLog("WARN", "Shizuku belum siap ($state): $cmd")
            return false to state
        }
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            val proc = method.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
            val out = BufferedReader(InputStreamReader(proc.inputStream)).readText().trim()
            val err = BufferedReader(InputStreamReader(proc.errorStream)).readText().trim()
            val code = proc.waitFor()
            val detail = listOf(out, err).filter { it.isNotEmpty() }.joinToString(" | ")
            if (code == 0) {
                addLog("OK", if (detail.isEmpty()) cmd else "$cmd -> $detail")
                true to detail
            } else {
                addLog("ERR", "exit=$code: $cmd ${if (detail.isNotEmpty()) "($detail)" else ""}")
                false to detail
            }
        } catch (t: Throwable) {
            addLog("ERR", "${t.javaClass.simpleName}: ${t.message}")
            false to (t.message ?: "error")
        }
    }

    override fun getCatalog(): List<TweakItem> =
        VANGUARD_TWEAKS.map { it.toModel(it.id in activeIds) }

    override fun getTelemetry(): TelemetryState {
        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempTenths = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = (batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mem)
        val totalMb = mem.totalMem / 1_048_576L
        val usedMb = ((mem.totalMem - mem.availMem).coerceAtLeast(0L)) / 1_048_576L
        val ramPct = if (totalMb > 0L) ((usedMb * 100L) / totalMb).toInt() else 0

        return TelemetryState(
            batteryTempC = tempTenths / 10.0,
            batteryLevel = (level * 100) / scale,
            ramPercent = ramPct,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            cpuLoadPercent = -1,
            gpuLoadPercent = -1,
            accessState = accessState()
        )
    }

    override fun getLogs(): List<String> = synchronized(logs) { logs.toList() }

    override fun getInstalledApps(): List<String> = try {
        context.packageManager.getInstalledApplications(0)
            .map { it.packageName }
            .sorted()
    } catch (_: Throwable) {
        emptyList()
    }

    override fun requestShizukuPermission() {
        try {
            if (!Shizuku.pingBinder()) {
                addLog("WARN", "Aplikasi Shizuku belum berjalan.")
            } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(1001)
                addLog("INFO", "Meminta izin Shizuku...")
            } else {
                addLog("OK", "Izin Shizuku sudah aktif.")
            }
        } catch (t: Throwable) {
            addLog("ERR", "Shizuku tidak ditemukan: ${t.message}")
        }
    }

    override fun toggleTweak(id: String, active: Boolean): Boolean {
        val def = VANGUARD_TWEAKS.firstOrNull { it.id == id } ?: return false
        val (ok, _) = execShell(if (active) def.enableCmd else def.disableCmd)
        if (ok) {
            if (active) activeIds.add(id) else activeIds.remove(id)
            saveActive()
        }
        return ok
    }

    override fun applyPreset(preset: String): Set<String> {
        val target = PRESET_TWEAK_IDS[preset] ?: return activeIds.toSet()
        VANGUARD_TWEAKS.forEach { def ->
            val shouldEnable = def.id in target
            if (shouldEnable && def.id !in activeIds) {
                if (execShell(def.enableCmd).first) activeIds.add(def.id)
            } else if (!shouldEnable && def.id in activeIds) {
                if (execShell(def.disableCmd).first) activeIds.remove(def.id)
            }
        }
        saveActive()
        addLog("INFO", "Preset $preset diterapkan (${activeIds.size}/${VANGUARD_TWEAKS.size}).")
        return activeIds.toSet()
    }

    override fun restoreAll(): Int {
        var restored = 0
        VANGUARD_TWEAKS.forEach { def ->
            if (execShell(def.disableCmd).first) restored += 1
        }
        activeIds.clear()
        saveActive()
        addLog("INFO", "Restore selesai ($restored perintah).")
        return restored
    }

    override fun exportPresetJson(profileName: String): String {
        val arr = JSONArray()
        activeIds.sorted().forEach { arr.put(it) }
        return JSONObject()
            .put("app", "LIGHT Vanguard")
            .put("profile", profileName)
            .put("activeTweaks", arr)
            .toString(2)
    }

    override fun importPresetJson(rawJson: String): Result<Set<String>> = runCatching {
        val obj = JSONObject(rawJson)
        val arr = obj.getJSONArray("activeTweaks")
        val wanted = buildSet {
            for (i in 0 until arr.length()) add(arr.getString(i))
        }
        VANGUARD_TWEAKS.forEach { def ->
            if (def.id in wanted) {
                if (execShell(def.enableCmd).first) activeIds.add(def.id)
            } else if (def.id in activeIds) {
                if (execShell(def.disableCmd).first) activeIds.remove(def.id)
            }
        }
        saveActive()
        activeIds.toSet()
    }

    override fun clearLogs() {
        synchronized(logs) { logs.clear() }
    }

    override fun runShellCommand(command: String) {
        execShell(command)
    }
}
