package com.lightkrusher.vanguard.i18n

import java.util.Locale

data class UiStrings(
    val subtitle: String,
    val activeProfile: String,
    val batteryTemp: String,
    val ramUsage: String,
    val sensorNote: String,
    val searchHint: String,
    val backupTitle: String,
    val backupDesc: String,
    val restoreAll: String,
    val presetIoTitle: String,
    val exportPreset: String,
    val importPreset: String,
    val logsTitle: String,
    val clearLogs: String,
    val settingsTitle: String,
    val languageLabel: String,
    val themeLabel: String,
    val motionLabel: String,
    val navHome: String,
    val navTweaks: String,
    val navSystem: String,
    val navLogs: String,
    val navAbout: String,
    val allCategories: String,
    val batShort: String,
    val coolShort: String,
    val dnaTitle: String,
    val sysLbl: String,
    val scrLbl: String,
    val modTitle: String,
    val mCpu: String,
    val mTouch: String,
    val mGpu: String,
    val mRam: String,
    val mSys: String,
    val deckTitle: String,
    val play: String,
    val stop: String,
    val trackIdle: String,
    val trackOn: String,
    val sess: String,
    val detectTitle: String,
    val scan: String,
    val learnMore: String,
    val hChange: String,
    val hFeel: String,
    val hWhen: String,
    val hWarn: String,
    val hUndo: String,
    val hEffect: String,
    val hManual: String,
    val feelTxt: String,
    val whenTxt: String,
    val warnTxt: String,
    val undoTxt: String,
    val fx1: String,
    val fx2: String,
    val noteTxt: String,
    val favAdd: String,
    val favOn: String,
    val apply: String,
    val close: String,
    val applied: String
)

val SUPPORTED_LANGS = listOf(
    "auto" to "System default (Auto)",
    "id" to "Indonesia",
    "en" to "English",
    "ja" to "日本語",
    "zh" to "中文",
    "es" to "Español",
    "pt" to "Português",
    "ru" to "Русский"
)

fun resolveEffectiveLang(
    preference: String,
    systemLanguage: String = Locale.getDefault().language
): String {
    fun normalizeLanguage(language: String): String {
        val code = Locale.forLanguageTag(language).language.lowercase(Locale.ROOT)
        return if (code == "in") "id" else code
    }

    val normalizedPreference = normalizeLanguage(preference)
    if (preference != "auto") {
        return SUPPORTED_LANGS.firstOrNull { it.first == normalizedPreference }?.first ?: "en"
    }

    val normalizedSystemLanguage = normalizeLanguage(systemLanguage)
    return SUPPORTED_LANGS.firstOrNull {
        it.first != "auto" && it.first == normalizedSystemLanguage
    }?.first ?: "en"
}

