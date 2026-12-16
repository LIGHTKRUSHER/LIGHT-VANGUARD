package com.lightkrusher.vanguard.update

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class VanguardMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("VanguardFCM", "FCM token refreshed")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val pushedVersion = message.data["version"]?.trim()?.removePrefix("v").orEmpty()
        val pushedApkUrl = message.data["apk_url"]?.trim().orEmpty()
        val pushedNotes = message.data["notes"].orEmpty()

        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(8_500L) {
                try {
                    val installedVersion = packageManager
                        .getPackageInfo(packageName, 0)
                        .versionName
                    if (installedVersion.isNullOrBlank()) return@withTimeoutOrNull

                    val release = runCatching { checkLatestRelease(installedVersion) }.getOrNull()
                    if (release != null && release.updateAvailable) {
                        saveUpdateCheckTime(applicationContext)
                        showUpdateNotificationIfPermitted(applicationContext, release)
                        return@withTimeoutOrNull
                    }

                    if (pushedVersion.isNotEmpty() && isNewerVersion(installedVersion, pushedVersion)) {
                        val safeApkUrl = pushedApkUrl.takeIf {
                            it.startsWith("https://github.com/LIGHTKRUSHER/LIGHT-VANGUARD/releases/download/")
                        } ?: "https://github.com/LIGHTKRUSHER/LIGHT-VANGUARD/releases/latest"
                        val fallbackRelease = ReleaseUpdate(
                            version = pushedVersion,
                            pageUrl = "https://github.com/LIGHTKRUSHER/LIGHT-VANGUARD/releases/tag/v$pushedVersion",
                            apkUrl = safeApkUrl,
                            notesBody = pushedNotes,
                            updateAvailable = true
                        )
                        showUpdateNotificationIfPermitted(applicationContext, fallbackRelease)
                    }
                } catch (error: Exception) {
                    logUpdateCheckFailure(error)
                }
            }
        }
    }
}
