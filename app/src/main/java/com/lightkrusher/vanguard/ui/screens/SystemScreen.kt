package com.lightkrusher.vanguard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lightkrusher.vanguard.i18n.SUPPORTED_LANGS
import com.lightkrusher.vanguard.i18n.UiStrings
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.model.GlowTheme
import com.lightkrusher.vanguard.model.MotionMode
import com.lightkrusher.vanguard.ui.components.AccentPanelCard
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors

@Composable
fun SystemScreen(
    strings: UiStrings,
    langCode: String,
    theme: GlowTheme,
    motionMode: MotionMode,
    presetJson: String,
    installedApps: List<String>,
    onPresetJsonChange: (String) -> Unit,
    onRestoreAll: () -> Unit,
    onExportPreset: () -> Unit,
    onImportPreset: () -> Unit,
    onSelectLang: (String) -> Unit,
    onSelectTheme: (GlowTheme) -> Unit,
    onSelectMotion: (MotionMode) -> Unit,
    onRescanApps: () -> Unit
) {
    val colors = LocalVanguardColors.current
    var pickerMode by remember { mutableStateOf<String?>(null) }
    var showRestoreConfirmation by remember { mutableStateOf(false) }
    val languageOptions = remember(strings) {
        SUPPORTED_LANGS.map { (code, label) ->
            if (code == "auto") code to strings.autoLanguage else code to label
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AccentPanelCard {
            Text(strings.backupTitle, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Spacer(Modifier.height(4.dp))
            Text(strings.backupDesc, fontSize = 12.sp, color = colors.muted)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { showRestoreConfirmation = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = Color.White
                )
            ) {
                Text(strings.restoreAll, fontWeight = FontWeight.Bold)
            }
        }

        AccentPanelCard {
            Text(strings.presetIoTitle, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExportPreset,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color(0xFF041018)
                    )
                ) {
                    Text(strings.exportPreset, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onImportPreset,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Text(strings.importPreset, color = colors.text, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = presetJson,
                onValueChange = onPresetJsonChange,
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(11.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedContainerColor = Color(0xE0060A14),
                    unfocusedContainerColor = Color(0xE0060A14),
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        AccentPanelCard {
            Text(strings.settingsTitle, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Spacer(Modifier.height(8.dp))
            val currentLangLabel = languageOptions.firstOrNull { it.first == langCode }?.second ?: langCode
            PickerRow(strings.languageLabel, currentLangLabel) { pickerMode = "lang" }
            Spacer(Modifier.height(8.dp))
            PickerRow(strings.themeLabel, theme.label) { pickerMode = "theme" }
            Spacer(Modifier.height(8.dp))
            PickerRow(
                strings.motionLabel,
                if (motionMode == MotionMode.FULL) strings.motionFull else strings.motionReduced
            ) { pickerMode = "motion" }
        }

        AccentPanelCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    strings.detectTitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = strings.scan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accent,
                    modifier = Modifier.clickable(onClick = onRescanApps)
                )
            }
            Spacer(Modifier.height(6.dp))
            val preview = buildString {
                append("[${installedApps.size} PKG]")
                installedApps.take(30).forEach { append("\n - $it") }
            }
            Text(
                text = preview,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFB8D0F2),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xEB04070F))
                    .padding(10.dp)
            )
        }
    }

    if (showRestoreConfirmation) {
        val effLang = remember(langCode) { resolveEffectiveLang(langCode) }
        val cancelLabel = when (effLang) {
            "id" -> "Batal"
            "fil" -> "Kanselahin"
            "vi" -> "Hủy"
            "ja" -> "キャンセル"
            "zh" -> "取消"
            "es" -> "Cancelar"
            "pt" -> "Cancelar"
            "ru" -> "Отмена"
            else -> "Cancel"
        }
        AlertDialog(
            onDismissRequest = { showRestoreConfirmation = false },
            title = { Text(strings.backupTitle) },
            text = { Text(strings.backupDesc) },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmation = false
                        onRestoreAll()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White
                    )
                ) {
                    Text(strings.restoreAll)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRestoreConfirmation = false }) {
                    Text(cancelLabel)
                }
            },
            containerColor = colors.card,
            titleContentColor = colors.text,
            textContentColor = colors.muted
        )
    }

    pickerMode?.let { mode ->
        val options: List<Pair<String, String>> = when (mode) {
            "lang" -> languageOptions
            "theme" -> GlowTheme.entries.map { it.id to it.label }
            else -> listOf("full" to strings.motionFull, "reduced" to strings.motionReduced)
        }
        val activeKey = when (mode) {
            "lang" -> langCode
            "theme" -> theme.id
            else -> motionMode.id
        }
        Dialog(onDismissRequest = { pickerMode = null }) {
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = Color(0xFF0B162D),
                border = BorderStroke(1.dp, colors.accent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    options.forEach { (key, label) ->
                        val active = key == activeKey
                        Text(
                            text = label,
                            fontSize = 12.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) colors.accent else colors.text,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (active) colors.accent.copy(alpha = 0.16f) else Color.Transparent
                                )
                                .clickable {
                                    when (mode) {
                                        "lang" -> onSelectLang(key)
                                        "theme" -> onSelectTheme(
                                            GlowTheme.entries.first { it.id == key }
                                        )
                                        else -> onSelectMotion(
                                            if (key == "reduced") MotionMode.REDUCED else MotionMode.FULL
                                        )
                                    }
                                    pickerMode = null
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerRow(label: String, value: String, onClick: () -> Unit) {
    val colors = LocalVanguardColors.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = label,
fontSize = 12.5.sp,
color = colors.text,
modifier = Modifier
.weight(1f)
.padding(vertical = 8.dp)
)
Surface(
shape = RoundedCornerShape(10.dp),
color = Color(0xF0070D1B),
border = BorderStroke(1.dp, colors.cardBorder),
modifier = Modifier
.weight(1f)
.clickable(onClick = onClick)
) {
Row(
modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
horizontalArrangement = Arrangement.SpaceBetween
) {
Text(value, fontSize = 12.sp, color = colors.text, maxLines = 1)
Text("▾", fontSize = 12.sp, color = colors.accent)
}
}
}
}