fun stringsFor(code: String): UiStrings = when (code) {
    "en" -> UiStrings(
        "Shizuku Performance Control", "Active Profile", "Battery Temp", "RAM Usage",
        "Kernel permission dependent", "Search performance tweaks...", "Instant Backup & Rollback",
        "Restore all settings and runtime commands back to initial values.", "Restore Defaults",
        "Export / Import Preset & Logs", "Export JSON", "Import JSON", "Shizuku Execution Logs",
        "Clear", "Display, Language & Access", "Language", "Glow Theme", "2.5D 60fps Motion",
        "Home", "Tweaks", "System", "Logs", "About", "All", "Battery", "Cool",
        "LIGHT Vanguard DNA", "System", "Display", "LIGHT Vanguard Modules",
        "Power & Game Manager", "Hz, Animation & Blur", "Driver, HWUI & GLES",
        "Phantom & Freezer", "Thermal, ART Dexopt & Standby", "Music & Session HUD",
        "Play Music", "Stop Music", "Lo-Fi Synth: Stopped", "Lo-Fi Synth: Playing", "Session",
        "Device & App Auto-Detect", "Rescan", "Learn More", "What changes on device",
        "What you will notice", "When it runs", "Caution", "How to revert", "Effects",
        "Manual tuning", "System responsiveness and frame pacing focus on your active app.",
        "Active while Shizuku permission is granted and commands are applied.",
        "Some ROMs restrict specific keys; verify output in the Logs tab.",
        "Select the default value or use Restore in the System tab.",
        "▲ Faster response", "▲ Steady pacing",
        "Pick a manual value below and press Apply to send it straight to Shizuku.",
        "☆ Add to favorites", "★ Saved in favorites", "Apply", "Close", "Applied: "
    )
    "ja" -> UiStrings(
        "Shizuku パフォーマンス制御", "有効プロファイル", "バッテリー温度", "RAM 使用率",
        "カーネル権限に依存", "最適化項目を検索...", "バックアップと復元",
        "すべての設定とコマンドを初期状態に戻します。", "初期設定に戻す",
        "プリセット入出力", "JSON 書き出し", "JSON 読み込み", "Shizuku 実行ログ",
        "消去", "表示・言語・権限", "言語", "テーマカラー", "2.5D アニメ",
        "ホーム", "最適化", "復元", "ログ", "情報", "すべて", "電池", "冷却",
        "LIGHT Vanguard 端末情報", "OS", "画面", "LIGHT Vanguard モジュール",
        "電力・ゲーム管理", "Hz・アニメ・ぼかし", "ドライバ・HWUI・GLES",
        "プロセス・凍結管理", "温度・ART・待機制限", "音楽 & セッション",
        "音楽を再生", "音楽を停止", "シンセ: 停止中", "シンセ: 再生中", "時間",
        "端末・アプリ自動検出", "再スキャン", "詳細", "端末で変更される内容",
        "体感できる変化", "動作タイミング", "注意", "元に戻す方法", "効果",
        "手動設定", "使用中のアプリへ応答速度とフレーム安定性を優先配分します。",
        "Shizuku 権限が有効でコマンド適用後に反映されます。",
        "端末 ROM により制限される項目があります。ログで確認してください。",
        "初期値を選んで適用するか、復元タブを実行してください。",
        "▲ 応答向上", "▲ フレーム安定",
        "下の手動値を選んで適用すると Shizuku へ直接送信されます。",
        "☆ お気に入りに追加", "★ お気に入り済み", "適用", "閉じる", "適用完了: "
    )
    "zh" -> UiStrings(
        "Shizuku 性能控制", "当前配置", "电池温度", "内存占用",
        "取决于内核权限", "搜索优化项目...", "备份与一键还原",
        "将所有系统设置和运行命令恢复为初始状态。", "恢复默认设置",
        "导入 / 导出配置", "导出 JSON", "导入 JSON", "Shizuku 执行日志",
        "清空", "外观、语言与权限", "语言", "主题光效", "2.5D 动画",
        "主页", "优化", "系统", "日志", "关于", "全部", "续航", "温控",
        "LIGHT Vanguard 设备信息", "系统", "屏幕", "LIGHT Vanguard 模块",
        "功耗与游戏调度", "刷新率、动画与模糊", "驱动、HWUI 与 GLES",
        "进程上限与冻结", "温控、ART 与待机", "音乐与会话计时",
        "播放音乐", "停止音乐", "合成器: 已停止", "合成器: 播放中", "时长",
        "设备与应用自动检测", "重新扫描", "了解更多", "设备更改内容",
        "实际体验", "生效时机", "注意事项", "还原方式", "效果",
        "手动调节", "优先保障前台应用的响应速度与帧率稳定性。",
        "在 Shizuku 授权并执行命令后立即生效。",
        "部分系统会限制特定键值，可在日志页查看结果。",
        "选择默认值并应用，或在系统页点击恢复默认设置。",
        "▲ 响应更快", "▲ 帧率平稳",
        "在下方选择手动数值并点击应用即可直接发送到 Shizuku。",
        "☆ 加入收藏", "★ 已收藏", "应用", "关闭", "已应用: "
    )
    "es" -> UiStrings(
        "Control Shizuku", "Perfil activo", "Temp. batería", "Uso de RAM",
        "Según permiso del kernel", "Buscar ajustes...", "Respaldo y reversión",
        "Restaura todos los ajustes y comandos al estado inicial.", "Restaurar valores",
        "Exportar / Importar JSON", "Exportar JSON", "Importar JSON", "Registros de Shizuku",
        "Limpiar", "Tema, idioma y acceso", "Idioma", "Tema Glow", "Animación 2.5D",
        "Inicio", "Ajustes", "Sistema", "Logs", "Acerca", "Todo", "Batería", "Frío",
        "ADN LIGHT Vanguard", "Sistema", "Pantalla", "Módulos LIGHT Vanguard",
        "Energía y Game Manager", "Hz, animación y blur", "Driver, HWUI y GLES",
        "Phantom y congelador", "Térmico, ART y espera", "Música y sesión",
        "Reproducir", "Detener", "Synth Lo-Fi: Detenido", "Synth Lo-Fi: Activo", "Sesión",
        "Autodetección de equipo y apps", "Escanear", "Ver más", "Qué cambia en el equipo",
        "Qué notarás", "Cuándo actúa", "Atención", "Cómo revertir", "Efectos",
        "Ajuste manual", "Prioriza la respuesta y estabilidad de cuadros en la app activa.",
        "Funciona con permiso de Shizuku activo al aplicar el comando.",
        "Algunas ROM limitan ciertos valores; revisa la pestaña Logs.",
        "Elige el valor inicial o usa Restaurar en Sistema.",
        "▲ Respuesta ágil", "▲ Ritmo estable",
        "Elige un valor manual abajo y pulsa Aplicar para enviarlo a Shizuku.",
        "☆ Añadir a favoritos", "★ En favoritos", "Aplicar", "Cerrar", "Aplicado: "
    )
    "pt" -> UiStrings(
        "Controle Shizuku", "Perfil ativo", "Temp. bateria", "Uso de RAM",
        "Depende do kernel", "Buscar ajustes...", "Backup e reversão",
        "Restaura todas as configurações e comandos ao padrão.", "Restaurar padrão",
        "Exportar / Importar JSON", "Exportar JSON", "Importar JSON", "Logs do Shizuku",
        "Limpar", "Tema, idioma e acesso", "Idioma", "Tema Glow", "Animação 2.5D",
        "Início", "Ajustes", "Sistema", "Logs", "Sobre", "Todos", "Bateria", "Frio",
        "DNA LIGHT Vanguard", "Sistema", "Tela", "Módulos LIGHT Vanguard",
        "Energia e Game Manager", "Hz, animação e blur", "Driver, HWUI e GLES",
        "Phantom e congelador", "Térmico, ART e espera", "Música e sessão",
        "Tocar música", "Parar música", "Synth Lo-Fi: Parado", "Synth Lo-Fi: Ativo", "Sessão",
        "Autodetecção de aparelho e apps", "Escanear", "Saiba mais", "O que muda no aparelho",
        "O que você vai notar", "Quando atua", "Atenção", "Como reverter", "Efeitos",
        "Ajuste manual", "Prioriza resposta e estabilidade de quadros no app ativo.",
        "Funciona com Shizuku autorizado ao aplicar o comando.",
        "Algumas ROMs limitam certos valores; confira na aba Logs.",
        "Escolha o valor padrão ou use Restaurar em Sistema.",
        "▲ Resposta rápida", "▲ Ritmo estável",
        "Escolha um valor manual abaixo e toque em Aplicar para enviar ao Shizuku.",
        "☆ Adicionar aos favoritos", "★ Nos favoritos", "Aplicar", "Fechar", "Aplicado: "
    )
    "ru" -> UiStrings(
        "Управление Shizuku", "Активный профиль", "Темп. батареи", "Загрузка ОЗУ",
        "Зависит от ядра", "Поиск твиков...", "Откат и резерв",
        "Возвращает все параметры и команды в исходное состояние.", "Сбросить всё",
        "Экспорт / Импорт JSON", "Экспорт JSON", "Импорт JSON", "Журнал Shizuku",
        "Очистить", "Тема, язык и доступ", "Язык", "Тема Glow", "Анимация 2.5D",
        "Главная", "Твики", "Система", "Логи", "О нас", "Все", "Батарея", "Охлажд.",
        "DNA LIGHT Vanguard", "Система", "Экран", "Модули LIGHT Vanguard",
        "Питание и Game Manager", "Гц, анимация и размытие", "Драйвер, HWUI и GLES",
        "Phantom и заморозка", "Нагрев, ART и фон", "Музыка и сессия",
        "Включить музыку", "Остановить", "Lo-Fi синтезатор: Стоп", "Lo-Fi синтезатор: Играет", "Сессия",
        "Автопоиск устройства и приложений", "Сканировать", "Подробнее", "Что меняется в системе",
        "Что изменится на практике", "Когда работает", "Внимание", "Как отменить", "Эффекты",
        "Ручная настройка", "Отклик системы и ровный фреймрейт фокусируются на активном приложении.",
        "Работает при активном доступе Shizuku после применения команды.",
        "Некоторые прошивки ограничивают часть ключей; проверьте вкладку Логи.",
        "Выберите значение по умолчанию или нажмите Сбросить всё.",
        "▲ Быстрый отклик", "▲ Ровный FPS",
        "Выберите значение ниже и нажмите Применить для отправки в Shizuku.",
"☆ В избранное", "★ В избранном", "Применить", "Закрыть", "Применено: "
)
else -> UiStrings(
"Kontrol Performa Shizuku", "Profil Aktif", "Suhu Baterai", "Pemakaian RAM",
"Sesuai izin kernel", "Cari fitur performa...", "Backup & Rollback Instan",
"Pulihkan seluruh nilai settings dan perintah runtime ke kondisi awal.",
"Restore Setelan Awal", "Export / Import Preset & Log", "Export JSON", "Import JSON",
"Log Eksekusi Shizuku", "Bersihkan", "Tampilan, Bahasa & Akses", "Bahasa",
"Tema Glow", "Animasi 2.5D 60fps", "Home", "Tweaks", "System", "Logs", "About",
"Semua", "Baterai", "Dingin", "DNA LIGHT Vanguard", "Sistem", "Layar",
"Modul LIGHT Vanguard", "Daya & Game Manager", "Hz, Animasi & Blur",
"Driver, HWUI & GLES", "Phantom & Freezer", "Termal, ART Dexopt & Standby",
"Musik & HUD Sesi", "Putar Musik", "Hentikan Musik", "Synth Lo-Fi: Berhenti",
"Synth Lo-Fi: Aktif", "Sesi", "Auto-Detect Perangkat & App", "Pindai Ulang",
"Learn More", "Yang diubah di ponsel", "Yang akan kamu rasakan", "Kapan bekerja",
"Perhatian", "Cara membatalkan", "Efek", "Pengaturan manual",
"Respons sistem dan kestabilan frame diarahkan ke aplikasi yang sedang aktif.",
"Berjalan selama izin Shizuku aktif dan perintah diterapkan.",
"Sebagian ROM membatasi nilai tertentu; cek hasil eksekusi di tab Logs.",
"Pilih nilai default atau tekan Restore di tab System.",
"▲ Respons cepat", "▲ Stabilitas terjaga",
"Ubah nilai manual di bawah lalu tekan Terapkan agar langsung dikirim ke Shizuku.",
"☆ Tambah ke favorit", "★ Tersimpan di favorit", "Terapkan", "Tutup", "Diterapkan: "
)
}
