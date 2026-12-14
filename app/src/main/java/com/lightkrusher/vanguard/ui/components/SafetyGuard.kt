package com.lightkrusher.vanguard.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import kotlinx.coroutines.delay

/**
 * Daftar paket inti Android yang dilarang keras dihapus atau dibekukan oleh Smart Debloater
 * untuk mencegah bootloop atau SystemUI crash.
 */
object VanguardSafetyWhitelist {
    val PROTECTED_PACKAGES: Set<String> = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.providers.settings",
        "com.android.providers.telephony",
        "com.android.providers.contacts",
        "com.android.providers.media",
        "com.android.inputmethod.latin",
        "com.android.shell",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.webview",
        "com.google.android.webview",
        "com.android.bluetooth",
        "com.android.wifi",
        "com.android.nfc",
        "com.android.se",
        "com.android.keychain",
        "com.android.externalstorage",
        "moe.shizuku.privileged.api",
        "com.lightkrusher.vanguard"
    )

    fun isProtectedPackage(packageName: String): Boolean {
        val pkg = packageName.trim().lowercase()
        if (pkg in PROTECTED_PACKAGES) return true
        return pkg.startsWith("android.") ||
            pkg.startsWith("com.android.internal") ||
            pkg.contains("systemui") ||
            pkg.contains("launcher")
    }

    /**
     * Eksekusi Emergency Reset All: mengembalikan seluruh parameter sistem
     * (Resolusi, DPI, Animasi, Refresh Rate, Private DNS, Heads-Up, Sensor, Battery, Thermal)
     * ke default pabrik dalam satu kali jalan.
     */
    fun executeEmergencyResetAll(backend: VanguardBackend): Int {
        val resetCommands = listOf(
            "wm size reset",
            "wm density reset",
            "settings put global window_animation_scale 1.0",
            "settings put global transition_animation_scale 1.0",
            "settings put global animator_duration_scale 1.0",
            "settings put global disable_window_blurs 0",
            "settings delete system min_refresh_rate",
            "settings delete system peak_refresh_rate",
            "settings put global private_dns_mode opportunistic",
            "settings delete global private_dns_specifier",
            "settings put global heads_up_notifications_enabled 1",
            "settings delete global policy_control",
            "settings delete secure icon_blacklist",
            "settings put system show_touches 0",
            "settings put system pointer_location 0",
            "cmd sensor_privacy disable 0 camera",
            "cmd sensor_privacy disable 0 microphone",
            "cmd power set-fixed-performance-mode-enabled false",
            "cmd thermalservice reset",
            "dumpsys battery reset"
        )
        resetCommands.forEach { cmd ->
            runCatching { backend.runShellCommand(cmd) }
        }
        return backend.restoreAll()
    }
}

/**
 * Lapisan 1: First-Launch Disclaimer Dialog (Wajib Baca + Checkbox + Jeda 3 Detik).
 */
