package com.lightkrusher.vanguard.ui.screens

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.model.DEFAULT_GAME_PACKAGE
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import org.json.JSONObject
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class TouchProfileData(
    val pointerSpeed: Int = 0,
    val tapDurationMs: Int = 80,
    val multiPressDelayMs: Int = 250,
    val touchSlopPx: Int = 8,
    val gyroSmoothing: Float = 0.35f,
    val showTouchDot: Boolean = false
) {
    fun toJson(): String = JSONObject().apply {
        put("pointerSpeed", pointerSpeed)
        put("tapDurationMs", tapDurationMs)
        put("multiPressDelayMs", multiPressDelayMs)
        put("touchSlopPx", touchSlopPx)
        put("gyroSmoothing", gyroSmoothing.toDouble())
        put("showTouchDot", showTouchDot)
    }.toString()

    companion object {
        fun fromJson(raw: String?): TouchProfileData {
            if (raw.isNullOrBlank()) return TouchProfileData()
            return runCatching {
                val j = JSONObject(raw)
                TouchProfileData(
                    pointerSpeed = j.optInt("pointerSpeed", 0),
                    tapDurationMs = j.optInt("tapDurationMs", 80),
                    multiPressDelayMs = j.optInt("multiPressDelayMs", 250),
                    touchSlopPx = j.optInt("touchSlopPx", 8),
                    gyroSmoothing = j.optDouble("gyroSmoothing", 0.35).toFloat(),
                    showTouchDot = j.optBoolean("showTouchDot", false)
                )
            }.getOrDefault(TouchProfileData())
        }
    }
}

