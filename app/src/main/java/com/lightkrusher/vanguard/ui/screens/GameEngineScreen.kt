package com.lightkrusher.vanguard.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.model.DEFAULT_GAME_PACKAGE
import com.lightkrusher.vanguard.ui.components.HighRiskConfirmDialog
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import java.util.Locale
import kotlin.math.roundToInt

private val GAME_COPY = mapOf(
    "ja" to mapOf(
        "overlaySettings" to "設定 > 特別なアプリアクセス > 他のアプリの上に表示で LIGHT Vanguard を許可してください。",
        "overlayGrant" to "先に他のアプリの上に表示する権限を許可してください。",
        "banner" to "GAME ENGINE • ガイドと安全性",
        "guide" to "解像度縮小、Game Mode、DexOpt の対応状況はゲームや ROM によって異なります。失敗したコマンドは Logs で確認してください。SurfaceFlinger は画面合成を変更するため、二重確認が必要です。",
        "target" to "対象ゲームと個別プロファイル",
        "targetHint" to "ゲームごとに個別の設定を保存",
        "package" to "ゲームのパッケージ名",
        "close" to "ゲーム一覧を閉じる",
        "choose" to "インストール済みアプリから選択",
        "search" to "アプリ名またはパッケージを検索...",
        "select" to "選択",
        "intervention" to "解像度縮小とゲームモード設定",
        "scale" to "描画解像度の倍率",
        "gameMode" to "ゲームモード設定",
        "apply" to "対象ゲームに適用",
        "compile" to "ゲームのバイトコードを事前コンパイルして実行を高速化",
        "compileButton" to "DexOpt コンパイルを実行 (%s)",
        "surface" to "高リスク • 画面合成と入力遅延を調整",
        "tune" to "合成処理を調整",
        "reset" to "合成設定をリセット",
        "overlayTitle" to "ゲーム内オーバーレイと通知ブロック",
        "overlayHint" to "照準、FPS/温度 HUD、画面消灯、通知拒否",
        "crosshair" to "タッチを妨げない照準を画面中央に表示",
        "hud" to "FPS とバッテリー温度を画面に表示",
        "black" to "ゲームを閉じずに AMOLED 画面を黒くする",
        "headsUp" to "ゲーム中の通知バナーをブロック",
        "warning" to "SurfaceFlinger の設定を誤ると画面のちらつきや一時停止が発生します。内容を理解したうえで続行してください。"
    ),
    "zh" to mapOf(
        "overlaySettings" to "前往设置 > 特殊应用权限 > 显示在其他应用上层，并允许 LIGHT Vanguard。",
        "overlayGrant" to "请先授予“显示在其他应用上层”权限。",
        "banner" to "GAME ENGINE • 指南与安全",
        "guide" to "分辨率缩放、Game Mode 和 DexOpt 是否受支持取决于游戏和 ROM；失败的命令请查看 Logs。SurfaceFlinger 会修改屏幕合成，因此需要二次确认。",
        "target" to "目标游戏与独立配置",
        "targetHint" to "为每个游戏保存独立设置",
        "package" to "游戏包名",
        "close" to "关闭游戏列表",
        "choose" to "从已安装应用中选择",
        "search" to "搜索应用名或包名...",
        "select" to "选择",
        "intervention" to "游戏分辨率缩放与模式设置",
        "scale" to "渲染分辨率比例",
        "gameMode" to "游戏模式设置",
        "apply" to "应用到目标游戏",
        "compile" to "预编译游戏字节码，提升执行速度",
        "compileButton" to "运行 DexOpt 编译 (%s)",
        "surface" to "高风险 • 调整屏幕合成与输入延迟",
        "tune" to "调整合成器",
        "reset" to "重置合成器",
        "overlayTitle" to "游戏内悬浮窗与通知拦截",
        "overlayHint" to "准星、FPS/温度 HUD、息屏和免打扰",
        "crosshair" to "在屏幕中央显示不拦截触控的准星",
        "hud" to "悬浮显示 FPS 和电池温度",
        "black" to "挂机时显示纯黑屏，不关闭游戏",
        "headsUp" to "游戏期间屏蔽悬浮通知横幅",
        "warning" to "SurfaceFlinger 参数错误可能导致画面闪烁或暂时卡住。请确认了解风险后再继续。"
    ),
    "es" to mapOf(
        "overlaySettings" to "Ve a Ajustes > Acceso especial > Mostrar sobre otras apps y permite LIGHT Vanguard.",
        "overlayGrant" to "Concede primero el permiso para mostrar sobre otras aplicaciones.",
        "banner" to "GAME ENGINE • Guía y seguridad",
        "guide" to "La compatibilidad de escala, Game Mode y DexOpt depende del juego y la ROM; revisa Logs si algún comando falla. SurfaceFlinger requiere doble confirmación porque modifica la composición de pantalla.",
        "target" to "Juego objetivo y perfil individual",
        "targetHint" to "Guarda ajustes independientes para cada juego",
        "package" to "Paquete del juego",
        "close" to "Cerrar lista de juegos",
        "choose" to "Elegir aplicación instalada",
        "search" to "Buscar aplicación o paquete...",
        "select" to "ELEGIR",
        "intervention" to "Escala de resolución y modo de juego",
        "scale" to "Escala de resolución de renderizado",
        "gameMode" to "Perfil de modo de juego",
        "apply" to "Aplicar al juego seleccionado",
        "compile" to "Precompila el código del juego para acelerar su ejecución",
        "compileButton" to "Ejecutar compilación DexOpt (%s)",
        "surface" to "Alto riesgo • Ajustar composición y latencia táctil",
        "tune" to "Ajustar compositor",
        "reset" to "Restablecer compositor",
        "overlayTitle" to "Superposiciones del juego y bloqueo de avisos",
        "overlayHint" to "Mira, HUD de FPS/temperatura, pantalla negra y no molestar",
        "crosshair" to "Retícula flotante centrada que permite el paso táctil",
        "hud" to "Monitor flotante de FPS y temperatura de batería",
        "black" to "Pantalla AMOLED negra durante la inactividad sin cerrar el juego",
        "headsUp" to "Bloquea los avisos flotantes mientras juegas",
        "warning" to "Un ajuste incorrecto de SurfaceFlinger puede causar parpadeos o bloqueos temporales. Continúa solo si comprendes el riesgo."
    ),
    "pt" to mapOf(
        "overlaySettings" to "Acesse Configurações > Acesso especial > Sobrepor a outros apps e permita LIGHT Vanguard.",
        "overlayGrant" to "Conceda primeiro a permissão para sobrepor outros aplicativos.",
        "banner" to "GAME ENGINE • Guia e segurança",
        "guide" to "O suporte a escala, Game Mode e DexOpt depende do jogo e da ROM; confira Logs se algum comando falhar. O SurfaceFlinger exige confirmação dupla por alterar a composição da tela.",
        "target" to "Jogo alvo e perfil individual",
        "targetHint" to "Salve configurações separadas para cada jogo",
        "package" to "Pacote do jogo",
        "close" to "Fechar lista de jogos",
        "choose" to "Escolher aplicativo instalado",
        "search" to "Buscar aplicativo ou pacote...",
        "select" to "SELECIONAR",
        "intervention" to "Escala de resolução e modo de jogo",
        "scale" to "Escala da resolução de renderização",
        "gameMode" to "Perfil do modo de jogo",
        "apply" to "Aplicar ao jogo selecionado",
        "compile" to "Pré-compila o código do jogo para acelerar a execução",
        "compileButton" to "Executar compilação DexOpt (%s)",
        "surface" to "Alto risco • Ajustar composição e latência de entrada",
        "tune" to "Ajustar compositor",
        "reset" to "Redefinir compositor",
        "overlayTitle" to "Sobreposições do jogo e bloqueio de avisos",
        "overlayHint" to "Mira, HUD de FPS/temperatura, tela preta e não perturbe",
        "crosshair" to "Mira flutuante central com toque pass-through",
        "hud" to "Monitor flutuante de FPS e temperatura da bateria",
        "black" to "Tela AMOLED preta durante inatividade sem fechar o jogo",
        "headsUp" to "Bloqueia banners de notificação durante o jogo",
        "warning" to "Parâmetros incorretos do SurfaceFlinger podem causar cintilação ou congelamento temporário. Continue apenas se compreender o risco."
    ),
    "ru" to mapOf(
        "overlaySettings" to "Откройте Настройки > Специальный доступ > Поверх других окон и разрешите LIGHT Vanguard.",
        "overlayGrant" to "Сначала разрешите отображение поверх других приложений.",
        "banner" to "GAME ENGINE • Руководство и безопасность",
        "guide" to "Поддержка масштаба, Game Mode и DexOpt зависит от игры и ROM; проверяйте Logs при ошибках. SurfaceFlinger меняет композицию экрана и требует двойного подтверждения.",
        "target" to "Игра и отдельный профиль",
        "targetHint" to "Сохраняйте отдельные настройки для каждой игры",
        "package" to "Пакет игры",
        "close" to "Закрыть список игр",
        "choose" to "Выбрать установленное приложение",
        "search" to "Поиск приложения или пакета...",
        "select" to "ВЫБРАТЬ",
        "intervention" to "Масштаб рендеринга и игровой режим",
        "scale" to "Масштаб разрешения рендеринга",
        "gameMode" to "Профиль игрового режима",
        "apply" to "Применить к выбранной игре",
        "compile" to "Предварительная компиляция кода игры для ускорения запуска",
        "compileButton" to "Запустить компиляцию DexOpt (%s)",
        "surface" to "Высокий риск • Настройка композиции и задержки ввода",
        "tune" to "Настроить композитор",
        "reset" to "Сбросить композитор",
        "overlayTitle" to "Игровые оверлеи и блокировка уведомлений",
        "overlayHint" to "Прицел, HUD FPS/температуры, чёрный экран и режим «Не беспокоить»",
        "crosshair" to "Плавающий прицел по центру с пропуском касаний",
        "hud" to "Плавающий монитор FPS и температуры батареи",
        "black" to "Чёрный AMOLED-экран во время простоя без закрытия игры",
        "headsUp" to "Блокировать всплывающие уведомления во время игры",
        "warning" to "Неверные параметры SurfaceFlinger могут вызвать мерцание или временное зависание экрана. Продолжайте, только если понимаете риск."
    ),
    "fil" to mapOf(
        "overlaySettings" to "Buksan ang Settings > Special app access > Display over other apps at payagan ang LIGHT Vanguard.",
        "overlayGrant" to "Ibigay muna ang pahintulot na Display over other apps.",
        "banner" to "GAME ENGINE • Gabay at Kaligtasan",
        "guide" to "Nag-iiba ang suporta sa resolution scaling, Game Mode, at DexOpt depende sa laro at ROM; tingnan ang Logs kung tinanggihan ang command. Nangangailangan ng dobleng kumpirmasyon ang SurfaceFlinger.",
        "target" to "Target na Laro at Per-Game Profile",
        "targetHint" to "Mag-save ng hiwalay na setting para sa bawat laro",
        "package" to "Pangalan ng Package ng Laro",
        "close" to "Isara ang Listahan ng Laro",
        "choose" to "Pumili mula sa Naka-install na App",
        "search" to "Maghanap ng app o package...",
        "select" to "PILIIN",
        "intervention" to "Resolution Downscale at Game Mode",
        "scale" to "Render Resolution Scale",
        "gameMode" to "Game Mode Profile",
        "apply" to "Ilapat sa Target na Laro",
        "compile" to "I-precompile ang bytecode ng laro para mas mabilis tumakbo",
        "compileButton" to "Patakbuhin ang DexOpt Compile (%s)",
        "surface" to "High-Risk Zone • I-tune ang display composition at input latency",
        "tune" to "I-tune ang Compositor",
        "reset" to "I-reset ang Compositor",
        "overlayTitle" to "Mga In-Game Overlay at Blocker",
        "overlayHint" to "Crosshair, FPS/thermal HUD, AFK black screen, at DND",
        "crosshair" to "Lumulutang na crosshair sa gitna nang hindi humaharang sa touch",
        "hud" to "Lumulutang na monitor ng FPS at temperatura ng baterya",
        "black" to "Purong itim na AMOLED overlay kapag AFK nang hindi sinasara ang laro",
        "headsUp" to "Harangan ang mga lumulutang na notification habang naglalaro",
        "warning" to "Ang maling setting ng SurfaceFlinger ay maaaring magdulot ng pagkurap o panandaliang pag-freeze ng screen. Magpatuloy lang kung naiintindihan ang panganib."
    ),
    "vi" to mapOf(
        "overlaySettings" to "Mở Cài đặt > Quyền truy cập đặc biệt > Hiển thị trên ứng dụng khác và cho phép LIGHT Vanguard.",
        "overlayGrant" to "Hãy cấp quyền Hiển thị trên ứng dụng khác trước.",
        "banner" to "GAME ENGINE • Hướng dẫn & An toàn",
        "guide" to "Hỗ trợ giảm độ phân giải, Game Mode và DexOpt tùy thuộc vào game và ROM; hãy xem Logs nếu lệnh bị từ chối. SurfaceFlinger cần xác nhận hai lần vì tác động tới bộ tổng hợp màn hình.",
        "target" to "Game mục tiêu & Hồ sơ riêng",
        "targetHint" to "Lưu cài đặt riêng cho từng gói trò chơi",
        "package" to "Tên gói trò chơi",
        "close" to "Đóng danh sách game",
        "choose" to "Chọn từ ứng dụng đã cài",
        "search" to "Tìm tên ứng dụng hoặc gói...",
        "select" to "CHỌN",
        "intervention" to "Giảm độ phân giải & Game Mode",
        "scale" to "Tỷ lệ độ phân giải kết xuất",
        "gameMode" to "Cấu hình Game Mode",
        "apply" to "Áp dụng cho game mục tiêu",
        "compile" to "Biên dịch trước mã game giúp tải nhanh và ổn định hơn",
        "compileButton" to "Chạy biên dịch DexOpt (%s)",
        "surface" to "Vùng rủi ro cao • Tinh chỉnh hiển thị và độ trễ chạm",
        "tune" to "Tinh chỉnh Compositor",
        "reset" to "Đặt lại Compositor",
        "overlayTitle" to "Lớp phủ trong game & Chặn thông báo",
        "overlayHint" to "Tâm ngắm, HUD FPS/nhiệt độ, màn hình đen AFK và DND",
        "crosshair" to "Tâm ngắm nổi ở giữa màn hình (xuyên chạm)",
        "hud" to "Theo dõi FPS và nhiệt độ pin trực tiếp dạng nổi",
        "black" to "Phủ màn hình đen AMOLED khi treo máy mà không tắt game",
        "headsUp" to "Chặn thông báo nổi làm phiền khi đang chơi",
        "warning" to "Thiết lập sai SurfaceFlinger có thể gây nhấp nháy hoặc đứng màn hình tạm thời. Chỉ tiếp tục khi bạn hiểu rõ rủi ro."
    ),
    "en" to mapOf(
        "overlaySettings" to "Open Settings > Special app access > Display over other apps and allow LIGHT Vanguard.",
        "overlayGrant" to "Grant the Display over other apps permission first.",
        "banner" to "GAME ENGINE • Guide & Safety",
        "guide" to "Support for resolution scaling, Game Mode, and DexOpt varies by game and ROM; check Logs when a command is rejected. SurfaceFlinger requires double confirmation because it changes display composition.",
        "target" to "Target Game & Per-Game Profile",
        "targetHint" to "Save separate settings for each game package",
        "package" to "Game Package Name",
        "close" to "Close Game List",
        "choose" to "Pick Installed App",
        "search" to "Search app or package...",
        "select" to "SELECT",
        "intervention" to "Resolution Downscale & Game Mode",
        "scale" to "Render Resolution Scale",
        "gameMode" to "Game Mode Profile",
        "apply" to "Apply to Target Game",
        "compile" to "Ahead-of-time compile game bytecode for faster execution",
        "compileButton" to "Run DexOpt Compile (%s)",
        "surface" to "High-Risk Zone • Tune display composition and input latency",
        "tune" to "Tune Compositor",
        "reset" to "Reset Compositor",
        "overlayTitle" to "In-Game Overlays & Blocker",
        "overlayHint" to "Crosshair, FPS/thermal HUD, AFK black screen, and DND",
        "crosshair" to "Floating custom reticle with pass-through touch",
        "hud" to "Floating real-time FPS and battery temperature monitor",
        "black" to "Pure black AMOLED overlay while idle without closing the game",
        "headsUp" to "Suppress floating notification banners during gameplay",
        "warning" to "Incorrect SurfaceFlinger settings may cause display flicker or a temporary freeze. Continue only if you understand the risk."
    ),
    "id" to mapOf(
        "overlaySettings" to "Buka Setelan > Akses khusus > Tampilkan di atas aplikasi, lalu izinkan LIGHT Vanguard.",
        "overlayGrant" to "Izinkan Overlay ('Display over other apps') dulu.",
        "banner" to "GAME ENGINE • Panduan & Keamanan",
        "guide" to "Dukungan Downscale, Game Mode, dan DexOpt berbeda-beda tergantung game dan ROM; periksa Logs jika perintah ditolak. SurfaceFlinger Tuner memerlukan konfirmasi ganda karena memodifikasi compositor layar.",
        "target" to "Target Game & Profil Per-Game",
        "targetHint" to "Simpan setelan khusus untuk tiap paket game",
        "package" to "Package Name Game",
        "close" to "Tutup Daftar Game",
        "choose" to "Pilih dari Aplikasi",
        "search" to "Cari nama atau package...",
        "select" to "PILIH",
        "intervention" to "Downscale & Game Mode Intervention",
        "scale" to "Rasio Render Resolusi",
        "gameMode" to "Profil Game Intervention",
        "apply" to "Terapkan ke Game Target",
        "compile" to "Kompilasi kode game agar loading & frame pacing lebih mulus",
        "compileButton" to "Jalankan Kompilasi DexOpt (%s)",
        "surface" to "Zona Bahaya • Atur compositor & kurangi input latency",
        "tune" to "Tune Compositor",
        "reset" to "Reset Compositor",
        "overlayTitle" to "In-Game Overlay & Blocker",
        "overlayHint" to "Crosshair, FPS/Thermal HUD, Black Screen AFK, & DND",
        "crosshair" to "Titik bidik melayang di tengah layar (anti-sentuh)",
        "hud" to "Monitor FPS & suhu melayang di pojok layar",
        "black" to "Layar hitam pekat saat AFK tanpa menutup game",
        "headsUp" to "Blokir banner notifikasi melayang saat bermain",
        "warning" to "Kesalahan pengaturan SurfaceFlinger dapat menyebabkan layar berkedip atau freeze sementara. Pastikan Anda memahami risikonya sebelum melanjutkan."
    )
)