@Composable
fun FirstLaunchDisclaimerDialog(
    langCode: String = "id",
    onAccepted: () -> Unit = {}
) {
    val context = LocalContext.current
    val colors = LocalVanguardColors.current
    val prefs = remember(context) {
        context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    }
    var alreadyAccepted by remember {
        mutableStateOf(prefs.getBoolean("vg_disclaimer_accepted_v1", false))
    }

    if (alreadyAccepted) return

    var checked by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(3) }

    LaunchedEffect(Unit) {
        while (countdown > 0) {
            delay(1000L)
            countdown -= 1
        }
    }

    val isEn = langCode == "en"
    val titleText = if (isEn) "System Modification Notice" else "Peringatan Penggunaan & Keamanan"
    val bodyText = if (isEn) {
        "LIGHT Vanguard executes system-level commands via Shizuku (UID 2000) or Root (UID 0). " +
            "Incorrect values on DPI, Debloater, SurfaceFlinger, or custom shell scripts may cause UI glitches or bootloop.\n\n" +
            "• Never freeze or uninstall core Android/SystemUI packages.\n" +
            "• Always use the built-in Backup/Restore and Emergency Reset if anything feels unstable.\n" +
            "• All modifications are performed at your own risk (Use at your own risk)."
    } else {
        "LIGHT Vanguard menjalankan perintah tingkat sistem melalui Shizuku (UID 2000) atau Root (UID 0). " +
            "Kesalahan pengaturan pada DPI, Debloater, SurfaceFlinger, atau skrip shell kustom dapat menyebabkan gangguan layar atau bootloop.\n\n" +
            "• Jangan pernah membekukan/menghapus paket inti Android atau SystemUI.\n" +
            "• Gunakan fitur Backup/Restore dan tombol Emergency Reset All jika terjadi kendala.\n" +
            "• Segala risiko penggunaan ditanggung oleh pengguna (Use at your own risk)."
    }
    val checkLabel = if (isEn) {
        "I have read the guide and accept full responsibility."
    } else {
        "Saya telah membaca catatan ini dan memahami risikonya."
    }
    val btnLabel = if (countdown > 0) {
        if (isEn) "Please wait (${countdown}s)..." else "Tunggu sebentar (${countdown}dtk)..."
    } else {
        if (isEn) "I Understand & Agree" else "Saya Mengerti & Setuju"
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD904070F))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF111625),
                border = BorderStroke(1.dp, colors.warn.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.warn.copy(alpha = 0.16f))
                                .border(1.dp, colors.warn.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = colors.warn,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column {
Text(
text = titleText,
color = colors.text,
fontSize = 16.sp,
fontWeight = FontWeight.Bold
)
Text(
text = "LIGHT Vanguard • Anti-Bootloop Guard",
color = colors.warn,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
Text(
text = bodyText,
color = Color(0xFFD1D5DB),
fontSize = 12.5.sp,
lineHeight = 18.5.sp
)
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(Color.White.copy(alpha = 0.04f))
.clickable { checked = !checked }
.padding(horizontal = 8.dp, vertical = 6.dp),
verticalAlignment = Alignment.CenterVertically
) {
Checkbox(
checked = checked,
onCheckedChange = { checked = it },
colors = CheckboxDefaults.colors(
checkedColor = colors.accent,
uncheckedColor = colors.muted
)
)
Text(
text = checkLabel,
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.Medium
)
}
Button(
onClick = {
prefs.edit().putBoolean("vg_disclaimer_accepted_v1", true).apply()
alreadyAccepted = true
onAccepted()
},
enabled = checked && countdown == 0,
modifier = Modifier
.fillMaxWidth()
.height(46.dp),
shape = RoundedCornerShape(14.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812),
disabledContainerColor = Color(0xFF1F2937),
disabledContentColor = Color(0xFF6B7280)
)
) {
Text(
text = btnLabel,
fontSize = 13.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
}
/**
• Lapisan 2: Usage Guide & Safety Banner di bagian atas setiap tab.
*/
@Composable
fun TabSafetyBanner(
title: String,
guideText: String,
isWarning: Boolean = false,
modifier: Modifier = Modifier
) {
val colors = LocalVanguardColors.current
val tint = if (isWarning) colors.warn else colors.accent
Surface(
modifier = modifier.fillMaxWidth(),
shape = RoundedCornerShape(14.dp),
color = tint.copy(alpha = 0.09f),
border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
) {
Row(
modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
horizontalArrangement = Arrangement.spacedBy(10.dp),
verticalAlignment = Alignment.Top) {
Icon(
imageVector = if (isWarning) Icons.Rounded.Warning else Icons.Rounded.Info,
contentDescription = null,
tint = tint,
modifier = Modifier
.size(18.dp)
.padding(top = 1.dp)
)
Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
Text(
text = title,
color = tint,
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
Text(
text = guideText,
color = Color(0xFFD1D5DB),
fontSize = 11.sp,
lineHeight = 15.5.sp
)
}
}
}
}
/**
• Lapisan 3: High-Risk Confirmation Dialog (Konfirmasi Ganda Zona Bahaya).
*/
@Composable
fun HighRiskConfirmDialog(
featureName: String,
warningDetail: String,
langCode: String = "id",
onConfirm: () -> Unit,
onDismiss: () -> Unit
) {
val colors = LocalVanguardColors.current
val isEn = langCode == "en"Dialog(onDismissRequest = onDismiss) {
Surface(
shape = RoundedCornerShape(22.dp),
color = Color(0xFF161118),
border = BorderStroke(1.2.dp, colors.danger.copy(alpha = 0.7f))
) {
Column(
modifier = Modifier.padding(18.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
Box(
modifier = Modifier
.size(40.dp)
.clip(CircleShape)
.background(colors.danger.copy(alpha = 0.18f)),
contentAlignment = Alignment.Center) {
Icon(
imageVector = Icons.Rounded.Warning,
contentDescription = null,
tint = colors.danger,
modifier = Modifier.size(22.dp)
)
}
Column {
Text(
text = if (isEn) "High-Risk Zone Warning" else "Peringatan Zona Bahaya",
color = colors.danger,
fontSize = 14.5.sp,
fontWeight = FontWeight.Bold
)
Text(
text = featureName,
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
}
}Text(
text = warningDetail,
color = Color(0xFFE5E7EB),
fontSize = 12.sp,
lineHeight = 17.5.sp
)Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
Button(
onClick = onDismiss,
modifier = Modifier
.weight(1f)
.height(42.dp),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color(0xFF262A36),
contentColor = colors.text
)
) {
Text(
text = if (isEn) "Cancel" else "Batal",
fontSize = 12.5.sp,
fontWeight = FontWeight.SemiBold
)
}
Button(
onClick = {
onConfirm()
onDismiss()
},
modifier = Modifier
.weight(1f)
.height(42.dp),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.danger,
contentColor = Color.White
)
) {
Text(
text = if (isEn) "Proceed" else "Lanjutkan",
fontSize = 12.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
}
/**
• Lapisan 4A: Auto-Revert Timer 15 Detik setelah mengubah DPI / Resolusi layar.
*/
@Composable
fun AutoRevertResolutionDialog(
appliedSummary: String,
langCode: String = "id",
onKeepChanges: () -> Unit,
onRevertNow: () -> Unit
) {
val colors = LocalVanguardColors.current
val isEn = langCode == "en"
var secondsLeft by remember { mutableIntStateOf(15) }LaunchedEffect(Unit) {
while (secondsLeft > 0) {
delay(1000L)
secondsLeft -= 1
}
onRevertNow()
}Dialog(
onDismissRequest = {},
properties = DialogProperties(
dismissOnBackPress = false,
dismissOnClickOutside = false
)
) {
Surface(
shape = RoundedCornerShape(22.dp),
color = Color(0xFF111625),
border = BorderStroke(1.2.dp, colors.accent.copy(alpha = 0.65f))
) {
Column(
modifier = Modifier.padding(18.dp),
verticalArrangement = Arrangement.spacedBy(12.dp),
horizontalAlignment = Alignment.CenterHorizontally
) {
Icon(
imageVector = Icons.Rounded.CheckCircle,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(34.dp)
)
Text(
text = if (isEn) "Confirm Display Configuration" else "Konfirmasi Tampilan Layar",
color = colors.text,
fontSize = 15.sp,
fontWeight = FontWeight.Bold,
textAlign = TextAlign.Center)
Text(
text = appliedSummary,
color = colors.accent,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold,
textAlign = TextAlign.Center)
Text(
text = if (isEn) {
"Screen will automatically revert to factory default in ${secondsLeft}s if not confirmed."
} else {
"Layar akan otomatis kembali ke resolusi pabrik dalam ${secondsLeft} detik jika tidak disimpan."
},
color = Color(0xFFD1D5DB),
fontSize = 12.sp,
textAlign = TextAlign.Center,
lineHeight = 17.sp
)LinearProgressIndicator(
progress = { secondsLeft / 15f },
modifier = Modifier
.fillMaxWidth()
.height(6.dp)
.clip(RoundedCornerShape(99.dp)),
color = colors.accent,
trackColor = Color.White.copy(alpha = 0.12f)
)Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
  • Button(
onClick = onRevertNow,
modifier = Modifier
.weight(1f)
.height(42.dp),
shape = RoundedCornerShape(12.dp),
@Composable
fun HighRiskConfirmDialog(
    featureName: String,
    warningDetail: String,
    langCode: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVanguardColors.current
    val effLang = remember(langCode) { resolveEffectiveLang(langCode) }
    val isId = effLang == "id"
    var secondsLeft by remember { mutableIntStateOf(3) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            kotlinx.coroutines.delay(1000L)
            secondsLeft -= 1
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0B1120),
            border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (isId) "Konfirmasi Risiko Tinggi" else "High-Risk Confirmation",
                        color = colors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = featureName,
                    color = colors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = warningDetail,
                    color = colors.muted,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                            contentColor = colors.text
                        )
                    ) {
                        Text(if (isId) "Batal" else "Cancel", fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            onConfirm()
                            onDismiss()
                        },
                        enabled = secondsLeft == 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.danger,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (secondsLeft > 0) {
                                "${if (isId) "Tunggu" else "Wait"} (${secondsLeft}s)"
                            } else {
                                if (isId) "Lanjutkan" else "Proceed"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
