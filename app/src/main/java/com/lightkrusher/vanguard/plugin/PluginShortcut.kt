package com.lightkrusher.vanguard.plugin

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.lightkrusher.vanguard.R

object PluginShortcut {

    const val SHORTCUT_ID = "vanguard_plugins"

    fun requestPluginManagerShortcut(context: Context) {
        val intent = Intent(context, PluginManagerActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val shortcut = ShortcutInfoCompat.Builder(context, SHORTCUT_ID)
            .setShortLabel("Vanguard Plugins")
            .setLongLabel("LIGHT Vanguard · Plugin Manager")
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_plugin_manager))
            .setIntent(intent)
            .build()
        runCatching {
            if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            }
        }
    }
}
