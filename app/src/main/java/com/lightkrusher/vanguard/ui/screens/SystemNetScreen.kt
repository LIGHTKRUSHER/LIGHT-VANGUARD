package com.lightkrusher.vanguard.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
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
import com.lightkrusher.vanguard.ui.components.AutoRevertResolutionDialog
import com.lightkrusher.vanguard.ui.components.HighRiskConfirmDialog
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.components.VanguardSafetyWhitelist
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors
import kotlin.math.roundToInt

private val SYS_NET_COPY = mapOf(
    "ja" to mapOf(
        "banner" to "システム・ネットワーク・オーディオ • 詳細設定",
        "guide" to "解像度と DPI の変更には 15 秒の自動復元タイマーがあります。Android の主要パッケージは起動障害を防ぐため Debloater から保護されています。",
        "display" to "解像度と DPI のカスタム設定（15 秒で自動復元）",
        "displayHint" to "画面サイズと密度を変更し、自動復元で保護",
        "invalid" to "解像度または DPI が安全な範囲外です。",
        "apply" to "DPI/解像度を適用",
        "factory" to "画面サイズと密度を初期値に戻しました。",
        "reset" to "初期設定に戻す",
        "debloat" to "アプリ管理・凍結・ファイアウォール",
        "debloatHint" to "不要アプリの管理、アプリの凍結、通信の制御",
        "searchApp" to "アプリ名またはパッケージを検索...",
        "protected" to "ブロック: Android の重要なシステムパッケージは保護されています。",
        "doze" to "Doze、キャッシュ削除、バッテリー状態",
        "dozeHint" to "Doze の実行、アプリキャッシュの削除、バッテリー状態のテスト",
        "cache" to "すべてのアプリのキャッシュを削除しました。",
        "dns" to "Private DNS 広告ブロックと 5G/LTE 設定",
        "dnsHint" to "VPN を使わず DNS で広告をブロックし、RadioInfo を開く",
        "radioOpening" to "5G/LTE の RadioInfo メニューを開いています...",
        "radio" to "隠し 5G/LTE RadioInfo を開く",
        "audio" to "SonicPulse EQ とセンサーのプライバシー",
        "audioHint" to "FPS 用足音 EQ とカメラ/マイクのシステム全体の制御",
        "camera" to "カメラセンサーを全体で無効化",
        "microphone" to "マイクセンサーを全体で無効化",
        "swapHint" to "カーネルの swappiness と空きメモリを調整",
        "saved" to "画面設定を保存しました: %s",
        "reverted" to "画面を初期解像度に戻しました。",
        "warning" to "システムサービスに関連するアプリを凍結すると、依存するアプリが停止することがあります。「復元」からいつでも戻せます。"
    ),
    "zh" to mapOf(
        "banner" to "系统、网络与音频 • 高级控制",
        "guide" to "分辨率/DPI 更改受 15 秒自动还原保护。Debloater 会自动锁定 Android 核心软件包以避免启动故障。",
        "display" to "自定义分辨率与 DPI（15 秒自动还原）",
        "displayHint" to "调整屏幕尺寸和像素密度，并由自动还原保护",
        "invalid" to "分辨率或 DPI 超出安全范围！",
        "apply" to "应用 DPI/分辨率",
        "factory" to "屏幕尺寸和密度已恢复为出厂值。",
        "reset" to "恢复出厂设置",
        "debloat" to "应用管理、冻结与防火墙",
        "debloatHint" to "管理预装应用、冻结应用并控制单个应用联网",
        "searchApp" to "搜索应用或输入包名...",
        "protected" to "已阻止：Android 核心系统包受保护！",
        "doze" to "深度休眠、缓存清理与电池状态",
        "dozeHint" to "强制休眠、清理应用缓存并测试电池状态",
        "cache" to "已清理所有应用缓存！",
        "dns" to "Private DNS 广告拦截与 5G/LTE 设置",
        "dnsHint" to "无需 VPN 即可通过 DNS 拦截广告并打开 RadioInfo",
        "radioOpening" to "正在打开隐藏的 5G/LTE RadioInfo 菜单...",
        "radio" to "打开隐藏的 5G/LTE RadioInfo",
        "audio" to "SonicPulse 均衡器与传感器隐私开关",
        "audioHint" to "FPS 脚步声均衡器及全局摄像头/麦克风控制",
        "camera" to "全局禁用摄像头传感器",
        "microphone" to "全局禁用麦克风传感器",
        "swapHint" to "调整内核 swappiness 并清理空闲内存页",
        "saved" to "屏幕配置已保存：%s",
        "reverted" to "屏幕已恢复为出厂分辨率。",
        "warning" to "冻结系统服务相关应用可能导致依赖应用停止。可随时使用“恢复”按钮还原。"
    ),
    "es" to mapOf(
        "banner" to "SISTEMA, RED Y AUDIO • Control avanzado",
        "guide" to "Los cambios de resolución/DPI tienen una reversión automática en 15 segundos. Los paquetes centrales de Android están protegidos para evitar fallos de arranque.",
        "display" to "Resolución y DPI personalizados (reversión en 15 s)",
        "displayHint" to "Cambia tamaño y densidad de pantalla con reversión automática",
        "invalid" to "¡La resolución o el DPI están fuera del rango seguro!",
        "apply" to "Aplicar DPI/resolución",
        "factory" to "El tamaño y la densidad de pantalla volvieron a los valores de fábrica.",
        "reset" to "Restablecer valores de fábrica",
        "debloat" to "Gestor de aplicaciones, congelador y cortafuegos",
        "debloatHint" to "Gestiona aplicaciones preinstaladas, congela apps y controla su acceso a Internet",
        "searchApp" to "Buscar aplicación o escribir paquete...",
        "protected" to "BLOQUEADO: el paquete principal del sistema está protegido.",
        "doze" to "Doze, limpieza de caché y estado de batería",
        "dozeHint" to "Forzar reposo, limpiar cachés y probar el estado de batería",
        "cache" to "¡Se limpiaron las cachés de todas las aplicaciones!",
        "dns" to "Bloqueo de anuncios DNS privado y ajustes 5G/LTE",
        "dnsHint" to "Bloquea anuncios por DNS sin VPN y abre RadioInfo",
        "radioOpening" to "Abriendo el menú oculto RadioInfo de 5G/LTE...",
        "radio" to "Abrir RadioInfo oculto de 5G/LTE",
        "audio" to "SonicPulse EQ y privacidad de sensores",
        "audioHint" to "Ecualizador de pasos para FPS y control global de cámara/micrófono",
        "camera" to "Desactivar sensor de cámara globalmente",
        "microphone" to "Desactivar sensor de micrófono globalmente",
        "swapHint" to "Ajusta swappiness del kernel y libera páginas de memoria",
        "saved" to "Configuración de pantalla guardada: %s",
        "reverted" to "La pantalla volvió a la resolución de fábrica.",
        "warning" to "Congelar una aplicación vinculada a servicios del sistema puede detener otras aplicaciones. Puedes restaurarla cuando quieras con el botón Restaurar."
    ),
    "pt" to mapOf(
        "banner" to "SISTEMA, REDE E ÁUDIO • Controle avançado",
        "guide" to "Alterações de resolução/DPI têm reversão automática em 15 segundos. Pacotes essenciais do Android são protegidos para evitar falhas na inicialização.",
        "display" to "Resolução e DPI personalizados (reversão em 15 s)",
        "displayHint" to "Altere tamanho e densidade da tela com reversão automática",
        "invalid" to "Resolução ou DPI fora do intervalo seguro!",
        "apply" to "Aplicar DPI/resolução",
        "factory" to "Tamanho e densidade da tela restaurados ao padrão de fábrica.",
        "reset" to "Restaurar padrão de fábrica",
        "debloat" to "Gerenciador de apps, congelador e firewall",
        "debloatHint" to "Gerencie apps pré-instalados, congele apps e controle acesso à internet",
        "searchApp" to "Buscar aplicativo ou digitar pacote...",
        "protected" to "BLOQUEADO: pacote essencial do sistema protegido!",
        "doze" to "Doze, limpeza de cache e estado da bateria",
        "dozeHint" to "Forçar repouso, limpar caches e testar estado da bateria",
        "cache" to "Cache de todos os aplicativos limpo!",
        "dns" to "Bloqueio de anúncios por DNS privado e ajustes 5G/LTE",
        "dnsHint" to "Bloqueia anúncios por DNS sem VPN e abre o RadioInfo",
        "radioOpening" to "Abrindo o menu oculto RadioInfo 5G/LTE...",
        "radio" to "Abrir RadioInfo oculto 5G/LTE",
        "audio" to "SonicPulse EQ e privacidade dos sensores",
        "audioHint" to "EQ de passos para FPS e controle global de câmera/microfone",
        "camera" to "Desativar sensor da câmera globalmente",
        "microphone" to "Desativar sensor do microfone globalmente",
        "swapHint" to "Ajusta o swappiness do kernel e libera páginas de memória",
        "saved" to "Configuração de tela salva: %s",
        "reverted" to "A tela voltou à resolução de fábrica.",
        "warning" to "Congelar um app ligado a serviços do sistema pode interromper apps dependentes. Você pode restaurá-lo a qualquer momento pelo botão Restaurar."
    ),
    "ru" to mapOf(
        "banner" to "СИСТЕМА, СЕТЬ И АУДИО • Расширенное управление",
        "guide" to "Изменения разрешения/DPI автоматически отменяются через 15 секунд. Основные пакеты Android защищены от отключения, чтобы избежать сбоев загрузки.",
        "display" to "Разрешение и DPI (автооткат через 15 с)",
        "displayHint" to "Изменение размера и плотности экрана с автооткатом",
        "invalid" to "Разрешение или DPI вне безопасного диапазона!",
        "apply" to "Применить DPI/разрешение",
        "factory" to "Размер и плотность экрана восстановлены по умолчанию.",
        "reset" to "Сбросить настройки экрана",
        "debloat" to "Управление приложениями, заморозка и брандмауэр",
        "debloatHint" to "Управление системными приложениями, заморозка и контроль сети",
        "searchApp" to "Поиск приложения или пакета...",
        "protected" to "ЗАБЛОКИРОВАНО: системный пакет защищён!",
        "doze" to "Doze, очистка кэша и состояние батареи",
        "dozeHint" to "Принудительный сон, очистка кэша и тест батареи",
        "cache" to "Кэш всех приложений очищен!",
        "dns" to "Блокировка рекламы через Private DNS и настройки 5G/LTE",
        "dnsHint" to "Блокировка рекламы без VPN и открытие RadioInfo",
        "radioOpening" to "Открывается скрытое меню 5G/LTE RadioInfo...",
        "radio" to "Открыть скрытый RadioInfo 5G/LTE",
        "audio" to "SonicPulse EQ и защита датчиков",
        "audioHint" to "Эквалайзер шагов для FPS и глобальное управление камерой/микрофоном",
        "camera" to "Отключить датчик камеры глобально",
        "microphone" to "Отключить датчик микрофона глобально",
        "swapHint" to "Настроить swappiness ядра и освободить страницы памяти",
        "saved" to "Настройки экрана сохранены: %s",
        "reverted" to "Экран возвращён к заводскому разрешению.",
        "warning" to "Заморозка приложения, связанного с системными службами, может остановить зависимые приложения. Восстановить его можно кнопкой «Восстановить»."
    ),
    "en" to mapOf(
        "banner" to "SYSTEM, NETWORK & AUDIO • Advanced Control",
        "guide" to "Resolution/DPI changes use a 15-second auto-revert timer. Core Android packages are protected from Debloater to help prevent boot loops.",
        "display" to "Custom Resolution & DPI (15s Auto-Revert)",
        "displayHint" to "Change screen size and density with automatic rollback protection",
        "invalid" to "Resolution/DPI values are outside the safe range!",
        "apply" to "Apply DPI/Resolution",
        "factory" to "Display size and density restored to factory settings.",
        "reset" to "Factory Reset",
        "debloat" to "Smart Debloater, Freezer & App Firewall",
        "debloatHint" to "Manage bloatware, freeze apps, and control per-app internet access",
        "searchApp" to "Search app or type package...",
        "protected" to "BLOCKED: Core system package is protected!",
        "doze" to "Deep Doze, Cache Cleaner & Battery Status",
        "dozeHint" to "Force idle Doze, trim app caches, and test battery status",
        "cache" to "All app caches have been cleared!",
        "dns" to "Private DNS Ad Blocker & 5G/LTE Settings",
        "dnsHint" to "Block ads via DNS without a VPN and open RadioInfo",
        "radioOpening" to "Opening the hidden 5G/LTE RadioInfo menu...",
        "radio" to "Open Hidden 5G/LTE RadioInfo",
        "audio" to "SonicPulse EQ & Sensor Privacy Controls",
        "audioHint" to "FPS footstep EQ presets and global camera/microphone controls",
        "camera" to "Disable Camera Sensor Globally",
        "microphone" to "Disable Microphone Sensor Globally",
        "swapHint" to "Tune kernel swappiness and release clean memory pages",
        "saved" to "Display configuration saved: %s",
        "reverted" to "Display reverted to factory resolution.",
        "warning" to "Freezing an app connected to system services may stop dependent apps. You can restore it at any time using the Restore button."
    ),
    "fil" to mapOf(
        "banner" to "SYSTEM, NETWORK & AUDIO • Advanced na Kontrol",
        "guide" to "May 15-segundong auto-revert timer ang mga pagbabago sa Resolution/DPI. Protektado ang mga core Android package laban sa Debloater upang maiwasan ang boot loop.",
        "display" to "Custom Resolution at DPI (15s Auto-Revert)",
        "displayHint" to "Baguhin ang laki at density ng screen na may awtomatikong pagbalik",
        "invalid" to "Ang mga value ng Resolution/DPI ay lampas sa ligtas na saklaw!",
        "apply" to "Ilapat ang DPI/Resolution",
        "factory" to "Naibalik sa factory settings ang laki at density ng display.",
        "reset" to "Factory Reset",
        "debloat" to "Smart Debloater, Freezer at App Firewall",
        "debloatHint" to "Pamahalaan ang bloatware, i-freeze ang mga app, at kontrolin ang internet ng bawat app",
        "searchApp" to "Maghanap ng app o mag-type ng package...",
        "protected" to "NAKA-BLOCK: Protektado ang core system package!",
        "doze" to "Deep Doze, Cache Cleaner at Katayuan ng Baterya",
        "dozeHint" to "Ipilit ang idle Doze, linisin ang mga app cache, at subukan ang katayuan ng baterya",
        "cache" to "Nalinis na ang lahat ng app cache!",
        "dns" to "Private DNS Ad Blocker at 5G/LTE Settings",
        "dnsHint" to "I-block ang mga ad sa DNS nang walang VPN at buksan ang RadioInfo",
        "radioOpening" to "Binubuksan ang nakatagong 5G/LTE RadioInfo menu...",
        "radio" to "Buksan ang Nakatagong 5G/LTE RadioInfo",
        "audio" to "SonicPulse EQ at Mga Kontrol sa Privacy ng Sensor",
        "audioHint" to "Mga preset ng FPS footstep EQ at pandaigdigang kontrol ng camera/microphone",
        "camera" to "I-disable ang Camera Sensor sa Buong System",
        "microphone" to "I-disable ang Microphone Sensor sa Buong System",
        "swapHint" to "Ayusin ang kernel swappiness at palayain ang malinis na memory pages",
        "saved" to "Na-save ang configuration ng display: %s",
        "reverted" to "Ibinalik ang display sa factory resolution.",
        "warning" to "Ang pag-freeze ng app na nakakonekta sa mga system service ay maaaring makapagpatigil sa mga dependent app. Maaari mo itong ibalik anumang oras gamit ang button na Ibalik."
    ),
    "vi" to mapOf(
        "banner" to "HỆ THỐNG, MẠNG & ÂM THANH • Điều khiển nâng cao",
        "guide" to "Thay đổi Độ phân giải/DPI có bộ đếm tự hoàn tác sau 15 giây. Các gói lõi Android được bảo vệ khỏi Debloater để tránh lỗi khởi động.",
        "display" to "Độ phân giải & DPI tùy chỉnh (Tự hoàn tác 15s)",
        "displayHint" to "Thay đổi kích thước và mật độ màn hình có bảo vệ tự hoàn tác",
        "invalid" to "Giá trị Độ phân giải/DPI nằm ngoài phạm vi an toàn!",
        "apply" to "Áp dụng DPI/Độ phân giải",
        "factory" to "Đã khôi phục kích thước và mật độ màn hình về mặc định.",
        "reset" to "Khôi phục mặc định",
        "debloat" to "Debloater thông minh, Đóng băng & Tường lửa ứng dụng",
        "debloatHint" to "Quản lý bloatware, đóng băng ứng dụng và kiểm soát truy cập mạng từng ứng dụng",
        "searchApp" to "Tìm ứng dụng hoặc nhập tên gói...",
        "protected" to "ĐÃ CHẶN: Gói hệ thống cốt lõi được bảo vệ!",
        "doze" to "Deep Doze, Dọn bộ nhớ đệm & Trạng thái pin",
        "dozeHint" to "Ép chế độ nghỉ Doze, dọn bộ nhớ đệm và kiểm tra trạng thái pin",
        "cache" to "Đã dọn toàn bộ bộ nhớ đệm ứng dụng!",
        "dns" to "Chặn quảng cáo Private DNS & Cài đặt 5G/LTE",
        "dnsHint" to "Chặn quảng cáo qua DNS không cần VPN và mở RadioInfo",
        "radioOpening" to "Đang mở menu 5G/LTE RadioInfo ẩn...",
        "radio" to "Mở 5G/LTE RadioInfo ẩn",
        "audio" to "SonicPulse EQ & Kiểm soát quyền riêng tư cảm biến",
        "audioHint" to "Cấu hình EQ tiếng bước chân FPS và tắt/bật camera/mic toàn hệ thống",
        "camera" to "Tắt cảm biến Camera toàn hệ thống",
        "microphone" to "Tắt cảm biến Micro toàn hệ thống",
        "swapHint" to "Tinh chỉnh swappiness nhân và giải phóng trang bộ nhớ",
        "saved" to "Đã lưu cấu hình màn hình: %s",
        "reverted" to "Đã hoàn tác màn hình về độ phân giải gốc.",
        "warning" to "Đóng băng ứng dụng liên kết với dịch vụ hệ thống có thể làm dừng các ứng dụng phụ thuộc. Bạn có thể khôi phục bất kỳ lúc nào bằng nút Khôi phục."
    ),
    "id" to mapOf(
        "banner" to "SYSTEM, NETWORK & AUDIO • Kontrol Tingkat Lanjut",
        "guide" to "Perubahan Resolusi/DPI dilindungi timer Auto-Revert 15 detik agar layar tidak terkunci. Paket inti Android dikunci otomatis dari Smart Debloater demi mencegah bootloop.",
        "display" to "Custom Resolution & DPI (15s Auto-Revert)",
        "displayHint" to "Ubah skala layar & kepadatan piksel dengan perlindungan mundur otomatis",
        "invalid" to "Nilai Resolusi/DPI di luar batas aman!",
        "apply" to "Terapkan DPI/Res",
        "factory" to "Resolusi & DPI dikembalikan ke pabrik.",
        "reset" to "Reset Pabrik",
        "debloat" to "Smart Debloater, Freezer & App Firewall",
        "debloatHint" to "Kelola bloatware, bekukan aplikasi, & blokir internet per-aplikasi",
        "searchApp" to "Cari aplikasi atau ketik package...",
        "protected" to "DIBLOKIR: Paket inti sistem dilindungi!",
        "doze" to "Deep Doze, Cache Cleaner & Battery Spoofer",
        "dozeHint" to "Hemat baterai ekstrem, bersihkan cache & simulasi status baterai",
        "cache" to "Cache seluruh aplikasi dibersihkan!",
        "dns" to "Private DNS AdBlocker & 5G/LTE Band Lock",
        "dnsHint" to "Blokir iklan sistem tanpa VPN & buka menu tersembunyi RadioInfo",
        "radioOpening" to "Membuka menu tersembunyi 5G/LTE RadioInfo...",
        "radio" to "Buka Secret 5G / LTE Only (RadioInfo)",
        "audio" to "SonicPulse EQ & Hardware Privacy Kill Switch",
        "audioHint" to "Profil audio langkah kaki (FPS) & blokir Kamera/Mikrofon global",
        "camera" to "Matikan Sensor Kamera Global",
        "microphone" to "Matikan Sensor Mikrofon Global",
        "swapHint" to "Atur swappiness kernel & bersihkan halaman memori",
        "saved" to "Konfigurasi layar disimpan: %s",
        "reverted" to "Layar otomatis dikembalikan ke resolusi pabrik.",
        "warning" to "Membekukan aplikasi yang terhubung dengan layanan sistem dapat menyebabkan aplikasi lain berhenti. Anda bisa memulihkannya kapan saja dengan tombol Restore."
    )
)

