package com.lightkrusher.vanguard.plugin

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class InstalledPlugin(
    val id: String,
    val name: String,
    val version: String = "",
    val versionCode: Int = 0,
    val author: String = "",
    val description: String = "",
    val enabled: Boolean = true,
    val hasWebUi: Boolean = false,
    val hasAction: Boolean = false,
    val hasService: Boolean = false,
    val hasUninstall: Boolean = false,
    val running: Boolean = false,
    val installedAt: Long = 0L
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("version", version)
        put("versionCode", versionCode)
        put("author", author)
        put("description", description)
        put("enabled", enabled)
        put("hasWebUi", hasWebUi)
        put("hasAction", hasAction)
        put("hasService", hasService)
        put("hasUninstall", hasUninstall)
        put("running", running)
        put("installedAt", installedAt)
    }

    companion object {
        fun fromJson(o: JSONObject): InstalledPlugin = InstalledPlugin(
            id = o.optString("id"),
            name = o.optString("name", o.optString("id")),
            version = o.optString("version"),
            versionCode = o.optInt("versionCode"),
            author = o.optString("author"),
            description = o.optString("description"),
            enabled = o.optBoolean("enabled", true),
            hasWebUi = o.optBoolean("hasWebUi"),
            hasAction = o.optBoolean("hasAction"),
            hasService = o.optBoolean("hasService"),
            hasUninstall = o.optBoolean("hasUninstall"),
            running = o.optBoolean("running"),
            installedAt = o.optLong("installedAt")
        )
    }
}

class PluginStore(context: Context) {
    private val prefs = context.getSharedPreferences("vanguard_plugin_hub", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    fun load(): List<InstalledPlugin> = try {
        val raw = prefs.getString(KEY_LIST, "[]") ?: "[]"
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { idx ->
            arr.optJSONObject(idx)?.let { InstalledPlugin.fromJson(it) }
        }
    } catch (_: Throwable) {
        emptyList()
    }

    fun save(list: List<InstalledPlugin>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_LIST, arr.toString()).apply()
    }

    fun upsert(plugin: InstalledPlugin) {
        val current = load().toMutableList()
        val idx = current.indexOfFirst { it.id == plugin.id }
        if (idx >= 0) current[idx] = plugin else current.add(plugin)
        save(current.sortedBy { it.name.lowercase() })
    }

    fun remove(id: String) {
        save(load().filterNot { it.id == id })
        runCatching { pluginDir(id).deleteRecursively() }
    }

    fun pluginDir(id: String): File = File(File(appContext.filesDir, "plugin_hub"), id)

    fun bannerFile(id: String): File = File(pluginDir(id), "banner.png")

    fun webrootDir(id: String): File = File(pluginDir(id), "webroot")

    private companion object {
        const val KEY_LIST = "plugins_json"
    }
}