private val GAME_EXTRA = mapOf(
    "ja" to mapOf(
        "targetNotify" to "対象: %s", "applied" to "ゲーム設定を適用しました: %s (%s / %s)",
        "scaleOnly" to "%s の解像度設定コマンドは成功しましたが、Game Mode は拒否されました。Logs を確認してください。",
        "modeOnly" to "%s の Game Mode は適用されましたが、解像度設定に失敗しました。Logs を確認してください。",
        "applyFailed" to "%s の解像度設定と Game Mode の両方に失敗しました。Logs を確認してください。",
        "compileDone" to "DexOpt %s を実行しました。", "compileFailed" to "DexOpt %s に失敗しました。Shizuku と Logs を確認してください。",
        "tuned" to "SurfaceFlinger の低遅延設定を適用しました。", "surfaceReset" to "SurfaceFlinger を既定値に戻しました。",
        "surfaceFailed" to "SurfaceFlinger コマンドに失敗しました。Shizuku と Logs を確認してください。",
        "crosshairOn" to "照準オーバーレイ ON", "crosshairOff" to "照準オーバーレイ OFF",
        "hudOn" to "フローティング HUD ON", "hudOff" to "フローティング HUD OFF",
        "blackOn" to "AMOLED AFK 画面 ON（2回タップで解除）", "blackOff" to "AMOLED AFK 画面 OFF",
        "headsUpOn" to "ヘッドアップ通知をブロックしました", "headsUpOff" to "ヘッドアップ通知を復元しました",
        "compilerTitle" to "ART コンパイラー / DexOpt 高速化", "surfaceTitle" to "SurfaceFlinger とフレーム調整",
        "crosshairTitle" to "照準オーバーレイ", "hudTitle" to "リアルタイム FPS・RAM・温度 HUD",
        "blackTitle" to "AMOLED 画面消灯（自動）", "headsTitle" to "通知と着信のブロック",
        "offset" to "位置 X: %s px • Y: %s px", "gameCommand" to "ゲーム設定コマンド（Android 12 以降）",
        "standard" to "標準", "performance" to "パフォーマンス", "battery" to "バッテリー",
        "speedProfile" to "速度プロファイル（高速）", "speed" to "速度（推奨）", "everything" to "すべて（最大）"
    ),
    "zh" to mapOf(
        "targetNotify" to "目标：%s", "applied" to "已应用游戏设置：%s（%s / %s）",
        "scaleOnly" to "%s 的分辨率设置命令已成功，但 Game Mode 被拒绝。请查看 Logs。",
        "modeOnly" to "%s 的 Game Mode 已应用，但分辨率设置失败。请查看 Logs。",
        "applyFailed" to "%s 的分辨率设置和 Game Mode 均失败。请查看 Logs。",
        "compileDone" to "已运行 DexOpt %s。", "compileFailed" to "DexOpt %s 失败。请检查 Shizuku 权限和日志。",
        "tuned" to "已应用 SurfaceFlinger 低延迟设置。", "surfaceReset" to "SurfaceFlinger 已恢复默认值。",
        "surfaceFailed" to "SurfaceFlinger 命令失败。请检查 Shizuku 权限和日志。",
        "crosshairOn" to "准星悬浮窗已开启", "crosshairOff" to "准星悬浮窗已关闭",
        "hudOn" to "悬浮 HUD 已开启", "hudOff" to "悬浮 HUD 已关闭",
        "blackOn" to "AMOLED 挂机黑屏已开启（双击屏幕关闭）", "blackOff" to "AMOLED 挂机黑屏已关闭",
        "headsUpOn" to "已屏蔽悬浮通知", "headsUpOff" to "已恢复悬浮通知",
        "compilerTitle" to "ART 编译器 / DexOpt 加速", "surfaceTitle" to "SurfaceFlinger 与帧节奏调节",
        "crosshairTitle" to "准星悬浮窗", "hudTitle" to "实时 FPS、RAM 与温度 HUD",
        "blackTitle" to "AMOLED 自动黑屏", "headsTitle" to "通知与来电拦截",
        "offset" to "位置 X：%s px • Y：%s px", "gameCommand" to "游戏设置命令（Android 12+）",
        "standard" to "标准", "performance" to "性能", "battery" to "电池",
        "speedProfile" to "速度配置（快速）", "speed" to "速度（推荐）", "everything" to "全部（最高）"
    ),
    "es" to mapOf(
        "targetNotify" to "Objetivo: %s", "applied" to "Ajustes aplicados al juego: %s (%s / %s)",
        "scaleOnly" to "El comando de resolución de %s funcionó, pero Game Mode fue rechazado. Revisa Logs.",
        "modeOnly" to "Game Mode se aplicó a %s, pero falló el ajuste de resolución. Revisa Logs.",
        "applyFailed" to "Fallaron tanto el ajuste de resolución como Game Mode para %s. Revisa Logs.",
        "compileDone" to "DexOpt %s ejecutado.", "compileFailed" to "Falló DexOpt %s. Comprueba Shizuku y Logs.",
        "tuned" to "Ajuste de baja latencia de SurfaceFlinger aplicado.", "surfaceReset" to "SurfaceFlinger restaurado a los valores predeterminados.",
        "surfaceFailed" to "Fallaron los comandos de SurfaceFlinger. Comprueba Shizuku y Logs.",
        "crosshairOn" to "Mira flotante activada", "crosshairOff" to "Mira flotante desactivada",
        "hudOn" to "HUD flotante activado", "hudOff" to "HUD flotante desactivado",
        "blackOn" to "Pantalla AFK AMOLED activa (toca 2 veces para salir)", "blackOff" to "Pantalla AFK AMOLED desactivada",
        "headsUpOn" to "Avisos emergentes bloqueados", "headsUpOff" to "Avisos emergentes restaurados",
        "compilerTitle" to "Compilador ART / acelerador DexOpt", "surfaceTitle" to "SurfaceFlinger y ritmo de fotogramas",
        "crosshairTitle" to "Superposición de mira", "hudTitle" to "HUD de FPS, RAM y temperatura en tiempo real",
        "blackTitle" to "Pantalla AMOLED negra automática", "headsTitle" to "Bloqueador de avisos y llamadas",
        "offset" to "Desplazamiento X: %s px • Y: %s px", "gameCommand" to "Comandos de juego (Android 12+)",
        "standard" to "Estándar", "performance" to "Rendimiento", "battery" to "Batería",
        "speedProfile" to "Perfil de velocidad (rápido)", "speed" to "Velocidad (recomendado)", "everything" to "Todo (máximo)"
    ),
    "pt" to mapOf(
        "targetNotify" to "Alvo: %s", "applied" to "Configurações aplicadas ao jogo: %s (%s / %s)",
        "scaleOnly" to "O comando de resolução de %s funcionou, mas o Game Mode foi rejeitado. Confira Logs.",
        "modeOnly" to "O Game Mode foi aplicado a %s, mas a configuração de resolução falhou. Confira Logs.",
        "applyFailed" to "Falharam a configuração de resolução e o Game Mode para %s. Confira Logs.",
        "compileDone" to "DexOpt %s executado.", "compileFailed" to "Falha no DexOpt %s. Verifique Shizuku e Logs.",
        "tuned" to "Ajuste de baixa latência do SurfaceFlinger aplicado.", "surfaceReset" to "SurfaceFlinger restaurado ao padrão.",
        "surfaceFailed" to "Falha nos comandos do SurfaceFlinger. Verifique Shizuku e Logs.",
        "crosshairOn" to "Mira flutuante ativada", "crosshairOff" to "Mira flutuante desativada",
        "hudOn" to "HUD flutuante ativado", "hudOff" to "HUD flutuante desativado",
        "blackOn" to "Tela AMOLED AFK ativa (toque 2x para sair)", "blackOff" to "Tela AMOLED AFK desativada",
        "headsUpOn" to "Notificações flutuantes bloqueadas", "headsUpOff" to "Notificações flutuantes restauradas",
        "compilerTitle" to "Compilador ART / acelerador DexOpt", "surfaceTitle" to "SurfaceFlinger e ritmo de quadros",
        "crosshairTitle" to "Sobreposição de mira", "hudTitle" to "HUD de FPS, RAM e temperatura em tempo real",
        "blackTitle" to "Tela AMOLED preta automática", "headsTitle" to "Bloqueador de avisos e chamadas",
        "offset" to "Deslocamento X: %s px • Y: %s px", "gameCommand" to "Comandos de jogo (Android 12+)",
        "standard" to "Padrão", "performance" to "Desempenho", "battery" to "Bateria",
        "speedProfile" to "Perfil de velocidade (rápido)", "speed" to "Velocidade (recomendado)", "everything" to "Tudo (máximo)"
    ),
    "ru" to mapOf(
        "targetNotify" to "Цель: %s", "applied" to "Настройки игры применены: %s (%s / %s)",
        "scaleOnly" to "Команда настройки разрешения для %s выполнена, но Game Mode отклонён. Проверьте Logs.",
        "modeOnly" to "Game Mode для %s применён, но настройка разрешения не удалась. Проверьте Logs.",
        "applyFailed" to "Не удалось применить настройки разрешения и Game Mode для %s. Проверьте Logs.",
        "compileDone" to "DexOpt %s выполнен.", "compileFailed" to "Сбой DexOpt %s. Проверьте Shizuku и Logs.",
        "tuned" to "Применена настройка низкой задержки SurfaceFlinger.", "surfaceReset" to "SurfaceFlinger восстановлен по умолчанию.",
        "surfaceFailed" to "Команды SurfaceFlinger не выполнены. Проверьте Shizuku и Logs.",
        "crosshairOn" to "Оверлей прицела включён", "crosshairOff" to "Оверлей прицела выключен",
        "hudOn" to "Плавающий HUD включён", "hudOff" to "Плавающий HUD выключен",
        "blackOn" to "Чёрный AMOLED-экран AFK включён (двойное касание для выхода)", "blackOff" to "Чёрный AMOLED-экран AFK выключен",
        "headsUpOn" to "Всплывающие уведомления заблокированы", "headsUpOff" to "Всплывающие уведомления восстановлены",
        "compilerTitle" to "Компилятор ART / ускорение DexOpt", "surfaceTitle" to "SurfaceFlinger и настройка кадров",
        "crosshairTitle" to "Оверлей прицела", "hudTitle" to "HUD FPS, RAM и температуры в реальном времени",
        "blackTitle" to "Автоматический чёрный AMOLED-экран", "headsTitle" to "Блокировка уведомлений и вызовов",
        "offset" to "Смещение X: %s px • Y: %s px", "gameCommand" to "Настройка игры (Android 12+)",
        "standard" to "Стандарт", "performance" to "Производительность", "battery" to "Батарея",
        "speedProfile" to "Профиль скорости (быстро)", "speed" to "Скорость (рекомендуется)", "everything" to "Всё (максимум)"
    ),
    "fil" to mapOf(
        "targetNotify" to "Target: %s", "applied" to "Nailapat ang mga setting ng laro: %s (%s / %s)",
        "scaleOnly" to "Gumana ang resolution command para sa %s, pero tinanggihan ang Game Mode. Tingnan ang Logs.",
        "modeOnly" to "Nailapat ang Game Mode sa %s, pero nabigo ang resolution command. Tingnan ang Logs.",
        "applyFailed" to "Parehong nabigo ang resolution at Game Mode para sa %s. Tingnan ang Logs.",
        "compileDone" to "Pinatakbo ang DexOpt %s.", "compileFailed" to "Nabigo ang DexOpt %s. Tingnan ang Shizuku at Logs.",
        "tuned" to "Nailapat ang low-latency tuning ng SurfaceFlinger.", "surfaceReset" to "Naibalik sa default ang SurfaceFlinger.",
        "surfaceFailed" to "Nabigo ang mga command ng SurfaceFlinger. Tingnan ang Shizuku at Logs.",
        "crosshairOn" to "Naka-ON ang Crosshair Overlay", "crosshairOff" to "Naka-OFF ang Crosshair Overlay",
        "hudOn" to "Naka-ON ang Floating HUD", "hudOff" to "Naka-OFF ang Floating HUD",
        "blackOn" to "Aktibo ang AMOLED AFK Screen (i-double tap para lumabas)", "blackOff" to "Pinatay ang AMOLED AFK Screen",
        "headsUpOn" to "Hinarangan ang Heads-Up Notif", "headsUpOff" to "Ibinalik ang Heads-Up Notif",
        "compilerTitle" to "ART Compiler / DexOpt Booster", "surfaceTitle" to "SurfaceFlinger at Frame Pacing Tuner",
        "crosshairTitle" to "Crosshair at Aim Assist Overlay", "hudTitle" to "Real-Time FPS, RAM at Thermal HUD",
        "blackTitle" to "Black Screen Auto-Farming (AMOLED)", "headsTitle" to "Heads-Up Notification at Call Blocker",
        "offset" to "Offset X: %s px • Y: %s px", "gameCommand" to "Mga command ng laro (Android 12+)",
        "standard" to "Standard", "performance" to "Performance", "battery" to "Baterya",
        "speedProfile" to "Speed-Profile (Mabilis)", "speed" to "Speed (Inirerekomenda)", "everything" to "Everything (Max)"
    ),
    "vi" to mapOf(
        "targetNotify" to "Mục tiêu: %s", "applied" to "Đã áp dụng cài đặt game: %s (%s / %s)",
        "scaleOnly" to "Lệnh giảm độ phân giải cho %s thành công, nhưng Game Mode bị từ chối. Hãy xem Logs.",
        "modeOnly" to "Đã áp dụng Game Mode cho %s, nhưng lệnh độ phân giải thất bại. Hãy xem Logs.",
        "applyFailed" to "Cả lệnh độ phân giải và Game Mode cho %s đều thất bại. Hãy xem Logs.",
        "compileDone" to "Đã chạy DexOpt %s.", "compileFailed" to "DexOpt %s thất bại. Hãy kiểm tra Shizuku và Logs.",
        "tuned" to "Đã áp dụng tinh chỉnh độ trễ thấp SurfaceFlinger.", "surfaceReset" to "Đã đặt lại SurfaceFlinger về mặc định.",
        "surfaceFailed" to "Lệnh SurfaceFlinger thất bại. Hãy kiểm tra Shizuku và Logs.",
        "crosshairOn" to "Tâm ngắm nổi ĐANG BẬT", "crosshairOff" to "Tâm ngắm nổi ĐÃ TẮT",
        "hudOn" to "HUD nổi ĐANG BẬT", "hudOff" to "HUD nổi ĐÃ TẮT",
        "blackOn" to "Màn hình đen AMOLED ĐANG BẬT (chạm 2 lần để tắt)", "blackOff" to "Đã tắt màn hình đen AMOLED",
        "headsUpOn" to "Đã chặn thông báo nổi", "headsUpOff" to "Đã khôi phục thông báo nổi",
        "compilerTitle" to "Trình biên dịch ART / Tăng tốc DexOpt", "surfaceTitle" to "Tinh chỉnh SurfaceFlinger & Nhịp khung hình",
        "crosshairTitle" to "Lớp phủ tâm ngắm & hỗ trợ ngắm", "hudTitle" to "HUD FPS, RAM & Nhiệt độ thời gian thực",
        "blackTitle" to "Màn hình đen treo máy (AMOLED)", "headsTitle" to "Chặn thông báo nổi & cuộc gọi",
        "offset" to "Lệch X: %s px • Y: %s px", "gameCommand" to "Lệnh thiết lập trò chơi (Android 12+)",
        "standard" to "Tiêu chuẩn", "performance" to "Hiệu năng", "battery" to "Pin",
        "speedProfile" to "Speed-Profile (Nhanh)", "speed" to "Speed (Khuyên dùng)", "everything" to "Everything (Tối đa)"
    ),
    "en" to mapOf(
        "targetNotify" to "Target: %s", "applied" to "Game settings applied: %s (%s / %s)",
        "scaleOnly" to "The resolution command succeeded for %s, but Game Mode was rejected. Check Logs.",
        "modeOnly" to "Game Mode was applied to %s, but the resolution command failed. Check Logs.",
        "applyFailed" to "Both resolution and Game Mode commands failed for %s. Check Logs.",
        "compileDone" to "DexOpt %s executed.", "compileFailed" to "DexOpt %s failed. Check Shizuku access and Logs.",
        "tuned" to "SurfaceFlinger low-latency tuning applied.", "surfaceReset" to "SurfaceFlinger restored to defaults.",
        "surfaceFailed" to "SurfaceFlinger commands failed. Check Shizuku access and Logs.",
        "crosshairOn" to "Crosshair Overlay ON", "crosshairOff" to "Crosshair Overlay OFF",
        "hudOn" to "Floating HUD ON", "hudOff" to "Floating HUD OFF",
        "blackOn" to "AMOLED AFK Screen active (double-tap screen to close)", "blackOff" to "AMOLED AFK Screen disabled",
        "headsUpOn" to "Heads-Up notifications blocked", "headsUpOff" to "Heads-Up notifications restored",
        "compilerTitle" to "ART Compiler / DexOpt Booster", "surfaceTitle" to "SurfaceFlinger & Frame Pacing Tuner",
        "crosshairTitle" to "Crosshair & Aim Assist Overlay", "hudTitle" to "Real-Time FPS, RAM & Thermal HUD",
        "blackTitle" to "Black Screen Auto-Farming (AMOLED)", "headsTitle" to "Heads-Up Notification & Call Blocker",
        "offset" to "Offset X: %s px • Y: %s px", "gameCommand" to "Game command settings (Android 12+)",
        "standard" to "Standard", "performance" to "Performance", "battery" to "Battery",
        "speedProfile" to "Speed-Profile (Fast)", "speed" to "Speed (Recommended)", "everything" to "Everything (Max)"
    ),
    "id" to mapOf(
        "targetNotify" to "Target: %s", "applied" to "Game Engine diterapkan -> %s (%s / %s)",
        "scaleOnly" to "Perintah resolusi %s berhasil, tetapi Game Mode ditolak. Periksa tab Logs.",
        "modeOnly" to "Game Mode %s berhasil diterapkan, tetapi perintah resolusi gagal. Periksa tab Logs.",
        "applyFailed" to "Perintah resolusi dan Game Mode untuk %s sama-sama gagal. Periksa tab Logs.",
        "compileDone" to "DexOpt %s dijalankan.", "compileFailed" to "DexOpt %s gagal. Periksa izin Shizuku dan tab Logs.",
        "tuned" to "SurfaceFlinger Low-Latency Tune aktif.", "surfaceReset" to "SurfaceFlinger dikembalikan ke default.",
        "surfaceFailed" to "Perintah SurfaceFlinger gagal. Periksa izin Shizuku dan tab Logs.",
        "crosshairOn" to "Crosshair Overlay AKTIF", "crosshairOff" to "Crosshair Overlay MATI",
        "hudOn" to "Floating HUD AKTIF", "hudOff" to "Floating HUD MATI",
        "blackOn" to "Layar AFK AMOLED aktif (ketuk 2x layar untuk buka)", "blackOff" to "Layar AFK AMOLED dimatikan",
        "headsUpOn" to "Notifikasi Heads-Up diblokir", "headsUpOff" to "Notifikasi Heads-Up dipulihkan",
        "compilerTitle" to "ART Compiler / DexOpt Booster", "surfaceTitle" to "SurfaceFlinger & Frame Pacing Tuner",
        "crosshairTitle" to "Crosshair & Aim Assist Overlay", "hudTitle" to "Real-Time FPS, RAM & Thermal HUD",
        "blackTitle" to "Black Screen Auto-Farming (AMOLED)", "headsTitle" to "Heads-Up Notification & Call Blocker",
        "offset" to "Offset X: %s px • Y: %s px", "gameCommand" to "cmd game downscale & mode (Android 12+)",
        "standard" to "Standard", "performance" to "Performance", "battery" to "Battery",
        "speedProfile" to "Speed-Profile (Fast)", "speed" to "Speed (Recommended)", "everything" to "Everything (Max)"
    )
)