private val SYS_NET_EXTRA = mapOf(
    "ja" to mapOf(
        "width" to "幅", "height" to "高さ", "protectedLabel" to "保護中",
        "freeze" to "凍結", "restoreApp" to "復元", "blockNet" to "通信を遮断",
        "frozen" to "無効化しました: %s", "restoredApp" to "復元しました: %s", "networkBlocked" to "通信を遮断しました: %s",
        "forceDeep" to "Doze を強制", "dozeOn" to "Deep Doze の強制アイドルを有効にしました。", "trimAll" to "全キャッシュを削除",
        "fakeBattery" to "バッテリー残量をテスト: %s%%", "spoofed" to "バッテリー残量をテスト設定: %s%%",
        "batteryReset" to "バッテリー情報を実機の値に戻しました。", "dnsSelected" to "Private DNS: %s", "eqSelected" to "SonicPulse EQ: %s",
        "zramTitle" to "ZRAM と仮想スワップ最適化 (Root UID 0)", "gamingZram" to "ゲーム用 ZRAM (20)", "default60" to "既定 (60)",
        "zramApplied" to "ZRAM swappiness を 20 に設定し、キャッシュを削除しました (Root)。", "zramReset" to "ZRAM swappiness を 60 に戻しました。",
        "dnsAuto" to "オフ / 自動", "eqFootstep" to "FPS 足音", "eqBass" to "重低音", "eqVocal" to "クリア音声",
        "camOff" to "カメラセンサーを無効にしました", "camOn" to "カメラセンサーを有効にしました",
        "micOff" to "マイクセンサーを無効にしました", "micOn" to "マイクセンサーを有効にしました",
        "cmdFailed" to "コマンドに失敗しました。Shizuku 権限とログを確認してください。"
    ),
    "zh" to mapOf(
        "width" to "宽度", "height" to "高度", "protectedLabel" to "已保护",
        "freeze" to "冻结", "restoreApp" to "恢复", "blockNet" to "阻止联网",
        "frozen" to "已冻结：%s", "restoredApp" to "已恢复：%s", "networkBlocked" to "已阻止联网：%s",
        "forceDeep" to "强制深度休眠", "dozeOn" to "已启用深度休眠强制待机！", "trimAll" to "清理全部缓存",
        "fakeBattery" to "模拟电池电量：%s%%", "spoofed" to "已模拟电池电量：%s%%",
        "batteryReset" to "电池状态已恢复为硬件实际值。", "dnsSelected" to "Private DNS：%s", "eqSelected" to "SonicPulse 均衡器：%s",
        "zramTitle" to "ZRAM 与虚拟交换优化（Root UID 0）", "gamingZram" to "游戏 ZRAM (20)", "default60" to "默认 (60)",
        "zramApplied" to "已设置 ZRAM swappiness=20 并清理缓存（Root）！", "zramReset" to "ZRAM swappiness 已恢复为 60。",
        "dnsAuto" to "关闭 / 自动", "eqFootstep" to "FPS 脚步声", "eqBass" to "重低音", "eqVocal" to "清晰人声",
        "camOff" to "摄像头传感器已禁用", "camOn" to "摄像头传感器已启用",
        "micOff" to "麦克风传感器已禁用", "micOn" to "麦克风传感器已启用",
        "cmdFailed" to "命令执行失败。请检查 Shizuku 权限和日志。"
    ),
    "es" to mapOf(
        "width" to "Ancho", "height" to "Alto", "protectedLabel" to "PROTEGIDO",
        "freeze" to "Congelar", "restoreApp" to "Restaurar", "blockNet" to "Bloquear red",
        "frozen" to "Desactivada: %s", "restoredApp" to "Restaurada: %s", "networkBlocked" to "Red bloqueada para: %s",
        "forceDeep" to "Forzar reposo profundo", "dozeOn" to "Reposo profundo forzado activado.", "trimAll" to "Limpiar toda la caché",
        "fakeBattery" to "Nivel de batería simulado: %s%%", "spoofed" to "Nivel de batería simulado: %s%%",
        "batteryReset" to "Estado de batería restaurado al valor real del hardware.", "dnsSelected" to "DNS privado: %s", "eqSelected" to "SonicPulse EQ: %s",
        "zramTitle" to "Optimizador ZRAM y Swap virtual (Root UID 0)", "gamingZram" to "ZRAM para juegos (20)", "default60" to "Predeterminado (60)",
        "zramApplied" to "Swappiness ZRAM=20 y caché limpiada (Root).", "zramReset" to "Swappiness ZRAM restaurado a 60.",
        "dnsAuto" to "Desactivado / Auto", "eqFootstep" to "Pasos FPS", "eqBass" to "Graves profundos", "eqVocal" to "Voz clara",
        "camOff" to "Sensor de cámara DESACTIVADO", "camOn" to "Sensor de cámara ACTIVADO",
        "micOff" to "Sensor de micrófono DESACTIVADO", "micOn" to "Sensor de micrófono ACTIVADO",
        "cmdFailed" to "Error al ejecutar el comando. Comprueba Shizuku y los registros."
    ),
    "pt" to mapOf(
        "width" to "Largura", "height" to "Altura", "protectedLabel" to "PROTEGIDO",
        "freeze" to "Congelar", "restoreApp" to "Restaurar", "blockNet" to "Bloquear rede",
        "frozen" to "Desativado: %s", "restoredApp" to "Restaurado: %s", "networkBlocked" to "Rede bloqueada para: %s",
        "forceDeep" to "Forçar repouso profundo", "dozeOn" to "Repouso profundo forçado ativado.", "trimAll" to "Limpar todo o cache",
        "fakeBattery" to "Nível de bateria simulado: %s%%", "spoofed" to "Nível de bateria simulado: %s%%",
        "batteryReset" to "Estado da bateria restaurado ao valor real do hardware.", "dnsSelected" to "DNS privado: %s", "eqSelected" to "SonicPulse EQ: %s",
        "zramTitle" to "Otimizador ZRAM e Swap virtual (Root UID 0)", "gamingZram" to "ZRAM para jogos (20)", "default60" to "Padrão (60)",
        "zramApplied" to "Swappiness ZRAM=20 e cache limpo (Root).", "zramReset" to "Swappiness ZRAM restaurado para 60.",
        "dnsAuto" to "Desligado / Auto", "eqFootstep" to "Passos FPS", "eqBass" to "Graves intensos", "eqVocal" to "Voz nítida",
        "camOff" to "Sensor da câmera DESATIVADO", "camOn" to "Sensor da câmera ATIVADO",
        "micOff" to "Sensor do microfone DESATIVADO", "micOn" to "Sensor do microfone ATIVADO",
        "cmdFailed" to "Falha no comando. Verifique o acesso do Shizuku e os logs."
    ),
    "ru" to mapOf(
        "width" to "Ширина", "height" to "Высота", "protectedLabel" to "ЗАЩИЩЕНО",
        "freeze" to "Заморозить", "restoreApp" to "Восстановить", "blockNet" to "Блокировать сеть",
        "frozen" to "Отключено: %s", "restoredApp" to "Восстановлено: %s", "networkBlocked" to "Сеть заблокирована: %s",
        "forceDeep" to "Принудительный глубокий сон", "dozeOn" to "Принудительный глубокий сон включён.", "trimAll" to "Очистить весь кэш",
        "fakeBattery" to "Тестовый уровень батареи: %s%%", "spoofed" to "Установлен тестовый уровень батареи: %s%%",
        "batteryReset" to "Данные батареи возвращены к показаниям оборудования.", "dnsSelected" to "Private DNS: %s", "eqSelected" to "SonicPulse EQ: %s",
        "zramTitle" to "Оптимизация ZRAM и виртуального Swap (Root UID 0)", "gamingZram" to "ZRAM для игр (20)", "default60" to "По умолчанию (60)",
        "zramApplied" to "Swappiness ZRAM=20, кэш очищен (Root).", "zramReset" to "Swappiness ZRAM возвращён к 60.",
        "dnsAuto" to "Выкл / Авто", "eqFootstep" to "Шаги FPS", "eqBass" to "Глубокий бас", "eqVocal" to "Чёткий голос",
        "camOff" to "Датчик камеры ОТКЛЮЧЁН", "camOn" to "Датчик камеры ВКЛЮЧЁН",
        "micOff" to "Датчик микрофона ОТКЛЮЧЁН", "micOn" to "Датчик микрофона ВКЛЮЧЁН",
        "cmdFailed" to "Сбой команды. Проверьте доступ Shizuku и журнал."
    ),
    "en" to mapOf(
        "width" to "Width", "height" to "Height", "protectedLabel" to "PROTECTED",
        "freeze" to "Freeze", "restoreApp" to "Restore", "blockNet" to "Block Net",
        "frozen" to "Frozen: %s", "restoredApp" to "Restored: %s", "networkBlocked" to "Network blocked for: %s",
        "forceDeep" to "Force Deep Doze", "dozeOn" to "Deep Doze Force-Idle enabled.", "trimAll" to "Trim All Cache",
        "fakeBattery" to "Fake Battery Level: %s%%", "spoofed" to "Battery level spoofed: %s%%",
        "batteryReset" to "Battery telemetry reset to real hardware.", "dnsSelected" to "Private DNS: %s", "eqSelected" to "SonicPulse EQ: %s",
        "zramTitle" to "ZRAM & Virtual Swap Optimizer (Root UID 0)", "gamingZram" to "Gaming ZRAM (20)", "default60" to "Default (60)",
        "zramApplied" to "ZRAM swappiness set to 20 and cache cleared (Root).", "zramReset" to "ZRAM swappiness restored to 60.",
        "dnsAuto" to "Off / Auto", "eqFootstep" to "FPS Footstep", "eqBass" to "Deep Bass", "eqVocal" to "Clear Voice",
        "camOff" to "Camera Sensor DISABLED", "camOn" to "Camera Sensor ENABLED",
        "micOff" to "Microphone Sensor DISABLED", "micOn" to "Microphone Sensor ENABLED",
        "cmdFailed" to "Command failed. Check Shizuku access and Logs."
    ),
    "fil" to mapOf(
        "width" to "Lapad", "height" to "Taas", "protectedLabel" to "PROTEKTADO",
        "freeze" to "I-freeze", "restoreApp" to "Ibalik", "blockNet" to "I-block ang Net",
        "frozen" to "Na-freeze: %s", "restoredApp" to "Naibalik: %s", "networkBlocked" to "Na-block ang network para sa: %s",
        "forceDeep" to "Ipilit ang Deep Doze", "dozeOn" to "Naka-enable ang Deep Doze Force-Idle.", "trimAll" to "Linisin Lahat ng Cache",
        "fakeBattery" to "Test na Antas ng Baterya: %s%%", "spoofed" to "Antas ng baterya itinakda sa: %s%%",
        "batteryReset" to "Naibalik sa tunay na hardware ang telemetriya ng baterya.", "dnsSelected" to "Private DNS: %s", "eqSelected" to "SonicPulse EQ: %s",
        "zramTitle" to "ZRAM at Virtual Swap Optimizer (Root UID 0)", "gamingZram" to "Gaming ZRAM (20)", "default60" to "Default (60)",
        "zramApplied" to "Itinakda ang ZRAM swappiness sa 20 at nilinis ang cache (Root).", "zramReset" to "Ibinalik sa 60 ang ZRAM swappiness.",
        "dnsAuto" to "Off / Auto", "eqFootstep" to "FPS Footstep", "eqBass" to "Malalim na Bass", "eqVocal" to "Malinaw na Boses",
        "camOff" to "Naka-DISABLE ang Camera Sensor", "camOn" to "Naka-ENABLE ang Camera Sensor",
        "micOff" to "Naka-DISABLE ang Microphone Sensor", "micOn" to "Naka-ENABLE ang Microphone Sensor",
        "cmdFailed" to "Nabigo ang utos. Suriin ang access ng Shizuku at Logs."
    ),
    "vi" to mapOf(
        "width" to "Rộng", "height" to "Cao", "protectedLabel" to "ĐƯỢC BẢO VỆ",
        "freeze" to "Đóng băng", "restoreApp" to "Khôi phục", "blockNet" to "Chặn mạng",
        "frozen" to "Đã đóng băng: %s", "restoredApp" to "Đã khôi phục: %s", "networkBlocked" to "Đã chặn mạng cho: %s",
        "forceDeep" to "Ép Deep Doze", "dozeOn" to "Đã bật Deep Doze Force-Idle.", "trimAll" to "Dọn sạch Cache",
        "fakeBattery" to "Mức pin thử nghiệm: %s%%", "spoofed" to "Đã đặt mức pin thử nghiệm: %s%%",
        "batteryReset" to "Đã khôi phục dữ liệu pin về phần cứng thật.", "dnsSelected" to "Private DNS: %s", "eqSelected" to "SonicPulse EQ: %s",
        "zramTitle" to "Tối ưu ZRAM & Swap ảo (Root UID 0)", "gamingZram" to "ZRAM Gaming (20)", "default60" to "Mặc định (60)",
        "zramApplied" to "Đã đặt ZRAM swappiness=20 và dọn cache (Root).", "zramReset" to "Đã khôi phục ZRAM swappiness về 60.",
        "dnsAuto" to "Tắt / Tự động", "eqFootstep" to "Bước chân FPS", "eqBass" to "Âm trầm sâu", "eqVocal" to "Giọng rõ nét",
        "camOff" to "Đã TẮT cảm biến Camera", "camOn" to "Đã BẬT cảm biến Camera",
        "micOff" to "Đã TẮT cảm biến Micro", "micOn" to "Đã BẬT cảm biến Micro",
        "cmdFailed" to "Lệnh thất bại. Hãy kiểm tra quyền Shizuku và Nhật ký."
    ),
    "id" to mapOf(
        "width" to "Lebar", "height" to "Tinggi", "protectedLabel" to "DILINDUNGI",
        "freeze" to "Bekukan", "restoreApp" to "Pulihkan", "blockNet" to "Blokir Net",
        "frozen" to "Dibekukan: %s", "restoredApp" to "Dipulihkan: %s", "networkBlocked" to "Jaringan diblokir untuk: %s",
        "forceDeep" to "Paksa Deep Doze", "dozeOn" to "Deep Doze Force-Idle diaktifkan!", "trimAll" to "Bersihkan Semua Cache",
        "fakeBattery" to "Simulasi Level Baterai: %s%%", "spoofed" to "Level baterai disimulasikan: %s%%",
        "batteryReset" to "Telemetri baterai dikembalikan ke perangkat keras.", "dnsSelected" to "Private DNS: %s", "eqSelected" to "SonicPulse EQ: %s",
        "zramTitle" to "ZRAM & Virtual Swap Optimizer (Root UID 0)", "gamingZram" to "Gaming ZRAM (20)", "default60" to "Default (60)",
        "zramApplied" to "ZRAM Swappiness=20 & Cache dibersihkan (Root)!", "zramReset" to "ZRAM Swappiness dikembalikan ke 60.",
        "dnsAuto" to "Mati / Otomatis", "eqFootstep" to "FPS Footstep", "eqBass" to "Deep Bass", "eqVocal" to "Suara Jernih",
        "camOff" to "Sensor Kamera DIMATIKAN", "camOn" to "Sensor Kamera DIAKTIFKAN",
        "micOff" to "Sensor Mikrofon DIMATIKAN", "micOn" to "Sensor Mikrofon DIAKTIFKAN",
        "cmdFailed" to "Perintah gagal. Periksa akses Shizuku dan tab Logs."
    )
)

