package com.lightkrusher.vanguard.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import com.lightkrusher.vanguard.model.TelemetryState
import com.lightkrusher.vanguard.model.TweakItem
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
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
    private val uiPrefs = context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    private val activeIds = prefs.getStringSet("active_tweaks", emptySet()).orEmpty().toMutableSet()
    private val logs = mutableListOf<String>()
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    private fun lang(): String = resolveEffectiveLang(
        uiPrefs.getString("vg_lang", "auto") ?: "auto",
        context.resources.configuration.locales[0]?.language ?: Locale.getDefault().language
    )

    private fun tr(key: String, a: String = "", b: String = ""): String = when (lang()) {
        "en" -> when (key) {
            "catalog_ready" -> "Catalog of $a tweaks ready ($b)."
            "shizuku_not_ready" -> "Shizuku is not ready ($a): $b"
            "shizuku_not_running" -> "Shizuku app is not running."
            "shizuku_requesting" -> "Requesting Shizuku permission..."
            "shizuku_granted" -> "Shizuku permission is active."
            "shizuku_missing" -> "Shizuku not found: $a"
            "preset_applied" -> "Preset $a applied ($b)."
            "restore_done" -> "Restore completed ($a commands)."
            else -> a
        }
        "ja" -> when (key) {
            "catalog_ready" -> "$a 個の最適化カタログ準備完了 ($b)。"
            "shizuku_not_ready" -> "Shizuku 未準備 ($a): $b"
            "shizuku_not_running" -> "Shizuku アプリが起動していません。"
            "shizuku_requesting" -> "Shizuku 権限をリクエスト中..."
            "shizuku_granted" -> "Shizuku 権限は有効です。"
            "shizuku_missing" -> "Shizuku が見つかりません: $a"
            "preset_applied" -> "プリセット $a を適用しました ($b)。"
            "restore_done" -> "復元完了 ($a コマンド)。"
            else -> a
        }
        "zh" -> when (key) {
            "catalog_ready" -> "$a 项优化目录已就绪 ($b)。"
            "shizuku_not_ready" -> "Shizuku 未就绪 ($a): $b"
            "shizuku_not_running" -> "Shizuku 应用尚未运行。"
            "shizuku_requesting" -> "正在请求 Shizuku 权限..."
            "shizuku_granted" -> "Shizuku 权限已激活。"
            "shizuku_missing" -> "未找到 Shizuku: $a"
            "preset_applied" -> "已应用预设 $a ($b)。"
            "restore_done" -> "还原完成 ($a 条命令)。"
            else -> a
        }
        "es" -> when (key) {
            "catalog_ready" -> "Catálogo de $a ajustes listo ($b)."
            "shizuku_not_ready" -> "Shizuku no está listo ($a): $b"
            "shizuku_not_running" -> "La app Shizuku no está en ejecución."
            "shizuku_requesting" -> "Solicitando permiso de Shizuku..."
            "shizuku_granted" -> "El permiso de Shizuku ya está activo."
            "shizuku_missing" -> "Shizuku no encontrado: $a"
            "preset_applied" -> "Perfil $a aplicado ($b)."
            "restore_done" -> "Restauración completa ($a comandos)."
            else -> a
        }
        "pt" -> when (key) {
            "catalog_ready" -> "Catálogo de $a ajustes pronto ($b)."
            "shizuku_not_ready" -> "Shizuku não está pronto ($a): $b"
            "shizuku_not_running" -> "O app Shizuku não está em execução."
            "shizuku_requesting" -> "Solicitando permissão do Shizuku..."
            "shizuku_granted" -> "Permissão do Shizuku já está ativa."
            "shizuku_missing" -> "Shizuku não encontrado: $a"
            "preset_applied" -> "Perfil $a aplicado ($b)."
            "restore_done" -> "Restauração concluída ($a comandos)."
            else -> a
        }
        "ru" -> when (key) {
            "catalog_ready" -> "Каталог из $a твиков готов ($b)."
            "shizuku_not_ready" -> "Shizuku не готов ($a): $b"
            "shizuku_not_running" -> "Приложение Shizuku не запущено."
            "shizuku_requesting" -> "Запрос разрешения Shizuku..."
            "shizuku_granted" -> "Разрешение Shizuku активно."
            "shizuku_missing" -> "Shizuku не найден: $a"
            "preset_applied" -> "Профиль $a применён ($b)."
            "restore_done" -> "Сброс завершён ($a команд)."
            else -> a
        }
        "fil" -> when (key) {
            "catalog_ready" -> "Handa na ang katalogo ng $a tweak ($b)."
            "shizuku_not_ready" -> "Hindi pa handa ang Shizuku ($a): $b"
            "shizuku_not_running" -> "Hindi tumatakbo ang Shizuku app."
            "shizuku_requesting" -> "Humihiling ng pahintulot sa Shizuku..."
            "shizuku_granted" -> "Aktibo ang pahintulot ng Shizuku."
            "shizuku_missing" -> "Hindi mahanap ang Shizuku: $a"
            "preset_applied" -> "Naipatupad ang preset na $a ($b)."
            "restore_done" -> "Tapos na ang pag-restore ($a command)."
            else -> a
        }
        "vi" -> when (key) {
            "catalog_ready" -> "Danh mục $a tinh chỉnh đã sẵn sàng ($b)."
            "shizuku_not_ready" -> "Shizuku chưa sẵn sàng ($a): $b"
            "shizuku_not_running" -> "Ứng dụng Shizuku chưa chạy."
            "shizuku_requesting" -> "Đang yêu cầu quyền Shizuku..."
            "shizuku_granted" -> "Quyền Shizuku đã được bật."
            "shizuku_missing" -> "Không tìm thấy Shizuku: $a"
            "preset_applied" -> "Đã áp dụng cấu hình $a ($b)."
            "restore_done" -> "Đã khôi phục xong ($a lệnh)."
            else -> a
        }
        else -> when (key) {
            "catalog_ready" -> "Katalog $a tweak siap ($b)."
            "shizuku_not_ready" -> "Shizuku belum siap ($a): $b"
            "shizuku_not_running" -> "Aplikasi Shizuku belum berjalan."
            "shizuku_requesting" -> "Meminta izin Shizuku..."
            "shizuku_granted" -> "Izin Shizuku sudah aktif."
            "shizuku_missing" -> "Shizuku tidak ditemukan: $a"
            "preset_applied" -> "Preset $a diterapkan ($b)."
            "restore_done" -> "Restore selesai ($a perintah)."
            else -> a
        }
    }

    init {
        addLog("INFO", tr("catalog_ready", "${VANGUARD_TWEAKS.size}", accessState()))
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
            addLog("WARN", tr("shizuku_not_ready", state, cmd))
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
            val proc = method.invoke(null, arrayOf("sh", "-c", "{ $cmd; } 2>&1"), null, null) as Process
            val out = BufferedReader(InputStreamReader(proc.inputStream)).readText().trim()
            val code = proc.waitFor()
            val detail = out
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
                addLog("WARN", tr("shizuku_not_running"))
            } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(1001)
                addLog("INFO", tr("shizuku_requesting"))
            } else {
                addLog("OK", tr("shizuku_granted"))
            }
        } catch (t: Throwable) {
            addLog("ERR", tr("shizuku_missing", "${t.message}"))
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

    override fun applyPreset(preset: String): Result<Set<String>> = runCatching {
        val target = PRESET_TWEAK_IDS[preset]
            ?: error("Unknown preset: $preset")
        val failedIds = mutableListOf<String>()
VANGUARD_TWEAKS.forEach { def ->
val shouldEnable = def.id in target
if (shouldEnable && def.id !in activeIds) {
if (execShell(def.enableCmd).first) activeIds.add(def.id) else failedIds.add(def.id)
} else if (!shouldEnable && def.id in activeIds) {
if (execShell(def.disableCmd).first) activeIds.remove(def.id) else failedIds.add(def.id)
}
}
saveActive()
require(failedIds.isEmpty()) {
    "Could not apply tweaks: ${failedIds.joinToString()}"
}
addLog("INFO", tr("preset_applied", preset, "${activeIds.size}/${VANGUARD_TWEAKS.size}"))
activeIds.toSet()
}
override fun restoreAll(): Int {
var restored = 0
VANGUARD_TWEAKS.forEach { def ->
if (execShell(def.disableCmd).first) {
restored += 1
activeIds.remove(def.id)
}
}
saveActive()
addLog("INFO", tr("restore_done", "$restored"))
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
val knownIds = VANGUARD_TWEAKS.mapTo(mutableSetOf()) { it.id }
val unknownIds = wanted - knownIds
require(unknownIds.isEmpty()) { "Unknown tweak IDs: ${unknownIds.sorted().joinToString()}" }
val failedIds = mutableListOf<String>()
VANGUARD_TWEAKS.forEach { def ->
if (def.id in wanted) {
if (execShell(def.enableCmd).first) activeIds.add(def.id) else failedIds.add(def.id)
} else if (def.id in activeIds) {
if (execShell(def.disableCmd).first) activeIds.remove(def.id) else failedIds.add(def.id)
}
}
saveActive()
require(failedIds.isEmpty()) {
    "Could not apply tweaks: ${failedIds.joinToString()}"
}
activeIds.toSet()
}
override fun clearLogs() {
synchronized(logs) { logs.clear() }
}
override fun runShellCommand(command: String): Boolean = execShell(command).first
override fun runShellCommandOutput(command: String): Result<String> {
val (success, output) = execShell(command)
return if (success) {
    Result.success(output)
} else {
    Result.failure(IllegalStateException(output))
}
}
}