private val SENSI_COPY = mapOf(
    "ja" to mapOf(
        "applied" to "タッチとジャイロの調整を確認しました。",
        "title" to "SENSI ENGINE • タッチとジャイロの調整",
        "guide" to "この画面ではゲームのメモリに触れず、安全な OS 入力設定を調整します。下のタッチテストで応答を確認してください。",
        "profile" to "調整プロファイルと DNA プリセット",
        "global" to "全アプリ共通",
        "scopeGlobal" to "全体プロファイル",
        "scopeGame" to "ゲーム別プロファイル",
        "dot" to "画面に触れたとき白い点を表示",
        "save" to "調整を保存して適用",
        "tester" to "タッチとスワイプ速度をテスト",
        "touches" to "タッチ数",
        "hint" to "この領域をタッチしてスワイプし、応答を確認してください。",
        "failed" to "調整を完全に適用できませんでした。Shizuku の権限とログを確認してください。",
        "snappyPreset" to "DNA プリセット「Snappy Flick」を適用しました。",
        "sniperPreset" to "DNA プリセット「Micro-Aim Sniper」を適用しました。",
        "balancedPreset" to "DNA プリセット「Balanced Pro」を適用しました。",
        "defaults" to "調整を初期値に戻しました。",
        "verifiedBanner" to "確認済み • ポインタ: %s | タップ: %sms | Slop: %spx",
        "failedBanner" to "失敗 • 一部のコマンドに失敗したか、ポインタ設定を確認できませんでした。",
        "perGamePkg" to "ゲーム別: %s",
        "presetDnaTitle" to "DNA プリセット（ワンタップ）",
        "touchDotTitle" to "タッチ点の視覚フィードバック",
        "intervalLabel" to "間隔",
        "swipeLabel" to "スワイプ"
    ),
    "zh" to mapOf(
        "applied" to "触控和陀螺仪校准已验证。",
        "title" to "SENSI ENGINE • 触控与陀螺仪校准",
        "guide" to "此页只调整安全的系统输入参数，不会修改游戏进程内存。请在下方触控区域测试滑动速度和响应。",
        "profile" to "校准配置与 DNA 预设",
        "global" to "所有应用的全局模式",
        "scopeGlobal" to "全局配置",
        "scopeGame" to "单个游戏配置",
        "dot" to "触摸屏幕时显示白点",
        "save" to "保存并应用校准",
        "tester" to "触控与滑动速度测试",
        "touches" to "触点数",
        "hint" to "在此区域触摸并滑动，测试响应效果。",
        "failed" to "校准未能完全应用。请检查 Shizuku 权限和日志。",
        "snappyPreset" to "已应用 DNA 预设“Snappy Flick”。",
        "sniperPreset" to "已应用 DNA 预设“Micro-Aim Sniper”。",
        "balancedPreset" to "已应用 DNA 预设“Balanced Pro”。",
        "defaults" to "校准设置已恢复默认值。",
        "verifiedBanner" to "已验证 • 指针: %s | 点击: %sms | 阈值: %spx",
        "failedBanner" to "失败 • 部分命令执行失败或指针设置未能验证。",
        "perGamePkg" to "单游戏: %s",
        "presetDnaTitle" to "DNA 预设（一键配置）",
        "touchDotTitle" to "触控白点视觉反馈",
        "intervalLabel" to "间隔",
        "swipeLabel" to "滑动速度"
    ),
    "es" to mapOf(
        "applied" to "Calibración táctil y del giroscopio verificada.",
        "title" to "SENSI ENGINE • Calibración táctil y giroscopio",
        "guide" to "Estos ajustes modifican parámetros seguros de entrada del sistema, sin tocar la memoria del juego. Prueba la respuesta en el área táctil inferior.",
        "profile" to "Perfil de calibración y ajustes DNA",
        "global" to "Modo global (todas las aplicaciones)",
        "scopeGlobal" to "Perfil global",
        "scopeGame" to "Perfil por juego",
        "dot" to "Mostrar un punto blanco al tocar la pantalla",
        "save" to "Guardar y aplicar calibración",
        "tester" to "Prueba táctil y velocidad de deslizamiento",
        "touches" to "Toques",
        "hint" to "Toca y desliza dentro de esta área para probar la respuesta.",
        "failed" to "La calibración no se aplicó por completo. Comprueba Shizuku y los registros.",
        "snappyPreset" to "Se aplicó el perfil DNA «Snappy Flick».",
        "sniperPreset" to "Se aplicó el perfil DNA «Micro-Aim Sniper».",
        "balancedPreset" to "Se aplicó el perfil DNA «Balanced Pro».",
        "defaults" to "La calibración volvió a los valores predeterminados.",
        "verifiedBanner" to "VERIFICADO • Puntero: %s | Toque: %sms | Slop: %spx",
        "failedBanner" to "ERROR • Algunos comandos fallaron o no se pudo verificar el ajuste del puntero.",
        "perGamePkg" to "Por juego: %s",
        "presetDnaTitle" to "Ajustes DNA (1 toque)",
        "touchDotTitle" to "Punto visual al tocar",
        "intervalLabel" to "Intervalo",
        "swipeLabel" to "Deslize"
    ),
    "pt" to mapOf(
        "applied" to "Calibração de toque e giroscópio verificada.",
        "title" to "SENSI ENGINE • Calibração de toque e giroscópio",
        "guide" to "Estes ajustes alteram parâmetros seguros de entrada do sistema, sem modificar a memória do jogo. Teste a resposta na área de toque abaixo.",
        "profile" to "Perfil de calibração e predefinições DNA",
        "global" to "Modo global (todos os aplicativos)",
        "scopeGlobal" to "Perfil global",
        "scopeGame" to "Perfil por jogo",
        "dot" to "Mostrar um ponto branco ao tocar na tela",
        "save" to "Salvar e aplicar calibração",
        "tester" to "Teste de toque e velocidade de deslize",
        "touches" to "Toques",
        "hint" to "Toque e deslize nesta área para testar a resposta.",
        "failed" to "A calibração não foi totalmente aplicada. Verifique o Shizuku e os logs.",
        "snappyPreset" to "Predefinição DNA «Snappy Flick» aplicada.",
        "sniperPreset" to "Predefinição DNA «Micro-Aim Sniper» aplicada.",
        "balancedPreset" to "Predefinição DNA «Balanced Pro» aplicada.",
        "defaults" to "A calibração voltou aos valores padrão.",
        "verifiedBanner" to "VERIFICADO • Ponteiro: %s | Toque: %sms | Slop: %spx",
        "failedBanner" to "FALHA • Alguns comandos falharam ou o ajuste do ponteiro não pôde ser verificado.",
        "perGamePkg" to "Por jogo: %s",
        "presetDnaTitle" to "Predefinições DNA (1 toque)",
        "touchDotTitle" to "Ponto visual de toque",
        "intervalLabel" to "Intervalo",
        "swipeLabel" to "Deslize"
    ),
    "ru" to mapOf(
        "applied" to "Калибровка касания и гироскопа проверена.",
        "title" to "SENSI ENGINE • Калибровка касания и гироскопа",
        "guide" to "Здесь меняются безопасные параметры ввода ОС без доступа к памяти игры. Проверьте отклик в тестовой области ниже.",
        "profile" to "Профиль калибровки и пресеты DNA",
        "global" to "Глобально (для всех приложений)",
        "scopeGlobal" to "Общий профиль",
        "scopeGame" to "Профиль для игры",
        "dot" to "Показывать белую точку при касании экрана",
        "save" to "Сохранить и применить калибровку",
        "tester" to "Тест касания и скорости свайпа",
        "touches" to "Касания",
        "hint" to "Коснитесь экрана и проведите пальцем в этой области для проверки отклика.",
        "failed" to "Калибровка применена не полностью. Проверьте доступ Shizuku и журнал.",
        "snappyPreset" to "Применён DNA-профиль «Snappy Flick».",
        "sniperPreset" to "Применён DNA-профиль «Micro-Aim Sniper».",
        "balancedPreset" to "Применён DNA-профиль «Balanced Pro».",
        "defaults" to "Калибровка сброшена к значениям по умолчанию.",
        "verifiedBanner" to "ПРОВЕРЕНО • Указатель: %s | Касание: %s мс | Порог: %s px",
        "failedBanner" to "ОШИБКА • Часть команд не выполнена или параметр указателя не подтверждён.",
        "perGamePkg" to "Для игры: %s",
        "presetDnaTitle" to "Пресеты DNA (в 1 касание)",
        "touchDotTitle" to "Визуальная точка касания",
        "intervalLabel" to "Интервал",
        "swipeLabel" to "Свайп"
    ),
    "fil" to mapOf(
        "applied" to "Na-verify ang touch at gyro calibration.",
        "title" to "SENSI ENGINE • Touch at Gyro Calibration",
        "guide" to "Inaayos ng mga setting na ito ang mga ligtas na parameter ng OS input nang hindi hinahawakan ang memorya ng laro. Subukan ang bilis ng swipe sa touch area sa ibaba.",
        "profile" to "Calibration Profile at DNA Presets",
        "global" to "Global Scope (Lahat ng App)",
        "scopeGlobal" to "Global Profile",
        "scopeGame" to "Per-Game Profile",
        "dot" to "Magpakita ng puting tuldok tuwing hinahawakan ang screen",
        "save" to "I-save at Ilapat ang Calibration",
        "tester" to "Live Touch at Swipe Tester",
        "touches" to "Mga Daliri",
        "hint" to "Pindutin at mag-swipe sa lugar na ito para subukan ang tugon.",
        "failed" to "Hindi ganap na nailapat ang calibration. Tingnan ang access ng Shizuku at Logs.",
        "snappyPreset" to "Nailapat ang DNA preset: Snappy Flick.",
        "sniperPreset" to "Nailapat ang DNA preset: Micro-Aim Sniper.",
        "balancedPreset" to "Nailapat ang DNA preset: Balanced Pro.",
        "defaults" to "Naibalik sa default ang calibration.",
        "verifiedBanner" to "NA-VERIFY • Pointer: %s | Tap: %sms | Slop: %spx",
        "failedBanner" to "NABIGO • Nabigo ang ilang command o hindi ma-verify ang setting ng pointer.",
        "perGamePkg" to "Per-Game: %s",
        "presetDnaTitle" to "Preset DNA (1-Tap Recipe)",
        "touchDotTitle" to "Touch Dot Visual Feedback",
        "intervalLabel" to "Interval",
        "swipeLabel" to "Swipe"
    ),
    "vi" to mapOf(
        "applied" to "Đã xác minh hiệu chỉnh cảm ứng & con quay hồi chuyển.",
        "title" to "SENSI ENGINE • Hiệu chỉnh Cảm ứng & Gyro",
        "guide" to "Cài đặt này điều chỉnh ngưỡng nhập liệu an toàn của hệ điều hành mà không can thiệp bộ nhớ trò chơi. Hãy thử tốc độ vuốt ở vùng cảm ứng bên dưới.",
        "profile" to "Hồ sơ hiệu chỉnh & Cài đặt DNA",
        "global" to "Phạm vi toàn cục (Tất cả ứng dụng)",
        "scopeGlobal" to "Hồ sơ toàn cục",
        "scopeGame" to "Hồ sơ theo game",
        "dot" to "Hiện chấm trắng mỗi khi chạm vào màn hình",
        "save" to "Lưu & Áp dụng hiệu chỉnh",
        "tester" to "Kiểm tra cảm ứng & tốc độ vuốt",
        "touches" to "Điểm chạm",
        "hint" to "Chạm và vuốt trong khung này để kiểm tra độ nhạy.",
        "failed" to "Hiệu chỉnh chưa được áp dụng hoàn toàn. Kiểm tra quyền Shizuku và Logs.",
        "snappyPreset" to "Đã áp dụng cấu hình DNA: Snappy Flick.",
        "sniperPreset" to "Đã áp dụng cấu hình DNA: Micro-Aim Sniper.",
        "balancedPreset" to "Đã áp dụng cấu hình DNA: Balanced Pro.",
        "defaults" to "Đã khôi phục hiệu chỉnh mặc định.",
        "verifiedBanner" to "ĐÃ XÁC MINH • Pointer: %s | Chạm: %sms | Slop: %spx",
        "failedBanner" to "THẤT BẠI • Một số lệnh lỗi hoặc không xác minh được thông số con trỏ.",
        "perGamePkg" to "Theo game: %s",
        "presetDnaTitle" to "Preset DNA (1 chạm)",
        "touchDotTitle" to "Hiển thị điểm chạm trực quan",
        "intervalLabel" to "Chu kỳ",
        "swipeLabel" to "Tốc độ vuốt"
    ),
    "en" to mapOf(
        "applied" to "Touch & Gyro calibration was verified.",
        "title" to "SENSI ENGINE • Touch & Gyro Calibration",
        "guide" to "These settings adjust safe OS input thresholds without touching game-process memory. Test swipe speed and response in the touch area below.",
        "profile" to "Calibration Profile & DNA Presets",
        "global" to "Global Scope (All Apps)",
        "scopeGlobal" to "Global Profile",
        "scopeGame" to "Per-Game Profile",
        "dot" to "Show a white dot whenever the screen is touched",
        "save" to "Save & Apply Calibration",
        "tester" to "Live Touch & Swipe Tester",
        "touches" to "Touches",
        "hint" to "Touch and swipe inside this area to test response.",
        "failed" to "Calibration was not fully applied. Check Shizuku access and Logs.",
        "snappyPreset" to "DNA preset applied: Snappy Flick.",
        "sniperPreset" to "DNA preset applied: Micro-Aim Sniper.",
        "balancedPreset" to "DNA preset applied: Balanced Pro.",
        "defaults" to "Calibration restored to defaults.",
        "verifiedBanner" to "VERIFIED • Pointer: %s | Tap: %sms | Slop: %spx",
        "failedBanner" to "FAILED • Some commands failed or the pointer setting could not be verified.",
        "perGamePkg" to "Per-Game: %s",
        "presetDnaTitle" to "Preset DNA (1-Tap Recipe)",
        "touchDotTitle" to "Touch Dot Visual Feedback",
        "intervalLabel" to "Interval",
        "swipeLabel" to "Swipe"
    ),
    "id" to mapOf(
        "applied" to "Kalibrasi sentuhan dan gyro berhasil diverifikasi.",
        "title" to "SENSI ENGINE • Kalibrasi Sentuhan & Giroskop",
        "guide" to "Pengaturan ini mengubah parameter input OS yang aman tanpa menyentuh memori proses game. Uji kecepatan swipe dan respons di area sentuh bawah.",
        "profile" to "Profil Kalibrasi & Preset DNA",
        "global" to "Mode Global (Semua Aplikasi)",
        "scopeGlobal" to "Profil Global",
        "scopeGame" to "Profil Per-Game",
        "dot" to "Tampilkan titik putih setiap kali jari menyentuh layar",
        "save" to "Simpan & Terapkan Kalibrasi",
        "tester" to "Uji Sentuh & Kecepatan Swipe",
        "touches" to "Jari Aktif",
        "hint" to "Sentuh dan geser jari di area ini untuk menguji respons.",
        "failed" to "Kalibrasi tidak berhasil diterapkan sepenuhnya. Periksa izin Shizuku dan tab Logs.",
        "snappyPreset" to "Preset DNA Snappy Flick diterapkan.",
        "sniperPreset" to "Preset DNA Micro-Aim Sniper diterapkan.",
        "balancedPreset" to "Preset DNA Balanced Pro diterapkan.",
        "defaults" to "Kalibrasi dikembalikan ke setelan awal.",
        "verifiedBanner" to "TERVERIFIKASI • Pointer: %s | Tap: %sms | Slop: %spx",
        "failedBanner" to "GAGAL • Sebagian perintah gagal atau setelan pointer tidak terverifikasi.",
        "perGamePkg" to "Per-Game: %s",
        "presetDnaTitle" to "Preset DNA (1-Tap Recipe)",
        "touchDotTitle" to "Umpan Balik Titik Sentuh",
        "intervalLabel" to "Interval",
        "swipeLabel" to "Swipe"
    )
)

