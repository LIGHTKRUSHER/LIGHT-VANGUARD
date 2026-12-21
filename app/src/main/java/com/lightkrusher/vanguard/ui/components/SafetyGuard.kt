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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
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
import com.lightkrusher.vanguard.data.restoreSavedGameLabSettings
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import kotlinx.coroutines.delay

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

    data class RestoreOutcome(val restored: Int, val attempted: Int) {
        val complete: Boolean get() = restored == attempted
    }

    fun executeEmergencyResetAll(context: Context, backend: VanguardBackend): RestoreOutcome {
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
            "settings delete secure theme_customization_overlay_packages",
            "settings put system show_touches 0",
            "settings put system pointer_location 0",
            "cmd sensor_privacy disable 0 camera",
            "cmd sensor_privacy disable 0 microphone",
            "cmd uimode night auto",
            "dumpsys deviceidle unforce",
            "cmd power set-fixed-performance-mode-enabled false",
            "cmd thermalservice reset",
            "sysctl -w vm.swappiness=60",
            "dumpsys battery reset"
        )
        var restored = 0
        resetCommands.forEach { cmd ->
            if (backend.runShellCommand(cmd)) restored += 1
        }
        val catalogSize = backend.getCatalog().size
        restored += backend.restoreAll()
        val attempted = resetCommands.size + catalogSize
        val gameLabResult = restoreSavedGameLabSettings(context, backend)
        return RestoreOutcome(
            restored = restored + gameLabResult.restored,
            attempted = attempted + gameLabResult.attempted
        )
    }
}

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

    val titleText = when (langCode) {
        "ja" -> "システム変更に関する注意"
        "zh" -> "系统修改须知"
        "es" -> "Aviso sobre modificaciones del sistema"
        "pt" -> "Aviso sobre modificações do sistema"
        "ru" -> "Предупреждение об изменении системы"
        "fil" -> "Paalala sa Pagbabago ng System"
        "vi" -> "Lưu ý về chỉnh sửa hệ thống"
        "en" -> "System Modification Notice"
        else -> "Peringatan Penggunaan & Keamanan"
    }
    val bodyText = when (langCode) {
        "ja" -> "LIGHT Vanguard は Shizuku (UID 2000) または Root (UID 0) を通じてシステムコマンドを実行します。DPI、Debloater、SurfaceFlinger、カスタムシェルの設定を誤ると、画面の不具合やブートループが発生することがあります。\n\n" +
            "• Android/SystemUI の重要なパッケージを凍結・削除しないでください。\n" +
            "• 不安定になった場合は、内蔵のバックアップ/復元または緊急リセットを使用してください。\n" +
            "• 変更はご自身の責任で行ってください。"
        "zh" -> "LIGHT Vanguard 通过 Shizuku (UID 2000) 或 Root (UID 0) 执行系统命令。DPI、Debloater、SurfaceFlinger 或自定义 Shell 设置错误可能导致界面异常或无法启动。\n\n" +
            "• 请勿冻结或卸载 Android/SystemUI 核心软件包。\n" +
            "• 若系统不稳定，请使用内置备份/还原或紧急重置功能。\n" +
            "• 所有修改风险由用户自行承担。"
        "es" -> "LIGHT Vanguard ejecuta comandos del sistema mediante Shizuku (UID 2000) o Root (UID 0). Los valores incorrectos de DPI, Debloater, SurfaceFlinger o scripts de shell pueden causar fallos visuales o un bucle de arranque.\n\n" +
            "• No congeles ni desinstales paquetes esenciales de Android/SystemUI.\n" +
            "• Si el sistema se vuelve inestable, usa la copia de seguridad/restauración o el reinicio de emergencia.\n" +
            "• Toda modificación queda bajo tu responsabilidad."
        "pt" -> "O LIGHT Vanguard executa comandos do sistema pelo Shizuku (UID 2000) ou Root (UID 0). Valores incorretos de DPI, Debloater, SurfaceFlinger ou scripts shell podem causar falhas visuais ou um ciclo de reinicialização.\n\n" +
            "• Não congele nem desinstale pacotes essenciais do Android/SystemUI.\n" +
            "• Se o sistema ficar instável, use o backup/restauração ou a redefinição de emergência.\n" +
            "• Todas as modificações são de responsabilidade do usuário."
        "ru" -> "LIGHT Vanguard выполняет системные команды через Shizuku (UID 2000) или Root (UID 0). Неверные значения DPI, Debloater, SurfaceFlinger или пользовательских shell-команд могут вызвать сбои интерфейса или циклическую перезагрузку.\n\n" +
            "• Не замораживайте и не удаляйте основные пакеты Android/SystemUI.\n" +
            "• При нестабильной работе используйте встроенное резервное копирование/восстановление или аварийный сброс.\n" +
            "• Все изменения выполняются на ваш риск."
        "fil" -> "Nagpapatakbo ang LIGHT Vanguard ng mga system command gamit ang Shizuku (UID 2000) o Root (UID 0). Ang maling value sa DPI, Debloater, SurfaceFlinger, o custom shell script ay maaaring magdulot ng UI glitch o bootloop.\n\n" +
            "• Huwag kailanman i-freeze o i-uninstall ang mahahalagang Android/SystemUI package.\n" +
            "• Kung maging hindi stable ang system, gamitin ang built-in na Backup/Restore o Emergency Reset.\n" +
            "• Ang lahat ng pagbabago ay nasa sarili mong pananagutan."
        "vi" -> "LIGHT Vanguard thực thi các lệnh hệ thống qua Shizuku (UID 2000) hoặc Root (UID 0). Thiết lập sai DPI, Debloater, SurfaceFlinger hoặc lệnh shell tùy chỉnh có thể gây lỗi hiển thị hoặc treo khởi động.\n\n" +
            "• Không đóng băng hoặc gỡ bỏ các gói lõi của Android/SystemUI.\n" +
            "• Nếu hệ thống mất ổn định, hãy dùng Backup/Restore hoặc Khôi phục khẩn cấp.\n" +
            "• Mọi thay đổi do người dùng tự chịu trách nhiệm."
        "en" -> "LIGHT Vanguard executes system-level commands via Shizuku (UID 2000) or Root (UID 0). Incorrect values for DPI, Debloater, SurfaceFlinger, or custom shell scripts may cause UI glitches or a boot loop.\n\n" +
            "• Never freeze or uninstall core Android/SystemUI packages.\n" +
            "• If anything becomes unstable, use the built-in Backup/Restore or Emergency Reset.\n" +
            "• All modifications are performed at your own risk."
        else -> "LIGHT Vanguard menjalankan perintah tingkat sistem melalui Shizuku (UID 2000) atau Root (UID 0). Kesalahan pengaturan pada DPI, Debloater, SurfaceFlinger, atau skrip shell kustom dapat menyebabkan gangguan layar atau bootloop.\n\n" +
            "• Jangan pernah membekukan/menghapus paket inti Android atau SystemUI.\n" +
            "• Gunakan fitur Backup/Restore dan Emergency Reset jika sistem tidak stabil.\n" +
            "• Segala risiko penggunaan ditanggung oleh pengguna."
    }
    val checkLabel = when (langCode) {
        "ja" -> "注意事項を読み、すべての責任を負うことに同意します。"
        "zh" -> "我已阅读说明并愿意承担全部责任。"
        "es" -> "He leído la guía y acepto toda la responsabilidad."
        "pt" -> "Li as instruções e aceito total responsabilidade."
        "ru" -> "Я прочитал(а) инструкцию и принимаю на себя всю ответственность."
        "fil" -> "Nabasa ko ang gabay at tinatanggap ko ang buong pananagutan."
        "vi" -> "Tôi đã đọc hướng dẫn và chấp nhận hoàn toàn trách nhiệm."
        "en" -> "I have read the guide and accept full responsibility."
        else -> "Saya telah membaca catatan ini dan memahami risikonya."
    }
    val btnLabel = if (countdown > 0) {
        when (langCode) {
            "ja" -> "お待ちください (${countdown}秒)..."
            "zh" -> "请稍候 (${countdown}秒)..."
            "es" -> "Espera (${countdown}s)..."
            "pt" -> "Aguarde (${countdown}s)..."
            "ru" -> "Подождите (${countdown} с)..."
            "fil" -> "Maghintay (${countdown}s)..."
            "vi" -> "Vui lòng đợi (${countdown}s)..."
            "en" -> "Please wait (${countdown}s)..."
            else -> "Tunggu sebentar (${countdown}dtk)..."
        }
    } else {
        when (langCode) {
            "ja" -> "理解して同意する"
            "zh" -> "我已了解并同意"
            "es" -> "Entiendo y acepto"
            "pt" -> "Entendo e aceito"
            "ru" -> "Понимаю и согласен(на)"
            "fil" -> "Naiintindihan Ko at Sumasang-ayon"
            "vi" -> "Tôi hiểu và đồng ý"
            "en" -> "I Understand & Agree"
            else -> "Saya Mengerti & Setuju"
        }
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
verticalAlignment = Alignment.Top
) {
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
@Composable
fun HighRiskConfirmDialog(
featureName: String,
warningDetail: String,
langCode: String = "id",
onConfirm: () -> Unit,
onDismiss: () -> Unit
) {
val colors = LocalVanguardColors.current
var secondsLeft by remember { mutableIntStateOf(15) }
val titleText = when (langCode) {
    "ja" -> "高リスク操作の警告"
    "zh" -> "高风险操作警告"
    "es" -> "Advertencia de acción de alto riesgo"
    "pt" -> "Aviso de ação de alto risco"
    "ru" -> "Предупреждение: высокий риск"
    "fil" -> "Babala sa High-Risk na Aksyon"
    "vi" -> "Cảnh báo thao tác rủi ro cao"
    "en" -> "High-Risk Zone Warning"
    else -> "Peringatan Zona Bahaya"
}
val cancelText = when (langCode) {
    "ja" -> "キャンセル"
    "zh" -> "取消"
    "es" -> "Cancelar"
    "pt" -> "Cancelar"
    "ru" -> "Отмена"
    "fil" -> "Kanselahin"
    "vi" -> "Hủy"
    "en" -> "Cancel"
    else -> "Batal"
}
val proceedText = when (langCode) {
    "ja" -> "続行"
    "zh" -> "继续"
    "es" -> "Continuar"
    "pt" -> "Continuar"
    "ru" -> "Продолжить"
    "fil" -> "Magpatuloy"
    "vi" -> "Tiếp tục"
    "en" -> "Proceed"
    else -> "Lanjutkan"
}
Dialog(onDismissRequest = onDismiss) {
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
contentAlignment = Alignment.Center
) {
Icon(
imageVector = Icons.Rounded.Warning,
contentDescription = null,
tint = colors.danger,
modifier = Modifier.size(22.dp)
)
}
Column {
Text(
text = titleText,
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
}
Text(
text = warningDetail,
color = Color(0xFFE5E7EB),
fontSize = 12.sp,
lineHeight = 17.5.sp
)
Row(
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
text = cancelText,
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
text = proceedText,
fontSize = 12.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
}
@Composable
fun AutoRevertResolutionDialog(
appliedSummary: String,
langCode: String = "id",
onKeepChanges: () -> Unit,
onRevertNow: () -> Unit
) {
val colors = LocalVanguardColors.current
var secondsLeft by remember { mutableIntStateOf(15) }
val titleText = when (langCode) {
    "ja" -> "画面設定の確認"
    "zh" -> "确认显示设置"
    "es" -> "Confirmar configuración de pantalla"
    "pt" -> "Confirmar configuração da tela"
    "ru" -> "Подтвердите настройки экрана"
    "fil" -> "Kumpirmahin ang Display Settings"
    "vi" -> "Xác nhận cấu hình hiển thị"
    "en" -> "Confirm Display Configuration"
    else -> "Konfirmasi Tampilan Layar"
}
val timeoutText = when (langCode) {
    "ja" -> "確認しない場合、${secondsLeft}秒後に画面設定を自動で初期状態に戻します。"
    "zh" -> "如果未确认，${secondsLeft}秒后将自动恢复屏幕默认设置。"
    "es" -> "Si no confirmas, la pantalla volverá al estado original en ${secondsLeft}s."
    "pt" -> "Sem confirmação, a tela voltará ao padrão em ${secondsLeft}s."
    "ru" -> "Без подтверждения настройки экрана будут сброшены через ${secondsLeft} с."
    "fil" -> "Kung hindi makukumpirma, ibabalik sa default ang screen sa loob ng ${secondsLeft}s."
    "vi" -> "Nếu không xác nhận, màn hình sẽ tự động khôi phục mặc định sau ${secondsLeft} giây."
    "en" -> "Screen settings will revert to the default in ${secondsLeft}s unless confirmed."
    else -> "Jika tidak dikonfirmasi, pengaturan layar akan kembali ke default dalam ${secondsLeft} detik."
}
val revertText = when (langCode) {
    "ja" -> "今すぐ戻す"
    "zh" -> "立即还原"
    "es" -> "Revertir ahora"
    "pt" -> "Reverter agora"
    "ru" -> "Сбросить сейчас"
    "fil" -> "Ibalik Ngayon"
    "vi" -> "Khôi phục ngay"
    "en" -> "Revert Now"
    else -> "Kembalikan"
}
val keepText = when (langCode) {
    "ja" -> "このまま使用"
    "zh" -> "保留设置"
    "es" -> "Conservar"
    "pt" -> "Manter"
    "ru" -> "Оставить"
    "fil" -> "Panatilihin"
    "vi" -> "Giữ nguyên"
    "en" -> "Keep"
    else -> "Simpan"
}
LaunchedEffect(Unit) {
while (secondsLeft > 0) {
delay(1000L)
secondsLeft -= 1
}
onRevertNow()
}
Dialog(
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
text = titleText,
color = colors.text,
fontSize = 15.sp,
fontWeight = FontWeight.Bold,
textAlign = TextAlign.Center
)
Text(
text = appliedSummary,
color = colors.accent,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold,
textAlign = TextAlign.Center
)
Text(
text = timeoutText,
color = Color(0xFFD1D5DB),
fontSize = 12.sp,
textAlign = TextAlign.Center,
lineHeight = 17.sp
)
LinearProgressIndicator(
progress = { secondsLeft / 15f },
modifier = Modifier
.fillMaxWidth()
.height(6.dp)
.clip(RoundedCornerShape(99.dp)),
color = colors.accent,
trackColor = Color.White.copy(alpha = 0.12f)
)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
Button(
onClick = onRevertNow,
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
text = revertText,
fontSize = 12.5.sp,
fontWeight = FontWeight.SemiBold
)
}
Button(
onClick = onKeepChanges,
modifier = Modifier
.weight(1f)
.height(42.dp),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = keepText,
fontSize = 12.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
}
