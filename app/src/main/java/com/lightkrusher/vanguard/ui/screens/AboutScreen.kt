package com.lightkrusher.vanguard.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.R
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.ui.components.AccentPanelCard
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import com.lightkrusher.vanguard.update.ReleaseUpdate
import com.lightkrusher.vanguard.update.canPostUpdateNotifications
import com.lightkrusher.vanguard.update.checkLatestRelease
import com.lightkrusher.vanguard.update.logUpdateCheckFailure
import com.lightkrusher.vanguard.update.saveUpdateCheckTime
import com.lightkrusher.vanguard.update.UpdateNotifications
import com.lightkrusher.vanguard.update.updateCheckUiCopy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AboutScreen(
    langCode: String = "auto",
    resumeTick: Int = 0,
    onUpdateFound: (ReleaseUpdate) -> Unit = {}
) {
    val colors = LocalVanguardColors.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val effLang = remember(langCode) { resolveEffectiveLang(langCode) }
    val copy = remember(effLang) { updateCheckUiCopy(effLang) }

    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0.3"
    }

    var isChecking by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var alertsEnabled by remember { mutableStateOf(canPostUpdateNotifications(context)) }

    LaunchedEffect(resumeTick) {
        alertsEnabled = canPostUpdateNotifications(context)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        alertsEnabled = canPostUpdateNotifications(context)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

        AccentPanelCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = copy.sectionTitle,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.text
                        )
                        Text(
                            text = copy.installedLabel.replace("%s", versionName),
                            fontSize = 11.5.sp,
                            color = colors.muted
                        )
                    }
                    Button(
                        onClick = {
                            if (isChecking) return@Button
                            isChecking = true
                            statusText = null
                            statusIsError = false
                            scope.launch {
                                try {
                                    val release = withContext(Dispatchers.IO) {
                                        checkLatestRelease(versionName)
                                    }
                                    saveUpdateCheckTime(context)
                                    if (release != null && release.updateAvailable) {
                                        onUpdateFound(release)
                                    } else {
                                        statusText = copy.upToDate.replace("%s", versionName)
                                        statusIsError = false
                                    }
                                } catch (error: Exception) {
                                    logUpdateCheckFailure(error)
                                    statusText = copy.checkFailed
                                    statusIsError = true
                                } finally {
                                    isChecking = false
                                }
                            }
                        },
                        enabled = !isChecking,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = Color(0xFF041018)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("check_updates_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = copy.checkNow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = if (isChecking) copy.checking else copy.checkNow,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                statusText?.let { msg ->
                    Text(
                        text = msg,
                        fontSize = 11.5.sp,
                        color = if (statusIsError) colors.warn else colors.ok,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (alertsEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = if (alertsEnabled) colors.ok else colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (alertsEnabled) copy.alertsActive else copy.alertsPrompt,
                        fontSize = 11.sp,
                        color = if (alertsEnabled) colors.text else colors.muted,
                        modifier = Modifier.weight(1f)
                    )
                    if (!alertsEnabled) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(intent) }
                                        .onFailure {
                                            val fallback = Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            runCatching { context.startActivity(fallback) }
                                        }
                                }
                            },
                            border = BorderStroke(1.dp, colors.accent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("enable_update_notifications_button")
                        ) {
                            Text(
                                text = copy.enableAlertsBtn,
                                fontSize = 11.5.sp,
                                color = colors.accent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (alertsEnabled) {
                    OutlinedButton(
                        onClick = {
                            val sent = UpdateNotifications.showTestUpdateNotification(context, versionName, effLang)
                            alertsEnabled = canPostUpdateNotifications(context)
                            statusIsError = !sent
                            statusText = if (sent) copy.testNotifSent else copy.alertsPrompt
                        },
                        border = BorderStroke(1.dp, colors.accent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("test_update_notification_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = copy.testNotifBtn,
                            fontSize = 12.sp,
                            color = colors.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
