package com.lightkrusher.vanguard.i18n

import com.lightkrusher.vanguard.model.TweakItem

private val CATEGORY_TR: Map<String, Map<String, String>> = mapOf(
    "ja" to mapOf(
        "touch" to "画面・タッチ",
        "cpu" to "CPU・電力",
        "gpu" to "GPU・描画",
        "ram" to "RAM・プロセス",
        "sys" to "システム・温度"
    ),
    "zh" to mapOf(
        "touch" to "屏幕与触控",
        "cpu" to "CPU 与功耗",
        "gpu" to "GPU 与图形",
        "ram" to "内存与进程",
        "sys" to "系统与温控"
    ),
    "es" to mapOf(
        "touch" to "Pantalla y táctil",
        "cpu" to "CPU y energía",
        "gpu" to "GPU y gráficos",
        "ram" to "RAM y procesos",
        "sys" to "Sistema y térmico"
    ),
    "pt" to mapOf(
        "touch" to "Tela e toque",
        "cpu" to "CPU e energia",
        "gpu" to "GPU e gráficos",
        "ram" to "RAM e processos",
        "sys" to "Sistema e térmico"
    ),
    "ru" to mapOf(
        "touch" to "Экран и отклик",
        "cpu" to "CPU и питание",
        "gpu" to "GPU и графика",
        "ram" to "ОЗУ и процессы",
        "sys" to "Система и нагрев"
    ),
    "fil" to mapOf(
        "touch" to "Layar & Hipo",
        "cpu" to "CPU & Power",
        "gpu" to "GPU & Graphics",
        "ram" to "RAM & Processes",
        "sys" to "System & Thermal"
    ),
    "vi" to mapOf(
        "touch" to "Màn hình & Chạm",
        "cpu" to "CPU & Năng lượng",
        "gpu" to "GPU & Đồ họa",
        "ram" to "RAM & Tiến trình",
        "sys" to "Hệ thống & Nhiệt"
    )
)

