package com.lightkrusher.vanguard.ui.screens

import android.content.Context
import android.content.pm.ApplicationInfo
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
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
import com.lightkrusher.vanguard.i18n.resolveEffectiveLang
import com.lightkrusher.vanguard.ui.components.TabSafetyBanner
import com.lightkrusher.vanguard.ui.theme.LocalVanguardColors

private val XPOSED_COPY = mapOf(
    "ja" to mapOf(
        "missing" to "対象アプリのパッケージ名を入力または選択してください。",
        "banner" to "XPOSED-STYLE SHELL • Root 不要 (UID 2000)",
        "guide" to "システムや Zygisk を変更せず、ADB/Shizuku の正式な権限で Xposed 風の機能を実行します。",
        "target" to "対象アプリ",
        "targetHint" to "変更するアプリのパッケージを選択",
        "close" to "アプリ一覧を閉じる",
        "choose" to "インストール済みアプリから選択",
        "search" to "アプリ名を検索...",
        "pick" to "選択",
        "restricted" to "Android 13～16 の制限設定を解除し、AppOps 権限を付与",
        "unlock" to "制限を解除",
        "locale" to "アプリ別言語・セキュリティ・複製",
        "localeHint" to "アプリ別言語、画面録画権限、複製プロフィールを管理",
        "clone" to "アプリを複製",
        "apk" to "旧バージョン APK のインストールやダウングレード",
        "install" to "APK をインストール / ダウングレード",
        "mock" to "AppOps で仮の位置情報を許可",
        "mockAllow" to "仮の位置情報を許可"
    ),
    "zh" to mapOf(
        "missing" to "请输入或选择目标应用的软件包名。",
        "banner" to "XPOSED 风格 Shell • 无需 Root (UID 2000)",
        "guide" to "使用 ADB/Shizuku 正式授权运行 Xposed 风格功能，不修改系统或 Zygisk。",
        "target" to "目标应用",
        "targetHint" to "选择要修改的应用包名",
        "close" to "关闭应用列表",
        "choose" to "从已安装应用中选择",
        "search" to "搜索应用名称...",
        "pick" to "选择",
        "restricted" to "解除 Android 13–16 的受限设置并自动授予 AppOps 权限",
        "unlock" to "解除限制",
        "locale" to "应用语言、安全权限与应用克隆",
        "localeHint" to "设置单应用语言、录屏权限和克隆配置",
        "clone" to "克隆应用",
        "apk" to "安装旧版 APK 或降级应用版本",
        "install" to "安装 / 降级 APK",
        "mock" to "通过 AppOps 授权模拟位置",
        "mockAllow" to "授权模拟位置"
    ),
    "es" to mapOf(
        "missing" to "Introduce o selecciona primero el paquete de la aplicación.",
        "banner" to "SHELL estilo XPOSED • Sin Root (UID 2000)",
        "guide" to "Ejecuta funciones tipo Xposed con permisos oficiales de ADB/Shizuku, sin modificar el sistema ni Zygisk.",
        "target" to "Aplicación objetivo",
        "targetHint" to "Selecciona el paquete que quieres modificar",
        "close" to "Cerrar lista de aplicaciones",
        "choose" to "Elegir aplicación instalada",
        "search" to "Buscar aplicación...",
        "pick" to "ELEGIR",
        "restricted" to "Desbloquea ajustes restringidos de Android 13–16 y concede AppOps",
        "unlock" to "Desbloquear restricciones",
        "locale" to "Idioma por aplicación, seguridad y clonación",
        "localeHint" to "Configura idioma, grabación de pantalla y perfil clonado",
        "clone" to "Clonar aplicación",
        "apk" to "Instala APK antiguos o degrada la versión",
        "install" to "Instalar / degradar APK",
        "mock" to "Autoriza la ubicación simulada mediante AppOps",
        "mockAllow" to "Autorizar ubicación simulada"
    ),
    "pt" to mapOf(
        "missing" to "Digite ou selecione o pacote do aplicativo de destino.",
        "banner" to "SHELL estilo XPOSED • Sem Root (UID 2000)",
        "guide" to "Executa recursos no estilo Xposed com permissões oficiais ADB/Shizuku, sem modificar o sistema ou Zygisk.",
        "target" to "Aplicativo de destino",
        "targetHint" to "Selecione o pacote do aplicativo que será modificado",
        "close" to "Fechar lista de aplicativos",
        "choose" to "Escolher aplicativo instalado",
        "search" to "Buscar aplicativo...",
        "pick" to "ESCOLHER",
        "restricted" to "Desbloqueia configurações restritas do Android 13–16 e concede AppOps",
        "unlock" to "Desbloquear restrições",
        "locale" to "Idioma por aplicativo, segurança e clonagem",
        "localeHint" to "Configure idioma, gravação de tela e perfil clonado",
        "clone" to "Clonar aplicativo",
        "apk" to "Instale APKs antigos ou reverta a versão",
        "install" to "Instalar / rebaixar APK",
        "mock" to "Autoriza localização simulada via AppOps",
        "mockAllow" to "Autorizar localização simulada"
    ),
    "ru" to mapOf(
        "missing" to "Введите или выберите имя пакета целевого приложения.",
        "banner" to "SHELL в стиле XPOSED • Без Root (UID 2000)",
        "guide" to "Запускает функции в стиле Xposed с официальными правами ADB/Shizuku без изменения системы и Zygisk.",
        "target" to "Целевое приложение",
        "targetHint" to "Выберите пакет приложения для настройки",
        "close" to "Закрыть список приложений",
        "choose" to "Выбрать установленное приложение",
        "search" to "Поиск приложения...",
        "pick" to "ВЫБРАТЬ",
        "restricted" to "Снимает ограничения Android 13–16 и выдаёт разрешения AppOps",
        "unlock" to "Снять ограничения",
        "locale" to "Язык приложения, безопасность и клонирование",
        "localeHint" to "Настройте язык, запись экрана и профиль клона",
        "clone" to "Клонировать приложение",
        "apk" to "Установить старый APK или откатить версию",
        "install" to "Установить / откатить APK",
        "mock" to "Разрешить фиктивное местоположение через AppOps",
        "mockAllow" to "Разрешить фиктивное местоположение"
    ),
    "en" to mapOf(
        "missing" to "Enter or select the target app package first.",
        "banner" to "XPOSED-STYLE SHELL • No Root (UID 2000)",
        "guide" to "Runs Xposed-style features with official ADB/Shizuku access without modifying the system or Zygisk.",
        "target" to "Target Application",
        "targetHint" to "Select the app package to modify",
        "close" to "Close App List",
        "choose" to "Pick Installed App",
        "search" to "Search app name...",
        "pick" to "PICK",
        "restricted" to "Unlock Android 13–16 restricted settings and auto-grant AppOps",
        "unlock" to "Unlock Restricted",
        "locale" to "Per-App Locale, Secure Access & Cloner",
        "localeHint" to "Set per-app language, screen-record access, and clone profile",
        "clone" to "Clone App",
        "apk" to "Install older APKs or downgrade app versions",
        "install" to "Install / Downgrade APK",
        "mock" to "Authorize mock location through AppOps",
        "mockAllow" to "Authorize Mock Location"
    ),
    "fil" to mapOf(
        "missing" to "Ilagay o piliin muna ang package ng target app.",
        "banner" to "XPOSED-STYLE SHELL • Walang Root (UID 2000)",
        "guide" to "Nagpapatakbo ng mga feature na ala-Xposed gamit ang opisyal na ADB/Shizuku access nang hindi binabago ang system o Zygisk.",
        "target" to "Target na Application",
        "targetHint" to "Piliin ang app package na babaguhin",
        "close" to "Isara ang Listahan ng App",
        "choose" to "Pumili ng Naka-install na App",
        "search" to "Maghanap ng pangalan ng app...",
        "pick" to "PILIIN",
        "restricted" to "I-unlock ang restricted settings ng Android 13–16 at awtomatikong ibigay ang AppOps",
        "unlock" to "I-unlock ang Restricted",
        "locale" to "Wika ng Bawat App, Secure Access at Cloner",
        "localeHint" to "Magtakda ng wika ng bawat app, pahintulot sa screen-record, at clone profile",
        "clone" to "I-clone ang App",
        "apk" to "Mag-install ng mas lumang APK o i-downgrade ang bersyon ng app",
        "install" to "I-install / I-downgrade ang APK",
        "mock" to "Pahintulutan ang mock location sa pamamagitan ng AppOps",
        "mockAllow" to "Pahintulutan ang Mock Location"
    ),
    "vi" to mapOf(
        "missing" to "Vui lòng nhập hoặc chọn gói ứng dụng mục tiêu trước.",
        "banner" to "XPOSED-STYLE SHELL • Không cần Root (UID 2000)",
        "guide" to "Chạy các tính năng kiểu Xposed bằng quyền ADB/Shizuku chính thức mà không chỉnh sửa hệ thống hay Zygisk.",
        "target" to "Ứng dụng mục tiêu",
        "targetHint" to "Chọn gói ứng dụng cần chỉnh sửa",
        "close" to "Đóng danh sách ứng dụng",
        "choose" to "Chọn ứng dụng đã cài đặt",
        "search" to "Tìm tên ứng dụng...",
        "pick" to "CHỌN",
        "restricted" to "Mở khóa cài đặt hạn chế Android 13–16 và tự động cấp quyền AppOps",
        "unlock" to "Mở khóa hạn chế",
        "locale" to "Ngôn ngữ từng ứng dụng, bảo mật & nhân bản",
        "localeHint" to "Đặt ngôn ngữ riêng, quyền quay màn hình và hồ sơ nhân bản",
        "clone" to "Nhân bản ứng dụng",
        "apk" to "Cài đặt APK cũ hơn hoặc hạ cấp phiên bản ứng dụng",
        "install" to "Cài đặt / Hạ cấp APK",
        "mock" to "Cấp quyền vị trí giả qua AppOps",
        "mockAllow" to "Cấp quyền Mock Location"
    ),
    "id" to mapOf(
        "missing" to "Masukkan atau pilih package aplikasi target dulu!",
        "banner" to "XPOSED-STYLE SHELL • Tanpa Root (UID 2000)",
        "guide" to "Menjalankan fitur ala modul Xposed menggunakan hak akses resmi ADB/Shizuku tanpa memodifikasi sistem atau Zygisk.",
        "target" to "Aplikasi Target",
        "targetHint" to "Pilih paket aplikasi yang akan dimodifikasi",
        "close" to "Tutup Daftar Aplikasi",
        "choose" to "Pilih dari Aplikasi Terinstal",
        "search" to "Cari nama aplikasi...",
        "pick" to "PILIH",
        "restricted" to "Buka blokir izin Android 13–16 dan berikan izin AppOps otomatis",
        "unlock" to "Buka Restricted",
        "locale" to "Bahasa per aplikasi, keamanan, dan kloning",
        "localeHint" to "Atur bahasa aplikasi, izin rekam layar, dan profil kloning",
        "clone" to "Kloning Aplikasi",
        "apk" to "Instal APK lama atau turunkan versi aplikasi",
        "install" to "Instal / Downgrade APK",
        "mock" to "Otorisasi Mock Location melalui AppOps",
        "mockAllow" to "Aktifkan Izin Mock Location"
    )
)

