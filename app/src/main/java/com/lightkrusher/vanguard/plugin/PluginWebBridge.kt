package com.lightkrusher.vanguard.plugin

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import androidx.core.content.pm.PackageInfoCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * Shared implementation for the two JavaScript bridges injected into plugin WebUIs:
 * `window.ksu` (KernelSU / AxManager compatible) and `window.Axeron` (AxManager API).
 */
class WebBridgeCore(
    private val context: Context,
    private val webView: WebView,
    private val plugin: InstalledPlugin,
    private val engine: PluginEngine,
    private val onExit: () -> Unit,
    private val onCreateShortcut: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    val moduleDir: String = "${engine.pluginsDir}/${plugin.id}"
    val webRootDir: String = "$moduleDir/webroot"

    fun buildCommand(command: String, optionsJson: String?): String = buildString {
        if (!optionsJson.isNullOrBlank()) {
            runCatching {
                val opts = JSONObject(optionsJson)
                val cwd = opts.optString("cwd")
                if (cwd.isNotBlank()) append("cd ${ShellExec.shQuote(cwd)}; ")
                opts.optJSONObject("env")?.let { envObj ->
                    val keys = envObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        append("export ${k}=${ShellExec.shQuote(envObj.optString(k))}; ")
                    }
                }
            }
        }
        append(command)
    }

    private fun envWithPath(): Map<String, String> {
        val env = engine.envFor(plugin.id).toMutableMap()
        env["PATH"] = "$webRootDir:${engine.xbinDir}:${engine.binDir}:/system/bin:/system/xbin:/vendor/bin:/product/bin"
        return env
    }

    fun runSync(command: String, optionsJson: String? = null): ShellCapture =
        ShellExec.runCapture(buildCommand(command, optionsJson), envWithPath(), moduleDir, timeoutSeconds = 90L)

    fun runAsync(command: String, optionsJson: String?, onDone: (ShellCapture) -> Unit) {
        val full = buildCommand(command, optionsJson)
        Thread {
            val cap = ShellExec.runCapture(full, envWithPath(), moduleDir, timeoutSeconds = 300L)
            mainHandler.post { onDone(cap) }
        }.apply { isDaemon = true; start() }
    }

    fun invokeCallback(callbackName: String, cap: ShellCapture) {
        val js = "(function(){ try { $callbackName(${cap.exitCode}, " +
            "${JSONObject.quote(cap.stdout)}, ${JSONObject.quote(cap.stderr)}); } catch(e) { console.error(e); } })();"
        mainHandler.post { webView.evaluateJavascript(js, null) }
    }

    fun spawnAsync(command: String, argsJson: String?, optionsJson: String?, callbackName: String) {
        val args = runCatching { JSONArray(argsJson ?: "[]") }.getOrDefault(JSONArray())
        val cmd = buildString {
            append(command)
            for (i in 0 until args.length()) {
                append(' ').append(ShellExec.shQuote(args.optString(i)))
            }
        }
        val full = buildCommand(cmd, optionsJson)
        Thread {
            val cap = ShellExec.runCapture(
                full, envWithPath(), moduleDir, timeoutSeconds = 300L,
                onStdout = { line -> emitSpawn(callbackName, "stdout", line) },
                onStderr = { line -> emitSpawn(callbackName, "stderr", line) }
            )
            val js = "(function(){var c=window[${JSONObject.quote(callbackName)}];" +
                "if(c&&c.emit){c.emit('exit', ${cap.exitCode});}})();"
            mainHandler.post { webView.evaluateJavascript(js, null) }
        }.apply { isDaemon = true; start() }
    }

    private fun emitSpawn(callbackName: String, event: String, line: String) {
        val js = "(function(){var c=window[${JSONObject.quote(callbackName)}];" +
            "if(c&&c.emit){c.emit(${JSONObject.quote(event)}, ${JSONObject.quote(line)});}})();"
        mainHandler.post { webView.evaluateJavascript(js, null) }
    }

    fun toast(msg: String) {
        mainHandler.post { Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
    }

    fun exit() = onExit()

    fun createShortcut() = onCreateShortcut()

    fun moduleInfoJson(): String = JSONObject().apply {
        put("id", plugin.id)
        put("name", plugin.name)
        put("version", plugin.version)
        put("versionCode", plugin.versionCode)
        put("author", plugin.author)
        put("description", plugin.description)
        put("enabled", plugin.enabled)
        put("moduleDir", moduleDir)
        put("webRoot", webRootDir)
    }.toString()

    // ------------------------------------------------------------------ packages

    private fun installedPackages(): List<PackageInfo> = try {
        context.packageManager.getInstalledPackages(0)
    } catch (_: Throwable) {
        emptyList()
    }

    fun listPackages(type: String): String {
        val names = installedPackages().filter { info ->
            val flags = info.applicationInfo?.flags ?: 0
            when (type.lowercase()) {
                "system" -> (flags and ApplicationInfo.FLAG_SYSTEM) != 0
                "user" -> (flags and ApplicationInfo.FLAG_SYSTEM) == 0
                else -> true
            }
        }.map { it.packageName }.sorted()
        return JSONArray(names).toString()
    }

    fun getPackagesInfo(namesJson: String): String {
        val names = runCatching { JSONArray(namesJson) }.getOrDefault(JSONArray())
        val pm = context.packageManager
        val result = JSONArray()
        for (i in 0 until names.length()) {
            val pkg = names.optString(i)
            val obj = JSONObject()
            val info = runCatching { pm.getPackageInfo(pkg, 0) }.getOrNull()
            if (info == null) {
                obj.put("packageName", pkg)
                obj.put("error", "Package not found or inaccessible")
            } else {
                obj.put("packageName", pkg)
                obj.put("versionName", info.versionName ?: "")
                obj.put("versionCode", PackageInfoCompat.getLongVersionCode(info))
                obj.put("appLabel", runCatching { pm.getApplicationLabel(info.applicationInfo!!).toString() }.getOrDefault(pkg))
                obj.put("isSystem", ((info.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM) != 0)
                obj.put("uid", info.applicationInfo?.uid ?: JSONObject.NULL)
            }
            result.put(obj)
        }
        return result.toString()
    }

    private fun drawableToBitmap(drawable: Drawable, size: Int): Bitmap {
        val bmp = if (drawable is android.graphics.drawable.BitmapDrawable) {
            val src = drawable.bitmap
            Bitmap.createScaledBitmap(src, size, size, true)
        } else {
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            out
        }
        return bmp
    }

    fun getPackagesIcons(namesJson: String, size: Int): String {
        val names = runCatching { JSONArray(namesJson) }.getOrDefault(JSONArray())
        val pm = context.packageManager
        val iconSize = size.coerceIn(32, 512)
        val result = JSONArray()
        for (i in 0 until names.length()) {
            val pkg = names.optString(i)
            val obj = JSONObject()
            obj.put("packageName", pkg)
            val dataUrl = runCatching {
                val info = pm.getApplicationInfo(pkg, 0)
                val drawable = info.loadIcon(pm)
                val bmp = drawableToBitmap(drawable, iconSize)
                val stream = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)
                "data:image/png;base64," + Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            }.getOrDefault("")
            obj.put("icon", dataUrl)
            result.put(obj)
        }
        return result.toString()
    }

    fun cacheAllPackageIcons(@Suppress("UNUSED_PARAMETER") size: Int) = Unit

    // ------------------------------------------------------------------ files (via Shizuku shell)

    fun listFile(path: String): String {
        val res = ShellExec.run(
            "for f in ${ShellExec.shQuote(path)}/*; do [ -e \"\$f\" ] && printf '%s\\n' \"\${f##*/}\"; done",
            env = engine.envFor(null), timeoutSeconds = 15, maxOutput = 1_000_000
        )
        val arr = JSONArray()
        res.output.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { arr.put(it) }
        return arr.toString()
    }

    fun readFile(path: String): String {
        val res = ShellExec.run(
            "base64 < ${ShellExec.shQuote(path)} 2>/dev/null",
            env = engine.envFor(plugin.id), timeoutSeconds = 25, maxOutput = 8_000_000
        )
        if (res.output.isEmpty()) return ""
        return runCatching { String(Base64.decode(res.output, Base64.DEFAULT)) }.getOrDefault("")
    }

    fun writeFile(path: String, content: String): Boolean {
        val bytes = content.toByteArray(Charsets.UTF_8)
        val dir = path.substringBeforeLast('/', ".")
        val create = ShellExec.run(
            "mkdir -p ${ShellExec.shQuote(dir)} && : > ${ShellExec.shQuote(path)}",
            env = engine.envFor(plugin.id), timeoutSeconds = 15
        )
        if (!create.ok) return false
        var offset = 0
        val chunkSize = 24 * 1024
        while (offset < bytes.size) {
            val end = minOf(offset + chunkSize, bytes.size)
            val b64 = Base64.encodeToString(bytes.copyOfRange(offset, end), Base64.NO_WRAP)
            val res = ShellExec.run(
                "printf '%s' '$b64' | base64 -d >> ${ShellExec.shQuote(path)}",
                env = engine.envFor(plugin.id), timeoutSeconds = 25
            )
            if (!res.ok) return false
            offset = end
        }
        return true
    }

    fun removeFile(path: String): Boolean = ShellExec.run(
        "rm -rf ${ShellExec.shQuote(path)}", env = engine.envFor(plugin.id), timeoutSeconds = 20
    ).ok

    fun moveFile(src: String, dest: String): Boolean = ShellExec.run(
        "mv ${ShellExec.shQuote(src)} ${ShellExec.shQuote(dest)}", env = engine.envFor(plugin.id), timeoutSeconds = 20
    ).ok

    fun copyFile(src: String, dest: String): Boolean = ShellExec.run(
        "cp -a ${ShellExec.shQuote(src)} ${ShellExec.shQuote(dest)}", env = engine.envFor(plugin.id), timeoutSeconds = 20
    ).ok
}

