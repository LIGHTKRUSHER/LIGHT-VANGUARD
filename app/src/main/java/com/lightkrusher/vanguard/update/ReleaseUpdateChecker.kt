package com.lightkrusher.vanguard.update

import android.Manifest
import android.app.NotificationManager
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.lightkrusher.vanguard.R
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import rikka.shizuku.Shizuku
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdate(
    val version: String,
    val pageUrl: String,
    val apkUrl: String,
    val notesBody: String,
    val updateAvailable: Boolean
)

internal data class UpdateDialogCopy(
    val updateTitle: String,
    val whatsNewTitle: String,
    val available: String,
    val whatsNew: String,
    val download: String,
    val downloading: String,
    val later: String,
    val close: String,
    val fallbackNotes: String,
    val openFailed: String
)

internal data class UpdateCheckUiCopy(
    val sectionTitle: String,
    val installedLabel: String,
    val checkNow: String,
    val checking: String,
    val upToDate: String,
    val checkFailed: String,
    val alertsActive: String,
    val alertsPrompt: String,
    val enableAlertsBtn: String,
    val notifChannelName: String,
    val notifTitle: String,
    val notifBody: String,
    val testNotifBtn: String,
    val testNotifTitle: String,
    val testNotifBody: String,
    val testNotifSent: String
)

internal fun updateDialogCopy(language: String): UpdateDialogCopy = when (language) {
    "id" -> UpdateDialogCopy(
        "Pembaruan tersedia",
        "Yang baru di LIGHT Vanguard",
        "LIGHT Vanguard versi %s sudah tersedia.",
        "Catatan pembaruan versi %s:",
        "Unduh & Pasang",
        "Mengunduh... %d%",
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
        "I-download at I-install",
        "Dina-download... %d%",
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
        "Tải & Cài đặt",
        "Đang tải... %d%",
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
        "ダウンロードして導入",
        "ダウンロード中... %d%",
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
        "下载并安装",
        "正在下载... %d%",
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
        "Descargar e instalar",
        "Descargando... %d%",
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
        "Baixar e instalar",
        "Baixando... %d%",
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
        "Скачать и установить",
        "Загрузка... %d%",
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
        "Download & Install",
        "Downloading... %d%",
        "Later",
        "Close",
        "No release notes are available yet.",
        "Could not open the download link."
    )
}

