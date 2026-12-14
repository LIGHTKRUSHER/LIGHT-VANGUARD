package com.lightkrusher.vanguard.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.i18n.UiStrings
import com.lightkrusher.vanguard.model.TelemetryState
import com.lightkrusher.vanguard.model.TweakItem
import com.lightkrusher.vanguard.ui.components.AccentPanelCard
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors

@Composable
fun HomeScreen(
    langCode: String,
    strings: UiStrings,
    telemetry: TelemetryState,
    catalog: List<TweakItem>,
    selectedPreset: String,
    musicPlaying: Boolean,
    sessionSeconds: Int,
    onSelectPreset: (String) -> Unit,
    onToggleMusic: () -> Unit
) {
    val colors = LocalVanguardColors.current
    val cfg = LocalConfiguration.current
    val cores = Runtime.getRuntime().availableProcessors()
    val gb = ((telemetry.ramTotalMb + 512L) / 1024L).coerceAtLeast(1L)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccentPanelCard(modifier = Modifier.weight(1f)) {
                Text(strings.batTemp, fontSize = 9.sp, color = colors.muted)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = String.format("%.1f °C", telemetry.batteryTempC),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text
                )
                Spacer(Modifier.height(3.dp))
                Text("${telemetry.batteryLevel}%", fontSize = 8.5.sp, color = colors.muted)
            }
            AccentPanelCard(modifier = Modifier.weight(1f)) {
                Text(strings.ramUse, fontSize = 9.sp, color = colors.muted)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${telemetry.ramPercent}%",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text
                )
                Spacer(Modifier.height(3.dp))
                Text("${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB", fontSize = 8.5.sp, color = colors.muted)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccentPanelCard(modifier = Modifier.weight(1f)) {
                Text(strings.cpuLoad, fontSize = 9.sp, color = colors.muted)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (telemetry.cpuLoadPercent >= 0) "${telemetry.cpuLoadPercent}%" else "N/A",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text
                )
                Spacer(Modifier.height(3.dp))
                Text(strings.kernelLimit, fontSize = 8.5.sp, color = colors.muted)
            }
            AccentPanelCard(modifier = Modifier.weight(1f)) {
                Text(strings.gpuLoad, fontSize = 9.sp, color = colors.muted)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (telemetry.gpuLoadPercent >= 0) "${telemetry.gpuLoadPercent}%" else "N/A",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text
                )
                Spacer(Modifier.height(3.dp))
                Text(strings.kernelLimit, fontSize = 8.5.sp, color = colors.muted)
            }
        }

        AccentPanelCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.dnaTitle, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                Text("V1+V2+V3", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = colors.accent)
            }
            Spacer(Modifier.height(8.dp))
            DnaRow(strings.sysLabel, "Android ${Build.VERSION.RELEASE}")
            DnaRow(strings.scrLabel, "${cfg.screenWidthDp}×${cfg.screenHeightDp} dp")
            DnaRow(strings.cpuRamLabel, "$cores cores · ~$gb GB")
        }

        AccentPanelCard {
            Text(strings.modulesTitle, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            Spacer(Modifier.height(8.dp))
            val mods = listOf(
                "LIGHT CPU" to strings.modCpu,
                "LIGHT TOUCH" to strings.modTouch,
                "LIGHT GPU" to strings.modGpu,
                "LIGHT RAM" to strings.modRam,
                "LIGHT SYS" to strings.modSys
            )
            mods.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (title, sub) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.03f))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(title, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                                Spacer(Modifier.height(2.dp))
                                Text(sub, fontSize = 8.5.sp, color = colors.muted)
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        AccentPanelCard {
            Text(strings.musicTitle, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            Spacer(Modifier.height(4.dp))
            val mm = (sessionSeconds / 60).toString().padStart(2, '0')
            val ss = (sessionSeconds % 60).toString().padStart(2, '0')
            Text(
                text = "${if (musicPlaying) strings.musicActive else strings.musicIdle} · ${strings.sessionLabel} $mm:$ss",
                fontSize = 9.sp,
                color = colors.muted
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onToggleMusic,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color(0xFF041018)
                )
            ) {
                Text(
                    text = if (musicPlaying) strings.musicStop else strings.musicStart,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        AccentPanelCard {
            val guideTitle = when (langCode) {
                "en" -> "Quick Guide & All-in-One Notes"
                "ja" -> "使い方ガイド・オールインワン備考"
                "zh" -> "使用说明与一体功能提示"
                "es" -> "Guía rápida y notas Todo en Uno"
                "pt" -> "Guia rápido e notas Tudo-em-Um"
                "ru" -> "Краткая инструкция и заметки"
                else -> "Catatan Penggunaan & Fitur All-in-One"
            }
            val guideItems = when (langCode) {
                "en" -> listOf(
                    "1. Ensure Shizuku is active (green badge top-right) before toggling any tweak.",
                    "2. Tap Learn More on any card to pick custom values (e.g. 0.0x animation, 90/120 Hz, or target game package); tapping Apply turns the card switch ON automatically.",
                    "3. For per-game tweaks (Downscale / Game Mode), enter the target package name, apply, then restart the game.",
                    "4. All-in-One ready: preset profiles & multi-layer tweaks work together — check Logs to verify ROM support and use Restore in System to revert."
                )
                "ja" -> listOf(
                    "1. 機能を有効化する前に、右上の表示が Shizuku Ready（緑）になっていることを確認してください。",
                    "2. 各カードの Learn More を開くと手動値（アニメ 0.0x、Hz、対象ゲームなど）を選べ、適用するとカードのスイッチも自動で ON になります。",
                    "3. ゲーム別機能（解像度ダウン・ゲームモード）は対象パッケージ名を入力して適用後、ゲームを再起動してください。",
                    "4. オールインワン構成対応：プリセットと各調整を併用でき、Logs で対応状況を確認、System の Restore で元の設定へ戻せます。"
                )
                "zh" -> listOf(
                    "1. 启用任何功能前，请先确认右上角显示为 Shizuku Ready（绿灯）。",
"2. 点击卡片上的 Learn More 可自定义数值（如动画 0.0x、刷新率或目标游戏包名），点击应用后卡片开关会自动开启。",
"3. 针对单包游戏功能（分辨率缩放 / 游戏模式），填写目标包名并应用后，请重启游戏生效。",
"4. 支持一体化组合：预设与多层优化可同时配合使用，可在 Logs 查看执行结果，并在 System 中一键还原默认。"
)
"es" -> listOf(
"1. Asegúrate de que Shizuku esté activo (indicador verde arriba a la derecha) antes de activar ajustes.",
"2. Toca Learn More en cualquier tarjeta para elegir valores manuales (animación 0.0x, Hz o paquete del juego); al aplicar, el interruptor pasa a ON automáticamente.",
"3. En los ajustes por juego (Downscale / Modo de juego), escribe el paquete objetivo, aplica y reinicia el juego.",
"4. Listo para Todo en Uno: combina perfiles y ajustes por capas, revisa el estado en Logs y usa Restaurar en System para volver atrás."
)
"pt" -> listOf(
"1. Garanta que o Shizuku esteja ativo (selo verde no topo direito) antes de ligar qualquer ajuste.",
"2. Toque em Learn More em qualquer cartão para escolher valores manuais (animação 0.0x, Hz ou pacote do jogo); ao aplicar, a chave liga automaticamente.",
"3. Nos ajustes por jogo (Downscale / Modo de jogo), informe o pacote alvo, aplique e reinicie o jogo.",
"4. Pronto para Tudo-em-Um: combine perfis e ajustes em camadas, acompanhe nos Logs e use Restaurar em System para reverter."
)
"ru" -> listOf(
"1. Перед включением твиков убедитесь, что справа сверху горит зелёный статус Shizuku Ready.",
"2. Нажмите Learn More на карточке, чтобы выбрать ручное значение (анимация 0.0x, Гц или пакет игры); кнопка Применить сама переведёт тумблер в ON.",
"3. Для игровых твиков (снижение разрешения / игровой режим) укажите пакет игры, примените и перезапустите игру.",
"4. Готово для All-in-One: профили и твики работают совместно, результат виден в Logs, а сброс доступен через Restore во вкладке System."
)
else -> listOf(
"1. Pastikan status pojok kanan atas sudah Shizuku Ready sebelum mengaktifkan fitur.",
"2. Ketuk Learn More di kartu fitur untuk memilih nilai manual sendiri (misal animasi 0.0x, Hz, atau paket game); tombol Terapkan otomatis menyalakan toggle kartu.",
"3. Khusus tweak per-game (Downscale / Mode Game), isi nama paket game lalu restart game agar perubahan terbaca.",
"4. Siap untuk profil All-in-One: gabungkan preset & tweak sesuai kebutuhan, pantau hasil di tab Logs, dan tekan Restore di tab System untuk mengembalikan bawaan."
)
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(guideTitle, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
Text("GUIDE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.accent)
}
Spacer(Modifier.height(6.dp))
Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
guideItems.forEach { line ->
Text(
text = line,
fontSize = 9.sp,
color = colors.muted,
lineHeight = 13.5.sp
)
}
}
}
}
}
@Composable
private fun DnaRow(label: String, value: String) {
val colors = LocalVanguardColors.current
Row(
modifier = Modifier
.fillMaxWidth()
.padding(vertical = 3.dp),
horizontalArrangement = Arrangement.SpaceBetween
) {
Text(label, fontSize = 9.5.sp, color = colors.muted)
Text(value, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
}
}
