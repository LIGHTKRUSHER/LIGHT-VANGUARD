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
    langCode: String = "id",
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
                AccentPanelCard {
            val guideTitle = when (langCode) {
                "en" -> "Quick Guide & All-in-One Notes"
                "ja" -> "使い方ガイド・オールインワン備考"
                "zh" -> "使用说明与一体功能提示"
                "es" -> "Guía rápida y notas Todo en Uno"
                "pt" -> "Guia rápido e notas Tudo-em-Um"
                "ru" -> "Краткая инструкция и заметки"
                "fil" -> "Mabilisang Gabay at Mga Tala"
                "vi" -> "Hướng dẫn nhanh & Ghi chú All-in-One"
                else -> "Catatan Penggunaan & Fitur All-in-One"
            }
            val guideItems = when (langCode) {
                "en" -> listOf(
                    "1. Ensure Shizuku is active (green badge top-right) before toggling any tweak.",
                    "2. Tap Learn More on any card to pick custom values (0.0x animation, Hz, or target game package); tapping Apply turns the card switch ON automatically.",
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
                "fil" -> listOf(
                    "1. Tiyaking aktibo ang Shizuku (berdeng badge sa itaas-kanan) bago mag-on ng anumang tweak.",
                    "2. Pindutin ang Learn More sa anumang card para pumili ng custom value (0.0x animation, Hz, o target game package); awtomatikong mag-o-ON ang switch pagka-apply.",
                    "3. Para sa per-game tweaks (Downscale / Game Mode), ilagay ang target package name, i-apply, at i-restart ang laro.",
                    "4. Handa sa All-in-One: magkakasamang gumagana ang mga preset at multi-layer tweak — tingnan ang Logs para sa ROM support at gamitin ang Restore sa System."
                )
                "vi" -> listOf(
                    "1. Đảm bảo Shizuku đang bật (huy hiệu xanh ở góc trên bên phải) trước khi bật tinh chỉnh.",
                    "2. Chạm Tìm hiểu thêm trên thẻ để chọn giá trị thủ công (hoạt ảnh 0.0x, Hz hoặc gói trò chơi); nhấn Áp dụng sẽ tự động bật công tắc.",
                    "3. Với tinh chỉnh theo từng game (Thu nhỏ độ phân giải / Chế độ trò chơi), hãy nhập tên gói mục tiêu, áp dụng rồi khởi động lại game.",
                    "4. Sẵn sàng All-in-One: các cấu hình mẫu và tinh chỉnh đa lớp hoạt động cùng nhau — kiểm tra Logs và dùng Khôi phục trong tab Hệ thống khi cần hoàn tác."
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
                Text(guideTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.text)
                Text("GUIDE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.accent)
            }
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                guideItems.forEach { line ->
                    Text(
                        text = line,
                        fontSize = 11.sp,
                        color = colors.muted,
                        lineHeight = 15.5.sp
                    )
                }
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
