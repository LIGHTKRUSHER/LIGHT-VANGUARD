package com.lightkrusher.vanguard.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.R
import com.lightkrusher.vanguard.ui.components.AccentPanelCard
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors

@Composable
fun AboutScreen() {
    val colors = LocalVanguardColors.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0.3"
    }

    AccentPanelCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.dev),
                contentDescription = "LightKrusher",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .border(2.dp, colors.accent, CircleShape)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "LIGHT Vanguard v$versionName",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text
            )
            Text(
                text = "Developer: LightKrusher",
                fontSize = 12.sp,
                color = colors.muted
            )
            Text(
                text = "Telegram: t.me/lightkrushercommunity",
                fontSize = 12.sp,
                color = colors.accent,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable {
                    runCatching { uriHandler.openUri("https://t.me/lightkrushercommunity") }
                }
            )
            Text(
                text = "MagiskModule: https://magiskmodule.com official",
                fontSize = 12.sp,
                color = colors.accent,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable {
                    runCatching { uriHandler.openUri("https://www.magiskmodule.com/author/lightkrusher") }
                }
            )
        }
    }
}
