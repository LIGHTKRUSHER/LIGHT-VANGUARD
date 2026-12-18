package com.lightkrusher.vanguard.ui.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.ui.components.HighRiskConfirmDialog
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import java.util.Locale

private val SPECIAL_COPY = mapOf(
    "ja" to mapOf(
        "detected" to "検出済み (%s%)",
        "banner" to "VANGUARD SPECIAL • 銀行アプリ、バッテリー、ラボ",
        "guide" to "銀行アプリを開く前に Banco モードを有効にすると、すべての画面オーバーレイを一時停止できます。予期しない再起動時は起動時保護が自動適用を中止します。",
        "bancoSubtitle" to "銀行アプリの使用前にすべてのオーバーレイを一時停止",
        "safe" to "安全 • オーバーレイを停止しました。銀行アプリを使用できます",
        "bancoTitle" to "安全な Banco モードを有効化",
        "bancoDesc" to "照準、Pill、HUD、AssistiveTouch を即時停止",
        "batterySubtitle" to "バッテリー容量、電圧、温度の推定値",
        "health" to "推定状態",
        "temp" to "温度と電圧",
        "refreshed" to "バッテリー情報を更新しました。",
        "scan" to "バッテリー状態を再スキャン",
        "settingsSubtitle" to "system / secure / global の隠し設定を編集",
        "search" to "設定キーを検索（例: refresh_rate, animator）...",
        "bootSubtitle" to "安全な起動後の復元とシェル実行",
        "restoreTitle" to "起動時に安全に自動復元",
        "abort" to "異常な再起動を検出すると自動中止",
        "blocked" to "ブロック: 危険なコマンドは許可されていません。",
        "run" to "シェルコマンドを実行",
        "warning" to "このコマンドは Shizuku/Root 権限で実行されます。構文が正しいことを確認してください。"
    ),
    "zh" to mapOf(
        "detected" to "已检测 (%s%)",
        "banner" to "VANGUARD SPECIAL • 银行模式、电池与实验室",
        "guide" to "打开银行应用前启用 Banco 模式，可暂时停用所有悬浮窗。若设备意外重启，启动保护会自动取消重新应用。",
        "bancoSubtitle" to "使用银行应用前暂时关闭所有悬浮窗",
        "safe" to "安全 • 所有悬浮窗已关闭，可使用银行应用",
        "bancoTitle" to "启用安全 Banco 模式",
        "bancoDesc" to "立即停止准星、胶囊、HUD 和 AssistiveTouch",
        "batterySubtitle" to "估算电池实际容量、电压和温度",
        "health" to "估算健康度",
        "temp" to "温度与电压",
        "refreshed" to "电池信息已更新。",
        "scan" to "重新扫描电池健康度",
        "settingsSubtitle" to "编辑 system / secure / global 隐藏参数",
        "search" to "搜索设置项（例如 refresh_rate、animator）...",
        "bootSubtitle" to "安全的重启后恢复与交互式命令终端",
        "restoreTitle" to "开机时安全自动恢复",
        "abort" to "检测到异常重启时自动取消",
        "blocked" to "已阻止：不允许执行破坏性命令！",
        "run" to "运行 Shell 命令",
        "warning" to "此命令将以 Shizuku/Root 权限直接运行。请确认命令语法正确。"
    ),
    "es" to mapOf(
        "detected" to "Detectado (%s%)",
        "banner" to "VANGUARD SPECIAL • Modo bancario, batería y Labs",
        "guide" to "Activa el modo Banco antes de abrir apps bancarias para suspender temporalmente las superposiciones. La protección de arranque cancela la reaplicación tras un reinicio inesperado.",
        "bancoSubtitle" to "Desactiva temporalmente las superposiciones antes de usar apps bancarias",
        "safe" to "SEGURO • Superposiciones desactivadas; listo para usar la app bancaria",
        "bancoTitle" to "Activar modo Banco seguro",
        "bancoDesc" to "Detiene al instante la mira, Pill, HUD y AssistiveTouch",
        "batterySubtitle" to "Estimación de capacidad real, voltaje y temperatura",
        "health" to "Salud estimada",
        "temp" to "Temp. y voltaje",
        "refreshed" to "Telemetría de batería actualizada.",
        "scan" to "Volver a analizar la salud de la batería",
        "settingsSubtitle" to "Edita parámetros ocultos system / secure / global",
        "search" to "Buscar parámetro (p. ej., refresh_rate, animator)...",
        "bootSubtitle" to "Restauración segura tras el arranque y terminal interactiva",
        "restoreTitle" to "Restauración automática segura al iniciar",
        "abort" to "Cancela automáticamente si detecta un reinicio anormal",
        "blocked" to "BLOQUEADO: ¡No se permiten comandos destructivos!",
        "run" to "Ejecutar comando Shell",
        "warning" to "Este comando se ejecuta con tus privilegios de Shizuku/Root. Comprueba que la sintaxis sea correcta."
    ),
    "pt" to mapOf(
        "detected" to "Detectado (%s%%)",
        "banner" to "VANGUARD SPECIAL • Modo banco, bateria e Labs",
        "guide" to "Ative o modo Banco antes de abrir apps bancários para suspender temporariamente as sobreposições. A proteção de inicialização cancela a reaplicação após uma reinicialização inesperada.",
        "bancoSubtitle" to "Desativa temporariamente as sobreposições antes de usar apps bancários",
        "safe" to "SEGURO • Sobreposições desativadas; pronto para o app bancário",
        "bancoTitle" to "Ativar modo Banco seguro",
        "bancoDesc" to "Interrompe mira, Pill, HUD e AssistiveTouch imediatamente",
        "batterySubtitle" to "Estimativa da capacidade real, tensão e temperatura",
        "health" to "Saúde estimada",
        "temp" to "Temp. e tensão",
        "refreshed" to "Telemetria da bateria atualizada.",
        "scan" to "Verificar novamente a saúde da bateria",
        "settingsSubtitle" to "Editar parâmetros ocultos system / secure / global",
        "search" to "Buscar parâmetro (ex.: refresh_rate, animator)...",
        "bootSubtitle" to "Restauração segura após inicialização e terminal interativo",
        "restoreTitle" to "Restauração automática segura na inicialização",
        "abort" to "Cancela automaticamente se detectar reinicialização anormal",
        "blocked" to "BLOQUEADO: comandos destrutivos não são permitidos!",
        "run" to "Executar comando Shell",
        "warning" to "Este comando será executado com seus privilégios Shizuku/Root. Confirme se a sintaxe está correta."
    ),
    "ru" to mapOf(
        "detected" to "Обнаружено (%s%)",
        "banner" to "VANGUARD SPECIAL • Банковский режим, батарея и Labs",
        "guide" to "Включите режим Banco перед запуском банковских приложений, чтобы временно отключить оверлеи. Защита загрузки отменит повторное применение после неожиданной перезагрузки.",
        "bancoSubtitle" to "Временно отключает оверлеи перед использованием банковских приложений",
        "safe" to "БЕЗОПАСНО • Оверлеи отключены, можно открыть банковское приложение",
        "bancoTitle" to "Включить безопасный режим Banco",
        "bancoDesc" to "Немедленно отключает прицел, Pill, HUD и AssistiveTouch",
        "batterySubtitle" to "Оценка ёмкости, напряжения и температуры батареи",
        "health" to "Оценка состояния",
        "temp" to "Температура и напряжение",
        "refreshed" to "Данные батареи обновлены.",
        "scan" to "Повторно проверить состояние батареи",
        "settingsSubtitle" to "Изменение скрытых параметров system / secure / global",
        "search" to "Поиск параметра (например, refresh_rate, animator)...",
        "bootSubtitle" to "Безопасное восстановление после загрузки и терминал",
        "restoreTitle" to "Безопасное восстановление при загрузке",
        "abort" to "Автоматически отменить при обнаружении сбоя перезагрузки",
        "blocked" to "ЗАБЛОКИРОВАНО: опасные команды запрещены!",
        "run" to "Выполнить команду Shell",
        "warning" to "Команда будет выполнена с правами Shizuku/Root. Проверьте правильность синтаксиса."
    ),
    "en" to mapOf(
        "detected" to "Detected (%s%)",
        "banner" to "VANGUARD SPECIAL • Banco Mode, Battery & Labs",
        "guide" to "Enable Banco Mode before opening banking apps to temporarily suspend overlays. Boot-Persist Guard cancels re-apply after an unexpected reboot.",
        "bancoSubtitle" to "Temporarily disable all overlays before using banking apps",
        "safe" to "SAFE • All overlays disabled; ready for banking",
        "bancoTitle" to "Enable Safe Banco Mode",
        "bancoDesc" to "Instantly stop Crosshair, Pill, HUD, and AssistiveTouch",
        "batterySubtitle" to "Estimated battery capacity, voltage, and temperature",
        "health" to "Est. Health",
        "temp" to "Temp & Volt",
        "refreshed" to "Battery telemetry refreshed.",
        "scan" to "Re-scan Battery Health",
        "settingsSubtitle" to "Edit hidden system / secure / global settings",
        "search" to "Search setting (e.g. refresh_rate, animator)...",
        "bootSubtitle" to "Safe post-boot restoration and interactive shell runner",
        "restoreTitle" to "Safe Auto-Restore on Boot",
        "abort" to "Auto-aborts if an abnormal reboot is detected",
        "blocked" to "BLOCKED: Destructive commands are not allowed!",
        "run" to "Execute Shell Command",
        "warning" to "This command runs directly under your Shizuku/Root privileges. Make sure the syntax is valid."
    ),
    "fil" to mapOf(
        "detected" to "Nakita (%s%)",
        "banner" to "VANGUARD SPECIAL • Banco Mode, Baterya at Labs",
        "guide" to "I-enable ang Banco Mode bago magbukas ng mga banking app upang pansamantalang ihinto ang mga overlay. Kinakansela ng Boot-Persist Guard ang pag-apply muli pagkatapos ng hindi inaasahang reboot.",
        "bancoSubtitle" to "Pansamantalang i-disable ang lahat ng overlay bago gumamit ng mga banking app",
        "safe" to "LIGTAS • Naka-disable ang lahat ng overlay; handa na para sa pagbabangko",
        "bancoTitle" to "I-enable ang Ligtas na Banco Mode",
        "bancoDesc" to "Agad na itigil ang Crosshair, Pill, HUD, at AssistiveTouch",
        "batterySubtitle" to "Tinatayang kapasidad ng baterya, boltahe, at temperatura",
        "health" to "Tinatayang Kalusugan",
        "temp" to "Temp at Volt",
        "refreshed" to "Na-refresh ang telemetriya ng baterya.",
        "scan" to "I-scan Muli ang Kalusugan ng Baterya",
        "settingsSubtitle" to "I-edit ang nakatagong system / secure / global settings",
        "search" to "Maghanap ng setting (hal. refresh_rate, animator)...",
        "bootSubtitle" to "Ligtas na pagbabalik pagkatapos mag-boot at interactive shell runner",
        "restoreTitle" to "Ligtas na Auto-Restore sa Boot",
        "abort" to "Awtomatikong hihinto kung may natukoy na abnormal na reboot",
        "blocked" to "NAKA-BLOCK: Hindi pinapayagan ang mga mapanirang utos!",
        "run" to "Patakbuhin ang Shell Command",
        "warning" to "Direktang tumatakbo ang utos na ito sa ilalim ng iyong Shizuku/Root privileges. Tiyaking tama ang syntax."
    ),
    "vi" to mapOf(
        "detected" to "Đã phát hiện (%s%)",
        "banner" to "VANGUARD SPECIAL • Chế độ Banco, Pin & Labs",
        "guide" to "Bật Chế độ Banco trước khi mở ứng dụng ngân hàng để tạm ngưng lớp phủ. Boot-Persist Guard sẽ hủy áp dụng lại sau khi khởi động lại bất thường.",
        "bancoSubtitle" to "Tạm tắt tất cả lớp phủ trước khi dùng ứng dụng ngân hàng",
        "safe" to "AN TOÀN • Đã tắt mọi lớp phủ; sẵn sàng cho ngân hàng",
        "bancoTitle" to "Bật Chế độ Banco an toàn",
        "bancoDesc" to "Dừng ngay Tâm ngắm, Pill, HUD và AssistiveTouch",
        "batterySubtitle" to "Ước tính dung lượng pin thực tế, điện áp và nhiệt độ",
        "health" to "Sức khỏe ước tính",
        "temp" to "Nhiệt độ & Áp",
        "refreshed" to "Đã làm mới dữ liệu pin.",
        "scan" to "Quét lại sức khỏe pin",
        "settingsSubtitle" to "Chỉnh sửa thông số ẩn system / secure / global",
        "search" to "Tìm thông số (vd: refresh_rate, animator)...",
        "bootSubtitle" to "Khôi phục an toàn sau khởi động và trình chạy lệnh shell",
        "restoreTitle" to "Tự động khôi phục an toàn khi khởi động",
        "abort" to "Tự động hủy nếu phát hiện khởi động lại bất thường",
        "blocked" to "ĐÃ CHẶN: Không cho phép lệnh phá hoại!",
        "run" to "Chạy lệnh Shell",
        "warning" to "Lệnh này chạy trực tiếp dưới quyền Shizuku/Root của bạn. Hãy đảm bảo cú pháp hợp lệ."
    ),
    "id" to mapOf(
        "detected" to "Terbaca (%s%)",
        "banner" to "VANGUARD SPECIAL • Mode Banco, Baterai & Labs",
        "guide" to "Aktifkan Mode Banco sebelum membuka aplikasi M-Banking agar semua overlay layar dimatikan sementara. Boot-Persist Guard otomatis membatalkan penerapan ulang jika HP restart mendadak.",
        "bancoSubtitle" to "Matikan semua overlay sementara sebelum M-Banking",
        "safe" to "AMAN • Semua overlay dimatikan & siap M-Banking",
        "bancoTitle" to "Aktifkan Mode Banco Aman",
        "bancoDesc" to "Hentikan Crosshair, Pill, HUD & AssistiveTouch seketika",
        "batterySubtitle" to "Estimasi kapasitas aktual baterai, voltase & suhu",
        "health" to "Kesehatan",
        "temp" to "Suhu & Volt",
        "refreshed" to "Telemetri baterai diperbarui.",
        "scan" to "Pindai Ulang Kesehatan Baterai",
        "settingsSubtitle" to "Tulis parameter tersembunyi system / secure / global",
        "search" to "Cari parameter (misal: refresh_rate, animator)...",
        "bootSubtitle" to "Pemulihan otomatis pasca-boot & terminal perintah langsung",
        "restoreTitle" to "Auto-Restore Aman Saat Boot",
        "abort" to "Otomatis batal jika terdeteksi boot tidak normal",
        "blocked" to "DIBLOKIR: Perintah destruktif dilarang!",
        "run" to "Jalankan Perintah Shell",
        "warning" to "Perintah shell dijalankan langsung dengan hak akses Shizuku/Root Anda. Pastikan sintaks perintah sudah benar."
    )
)

