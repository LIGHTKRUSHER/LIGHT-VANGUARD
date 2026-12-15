package com.lightkrusher.vanguard.update

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

internal data class ReleaseUpdate(
    val version: String,
    val pageUrl: String,
    val apkUrl: String,
    val notesBody: String
)

internal data class UpdateDialogCopy(
    val title: String,
    val available: String,
    val download: String,
    val later: String,
    val fallbackNotes: String,
    val openFailed: String
)

internal fun updateDialogCopy(language: String): UpdateDialogCopy = when (language) {
    "id" -> UpdateDialogCopy(
        "Pembaruan tersedia",
        "LIGHT Vanguard versi %s sudah tersedia.",
        "Unduh APK",
        "Nanti",
        "Belum ada catatan pembaruan.",
        "Tidak dapat membuka tautan unduhan."
    )
    "fil" -> UpdateDialogCopy(
        "May update na",
        "Available na ang LIGHT Vanguard version %s.",
        "I-download ang APK",
        "Mamaya na",
        "Wala pang tala ng mga pagbabago.",
        "Hindi mabuksan ang download link."
    )
    "vi" -> UpdateDialogCopy(
        "Có bản cập nhật",
        "LIGHT Vanguard phiên bản %s đã có sẵn.",
        "Tải APK",
        "Để sau",
        "Chưa có ghi chú cập nhật.",
        "Không thể mở liên kết tải xuống."
    )
    "ja" -> UpdateDialogCopy(
        "アップデートがあります",
        "LIGHT Vanguard バージョン %s が利用可能です。",
        "APK をダウンロード",
        "後で",
        "更新内容はありません。",
        "ダウンロードリンクを開けません。"
    )
    "zh" -> UpdateDialogCopy(
        "发现新版本",
        "LIGHT Vanguard %s 现已推出。",
        "下载 APK",
        "稍后",
        "暂无更新说明。",
        "无法打开下载链接。"
    )
    "es" -> UpdateDialogCopy(
        "Actualización disponible",
        "LIGHT Vanguard versión %s ya está disponible.",
        "Descargar APK",
        "Más tarde",
        "Aún no hay notas de actualización.",
        "No se pudo abrir el enlace de descarga."
    )
    "pt" -> UpdateDialogCopy(
        "Atualização disponível",
        "LIGHT Vanguard versão %s já está disponível.",
        "Baixar APK",
        "Depois",
        "Ainda não há notas da atualização.",
        "Não foi possível abrir o link de download."
    )
    "ru" -> UpdateDialogCopy(
        "Доступно обновление",
        "Доступна версия LIGHT Vanguard %s.",
        "Скачать APK",
        "Позже",
        "Примечания к обновлению пока отсутствуют.",
        "Не удалось открыть ссылку для скачивания."
    )
    else -> UpdateDialogCopy(
        "Update available",
        "LIGHT Vanguard version %s is available.",
        "Download APK",
        "Later",
        "No release notes are available yet.",
        "Could not open the download link."
    )
}

internal fun releaseNotesFor(body: String, language: String, fallback: String): String {
    val escapedLanguage = Regex.escape(language)
    val section = Regex(
        """<!--\s*update-notes:$escapedLanguage\s*-->(.*?)<!--\s*/update-notes:$escapedLanguage\s*-->""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    ).find(body)?.groupValues?.get(1)?.trim()
    return section?.takeIf { it.isNotEmpty() } ?: fallback
}

internal fun isNewerVersion(current: String, candidate: String): Boolean {
    fun parts(value: String): List<Int>? {
        val normalized = value.trim().removePrefix("v").substringBefore('-')
        val items = normalized.split('.')
        if (items.isEmpty() || items.any { it.toIntOrNull() == null }) return null
        return items.map { it.toInt() }
    }

    val currentParts = parts(current) ?: return false
    val candidateParts = parts(candidate) ?: return false
    for (index in 0 until maxOf(currentParts.size, candidateParts.size)) {
        val currentPart = currentParts.getOrElse(index) { 0 }
        val candidatePart = candidateParts.getOrElse(index) { 0 }
        if (candidatePart != currentPart) return candidatePart > currentPart
    }
    return false
}

internal fun checkLatestRelease(
    currentVersion: String
): ReleaseUpdate? {
    val connection = (URL("https://api.github.com/repos/LIGHTKRUSHER/LIGHT-VANGUARD/releases/latest")
        .openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        setRequestProperty("User-Agent", "LIGHT-Vanguard-Android")
    }

    try {
        val responseCode = connection.responseCode
        if (responseCode !in 200..299) {
            throw IOException("GitHub release check returned HTTP $responseCode")
        }
        val response = connection.inputStream.bufferedReader().use { it.readText() }
        val release = JSONObject(response)
        val tag = release.optString("tag_name")
        if (!isNewerVersion(currentVersion, tag)) return null

        val pageUrl = release.optString("html_url")
        if (!pageUrl.startsWith("https://github.com/LIGHTKRUSHER/LIGHT-VANGUARD/releases/")) {
            throw IOException("Unexpected GitHub release URL")
        }
        val assets = release.optJSONArray("assets") ?: throw IOException("Release has no assets")
        val apkUrl = (0 until assets.length())
            .map { assets.getJSONObject(it) }
            .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
            ?.optString("browser_download_url")
            ?: throw IOException("Release APK was not found")
        if (!apkUrl.startsWith("https://github.com/LIGHTKRUSHER/LIGHT-VANGUARD/releases/download/")) {
            throw IOException("Unexpected APK download URL")
        }

        return ReleaseUpdate(
            version = tag.removePrefix("v"),
            pageUrl = pageUrl,
            apkUrl = apkUrl,
            notesBody = release.optString("body")
        )
    } finally {
        connection.disconnect()
    }
}

internal fun logUpdateCheckFailure(error: Exception) {
    Log.w("VanguardUpdate", "Could not check for app updates", error)
}

internal const val UPDATE_CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L

internal fun shouldCheckForUpdate(context: Context, now: Long = System.currentTimeMillis()): Boolean {
    val prefs = context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    val lastCheck = prefs.getLong("vg_last_update_check", 0L)
    return now - lastCheck >= UPDATE_CHECK_INTERVAL_MS
}

internal fun saveUpdateCheckTime(context: Context, now: Long = System.currentTimeMillis()) {
    context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
        .edit()
        .putLong("vg_last_update_check", now)
        .apply()
}
