package com.lightkrusher.vanguard.update

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import com.lightkrusher.vanguard.MainActivity
import com.lightkrusher.vanguard.R
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang

/**
 * Shared builder for every update notification (FCM, background check and in-app test).
 * Always shows the real bitmap app icon as the large icon, a monochrome PNG small icon,
 * and the Vanguard brand accent color.
 */
internal object UpdateNotifications {
    private const val CHANNEL_ID = "vanguard_updates"
    private const val UPDATE_NOTIFICATION_ID = 1041
    private const val TEST_NOTIFICATION_ID = 1042
    private const val ACCENT = 0xFF22D3EE.toInt()

    fun appIconBitmap(context: Context): Bitmap? = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_app_icon)
    }.getOrNull()

    fun ensureChannel(context: Context, channelName: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            channelName,
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)
    }

    fun build(
        context: Context,
        channelName: String,
        title: String,
        body: String,
        contentIntent: PendingIntent?
    ): Notification {
        ensureChannel(context, channelName)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        appIconBitmap(context)?.let { builder.setLargeIcon(it) }
        if (contentIntent != null) builder.setContentIntent(contentIntent)
        return builder.build()
    }

    private fun launchIntent(context: Context, requestCode: Int, putVersion: String? = null): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (putVersion != null) putExtra(EXTRA_OPEN_UPDATE_VERSION, putVersion)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun notifyUpdate(
        context: Context,
        release: ReleaseUpdate,
        copy: UpdateCheckUiCopy
    ): Boolean = runCatching {
        val manager = context.getSystemService(NotificationManager::class.java)
            ?: return@runCatching false
        val notification = build(
            context = context,
            channelName = copy.notifChannelName,
            title = copy.notifTitle.replace("%s", release.version),
            body = copy.notifBody,
            contentIntent = launchIntent(context, UPDATE_NOTIFICATION_ID, release.version)
        )
        manager.notify(UPDATE_NOTIFICATION_ID, notification)
        true
    }.getOrDefault(false)

    fun showTestUpdateNotification(
        context: Context,
        installedVersion: String,
        language: String? = null
    ): Boolean {
        if (!canPostUpdateNotifications(context)) return false
        val prefs = context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
        val resolvedLang = language
            ?: resolveEffectiveLang(prefs.getString("vg_lang", "auto") ?: "auto")
        val copy = updateCheckUiCopy(resolvedLang)
        return runCatching {
            val manager = context.getSystemService(NotificationManager::class.java)
                ?: return@runCatching false
            val notification = build(
                context = context,
                channelName = copy.notifChannelName,
                title = copy.testNotifTitle.replace("%s", installedVersion),
                body = copy.testNotifBody,
                contentIntent = launchIntent(context, TEST_NOTIFICATION_ID)
            )
            manager.notify(TEST_NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }
}
