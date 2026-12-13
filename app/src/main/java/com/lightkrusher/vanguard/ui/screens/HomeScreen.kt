package com.lightkrusher.vanguard.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.i18n.UiStrings
import com.lightkrusher.vanguard.model.TelemetryState
import com.lightkrusher.vanguard.ui.components.AccentPanelCard
import com.lightkrusher.vanguard.ui.components.PipMeterRow
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import java.util.Locale

@Composable
fun HomeScreen(
    strings: UiStrings,
    activeProfile: String,
    activeCount: Int,
    totalCount: Int,
    telemetry: TelemetryState,
    musicPlaying: Boolean,
    sessionSeconds: Int,
    onSelectPreset: (String) -> Unit,
    onToggleMusic: () -> Unit
) {
    val colors = LocalVanguardColors.current
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val totalRamGb = remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        if (info.totalMem > 0L) Math.round(info.totalMem / 1_073_741_824.0).toInt() else 0
    }
    val mm = (sessionSeconds / 60).toString().padStart(2, '0')
    val ss = (sessionSeconds % 60).toString().padStart(2, '0')

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AccentPanelCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(strings.activeProfile.uppercase(), fontSize = 10.sp, color = colors.muted)
                    Text(activeProfile, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
                }
                Text(
                    text = "$activeCount / $totalCount",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF041018),
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(colors.accent)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                PresetTile("Balanced", activeProfile == "Balanced", 3, 4, 4, strings) {
                    onSelectPreset("Balanced")
                }
                PresetTile("Esports", activeProfile == "Esports", 5, 2, 2, strings) {
                    onSelectPreset("Esports")
                }
                PresetTile("Vanguard Push", activeProfile == "Vanguard Push", 5, 1, 1, strings) {
                    onSelectPreset("Vanguard Push")
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile(
                label = strings.batteryTemp,
                value = String.format(Locale.US, "%.1f °C", telemetry.batteryTempC),
                sub = "${telemetry.batteryLevel}%",
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = strings.ramUsage,
                value = "${telemetry.ramPercent}%",
                sub = "${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB",
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile(
                label = "CPU Load",
                value = if (telemetry.cpuLoadPercent >= 0) "${telemetry.cpuLoadPercent}%" else "N/A",
                sub = strings.sensorNote,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "GPU Load",
                value = if (telemetry.gpuLoadPercent >= 0) "${telemetry.gpuLoadPercent}%" else "N/A",
                sub = strings.sensorNote,
                modifier = Modifier.weight(1f)
            )
        }

        AccentPanelCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(strings.dnaTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.text)
                Text("V1+V2+V3", fontSize = 10.sp, color = colors.accent, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            DnaRow(strings.sysLbl, "Android ${Build.VERSION.RELEASE}")
            DnaRow(strings.scrLbl, "${config.screenWidthDp}×${config.screenHeightDp} dp")
            DnaRow(
                "CPU / RAM",
                "${Runtime.getRuntime().availableProcessors()} cores · ~${if (totalRamGb > 0) totalRamGb else "?"} GB"
            )
        }

        AccentPanelCard {
            Text(strings.modTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Spacer(Modifier.height(8.dp))
            val mods = listOf(
                "LIGHT CPU" to strings.mCpu,
                "LIGHT TOUCH" to strings.mTouch,
                "LIGHT GPU" to strings.mGpu,
                "LIGHT RAM" to strings.mRam,
                "LIGHT SYS" to strings.mSys
            )
            mods.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    pair.forEach { (title, sub) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xE6080F1F))
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 9.dp, vertical = 8.dp)
                        ) {
                            Text(title, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                            Text(sub, fontSize = 10.sp, color = colors.muted)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        AccentPanelCard {
            Text(strings.deckTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${if (musicPlaying) strings.trackOn else strings.trackIdle} · ${strings.sess} $mm:$ss",
                fontSize = 11.5.sp,
                color = colors.muted
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onToggleMusic,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color(0xFF041018)
                )
            ) {
                Text(
                    text = if (musicPlaying) strings.stop else strings.play,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
            }
        }
    }
}

@Composable
private fun RowScope.PresetTile(
    name: String,
    selected: Boolean,
    fps: Int,
    bat: Int,
    cool: Int,
    strings: UiStrings,
    onClick: () -> Unit
) {
    val colors = LocalVanguardColors.current
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xBF070C18))
            .border(
                1.dp,
                if (selected) colors.accent else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.text, maxLines = 1)
        PipMeterRow("FPS", fps)
        PipMeterRow(strings.batShort, bat)
        PipMeterRow(strings.coolShort, cool)
    }
}
@Composable
private fun MetricTile(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
val colors = LocalVanguardColors.current
Surface(
modifier = modifier,
shape = RoundedCornerShape(12.dp),
color = colors.card,
border = BorderStroke(1.dp, colors.cardBorder)
) {
Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
Text(label, fontSize = 11.sp, color = colors.muted)
Spacer(Modifier.height(4.dp))
Text(value, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = colors.text)
Text(sub, fontSize = 10.sp, color = colors.muted)
}
}
}
@Composable
private fun DnaRow(label: String, value: String) {
val colors = LocalVanguardColors.current
Row(
modifier = Modifier
.fillMaxWidth()
.padding(vertical = 4.dp),
horizontalArrangement = Arrangement.SpaceBetween
) {
Text(label, fontSize = 11.sp, color = colors.muted)
Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.text)
}
}