private val TWEAK_TR: Map<String, Map<String, Pair<String, String>>> = mapOf(
    "ja" to mapOf(
        "anim_scale" to ("システムアニメ倍率" to "ウィンドウ遷移とアニメ速度を 0.5x に高速化します。"),
        "refresh_rate" to ("高リフレッシュレート固定" to "画面の上限・下限リフレッシュレートを 90 Hz に設定します。"),
        "pointer_speed" to ("タッチ・ポインター応答" to "ポインターと高速タッチの追従性を高めます。"),
        "window_blur" to ("ウィンドウぼかし無効化" to "ぼかし描画を止めてコンポジタの負荷を下げます。"),
        "fixed_perf" to ("固定パフォーマンスモード" to "Android 電源サービスで固定性能モードを有効化します。"),
        "adaptive_power" to ("適応型省電力を停止" to "プレイ中の急なクロック低下を防ぎます。"),
        "low_power_off" to ("省電力フラグを解除" to "グローバル low_power を 0 にして動作を安定させます。"),
        "stay_awake_usb" to ("充電中は画面を点灯維持" to "電源接続中に画面が自動で暗くなるのを防ぎます。"),
        "hwui_renderer" to ("HWUI Skiavk レンダラー" to "UI 描画の HWUI バックエンドに Vulkan を使用します。"),
        "gpu_driver_opt" to ("ゲーム用 GPU ドライバ有効" to "更新可能なグラフィックスドライバ選択を許可します。"),
        "hw_overlays" to ("SurfaceFlinger GPU 合成" to "画面合成処理を GPU SurfaceFlinger へ切り替えます。"),
        "shader_cache" to ("Skia GLES マルチスレッド" to "高負荷シェーダー向けに並列描画経路を有効化します。"),
        "phantom_procs" to ("Phantom プロセス上限 128" to "バックグラウンドプロセスの強制終了を抑えます。"),
        "cached_freezer" to ("キャッシュアプリ凍結" to "待機中のアプリを凍結して CPU 消費を防ぎます。"),
        "wifi_scan_throttle" to ("Wi-Fi 背景スキャン制限" to "ゲーム中の不要な Wi-Fi 再スキャンを抑えます。"),
        "ble_scan_off" to ("BLE 背景スキャン無効" to "Bluetooth オフ時の自動 BLE スキャンを停止します。"),
        "thermal_status" to ("温度ステータス通常固定" to "thermalservice の上書き状態を 0 (通常) にします。"),
        "app_standby" to ("アプリスタンバイ有効" to "低頻度アプリのバックグラウンド動作を制限します。"),
        "storage_fstrim" to ("ストレージ TRIM 最適化" to "内蔵ストレージの空きブロック整理 (fstrim) を実行します。"),
        "art_dexopt_bg" to ("ART 背景 Dexopt 実行" to "Android のバイトコード最適化ジョブを実行します。"),
        "game_mode" to ("パッケージ別ゲームモード" to "指定したゲームパッケージの Android Game Mode を切り替えます。"),
        "game_overlay" to ("ゲーム描画解像度ダウン検証" to "ゲーム内部の描画倍率を下げます (fps= は Android 13+ で有効)。"),
        "compile_game" to ("ゲーム個別 ART コンパイル" to "指定ゲーム 1 本のバイトコードを最適化して読み込みを軽くします。")
    ),
    "zh" to mapOf(
        "anim_scale" to ("系统动画缩放 0.5x" to "将窗口过渡与系统动画速度加快至 0.5x。"),
        "refresh_rate" to ("锁定高刷新率" to "将屏幕最高与最低刷新率设为 90 Hz。"),
        "pointer_speed" to ("触控与指针响应" to "提升指针灵敏度与快速触控跟手性。"),
        "window_blur" to ("关闭窗口模糊" to "禁用窗口模糊效果以降低合成器负载。"),
        "fixed_perf" to ("固定性能模式" to "通过 Android 电源服务启用固定性能模式。"),
        "adaptive_power" to ("停用自适应省电" to "避免游戏过程中突然降频限速。"),
        "low_power_off" to ("保持省电模式关闭" to "将全局 low_power 置零以维持频率稳定。"),
        "stay_awake_usb" to ("充电时保持亮屏" to "连接电源时防止屏幕自动熄灭。"),
        "hwui_renderer" to ("HWUI Skiavk 渲染器" to "为界面 HWUI 渲染器启用 Vulkan 后端。"),
        "gpu_driver_opt" to ("启用可更新图形驱动" to "允许应用使用更新版 GPU 驱动。"),
        "hw_overlays" to ("SurfaceFlinger GPU 合成" to "将图层合成交由 GPU SurfaceFlinger 处理。"),
        "shader_cache" to ("Skia GLES 多线程渲染" to "为重负载着色器启用多线程渲染路径。"),
        "phantom_procs" to ("幻影进程上限 128" to "放宽后台进程数量上限，减少误杀。"),
        "cached_freezer" to ("缓存应用冻结" to "冻结后台缓存应用以减少 CPU 占用。"),
        "wifi_scan_throttle" to ("限制后台 Wi-Fi 扫描" to "降低游戏期间重复 Wi-Fi 扫描频率。"),
        "ble_scan_off" to ("关闭后台蓝牙扫描" to "蓝牙关闭时停止自动 BLE 扫描。"),
        "thermal_status" to ("温控状态设为正常" to "将 thermalservice 覆盖状态设为 0。"),
        "app_standby" to ("启用应用待机" to "限制不常用应用的后台活动。"),
        "storage_fstrim" to ("存储 TRIM 整理" to "对内部闪存执行空闲块清理 (fstrim)。"),
        "art_dexopt_bg" to ("ART 后台 Dexopt 编译" to "触发系统后台字节码优化任务。"),
        "game_mode" to ("单包游戏模式" to "为指定游戏包名设置 Android Game Mode 配置文件。"),
        "game_overlay" to ("游戏渲染分辨率缩放" to "降低指定游戏内部渲染比例 (fps= 仅 Android 13+ 生效)。"),
        "compile_game" to ("单游戏 ART 编译优化" to "仅编译指定游戏包名的字节码以减轻加载压力。")
    ),
    "es" to mapOf(
        "anim_scale" to ("Escala de animación 0.5x" to "Acelera las transiciones y animaciones del sistema a 0.5x."),
        "refresh_rate" to ("Fijar tasa de refresco alta" to "Ajusta la tasa máxima y mínima de pantalla a 90 Hz."),
        "pointer_speed" to ("Respuesta táctil y puntero" to "Aumenta la sensibilidad del puntero y toque rápido."),
        "window_blur" to ("Desactivar blur de ventanas" to "Reduce la carga del compositor quitando el desenfoque."),
        "fixed_perf" to ("Modo de rendimiento fijo" to "Activa el rendimiento fijo mediante el servicio power."),
        "adaptive_power" to ("Desactivar ahorro adaptativo" to "Evita caídas bruscas de frecuencia al jugar."),
        "low_power_off" to ("Mantener ahorro apagado" to "Deja low_power en 0 para sostener relojes estables."),
        "stay_awake_usb" to ("Pantalla activa al cargar" to "Evita que la pantalla se apague conectada al cargador."),
        "hwui_renderer" to ("Renderizador HWUI Skiavk" to "Usa el backend Vulkan para el renderizado HWUI."),
        "gpu_driver_opt" to ("Driver gráfico actualizable" to "Permite usar el driver GPU actualizable en apps."),
        "hw_overlays" to ("Composición GPU SurfaceFlinger" to "Dirige la composición de capas por GPU."),
        "shader_cache" to ("Render multihilo Skia GLES" to "Activa ruta multihilo para shaders exigentes."),
        "phantom_procs" to ("Límite Phantom Process 128" to "Amplía el límite de procesos en segundo plano."),
        "cached_freezer" to ("Congelador de apps en caché" to "Congela apps en caché para liberar ciclos de CPU."),
        "wifi_scan_throttle" to ("Limitar escaneo Wi-Fi" to "Reduce escaneos Wi-Fi repetidos en segundo plano."),
        "ble_scan_off" to ("Apagar escaneo BLE pasivo" to "Detiene el escaneo BLE con Bluetooth apagado."),
        "thermal_status" to ("Estado térmico en normal" to "Ajusta thermalservice override-status a 0."),
        "app_standby" to ("Activar App Standby" to "Limita apps poco usadas en segundo plano."),
        "storage_fstrim" to ("Optimización TRIM interna" to "Ejecuta limpieza de bloques libres (fstrim)."),
        "art_dexopt_bg" to ("Compilación ART Dexopt" to "Ejecuta la optimización de bytecode en segundo plano."),
        "game_mode" to ("Modo de juego por paquete" to "Configura el perfil Android Game Mode del paquete elegido."),
        "game_overlay" to ("Downscale de resolución de juego" to "Reduce la escala interna del juego (fps= activo en Android 13+)."),
        "compile_game" to ("Compilación ART de un juego" to "Compila el bytecode solo del juego elegido para cargar más fluido.")
    ),
    "pt" to mapOf(
        "anim_scale" to ("Escala de animação 0.5x" to "Acelera transições e animações do sistema para 0.5x."),
        "refresh_rate" to ("Travar taxa de atualização alta" to "Define taxa máxima e mínima da tela em 90 Hz."),
        "pointer_speed" to ("Resposta de toque e ponteiro" to "Aumenta a resposta do ponteiro e toque rápido."),
        "window_blur" to ("Desativar blur de janelas" to "Reduz carga do compositor removendo desfoques."),
        "fixed_perf" to ("Modo de desempenho fixo" to "Ativa desempenho fixo pelo serviço power do Android."),
        "adaptive_power" to ("Desativar economia adaptativa" to "Evita quedas bruscas de clock durante jogos."),
        "low_power_off" to ("Manter economia desligada" to "Mantém low_power em 0 para clocks estáveis."),
        "stay_awake_usb" to ("Tela ligada ao carregar" to "Evita desligamento da tela enquanto carrega."),
        "hwui_renderer" to ("Renderizador HWUI Skiavk" to "Usa backend Vulkan no renderizador HWUI."),
        "gpu_driver_opt" to ("Driver gráfico atualizável" to "Permite uso de driver GPU atualizado nos apps."),
        "hw_overlays" to ("Composição GPU SurfaceFlinger" to "Direciona composição de tela pela GPU."),
        "shader_cache" to ("Render multithread Skia GLES" to "Ativa rota multithread para shaders pesados."),
        "phantom_procs" to ("Limite Phantom Process 128" to "Aumenta o limite de processos em segundo plano."),
        "cached_freezer" to ("Congelador de apps em cache" to "Congela apps em cache para poupar CPU."),
        "wifi_scan_throttle" to ("Limitar busca Wi-Fi" to "Reduz buscas repetidas de Wi-Fi em segundo plano."),
        "ble_scan_off" to ("Desativar busca BLE" to "Para buscas BLE quando o Bluetooth está desligado."),
        "thermal_status" to ("Status térmico normal" to "Define thermalservice override-status para 0."),
        "app_standby" to ("Ativar App Standby" to "Restringe apps pouco usados em segundo plano."),
        "storage_fstrim" to ("Otimização TRIM interna" to "Executa limpeza de blocos livres (fstrim)."),
        "art_dexopt_bg" to ("Compilação ART Dexopt" to "Dispara otimização de bytecode em segundo plano."),
        "game_mode" to ("Modo de jogo por pacote" to "Define o perfil Android Game Mode para o pacote alvo."),
        "game_overlay" to ("Downscale de resolução do jogo" to "Reduz a escala interna de renderização (fps= no Android 13+)."),
        "compile_game" to ("Compilação ART de um jogo" to "Compila o bytecode apenas do jogo alvo para carregamento mais leve.")
    ),
    "ru" to mapOf(
        "anim_scale" to ("Масштаб анимаций 0.5x" to "Ускоряет переходы окон и системные анимации до 0.5x."),
"refresh_rate" to ("Фиксация высокой герцовки" to "Задаёт верхнюю и нижнюю частоту экрана 90 Гц."),
"pointer_speed" to ("Отклик касания и указателя" to "Повышает скорость реакции указателя и тача."),
"window_blur" to ("Отключить размытие окон" to "Снижает нагрузку на композитор без блюра."),
"fixed_perf" to ("Фиксированная производительность" to "Включает режим через службу питания Android."),
"adaptive_power" to ("Отключить адаптивную экономию" to "Снижает риск резкого сброса частот в играх."),
"low_power_off" to ("Держать энергосбережение выкл." to "Сбрасывает флаг low_power в 0 для ровных частот."),
"stay_awake_usb" to ("Не гасить экран на зарядке" to "Экран остаётся активным при подключённом питании."),
"hwui_renderer" to ("Рендерер HWUI Skiavk" to "Переводит отрисовку интерфейса HWUI на Vulkan."),
"gpu_driver_opt" to ("Обновляемый драйвер GPU" to "Разрешает выбор обновляемого графического драйвера."),
"hw_overlays" to ("Композиция GPU SurfaceFlinger" to "Направляет сборку слоёв через GPU SurfaceFlinger."),
"shader_cache" to ("Многопоточный Skia GLES" to "Включает многопоточный путь для тяжёлых шейдеров."),
"phantom_procs" to ("Лимит Phantom Process 128" to "Повышает лимит фоновых процессов от закрытия."),
"cached_freezer" to ("Заморозка кэш-приложений" to "Замораживает фоновые приложения для экономии CPU."),
"wifi_scan_throttle" to ("Ограничение скана Wi-Fi" to "Уменьшает частый фоновый поиск сетей Wi-Fi."),
"ble_scan_off" to ("Отключить фоновый BLE-скан" to "Останавливает BLE-поиск при выключенном Bluetooth."),
"thermal_status" to ("Сброс термостатуса в норму" to "Устанавливает thermalservice override-status в 0."),
"app_standby" to ("Включить App Standby" to "Ограничивает фон редко используемых приложений."),
"storage_fstrim" to ("TRIM-оптимизация памяти" to "Запускает очистку свободных блоков накопителя."),
"art_dexopt_bg" to ("Фоновая компиляция ART" to "Запускает оптимизацию байт-кода приложений."),
"game_mode" to ("Игровой режим для пакета" to "Задаёт профиль Android Game Mode для выбранной игры."),
"game_overlay" to ("Снижение разрешения рендера" to "Уменьшает внутренний масштаб рендера (fps= на Android 13+)."),
"compile_game" to ("ART-компиляция одной игры" to "Компилирует байт-код выбранного пакета для плавной загрузки.")
),
    "fil" to mapOf(
        "anim_scale" to ("Sistemong Animasyon" to "Mabilis ang window transitions at sistemong animator sa 0.5x."),
        "refresh_rate" to ("Isuso ang Mataas na Refresh Rate" to "Itakda ang pinakataas at pinakababang screen refresh rate sa 90 Hz."),
        "pointer_speed" to ("Tugon ng Pointer at Hipo" to "Palakas ang pagresponde ng pointer at mabilis na tracking ng hipo."),
        "window_blur" to ("Iwasan ang Blur ng Window" to "Bawasan ang compositor overhead sa pagwasan ng window-level blurs."),
        "fixed_perf" to ("Fixed Performance Mode" to "Praktahin ang fixed performance mode sa pamamagitan ng Android power service."),
        "adaptive_power" to ("Iwasan ang Adaptive Power Saver" to "Iwasan ang biglaang throttling mula sa adaptive power saver."),
        "low_power_off" to ("Siguraduhing Hindi Nakaon ang Battery Saver" to "Alisin ang global low_power flag para stable ang clocks."),
        "stay_awake_usb" to ("I-on ang Screen Habang Nag-char" to "Iwasan ang pagdim ng screen habang naka-connect sa power."),
        "hwui_renderer" to ("HWUI Skiavk Renderer" to "Gamitin ang Vulkan bilang HWUI backend para sa UI rendering."),
        "gpu_driver_opt" to ("I-on ang GPU Driver para sa Game" to "Pakana ang pagpipili ng update-able graphics driver."),
        "hw_overlays" to ("SurfaceFlinger GPU Composition" to "Palit sa GPU SurfaceFlinger para sa screen composition."),
        "shader_cache" to ("Skia GLES Multithreaded" to "Praktahin ang parallel drawing path para sa mahigpit na shaders."),
        "phantom_procs" to ("Phantom Process Upper Limit 128" to "Iwasan ang biglaang pag-stop ng background processes."),
        "cached_freezer" to ("Freeze ang Cached Apps" to "I-freeze ang naka-hold na apps para wastong CPU."),
        "wifi_scan_throttle" to ("Iwasan ang Background Wi-Fi Scan" to "Iwasan ang unnecessary Wi-Fi re-scanning habang naglalaro."),
        "ble_scan_off" to ("Iwasan ang Background BLE Scan" to "Iwasan ang awtomatikong BLE scan kapag naka-off ang Bluetooth."),
        "thermal_status" to ("Normal na Thermal Status" to "Itakda ang thermalservice override-status sa 0 (normal)."),
        "app_standby" to ("I-on ang App Standby" to "Limitahan ang background activity ng hindi madalas na gamit na apps."),
        "storage_fstrim" to ("Storage TRIM Optimization" to "Isagawa ang idle maintenance trim sa internal flash storage."),
        "art_dexopt_bg" to ("ART Background Dexopt" to "Isagawa ang Android background bytecode optimization job."),
        "game_mode" to ("Per-Package Game Mode" to "Itakda ang Android Game Mode profile para sa target na game package."),
        "game_overlay" to ("Game Resolution Downscale" to "Palain ang internal render scale ng laro (fps= ay aktibo sa Android 13+)."),
        "compile_game" to ("ART Game Compile" to "Compile ang bytecode para sa single na game package para sa mas maginhawang loading.")
    ),
    "vi" to mapOf(
        "anim_scale" to ("Tốc độ hoạt ảnh hệ thống" to "Tăng tốc cửa sổ chuyển đổi và hoạt ảnh hệ thống lên 0.5x."),
        "refresh_rate" to ("Khóa tần số làm tươi cao" to "Đặt mức tối đa và tối thiểu màn hình thành 90 Hz."),
        "pointer_speed" to ("Phản hồi con trỏ & chạm" to "Tăng độ phản hồi của con trỏ và tốc độ theo dõi chạm nhanh."),
        "window_blur" to ("Tắt làm mờ cửa sổ" to "Giảm chi phí compositor bằng cách tắt làm mờ cấp cửa sổ."),
        "fixed_perf" to ("Chế độ hiệu suất cố định" to "Bật chế độ hiệu suất cố định thông qua dịch vụ nguồn Android."),
        "adaptive_power" to ("Tắt chế độ tiết kiệm năng lượng thích ứng" to "Ngăn chặn giảm tốc độ đột ngột từ chế độ tiết kiệm năng lượng thích ứng."),
        "low_power_off" to ("Đảm bảo pin tiết kiệm tắt" to "Xóa cờ low_power toàn cục để giữ đồng hồ ổn định."),
        "stay_awake_usb" to ("Giữ màn hình bật khi sạc" to "Ngăn màn hình tối dần khi đang kết nối nguồn."),
        "hwui_renderer" to ("Trình kết xuất HWUI Skiavk" to "Sử dụng Vulkan làm backend HWUI cho kết xuất giao diện."),
        "gpu_driver_opt" to ("Bật trình điều khiển GPU cho trò chơi" to "Cho phép chọn trình điều khiển đồ họa có thể cập nhật."),
        "hw_overlays" to ("Hợp thành SurfaceFlinger GPU" to "Chuyển thành phần hình ảnh màn hình sang GPU SurfaceFlinger."),
        "shader_cache" to ("Skia GLES đa luồng" to "Bật đường đi vẽ song song cho shader nặng."),
        "phantom_procs" to ("Giới hạn tiến trình Phantom 128" to "Ngăn chặn các tiến trình nền bị đóng đột ngột."),
        "cached_freezer" to ("Đóng băng ứng dụng đệm" to "Đóng băng các ứng dụng đang chờ để tiết kiệm CPU."),
        "wifi_scan_throttle" to ("Giới hạn quét Wi-Fi nền" to "Giảm việc quét lại Wi-Fi không cần thiết khi chơi game."),
        "ble_scan_off" to ("Tắt quét BLE nền" to "Dừng quét BLE tự động khi Bluetooth bị tắt."),
        "thermal_status" to ("Trạng thái nhiệt độ bình thường" to "Đặt thermalservice override-status thành 0 (bình thường)."),
        "app_standby" to ("Bật App Standby" to "Giới hạn hoạt động nền của các ứng dụng ít sử dụng."),
        "storage_fstrim" to ("Tối ưu hóa TRIM bộ nhớ" to "Chạy dọn dẹp khối trống trên bộ nhớ flash nội bộ."),
        "art_dexopt_bg" to ("Dịch vụ ART nền" to "Chạy công việc tối ưu hóa bytecode nền của Android."),
        "game_mode" to ("Chế độ trò chơi theo gói" to "Đặt hồ sơ Android Game Mode cho gói trò chơi mục tiêu."),
        "game_overlay" to ("Thu nhỏ độ phân giải trò chơi" to "Giảm tỷ lệ render nội bộ của trò chơi (fps= được kích hoạt trên Android 13+)."),
        "compile_game" to ("Biên dịch trò chơi ART" to "Biên dịch bytecode cho một gói trò chơi duy nhất để tải mượt mà hơn.")
    )
)
fun TweakItem.localizedCategory(langCode: String): String = when (langCode) {
"id" -> categoryLabelId
"en" -> categoryLabelEn
else -> CATEGORY_TR[langCode]?.get(category) ?: categoryLabelEn
}
fun TweakItem.localizedTitle(langCode: String): String = when (langCode) {
"id" -> titleId
"en" -> titleEn
else -> TWEAK_TR[langCode]?.get(id)?.first ?: titleEn
}
fun TweakItem.localizedDesc(langCode: String): String = when (langCode) {
"id" -> descId
"en" -> descEn
else -> TWEAK_TR[langCode]?.get(id)?.second ?: descEn
}