internal fun updateCheckUiCopy(language: String): UpdateCheckUiCopy = when (language) {
    "id" -> UpdateCheckUiCopy(
        sectionTitle = "Pembaruan GitHub Release",
        installedLabel = "Versi terpasang: v%s",
        checkNow = "Cek Pembaruan",
        checking = "Memeriksa...",
        upToDate = "Sudah versi terbaru (v%s)",
        checkFailed = "Gagal memeriksa pembaruan. Pastikan internet aktif.",
        alertsActive = "Notifikasi rilis latar belakang aktif",
        alertsPrompt = "Aktifkan izin notifikasi agar HP langsung memberi tahu saat rilis GitHub baru tersedia",
        enableAlertsBtn = "Aktifkan",
        notifChannelName = "Pembaruan Aplikasi",
        notifTitle = "LIGHT Vanguard v%s tersedia",
        notifBody = "Ketuk untuk melihat catatan rilis dan mengunduh APK terbaru.",
        testNotifBtn = "Tes Notifikasi",
        testNotifTitle = "Tes notifikasi LIGHT Vanguard v%s",
        testNotifBody = "Notifikasi muncul! Ikon APK asli dan push update sudah aktif.",
        testNotifSent = "Notifikasi tes dikirim — cek panel notifikasi."
    )
    "fil" -> UpdateCheckUiCopy(
        sectionTitle = "Mga Update sa GitHub Release",
        installedLabel = "Naka-install na bersyon: v%s",
        checkNow = "I-check ang Update",
        checking = "Sinusuri...",
        upToDate = "Pinakabago na ang bersyon (v%s)",
        checkFailed = "Hindi masuri ang mga update. Tingnan ang koneksyon sa internet.",
        alertsActive = "Naka-enable ang background update alerts",
        alertsPrompt = "I-enable ang notifications para maabisuhan agad kapag may bagong GitHub release",
        enableAlertsBtn = "I-enable",
        notifChannelName = "Mga Update ng App",
        notifTitle = "May LIGHT Vanguard v%s na",
        notifBody = "I-tap para makita ang release notes at ma-download ang bagong APK.",
        testNotifBtn = "Subukan ang Notification",
        testNotifTitle = "Test notification ng LIGHT Vanguard v%s",
        testNotifBody = "Lumabas ang notification! Aktibo na ang totoong APK icon at update push.",
        testNotifSent = "Naipadala ang test notification — tingnan ang notification panel."
    )
    "vi" -> UpdateCheckUiCopy(
        sectionTitle = "Cập nhật GitHub Release",
        installedLabel = "Phiên bản đã cài: v%s",
        checkNow = "Kiểm tra cập nhật",
        checking = "Đang kiểm tra...",
        upToDate = "Đang ở phiên bản mới nhất (v%s)",
        checkFailed = "Không thể kiểm tra cập nhật. Hãy kiểm tra kết nối mạng.",
        alertsActive = "Thông báo cập nhật nền đang bật",
        alertsPrompt = "Bật thông báo để nhận cảnh báo ngay khi có bản phát hành GitHub mới",
        enableAlertsBtn = "Bật",
        notifChannelName = "Cập nhật ứng dụng",
        notifTitle = "Đã có LIGHT Vanguard v%s",
        notifBody = "Nhấn để xem ghi chú phát hành và tải APK mới nhất.",
        testNotifBtn = "Thử thông báo",
        testNotifTitle = "Thử thông báo LIGHT Vanguard v%s",
        testNotifBody = "Thông báo đã hiển thị! Biểu tượng APK gốc và push cập nhật đã hoạt động.",
        testNotifSent = "Đã gửi thông báo thử — kiểm tra bảng thông báo."
    )
    "ja" -> UpdateCheckUiCopy(
        sectionTitle = "GitHub リリース更新",
        installedLabel = "現在のバージョン: v%s",
        checkNow = "更新を確認",
        checking = "確認中...",
        upToDate = "最新バージョンです (v%s)",
        checkFailed = "更新を確認できませんでした。通信環境をご確認ください。",
        alertsActive = "バックグラウンド更新通知が有効です",
        alertsPrompt = "新しい GitHub リリース公開時に通知を受け取るには権限を許可してください",
        enableAlertsBtn = "許可する",
        notifChannelName = "アプリの更新",
        notifTitle = "LIGHT Vanguard v%s が利用可能",
        notifBody = "タップして更新内容を確認し、最新 APK をダウンロードします。",
        testNotifBtn = "通知をテスト",
        testNotifTitle = "LIGHT Vanguard v%s 通知テスト",
        testNotifBody = "通知が表示されました！APK 本来のアイコンと更新プッシュが有効です。",
        testNotifSent = "テスト通知を送信しました — 通知パネルを確認してください。"
    )
    "zh" -> UpdateCheckUiCopy(
        sectionTitle = "GitHub 版本更新",
        installedLabel = "当前版本：v%s",
        checkNow = "检查更新",
        checking = "检查中...",
        upToDate = "已是最新版本 (v%s)",
        checkFailed = "无法检查更新，请检查网络连接。",
        alertsActive = "后台更新通知已开启",
        alertsPrompt = "允许通知权限，以便在 GitHub 发布新版本时及时提醒您",
        enableAlertsBtn = "开启通知",
        notifChannelName = "应用更新",
        notifTitle = "LIGHT Vanguard v%s 已发布",
        notifBody = "点击查看更新说明并下载最新 APK。",
        testNotifBtn = "测试通知",
        testNotifTitle = "LIGHT Vanguard v%s 通知测试",
        testNotifBody = "通知已显示！原始 APK 图标和更新推送已启用。",
        testNotifSent = "测试通知已发送 — 请查看通知面板。"
    )
    "es" -> UpdateCheckUiCopy(
        sectionTitle = "Actualizaciones de GitHub",
        installedLabel = "Versión instalada: v%s",
        checkNow = "Buscar actualizaciones",
        checking = "Comprobando...",
        upToDate = "Ya tienes la última versión (v%s)",
        checkFailed = "No se pudo comprobar si hay actualizaciones. Revisa tu conexión.",
        alertsActive = "Alertas en segundo plano activas",
        alertsPrompt = "Activa las notificaciones para recibir avisos cuando salga un nuevo release en GitHub",
        enableAlertsBtn = "Activar",
        notifChannelName = "Actualizaciones",
        notifTitle = "LIGHT Vanguard v%s disponible",
        notifBody = "Toca para ver las novedades y descargar el último APK.",
        testNotifBtn = "Probar notificación",
        testNotifTitle = "Notificación de prueba LIGHT Vanguard v%s",
        testNotifBody = "¡Notificación visible! El icono real de la APK y las alertas push están activas.",
        testNotifSent = "Notificación de prueba enviada: revisa el panel de notificaciones."
    )
    "pt" -> UpdateCheckUiCopy(
        sectionTitle = "Atualizações do GitHub",
        installedLabel = "Versão instalada: v%s",
        checkNow = "Verificar atualizações",
        checking = "Verificando...",
        upToDate = "Já está na versão mais recente (v%s)",
        checkFailed = "Não foi possível verificar atualizações. Confira sua conexão.",
        alertsActive = "Alertas em segundo plano ativos",
        alertsPrompt = "Ative as notificações para receber aviso quando houver um novo release no GitHub",
        enableAlertsBtn = "Ativar",
        notifChannelName = "Atualizações do app",
        notifTitle = "LIGHT Vanguard v%s disponível",
        notifBody = "Toque para ver as novidades e baixar o APK mais recente.",
        testNotifBtn = "Testar notificação",
        testNotifTitle = "Notificação de teste LIGHT Vanguard v%s",
        testNotifBody = "Notificação visível! O ícone real do APK e os alertas push estão ativos.",
        testNotifSent = "Notificação de teste enviada — confira o painel de notificações."
    )
    "ru" -> UpdateCheckUiCopy(
        sectionTitle = "Обновления GitHub Release",
        installedLabel = "Установленная версия: v%s",
        checkNow = "Проверить обновления",
        checking = "Проверка...",
        upToDate = "Установлена последняя версия (v%s)",
        checkFailed = "Не удалось проверить обновления. Проверьте интернет-соединение.",
        alertsActive = "Фоновые уведомления об обновлениях включены",
        alertsPrompt = "Включите уведомления, чтобы сразу узнавать о новых релизах на GitHub",
        enableAlertsBtn = "Включить",
        notifChannelName = "Обновления приложения",
        notifTitle = "Доступен LIGHT Vanguard v%s",
        notifBody = "Нажмите, чтобы посмотреть список изменений и скачать новый APK.",
        testNotifBtn = "Проверить уведомления",
        testNotifTitle = "Тестовое уведомление LIGHT Vanguard v%s",
        testNotifBody = "Уведомление отображается! Настоящая иконка APK и push-обновления работают.",
        testNotifSent = "Тестовое уведомление отправлено — проверьте панель уведомлений."
    )
    else -> UpdateCheckUiCopy(
        sectionTitle = "GitHub Release Updates",
        installedLabel = "Installed version: v%s",
        checkNow = "Check for Updates",
        checking = "Checking...",
        upToDate = "Already up to date (v%s)",
        checkFailed = "Could not check for updates. Check your internet connection.",
        alertsActive = "Background update notifications enabled",
        alertsPrompt = "Enable notifications to be alerted when a new GitHub release is published",
        enableAlertsBtn = "Enable",
        notifChannelName = "App Updates",
        notifTitle = "LIGHT Vanguard v%s available",
        notifBody = "Tap to view release notes and download the latest APK.",
        testNotifBtn = "Test Notification",
        testNotifTitle = "LIGHT Vanguard v%s test notification",
        testNotifBody = "Notification is visible! Real APK icon and update push are active.",
        testNotifSent = "Test notification sent — check your notification panel."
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
        useCaches = false
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("Cache-Control", "no-cache")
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

internal const val RESUME_RECHECK_INTERVAL_MS = 15_000L
private const val BACKGROUND_CHECK_INTERVAL_MS = 15 * 60 * 1000L
private const val JOB_ID_UPDATE_CHECK = 1040
internal const val EXTRA_OPEN_UPDATE_VERSION = "vg_open_update_version"

internal fun shouldCheckOnResume(context: Context, now: Long = System.currentTimeMillis()): Boolean {
    val prefs = context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    val lastCheck = prefs.getLong("vg_last_update_check", 0L)
    return now - lastCheck >= RESUME_RECHECK_INTERVAL_MS
}

internal fun saveUpdateCheckTime(context: Context, now: Long = System.currentTimeMillis()) {
    context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
        .edit()
        .putLong("vg_last_update_check", now)
        .apply()
}

internal fun canPostUpdateNotifications(context: Context): Boolean {
    val permissionGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    if (!permissionGranted) return false
    val manager = context.getSystemService(NotificationManager::class.java) ?: return false
    return manager.areNotificationsEnabled()
}

internal fun showUpdateNotificationIfPermitted(
    context: Context,
    release: ReleaseUpdate,
    language: String? = null
) {
    if (!release.updateAvailable) return
    if (!canPostUpdateNotifications(context)) return

    val prefs = context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    val lastNotified = prefs.getString("vg_notified_update_version", null)
    if (lastNotified == release.version) return

    val resolvedLang = language ?: resolveEffectiveLang(prefs.getString("vg_lang", "auto") ?: "auto")
    val copy = updateCheckUiCopy(resolvedLang)

    if (UpdateNotifications.notifyUpdate(context, release, copy)) {
        prefs.edit().putString("vg_notified_update_version", release.version).apply()
    }
}

internal fun schedulePeriodicUpdateCheck(context: Context) {
    val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
    val existingJob = scheduler.getPendingJob(JOB_ID_UPDATE_CHECK)
    if (existingJob != null) {
        if (existingJob.intervalMillis == BACKGROUND_CHECK_INTERVAL_MS) return
        scheduler.cancel(JOB_ID_UPDATE_CHECK)
    }

    val component = ComponentName(context, UpdateCheckJobService::class.java)
    val job = JobInfo.Builder(JOB_ID_UPDATE_CHECK, component)
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
        .setPeriodic(BACKGROUND_CHECK_INTERVAL_MS)
        .setRequiresBatteryNotLow(true)
        .setPersisted(false)
        .build()

    runCatching { scheduler.schedule(job) }
        .onFailure { Log.w("VanguardUpdate", "Could not schedule update job", it) }
}

suspend fun downloadAndInstallApk(
    context: Context,
    apkUrl: String,
    onProgress: (Int) -> Unit
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        if (!apkUrl.startsWith("https://github.com/LIGHTKRUSHER/LIGHT-VANGUARD/releases/download/")) {
            throw IOException("Unexpected APK download URL")
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val tempFile = File(updatesDir, "vanguard-update.apk.part")
        val apkFile = File(updatesDir, "vanguard-update.apk")

        var currentUrl = apkUrl
        var connection: HttpURLConnection? = null
        var redirects = 0
        try {
            while (true) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    useCaches = false
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "LIGHT-Vanguard-Android")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank() || redirects >= 5) {
                        throw IOException("Too many redirects while downloading APK")
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirects += 1
                    continue
                }
                if (code !in 200..299) {
                    conn.disconnect()
                    throw IOException("APK download failed with HTTP $code")
                }
                connection = conn
                break
            }

            val totalBytes = connection!!.contentLengthLong
            var downloaded = 0L
            var lastReported = -1
            withContext(Dispatchers.Main) { onProgress(0) }

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReported) {
                                lastReported = pct
                                withContext(Dispatchers.Main) { onProgress(pct) }
                            }
                        }
                    }
                    output.flush()
                }
            }
        } finally {
            connection?.disconnect()
        }

        if (apkFile.exists()) apkFile.delete()
        if (!tempFile.renameTo(apkFile)) {
            tempFile.copyTo(apkFile, overwrite = true)
            tempFile.delete()
        }
        withContext(Dispatchers.Main) { onProgress(100) }

        val installedViaShizuku = tryInstallViaShizuku(apkFile)
        if (!installedViaShizuku) {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(installIntent)
            }
        }
    }
}

private fun tryInstallViaShizuku(apkFile: File): Boolean {
    return try {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        val size = apkFile.length()
        val proc = method.invoke(
            null,
            arrayOf("sh", "-c", "pm install -r -d -S $size"),
            null,
            null
        ) as Process
        apkFile.inputStream().use { input ->
            proc.outputStream.use { output ->
                input.copyTo(output)
                output.flush()
            }
        }
        val out = proc.inputStream.bufferedReader().readText().trim()
        val exitCode = proc.waitFor()
        exitCode == 0 && out.contains("Success", ignoreCase = true)
    } catch (error: Throwable) {
        Log.w("VanguardUpdate", "Shizuku install failed, falling back to Android installer", error)
        false
    }
}
