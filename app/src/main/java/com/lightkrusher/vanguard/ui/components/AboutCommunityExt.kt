package com.lightkrusher.vanguard.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors

private data class CommunityLinkItem(
    val title: String,
    val subtitle: String,
    val url: String,
    val badgeColor: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutCommunityCard(langCode: String) {
    val context = LocalContext.current
    val colors = LocalVanguardColors.current
    val effLang = remember(langCode) { resolveEffectiveLang(langCode) }
    val title = when (effLang) {
        "ja" -> "コミュニティと開発者支援"
        "zh" -> "社区与开发者支持"
        "es" -> "Comunidad y apoyo al desarrollador"
        "pt" -> "Comunidade e apoio ao desenvolvedor"
        "ru" -> "Сообщество и поддержка разработчика"
        "fil" -> "Komunidad at Suporta sa Developer"
        "vi" -> "Cộng đồng & Hỗ trợ nhà phát triển"
        "en" -> "Community & Developer Support"
        else -> "Komunitas & Dukungan Developer"
    }
    val subtitle = when (effLang) {
        "ja" -> "LIGHTKrusher の公式チャンネルをフォローして開発を支援"
        "zh" -> "关注 LIGHTKrusher 官方频道并支持项目开发"
        "es" -> "Sigue los canales oficiales de LIGHTKrusher y apoya el desarrollo"
        "pt" -> "Siga os canais oficiais do LIGHTKrusher e apoie o desenvolvimento"
        "ru" -> "Подписывайтесь на каналы LIGHTKrusher и поддерживайте разработку"
        "fil" -> "Sundan ang mga opisyal na channel ng LIGHTKrusher at suportahan ang pagbuo"
        "vi" -> "Theo dõi các kênh chính thức của LIGHTKrusher và ủng hộ phát triển"
        "en" -> "Follow official LIGHTKrusher channels & support development"
        else -> "Ikuti kanal resmi LIGHTKrusher & dukung pengembangan"
    }

    val links = remember {
        listOf(
            CommunityLinkItem("YouTube • @LIGHTKrusher", "Tutorial, Update & Showcase", "https://youtube.com", Color(0xFFEF4444)),
            CommunityLinkItem("TikTok • @lightkrusher", "Short Tips & Tweaks", "https://tiktok.com", Color(0xFFEC4899)),
            CommunityLinkItem("Telegram • @LIGHTKrusher", "Komunitas & Diskusi Langsung", "https://t.me/lightkrushercommunity", Color(0xFF38BDF8)),
            CommunityLinkItem("Saweria • Dukung Developer", "Donasi Lokal (ID)", "https://saweria.co", Color(0xFFF59E0B)),
            CommunityLinkItem("PayPal • Global Support", "International Donation", "https://paypal.me", Color(0xFF6366F1))
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = title,
                        color = colors.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                links.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, item.badgeColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(item.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.onFailure {
                                    Toast.makeText(context, "Link: ${item.url}", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = item.subtitle, color = colors.muted, fontSize = 10.5.sp)
                        }
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = item.badgeColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompatibilityNoticeCard(langCode: String) {
    val colors = LocalVanguardColors.current
    val effLang = remember(langCode) { resolveEffectiveLang(langCode) }
    val title = when (effLang) {
        "ja" -> "互換性とシステム制限に関する注意"
        "zh" -> "兼容性与系统限制说明"
        "es" -> "Aviso de compatibilidad y límites del sistema"
        "pt" -> "Aviso de compatibilidade e limites do sistema"
        "ru" -> "Совместимость и системные ограничения"
        "fil" -> "Paunawa sa Compatibility at Mga Limitasyon ng System"
        "vi" -> "Lưu ý về khả năng tương thích và giới hạn hệ thống"
        "en" -> "Compatibility & System Limits Notice"
        else -> "Catatan Kompatibilitas & Batasan Sistem"
    }
    val notes = when (effLang) {
        "ja" -> listOf(
            "一部の調整・最適化コマンド（bg-dexopt-job や特定のカーネルパラメーターなど）は、非rootのShizuku（UID 2000）では、各ROM（MIUI、HyperOS、ColorOS、OneUIなど）のセキュリティポリシーにより制限されます。",
            "Logsタブに exit=255 または (Failure) が表示されても、アプリのバグや故障ではありません。デバイスのシステムがそのコマンドをRoot（UID 0）専用として制限しています。",
            "Game Engineタブのアプリごとの代替機能を使うか、お使いのROMでサポートされていない調整項目は無視してください。"
        )
        "zh" -> listOf(
            "部分 tweak 或优化命令（例如 bg-dexopt-job 或特定内核参数）会受到各 ROM（MIUI、HyperOS、ColorOS、OneUI 等）安全策略的限制，无法通过非 Root Shizuku（UID 2000）执行。",
            "如果 Logs 标签页出现 exit=255 或 (Failure)，这并非应用程序错误或损坏，而是设备系统将该命令限制为仅 Root（UID 0）可用。",
            "请使用 Game Engine 标签页中的按应用替代功能，或忽略设备 ROM 不支持的 tweak。"
        )
        "es" -> listOf(
            "Algunos comandos de ajuste u optimización (como bg-dexopt-job o ciertos parámetros del kernel) están restringidos por las políticas de seguridad de cada ROM (MIUI, HyperOS, ColorOS, OneUI, etc.) en el modo Shizuku sin root (UID 2000).",
            "Si aparece exit=255 o (Failure) en la pestaña Logs, no es un error ni un fallo de la aplicación; el sistema del dispositivo ha bloqueado ese comando para permitirlo solo con acceso Root (UID 0).",
            "Usa las alternativas por aplicación de la pestaña Game Engine o ignora los ajustes no compatibles con la ROM de tu dispositivo."
        )
        "pt" -> listOf(
            "Alguns comandos de ajuste ou otimização (como bg-dexopt-job ou certos parâmetros do kernel) são restringidos pelas políticas de segurança de cada ROM (MIUI, HyperOS, ColorOS, OneUI etc.) no modo Shizuku sem root (UID 2000).",
            "Se aparecer exit=255 ou (Failure) na aba Logs, isso não é um bug nem uma falha do aplicativo; o sistema do dispositivo bloqueou esse comando para permitir apenas acesso Root (UID 0).",
            "Use os recursos alternativos por aplicativo na aba Game Engine ou ignore os ajustes não compatíveis com a ROM do seu dispositivo."
        )
        "ru" -> listOf(
            "Некоторые команды настройки и оптимизации (например, bg-dexopt-job или отдельные параметры ядра) ограничены политиками безопасности ROM (MIUI, HyperOS, ColorOS, OneUI и др.) в режиме Shizuku без root (UID 2000).",
            "Если на вкладке Logs отображается exit=255 или (Failure), это не ошибка приложения и не его поломка: система устройства разрешает эту команду только с Root-доступом (UID 0).",
            "Используйте альтернативные настройки для отдельных приложений на вкладке Game Engine или пропустите твики, не поддерживаемые ROM вашего устройства."
        )
        "fil" -> listOf(
            "May ilang tweak o optimization command (gaya ng bg-dexopt-job o ilang kernel parameter) na nililimitahan ng security policy ng bawat ROM (MIUI, HyperOS, ColorOS, OneUI, atbp.) sa non-root Shizuku mode (UID 2000).",
            "Kung makita ang exit=255 o (Failure) sa tab na Logs, hindi ito bug o sira ng app; nililimitahan ng system ng device ang command na iyon para sa Root access lang (UID 0).",
            "Gamitin ang per-app na alternatibo sa tab na Game Engine o huwag gamitin ang tweak na hindi suportado ng ROM ng iyong device."
        )
        "vi" -> listOf(
            "Một số lệnh tinh chỉnh hoặc tối ưu hóa (như bg-dexopt-job hay một số tham số kernel) bị chính sách bảo mật của từng ROM (MIUI, HyperOS, ColorOS, OneUI, v.v.) giới hạn khi dùng Shizuku không root (UID 2000).",
            "Nếu tab Logs hiển thị exit=255 hoặc (Failure), đây không phải lỗi hay hỏng ứng dụng; hệ thống thiết bị chỉ cho phép lệnh đó với quyền Root (UID 0).",
            "Hãy dùng tính năng thay thế theo từng ứng dụng trong tab Game Engine hoặc bỏ qua tinh chỉnh không được ROM của thiết bị hỗ trợ."
        )
        "en" -> listOf(
            "Some tweak or optimization commands (such as bg-dexopt-job or certain kernel parameters) are restricted by each ROM's security policies (MIUI, HyperOS, ColorOS, OneUI, etc.) in non-root Shizuku mode (UID 2000).",
            "If exit=255 or (Failure) appears on the Logs tab, it is not an app bug or malfunction; your device system has locked that command to Root access only (UID 0).",
            "Use the per-app alternatives on the Game Engine tab, or skip tweaks that your device ROM does not support."
        )
        else -> listOf(
            "Beberapa perintah tweak atau optimasi (seperti bg-dexopt-job atau parameter kernel tertentu) dibatasi oleh kebijakan keamanan masing-masing ROM (MIUI, HyperOS, ColorOS, OneUI, dll.) untuk mode non-root Shizuku (UID 2000).",
            "Jika pada tab Logs muncul kode exit=255 atau (Failure), hal tersebut bukan bug atau kerusakan aplikasi, melainkan sistem perangkat yang mengunci perintah tersebut khusus untuk akses Root (UID 0).",
            "Gunakan fitur alternatif per-aplikasi pada tab Game Engine atau abaikan tweak yang tidak didukung oleh ROM perangkat Anda."
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    color = colors.text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                notes.forEachIndexed { index, note ->
                    Text(
                        text = "${index + 1}. $note",
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
