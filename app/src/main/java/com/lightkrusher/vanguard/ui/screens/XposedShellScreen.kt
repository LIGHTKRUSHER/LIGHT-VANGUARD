package com.lightkrusher.vanguard.ui.screens

import android.content.Context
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.model.AppInfo
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun XposedShellScreen(
    langCode: String,
    backend: VanguardBackend,
    installedApps: List<AppInfo>,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalVanguardColors.current
    val effLang = remember(langCode) { resolveEffectiveLang(langCode) }
    val isId = effLang == "id"

    val prefs = remember(context) {
        context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    }

    var targetPkg by remember {
        mutableStateOf(prefs.getString("vg_xposed_target_pkg", "") ?: "")
    }
    var showAppList by remember { mutableStateOf(false) }
    var searchApp by remember { mutableStateOf("") }

    // Bypass APK Installer Path
    var apkPath by remember {
        mutableStateOf("/sdcard/Download/app.apk")
    }

    // Per-App Locale
    var selectedAppLocale by remember { mutableStateOf("en-US") }

    // Mock GPS Coordinates
    var mockLat by remember { mutableStateOf("-6.2088") }
    var mockLon by remember { mutableStateOf("106.8456") }

    var lastActionResult by remember { mutableStateOf<String?>(null) }

    fun requirePkg(): String? {
        val pkg = targetPkg.trim()
        if (pkg.isEmpty()) {
            onNotify(if (isId) "Masukkan atau pilih package aplikasi target dulu!" else "Please enter or select a target app package first!")
            return null
        }
        return pkg
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = if (isId) "XPOSED-STYLE SHELL • Tanpa Root (UID 2000)" else "XPOSED-STYLE SHELL • No-Root (UID 2000)",
            guideText = if (isId) {
                "Menjalankan fitur ala modul Xposed menggunakan hak akses resmi ADB/Shizuku tanpa memodifikasi sistem atau Zygisk. " +
                    "Hindari memakai Mock GPS pada game kompetitif online."
            } else {
                "Executes Xposed-style capabilities using official ADB/Shizuku privileges without Zygisk hooks. " +
                    "Avoid using Mock GPS on online competitive games."
            }
        )

        // 1. TARGET APPLICATION SELECTOR
        XposedCard(
            icon = Icons.Rounded.PhoneAndroid,
            title = if (isId) "Aplikasi Target" else "Target Application",
            subtitle = if (isId) "Pilih paket aplikasi yang akan dimodifikasi" else "Select the target package name to modify"
        ) {
            OutlinedTextField(
                value = targetPkg,
                onValueChange = {
                    targetPkg = it
                    prefs.edit().putString("vg_xposed_target_pkg", it).apply()
                },
                singleLine = true,
                placeholder = {
                    Text("com.example.app", fontSize = 11.5.sp, color = colors.muted)
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedContainerColor = Color(0xFF0A0F1D),
                    unfocusedContainerColor = Color(0xFF0A0F1D),
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { showAppList = !showAppList },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent.copy(alpha = 0.16f),
                    contentColor = colors.accent
                )
            ) {
                Text(
                    text = if (showAppList) {
                        if (isId) "Tutup Daftar Aplikasi" else "Close App List"
                    } else {
                        if (isId) "Pilih dari Aplikasi Terinstal (${installedApps.size})" else "Pick Installed App (${installedApps.size})"
                    },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (showAppList) {
                OutlinedTextField(
                    value = searchApp,
                    onValueChange = { searchApp = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = if (isId) "Cari nama aplikasi..." else "Search app name...",
                            fontSize = 11.5.sp,
                            color = colors.muted
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.cardBorder,
                        focusedContainerColor = Color(0xFF0A0F1D),
                        unfocusedContainerColor = Color(0xFF0A0F1D),
                        focusedTextColor = colors.text,
                        unfocusedTextColor = colors.text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                val filtered = remember(installedApps, searchApp) {
                    val q = searchApp.trim().lowercase()
                    installedApps.filter {
                        q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                    }.take(8)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filtered.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .clickable {
                                    targetPkg = app.packageName
                                    prefs.edit().putString("vg_xposed_target_pkg", app.packageName).apply()
                                    showAppList = false
                                    onNotify("Target: ${app.label}")
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    color = colors.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    color = colors.muted,
                                    fontSize = 10.sp,
                                  maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
Text(
text = if (isId) "PILIH" else "PICK",
color = colors.accent,
fontSize = 10.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
// 2. RESTRICTED SETTINGS UNLOCKER & AUTO-GRANT PERMISSIONS
XposedCard(
icon = Icons.Rounded.Lock,
title = "Restricted Settings Unlocker & Auto-Grant",
subtitle = if (isId) "Buka blokir izin Android 13–16 & berikan izin AppOps otomatis" else "Unlock Android 13–16 restricted settings & auto-grant AppOps"
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Button(
onClick = {
val pkg = requirePkg() ?: return@Button
backend.runShellCommand("appops set $pkg ACCESS_RESTRICTED_SETTINGS allow")
backend.runShellCommand("appops set $pkg BIND_ACCESSIBILITY_SERVICE allow")
backend.runShellCommand("appops set $pkg BIND_NOTIFICATION_LISTENER_SERVICE allow")
lastActionResult = "Restricted Settings unlocked -> $pkg"
onNotify(lastActionResult!!)
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = if (isId) "Buka Restricted" else "Unlock Restricted",
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
Button(
onClick = {
val pkg = requirePkg() ?: return@Button
val cmds = listOf(
"appops set $pkg SYSTEM_ALERT_WINDOW allow",
"appops set $pkg RUN_ANY_IN_BACKGROUND allow",
"appops set $pkg MANAGE_EXTERNAL_STORAGE allow",
"pm grant $pkg android.permission.POST_NOTIFICATIONS"
)
cmds.forEach { runCatching { backend.runShellCommand(it) } }
lastActionResult = "Auto-Grant Permissions OK -> $pkg"
onNotify(lastActionResult!!)
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.08f),
contentColor = colors.text
)
) {
Text(
text = "Auto-Grant All",
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
// 3. PER-APP LANGUAGE, APP UPDATE LOCKER & ANTI-FLAG SECURE
XposedCard(
icon = Icons.Rounded.Settings,
title = if (isId) "Per-App Locale, Anti-Flag Secure & Cloner" else "Per-App Locale, Anti-Flag Secure & Cloner",
subtitle = if (isId) "Bahasa per aplikasi, izin rekam layar & ruang kloning" else "Per-app language, screen-record bypass & native clone profile"
) {
FlowRow(
horizontalArrangement = Arrangement.spacedBy(6.dp),
verticalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf("id-ID" to "ID", "en-US" to "EN", "ja-JP" to "JA", "zh-CN" to "ZH", "es-ES" to "ES").forEach { (loc, label) ->
val picked = selectedAppLocale == loc
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (picked) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) colors.accent else colors.cardBorder, RoundedCornerShape(8.dp))
.clickable {
selectedAppLocale = loc
val pkg = requirePkg() ?: return@clickable
backend.runShellCommand("cmd locale set-app-locales $pkg --locales $loc")
lastActionResult = "Locale $pkg -> $loc"
onNotify(lastActionResult!!)
}
.padding(horizontal = 12.dp, vertical = 6.dp)
) {
Text(
text = "Lang: $label",
color = if (picked) colors.accent else colors.text,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Button(
onClick = {
val pkg = requirePkg() ?: return@Button
backend.runShellCommand("appops set $pkg PROJECT_MEDIA allow")
backend.runShellCommand("appops set $pkg TAKE_SCREENSHOT allow")
lastActionResult = "Screen Record / Screenshot AppOps allowed -> $pkg"
onNotify(lastActionResult!!)
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent.copy(alpha = 0.16f),
contentColor = colors.accent
)
) {
Text(
text = "Allow Screen Record",
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
Button(
onClick = {
val pkg = requirePkg() ?: return@Button
val userOut = backend.runShellCommand("pm list users")
val existingCloneId = Regex("UserInfo\{(\d+):VanguardClone")
.find(userOut)?.groupValues?.getOrNull(1)
val cloneId = existingCloneId ?: run {
val created = backend.runShellCommand("pm create-user --profileOf 0 --managed VanguardClone")
Regex("id=(\d+)").find(created)?.groupValues?.getOrNull(1) ?: "10"
}
backend.runShellCommand("am start-user $cloneId")
val installOut = backend.runShellCommand("pm install-existing --user $cloneId $pkg")
lastActionResult = "Clone User #$cloneId -> $pkg ($installOut)"
onNotify("App Cloner selesai pada User #$cloneId!")
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.08f),
contentColor = colors.text
)
) {
Text(
text = if (isId) "Kloning Aplikasi" else "Clone App",
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
// 4. BYPASS APK INSTALLER & DOWNGRADE
XposedCard(
icon = Icons.Rounded.Build,
title = "Bypass APK Installer & Downgrade",
subtitle = if (isId) "Instal APK lama (targetSdk rendah) atau downgrade versi" else "Install low-targetSdk APKs or downgrade versions via Shizuku"
) {
OutlinedTextField(
value = apkPath,
onValueChange = { apkPath = it },
singleLine = true,
label = { Text("Path File .apk", fontSize = 11.sp) },
shape = RoundedCornerShape(12.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedBorderColor = colors.accent,
unfocusedBorderColor = colors.cardBorder,
focusedContainerColor = Color(0xFF0A0F1D),
unfocusedContainerColor = Color(0xFF0A0F1D),
focusedTextColor = colors.text,
unfocusedTextColor = colors.text
),
modifier = Modifier.fillMaxWidth()
)
Button(
onClick = {
val path = apkPath.trim()
if (path.isEmpty()) return@Button
val out = backend.runShellCommand("pm install -r -d -t --bypass-low-target-sdk-block "$path"")
lastActionResult = out.ifBlank { "Perintah instalasi APK dikirim." }
onNotify(lastActionResult!!)
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = if (isId) "Instal / Downgrade APK Sekarang" else "Install / Downgrade APK Now",
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
}
// 5. FAKE GPS / MOCK LOCATION PROVIDER
XposedCard(
icon = Icons.Rounded.Info,
title = "Mock GPS & Location Spoofer",
subtitle = if (isId) "Otorisasi Mock Location via AppOps tanpa opsi developer rumit" else "Authorize Mock Location via AppOps & set preset coordinates"
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
OutlinedTextField(
value = mockLat,
onValueChange = { mockLat = it },
singleLine = true,
label = { Text("Latitude", fontSize = 10.5.sp) },
shape = RoundedCornerShape(10.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedBorderColor = colors.accent,
unfocusedBorderColor = colors.cardBorder,
focusedContainerColor = Color(0xFF0A0F1D),
unfocusedContainerColor = Color(0xFF0A0F1D),
focusedTextColor = colors.text,
unfocusedTextColor = colors.text
),
modifier = Modifier.weight(1f)
)
OutlinedTextField(
value = mockLon,
onValueChange = { mockLon = it },
singleLine = true,
label = { Text("Longitude", fontSize = 10.5.sp) },
shape = RoundedCornerShape(10.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedBorderColor = colors.accent,
unfocusedBorderColor = colors.cardBorder,
focusedContainerColor = Color(0xFF0A0F1D),
unfocusedContainerColor = Color(0xFF0A0F1D),
focusedTextColor = colors.text,
unfocusedTextColor = colors.text
),
modifier = Modifier.weight(1f)
)
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf(
Triple("Jakarta", "-6.2088", "106.8456"),
Triple("Tokyo", "35.6762", "139.6503"),
Triple("New York", "40.7128", "-74.0060")
).forEach { (city, lat, lon) ->
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(8.dp))
.background(Color.White.copy(alpha = 0.05f))
.clickable {
mockLat = lat
mockLon = lon
}
.padding(vertical = 6.dp),
contentAlignment = Alignment.Center
) {
Text(city, color = colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
}
}
}
Button(
onClick = {
val pkg = targetPkg.trim().ifEmpty { context.packageName }
backend.runShellCommand("appops set $pkg android:mock_location allow")
prefs.edit()
.putString("vg_mock_lat", mockLat)
.putString("vg_mock_lon", mockLon)
.apply()
lastActionResult = "Mock Location authorized for $pkg ($mockLat, $mockLon)"
onNotify(lastActionResult!!)
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color(0xFF1E293B),
contentColor = colors.accent
)
) {
Text(
text = if (isId) "Aktifkan Izin Mock Location" else "Authorize Mock Location",
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
}
lastActionResult?.let { res ->
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(colors.ok.copy(alpha = 0.12f))
.border(1.dp, colors.ok.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
.padding(horizontal = 12.dp, vertical = 9.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Icon(
imageVector = Icons.Rounded.CheckCircle,
contentDescription = null,
tint = colors.ok,
modifier = Modifier.size(16.dp)
)
Text(
text = res,
color = colors.ok,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
}
@Composable
private fun XposedCard(
icon: ImageVector,
title: String,
subtitle: String,
content: @Composable () -> Unit
) {
val colors = LocalVanguardColors.current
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
imageVector = icon,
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
content()
}
}
}