/** `window.ksu` bridge: KernelSU / AxManager KsuWebInterface compatible. */
class KsuWebBridge(private val core: WebBridgeCore) {

    @JavascriptInterface
    fun exec(cmd: String): String {
        val cap = core.runSync(cmd)
        val merged = if (cap.stderr.isNotBlank()) "${cap.stdout}\n${cap.stderr}" else cap.stdout
        return merged.trim()
    }

    @JavascriptInterface
    fun exec(cmd: String, callbackFunc: String) = exec(cmd, null, callbackFunc)

    @JavascriptInterface
    fun exec(cmd: String, options: String?, callbackFunc: String) {
        core.runAsync(cmd, options) { cap -> core.invokeCallback(callbackFunc, cap) }
    }

    @JavascriptInterface
    fun spawn(command: String, args: String, options: String?, callbackFunc: String) {
        core.spawnAsync(command, args, options, callbackFunc)
    }

    @JavascriptInterface
    fun toast(msg: String) = core.toast(msg)

    @JavascriptInterface
    fun fullScreen(@Suppress("UNUSED_PARAMETER") enable: Boolean) = Unit

    @JavascriptInterface
    fun enableInsets(@Suppress("UNUSED_PARAMETER") enable: Boolean) = Unit

    @JavascriptInterface
    fun exit() = core.exit()

