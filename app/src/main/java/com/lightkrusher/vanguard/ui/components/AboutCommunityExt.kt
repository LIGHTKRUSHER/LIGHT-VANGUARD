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
        "en" -> "Community & Developer Support"
        else -> "Komunitas & Dukungan Developer"
    }
    val subtitle = when (effLang) {
        "ja" -> "LIGHTKrusher の公式チャンネルをフォローして開発を支援"
        "zh" -> "关注 LIGHTKrusher 官方频道并支持项目开发"
        "es" -> "Sigue los canales oficiales de LIGHTKrusher y apoya el desarrollo"
        "pt" -> "Siga os canais oficiais do LIGHTKrusher e apoie o desenvolvimento"
        "ru" -> "Подписывайтесь на каналы LIGHTKrusher и поддерживайте разработку"
        "en" -> "Follow official LIGHTKrusher channels & support development"
        else -> "Ikuti kanal resmi LIGHTKrusher & dukung pengembangan"
    }

    val links = remember {
        listOf(
            CommunityLinkItem("YouTube • @LIGHTKrusher", "Tutorial, Update & Showcase", "https://youtube.com", Color(0xFFEF4444)),
            CommunityLinkItem("TikTok • @lightkrusher", "Short Tips & Tweaks", "https://tiktok.com", Color(0xFFEC4899)),
            CommunityLinkItem("Telegram • @LIGHTKrusher", "Komunitas & Diskusi Langsung", "https://t.me", Color(0xFF38BDF8)),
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