private val SPECIAL_EXTRA = mapOf(
    "ja" to mapOf(
        "bankTitle" to "Banco モード（銀行・電子ウォレットの安全）", "bankOn" to "Banco モードを有効にしました！", "bankOff" to "Banco モードを無効にしました。",
        "batteryTitle" to "バッテリー状態とテレメトリー分析", "settingsTitle" to "Android 隠し設定エクスプローラー",
        "write" to "書き込む", "updated" to "更新しました: %s = %s", "terminalTitle" to "起動時保護とシェルターミナル",
        "shellLabel" to "シェルコマンド (UID 2000 / UID 0)",
        "bootPersistOn" to "Boot-Persist Guard を有効にしました",
        "bootPersistOff" to "Boot-Persist Guard を無効にしました",
        "cmdFailed" to "コマンドに失敗しました。Shizuku 権限とログを確認してください。",
        "executedOk" to "実行完了: %s"
    ),
    "zh" to mapOf(
        "bankTitle" to "Banco 模式（银行与电子钱包安全）", "bankOn" to "Banco 模式已启用！", "bankOff" to "Banco 模式已关闭。",
        "batteryTitle" to "电池健康与遥测分析", "settingsTitle" to "Android 隐藏设置浏览器",
        "write" to "写入", "updated" to "已更新 %s = %s", "terminalTitle" to "启动持久保护与 Shell 终端",
        "shellLabel" to "Shell 命令（UID 2000 / UID 0）",
        "bootPersistOn" to "Boot-Persist Guard 已启用",
        "bootPersistOff" to "Boot-Persist Guard 已关闭",
        "cmdFailed" to "命令执行失败。请检查 Shizuku 权限和日志。",
        "executedOk" to "执行完成：%s"
    ),
    "es" to mapOf(
        "bankTitle" to "Modo Banco (seguridad bancaria y de monederos)", "bankOn" to "¡Modo Banco activado!", "bankOff" to "Modo Banco desactivado.",
        "batteryTitle" to "Analizador de salud y telemetría de batería", "settingsTitle" to "Explorador de ajustes ocultos de Android",
        "write" to "Escribir", "updated" to "Actualizado: %s = %s", "terminalTitle" to "Protección de arranque y terminal Shell",
        "shellLabel" to "Comando Shell (UID 2000 / UID 0)",
        "bootPersistOn" to "Boot-Persist Guard activado",
        "bootPersistOff" to "Boot-Persist Guard desactivado",
        "cmdFailed" to "Error al ejecutar el comando. Comprueba Shizuku y los registros.",
        "executedOk" to "Ejecutado: %s"
    ),
    "pt" to mapOf(
        "bankTitle" to "Modo Banco (segurança para bancos e carteiras)", "bankOn" to "Modo Banco ativado!", "bankOff" to "Modo Banco desativado.",
        "batteryTitle" to "Analisador de saúde e telemetria da bateria", "settingsTitle" to "Explorador de configurações ocultas do Android",
        "write" to "Gravar", "updated" to "Atualizado: %s = %s", "terminalTitle" to "Proteção de inicialização e terminal Shell",
        "shellLabel" to "Comando Shell (UID 2000 / UID 0)",
        "bootPersistOn" to "Boot-Persist Guard ativado",
        "bootPersistOff" to "Boot-Persist Guard desativado",
        "cmdFailed" to "Falha no comando. Verifique o acesso do Shizuku e os logs.",
        "executedOk" to "Executado: %s"
    ),
    "ru" to mapOf(
        "bankTitle" to "Режим Banco (безопасность банков и кошельков)", "bankOn" to "Режим Banco включён!", "bankOff" to "Режим Banco выключен.",
        "batteryTitle" to "Анализ состояния и телеметрии батареи", "settingsTitle" to "Обозреватель скрытых настроек Android",
        "write" to "Записать", "updated" to "Обновлено: %s = %s", "terminalTitle" to "Защита загрузки и терминал Shell",
        "shellLabel" to "Команда Shell (UID 2000 / UID 0)",
        "bootPersistOn" to "Boot-Persist Guard включён",
        "bootPersistOff" to "Boot-Persist Guard выключен",
        "cmdFailed" to "Сбой команды. Проверьте доступ Shizuku и журнал.",
        "executedOk" to "Выполнено: %s"
    ),
    "en" to mapOf(
        "bankTitle" to "Banco Mode (Banking & E-Wallet Safety)", "bankOn" to "Banco Mode enabled!", "bankOff" to "Banco Mode disabled.",
        "batteryTitle" to "Battery Health & Telemetry Analyzer", "settingsTitle" to "Hidden Android Settings Explorer",
        "write" to "Write", "updated" to "Updated %s = %s", "terminalTitle" to "Boot-Persist Guard & Shell Terminal",
        "shellLabel" to "Shell Command (UID 2000 / UID 0)",
        "bootPersistOn" to "Boot-Persist Guard enabled",
        "bootPersistOff" to "Boot-Persist Guard disabled",
        "cmdFailed" to "Command failed. Check Shizuku access and Logs.",
        "executedOk" to "Executed: %s"
    ),
    "fil" to mapOf(
        "bankTitle" to "Banco Mode (Kaligtasan sa Banking at E-Wallet)", "bankOn" to "Naka-enable ang Banco Mode!", "bankOff" to "Naka-disable ang Banco Mode.",
        "batteryTitle" to "Battery Health at Telemetry Analyzer", "settingsTitle" to "Hidden Android Settings Explorer",
        "write" to "Isulat", "updated" to "Na-update ang %s = %s", "terminalTitle" to "Boot-Persist Guard at Shell Terminal",
        "shellLabel" to "Shell Command (UID 2000 / UID 0)",
        "bootPersistOn" to "Naka-enable ang Boot-Persist Guard",
        "bootPersistOff" to "Naka-disable ang Boot-Persist Guard",
        "cmdFailed" to "Nabigo ang utos. Suriin ang access ng Shizuku at Logs.",
        "executedOk" to "Naipatupad: %s"
    ),
    "vi" to mapOf(
        "bankTitle" to "Chế độ Banco (An toàn Ngân hàng & Ví điện tử)", "bankOn" to "Đã bật Chế độ Banco!", "bankOff" to "Đã tắt Chế độ Banco.",
        "batteryTitle" to "Phân tích Sức khỏe & Dữ liệu Pin", "settingsTitle" to "Trình duyệt Cài đặt ẩn Android",
        "write" to "Ghi", "updated" to "Đã cập nhật %s = %s", "terminalTitle" to "Boot-Persist Guard & Terminal Shell",
        "shellLabel" to "Lệnh Shell (UID 2000 / UID 0)",
        "bootPersistOn" to "Đã bật Boot-Persist Guard",
        "bootPersistOff" to "Đã tắt Boot-Persist Guard",
        "cmdFailed" to "Lệnh thất bại. Hãy kiểm tra quyền Shizuku và Nhật ký.",
        "executedOk" to "Đã thực thi: %s"
    ),
    "id" to mapOf(
        "bankTitle" to "Mode Banco (Banking & E-Wallet Safety)", "bankOn" to "Mode Banco AKTIF!", "bankOff" to "Mode Banco dimatikan.",
        "batteryTitle" to "Battery Health & Telemetry Analyzer", "settingsTitle" to "Hidden Android Settings Explorer",
        "write" to "Write", "updated" to "Updated %s = %s", "terminalTitle" to "Boot-Persist Guard & Shell Terminal",
        "shellLabel" to "Shell Command (UID 2000 / UID 0)",
        "bootPersistOn" to "Boot-Persist Guard AKTIF",
        "bootPersistOff" to "Boot-Persist Guard nonaktif",
        "cmdFailed" to "Perintah gagal. Periksa akses Shizuku dan tab Logs.",
        "executedOk" to "Dijalankan: %s"
    )
)