    @JavascriptInterface
    fun moduleInfo(): String = core.moduleInfoJson()

    @JavascriptInterface
    fun listPackages(type: String): String = core.listPackages(type)

    @JavascriptInterface
    fun getPackagesInfo(packageNamesJson: String): String = core.getPackagesInfo(packageNamesJson)

    @JavascriptInterface
    fun getPackagesIcons(packageNamesJson: String, size: Int): String = core.getPackagesIcons(packageNamesJson, size)

    @JavascriptInterface
    fun cacheAllPackageIcons(size: Int) = core.cacheAllPackageIcons(size)

    @JavascriptInterface
    fun listFile(path: String): String = core.listFile(path)

    @JavascriptInterface
    fun readFile(path: String): String = core.readFile(path)

    @JavascriptInterface
    fun writeFile(path: String, content: String): Boolean = core.writeFile(path, content)

    @JavascriptInterface
    fun removeFile(path: String): Boolean = core.removeFile(path)

    @JavascriptInterface
    fun moveFile(src: String, dest: String): Boolean = core.moveFile(src, dest)

    @JavascriptInterface
    fun copyFile(src: String, dest: String): Boolean = core.copyFile(src, dest)

    @JavascriptInterface
    fun createShortcut(): Boolean {
        core.createShortcut()
        return true
    }
}

/** `window.Axeron` bridge: AxManager AxWebInterface compatible. */
class AxeronWebBridge(private val core: WebBridgeCore) {

    @JavascriptInterface
    fun exec(command: String): String = exec(command, null)

    @JavascriptInterface
    fun exec(command: String, options: String?): String {
        val cap = core.runSync(command, options)
        return JSONObject().apply {
            put("errno", cap.exitCode)
            put("stdout", cap.stdout)
            put("stderr", cap.stderr)
        }.toString()
    }

    @JavascriptInterface
    fun exec(command: String, options: String?, callbackFunc: String) {
        core.runAsync(command, options) { cap -> core.invokeCallback(callbackFunc, cap) }
    }

    @JavascriptInterface
    fun toast(msg: String) = core.toast(msg)

    @JavascriptInterface
    fun moduleInfo(): String = core.moduleInfoJson()
}
