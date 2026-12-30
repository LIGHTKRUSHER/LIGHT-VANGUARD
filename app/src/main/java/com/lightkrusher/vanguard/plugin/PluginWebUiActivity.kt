package com.lightkrusher.vanguard.plugin

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Full-screen plugin WebUI host, modeled after AxManager's WebUIActivity.
 *
 * Key parity points:
 * - Dedicated Activity with edge-to-edge WebView (not a Compose Dialog).
 * - Insets read from WindowInsetsCompat on the WebView and divided by density before
 *   being exposed as CSS pixels (--safe-area-inset-* / --window-inset-*).
 * - Back walks the WebView history first, then finishes.
 */
@SuppressLint("SetJavaScriptEnabled")
class PluginWebUiActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PLUGIN_ID = "plugin_id"

        fun intent(context: android.content.Context, pluginId: String): Intent =
            Intent(context, PluginWebUiActivity::class.java).putExtra(EXTRA_PLUGIN_ID, pluginId)

        private const val CSP =
            "frame-src https://plugin.local https://mui.kernelsu.org blob: data:; " +
                "form-action https://plugin.local https://mui.kernelsu.org"
    }

    private var webView: WebView? = null
    private var assets: WebAssets? = null
    private var insetsEnabled = true

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val pluginId = intent.getStringExtra(EXTRA_PLUGIN_ID)
        if (pluginId.isNullOrBlank()) {
            finish()
            return
        }
        val engine = PluginEngine.get(this)
        val plugin = engine.store.load().firstOrNull { it.id == pluginId }
        if (plugin == null) {
            finish()
            return
        }

        val webDir = engine.store.webrootDir(plugin.id)
        val webAssets = WebAssets(this, plugin, webDir).apply {
            // CSP header is attached by respond() for plugin webroot files.
            extraResponseHeaders = mapOf("Content-Security-Policy" to CSP)
        }
        assets = webAssets

        val wv = WebView(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mediaPlaybackRequiresUserGesture = false
            settings.setSupportZoom(false)
        }
        webView = wv

        // Same inset pipeline as AxManager: system bars + cutout, converted to CSS px.
        val density = resources.displayMetrics.density
        ViewCompat.setOnApplyWindowInsetsListener(wv) { view, windowInsets ->
            val inset = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            if (!insetsEnabled) {
                (view.layoutParams as? ViewGroup.MarginLayoutParams)?.let { params ->
                    params.setMargins(inset.left, inset.top, inset.right, inset.bottom)
                    view.layoutParams = params
                }
            }
            webAssets.setInsets(
                top = (inset.top / density).toInt().coerceIn(0, 240),
                bottom = (inset.bottom / density).toInt().coerceIn(0, 240),
                left = (inset.left / density).toInt().coerceIn(0, 240),
                right = (inset.right / density).toInt().coerceIn(0, 240)
            )
            WindowInsetsCompat.CONSUMED
        }

        val backCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val current = webView
                if (current != null && current.canGoBack()) current.goBack() else finish()
            }
        }
        onBackPressedDispatcher.addCallback(this, backCallback)

        val core = WebBridgeCore(
            context = this,
            webView = wv,
            plugin = plugin,
            engine = engine,
            onExit = { finish() },
            onCreateShortcut = { PluginShortcut.requestPluginManagerShortcut(this) }
        )
        wv.addJavascriptInterface(KsuWebBridge(core), "ksu")
        wv.addJavascriptInterface(AxeronWebBridge(core), "Axeron")

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (!request.isForMainFrame) return false
                if (isPluginPage(url)) return false
                if (url.scheme == "http" || url.scheme == "https") {
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, url)) }
                }
                return true
            }

            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? = webAssets.respond(request.url)

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
            }
        }
        wv.webChromeClient = object : WebChromeClient() {}
        wv.setDownloadListener { url, _, _, _, _ ->
            if (url.startsWith("http://") || url.startsWith("https://")) {
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
        }

        setContentView(wv)
        ViewCompat.requestApplyInsets(wv)
        // Let the first inset pass land before the page asks for /internal/insets.css.
        wv.post { wv.loadUrl("https://plugin.local/index.html") }
    }

    private fun isPluginPage(url: Uri): Boolean =
        url.host == "plugin.local" || url.host == "mui.kernelsu.org"

    override fun onDestroy() {
        runCatching { webView?.stopLoading() }
        runCatching { webView?.destroy() }
        webView = null
        assets = null
        super.onDestroy()
    }
}
