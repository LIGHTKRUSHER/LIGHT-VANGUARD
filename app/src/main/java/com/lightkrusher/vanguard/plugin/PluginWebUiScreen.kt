package com.lightkrusher.vanguard.plugin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.net.URLDecoder
import java.util.concurrent.atomic.AtomicReference

/**
 * Serves a plugin's webroot over virtual hosts (plugin.local / mui.kernelsu.org) and provides
 * the virtual /internal/* assets, mirroring AxManager's AxPathHandler + AxWebLoader.
 */
class WebAssets(
    private val context: Context,
    private val plugin: InstalledPlugin,
    private val webDir: File
) {
    var extraResponseHeaders: Map<String, String> = emptyMap()

    private val insetsRef = AtomicReference(
        ":root {\n" +
            "\t--safe-area-inset-top: 0px;\n" +
            "\t--safe-area-inset-right: 0px;\n" +
            "\t--safe-area-inset-bottom: 0px;\n" +
            "\t--safe-area-inset-left: 0px;\n" +
            "\t--window-inset-top: var(--safe-area-inset-top, 0px);\n" +
            "\t--window-inset-bottom: var(--safe-area-inset-bottom, 0px);\n" +
            "\t--window-inset-left: var(--safe-area-inset-left, 0px);\n" +
            "\t--window-inset-right: var(--safe-area-inset-right, 0px);\n" +
            "\t--f7-safe-area-top: var(--window-inset-top, 0px) !important;\n" +
            "\t--f7-safe-area-bottom: var(--window-inset-bottom, 0px) !important;\n" +
            "\t--f7-safe-area-left: var(--window-inset-left, 0px) !important;\n" +
            "\t--f7-safe-area-right: var(--window-inset-right, 0px) !important;\n" +
            "}"
    )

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
        val t = top.coerceIn(0, 240)
        val b = bottom.coerceIn(0, 240)
        val l = left.coerceIn(0, 240)
        val r = right.coerceIn(0, 240)
        insetsRef.set(
            ":root {\n" +
                "\t--safe-area-inset-top: ${t}px;\n" +
                "\t--safe-area-inset-right: ${r}px;\n" +
                "\t--safe-area-inset-bottom: ${b}px;\n" +
                "\t--safe-area-inset-left: ${l}px;\n" +
                "\t--window-inset-top: var(--safe-area-inset-top, 0px);\n" +
                "\t--window-inset-bottom: var(--safe-area-inset-bottom, 0px);\n" +
                "\t--window-inset-left: var(--safe-area-inset-left, 0px);\n" +
                "\t--window-inset-right: var(--safe-area-inset-right, 0px);\n" +
                "\t--f7-safe-area-top: var(--window-inset-top, 0px) !important;\n" +
                "\t--f7-safe-area-bottom: var(--window-inset-bottom, 0px) !important;\n" +
                "\t--f7-safe-area-left: var(--window-inset-left, 0px) !important;\n" +
                "\t--f7-safe-area-right: var(--window-inset-right, 0px) !important;\n" +
                "}"
        )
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
            ).apply {
                if (extraResponseHeaders.isNotEmpty()) responseHeaders = extraResponseHeaders
            }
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
            val canvas = Canvas(out)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            out
        }
        val stream = ByteArrayOutputStream()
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