private fun gameText(langCode: String, key: String, vararg args: Any): String {
    val template = GAME_COPY[langCode]?.get(key) ?: GAME_EXTRA[langCode]?.getValue(key)
        ?: GAME_COPY.getValue("en")[key] ?: GAME_EXTRA.getValue("en").getValue(key)
    return args.fold(template) { text, arg -> text.replaceFirst("%s", arg.toString()) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameEngineScreen(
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
    val userAppsList = remember(context) {
    runCatching {
        val pm = context.packageManager
        pm.getInstalledApplications(0)
            .filter { (it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0 }
            .map { (pm.getApplicationLabel(it)?.toString() ?: it.packageName) to it.packageName }
            .sortedBy { it.first.lowercase() }
    }.getOrDefault(emptyList())
}
    
    var targetPkg by remember {
        mutableStateOf(prefs.getString("vg_target_game_pkg", DEFAULT_GAME_PACKAGE) ?: DEFAULT_GAME_PACKAGE)
    }
    var showAppPicker by remember { mutableStateOf(false) }
    var appFilter by remember { mutableStateOf("") }

    // Parameter Per-Game
    var downscaleRatio by remember {
        mutableFloatStateOf(prefs.getFloat("vg_game_scale_$targetPkg", 1.0f))
    }
    var gameMode by remember {
        mutableStateOf(prefs.getString("vg_game_mode_$targetPkg", "performance") ?: "performance")
    }
    var dexoptMode by remember { mutableStateOf("speed") }

    // Status Read Confirmation Audit (Gaya VOID)
    var auditBadge by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    // Overlay & Blocker States (tersimpan di SharedPreferences agar dibaca Overlay Service)
    var crosshairEnabled by remember {
        mutableStateOf(prefs.getBoolean("vg_ov_crosshair", false))
    }
    var crosshairShape by remember {
        mutableStateOf(prefs.getString("vg_ov_crosshair_shape", "CROSS") ?: "CROSS")
    }
    var crosshairSize by remember {
        mutableFloatStateOf(prefs.getFloat("vg_ov_crosshair_size", 22f))
    }
    var crosshairOffsetX by remember {
        mutableIntStateOf(prefs.getInt("vg_ov_crosshair_x", 0))
    }
    var crosshairOffsetY by remember {
        mutableIntStateOf(prefs.getInt("vg_ov_crosshair_y", 0))
    }

    var hudEnabled by remember {
        mutableStateOf(prefs.getBoolean("vg_ov_hud", false))
    }
    var blackScreenEnabled by remember {
        mutableStateOf(prefs.getBoolean("vg_ov_blackscreen", false))
    }
    var headsUpBlocked by remember {
        mutableStateOf(prefs.getBoolean("vg_game_block_headsup", false))
    }

    // Dialog Konfirmasi Bahaya untuk SurfaceFlinger
    var pendingHighRiskAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    fun ensureOverlayPermission(): Boolean {
        if (Settings.canDrawOverlays(context)) return true
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            onNotify(gameText(effLang, "overlaySettings"))
            return false
        }
        onNotify(gameText(effLang, "overlayGrant"))
        return false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Lapisan 2 Keamanan: Banner Panduan Tab
        TabSafetyBanner(
            title = gameText(effLang, "banner"),
            guideText = gameText(effLang, "guide")
        )

        // 1. TARGET GAME SELECTOR & PER-GAME PROFILE
        EngineSectionCard(
            icon = Icons.Rounded.PlayArrow,
            title = gameText(effLang, "target"),
            subtitle = gameText(effLang, "targetHint")
        ) {
            OutlinedTextField(
                value = targetPkg,
                onValueChange = { pkg ->
                    targetPkg = pkg
                    prefs.edit().putString("vg_target_game_pkg", pkg).apply()
                    downscaleRatio = prefs.getFloat("vg_game_scale_$pkg", 1.0f)
                    gameMode = prefs.getString("vg_game_mode_$pkg", "performance") ?: "performance"
                },
                singleLine = true,
                label = {
                    Text(
                        text = gameText(effLang, "package"),
                        fontSize = 11.sp
                    )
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAppPicker = !showAppPicker },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent.copy(alpha = 0.16f),
                        contentColor = colors.accent
                    )
                ) {
                    Text(
                        text = if (showAppPicker) {
                            gameText(effLang, "close")
                        } else {
                            "${gameText(effLang, "choose")} (${userAppsList.size})"
                        },
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
}
if (showAppPicker) {
OutlinedTextField(
value = appFilter,
onValueChange = { appFilter = it },
singleLine = true,
placeholder = {
Text(
text = gameText(effLang, "search"),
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
val filtered = remember(userAppsList, appFilter) {
    val q = appFilter.trim().lowercase()
    userAppsList.filter { (label, pkg) ->
        q.isEmpty() || label.lowercase().contains(q) || pkg.lowercase().contains(q)
    }.take(8)
}

Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    filtered.forEach { (label, pkg) ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .clickable {
                    targetPkg = pkg
                    prefs.edit().putString("vg_target_game_pkg", pkg).apply()
                    downscaleRatio = prefs.getFloat("vg_game_scale_$pkg", 1.0f)
                    gameMode = prefs.getString("vg_game_mode_$pkg", "performance") ?: "performance"
                    showAppPicker = false
                    onNotify(gameText(effLang, "targetNotify", label))
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = pkg, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(text = gameText(effLang, "select"), color = colors.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }
    }
    }
}
// 2. GAME DOWNSCALE (0.50x - 1.00x) & GAME MODE INTERVENTION
EngineSectionCard(
icon = Icons.Rounded.Settings,
title = gameText(effLang, "intervention"),
subtitle = gameText(effLang, "gameCommand")
) {
val formattedScale = String.format(Locale.US, "%.2f", downscaleRatio)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = gameText(effLang, "scale"),
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Text(
text = "${formattedScale}x",
color = colors.accent,
fontSize = 13.sp,
fontWeight = FontWeight.ExtraBold
)
}
Slider(
value = downscaleRatio,
onValueChange = { raw ->
downscaleRatio = ((raw * 20f).roundToInt() / 20f).coerceIn(0.50f, 1.00f)
},
valueRange = 0.50f..1.00f,
colors = SliderDefaults.colors(
thumbColor = colors.accent,
activeTrackColor = colors.accent,
inactiveTrackColor = Color.White.copy(alpha = 0.14f)
)
)
// Preset cepat downscale
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf(0.50f, 0.70f, 0.85f, 1.00f).forEach { preset ->
val label = String.format(Locale.US, "%.2fx", preset)
val selected = kotlin.math.abs(downscaleRatio - preset) < 0.01f
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (selected) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(
1.dp,
if (selected) colors.accent else colors.cardBorder,
RoundedCornerShape(10.dp)
)
.clickable { downscaleRatio = preset }
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (selected) colors.accent else colors.text,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
Spacer(Modifier.height(4.dp))
Text(
text = gameText(effLang, "gameMode"),
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
listOf(
    "standard" to gameText(effLang, "standard"),
    "performance" to gameText(effLang, "performance"),
    "battery" to gameText(effLang, "battery")
).forEach { (modeId, label) ->
val selected = gameMode == modeId
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (selected) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(
1.dp,
if (selected) colors.accent else colors.cardBorder,
RoundedCornerShape(10.dp)
)
.clickable { gameMode = modeId }
.padding(vertical = 8.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (selected) colors.accent else colors.text,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
Button(
onClick = {
val pkg = targetPkg.trim()
if (pkg.isEmpty()) return@Button
val scaleStr = String.format(Locale.US, "%.2f", downscaleRatio)
prefs.edit()
.putFloat("vg_game_scale_$pkg", downscaleRatio)
.putString("vg_game_mode_$pkg", gameMode)
.apply()
val scaleCmd = if (downscaleRatio >= 0.99f) {
"cmd game downscale disable $pkg"
} else {
"cmd game downscale $scaleStr $pkg"
}
val scaleApplied = backend.runShellCommand(scaleCmd)
val modeApplied = backend.runShellCommand("cmd game mode $gameMode $pkg")
if (scaleApplied || modeApplied) {
    val editor = prefs.edit()
    if (scaleApplied) editor.putFloat("vg_game_scale_$pkg", downscaleRatio)
    if (modeApplied) editor.putString("vg_game_mode_$pkg", gameMode)
    editor.apply()
}
val messageKey = when {
    scaleApplied && modeApplied -> "applied"
    scaleApplied -> "scaleOnly"
    modeApplied -> "modeOnly"
    else -> "applyFailed"
}
val message = if (scaleApplied && modeApplied) {
    gameText(effLang, messageKey, pkg, scaleStr, gameText(effLang, gameMode))
} else {
    gameText(effLang, messageKey, pkg)
}
auditBadge = message to (scaleApplied && modeApplied)
onNotify(message)
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = gameText(effLang, "apply"),
fontSize = 12.5.sp,
fontWeight = FontWeight.Bold
)
}
// Badge Hasil Read Confirmation Audit
auditBadge?.let { (msg, ok) ->
val badgeTint = if (ok) colors.ok else colors.warn
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(badgeTint.copy(alpha = 0.12f))
.border(1.dp, badgeTint.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
.padding(horizontal = 10.dp, vertical = 7.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Icon(
imageVector = Icons.Rounded.CheckCircle,
contentDescription = null,
tint = badgeTint,
modifier = Modifier.size(16.dp)
)
Text(
text = msg,
color = badgeTint,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
// 3. ART COMPILER / DEXOPT BOOSTER
EngineSectionCard(
icon = Icons.Rounded.Build,
title = gameText(effLang, "compilerTitle"),
subtitle = gameText(effLang, "compile")
) {
FlowRow(
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
listOf(
"speed-profile" to gameText(effLang, "speedProfile"),
"speed" to gameText(effLang, "speed"),
"everything" to gameText(effLang, "everything")
).forEach { (mode, label) ->
val selected = dexoptMode == mode
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(if (selected) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(
1.dp,
if (selected) colors.accent else colors.cardBorder,
RoundedCornerShape(10.dp)
)
.clickable { dexoptMode = mode }
.padding(horizontal = 12.dp, vertical = 8.dp)
) {
Text(
text = label,
color = if (selected) colors.accent else colors.text,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
Button(
onClick = {
val pkg = targetPkg.trim()
if (pkg.isEmpty()) return@Button
val ok = backend.runShellCommand("cmd package compile -m $dexoptMode -f $pkg")
onNotify(gameText(effLang, if (ok) "compileDone" else "compileFailed", dexoptMode))
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color(0xFF1E293B),
contentColor = colors.accent
)
) {
Text(
text = gameText(effLang, "compileButton").replace("%s", dexoptMode),
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
}
// 4. SURFACEFLINGER & VSYNC FRAME PACING (WAJIB KONFIRMASI ZONA BAHAYA)
EngineSectionCard(
icon = Icons.Rounded.Warning,
title = gameText(effLang, "surfaceTitle"),
subtitle = gameText(effLang, "surface")
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Button(
onClick = {
pendingHighRiskAction = "SurfaceFlinger Low-Latency Tune" to {
val anyOk = listOf(
    "service call SurfaceFlinger 1008 i32 1",
    "setprop debug.sf.latch_unsignaled 1",
    "setprop debug.egl.swapinterval 0"
).map(backend::runShellCommand).any { it }
onNotify(gameText(effLang, if (anyOk) "tuned" else "surfaceFailed"))
}
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.danger.copy(alpha = 0.18f),
contentColor = colors.danger
)
) {
Text(
text = gameText(effLang, "tune"),
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
Button(
onClick = {
val anyOk = listOf(
    "service call SurfaceFlinger 1008 i32 0",
    "setprop debug.sf.latch_unsignaled 0"
).map(backend::runShellCommand).any { it }
onNotify(gameText(effLang, if (anyOk) "surfaceReset" else "surfaceFailed"))
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.06f),
contentColor = colors.text
)
) {
Text(
text = gameText(effLang, "reset"),
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
// 5. IN-GAME OVERLAYS & DISTRACTION BLOCKER (POIN 7 - 10)
EngineSectionCard(
icon = Icons.Rounded.Notifications,
title = gameText(effLang, "overlayTitle"),
subtitle = gameText(effLang, "overlayHint")
) {
// 7. Crosshair & Aim Assist Overlay
ToggleFeatureRow(
title = gameText(effLang, "crosshairTitle"),
desc = gameText(effLang, "crosshair"),
checked = crosshairEnabled,
onCheckedChange = { enabled ->
if (enabled && !ensureOverlayPermission()) return@ToggleFeatureRow
crosshairEnabled = enabled
prefs.edit().putBoolean("vg_ov_crosshair", enabled).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
onNotify(gameText(effLang, if (enabled) "crosshairOn" else "crosshairOff"))
}
)
if (crosshairEnabled) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf("DOT", "CROSS", "CIRCLE").forEach { shape ->
val picked = crosshairShape == shape
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(8.dp))
.background(if (picked) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) colors.accent else colors.cardBorder, RoundedCornerShape(8.dp))
.clickable {
crosshairShape = shape
prefs.edit().putString("vg_ov_crosshair_shape", shape).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
}
.padding(vertical = 6.dp),
contentAlignment = Alignment.Center
) {
Text(shape, color = if (picked) colors.accent else colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
}
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = gameText(effLang, "offset", crosshairOffsetX, crosshairOffsetY),
color = colors.muted,
fontSize = 11.sp
)
Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
MiniStepChip("X-") {
crosshairOffsetX -= 2
prefs.edit().putInt("vg_ov_crosshair_x", crosshairOffsetX).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
}
MiniStepChip("X+") {
crosshairOffsetX += 2
prefs.edit().putInt("vg_ov_crosshair_x", crosshairOffsetX).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
}
MiniStepChip("Y-") {
crosshairOffsetY -= 2
prefs.edit().putInt("vg_ov_crosshair_y", crosshairOffsetY).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
}
MiniStepChip("Y+") {
crosshairOffsetY += 2
prefs.edit().putInt("vg_ov_crosshair_y", crosshairOffsetY).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
}
}
}
}
// 8. Real-Time FPS, CPU & Thermal HUD
ToggleFeatureRow(
title = gameText(effLang, "hudTitle"),
desc = gameText(effLang, "hud"),
checked = hudEnabled,
onCheckedChange = { enabled ->
if (enabled && !ensureOverlayPermission()) return@ToggleFeatureRow
hudEnabled = enabled
prefs.edit().putBoolean("vg_ov_hud", enabled).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
onNotify(gameText(effLang, if (enabled) "hudOn" else "hudOff"))
}
)
// 9. Black Screen Auto-Farming (AMOLED Saver)
ToggleFeatureRow(
title = gameText(effLang, "blackTitle"),
desc = gameText(effLang, "black"),
checked = blackScreenEnabled,
onCheckedChange = { enabled ->
if (enabled && !ensureOverlayPermission()) return@ToggleFeatureRow
blackScreenEnabled = enabled
prefs.edit().putBoolean("vg_ov_blackscreen", enabled).apply()
context.sendBroadcast(Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName))
onNotify(gameText(effLang, if (enabled) "blackOn" else "blackOff"))
}
)
// 10. Heads-Up Notification & Call Blocker
ToggleFeatureRow(
title = gameText(effLang, "headsTitle"),
desc = gameText(effLang, "headsUp"),
checked = headsUpBlocked,
onCheckedChange = { blocked ->
val v = if (blocked) "0" else "1"
if (backend.runShellCommand("settings put global heads_up_notifications_enabled $v")) {
    headsUpBlocked = blocked
    prefs.edit().putBoolean("vg_game_block_headsup", blocked).apply()
    onNotify(gameText(effLang, if (blocked) "headsUpOn" else "headsUpOff"))
} else {
    onNotify(gameText(effLang, "applyFailed", targetPkg.trim()))
}
}
)
}
}
// Dialog Konfirmasi Bahaya SurfaceFlinger
pendingHighRiskAction?.let { (name, action) ->
HighRiskConfirmDialog(
featureName = name,
warningDetail = gameText(effLang, "warning"),
langCode = effLang,
onConfirm = action,
onDismiss = { pendingHighRiskAction = null }
)
}
}
}
@Composable
private fun EngineSectionCard(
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
private fun ToggleFeatureRow(
title: String,
desc: String,
checked: Boolean,
onCheckedChange: (Boolean) -> Unit
) {
val colors = LocalVanguardColors.current
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(Color.White.copy(alpha = 0.03f))
.clickable { onCheckedChange(!checked) }
.padding(horizontal = 11.dp, vertical = 8.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text(
text = title,
color = colors.text,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Text(
text = desc,
color = colors.muted,
fontSize = 10.5.sp,
lineHeight = 14.sp
        )
    }
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF040812),
            checkedTrackColor = colors.accent
        )
    )
}
}
@Composable
private fun MiniStepChip(label: String, onClick: () -> Unit) {
val colors = LocalVanguardColors.current
Box(
modifier = Modifier
.clip(RoundedCornerShape(6.dp))
.background(colors.accent.copy(alpha = 0.16f))
.clickable { onClick() }
.padding(horizontal = 7.dp, vertical = 4.dp)
) {
Text(
text = label,
color = colors.accent,
fontSize = 10.sp,
fontWeight = FontWeight.Bold
)
}
}
