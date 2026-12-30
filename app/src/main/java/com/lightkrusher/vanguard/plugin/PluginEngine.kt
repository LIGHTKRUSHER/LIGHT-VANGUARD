package com.lightkrusher.vanguard.plugin

import android.content.Context
import android.net.Uri
import android.util.Base64
import java.io.File
import java.util.zip.ZipFile

/**
 * Plugin runtime: installs ZIP plugins (customize.sh sourced with the Magisk / KernelSU /
 * AxManager contract), starts / stops plugins (re-ignite) and exposes action.sh + WebUI assets.
 *
 * All plugin files live in the shell-accessible workspace /data/local/tmp/light_vanguard
 * because the app sandbox (/data/user/0/...) is not reachable by the Shizuku shell user.
 */
class PluginEngine(context: Context) {

    val appContext: Context = context.applicationContext
    val store = PluginStore(appContext)

    val rootDir = "/data/local/tmp/light_vanguard"
    val pluginsDir = "$rootDir/plugins"
    val updatesDir = "$rootDir/plugins_update"
    val binDir = "$rootDir/bin"
    val xbinDir = "$rootDir/xbin"
    val cacheDir = "$rootDir/cache"
    val logsDir = "$rootDir/logs"
    val tmpDir = "$rootDir/tmp"

    @Volatile
    private var baseReady = false

