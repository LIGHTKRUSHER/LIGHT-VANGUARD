package com.lightkrusher.vanguard.plugin

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.net.URLDecoder
import java.util.concurrent.atomic.AtomicReference

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PluginWebUiDialog(
    plugin: InstalledPlugin,
    engine: PluginEngine,
    lang: String,
    onClose: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val webDir = remember(plugin.id) { engine.store.webrootDir(plugin.id) }
    val assets = remember(plugin.id, webDir) { WebAssets(context, plugin, webDir) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }

    val density = LocalDensity.current
    val insetTop = WindowInsets.statusBars.getTop(density)
    val insetBottom = WindowInsets.navigationBars.getBottom(density)
    LaunchedEffect(insetTop, insetBottom) {
        assets.setInsets(insetTop, insetBottom, 0, 0)
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) wv.goBack() else onClose()
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF050811))) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.setSupportZoom(false)
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView,
                                request: WebResourceRequest
                            ): WebResourceResponse? = assets.respond(request.url)

                            override fun onPageFinished(view: WebView?, url: String?) {
                                loading = false
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        val core = WebBridgeCore(
                            context = ctx,
                            webView = this,
                            plugin = plugin,
                            engine = engine,
                            onExit = onClose,
                            onCreateShortcut = { PluginShortcut.requestPluginManagerShortcut(ctx) }
                        )
                        addJavascriptInterface(KsuWebBridge(core), "ksu")
                        addJavascriptInterface(AxeronWebBridge(core), "Axeron")
                        loadUrl("https://plugin.local/index.html")
                        webViewRef = this
                    }
                },
                update = { }
            )

            // Header overlay (back/close) + tiny progress bar.
            Surface(
                color = Color(0xCC0B1122),
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x3322D3EE),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = "←",
                            color = Color(0xFFEEF6FF),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable {
                                    val wv = webViewRef
                                    if (wv != null && wv.canGoBack()) wv.goBack() else onClose()
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Text(
                        text = plugin.name,
                        color = Color(0xFFEEF6FF),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x33F43F5E)
                    ) {
                        Text(
                            text = "✕",
                            color = Color(0xFFEEF6FF),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { onClose() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            if (loading) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    color = Color(0xFF22D3EE),
                    trackColor = Color(0x2222D3EE),
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding()
                )
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { webViewRef?.stopLoading() }
            runCatching { webViewRef?.destroy() }
            webViewRef = null
        }
    }
}