private fun specialText(langCode: String, key: String, vararg args: Any): String {
    val template = SPECIAL_COPY[langCode]?.get(key) ?: SPECIAL_EXTRA[langCode]?.getValue(key)
        ?: SPECIAL_COPY.getValue("en")[key] ?: SPECIAL_EXTRA.getValue("en").getValue(key)
    return args.fold(template) { result, arg -> result.replaceFirst("%s", arg.toString()) }
}

private data class HiddenSettingEntry(
    val namespace: String,
    val key: String,
    val title: String,
    val hintValues: String
)

private val HIDDEN_SETTINGS_CATALOG = listOf(
    HiddenSettingEntry("global", "animator_duration_scale", "Animator Duration Scale", "0.0 / 0.5 / 1.0"),
    HiddenSettingEntry("global", "window_animation_scale", "Window Animation Scale", "0.0 / 0.5 / 1.0"),
    HiddenSettingEntry("global", "transition_animation_scale", "Transition Animation Scale", "0.0 / 0.5 / 1.0"),
    HiddenSettingEntry("system", "peak_refresh_rate", "Peak Refresh Rate (Hz)", "60 / 90 / 120 / 144"),
    HiddenSettingEntry("system", "min_refresh_rate", "Min Refresh Rate (Hz)", "60 / 90 / 120"),
    HiddenSettingEntry("global", "cached_apps_freezer", "Cached Apps Freezer", "enabled / disabled"),
    HiddenSettingEntry("global", "ram_expand_size_list", "RAM Plus / Virtual RAM", "0 / 2048 / 4096"),
    HiddenSettingEntry("global", "heads_up_notifications_enabled", "Heads-Up Popups", "0 / 1"),
    HiddenSettingEntry("secure", "tap_duration_threshold", "Tap Duration Threshold (ms)", "25 / 50 / 80"),
    HiddenSettingEntry("secure", "long_press_timeout", "Long Press Timeout (ms)", "200 / 300 / 400"),
    HiddenSettingEntry("system", "pointer_speed", "Pointer Sensitivity Speed", "-7 .. 7"),
    HiddenSettingEntry("global", "private_dns_mode", "Private DNS Mode", "off / opportunistic / hostname"),
    HiddenSettingEntry("global", "wifi_scan_always_enabled", "Wi-Fi Background Scanning", "0 / 1"),
    HiddenSettingEntry("global", "ble_scan_always_enabled", "Bluetooth Background Scanning", "0 / 1"),
    HiddenSettingEntry("global", "low_power", "System Battery Saver", "0 / 1"),
    HiddenSettingEntry("system", "screen_off_timeout", "Screen Timeout (ms)", "30000 / 60000 / 300000")
)