private fun sysNetText(langCode: String, key: String, vararg args: Any): String {
    val template = SYS_NET_COPY[langCode]?.get(key) ?: SYS_NET_EXTRA[langCode]?.getValue(key)
        ?: SYS_NET_COPY.getValue("en")[key] ?: SYS_NET_EXTRA.getValue("en").getValue(key)
    return args.fold(template.replace("%s%%", "%s%")) { text, arg ->
        text.replaceFirst("%s", arg.toString())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemNetScreen(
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

    val isRootUid0 = remember {
        runCatching {
            Runtime.getRuntime().exec(arrayOf("su", "-c", "id -u")).inputStream.bufferedReader().readText().trim() == "0"
        }.getOrDefault(false)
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

    // 1. Custom Resolution & DPI
    var customWidth by remember { mutableStateOf("1080") }
    var customHeight by remember { mutableStateOf("2400") }
    var customDpi by remember { mutableStateOf("420") }
    var pendingAutoRevertSummary by remember { mutableStateOf<String?>(null) }

    // 2. Smart Debloater & No-Root Firewall
    var appQuery by remember { mutableStateOf("") }
    var selectedPkg by remember { mutableStateOf("") }
    var pendingDebloatAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    // 3. Battery & Thermal
    var spoofBatteryPct by remember { mutableIntStateOf(100) }

    // 4. Private DNS
    var activeDnsHost by remember {
        mutableStateOf(prefs.getString("vg_net_dns", "default") ?: "default")
    }

    // 5. Camera & Mic Privacy Kill Switch
    var camBlocked by remember { mutableStateOf(prefs.getBoolean("vg_priv_cam_off", false)) }
    var micBlocked by remember { mutableStateOf(prefs.getBoolean("vg_priv_mic_off", false)) }

    // 6. SonicPulse EQ & Bluetooth Codec
    var selectedAudioPreset by remember { mutableStateOf("FOOTSTEP") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = sysNetText(effLang, "banner"),
            guideText = sysNetText(effLang, "guide")
        )

        // 1. CUSTOM RESOLUTION & DPI CHANGER (AUTO-REVERT 15 DETIK)
        SysSectionCard(
            icon = Icons.Rounded.Settings,
            title = sysNetText(effLang, "display"),
            subtitle = sysNetText(effLang, "displayHint")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = customWidth,
                    onValueChange = { customWidth = it.filter { c -> c.isDigit() } },
                    singleLine = true,
                    label = { Text(sysNetText(effLang, "width"), fontSize = 10.sp) },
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
                    value = customHeight,
                    onValueChange = { customHeight = it.filter { c -> c.isDigit() } },
                    singleLine = true,
                    label = { Text(sysNetText(effLang, "height"), fontSize = 10.sp) },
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
                    value = customDpi,
                    onValueChange = { customDpi = it.filter { c -> c.isDigit() } },
                    singleLine = true,
                    label = { Text("DPI", fontSize = 10.sp) },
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

            // Preset cepat Resolusi/DPI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("720p Lite", "720x1600", "320"),
                    Triple("1080p Crisp", "1080x2400", "440"),
                    Triple("Compact 480", "1080x2400", "480")
                ).forEach { (label, res, dpi) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .clickable {
                                val parts = res.split("x")
                                customWidth = parts[0]
                                customHeight = parts[1]
                                customDpi = dpi
                            }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = colors.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val w = customWidth.toIntOrNull() ?: 0
                        val h = customHeight.toIntOrNull() ?: 0
                        val d = customDpi.toIntOrNull() ?: 0
                        if (w !in 480..2560 || h !in 800..4096 || d !in 160..720) {
onNotify(sysNetText(effLang, "invalid"))
return@Button
}
val okSize = backend.runShellCommand("wm size ${w}x${h}")
val okDensity = backend.runShellCommand("wm density $d")
if (okSize || okDensity) {
pendingAutoRevertSummary = "${w}x${h} @ ${d} DPI"
} else {
onNotify(sysNetText(effLang, "cmdFailed"))
}
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(
text = sysNetText(effLang, "apply"),
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
Button(
onClick = {
val ok = backend.runShellCommand("wm size reset") || backend.runShellCommand("wm density reset")
if (ok) {
onNotify(sysNetText(effLang, "factory"))
} else {
onNotify(sysNetText(effLang, "cmdFailed"))
}
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.08f),
contentColor = colors.text
)
) {
Text(
text = sysNetText(effLang, "reset"),
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
// 2. SMART DEBLOATER, FREEZER & NO-ROOT APP FIREWALL
SysSectionCard(
icon = Icons.Rounded.Warning,
title = sysNetText(effLang, "debloat"),
subtitle = sysNetText(effLang, "debloatHint")
) {
OutlinedTextField(
value = appQuery,
onValueChange = { appQuery = it },
singleLine = true,
placeholder = {
Text(
text = sysNetText(effLang, "searchApp"),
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
val matchedApps = remember(userAppsList, appQuery) {
val q = appQuery.trim().lowercase()
if (q.isEmpty()) userAppsList.take(4)
else userAppsList.filter { (label, pkg) ->
label.lowercase().contains(q) || pkg.lowercase().contains(q)
}.take(5)
}
Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
matchedApps.forEach { (label, pkg) ->
val protected = VanguardSafetyWhitelist.isProtectedPackage(pkg)
val isSelected = selectedPkg == pkg
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(
if (isSelected) colors.accent.copy(alpha = 0.16f)
else Color.White.copy(alpha = 0.03f)
)
.border(
1.dp,
if (isSelected) colors.accent else Color.Transparent,
RoundedCornerShape(10.dp)
)
.clickable { selectedPkg = pkg }
.padding(horizontal = 10.dp, vertical = 7.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(
text = label,
color = colors.text,
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
Text(
text = pkg,
color = colors.muted,
fontSize = 9.5.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
if (protected) {
Text(
text = sysNetText(effLang, "protectedLabel"),
color = colors.warn,
fontSize = 9.5.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
val activePkg = selectedPkg.ifBlank { appQuery.trim() }
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
Button(
onClick = {
if (activePkg.isEmpty()) return@Button
if (VanguardSafetyWhitelist.isProtectedPackage(activePkg)) {
onNotify(sysNetText(effLang, "protected"))
return@Button
}
pendingDebloatAction = "Freeze / Disable $activePkg" to {
val ok = backend.runShellCommand("pm disable-user --user 0 $activePkg")
onNotify(if (ok) sysNetText(effLang, "frozen", activePkg) else sysNetText(effLang, "cmdFailed"))
}
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.danger.copy(alpha = 0.2f),
contentColor = colors.danger
)
) {
Text(sysNetText(effLang, "freeze"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
Button(
onClick = {
if (activePkg.isEmpty()) return@Button
val ok = backend.runShellCommand("pm enable $activePkg") ||
backend.runShellCommand("cmd package install-existing --user 0 $activePkg")
onNotify(if (ok) sysNetText(effLang, "restoredApp", activePkg) else sysNetText(effLang, "cmdFailed"))
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.ok.copy(alpha = 0.18f),
contentColor = colors.ok
)
) {
Text(sysNetText(effLang, "restoreApp"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
Button(
onClick = {
if (activePkg.isEmpty()) return@Button
val ok = backend.runShellCommand("cmd connectivity set-package-networking-enabled false $activePkg")
onNotify(if (ok) sysNetText(effLang, "networkBlocked", activePkg) else sysNetText(effLang, "cmdFailed"))
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent.copy(alpha = 0.16f),
contentColor = colors.accent
)
) {
Text(sysNetText(effLang, "blockNet"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
}
}
// 3. DEEP DOZE, TRIM CACHE & BATTERY SPOOFER
SysSectionCard(
icon = Icons.Rounded.Refresh,
title = sysNetText(effLang, "doze"),
subtitle = sysNetText(effLang, "dozeHint")
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Button(
onClick = {
val ok = backend.runShellCommand("dumpsys deviceidle force-idle")
onNotify(if (ok) sysNetText(effLang, "dozeOn") else sysNetText(effLang, "cmdFailed"))
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent.copy(alpha = 0.16f),
contentColor = colors.accent
)
) {
Text(sysNetText(effLang, "forceDeep"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
Button(
onClick = {
val ok = backend.runShellCommand("pm trim-caches 999999999999")
onNotify(if (ok) sysNetText(effLang, "cache") else sysNetText(effLang, "cmdFailed"))
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.08f),
contentColor = colors.text
)
) {
Text(sysNetText(effLang, "trimAll"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = sysNetText(effLang, "fakeBattery", spoofBatteryPct),
color = colors.text,
fontSize = 11.5.sp,
fontWeight = FontWeight.SemiBold
)
Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
MiniChipBtn("Set $spoofBatteryPct%") {
val ok = backend.runShellCommand("dumpsys battery set level $spoofBatteryPct")
onNotify(if (ok) sysNetText(effLang, "spoofed", spoofBatteryPct) else sysNetText(effLang, "cmdFailed"))
}
MiniChipBtn("Reset") {
val ok = backend.runShellCommand("dumpsys battery reset")
onNotify(if (ok) sysNetText(effLang, "batteryReset") else sysNetText(effLang, "cmdFailed"))
}
}
}
Slider(
value = spoofBatteryPct.toFloat(),
onValueChange = { spoofBatteryPct = it.roundToInt().coerceIn(1, 100) },
valueRange = 1f..100f,
colors = SliderDefaults.colors(
thumbColor = colors.accent,
activeTrackColor = colors.accent
)
)
}
// 4. PRIVATE DNS ADBLOCKER & 5G/LTE RADIOINFO
SysSectionCard(
icon = Icons.Rounded.Settings,
title = sysNetText(effLang, "dns"),
subtitle = sysNetText(effLang, "dnsHint")
) {
FlowRow(
horizontalArrangement = Arrangement.spacedBy(6.dp),
verticalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf(
"default" to sysNetText(effLang, "dnsAuto"),
"adguard-dns.com" to "AdGuard DNS",
"one.one.one.one" to "Cloudflare 1.1.1.1",
"dns.quad9.net" to "Quad9 Security"
).forEach { (host, label) ->
val picked = activeDnsHost == host
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (picked) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) colors.accent else colors.cardBorder, RoundedCornerShape(8.dp))
.clickable {
val ok = if (host == "default") {
backend.runShellCommand("settings put global private_dns_mode opportunistic") &&
backend.runShellCommand("settings delete global private_dns_specifier")
} else {
backend.runShellCommand("settings put global private_dns_mode hostname") &&
backend.runShellCommand("settings put global private_dns_specifier $host")
}
if (ok) {
activeDnsHost = host
prefs.edit().putString("vg_net_dns", host).apply()
onNotify(sysNetText(effLang, "dnsSelected", label))
} else {
onNotify(sysNetText(effLang, "cmdFailed"))
}
}
.padding(horizontal = 10.dp, vertical = 6.dp)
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
Button(
onClick = {
val ok = backend.runShellCommand("am start -n com.android.phone/.settings.RadioInfo") ||
backend.runShellCommand("am start -n com.android.settings/.RadioInfo")
onNotify(if (ok) sysNetText(effLang, "radioOpening") else sysNetText(effLang, "cmdFailed"))
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color(0xFF1E293B),
contentColor = colors.accent
)
) {
Text(
text = sysNetText(effLang, "radio"),
fontSize = 11.5.sp,
fontWeight = FontWeight.Bold
)
}
}
// 5. SONICPULSE AUDIO EQ & PRIVACY SENSOR KILL SWITCH
SysSectionCard(
icon = Icons.Rounded.Lock,
title = sysNetText(effLang, "audio"),
subtitle = sysNetText(effLang, "audioHint")
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf(
"FOOTSTEP" to sysNetText(effLang, "eqFootstep"),
"BASS" to sysNetText(effLang, "eqBass"),
"VOCAL" to sysNetText(effLang, "eqVocal")
).forEach { (preset, label) ->
val picked = selectedAudioPreset == preset
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(8.dp))
.background(if (picked) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) colors.accent else colors.cardBorder, RoundedCornerShape(8.dp))
.clickable {
selectedAudioPreset = preset
prefs.edit().putString("vg_audio_eq_preset", preset).apply()
context.sendBroadcast(
Intent("com.lightkrusher.vanguard.UPDATE_AUDIO_EQ").setPackage(context.packageName)
)
onNotify(sysNetText(effLang, "eqSelected", label))
}
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(label, color = if (picked) colors.accent else colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
}
}
}
// Camera Kill Switch
SysToggleRow(
title = sysNetText(effLang, "camera"),
desc = "cmd sensor_privacy enable 0 camera",
checked = camBlocked,
onCheckedChange = { off ->
val action = if (off) "enable" else "disable"
if (backend.runShellCommand("cmd sensor_privacy $action 0 camera")) {
camBlocked = off
prefs.edit().putBoolean("vg_priv_cam_off", off).apply()
onNotify(sysNetText(effLang, if (off) "camOff" else "camOn"))
} else {
onNotify(sysNetText(effLang, "cmdFailed"))
}
}
)
// Mic Kill Switch
SysToggleRow(
title = sysNetText(effLang, "microphone"),
desc = "cmd sensor_privacy enable 0 microphone",
checked = micBlocked,
onCheckedChange = { off ->
val action = if (off) "enable" else "disable"
if (backend.runShellCommand("cmd sensor_privacy $action 0 microphone")) {
micBlocked = off
prefs.edit().putBoolean("vg_priv_mic_off", off).apply()
onNotify(sysNetText(effLang, if (off) "micOff" else "micOn"))
} else {
onNotify(sysNetText(effLang, "cmdFailed"))
}
}
)
}
// 6. ZRAM / SWAP MANAGER (ROOT UID 0)
SysSectionCard(
icon = Icons.Rounded.Build,
title = sysNetText(effLang, "zramTitle"),
subtitle = sysNetText(effLang, "swapHint")
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Button(
onClick = {
val ok = backend.runShellCommand("sysctl -w vm.swappiness=20") &&
backend.runShellCommand("sync && echo 3 > /proc/sys/vm/drop_caches")
onNotify(if (ok) sysNetText(effLang, "zramApplied") else sysNetText(effLang, "cmdFailed"))
},
enabled = isRootUid0,
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = colors.accent,
contentColor = Color(0xFF040812)
)
) {
Text(sysNetText(effLang, "gamingZram"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
Button(
onClick = {
val ok = backend.runShellCommand("sysctl -w vm.swappiness=60")
onNotify(if (ok) sysNetText(effLang, "zramReset") else sysNetText(effLang, "cmdFailed"))
},
enabled = isRootUid0,
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(
containerColor = Color.White.copy(alpha = 0.08f),
contentColor = colors.text
)
) {
Text(sysNetText(effLang, "default60"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
}
}
}
}
// Lapisan 4A: Dialog Auto-Revert 15 Detik setelah ubah Resolusi/DPI
pendingAutoRevertSummary?.let { summary ->
AutoRevertResolutionDialog(
appliedSummary = summary,
langCode = effLang,
onKeepChanges = {
pendingAutoRevertSummary = null
onNotify(sysNetText(effLang, "saved").replace("%s", summary))
},
onRevertNow = {
backend.runShellCommand("wm size reset")
backend.runShellCommand("wm density reset")
pendingAutoRevertSummary = null
onNotify(sysNetText(effLang, "reverted"))
}
)
}
// Lapisan 3: Dialog Konfirmasi Zona Bahaya untuk Freeze/Debloat
pendingDebloatAction?.let { (name, action) ->
HighRiskConfirmDialog(
featureName = name,
warningDetail = sysNetText(effLang, "warning"),
langCode = effLang,
onConfirm = action,
onDismiss = { pendingDebloatAction = null }
)
}
}
@Composable
private fun SysSectionCard(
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
private fun SysToggleRow(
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
fontSize = 10.sp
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
private fun MiniChipBtn(label: String, onClick: () -> Unit) {
val colors = LocalVanguardColors.current
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(colors.accent.copy(alpha = 0.16f))
.clickable { onClick() }
.padding(horizontal = 9.dp, vertical = 5.dp)
) {
Text(
text = label,
color = colors.accent,
fontSize = 10.5.sp,
fontWeight = FontWeight.Bold
)
}
}