    fun envFor(pluginId: String? = null): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        map["AXERON"] = "true"
        map["AXERONVER"] = AXERON_VERSION.toString()
        map["AXERONDIR"] = rootDir
        map["AXERONBIN"] = binDir
        map["AXERONXBIN"] = xbinDir
        map["TMPDIR"] = cacheDir
        map["HOSTNAME"] = "axeron"
        map["PATH"] = "$xbinDir:$binDir:/system/bin:/system/xbin:/vendor/bin:/product/bin"
        map["HOME"] = rootDir
        if (!pluginId.isNullOrEmpty()) map["AXERON_PLUGIN"] = pluginId
        return map
    }

    fun ensureBase(onLine: ((String) -> Unit)? = null): Boolean {
        if (baseReady) return true
        if (!ShellExec.isReady()) return false
        val mk = ShellExec.run(
            "mkdir -p ${q(pluginsDir)} ${q(updatesDir)} ${q(binDir)} ${q(xbinDir)} ${q(cacheDir)} ${q(logsDir)} ${q(tmpDir)}",
            env = envFor(null), dir = rootDir, timeoutSeconds = 20
        )
        if (!mk.ok) return false

        val ver = ShellExec.run(
            "cat ${q("$binDir/.lv_assets_v")} 2>/dev/null",
            env = envFor(null), timeoutSeconds = 10
        ).output.trim()
        if (ver != ASSET_VERSION) {
            val files = listOf("functions.sh", "scan.sh", "stop_plugin.sh", "webroot_dump.sh")
            val sb = StringBuilder()
            for (name in files) {
                val bytes = runCatching { appContext.assets.open("plugin/$name").use { it.readBytes() } }
                    .getOrNull() ?: return false
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                sb.append("printf '%s' '").append(b64).append("' | base64 -d > ")
                    .append(q("$binDir/$name")).append("; ")
            }
            sb.append("chmod 755 ")
                .append(files.joinToString(" ") { q("$binDir/$it") }).append("; ")
            sb.append("printf '%s' '").append(ASSET_VERSION).append("' > ")
                .append(q("$binDir/.lv_assets_v"))
            val push = ShellExec.run(sb.toString(), env = envFor(null), dir = rootDir, timeoutSeconds = 30)
            if (!push.ok) return false
        }
        baseReady = true
        return true
    }

    // ------------------------------------------------------------------ scan / refresh

    fun refresh(): List<InstalledPlugin> {
        if (!ensureBase()) return store.load()
        val scan = ShellExec.run(
            "sh ${q("$binDir/scan.sh")} ${q(pluginsDir)}",
            env = envFor(null), timeoutSeconds = 25, maxOutput = 8_000_000
        )
        if (!scan.ok) return store.load()

        val old = store.load().associateBy { it.id }
        val result = ArrayList<InstalledPlugin>()
        val runningCount = HashMap<String, Int>()
        var curId: String? = null
        var flags = ""
        var inProp = false
        val propB64 = StringBuilder()

        fun flush() {
            val id = curId
            if (id.isNullOrEmpty()) return
            val propText = if (propB64.isEmpty()) "" else runCatching {
                String(Base64.decode(propB64.toString(), Base64.DEFAULT))
            }.getOrDefault("")
            val props = parseProp(propText)
            val parsed = Regex("(\\w+)=(\\d)").findAll(flags)
                .associate { it.groupValues[1] to (it.groupValues[2] == "1") }
            val previous = old[id]
            result.add(
                InstalledPlugin(
                    id = id,
                    name = props["name"]?.takeIf { it.isNotBlank() } ?: id,
                    version = props["version"].orEmpty(),
                    versionCode = props["versionCode"]?.toIntOrNull() ?: 0,
                    author = props["author"].orEmpty(),
                    description = props["description"].orEmpty(),
                    enabled = parsed["disable"] != true,
                    hasWebUi = parsed["webui"] == true,
                    hasAction = parsed["action"] == true,
                    hasService = parsed["service"] == true,
                    hasUninstall = parsed["uninstall"] == true,
                    running = runningCount[id] ?: 0 > 0,
                    installedAt = previous?.installedAt ?: System.currentTimeMillis()
                )
            )
        }

        for (line in scan.output.lineSequence()) {
            when {
                line.startsWith("@@P ") -> {
                    curId = line.removePrefix("@@P ").trim()
                    flags = ""
                    propB64.setLength(0)
                }
                line.startsWith("F ") -> flags = line
                line == "@@PROP" -> inProp = true
                line == "@@ENDP" -> {
                    inProp = false
                    flush()
                    curId = null
                }
                line.startsWith("@@R ") -> {
                    val parts = line.split(" ").filter { it.isNotBlank() }
                    if (parts.size >= 3) {
                        val rid = parts[1]
                        runningCount[rid] = (runningCount[rid] ?: 0) + 1
                    }
                }
                inProp -> if (line.isNotBlank()) propB64.append(line.trim())
            }
        }
        val sorted = result.sortedBy { it.name.lowercase() }
        store.save(sorted)
        for (p in sorted) {
            if (p.hasWebUi || true) {
                val banner = store.bannerFile(p.id)
                if (!banner.exists()) syncBanner(p.id)
            }
        }
        return store.load()
    }

    private fun scanRunning(): Map<String, Int> {
        val scan = ShellExec.run(
            "sh ${q("$binDir/scan.sh")} ${q(pluginsDir)}",
            env = envFor(null), timeoutSeconds = 25, maxOutput = 8_000_000
        )
        val running = HashMap<String, Int>()
        if (!scan.ok) return running
        for (line in scan.output.lineSequence()) {
            if (line.startsWith("@@R ")) {
                val parts = line.split(" ").filter { it.isNotBlank() }
                if (parts.size >= 3) running[parts[1]] = (running[parts[1]] ?: 0) + 1
            }
        }
        return running
    }

    // ------------------------------------------------------------------ install

    fun installZip(uri: Uri, autoEnable: Boolean, onLine: (String) -> Unit): Result<InstalledPlugin> {
        if (!ShellExec.isReady()) return Result.failure(IllegalStateException("Shizuku is not ready"))
        if (!ensureBase(onLine)) return Result.failure(IllegalStateException("Cannot prepare plugin workspace"))

        val localZip = File(appContext.cacheDir, "plugin_upload.zip")
        try {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                localZip.outputStream().use { output -> input.copyTo(output, 64 * 1024) }
            } ?: return Result.failure(IllegalStateException("Cannot open the selected ZIP"))
        } catch (t: Throwable) {
            return Result.failure(IllegalStateException("Cannot read ZIP: ${t.message ?: "error"}"))
        }

        val localProps = readLocalProp(localZip)
        val earlyId = localProps["id"].orEmpty()
        if (!earlyId.matches(Regex("^[a-zA-Z][a-zA-Z0-9._-]+$"))) {
            localZip.delete()
            return Result.failure(IllegalStateException("Invalid or missing id in module.prop"))
        }
        val axeronPlugin = (localProps["axeronPlugin"] ?: localProps["lightPlugin"]).orEmpty()
        if (axeronPlugin.isEmpty()) {
            localZip.delete()
            return Result.failure(IllegalStateException("Not a compatible plugin: module.prop has no axeronPlugin"))
        }

        onLine("> Uploading ${localZip.length() / 1024} KB ZIP")
        val remoteZip = "$tmpDir/module.zip"
        var lastPct = -1
        val pushed = pushFile(localZip, remoteZip) { pct ->
            if (pct / 10 != lastPct / 10) {
                lastPct = pct
                onLine("  ... $pct%")
            }
        }
        if (!pushed) {
            localZip.delete()
            return Result.failure(IllegalStateException("Failed to upload ZIP to plugin workspace"))
        }

        onLine("> Running installer (customize.sh)")
        val script = ". ${q("$binDir/functions.sh")}; install_plugin ${if (autoEnable) "true" else "false"}"
        val installEnv = envFor(earlyId) + mapOf(
            "ZIPFILE" to remoteZip,
            "MODID" to earlyId
        )
        val res = ShellExec.run(
            script,
            env = installEnv,
            dir = rootDir,
            timeoutSeconds = 240,
            onLine = onLine
        )
        ShellExec.run("rm -f ${q(remoteZip)}", env = envFor(null), timeoutSeconds = 10)
        localZip.delete()

        if (!res.ok) {
            val msg = if (res.timedOut) "Install timed out" else "Install failed (exit ${res.exitCode})"
            return Result.failure(IllegalStateException(msg))
        }

        val list = refresh()
        val installed = list.firstOrNull { it.id == earlyId }
            ?: return Result.failure(IllegalStateException("Plugin folder missing after install"))
        syncBanner(earlyId)

        if (autoEnable && !installed.running) {
            onLine("> Starting ${installed.name}")
            startPlugin(earlyId, onLine)
            refresh()
        }
        val finalPlugin = store.load().firstOrNull { it.id == earlyId } ?: installed
        return Result.success(finalPlugin)
    }

    private fun readLocalProp(file: File): Map<String, String> = try {
        ZipFile(file).use { zf ->
            val entry = zf.getEntry("module.prop")
            if (entry == null) emptyMap()
            else parseProp(zf.getInputStream(entry).bufferedReader().readText())
        }
    } catch (_: Throwable) {
        emptyMap()
    }

    private fun pushFile(local: File, remote: String, onProgress: (Int) -> Unit): Boolean {
        val dir = remote.substringBeforeLast('/', "")
        val create = ShellExec.run(
            "mkdir -p ${q(dir)} && : > ${q(remote)}",
            env = envFor(null), timeoutSeconds = 20
        )
        if (!create.ok) return false
        val total = local.length().coerceAtLeast(1L)
        local.inputStream().use { input ->
            val chunk = ByteArray(CHUNK_BYTES)
            var written = 0L
            while (true) {
                var read = 0
                while (read < chunk.size) {
                    val n = input.read(chunk, read, chunk.size - read)
                    if (n < 0) break
                    read += n
                }
                if (read <= 0) break
                val slice = if (read == chunk.size) chunk else chunk.copyOf(read)
                val b64 = Base64.encodeToString(slice, Base64.NO_WRAP)
                val append = ShellExec.run(
                    "printf '%s' '$b64' | base64 -d >> ${q(remote)}",
                    env = envFor(null), timeoutSeconds = 40
                )
                if (!append.ok) return false
                written += read
                onProgress(((written * 100) / total).toInt())
            }
        }
        return true
    }

    // ------------------------------------------------------------------ start / stop / reignite

    fun startPlugin(id: String, onLine: (String) -> Unit = {}): Boolean {
        if (!ensureBase(onLine)) return false
        val dir = "$pluginsDir/$id"
        val env = envFor(id)

        val exists = ShellExec.run("test -d ${q(dir)}", env = envFor(null), timeoutSeconds = 10)
        if (!exists.ok) {
            onLine("! Plugin directory not found: $id")
            return false
        }

        // Link system/bin applets into the shared xbin folder (PATH already includes it).
        ShellExec.run(
            "if [ -d ${q("$dir/system/bin")} ]; then mkdir -p ${q(xbinDir)}; " +
                "for f in ${q("$dir/system/bin")}/*; do [ -e \"\$f\" ] && ln -sf \"\$f\" ${q("$xbinDir/")}; done; fi",
            env = env, dir = dir, timeoutSeconds = 15
        )

        // Optional system.prop
        if (ShellExec.run("test -f ${q("$dir/system.prop")}", env = env, timeoutSeconds = 10).ok) {
            ShellExec.run(
                "while IFS='=' read -r k v; do [ -n \"\$k\" ] && [ -n \"\$v\" ] && setprop \"\$k\" \"\$v\" 2>/dev/null; done < ${q("$dir/system.prop")}",
                env = env, dir = dir, timeoutSeconds = 15
            )
        }

        // post-fs-data.sh (blocking, max 40s, output streamed and teed to a log file).
        if (ShellExec.run("test -f ${q("$dir/post-fs-data.sh")}", env = env, timeoutSeconds = 10).ok) {
            onLine("- Running post-fs-data.sh")
            val res = ShellExec.run(
                "sh ${q("$dir/post-fs-data.sh")} </dev/null 2>&1 | tee ${q("$logsDir/$id.post-fs-data.log")}",
                env = env, dir = dir, timeoutSeconds = 40L, onLine = onLine
            )
            if (res.timedOut) onLine("! post-fs-data.sh timed out (left running)")
        }

        // service.sh (detached)
        if (ShellExec.run("test -f ${q("$dir/service.sh")}", env = env, timeoutSeconds = 10).ok) {
            val spawned = ShellExec.spawn(
                "cd ${q(dir)} && (sh ${q("$dir/service.sh")} > ${q("$logsDir/$id.service.log")} 2>&1 </dev/null &) && echo started",
                env = env, dir = dir
            )
            onLine(if (spawned) "- service.sh launched" else "! failed to launch service.sh")
        }
        return true
    }

    fun stopPlugin(id: String): Boolean {
        if (!ensureBase()) return false
        // No AXERON_PLUGIN marker on this call: the killer must not match itself.
        val res = ShellExec.run(
            "sh ${q("$binDir/stop_plugin.sh")} ${q(id)}",
            env = envFor(null), timeoutSeconds = 25
        )
        return res.ok
    }

    fun enablePlugin(id: String, onLine: (String) -> Unit = {}): Boolean {
        val dir = "$pluginsDir/$id"
        ShellExec.run("rm -f ${q("$dir/disable")}", env = envFor(null), timeoutSeconds = 10)
        val ok = startPlugin(id, onLine)
        refresh()
        return ok
    }

    fun disablePlugin(id: String): Boolean {
        val dir = "$pluginsDir/$id"
        ShellExec.run("touch ${q("$dir/disable")}", env = envFor(null), timeoutSeconds = 10)
        val ok = stopPlugin(id)
        refresh()
        return ok
    }

    fun reignite(onLine: (String) -> Unit): Int {
        if (!ensureBase(onLine)) {
            onLine("! Shizuku is not ready")
            return 0
        }
        var started = 0
        val list = refresh()
        onLine("> Re-ignite: ${list.size} plugin(s)")
        for (p in list) {
            val dir = "$pluginsDir/${p.id}"
            when {
                !p.enabled -> {
                    onLine("- Disable ${p.id}")
                    stopPlugin(p.id)
                }
                p.running -> onLine("- ${p.id} is already running")
                else -> {
                    onLine("- Starting ${p.id}")
                    if (startPlugin(p.id, onLine)) started++
                }
            }
        }
        refresh()
        onLine("> Re-ignite done ($started started)")
        return started
    }

    // ------------------------------------------------------------------ action / uninstall

    fun runAction(id: String, onLine: (String) -> Unit): ShellResult {
        if (!ensureBase(onLine)) return ShellResult(127, "Shizuku is not ready")
        val dir = "$pluginsDir/$id"
        val exists = ShellExec.run("test -f ${q("$dir/action.sh")}", env = envFor(null), timeoutSeconds = 10)
        if (!exists.ok) return ShellResult(127, "action.sh not found")
        return ShellExec.run(
            "sh ${q("$dir/action.sh")}",
            env = envFor(id), dir = dir, timeoutSeconds = 120L, onLine = onLine
        )
    }

    fun uninstallPlugin(id: String, onLine: (String) -> Unit = {}): Boolean {
        if (!ensureBase(onLine)) return false
        val dir = "$pluginsDir/$id"
        stopPlugin(id)
        if (ShellExec.run("test -f ${q("$dir/uninstall.sh")}", env = envFor(null), timeoutSeconds = 10).ok) {
            onLine("- Running uninstall.sh")
            ShellExec.run(
                "sh ${q("$dir/uninstall.sh")} </dev/null 2>&1 | tee ${q("$logsDir/$id.uninstall.log")}",
                env = envFor(id), dir = dir, timeoutSeconds = 40L, onLine = onLine
            )
        }
        ShellExec.run(
            "rm -rf ${q(dir)} ${q("$updatesDir/$id")}",
            env = envFor(null), timeoutSeconds = 20
        )
        store.remove(id)
        refresh()
        return true
    }

    // ------------------------------------------------------------------ webui / banner assets

    fun syncBanner(id: String): Boolean {
        val dest = store.bannerFile(id)
        val res = ShellExec.run(
            "base64 < ${q("$pluginsDir/$id/banner.png")} 2>/dev/null",
            env = envFor(null), timeoutSeconds = 25, maxOutput = 8_000_000
        )
        if (!res.ok || res.output.length < 16) {
            if (dest.exists()) dest.delete()
            return false
        }
        val bytes = runCatching { Base64.decode(res.output, Base64.DEFAULT) }.getOrNull() ?: return false
        return runCatching {
            dest.parentFile?.mkdirs()
            dest.writeBytes(bytes)
            true
        }.getOrDefault(false)
    }

    fun syncWebUi(id: String, onLine: (String) -> Unit = {}): Boolean {
        if (!ensureBase(onLine)) return false
        val webRemote = "$pluginsDir/$id/webroot"
        val res = ShellExec.run(
            "sh ${q("$binDir/webroot_dump.sh")} ${q(webRemote)}",
            env = envFor(null), timeoutSeconds = 90L, maxOutput = 32_000_000
        )
        if (!res.ok || res.output.isEmpty()) return false
        val webDir = store.webrootDir(id)
        if (webDir.exists()) webDir.deleteRecursively()
        webDir.mkdirs()
        val root = webDir.canonicalPath + File.separator
        var count = 0
        var curRel: String? = null
        val b64 = StringBuilder()
        for (line in res.output.lineSequence()) {
            when {
                line.startsWith("@@FILE ") -> {
                    curRel = line.removePrefix("@@FILE ").trim()
                    b64.setLength(0)
                }
                line == "@@END" -> {
                    val rel = curRel
                    if (!rel.isNullOrEmpty() && !rel.contains("..") && !rel.startsWith("/")) {
                        val bytes = runCatching { Base64.decode(b64.toString(), Base64.DEFAULT) }.getOrNull()
                        if (bytes != null) {
                            val out = File(webDir, rel)
                            if (out.canonicalPath.startsWith(root)) {
                                out.parentFile?.mkdirs()
                                runCatching { out.writeBytes(bytes); count++ }
                            }
                        }
                    }
                    curRel = null
                    b64.setLength(0)
                }
                curRel != null -> if (line.isNotBlank()) b64.append(line.trim())
            }
        }
        return count > 0
    }

    fun runningIds(): Set<String> = scanRunning().keys

    // ------------------------------------------------------------------ helpers

    private fun q(value: String): String = ShellExec.shQuote(value)

    private fun parseProp(text: String): Map<String, String> = text.lineSequence()
        .mapNotNull { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) null
            else {
                val key = line.substringBefore("=").trim()
                val value = line.substringAfter("=").trim().removeSurrounding("\"")
                key to value
            }
        }
        .toMap()

    companion object {
        const val AXERON_VERSION = 30000
        private const val ASSET_VERSION = "lv2"
        private const val CHUNK_BYTES = 36 * 1024

        @Volatile
        private var instance: PluginEngine? = null

        fun get(context: Context): PluginEngine =
            instance ?: synchronized(this) {
                instance ?: PluginEngine(context.applicationContext).also { instance = it }
            }
    }
}