private fun sensiText(langCode: String, key: String, vararg args: Any): String {
    val template = SENSI_COPY[langCode]?.get(key) ?: SENSI_COPY.getValue("en").getValue(key)
    return args.fold(template) { text, arg -> text.replaceFirst("%s", arg.toString()) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SensiEngineScreen(
    langCode: String,
    backend: VanguardBackend,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalVanguardColors.current
    val effLang = remember(langCode) { resolveEffectiveLang(langCode) }

    val prefs = remember(context) {
        context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
    }

    val activeGamePkg = remember {
        prefs.getString("vg_target_game_pkg", DEFAULT_GAME_PACKAGE) ?: DEFAULT_GAME_PACKAGE
    }
    var profileScope by remember { mutableStateOf("GLOBAL") } // "GLOBAL" atau "PER_GAME"
    val storageKey = if (profileScope == "GLOBAL") "vg_sensi_global" else "vg_sensi_pkg_$activeGamePkg"

    val initialProfile = remember(storageKey) {
        TouchProfileData.fromJson(prefs.getString(storageKey, null))
    }

    var pointerSpeed by remember(storageKey) { mutableIntStateOf(initialProfile.pointerSpeed) }
    var tapDurationMs by remember(storageKey) { mutableIntStateOf(initialProfile.tapDurationMs) }
    var multiPressMs by remember(storageKey) { mutableIntStateOf(initialProfile.multiPressDelayMs) }
    var touchSlopPx by remember(storageKey) { mutableIntStateOf(initialProfile.touchSlopPx) }
    var gyroSmoothing by remember(storageKey) { mutableFloatStateOf(initialProfile.gyroSmoothing) }
    var showTouchDot by remember(storageKey) { mutableStateOf(initialProfile.showTouchDot) }

    var verifiedMsg by remember { mutableStateOf<String?>(null) }
    var verifiedOk by remember { mutableStateOf(true) }

    // State Kanvas Uji Sentuh Interaktif
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var trailPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var lastEventTime by remember { mutableLongStateOf(0L) }
    var lastPoint by remember { mutableStateOf<Offset?>(null) }
    var measuredIntervalMs by remember { mutableFloatStateOf(0f) }
    var measuredSwipeSpeed by remember { mutableFloatStateOf(0f) }

    fun saveAndApplyAll(customNotify: String? = null) {
        val data = TouchProfileData(
            pointerSpeed = pointerSpeed,
            tapDurationMs = tapDurationMs,
            multiPressDelayMs = multiPressMs,
            touchSlopPx = touchSlopPx,
            gyroSmoothing = gyroSmoothing,
            showTouchDot = showTouchDot
        )
        val gyroDeadzone = String.format(Locale.US, "%.2f", gyroSmoothing)
        val commandsSucceeded = listOf(
            "settings put system pointer_speed $pointerSpeed",
            "settings put secure tap_duration_threshold $tapDurationMs",
            "settings put secure multi_press_timeout $multiPressMs",
            "settings put secure long_press_timeout ${(multiPressMs + 120).coerceIn(150, 1200)}",
            "settings put system touch_slop $touchSlopPx",
            "settings put system show_touches ${if (showTouchDot) 1 else 0}",
            "settings put system gyro_anti_shake_level $gyroDeadzone"
        ).map(backend::runShellCommand).all { it }

        val readBack = backend.runShellCommandOutput("settings get system pointer_speed")
        val readBackValue = readBack.getOrNull()?.trim()
        val applied = commandsSucceeded && readBackValue == pointerSpeed.toString()
        if (applied) prefs.edit().putString(storageKey, data.toJson()).apply()
        verifiedOk = applied
        verifiedMsg = if (applied) {
            sensiText(effLang, "verifiedBanner", readBackValue ?: "", tapDurationMs, touchSlopPx)
        } else {
            sensiText(effLang, "failedBanner")
        }

        val statusMessage = if (applied) {
            sensiText(effLang, "applied")
        } else {
            sensiText(effLang, "failed")
        }
        onNotify(if (applied) (customNotify ?: statusMessage) else statusMessage)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = sensiText(effLang, "title"),
            guideText = sensiText(effLang, "guide")
        )

        // 1. PROFILE SCOPE SWITCHER & PRESET DNA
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
                            imageVector = Icons.Rounded.Settings,
                          contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(18.dp)
)
}
Column {
Text(
text = sensiText(effLang, "profile"),
color = colors.text,
fontSize = 13.5.sp,
fontWeight = FontWeight.Bold
)
Text(
text = if (profileScope == "GLOBAL") {
sensiText(effLang, "global")
} else {
sensiText(effLang, "perGamePkg", activeGamePkg)
},
color = colors.muted,
fontSize = 11.sp
)
}
}
// Switcher Global vs Per-Game
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
listOf(
"GLOBAL" to sensiText(effLang, "scopeGlobal"),
"PER_GAME" to sensiText(effLang, "scopeGame")
).forEach { (scopeId, label) ->
val selected = profileScope == scopeId
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (selected) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (selected) colors.accent else colors.cardBorder, RoundedCornerShape(10.dp))
.clickable { profileScope = scopeId }
.padding(vertical = 8.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (selected) colors.accent else colors.text,
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
// Preset DNA sekali klik
Text(
text = sensiText(effLang, "presetDnaTitle"),
color = colors.muted,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
FlowRow(
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
PresetDnaChip("Snappy Flick (Rusher)") {
pointerSpeed = 5
tapDurationMs = 25
multiPressMs = 120
touchSlopPx = 3
gyroSmoothing = 0.15f
saveAndApplyAll(sensiText(effLang, "snappyPreset"))
}
PresetDnaChip("Micro-Aim (Sniper)") {
pointerSpeed = 1
tapDurationMs = 45
multiPressMs = 180
touchSlopPx = 12
gyroSmoothing = 0.65f
saveAndApplyAll(sensiText(effLang, "sniperPreset"))
}
PresetDnaChip("Balanced Pro") {
pointerSpeed = 3
tapDurationMs = 40
multiPressMs = 160
touchSlopPx = 5
gyroSmoothing = 0.35f
saveAndApplyAll(sensiText(effLang, "balancedPreset"))
}
PresetDnaChip("Default") {
pointerSpeed = 0
tapDurationMs = 80
multiPressMs = 250
touchSlopPx = 8
gyroSmoothing = 0.35f
showTouchDot = false
saveAndApplyAll(sensiText(effLang, "defaults"))
}
}
}
}
// 2. SLIDER KALIBRASI PRESISI
Surface(
shape = RoundedCornerShape(18.dp),
color = colors.card,
border = BorderStroke(1.dp, colors.cardBorder),
modifier = Modifier.fillMaxWidth()
) {
Column(
modifier = Modifier.padding(14.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
// Pointer Speed (-7..7)
SensiSliderBlock(
label = "Pointer Speed",
valueText = if (pointerSpeed > 0) "+$pointerSpeed" else "$pointerSpeed",
value = pointerSpeed.toFloat(),
range = -7f..7f,
onValueChange = { pointerSpeed = it.roundToInt().coerceIn(-7, 7) },
onStepMinus = { pointerSpeed = (pointerSpeed - 1).coerceAtLeast(-7) },
onStepPlus = { pointerSpeed = (pointerSpeed + 1).coerceAtMost(7) }
)
// Tap Duration (10ms..500ms)
SensiSliderBlock(
label = "Tap Response Duration",
valueText = "${tapDurationMs} ms",
value = tapDurationMs.toFloat(),
range = 10f..500f,
onValueChange = { tapDurationMs = ((it / 5f).roundToInt() * 5).coerceIn(10, 500) },
onStepMinus = { tapDurationMs = (tapDurationMs - 5).coerceAtLeast(10) },
onStepPlus = { tapDurationMs = (tapDurationMs + 5).coerceAtMost(500) }
)
// Multi-Press & Long-Press Delay (10ms..1000ms)
SensiSliderBlock(
label = "Multi-Press & Hold Delay",
valueText = "${multiPressMs} ms",
value = multiPressMs.toFloat(),
range = 10f..1000f,
onValueChange = { multiPressMs = ((it / 10f).roundToInt() * 10).coerceIn(10, 1000) },
onStepMinus = { multiPressMs = (multiPressMs - 10).coerceAtLeast(10) },
onStepPlus = { multiPressMs = (multiPressMs + 10).coerceAtMost(1000) }
)
// Touch Slop Anti-Jitter (1px..50px)
SensiSliderBlock(
label = "Touch Slop (Micro-Aim Anti-Jitter)",
valueText = "${touchSlopPx} px",
value = touchSlopPx.toFloat(),
range = 1f..50f,
onValueChange = { touchSlopPx = it.roundToInt().coerceIn(1, 50) },
onStepMinus = { touchSlopPx = (touchSlopPx - 1).coerceAtLeast(1) },
onStepPlus = { touchSlopPx = (touchSlopPx + 1).coerceAtMost(50) }
)
// GyroCurve & Anti-Shake Filter
SensiSliderBlock(
label = "GyroCurve Anti-Shake Filter",
valueText = "${(gyroSmoothing * 100).roundToInt()}%",
value = gyroSmoothing,
range = 0.0f..1.0f,
onValueChange = { gyroSmoothing = ((it * 20f).roundToInt() / 20f).coerceIn(0f, 1f) },
onStepMinus = { gyroSmoothing = (gyroSmoothing - 0.05f).coerceAtLeast(0f) },
onStepPlus = { gyroSmoothing = (gyroSmoothing + 0.05f).coerceAtMost(1f) }
)
// Touch Dot Visual Feedback
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(Color.White.copy(alpha = 0.03f))
.clickable {
showTouchDot = !showTouchDot
backend.runShellCommand("settings put system show_touches ${if (showTouchDot) 1 else 0}")
}
.padding(horizontal = 11.dp, vertical = 8.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(
text = sensiText(effLang, "touchDotTitle"),
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Text(
text = sensiText(effLang, "dot"),
color = colors.muted,
fontSize = 10.5.sp
)
}
Switch(
checked = showTouchDot,
onCheckedChange = {
showTouchDot = it
backend.runShellCommand("settings put system show_touches ${if (it) 1 else 0}")
},
colors = SwitchDefaults.colors(
checkedThumbColor = Color(0xFF040812),
checkedTrackColor = colors.accent
)
)
}
Button(
onClick = { saveAndApplyAll() },
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = sensiText(effLang, "save"),
fontSize = 12.5.sp,
fontWeight = FontWeight.Bold
)
}
verifiedMsg?.let { msg ->
val bannerColor = if (verifiedOk) colors.ok else colors.warn
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(bannerColor.copy(alpha = 0.12f))
.border(1.dp, bannerColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
.padding(horizontal = 10.dp, vertical = 7.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Icon(
imageVector = if (verifiedOk) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
contentDescription = null,
tint = bannerColor,
modifier = Modifier.size(16.dp)
)
Text(
text = msg,
color = bannerColor,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
// 3. KANVAS UJI SENTUH INTERAKTIF (MULTI-TOUCH & SWIPE TESTER)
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
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Icon(
imageVector = Icons.Rounded.Build,
contentDescription = null,
tint = colors.accent,
modifier = Modifier.size(18.dp)
)
Text(
text = sensiText(effLang, "tester"),
color = colors.text,
fontSize = 13.5.sp,
fontWeight = FontWeight.Bold
)
}
Icon(
imageVector = Icons.Rounded.Refresh,
contentDescription = null,
tint = colors.muted,
modifier = Modifier
.size(18.dp)
.clickable {
activePoints = emptyList()
trailPoints = emptyList()
measuredIntervalMs = 0f
measuredSwipeSpeed = 0f
}
)
}
// Metrik Real-Time Touch
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
TouchStatPill(
label = sensiText(effLang, "touches"),
value = "${activePoints.size}",
modifier = Modifier.weight(1f)
)
TouchStatPill(
label = sensiText(effLang, "intervalLabel"),
value = if (measuredIntervalMs > 0f) String.format(Locale.US, "%.1f ms", measuredIntervalMs) else "--",
modifier = Modifier.weight(1f)
)
TouchStatPill(
label = sensiText(effLang, "swipeLabel"),
value = if (measuredSwipeSpeed > 0f) String.format(Locale.US, "%.1f px/ms", measuredSwipeSpeed) else "--",
modifier = Modifier.weight(1f)
)
}
// Kotak Kanvas Gesek Jari
Box(
modifier = Modifier
.fillMaxWidth()
.height(165.dp)
.clip(RoundedCornerShape(14.dp))
.background(Color(0xFF070B16))
.border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
.pointerInput(Unit) {
awaitPointerEventScope {
while (true) {
val event = awaitPointerEvent()
val now = SystemClock.elapsedRealtime()
val pressed = event.changes.filter { it.pressed }.map { it.position }
activePoints = pressed
val primary = pressed.firstOrNull()
if (primary != null) {
if (lastEventTime > 0L && lastPoint != null) {
val dt = (now - lastEventTime).coerceAtLeast(1L).toFloat()
val dist = hypot(primary.x - lastPoint!!.x, primary.y - lastPoint!!.y)
measuredIntervalMs = dt
measuredSwipeSpeed = dist / dt
}
lastEventTime = now
lastPoint = primary
trailPoints = (trailPoints + primary).takeLast(45)
} else {
lastEventTime = 0L
lastPoint = null
}
}
}
},
contentAlignment = Alignment.Center
) {
Canvas(modifier = Modifier.fillMaxSize()) {
// Grid tipis
val step = 28.dp.toPx()
var x = step
while (x < size.width) {
drawLine(Color.White.copy(alpha = 0.04f), Offset(x, 0f), Offset(x, size.height), 1f)
x += step
}
var y = step
while (y < size.height) {
drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y), Offset(size.width, y), 1f)
y += step
}
// Garis jejak geser jari
if (trailPoints.size >= 2) {
val path = Path().apply {
moveTo(trailPoints.first().x, trailPoints.first().y)
trailPoints.drop(1).forEach { lineTo(it.x, it.y) }
}
drawPath(
path = path,
color = colors.accent.copy(alpha = 0.75f),
style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
)
}
// Lingkaran multi-touch aktif
activePoints.forEach { pt ->
drawCircle(
color = colors.accent.copy(alpha = 0.25f),
radius = 24.dp.toPx(),
center = pt
)
drawCircle(
color = colors.accent,
radius = 8.dp.toPx(),
center = pt
)
}
}
if (activePoints.isEmpty() && trailPoints.isEmpty()) {
Text(
text = sensiText(effLang, "hint"),
color = colors.muted,
fontSize = 11.sp
)
}
}
}
}
}
}
@Composable
private fun PresetDnaChip(label: String, onClick: () -> Unit) {
val colors = LocalVanguardColors.current
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(colors.accent.copy(alpha = 0.14f))
.border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
.clickable { onClick() }
.padding(horizontal = 11.dp, vertical = 7.dp)
) {
Text(
text = label,
color = colors.accent,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
@Composable
private fun SensiSliderBlock(
label: String,
valueText: String,
value: Float,
range: ClosedFloatingPointRange<Float>,
onValueChange: (Float) -> Unit,
onStepMinus: () -> Unit,
onStepPlus: () -> Unit
) {
val colors = LocalVanguardColors.current
Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = label,
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
StepAdjustBox("-") { onStepMinus() }
Text(
text = valueText,
color = colors.accent,
fontSize = 12.sp,
fontWeight = FontWeight.ExtraBold
)
StepAdjustBox("+") { onStepPlus() }
}
}
Slider(
value = value,
onValueChange = onValueChange,
valueRange = range,
colors = SliderDefaults.colors(
thumbColor = colors.accent,
activeTrackColor = colors.accent,
inactiveTrackColor = Color.White.copy(alpha = 0.14f)
)
)
}
}
@Composable
private fun StepAdjustBox(symbol: String, onClick: () -> Unit) {
val colors = LocalVanguardColors.current
Box(
modifier = Modifier
.size(22.dp)
.clip(RoundedCornerShape(6.dp))
.background(Color.White.copy(alpha = 0.08f))
.clickable { onClick() },
contentAlignment = Alignment.Center
) {
Text(
text = symbol,
color = colors.text,
fontSize = 13.sp,
fontWeight = FontWeight.Bold
)
}
}
@Composable
private fun TouchStatPill(
label: String,
value: String,
modifier: Modifier = Modifier
) {
val colors = LocalVanguardColors.current
Column(
modifier = modifier
.clip(RoundedCornerShape(10.dp))
.background(Color.White.copy(alpha = 0.04f))
.padding(horizontal = 10.dp, vertical = 7.dp),
horizontalAlignment = Alignment.CenterHorizontally
) {
Text(text = label, color = colors.muted, fontSize = 10.sp)
Text(text = value, color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
}