private val XPOSED_EXTRA = mapOf(
    "ja" to mapOf(
        "targetNotify" to "対象: %s", "restrictedResult" to "制限付き設定を解除しました: %s", "grantResult" to "権限の一括付与: %s",
        "localeResult" to "アプリ言語 %s: %s", "localeFailed" to "言語を変更できませんでした。Shizuku の権限と Android のバージョンを確認してください。",
        "screenResult" to "画面録画 AppOps を許可: %s", "cloneResult" to "アプリ複製コマンド: %s", "cloneDone" to "アプリ複製コマンドを送信しました。",
        "installResult" to "APK インストールコマンド: %s", "grantButton" to "すべての権限を付与", "screenButton" to "画面録画を許可",
        "apkPath" to "APK ファイルのパス", "installerTitle" to "APK インストールとダウングレード",
        "restrictedTitle" to "制限付き設定の解除と権限の自動付与", "languagePrefix" to "言語: %s",
        "actionFailed" to "コマンドに失敗しました: %s。Shizuku の権限とログを確認してください。",
        "mockTitle" to "擬似 GPS と位置情報スプーファー",
        "mockSuccess" to "%s の仮の位置情報を許可しました (%s, %s)"
    ),
    "zh" to mapOf(
        "targetNotify" to "目标：%s", "restrictedResult" to "已解除受限设置：%s", "grantResult" to "权限批量授予结果：%s",
        "localeResult" to "应用语言 %s：%s", "localeFailed" to "无法更改语言。请检查 Shizuku 权限和 Android 版本。",
        "screenResult" to "已允许屏幕录制 AppOps：%s", "cloneResult" to "应用克隆命令：%s", "cloneDone" to "已发送应用克隆命令。",
        "installResult" to "APK 安装命令已发送：%s", "grantButton" to "授予所有权限", "screenButton" to "允许屏幕录制",
        "apkPath" to "APK 文件路径", "installerTitle" to "APK 安装与降级",
        "restrictedTitle" to "解除受限设置并自动授予权限", "languagePrefix" to "语言：%s",
        "actionFailed" to "命令执行失败：%s。请检查 Shizuku 权限和日志。",
        "mockTitle" to "模拟 GPS 与位置伪装",
        "mockSuccess" to "已为 %s 授权模拟位置 (%s, %s)"
    ),
    "es" to mapOf(
        "targetNotify" to "Objetivo: %s", "restrictedResult" to "Ajustes restringidos desbloqueados: %s", "grantResult" to "Resultado de permisos automáticos: %s",
        "localeResult" to "Idioma de %s: %s", "localeFailed" to "No se pudo cambiar el idioma. Comprueba Shizuku y la versión de Android.",
        "screenResult" to "AppOps de grabación permitidos: %s", "cloneResult" to "Comando de clonación: %s", "cloneDone" to "Comando de clonación enviado.",
        "installResult" to "Comando de instalación APK enviado: %s", "grantButton" to "Conceder todos los permisos", "screenButton" to "Permitir grabación de pantalla",
        "apkPath" to "Ruta del archivo APK", "installerTitle" to "Instalador y downgrade de APK",
        "restrictedTitle" to "Desbloqueo de ajustes y permisos automáticos", "languagePrefix" to "Idioma: %s",
        "actionFailed" to "Falló el comando para %s. Comprueba el acceso de Shizuku y los registros.",
        "mockTitle" to "GPS simulado y suplantación de ubicación",
        "mockSuccess" to "Ubicación simulada autorizada para %s (%s, %s)"
    ),
    "pt" to mapOf(
        "targetNotify" to "Alvo: %s", "restrictedResult" to "Configurações restritas liberadas: %s", "grantResult" to "Resultado da concessão automática: %s",
        "localeResult" to "Idioma de %s: %s", "localeFailed" to "Não foi possível alterar o idioma. Verifique o Shizuku e a versão do Android.",
        "screenResult" to "AppOps de gravação permitidos: %s", "cloneResult" to "Comando de clonagem: %s", "cloneDone" to "Comando de clonagem enviado.",
        "installResult" to "Comando de instalação APK enviado: %s", "grantButton" to "Conceder todas as permissões", "screenButton" to "Permitir gravação de tela",
        "apkPath" to "Caminho do arquivo APK", "installerTitle" to "Instalador e downgrade de APK",
        "restrictedTitle" to "Desbloqueio de configurações e permissões", "languagePrefix" to "Idioma: %s",
        "actionFailed" to "O comando falhou para %s. Verifique o acesso do Shizuku e os logs.",
        "mockTitle" to "GPS simulado e alteração de localização",
        "mockSuccess" to "Localização simulada autorizada para %s (%s, %s)"
    ),
    "ru" to mapOf(
        "targetNotify" to "Цель: %s", "restrictedResult" to "Ограниченные настройки разблокированы: %s", "grantResult" to "Результат выдачи разрешений: %s",
        "localeResult" to "Язык приложения %s: %s", "localeFailed" to "Не удалось изменить язык. Проверьте доступ Shizuku и версию Android.",
        "screenResult" to "Разрешён AppOps записи экрана: %s", "cloneResult" to "Команда клонирования: %s", "cloneDone" to "Команда клонирования приложения отправлена.",
        "installResult" to "Команда установки APK отправлена: %s", "grantButton" to "Выдать все разрешения", "screenButton" to "Разрешить запись экрана",
        "apkPath" to "Путь к файлу APK", "installerTitle" to "Установка APK и откат версии",
        "restrictedTitle" to "Разблокировка настроек и выдача разрешений", "languagePrefix" to "Язык: %s",
        "actionFailed" to "Команда для %s не выполнена. Проверьте доступ Shizuku и журнал.",
        "mockTitle" to "Фиктивный GPS и подмена геолокации",
        "mockSuccess" to "Фиктивное местоположение разрешено для %s (%s, %s)"
    ),
    "en" to mapOf(
        "targetNotify" to "Target: %s", "restrictedResult" to "Restricted settings unlocked: %s", "grantResult" to "Auto-grant result: %s",
        "localeResult" to "App language for %s: %s", "localeFailed" to "Could not change language. Check Shizuku access and Android version.",
        "screenResult" to "Screen-recording AppOps allowed: %s", "cloneResult" to "App cloning command: %s", "cloneDone" to "App cloning command sent.",
        "installResult" to "APK installation command sent: %s", "grantButton" to "Auto-Grant All", "screenButton" to "Allow Screen Record",
        "apkPath" to "APK File Path", "installerTitle" to "APK Installer & Downgrade",
        "restrictedTitle" to "Restricted Settings Unlocker & Auto-Grant", "languagePrefix" to "Lang: %s",
        "actionFailed" to "Command failed for %s. Check Shizuku access and Logs.",
        "mockTitle" to "Mock GPS & Location Spoofer",
        "mockSuccess" to "Mock Location authorized for %s (%s, %s)"
    ),
    "fil" to mapOf(
        "targetNotify" to "Target: %s", "restrictedResult" to "Na-unlock ang restricted settings: %s", "grantResult" to "Resulta ng auto-grant: %s",
        "localeResult" to "Wika ng app para sa %s: %s", "localeFailed" to "Hindi mabago ang wika. Suriin ang access ng Shizuku at bersyon ng Android.",
        "screenResult" to "Pinayagan ang screen-recording AppOps: %s", "cloneResult" to "Utos sa app cloning: %s", "cloneDone" to "Naipadala ang utos sa app cloning.",
        "installResult" to "Naipadala ang utos sa pag-install ng APK: %s", "grantButton" to "Auto-Grant Lahat", "screenButton" to "Payagan ang Screen Record",
        "apkPath" to "Path ng APK File", "installerTitle" to "APK Installer at Downgrade",
        "restrictedTitle" to "Restricted Settings Unlocker at Auto-Grant", "languagePrefix" to "Wika: %s",
        "actionFailed" to "Nabigo ang utos para sa %s. Suriin ang access ng Shizuku at Logs.",
        "mockTitle" to "Mock GPS at Location Spoofer",
        "mockSuccess" to "Pinahintulutan ang Mock Location para sa %s (%s, %s)"
    ),
    "vi" to mapOf(
        "targetNotify" to "Mục tiêu: %s", "restrictedResult" to "Đã mở khóa cài đặt hạn chế: %s", "grantResult" to "Kết quả cấp quyền tự động: %s",
        "localeResult" to "Ngôn ngữ cho %s: %s", "localeFailed" to "Không thể đổi ngôn ngữ. Kiểm tra quyền Shizuku và phiên bản Android.",
        "screenResult" to "Đã cấp AppOps quay màn hình: %s", "cloneResult" to "Lệnh nhân bản ứng dụng: %s", "cloneDone" to "Đã gửi lệnh nhân bản ứng dụng.",
        "installResult" to "Đã gửi lệnh cài đặt APK: %s", "grantButton" to "Tự động cấp tất cả", "screenButton" to "Cho phép quay màn hình",
        "apkPath" to "Đường dẫn tệp APK", "installerTitle" to "Trình cài đặt & hạ cấp APK",
        "restrictedTitle" to "Mở khóa cài đặt hạn chế & Cấp quyền", "languagePrefix" to "Ngôn ngữ: %s",
        "actionFailed" to "Lệnh thất bại cho %s. Kiểm tra quyền Shizuku và Nhật ký.",
        "mockTitle" to "Mock GPS & Giả lập vị trí",
        "mockSuccess" to "Đã cấp quyền Mock Location cho %s (%s, %s)"
    ),
    "id" to mapOf(
        "targetNotify" to "Target: %s", "restrictedResult" to "Restricted Settings dibuka -> %s", "grantResult" to "Auto-Grant Permissions OK -> %s",
        "localeResult" to "Locale %s -> %s", "localeFailed" to "Bahasa tidak dapat diubah. Periksa izin Shizuku dan versi Android.",
        "screenResult" to "Izin AppOps rekam layar diberikan -> %s", "cloneResult" to "Perintah App Cloner dijalankan -> %s", "cloneDone" to "Perintah App Cloner selesai!",
        "installResult" to "Perintah instalasi APK dikirim: %s", "grantButton" to "Auto-Grant All", "screenButton" to "Allow Screen Record",
        "apkPath" to "Path File .apk", "installerTitle" to "Bypass APK Installer & Downgrade",
        "restrictedTitle" to "Restricted Settings Unlocker & Auto-Grant", "languagePrefix" to "Bahasa: %s",
        "actionFailed" to "Perintah gagal untuk %s. Periksa izin Shizuku dan tab Logs.",
        "mockTitle" to "Mock GPS & Location Spoofer",
        "mockSuccess" to "Izin Mock Location diberikan untuk %s (%s, %s)"
    )
)