@Composable
fun VanguardSpecialScreen(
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

    var bancoModeActive by remember { mutableStateOf(prefs.getBoolean("vg_banco_mode", false)) }
    var bancoAuditStatus by remember { mutableStateOf("") }

    var batteryHealthPct by remember { mutableStateOf("--") }
    var batteryTempVolt by remember { mutableStateOf("--") }

    var settingSearch by remember { mutableStateOf("") }
    var selectedSetting by remember { mutableStateOf(HIDDEN_SETTINGS_CATALOG.first()) }
    var settingValueInput by remember { mutableStateOf("") }

    var bootPersistEnabled by remember {
        mutableStateOf(prefs.getBoolean("vg_boot_persist_enabled", true))
    }
    var shellCmdInput by remember { mutableStateOf("getprop ro.build.version.release") }
    var shellCmdOutput by remember { mutableStateOf("") }
    var pendingShellConfirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    fun refreshBatteryTelemetry() {
        val bmIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = bmIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val tempTenth = bmIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltMv = bmIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val counterUah = bm?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) ?: 0L

        if (level > 0 && counterUah > 0L) {
            val currentMah = counterUah / 1000.0
            val estimatedFullMah = (currentMah / (level / 100.0)).toInt()
            val designGuess = if (estimatedFullMah > 5200) 6000 else if (estimatedFullMah > 4200) 5000 else 4500
            val health = ((estimatedFullMah.toFloat() / designGuess) * 100f).coerceIn(50f, 100f)
            batteryHealthPct = String.format(Locale.US, "~%.0f%% (%d mAh)", health, estimatedFullMah)
        } else {
            batteryHealthPct = specialText(effLang, "detected", level)
        }
        batteryTempVolt = String.format(Locale.US, "%.1f°C • %.2fV", tempTenth / 10f, voltMv / 1000f)
    }

    LaunchedEffect(Unit) {
        refreshBatteryTelemetry()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = specialText(effLang, "banner"),
            guideText = specialText(effLang, "guide")
        )

        SpecialCard(
            icon = Icons.Rounded.Lock,
            title = specialText(effLang, "bankTitle"),
            subtitle = specialText(effLang, "bancoSubtitle")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (bancoModeActive) colors.ok.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
                    .border(
                        1.dp,
                        if (bancoModeActive) colors.ok.copy(alpha = 0.45f) else colors.cardBorder,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        val next = !bancoModeActive
                        bancoModeActive = next
                        prefs.edit().putBoolean("vg_banco_mode", next).apply()
                        if (next) {
                            prefs.edit()
                                .putBoolean("vg_ov_crosshair", false)
                                .putBoolean("vg_ov_hud", false)
                                .putBoolean("vg_ov_blackscreen", false)
                                .putBoolean("vg_ui_dynamic_pill", false)
                                .putBoolean("vg_ui_ios_cc", false)
                                .putBoolean("vg_ui_assistive", false)
                                .putBoolean("vg_ui_standby", false)
                                .putBoolean("vg_ui_edge_light", false)
                                .apply()
                            context.sendBroadcast(
                                Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName)
                            )
                            bancoAuditStatus = specialText(effLang, "safe")
                            onNotify(specialText(effLang, "bankOn"))
                        } else {
                        bancoAuditStatus = ""
onNotify(specialText(effLang, "bankOff"))
}
}
.padding(horizontal = 12.dp, vertical = 10.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text(
text = specialText(effLang, "bancoTitle"),
color = colors.text,
fontSize = 12.5.sp,
fontWeight = FontWeight.Bold
)
Text(
text = specialText(effLang, "bancoDesc"),
color = colors.muted,
fontSize = 10.5.sp
)
}
Switch(
checked = bancoModeActive,
onCheckedChange = null,
colors = SwitchDefaults.colors(
checkedThumbColor = Color(0xFF040812),
checkedTrackColor = colors.ok
)
)
}
if (bancoAuditStatus.isNotBlank()) {
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
Icon(
imageVector = Icons.Rounded.CheckCircle,
contentDescription = null,
tint = colors.ok,
modifier = Modifier.size(15.dp)
)
Text(
text = bancoAuditStatus,
color = colors.ok,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
SpecialCard(
icon = Icons.Rounded.Refresh,
title = specialText(effLang, "batteryTitle"),
subtitle = specialText(effLang, "batterySubtitle")
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
StatBox(
label = specialText(effLang, "health"),
value = batteryHealthPct,
modifier = Modifier.weight(1f)
)
StatBox(
label = specialText(effLang, "temp"),
value = batteryTempVolt,
modifier = Modifier.weight(1f)
)
}
Button(
onClick = {
refreshBatteryTelemetry()
onNotify(specialText(effLang, "refreshed"))
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent.copy(alpha = 0.16f),
contentColor = colors.accent
)
) {
Text(
text = specialText(effLang, "scan"),
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
}
SpecialCard(
icon = Icons.Rounded.Search,
title = specialText(effLang, "settingsTitle"),
subtitle = specialText(effLang, "settingsSubtitle")
) {
OutlinedTextField(
value = settingSearch,
onValueChange = { settingSearch = it },
singleLine = true,
placeholder = {
Text(
text = specialText(effLang, "search"),
fontSize = 11.sp,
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
val filteredSettings = remember(settingSearch) {
val q = settingSearch.trim().lowercase()
HIDDEN_SETTINGS_CATALOG.filter {
q.isEmpty() || it.key.lowercase().contains(q) || it.title.lowercase().contains(q)
}.take(5)
}
Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
filteredSettings.forEach { item ->
val picked = selectedSetting.key == item.key
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(9.dp))
.background(if (picked) colors.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.03f))
.border(1.dp, if (picked) colors.accent else Color.Transparent, RoundedCornerShape(9.dp))
.clickable {
selectedSetting = item
settingValueInput = ""
}
.padding(horizontal = 10.dp, vertical = 7.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(item.title, color = colors.text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
Text("${item.namespace} • ${item.key}", color = colors.muted, fontSize = 9.5.sp)
}
Text(item.hintValues, color = colors.accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
}
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalAlignment = Alignment.CenterVertically
) {
OutlinedTextField(
value = settingValueInput,
onValueChange = { settingValueInput = it },
singleLine = true,
label = { Text(selectedSetting.key, fontSize = 10.sp) },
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
Button(
onClick = {
val v = settingValueInput.trim()
if (v.isEmpty()) return@Button
val ok = backend.runShellCommand("settings put ${selectedSetting.namespace} ${selectedSetting.key} $v")
onNotify(
if (ok) specialText(effLang, "updated", selectedSetting.key, v)
else specialText(effLang, "cmdFailed")
)
},
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(specialText(effLang, "write"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
}
}
}
SpecialCard(
icon = Icons.Rounded.Build,
title = specialText(effLang, "terminalTitle"),
subtitle = specialText(effLang, "bootSubtitle")
) {
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(Color.White.copy(alpha = 0.03f))
.clickable {
bootPersistEnabled = !bootPersistEnabled
prefs.edit().putBoolean("vg_boot_persist_enabled", bootPersistEnabled).apply()
onNotify(specialText(effLang, if (bootPersistEnabled) "bootPersistOn" else "bootPersistOff"))
}
.padding(horizontal = 10.dp, vertical = 7.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(
text = specialText(effLang, "restoreTitle"),
color = colors.text,
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
Text(
text = specialText(effLang, "abort"),
color = colors.muted,
fontSize = 10.sp
)
}
Switch(
checked = bootPersistEnabled,
onCheckedChange = null,
colors = SwitchDefaults.colors(
checkedThumbColor = Color(0xFF040812),
checkedTrackColor = colors.accent
)
)
}
OutlinedTextField(
value = shellCmdInput,
onValueChange = { shellCmdInput = it },
singleLine = true,
label = { Text(specialText(effLang, "shellLabel"), fontSize = 10.5.sp) },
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
Button(
onClick = {
val cmd = shellCmdInput.trim()
if (cmd.isEmpty()) return@Button
val lower = cmd.lowercase()
if (lower.contains("rm -rf") || lower.contains("mkfs") || lower.contains("reboot bootloader")) {
onNotify(specialText(effLang, "blocked"))
return@Button
}
pendingShellConfirm = cmd to {
val result = backend.runShellCommandOutput(cmd)
shellCmdOutput = result.fold(
onSuccess = { out -> out.ifBlank { specialText(effLang, "executedOk", cmd) } },
onFailure = { err -> "ERROR: ${err.message ?: specialText(effLang, "cmdFailed")}" }
)
}
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color(0xFF1E293B),
contentColor = colors.accent
)
) {
Text(
text = specialText(effLang, "run"),
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
if (shellCmdOutput.isNotBlank()) {
Box(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(Color(0xFF050811))
.border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
.padding(10.dp)
) {
Text(
text = shellCmdOutput,
color = colors.accent,
fontSize = 10.5.sp,
fontFamily = FontFamily.Monospace
)
}
}
}
}
pendingShellConfirm?.let { (cmd, action) ->
HighRiskConfirmDialog(
featureName = "Shell: $cmd",
warningDetail = specialText(effLang, "warning"),
langCode = effLang,
onConfirm = action,
onDismiss = { pendingShellConfirm = null }
)
}
}
@Composable
private fun SpecialCard(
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

@Composable
private fun StatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalVanguardColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(text = label, color = colors.muted, fontSize = 10.sp)
        Text(text = value, color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
