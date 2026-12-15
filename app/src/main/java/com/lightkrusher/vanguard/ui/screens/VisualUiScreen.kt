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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightkrusher.vanguard.data.VanguardBackend
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.ui.components.HighRiskConfirmDialog
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import kotlin.math.roundToInt

private val VISUAL_COPY = mapOf(
    "ja" to mapOf(
        "overlaySettings" to "設定 > 特別なアプリアクセス > 他のアプリの上に表示で LIGHT Vanguard を許可してください。",
        "overlayGrant" to "先に他のアプリの上に表示する権限を許可してください。",
        "banner" to "iOS & VISUAL UI • インターフェースのカスタマイズ",
        "guide" to "Dynamic Pill、iOS Control Center、AssistiveTouch、Edge Lighting は、SystemUI を変更せずオーバーレイで動作します。",
        "pillSubtitle" to "カメラ領域のインタラクティブカプセル（メディア、充電、タイマー）",
        "pillTitle" to "Dynamic Pill を有効化",
        "pillDesc" to "カプセルをタップしてメディア操作と充電情報を表示",
        "pillWidth" to "カプセル幅",
        "visualTitle" to "iOS Control Center、AssistiveTouch、StandBy",
        "visualSubtitle" to "半透明のクイックパネル、フローティングボタン、時計、画面端の光",
        "controlDesc" to "Wi-Fi、懐中電灯、明るさ、音量のフローティング操作",
        "assistDesc" to "スクリーンショット、ロック、ホーム、戻るのショートカットボタン",
        "standbyDesc" to "充電中にバッテリー表示を備えた全画面 AMOLED 時計",
        "edgeDesc" to "画面の端を囲むアニメーションネオンライト",
        "monetSubtitle" to "Material You のアクセントカラーと黒の省電力モードを適用",
        "pitchDesc" to "システムのダークモードを有効化し、重いぼかしを無効化",
        "statusTitle" to "ステータスバーと全画面表示",
        "hideBattery" to "バッテリーを非表示",
        "hideWifi" to "Wi-Fi を非表示",
        "hideAlarm" to "アラームを非表示",
        "rootReady" to "Root アクセスを検出 • 安全なフォント適用が可能",
        "rootLocked" to "ロック中: Root アクセス (UID 0) が必要",
        "fontReady" to "Root のフォント領域が準備完了。.ttf を /sdcard/Vanguard/fonts/ に配置してください。",
        "applyFont" to "フォント/絵文字を適用",
        "restoreFont" to "既定に戻す",
        "fontRestored" to "既定のフォントに戻しました。",
        "fontWarning" to "有効な .ttf ファイルのみを使用してください。文字表示に問題が起きた場合は「既定に戻す」を使用してください。",
        "pillOn" to "Dynamic Pill を有効にしました。",
        "pillOff" to "Dynamic Pill を無効にしました。",
        "statusUpdated" to "ステータスバーのアイコンを更新しました。",
        "position" to "縦位置 (Y): %sdp"
    ),
    "zh" to mapOf(
        "overlaySettings" to "前往设置 > 特殊应用权限 > 显示在其他应用上层，并允许 LIGHT Vanguard。",
        "overlayGrant" to "请先授予“显示在其他应用上层”权限。",
        "banner" to "iOS & VISUAL UI • 界面自定义",
        "guide" to "Dynamic Pill、iOS 控制中心、AssistiveTouch 和 Edge Lighting 以悬浮窗运行，不会修改 SystemUI。",
        "pillSubtitle" to "前置摄像头区域的交互胶囊（媒体、充电、计时器）",
        "pillTitle" to "启用 Dynamic Pill",
        "pillDesc" to "点击胶囊控制媒体并查看充电状态",
        "pillWidth" to "胶囊宽度",
        "visualTitle" to "iOS 控制中心、AssistiveTouch 与待机",
        "visualSubtitle" to "半透明快捷面板、悬浮球、桌面时钟和屏幕边缘灯效",
        "controlDesc" to "悬浮快捷控制（Wi-Fi、手电筒、亮度和音量）",
        "assistDesc" to "悬浮快捷球：截图、锁屏、主页和返回",
        "standbyDesc" to "全屏 AMOLED 床头钟，充电时显示电池状态",
        "edgeDesc" to "围绕屏幕边缘的动态霓虹灯效",
        "monetSubtitle" to "应用 Material You 强调色和纯黑省电模式",
        "pitchDesc" to "强制系统夜间模式并关闭高耗能窗口模糊",
        "statusTitle" to "状态栏与沉浸式全屏",
        "hideBattery" to "隐藏电池",
        "hideWifi" to "隐藏 Wi-Fi",
        "hideAlarm" to "隐藏闹钟",
        "rootReady" to "已检测到 Root 权限 • 可安全应用字体",
        "rootLocked" to "已锁定：需要 Root 权限 (UID 0)",
        "fontReady" to "Root 字体路径已就绪！将 .ttf 文件放入 /sdcard/Vanguard/fonts/",
        "applyFont" to "应用字体/表情",
        "restoreFont" to "恢复默认",
        "fontRestored" to "已恢复默认字体。",
        "fontWarning" to "仅使用有效的 .ttf 字体文件。若文字显示异常，请使用“恢复默认”。",
        "pillOn" to "Dynamic Pill 已启用。",
        "pillOff" to "Dynamic Pill 已关闭。",
        "statusUpdated" to "状态栏图标已更新。",
        "position" to "垂直位置 (Y)：%sdp"
    ),
    "es" to mapOf(
        "overlaySettings" to "Ve a Ajustes > Acceso especial > Mostrar sobre otras apps y permite LIGHT Vanguard.",
        "overlayGrant" to "Concede primero el permiso para mostrar sobre otras aplicaciones.",
        "banner" to "iOS & VISUAL UI • Personalización de interfaz",
        "guide" to "Dynamic Pill, Centro de control iOS, AssistiveTouch e iluminación de bordes funcionan como superposiciones sin modificar SystemUI.",
        "pillSubtitle" to "Cápsula interactiva junto a la cámara (multimedia, carga y temporizador)",
        "pillTitle" to "Activar Dynamic Pill",
        "pillDesc" to "Toca la cápsula para controlar multimedia y ver la carga",
        "pillWidth" to "Ancho de la cápsula",
        "visualTitle" to "Centro de control iOS, AssistiveTouch y StandBy",
        "visualSubtitle" to "Panel translúcido, bola flotante, reloj de mesa y luz de bordes",
        "controlDesc" to "Controles flotantes de Wi-Fi, linterna, brillo y volumen",
        "assistDesc" to "Acceso flotante a captura, bloqueo, inicio y atrás",
        "standbyDesc" to "Reloj AMOLED a pantalla completa con batería al cargar",
        "edgeDesc" to "Borde de neón animado alrededor de la pantalla",
        "monetSubtitle" to "Aplica un color Material You y modo oscuro completamente negro",
        "pitchDesc" to "Fuerza el modo nocturno y desactiva el desenfoque pesado",
        "statusTitle" to "Barra de estado y pantalla inmersiva",
        "hideBattery" to "Ocultar batería",
        "hideWifi" to "Ocultar Wi-Fi",
        "hideAlarm" to "Ocultar alarma",
        "rootReady" to "Acceso Root detectado • Inyección segura de fuentes disponible",
        "rootLocked" to "Bloqueado: requiere acceso Root (UID 0)",
        "fontReady" to "Ruta Root lista. Coloca archivos .ttf en /sdcard/Vanguard/fonts/",
        "applyFont" to "Aplicar fuente/emoji",
        "restoreFont" to "Restaurar predeterminada",
        "fontRestored" to "Se restauró la fuente predeterminada.",
        "fontWarning" to "Usa solo archivos .ttf válidos. Si hay problemas de texto, pulsa «Restaurar predeterminada».",
        "pillOn" to "Dynamic Pill activada.",
        "pillOff" to "Dynamic Pill desactivada.",
        "statusUpdated" to "Iconos de la barra de estado actualizados.",
        "position" to "Posición vertical (Y): %sdp"
    ),
    "pt" to mapOf(
        "overlaySettings" to "Acesse Configurações > Acesso especial > Sobrepor a outros apps e permita LIGHT Vanguard.",
        "overlayGrant" to "Conceda primeiro a permissão para sobrepor outros aplicativos.",
        "banner" to "iOS & VISUAL UI • Personalização da interface",
        "guide" to "Dynamic Pill, Central de Controle iOS, AssistiveTouch e iluminação de borda usam sobreposições sem alterar o SystemUI.",
        "pillSubtitle" to "Cápsula interativa perto da câmera (mídia, carregamento e timer)",
        "pillTitle" to "Ativar Dynamic Pill",
        "pillDesc" to "Toque na cápsula para controlar mídia e ver o carregamento",
        "pillWidth" to "Largura da cápsula",
        "visualTitle" to "Central de Controle iOS, AssistiveTouch e StandBy",
        "visualSubtitle" to "Painel translúcido, bola flutuante, relógio e luz nas bordas",
        "controlDesc" to "Controles flutuantes de Wi-Fi, lanterna, brilho e volume",
        "assistDesc" to "Atalho flutuante para captura, bloqueio, início e voltar",
        "standbyDesc" to "Relógio AMOLED em tela cheia com bateria durante a carga",
        "edgeDesc" to "Borda neon animada ao redor da tela",
        "monetSubtitle" to "Aplica cor de destaque Material You e modo escuro totalmente preto",
        "pitchDesc" to "Força o modo noturno e desativa desfoques pesados",
        "statusTitle" to "Barra de status e tela imersiva",
        "hideBattery" to "Ocultar bateria",
        "hideWifi" to "Ocultar Wi-Fi",
        "hideAlarm" to "Ocultar alarme",
        "rootReady" to "Acesso Root detectado • Injeção segura de fonte disponível",
        "rootLocked" to "Bloqueado: requer acesso Root (UID 0)",
        "fontReady" to "Caminho Root pronto. Coloque arquivos .ttf em /sdcard/Vanguard/fonts/",
        "applyFont" to "Aplicar fonte/emoji",
        "restoreFont" to "Restaurar padrão",
        "fontRestored" to "Fonte padrão restaurada.",
        "fontWarning" to "Use apenas arquivos .ttf válidos. Se houver problemas de texto, use “Restaurar padrão”.",
        "pillOn" to "Dynamic Pill ativada.",
        "pillOff" to "Dynamic Pill desativada.",
        "statusUpdated" to "Ícones da barra de status atualizados.",
        "position" to "Posição vertical (Y): %sdp"
    ),
    "ru" to mapOf(
        "overlaySettings" to "Откройте Настройки > Специальный доступ > Поверх других окон и разрешите LIGHT Vanguard.",
        "overlayGrant" to "Сначала разрешите отображение поверх других приложений.",
        "banner" to "iOS & VISUAL UI • Настройка интерфейса",
        "guide" to "Dynamic Pill, Центр управления iOS, AssistiveTouch и подсветка краёв работают как оверлеи, не изменяя SystemUI.",
        "pillSubtitle" to "Интерактивная капсула у камеры (медиа, зарядка и таймер)",
        "pillTitle" to "Включить Dynamic Pill",
        "pillDesc" to "Нажмите капсулу для управления медиа и просмотра зарядки",
        "pillWidth" to "Ширина капсулы",
        "visualTitle" to "Центр управления iOS, AssistiveTouch и StandBy",
        "visualSubtitle" to "Полупрозрачная панель, плавающая кнопка, часы и подсветка краёв",
        "controlDesc" to "Плавающие переключатели Wi-Fi, фонарика, яркости и громкости",
        "assistDesc" to "Плавающая кнопка: снимок экрана, блокировка, домой и назад",
        "standbyDesc" to "Полноэкранные AMOLED-часы с индикатором зарядки",
        "edgeDesc" to "Анимированная неоновая подсветка по краям экрана",
        "monetSubtitle" to "Применить цвет Material You и полностью чёрную тему",
        "pitchDesc" to "Включить ночной режим и отключить тяжёлое размытие окон",
        "statusTitle" to "Строка состояния и полноэкранный режим",
        "hideBattery" to "Скрыть батарею",
        "hideWifi" to "Скрыть Wi-Fi",
        "hideAlarm" to "Скрыть будильник",
        "rootReady" to "Обнаружен Root-доступ • Безопасная установка шрифта доступна",
        "rootLocked" to "Заблокировано: требуется Root-доступ (UID 0)",
        "fontReady" to "Путь Root готов. Поместите файлы .ttf в /sdcard/Vanguard/fonts/",
        "applyFont" to "Применить шрифт/эмодзи",
        "restoreFont" to "Восстановить исходный",
        "fontRestored" to "Исходный шрифт восстановлен.",
        "fontWarning" to "Используйте только корректные файлы .ttf. При проблемах с текстом нажмите «Восстановить исходный».",
        "pillOn" to "Dynamic Pill включён.",
        "pillOff" to "Dynamic Pill выключен.",
        "statusUpdated" to "Значки строки состояния обновлены.",
        "position" to "Вертикальное положение (Y): %sdp"
    ),
    "en" to mapOf(
        "overlaySettings" to "Open Settings > Special app access > Display over other apps and allow LIGHT Vanguard.",
        "overlayGrant" to "Grant the Display over other apps permission first.",
        "banner" to "iOS & VISUAL UI • Interface Customization",
        "guide" to "Dynamic Pill, iOS Control Center, AssistiveTouch, and Edge Lighting run as overlays without modifying SystemUI.",
        "pillSubtitle" to "Interactive camera-area pill for media, charging, and timers",
        "pillTitle" to "Enable Dynamic Pill",
        "pillDesc" to "Tap the pill to control media and view charging status",
        "pillWidth" to "Pill Width",
        "visualTitle" to "iOS Control Center, AssistiveTouch & StandBy",
        "visualSubtitle" to "Translucent quick panel, floating ball, desk clock, and edge glow",
        "controlDesc" to "Floating controls for Wi-Fi, flashlight, brightness, and volume",
        "assistDesc" to "Floating shortcuts for screenshot, lock screen, home, and back",
        "standbyDesc" to "Full-screen AMOLED desk clock with charging battery indicator",
        "edgeDesc" to "Animated neon glow around screen edges",
        "monetSubtitle" to "Apply a Material You accent palette and pitch-black mode",
        "pitchDesc" to "Force system night mode and disable heavy window blur",
        "statusTitle" to "Status Bar & Immersive Fullscreen",
        "hideBattery" to "Hide Battery",
        "hideWifi" to "Hide Wi-Fi",
        "hideAlarm" to "Hide Alarm",
        "rootReady" to "Root access detected • Safe font injection ready",
        "rootLocked" to "Locked: Requires Root access (UID 0)",
        "fontReady" to "Root font path ready. Place .ttf files in /sdcard/Vanguard/fonts/",
        "applyFont" to "Apply Font/Emoji",
        "restoreFont" to "Restore Default",
        "fontRestored" to "Default font restored.",
        "fontWarning" to "Use valid .ttf files only. Select Restore Default if text rendering has issues.",
        "pillOn" to "Dynamic Pill enabled.",
        "pillOff" to "Dynamic Pill disabled.",
        "statusUpdated" to "Status bar icons updated.",
        "position" to "Vertical Position (Y): %sdp"
    ),
    "id" to mapOf(
        "overlaySettings" to "Buka Setelan > Akses khusus > Tampilkan di atas aplikasi, lalu izinkan LIGHT Vanguard.",
        "overlayGrant" to "Izinkan Overlay ('Display over other apps') dulu.",
        "banner" to "iOS & VISUAL UI • Kustomisasi Antarmuka",
        "guide" to "Dynamic Pill, Control Center iOS, AssistiveTouch, dan Edge Lighting berjalan aman via Overlay tanpa memodifikasi SystemUI.",
        "pillSubtitle" to "Kapsul interaktif di area kamera depan (Musik, Cas, Timer)",
        "pillTitle" to "Aktifkan Dynamic Pill",
        "pillDesc" to "Ketuk kapsul untuk kontrol musik & info pengisian daya",
        "pillWidth" to "Lebar Kapsul",
        "visualTitle" to "iOS Control Center, AssistiveTouch & StandBy",
        "visualSubtitle" to "Panel cepat transparan, bola pintas, jam meja & lampu tepi",
        "controlDesc" to "Panel kontrol melayang (Wi-Fi, Senter, Kecerahan & Volume)",
        "assistDesc" to "Bola pintas melayang: Screenshot, Lock Screen, Home & Back",
        "standbyDesc" to "Jam meja AMOLED full-screen dengan indikator baterai saat dicas",
        "edgeDesc" to "Cahaya neon berputar mengelilingi tepi layar",
        "monetSubtitle" to "Suntik palet aksen Material You & mode gelap pekat",
        "pitchDesc" to "Paksa mode malam sistem + matikan blur berat demi hemat baterai",
        "statusTitle" to "Status Bar & Immersive Fullscreen",
        "hideBattery" to "Sembunyi Baterai",
        "hideWifi" to "Sembunyi Wi-Fi",
        "hideAlarm" to "Sembunyi Alarm",
        "rootReady" to "Akses Root terdeteksi • Siap injeksi font aman",
        "rootLocked" to "Terkunci: Membutuhkan akses Root (UID 0)",
        "fontReady" to "Jalur Font Root siap! Letakkan file .ttf di /sdcard/Vanguard/fonts/",
        "applyFont" to "Terapkan Font/Emoji",
        "restoreFont" to "Restore Default",
        "fontRestored" to "Font bawaan dipulihkan.",
        "fontWarning" to "Penggantian font sistem memerlukan file .ttf yang valid. Gunakan Restore Default jika tampilan teks bermasalah.",
        "pillOn" to "Dynamic Pill aktif!",
        "pillOff" to "Dynamic Pill dimatikan.",
        "statusUpdated" to "Ikon Status Bar diperbarui.",
        "position" to "Posisi Vertikal (Y): %sdp"
    )
)