private class WebAssets(
    private val context: Context,
    private val plugin: InstalledPlugin,
    private val webDir: File
) {
    private val insetsRef = AtomicReference(":root {\n" +
        "\t--safe-area-inset-top: 28px;\n" +
        "\t--safe-area-inset-right: 0px;\n" +
        "\t--safe-area-inset-bottom: 24px;\n" +
        "\t--safe-area-inset-left: 0px;\n" +
        "\t--window-inset-top: var(--safe-area-inset-top, 0px);\n" +
        "\t--window-inset-bottom: var(--safe-area-inset-bottom, 0px);\n" +
        "\t--window-inset-left: var(--safe-area-inset-left, 0px);\n" +
        "\t--window-inset-right: var(--safe-area-inset-right, 0px);\n" +
        "\t--f7-safe-area-top: var(--window-inset-top, 0px) !important;\n" +
        "\t--f7-safe-area-bottom: var(--window-inset-bottom, 0px) !important;\n" +
        "\t--f7-safe-area-left: var(--window-inset-left, 0px) !important;\n" +
        "\t--f7-safe-area-right: var(--window-inset-right, 0px) !important;\n" +
        "}")

    private val colorsCss = """
        :root {
          --primary: #22D3EE; --onPrimary: #04121B;
          --primaryContainer: #0E3A4A; --onPrimaryContainer: #CFFAFE;
          --inversePrimary: #0E7490;
          --secondary: #3B82F6; --onSecondary: #041024;
          --secondaryContainer: #172A52; --onSecondaryContainer: #DBEAFE;
          --tertiary: #818CF8; --onTertiary: #0B1026;
          --tertiaryContainer: #232A5C; --onTertiaryContainer: #E0E7FF;
          --background: #050811; --onBackground: #EEF6FF;
          --surface: #0B1122; --onSurface: #EEF6FF;
          --surfaceVariant: #1B2438; --onSurfaceVariant: #8EA4C8;
          --surfaceTint: #22D3EE; --inverseSurface: #EEF6FF; --inverseOnSurface: #0B1122;
          --error: #F43F5E; --onError: #2A0510;
          --errorContainer: #4C1222; --onErrorContainer: #FFE4E6;
          --outline: #3A4A66; --outlineVariant: #22304A;
          --scrim: #000000;
          --surfaceBright: #1A2438; --surfaceDim: #080C16;
          --surfaceContainerLowest: #050811; --surfaceContainerLow: #0B1122;
          --surfaceContainer: #0F1729; --surfaceContainerHigh: #141E33;
          --surfaceContainerHighest: #1A2438;
          --tonalSurface: #0F1729;
          --filledCardContainerColor: #0E3A4A; --filledCardContentColor: #CFFAFE;
        }
    """.trimIndent()

    fun setInsets(top: Int, bottom: Int, left: Int, right: Int) {
        insetsRef.set(":root {\n" +
            "\t--safe-area-inset-top: ${top}px;\n" +
            "\t--safe-area-inset-right: ${right}px;\n" +
            "\t--safe-area-inset-bottom: ${bottom}px;\n" +
            "\t--safe-area-inset-left: ${left}px;\n" +
            "\t--window-inset-top: var(--safe-area-inset-top, 0px);\n" +
            "\t--window-inset-bottom: var(--safe-area-inset-bottom, 0px);\n" +
            "\t--window-inset-left: var(--safe-area-inset-left, 0px);\n" +
            "\t--window-inset-right: var(--safe-area-inset-right, 0px);\n" +
            "\t--f7-safe-area-top: var(--window-inset-top, 0px) !important;\n" +
            "\t--f7-safe-area-bottom: var(--window-inset-bottom, 0px) !important;\n" +
            "\t--f7-safe-area-left: var(--window-inset-left, 0px) !important;\n" +
            "\t--f7-safe-area-right: var(--window-inset-right, 0px) !important;\n" +
            "}")
    }

    fun respond(uri: Uri): WebResourceResponse? {
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path ?: "/"

        when {
            host == "kernelsu.js" -> return assetJs("plugin/kernelsu.js")
            host == "axeron.js" -> return assetJs("plugin/axeron.js")
            host == "plugin.local" || host == "mui.kernelsu.org" -> {
                return when (path) {
                    "/internal/insets.css" -> textCss(insetsRef.get())
                    "/internal/colors.css" -> textCss(colorsCss)
                    "/internal/kernelsu.js", "/kernelsu.js" -> assetJs("plugin/kernelsu.js")
                    "/internal/axeron.js", "/axeron.js" -> assetJs("plugin/axeron.js")
                    else -> serveWebroot(path)
                }
            }
            scheme == "ksu" && host == "icon" -> return packageIcon(path.trim('/'))
            host == "package.icon" -> return packageIcon(path.trim('/'))
        }
        return null
    }

    private fun textCss(css: String): WebResourceResponse = WebResourceResponse(
        "text/css", "utf-8", ByteArrayInputStream(css.toByteArray(Charsets.UTF_8))
    )

    private fun assetJs(asset: String): WebResourceResponse? = try {
        WebResourceResponse("application/javascript", "utf-8", context.assets.open(asset))
    } catch (_: Throwable) {
        null
    }

    private fun serveWebroot(path: String): WebResourceResponse? {
        val rel = runCatching { URLDecoder.decode(path, "UTF-8") }.getOrDefault(path)
            .trimStart('/').ifEmpty { "index.html" }
        return try {
            val candidate = File(webDir, rel)
            val root = webDir.canonicalPath + File.separator
            if (!candidate.canonicalPath.startsWith(root)) return null
            if (!candidate.exists() || candidate.isDirectory) return null
            val mime = guessMime(rel)
            WebResourceResponse(
                mime,
                if (mime.startsWith("text/") || mime.contains("javascript") || mime.contains("json")) "utf-8" else null,
                FileInputStream(candidate)
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun packageIcon(pkg: String): WebResourceResponse? = try {
        val pm = context.packageManager
        val info = pm.getApplicationInfo(pkg, 0)
        val drawable = info.loadIcon(pm)
        val size = 128
        val bitmap = if (drawable is android.graphics.drawable.BitmapDrawable) {
            Bitmap.createScaledBitmap(drawable.bitmap, size, size, true)
        } else {
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(Canvas(out))
            out
        }
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        WebResourceResponse("image/png", null, ByteArrayInputStream(stream.toByteArray()))
    } catch (_: Throwable) {
        null
    }

    private fun guessMime(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html"
        "js", "mjs" -> "application/javascript"
        "css" -> "text/css"
        "json" -> "application/json"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "ico" -> "image/x-icon"
        "woff" -> "font/woff"
        "woff2" -> "font/woff2"
        "ttf" -> "font/ttf"
        "mp3" -> "audio/mpeg"
        "mp4" -> "video/mp4"
        "wasm" -> "application/wasm"
        else -> "application/octet-stream"
    }
}
