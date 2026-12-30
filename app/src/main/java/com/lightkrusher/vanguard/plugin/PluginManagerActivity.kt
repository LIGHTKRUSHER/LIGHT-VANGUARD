package com.lightkrusher.vanguard.plugin

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.model.GlowTheme
import com.lightkrusher.vanguard.ui.theme.VanguardTheme
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Standalone Plugin Manager activity used by the pinned Home Screen shortcut ("Vanguard Plugins").
 * Runs in its own task (taskAffinity in AndroidManifest) so it appears as a separate card in Recents.
 */
class PluginManagerActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefs = remember { getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE) }
            val langPref = prefs.getString("vg_lang", "auto") ?: "auto"
            val langCode = resolveEffectiveLang(langPref, Locale.getDefault().language)
            val themeId = prefs.getString("vg_theme", "cyan") ?: "cyan"
            val theme = GlowTheme.entries.firstOrNull { it.id == themeId } ?: GlowTheme.CYAN
            var ready by remember { mutableStateOf(ShellExec.isReady()) }

            LaunchedEffect(Unit) {
                while (true) {
                    ready = ShellExec.isReady()
                    delay(2000)
                }
            }

            VanguardTheme(theme) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF050811))
                        .verticalScroll(rememberScrollState())
                        .padding(WindowInsets.statusBars.asPaddingValues())
                        .padding(WindowInsets.navigationBars.asPaddingValues())
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    PluginsScreen(
                        langCode = langCode,
                        shizukuReady = ready,
                        onNotify = { Toast.makeText(this@PluginManagerActivity, it, Toast.LENGTH_SHORT).show() },
                        onBack = { finish() }
                    )
                }
            }
        }
    }
}