private val VISUAL_EXTRA = mapOf(
    "ja" to mapOf(
        "controlOn" to "iOS Control Center を有効にしました。", "controlOff" to "iOS Control Center を無効にしました。",
        "assistOn" to "AssistiveTouch を有効にしました。", "assistOff" to "AssistiveTouch を無効にしました。",
        "standbyOn" to "StandBy を有効にしました（画面を 2 回タップして閉じます）。", "standbyOff" to "StandBy を終了しました。",
        "edgeOn" to "Edge Lighting を有効にしました。", "edgeOff" to "Edge Lighting を無効にしました。",
        "monet" to "Monet アクセント (%s) を適用しました。", "amoledOn" to "AMOLED 黒表示を有効にしました。",
        "blurRestored" to "ウィンドウのぼかしを復元しました。", "immersive" to "全画面モード: %s",
        "fontTitle" to "カスタムフォントと iOS 絵文字（Root UID 0）",
        "pillFeatureTitle" to "Dynamic Pill（ライブアクティビティ）",
        "controlFeatureTitle" to "iOS Control Center + 音量スライダー",
        "assistFeatureTitle" to "iOS AssistiveTouch（フローティングボール）",
        "standbyFeatureTitle" to "StandBy デスククロックモード",
        "edgeFeatureTitle" to "Edge Lighting と通知ライト",
        "monetFeatureTitle" to "Monet Engine と AMOLED 黒表示",
        "blackFeatureTitle" to "AMOLED 黒表示とぼかし制御"
    ),
    "zh" to mapOf(
        "controlOn" to "iOS 控制中心已启用！", "controlOff" to "iOS 控制中心已关闭。",
        "assistOn" to "AssistiveTouch 已启用！", "assistOff" to "AssistiveTouch 已关闭。",
        "standbyOn" to "待机模式已启用（双击屏幕关闭）", "standbyOff" to "待机模式已关闭。",
        "edgeOn" to "边缘灯效已启用！", "edgeOff" to "边缘灯效已关闭。",
        "monet" to "已应用 Monet 强调色（%s）！", "amoledOn" to "AMOLED 纯黑模式已启用！",
        "blurRestored" to "窗口模糊效果已恢复。", "immersive" to "沉浸模式：%s",
        "fontTitle" to "自定义字体与 iOS 表情切换（Root UID 0）",
        "pillFeatureTitle" to "Dynamic Pill（实时活动）",
        "controlFeatureTitle" to "iOS 控制中心 + 音量滑块",
        "assistFeatureTitle" to "iOS AssistiveTouch（悬浮球）",
        "standbyFeatureTitle" to "StandBy 桌面时钟模式",
        "edgeFeatureTitle" to "Edge Lighting 与通知光效",
        "monetFeatureTitle" to "Monet 引擎与 AMOLED 纯黑",
        "blackFeatureTitle" to "AMOLED 纯黑与模糊控制"
    ),
    "es" to mapOf(
        "controlOn" to "¡Centro de control iOS activado!", "controlOff" to "Centro de control iOS desactivado.",
        "assistOn" to "¡AssistiveTouch activado!", "assistOff" to "AssistiveTouch desactivado.",
        "standbyOn" to "Modo StandBy activado (toca la pantalla dos veces para cerrar)", "standbyOff" to "Modo StandBy cerrado.",
        "edgeOn" to "¡Iluminación de bordes activada!", "edgeOff" to "Iluminación de bordes desactivada.",
        "monet" to "¡Acento Monet (%s) aplicado!", "amoledOn" to "¡Modo AMOLED negro activado!",
        "blurRestored" to "Desenfoque de ventanas restaurado.", "immersive" to "Modo inmersivo: %s",
        "fontTitle" to "Fuentes personalizadas y emoji iOS (Root UID 0)",
        "pillFeatureTitle" to "Dynamic Pill (actividades en vivo)",
        "controlFeatureTitle" to "Centro de control iOS + control de volumen",
        "assistFeatureTitle" to "iOS AssistiveTouch (botón flotante)",
        "standbyFeatureTitle" to "Modo reloj de mesa StandBy",
        "edgeFeatureTitle" to "Iluminación de bordes y avisos",
        "monetFeatureTitle" to "Motor Monet y negro AMOLED",
        "blackFeatureTitle" to "Negro AMOLED y control de desenfoque"
    ),
    "pt" to mapOf(
        "controlOn" to "Central de Controle iOS ativada!", "controlOff" to "Central de Controle iOS desativada.",
        "assistOn" to "AssistiveTouch ativado!", "assistOff" to "AssistiveTouch desativado.",
        "standbyOn" to "Modo StandBy ativado (toque duas vezes na tela para fechar)", "standbyOff" to "Modo StandBy fechado.",
        "edgeOn" to "Iluminação de borda ativada!", "edgeOff" to "Iluminação de borda desativada.",
        "monet" to "Destaque Monet (%s) aplicado!", "amoledOn" to "Modo AMOLED preto ativado!",
        "blurRestored" to "Desfoque das janelas restaurado.", "immersive" to "Modo imersivo: %s",
        "fontTitle" to "Fontes personalizadas e emoji iOS (Root UID 0)",
        "pillFeatureTitle" to "Dynamic Pill (atividades ao vivo)",
        "controlFeatureTitle" to "Central de Controle iOS + controle de volume",
        "assistFeatureTitle" to "iOS AssistiveTouch (botão flutuante)",
        "standbyFeatureTitle" to "Modo relógio de mesa StandBy",
        "edgeFeatureTitle" to "Iluminação de borda e notificações",
        "monetFeatureTitle" to "Motor Monet e preto AMOLED",
        "blackFeatureTitle" to "Preto AMOLED e controle de desfoque"
    ),
    "ru" to mapOf(
        "controlOn" to "Центр управления iOS включён!", "controlOff" to "Центр управления iOS выключен.",
        "assistOn" to "AssistiveTouch включён!", "assistOff" to "AssistiveTouch выключен.",
        "standbyOn" to "StandBy включён (дважды коснитесь экрана, чтобы закрыть)", "standbyOff" to "StandBy закрыт.",
        "edgeOn" to "Подсветка краёв включена!", "edgeOff" to "Подсветка краёв выключена.",
        "monet" to "Цвет Monet (%s) применён!", "amoledOn" to "Чёрный режим AMOLED включён!",
        "blurRestored" to "Размытие окон восстановлено.", "immersive" to "Полноэкранный режим: %s",
        "fontTitle" to "Пользовательские шрифты и эмодзи iOS (Root UID 0)",
        "pillFeatureTitle" to "Dynamic Pill (активные действия)",
        "controlFeatureTitle" to "Центр управления iOS + регулировка громкости",
        "assistFeatureTitle" to "iOS AssistiveTouch (плавающая кнопка)",
        "standbyFeatureTitle" to "Режим настольных часов StandBy",
        "edgeFeatureTitle" to "Подсветка краёв и уведомлений",
        "monetFeatureTitle" to "Monet Engine и чёрный AMOLED",
        "blackFeatureTitle" to "Чёрный AMOLED и управление размытием"
    ),
    "en" to mapOf(
        "controlOn" to "iOS Control Center enabled!", "controlOff" to "iOS Control Center disabled.",
        "assistOn" to "AssistiveTouch enabled!", "assistOff" to "AssistiveTouch disabled.",
        "standbyOn" to "StandBy Mode enabled (double-tap the screen to close)", "standbyOff" to "StandBy Mode closed.",
        "edgeOn" to "Edge Lighting enabled!", "edgeOff" to "Edge Lighting disabled.",
        "monet" to "Monet Accent (%s) applied!", "amoledOn" to "AMOLED Pitch Black enabled!",
        "blurRestored" to "Window blur restored.", "immersive" to "Immersive Mode: %s",
        "fontTitle" to "Custom Font & iOS Emoji Switcher (Root UID 0)",
        "pillFeatureTitle" to "Dynamic Pill (Live Activities)",
        "controlFeatureTitle" to "iOS Control Center + Volume Slider",
        "assistFeatureTitle" to "iOS AssistiveTouch (Floating Ball)",
        "standbyFeatureTitle" to "StandBy Desk Clock Mode",
        "edgeFeatureTitle" to "Edge Lighting & Notification Glow",
        "monetFeatureTitle" to "Monet Engine & AMOLED Pitch Black",
        "blackFeatureTitle" to "AMOLED Pitch Black & Blur Control"
    ),
    "id" to mapOf(
        "controlOn" to "iOS Control Center trigger aktif!", "controlOff" to "iOS Control Center dimatikan.",
        "assistOn" to "AssistiveTouch aktif!", "assistOff" to "AssistiveTouch dimatikan.",
        "standbyOn" to "StandBy Mode aktif (ketuk 2x layar untuk tutup)", "standbyOff" to "StandBy Mode ditutup.",
        "edgeOn" to "Edge Lighting aktif!", "edgeOff" to "Edge Lighting dimatikan.",
        "monet" to "Monet Accent (%s) diterapkan!", "amoledOn" to "AMOLED Pitch Black aktif!",
        "blurRestored" to "Window blur dikembalikan.", "immersive" to "Immersive Mode: %s",
        "fontTitle" to "Custom Font & iOS Emoji Switcher (Root UID 0)",
        "pillFeatureTitle" to "Dynamic Pill (Aktivitas Langsung)",
        "controlFeatureTitle" to "Control Center iOS + Penggeser Volume",
        "assistFeatureTitle" to "iOS AssistiveTouch (Bola Pintas)",
        "standbyFeatureTitle" to "Mode Jam Meja StandBy",
        "edgeFeatureTitle" to "Edge Lighting & Kilau Notifikasi",
        "monetFeatureTitle" to "Mesin Monet & AMOLED Hitam Pekat",
        "blackFeatureTitle" to "AMOLED Hitam Pekat & Kendali Blur"
    )
)