private fun xposedText(langCode: String, key: String, vararg args: Any): String {
    val template = XPOSED_COPY[langCode]?.get(key) ?: XPOSED_EXTRA[langCode]?.getValue(key)
        ?: XPOSED_COPY.getValue("en")[key] ?: XPOSED_EXTRA.getValue("en").getValue(key)
    return args.fold(template) { text, arg -> text.replaceFirst("%s", arg.toString()) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun XposedShellScreen(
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
                .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
                .map { appInfo ->
                    val name = pm.getApplicationLabel(appInfo)?.toString() ?: appInfo.packageName
                    name to appInfo.packageName
                }
                .sortedBy { it.first.lowercase() }
        }.getOrDefault(emptyList())
    }

    var targetPkg by remember { mutableStateOf(prefs.getString("vg_xposed_target_pkg", "") ?: "") }
    var showAppList by remember { mutableStateOf(false) }
    var searchApp by remember { mutableStateOf("") }
    var apkPath by remember { mutableStateOf("/sdcard/Download/app.apk") }
    var selectedAppLocale by remember { mutableStateOf("en-US") }
    var mockLat by remember { mutableStateOf("-6.2088") }
    var mockLon by remember { mutableStateOf("106.8456") }
    var lastActionResult by remember { mutableStateOf<String?>(null) }
    var lastActionOk by remember { mutableStateOf(true) }

    fun requirePkg(): String? {
        val pkg = targetPkg.trim()
        if (pkg.isEmpty()) {
            onNotify(xposedText(effLang, "missing"))
            return null
        }
        return pkg
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabSafetyBanner(
            title = xposedText(effLang, "banner"),
            guideText = xposedText(effLang, "guide")
        )

        XposedCard(
            icon = Icons.Rounded.Settings,
            title = xposedText(effLang, "target"),
            subtitle = xposedText(effLang, "targetHint")
        ) {
            OutlinedTextField(
                value = targetPkg,
                onValueChange = {
                    targetPkg = it
                    prefs.edit().putString("vg_xposed_target_pkg", it).apply()
                },
                singleLine = true,
                placeholder = { Text("com.example.app", fontSize = 11.5.sp, color = colors.muted) },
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
                        xposedText(effLang, "close")
                    } else {
                        "${xposedText(effLang, "choose")} (${userAppsList.size})"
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
                    placeholder = { Text(xposedText(effLang, "search"), fontSize = 11.5.sp, color = colors.muted) },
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

                val filtered = remember(userAppsList, searchApp) {
                    val q = searchApp.trim().lowercase()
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
                                    prefs.edit().putString("vg_xposed_target_pkg", pkg).apply()
                                    showAppList = false
                                    onNotify(xposedText(effLang, "targetNotify", label))
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = label, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(text = pkg, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(text = xposedText(effLang, "pick"), color = colors.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        XposedCard(
            icon = Icons.Rounded.Lock,
            title = xposedText(effLang, "restrictedTitle"),
subtitle = xposedText(effLang, "restricted")
) {
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
Button(
onClick = {
val pkg = requirePkg() ?: return@Button
val commandsSucceeded = listOf(
    "appops set $pkg ACCESS_RESTRICTED_SETTINGS allow",
    "appops set $pkg BIND_ACCESSIBILITY_SERVICE allow",
    "appops set $pkg BIND_NOTIFICATION_LISTENER_SERVICE allow"
).map(backend::runShellCommand).all { it }
lastActionOk = commandsSucceeded
lastActionResult = if (commandsSucceeded) {
    xposedText(effLang, "restrictedResult", pkg)
} else {
    xposedText(effLang, "actionFailed", pkg)
}
onNotify(lastActionResult!!)
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF040812))
) {
Text(xposedText(effLang, "unlock"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
}
Button(
onClick = {
val pkg = requirePkg() ?: return@Button
val commandsSucceeded = listOf(
"appops set $pkg SYSTEM_ALERT_WINDOW allow",
"appops set $pkg RUN_ANY_IN_BACKGROUND allow",
"appops set $pkg MANAGE_EXTERNAL_STORAGE allow",
"pm grant $pkg android.permission.POST_NOTIFICATIONS"
).map(backend::runShellCommand).all { it }
lastActionOk = commandsSucceeded
lastActionResult = if (commandsSucceeded) {
xposedText(effLang, "grantResult", pkg)
} else {
xposedText(effLang, "actionFailed", pkg)
}
onNotify(lastActionResult!!)
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f), contentColor = colors.text)
) {
Text(xposedText(effLang, "grantButton"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
}
}
}
XposedCard(
icon = Icons.Rounded.Settings,
title = xposedText(effLang, "locale"),
subtitle = xposedText(effLang, "localeHint")
) {
FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
listOf(
    "id-ID" to "ID",
    "fil-PH" to "FIL",
    "vi-VN" to "VI",
    "en-US" to "EN",
    "ja-JP" to "JA",
    "zh-CN" to "ZH",
    "es-ES" to "ES",
    "pt-BR" to "PT",
    "ru-RU" to "RU"
).forEach { (loc, label) ->
val picked = selectedAppLocale == loc
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (picked) colors.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
.border(1.dp, if (picked) colors.accent else colors.cardBorder, RoundedCornerShape(8.dp))
.clickable {
val pkg = requirePkg() ?: return@clickable
val applied = backend.runShellCommand("cmd locale set-app-locales $pkg --locales $loc")
lastActionOk = applied
lastActionResult = if (applied) {
    selectedAppLocale = loc
    xposedText(effLang, "localeResult", pkg, loc)
} else {
    xposedText(effLang, "localeFailed")
}
onNotify(lastActionResult!!)
}
.padding(horizontal = 12.dp, vertical = 6.dp)
) {
Text(xposedText(effLang, "languagePrefix", label), color = if (picked) colors.accent else colors.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
}
}
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
Button(
onClick = {
val pkg = requirePkg() ?: return@Button
val commandsSucceeded = listOf(
    "appops set $pkg PROJECT_MEDIA allow",
    "appops set $pkg TAKE_SCREENSHOT allow"
).map(backend::runShellCommand).all { it }
lastActionOk = commandsSucceeded
lastActionResult = if (commandsSucceeded) {
    xposedText(effLang, "screenResult", pkg)
} else {
    xposedText(effLang, "actionFailed", pkg)
}
onNotify(lastActionResult!!)
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(containerColor = colors.accent.copy(alpha = 0.16f), contentColor = colors.accent)
) {
Text(xposedText(effLang, "screenButton"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
Button(
onClick = {
val pkg = requirePkg() ?: return@Button
val commandsSucceeded = listOf(
    "pm create-user --profileOf 0 --managed VanguardClone",
    "am start-user 10",
    "pm install-existing --user 10 $pkg"
).map(backend::runShellCommand).all { it }
lastActionOk = commandsSucceeded
lastActionResult = if (commandsSucceeded) {
    xposedText(effLang, "cloneResult", pkg)
} else {
    xposedText(effLang, "actionFailed", pkg)
}
onNotify(lastActionResult.orEmpty())
},
modifier = Modifier.weight(1f),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f), contentColor = colors.text)
) {
Text(xposedText(effLang, "clone"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
}
}
}
XposedCard(
icon = Icons.Rounded.Build,
title = xposedText(effLang, "installerTitle"),
subtitle = xposedText(effLang, "apk")
) {
OutlinedTextField(
value = apkPath,
onValueChange = { apkPath = it },
singleLine = true,
label = { Text(xposedText(effLang, "apkPath"), fontSize = 11.sp) },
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
val ok = backend.runShellCommand("pm install -r -d -t --bypass-low-target-sdk-block '$path'")
lastActionOk = ok
lastActionResult = if (ok) {
    xposedText(effLang, "installResult", path)
} else {
    xposedText(effLang, "actionFailed", path)
}
onNotify(lastActionResult!!)
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF040812))
) {
Text(xposedText(effLang, "install"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
}
XposedCard(
icon = Icons.Rounded.Info,
title = xposedText(effLang, "mockTitle"),
subtitle = xposedText(effLang, "mock")
) {
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
val ok = backend.runShellCommand("appops set $pkg android:mock_location allow")
lastActionOk = ok
if (ok) {
prefs.edit().putString("vg_mock_lat", mockLat).putString("vg_mock_lon", mockLon).apply()
lastActionResult = xposedText(effLang, "mockSuccess", pkg, mockLat, mockLon)
} else {
lastActionResult = xposedText(effLang, "actionFailed", pkg)
}
onNotify(lastActionResult!!)
},
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(12.dp),
colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B), contentColor = colors.accent)
) {
Text(xposedText(effLang, "mockAllow"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
}
lastActionResult?.let { res ->
val statusColor = if (lastActionOk) colors.ok else colors.warn
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(statusColor.copy(alpha = 0.12f))
.border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
.padding(horizontal = 12.dp, vertical = 9.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Icon(
imageVector = if (lastActionOk) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
contentDescription = null,
tint = statusColor,
modifier = Modifier.size(16.dp)
)
Text(text = res, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
Box(
modifier = Modifier.size(34.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.14f)),
contentAlignment = Alignment.Center
) {
Icon(imageVector = icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
}
Column {
Text(text = title, color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
Text(text = subtitle, color = colors.muted, fontSize = 11.sp)
}
}
content()
}
}
}
