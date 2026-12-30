package com.lightkrusher.vanguard.plugin

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import com.lightkrusher.vanguard.ui.theme.VanguardColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PendingConfirm(val title: String, val body: String, val action: () -> Unit)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginsScreen(
    langCode: String,
    shizukuReady: Boolean,
    onNotify: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = LocalVanguardColors.current
    val engine = remember { PluginEngine.get(context) }
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    fun ts(key: String): String = PluginStrings.text(langCode, key)

    var plugins by remember { mutableStateOf(emptyList<InstalledPlugin>()) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var terminalVisible by remember { mutableStateOf(false) }
    var terminalTitle by remember { mutableStateOf("") }
    var terminalRunning by remember { mutableStateOf(false) }
    var terminalOk by remember { mutableStateOf(true) }
    val logs = remember { mutableStateListOf<String>() }
    var pending by remember { mutableStateOf<PendingConfirm?>(null) }
    var webUiTarget by remember { mutableStateOf<InstalledPlugin?>(null) }

    fun emit(line: String) {
        mainHandler.post {
            if (logs.size > 2000) logs.removeAt(0)
            logs.add(line)
        }
    }

    fun refreshList() {
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                runCatching { engine.refresh() }.getOrDefault(engine.store.load())
            }
            plugins = list
            refreshKey++
        }
    }

    LaunchedEffect(Unit) {
        plugins = withContext(Dispatchers.IO) { engine.store.load() }
        if (shizukuReady) refreshList()
    }
    LaunchedEffect(shizukuReady) {
        if (shizukuReady) refreshList()
    }

    fun launchTask(title: String, task: (emit: (String) -> Unit) -> Boolean) {
        if (busy) return
        terminalTitle = title
        logs.clear()
        terminalVisible = true
        terminalRunning = true
        terminalOk = true
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { task { line -> emit(line) } } }
            terminalOk = result.getOrDefault(false)
            terminalRunning = false
            busy = false
            val list = withContext(Dispatchers.IO) {
                runCatching { engine.refresh() }.getOrDefault(engine.store.load())
            }
            plugins = list
            refreshKey++
        }
    }

    val installLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pending = PendingConfirm(ts("confirmInstallTitle"), ts("confirmInstallBody")) {
                launchTask(ts("install")) { emit ->
                    val res = engine.installZip(uri, autoEnable = true, onLine = emit)
                    res.onSuccess { p ->
                        emit("")
                        emit("[OK] ${p.name} ${p.version}".trim())
                        mainHandler.post { onNotify(ts("installOk")) }
                    }.onFailure { e ->
                        emit("")
                        emit("[FAILED] ${e.message}")
                        mainHandler.post { onNotify("${ts("failed")}: ${e.message}") }
                    }
                    res.isSuccess
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            if (onBack != null) {
                PluginMiniButton(label = "←", color = colors.accent, filled = false) { onBack() }
                Spacer(Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(ts("title"), color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(ts("subtitle"), color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }

        // Main actions
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PluginMiniButton(
                label = ts("install"),
                color = colors.accent,
                filled = true,
                enabled = !busy && shizukuReady
            ) { runCatching { installLauncher.launch(arrayOf("*/*")) } }
            PluginMiniButton(
                label = ts("reignite"),
                color = colors.accent2,
                enabled = !busy && shizukuReady
            ) {
                launchTask(ts("reignite")) { emit -> engine.reignite(emit); true }
            }
            PluginMiniButton(label = ts("btnShortcut"), color = colors.muted) {
                PluginShortcut.requestPluginManagerShortcut(context)
                onNotify(ts("shortcutAdded"))
            }
        }

        if (!shizukuReady) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.danger.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = ts("shizukuOffline"),
                    color = colors.danger,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Third-party plugin warning
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.warn.copy(alpha = 0.09f),
            border = BorderStroke(1.dp, colors.warn.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(ts("warningTitle"), color = colors.warn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(ts("warningBody"), color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }

        if (plugins.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(ts("emptyTitle"), color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(ts("emptyDesc"), color = colors.muted, fontSize = 11.5.sp, lineHeight = 16.sp)
                }
            }
        } else {
            plugins.forEach { plugin ->
                val banner = rememberBannerBitmap(engine, plugin, refreshKey)
                PluginCard(
                    plugin = plugin,
                    banner = banner,
                    colors = colors,
                    ts = ::ts,
                    busy = busy,
                    onEnable = {
                        pending = PendingConfirm(ts("confirmEnableTitle"), ts("confirmEnableBody")) {
                            launchTask("${ts("btnEnable")} • ${plugin.name}") { emit ->
                                emit("> Enabling ${plugin.id}")
                                val ok = engine.enablePlugin(plugin.id, emit)
                                emit(if (ok) "[OK]" else "[FAILED]")
                                mainHandler.post { onNotify(if (ok) ts("enableOk") else ts("failed")) }
                                ok
                            }
                        }
                    },
                    onDisable = {
                        pending = PendingConfirm(ts("confirmDisableTitle"), ts("confirmDisableBody")) {
                            launchTask("${ts("btnDisable")} • ${plugin.name}") { emit ->
                                emit("> Disabling ${plugin.id}")
                                val ok = engine.disablePlugin(plugin.id)
                                emit(if (ok) "[OK] stopped" else "[FAILED]")
                                mainHandler.post { onNotify(if (ok) ts("disableOk") else ts("failed")) }
                                ok
                            }
                        }
                    },
                    onAction = {
                        launchTask("${ts("btnAction")} • ${plugin.name}") { emit ->
                            emit("> action.sh (${plugin.id})")
                            val res = engine.runAction(plugin.id, emit)
                            emit("")
                            emit("[exit ${res.exitCode}]")
                            val ok = res.ok
                            mainHandler.post {
                                onNotify(if (ok) ts("actionOk") else "${ts("failed")} (exit ${res.exitCode})")
                            }
                            ok
                        }
                    },
                    onWebUi = {
                        if (!busy) {
                            busy = true
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching { engine.syncWebUi(plugin.id) }.getOrDefault(false)
                                }
                                val list = withContext(Dispatchers.IO) {
                                    runCatching { engine.refresh() }.getOrDefault(engine.store.load())
                                }
                                plugins = list
                                refreshKey++
                                busy = false
                                if (ok) {
                                    webUiTarget = list.firstOrNull { it.id == plugin.id } ?: plugin
                                } else {
                                    onNotify(ts("webuiFailed"))
                                }
                            }
                        }
                    },
                    onUninstall = {
                        pending = PendingConfirm(ts("confirmUninstallTitle"), ts("confirmUninstallBody")) {
                            launchTask("${ts("btnUninstall")} • ${plugin.name}") { emit ->
                                emit("> Removing ${plugin.id}")
                                val ok = engine.uninstallPlugin(plugin.id, emit)
                                emit(if (ok) "[OK] removed" else "[FAILED]")
                                mainHandler.post { onNotify(if (ok) ts("uninstallOk") else ts("failed")) }
                                ok
                            }
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(4.dp))
    }

    pending?.let { confirm ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(confirm.title) },
            text = { Text(confirm.body) },
            confirmButton = {
                Button(onClick = {
                    pending = null
                    confirm.action()
                }) { Text(ts("confirm")) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(ts("cancel")) }
            }
        )
    }

    if (terminalVisible) {
        val statusLabel = when {
            terminalRunning -> ts("working")
            terminalOk -> ts("done")
            else -> ts("failed")
        }
        PluginTerminalDialog(
            title = terminalTitle,
            lines = logs,
            running = terminalRunning,
            doneLabel = statusLabel,
            closeLabel = ts("close"),
            copyLabel = ts("copyLog"),
            copiedLabel = ts("copied"),
            onClose = { terminalVisible = false }
        )
    }

    webUiTarget?.let { target ->
        PluginWebUiDialog(
            plugin = target,
            engine = engine,
            lang = langCode,
            onClose = { webUiTarget = null },
            onNotify = onNotify
        )
    }
}

@Composable
private fun rememberBannerBitmap(engine: PluginEngine, plugin: InstalledPlugin, refreshKey: Int): Bitmap? {
    val file = engine.store.bannerFile(plugin.id)
    return remember(plugin.id, refreshKey) {
        if (file.exists()) runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() else null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PluginCard(
    plugin: InstalledPlugin,
    banner: Bitmap?,
    colors: VanguardColors,
    ts: (String) -> String,
    busy: Boolean,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
    onAction: () -> Unit,
    onWebUi: () -> Unit,
    onUninstall: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, if (plugin.enabled) colors.accent.copy(alpha = 0.5f) else colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            if (banner != null) {
                Image(
                    bitmap = banner.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(92.dp)
                )
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = plugin.name,
                            color = colors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        val meta = buildString {
                            if (plugin.version.isNotBlank()) append(plugin.version)
                            if (plugin.author.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append("${ts("authorBy")} ${plugin.author}")
                            }
                        }
                        if (meta.isNotBlank()) {
                            Text(meta, color = colors.muted, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        PluginBadge(
                            text = if (plugin.enabled) ts("active") else ts("inactive"),
                            color = if (plugin.enabled) colors.ok else colors.muted
                        )
                        if (plugin.running) {
                            Spacer(Modifier.height(3.dp))
                            PluginBadge(text = ts("running"), color = colors.accent)
                        }
                    }
                }
                if (plugin.description.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(plugin.description, color = colors.muted, fontSize = 11.5.sp, lineHeight = 15.sp, maxLines = 3)
                }
                Spacer(Modifier.height(9.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (plugin.hasWebUi) {
                        PluginMiniButton(ts("btnWebUi"), colors.accent, filled = true, enabled = !busy) { onWebUi() }
                    }
                    if (plugin.hasAction) {
                        PluginMiniButton(ts("btnAction"), colors.accent2, enabled = !busy) { onAction() }
                    }
                    PluginMiniButton(
                        label = if (plugin.enabled) ts("btnDisable") else ts("btnEnable"),
                        color = if (plugin.enabled) colors.warn else colors.ok,
                        enabled = !busy,
                        onClick = { if (plugin.enabled) onDisable() else onEnable() }
                    )
                    PluginMiniButton(ts("btnUninstall"), colors.danger, enabled = !busy) { onUninstall() }
                }
            }
        }
    }
}

@Composable
private fun PluginBadge(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(7.dp), color = color.copy(alpha = 0.14f)) {
        Text(
            text = text,
            color = color,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