private fun visualText(langCode: String, key: String, vararg args: Any): String {
    val template = VISUAL_COPY[langCode]?.get(key) ?: VISUAL_EXTRA[langCode]?.getValue(key)
        ?: VISUAL_COPY.getValue("en")[key] ?: VISUAL_EXTRA.getValue("en").getValue(key)
    return args.fold(template) { text, arg -> text.replaceFirst("%s", arg.toString()) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualUiScreen(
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

    var isRootUid0 by remember {
        mutableStateOf(
            runCatching {
                val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id -u"))
                p.inputStream.bufferedReader().readText().trim() == "0"
            }.getOrDefault(false)
        )
    }

    var dynamicPillOn by remember { mutableStateOf(prefs.getBoolean("vg_ui_dynamic_pill", false)) }
    var pillWidthScale by remember { mutableFloatStateOf(prefs.getFloat("vg_ui_pill_width", 1.0f)) }
    var pillOffsetY by remember { mutableIntStateOf(prefs.getInt("vg_ui_pill_y", 10)) }

    var iosControlCenterOn by remember { mutableStateOf(prefs.getBoolean("vg_ui_ios_cc", false)) }
    var assistiveTouchOn by remember { mutableStateOf(prefs.getBoolean("vg_ui_assistive", false)) }
    var standByClockOn by remember { mutableStateOf(prefs.getBoolean("vg_ui_standby", false)) }
    var edgeLightingOn by remember { mutableStateOf(prefs.getBoolean("vg_ui_edge_light", false)) }

    var pitchBlackAmoled by remember { mutableStateOf(prefs.getBoolean("vg_ui_amoled_black", false)) }
    var selectedMonetHex by remember {
        mutableStateOf(prefs.getString("vg_ui_monet_hex", "#38BDF8") ?: "#38BDF8")
    }

    var hideBatteryIcon by remember { mutableStateOf(prefs.getBoolean("vg_sb_hide_battery", false)) }
    var hideWifiIcon by remember { mutableStateOf(prefs.getBoolean("vg_sb_hide_wifi", false)) }
    var hideAlarmIcon by remember { mutableStateOf(prefs.getBoolean("vg_sb_hide_alarm", false)) }
    var immersiveMode by remember {
        mutableStateOf(prefs.getString("vg_sb_immersive", "NONE") ?: "NONE")
    }

    var pendingRootConfirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    fun broadcastOverlaySync() {
        context.sendBroadcast(
            Intent("com.lightkrusher.vanguard.UPDATE_OVERLAYS").setPackage(context.packageName)
        )
    }

    fun ensureOverlayPermission(): Boolean {
        if (Settings.canDrawOverlays(context)) return true
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            onNotify(visualText(effLang, "overlaySettings"))
            return false
        }
        onNotify(visualText(effLang, "overlayGrant"))
        return false
    }

    fun applyIconBlacklist() {
        val list = mutableListOf<String>()
        if (hideBatteryIcon) list.add("battery")
        if (hideWifiIcon) list.add("wifi")
        if (hideAlarmIcon) list.add("alarm_clock")
        if (list.isEmpty()) {
            backend.runShellCommand("settings delete secure icon_blacklist")
        } else {
            backend.runShellCommand("settings put secure icon_blacklist ${list.joinToString(",")}")
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = visualText(effLang, "banner"),
            guideText = visualText(effLang, "guide")
        )

        VisualSectionCard(
            icon = Icons.Rounded.Notifications,
            title = visualText(effLang, "pillFeatureTitle"),
            subtitle = visualText(effLang, "pillSubtitle")
        ) {
            VisualToggleItem(
                title = visualText(effLang, "pillTitle"),
                desc = visualText(effLang, "pillDesc"),
                checked = dynamicPillOn,
                onCheckedChange = { on ->
                    if (on && !ensureOverlayPermission()) return@VisualToggleItem
                    dynamicPillOn = on
                    prefs.edit().putBoolean("vg_ui_dynamic_pill", on).apply()
                    broadcastOverlaySync()
                    onNotify(visualText(effLang, if (on) "pillOn" else "pillOff"))
                }
            )

            if (dynamicPillOn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = visualText(effLang, "pillWidth"),
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${(pillWidthScale * 100).roundToInt()}%",
                        color = colors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = pillWidthScale,
                    onValueChange = {
                        pillWidthScale = it
                        prefs.edit().putFloat("vg_ui_pill_width", it).apply()
                        broadcastOverlaySync()
                    },
                    valueRange = 0.75f..1.35f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = visualText(effLang, "position").replace("%s", pillOffsetY.toString()),
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallPillBtn("-2dp") {
                            pillOffsetY = (pillOffsetY - 2).coerceAtLeast(0)
                            prefs.edit().putInt("vg_ui_pill_y", pillOffsetY).apply()
                            broadcastOverlaySync()
                        }
                        SmallPillBtn("+2dp") {
                            pillOffsetY = (pillOffsetY + 2).coerceAtMost(60)
prefs.edit().putInt("vg_ui_pill_y", pillOffsetY).apply()
broadcastOverlaySync()
}
}
}
}
}
VisualSectionCard(
icon = Icons.Rounded.Star,
title = visualText(effLang, "visualTitle"),
subtitle = visualText(effLang, "visualSubtitle")
) {
VisualToggleItem(
title = visualText(effLang, "controlFeatureTitle"),
desc = visualText(effLang, "controlDesc"),
checked = iosControlCenterOn,
onCheckedChange = { on ->
if (on && !ensureOverlayPermission()) return@VisualToggleItem
iosControlCenterOn = on
prefs.edit().putBoolean("vg_ui_ios_cc", on).apply()
broadcastOverlaySync()
onNotify(visualText(effLang, if (on) "controlOn" else "controlOff"))
}
)
VisualToggleItem(
title = visualText(effLang, "assistFeatureTitle"),
desc = visualText(effLang, "assistDesc"),
checked = assistiveTouchOn,
onCheckedChange = { on ->
if (on && !ensureOverlayPermission()) return@VisualToggleItem
assistiveTouchOn = on
prefs.edit().putBoolean("vg_ui_assistive", on).apply()
broadcastOverlaySync()
onNotify(visualText(effLang, if (on) "assistOn" else "assistOff"))
}
)
VisualToggleItem(
title = visualText(effLang, "standbyFeatureTitle"),
desc = visualText(effLang, "standbyDesc"),
checked = standByClockOn,
onCheckedChange = { on ->
if (on && !ensureOverlayPermission()) return@VisualToggleItem
standByClockOn = on
prefs.edit().putBoolean("vg_ui_standby", on).apply()
broadcastOverlaySync()
onNotify(visualText(effLang, if (on) "standbyOn" else "standbyOff"))
}
)
VisualToggleItem(
title = visualText(effLang, "edgeFeatureTitle"),
desc = visualText(effLang, "edgeDesc"),
checked = edgeLightingOn,
onCheckedChange = { on ->
if (on && !ensureOverlayPermission()) return@VisualToggleItem
edgeLightingOn = on
prefs.edit().putBoolean("vg_ui_edge_light", on).apply()
broadcastOverlaySync()
onNotify(visualText(effLang, if (on) "edgeOn" else "edgeOff"))
}
)
}
VisualSectionCard(
icon = Icons.Rounded.Star,
title = visualText(effLang, "monetFeatureTitle"),
subtitle = visualText(effLang, "monetSubtitle")
) {
val swatches = listOf(
"#38BDF8" to "Cyan",
"#A855F7" to "Violet",
"#10B981" to "Emerald",
"#F43F5E" to "Crimson",
"#F59E0B" to "Amber"
)
FlowRow(
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
swatches.forEach { (hex, name) ->
val swatchColor = Color(android.graphics.Color.parseColor(hex))
val picked = selectedMonetHex.equals(hex, ignoreCase = true)
Row(
modifier = Modifier
.clip(RoundedCornerShape(99.dp))
.background(if (picked) swatchColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) swatchColor else colors.cardBorder, RoundedCornerShape(99.dp))
.clickable {
selectedMonetHex = hex
prefs.edit().putString("vg_ui_monet_hex", hex).apply()
val cleanHex = hex.removePrefix("#")
val jsonPayload = """{"android.theme.customization.system_palette":"$cleanHex","android.theme.customization.accent_color":"$cleanHex"}"""
backend.runShellCommand("settings put secure theme_customization_overlay_packages '$jsonPayload'")
onNotify(visualText(effLang, "monet", name))
}
.padding(horizontal = 11.dp, vertical = 6.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
Box(
modifier = Modifier
.size(12.dp)
.clip(CircleShape)
.background(swatchColor)
)
Text(
text = name,
color = colors.text,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
VisualToggleItem(
title = visualText(effLang, "blackFeatureTitle"),
desc = visualText(effLang, "pitchDesc"),
checked = pitchBlackAmoled,
onCheckedChange = { on ->
pitchBlackAmoled = on
prefs.edit().putBoolean("vg_ui_amoled_black", on).apply()
if (on) {
backend.runShellCommand("cmd uimode night yes")
backend.runShellCommand("settings put global disable_window_blurs 1")
} else {
backend.runShellCommand("settings put global disable_window_blurs 0")
}
onNotify(visualText(effLang, if (on) "amoledOn" else "blurRestored"))
}
)
}
VisualSectionCard(
icon = Icons.Rounded.Settings,
title = visualText(effLang, "statusTitle"),
subtitle = "icon_blacklist & policy_control"
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
SmallToggleChip(
label = visualText(effLang, "hideBattery"),
active = hideBatteryIcon,
modifier = Modifier.weight(1f)
) {
hideBatteryIcon = !hideBatteryIcon
prefs.edit().putBoolean("vg_sb_hide_battery", hideBatteryIcon).apply()
applyIconBlacklist()
onNotify(visualText(effLang, "statusUpdated"))
}
SmallToggleChip(
label = visualText(effLang, "hideWifi"),
active = hideWifiIcon,
modifier = Modifier.weight(1f)
) {
hideWifiIcon = !hideWifiIcon
prefs.edit().putBoolean("vg_sb_hide_wifi", hideWifiIcon).apply()
applyIconBlacklist()
onNotify(visualText(effLang, "statusUpdated"))
}
SmallToggleChip(
label = visualText(effLang, "hideAlarm"),
active = hideAlarmIcon,
modifier = Modifier.weight(1f)
) {
hideAlarmIcon = !hideAlarmIcon
prefs.edit().putBoolean("vg_sb_hide_alarm", hideAlarmIcon).apply()
applyIconBlacklist()
onNotify(visualText(effLang, "statusUpdated"))
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf(
"NONE" to "Normal",
"STATUS" to "Hide Status",
"FULL" to "Full Immersive"
).forEach { (mode, label) ->
val picked = immersiveMode == mode
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (picked) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) colors.accent else colors.cardBorder, RoundedCornerShape(10.dp))
.clickable {
immersiveMode = mode
prefs.edit().putString("vg_sb_immersive", mode).apply()
val cmd = when (mode) {
"STATUS" -> "settings put global policy_control immersive.status="
"FULL" -> "settings put global policy_control immersive.full="
else -> "settings delete global policy_control"
}
backend.runShellCommand(cmd)
onNotify(visualText(effLang, "immersive", label))
}
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (picked) colors.accent else colors.text,
fontSize = 10.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
VisualSectionCard(
icon = if (isRootUid0) Icons.Rounded.Build else Icons.Rounded.Warning,
title = visualText(effLang, "fontTitle"),
subtitle = if (isRootUid0) {
visualText(effLang, "rootReady")
} else {
visualText(effLang, "rootLocked")
}
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Button(
onClick = {
pendingRootConfirm = "iOS San Francisco & Emoji Patch" to {
backend.runShellCommand("cmd font update-family --dry-run || true")
onNotify(
visualText(effLang, "fontReady")
)
}
},
enabled = isRootUid0,
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = visualText(effLang, "applyFont"),
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
Button(
onClick = {
backend.runShellCommand("cmd font clear || true")
onNotify(visualText(effLang, "fontRestored"))
},
enabled = isRootUid0,
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.08f),
contentColor = colors.text
)
) {
Text(
text = visualText(effLang, "restoreFont"),
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
}
pendingRootConfirm?.let { (name, action) ->
HighRiskConfirmDialog(
featureName = name,
warningDetail = visualText(effLang, "fontWarning"),
langCode = effLang,
onConfirm = action,
onDismiss = { pendingRootConfirm = null }
)
}
}
@Composable
private fun VisualSectionCard(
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
private fun VisualToggleItem(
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
private fun SmallPillBtn(label: String, onClick: () -> Unit) {
val colors = LocalVanguardColors.current
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(colors.accent.copy(alpha = 0.16f))
.clickable { onClick() }
.padding(horizontal = 9.dp, vertical = 4.dp)
) {
Text(
text = label,
color = colors.accent,
fontSize = 10.5.sp,
fontWeight = FontWeight.Bold
)
}
}
@Composable
private fun SmallToggleChip(
label: String,
active: Boolean,
modifier: Modifier = Modifier,
onClick: () -> Unit
) {
val colors = LocalVanguardColors.current
Box(
modifier = modifier
.clip(RoundedCornerShape(10.dp))
.background(if (active) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (active) colors.accent else colors.cardBorder, RoundedCornerShape(10.dp))
.clickable { onClick() }
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (active) colors.accent else colors.text,
fontSize = 10.sp,
fontWeight = FontWeight.Bold
)
}
}
