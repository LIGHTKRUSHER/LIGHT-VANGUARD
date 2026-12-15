package com.lightkrusher.vanguard.update

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URISyntaxException

internal data class ReleaseUpdate(
    val version: String,
    val pageUrl: String,
    val apkUrl: String,
    val mediaFireUrl: String?,
    val notesBody: String,
    val updateAvailable: Boolean
)

internal data class UpdateDialogCopy(
    val updateTitle: String,
    val whatsNewTitle: String,
    val available: String,
    val whatsNew: String,
    val downloadGithub: String,
    val downloadMediaFire: String,
    val later: String,
    val close: String,
    val fallbackNotes: String,
    val openFailed: String
)

internal fun updateDialogCopy(language: String): UpdateDialogCopy = when (language) {
    "id" -> UpdateDialogCopy(
        "Pembaruan tersedia",
        "Yang baru di LIGHT Vanguard",
        "LIGHT Vanguard versi %s sudah tersedia.",
        "Catatan pembaruan versi %s:",
        "Unduh dari GitHub",
        "Unduh dari MediaFire",
        "Nanti",
        "Tutup",
        "Belum ada catatan pembaruan.",
        "Tidak dapat membuka tautan unduhan."
    )
    "fil" -> UpdateDialogCopy(
        "May update na",
        "Mga bago sa LIGHT Vanguard",
        "Available na ang LIGHT Vanguard version %s.",
        "Mga tala para sa bersyong %s:",
        "I-download sa GitHub",
        "I-download sa MediaFire",
        "Mamaya na",
        "Isara",
        "Wala pang tala ng mga pagbabago.",
        "Hindi mabuksan ang download link."
    )
    "vi" -> UpdateDialogCopy(
        "Có bản cập nhật",
        "Có gì mới trong LIGHT Vanguard",
        "LIGHT Vanguard phiên bản %s đã có sẵn.",
        "Ghi chú cập nhật phiên bản %s:",
        "Tải từ GitHub",
        "Tải từ MediaFire",
        "Để sau",
        "Đóng",
        "Chưa có ghi chú cập nhật.",
        "Không thể mở liên kết tải xuống."
    )
    "ja" -> UpdateDialogCopy(
        "アップデートがあります",
        "LIGHT Vanguard の新機能",
        "LIGHT Vanguard バージョン %s が利用可能です。",
        "バージョン %s の更新内容:",
        "GitHub からダウンロード",
        "MediaFire からダウンロード",
        "後で",
        "閉じる",
        "更新内容はありません。",
        "ダウンロードリンクを開けません。"
    )
    "zh" -> UpdateDialogCopy(
        "发现新版本",
        "LIGHT Vanguard 更新内容",
        "LIGHT Vanguard %s 现已推出。",
        "版本 %s 的更新说明：",
        "从 GitHub 下载",
        "从 MediaFire 下载",
        "稍后",
        "关闭",
        "暂无更新说明。",
        "无法打开下载链接。"
    )
    "es" -> UpdateDialogCopy(
        "Actualización disponible",
        "Novedades de LIGHT Vanguard",
        "LIGHT Vanguard versión %s ya está disponible.",
        "Novedades de la versión %s:",
        "Descargar desde GitHub",
        "Descargar desde MediaFire",
        "Más tarde",
        "Cerrar",
        "Aún no hay notas de actualización.",
        "No se pudo abrir el enlace de descarga."
    )
    "pt" -> UpdateDialogCopy(
        "Atualização disponível",
        "Novidades do LIGHT Vanguard",
        "LIGHT Vanguard versão %s já está disponível.",
        "Novidades da versão %s:",
        "Baixar pelo GitHub",
        "Baixar pelo MediaFire",
        "Depois",
        "Fechar",
        "Ainda não há notas da atualização.",
        "Não foi possível abrir o link de download."
    )
    "ru" -> UpdateDialogCopy(
        "Доступно обновление",
        "Что нового в LIGHT Vanguard",
        "Доступна версия LIGHT Vanguard %s.",
        "Изменения в версии %s:",
        "Скачать с GitHub",
        "Скачать с MediaFire",
        "Позже",
        "Закрыть",
        "Примечания к обновлению пока отсутствуют.",
        "Не удалось открыть ссылку для скачивания."
    )
    else -> UpdateDialogCopy(
        "Update available",
        "What's new in LIGHT Vanguard",
        "LIGHT Vanguard version %s is available.",
        "Release notes for version %s:",
        "Download from GitHub",
        "Download from MediaFire",
        "Later",
        "Close",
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

internal fun mediaFireUrlFor(body: String): String? {
    val match = Regex(
        """<!--\s*update-download:mediafire\s*-->(.*?)<!--\s*/update-download:mediafire\s*-->""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    ).find(body) ?: return null
    val uri = try {
        URI(match.groupValues[1].trim())
    } catch (_: URISyntaxException) {
        return null
    }
    if (
        uri.scheme != "https" ||
        uri.host !in setOf("mediafire.com", "www.mediafire.com") ||
        uri.rawUserInfo != null ||
        uri.port != -1 ||
        !uri.path.orEmpty().startsWith("/file/")
    ) {
        return null
    }
    return uri.toString()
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
        val updateAvailable = isNewerVersion(currentVersion, tag)
        if (!updateAvailable && !isSameVersion(currentVersion, tag)) return null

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
            mediaFireUrl = mediaFireUrlFor(release.optString("body")),
            notesBody = release.optString("body"),
            updateAvailable = updateAvailable
        )
    } finally {
        connection.disconnect()
    }
}

private fun isSameVersion(first: String, second: String): Boolean {
    fun normalizedParts(value: String): List<Int>? {
        val parts = value.trim().removePrefix("v").substringBefore('-').split('.')
        if (parts.isEmpty() || parts.any { it.toIntOrNull() == null }) return null
        return parts.map { it.toInt() }
    }

    val firstParts = normalizedParts(first) ?: return false
    val secondParts = normalizedParts(second) ?: return false
    return (0 until maxOf(firstParts.size, secondParts.size)).all { index ->
        firstParts.getOrElse(index) { 0 } == secondParts.getOrElse(index) { 0 }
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
