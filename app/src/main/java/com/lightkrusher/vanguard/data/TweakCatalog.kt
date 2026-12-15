package com.lightkrusher.vanguard.data

import com.lightkrusher.vanguard.model.TweakItem

data class TweakDef(
    val id: String,
    val category: String,
    val categoryLabelId: String,
    val categoryLabelEn: String,
    val titleId: String,
    val titleEn: String,
    val descId: String,
    val descEn: String,
    val iconId: String,
    val enableCmd: String,
    val disableCmd: String
)

val VANGUARD_TWEAKS: List<TweakDef> = listOf(
    TweakDef(
        "anim_scale", "touch", "Layar & Sentuhan", "Display & Touch",
        "Skala Animasi Sistem", "System Animation Scale",
        "Percepat transisi jendela dan animator sistem ke 0.5x.",
        "Speed up window transitions and system animators to 0.5x.",
        "anim",
        "settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5",
        "settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0"
    ),
    TweakDef(
        "refresh_rate", "touch", "Layar & Sentuhan", "Display & Touch",
        "Kunci Refresh Rate Tinggi", "Lock High Refresh Rate",
        "Arahkan puncak dan batas bawah refresh rate layar ke 90 Hz.",
        "Set peak and minimum display refresh rate to 90 Hz.",
        "hz",
        "settings put system peak_refresh_rate 90 && settings put system min_refresh_rate 90",
        "settings delete system peak_refresh_rate && settings delete system min_refresh_rate"
    ),
    TweakDef(
        "pointer_speed", "touch", "Layar & Sentuhan", "Display & Touch",
        "Respons Sentuhan & Pointer", "Touch & Pointer Response",
        "Naikkan responsivitas input pointer dan sentuhan cepat.",
        "Increase pointer responsiveness and fast touch tracking.",
        "touch",
        "settings put system pointer_speed 3",
        "settings put system pointer_speed 0"
    ),
    TweakDef(
        "window_blur", "touch", "Layar & Sentuhan", "Display & Touch",
        "Matikan Blur Jendela Sistem", "Disable Window Blurs",
        "Kurangi beban kompositor dengan mematikan efek blur jendela.",
        "Reduce compositor overhead by disabling window-level blurs.",
        "blur",
        "settings put global disable_window_blurs 1",
        "settings put global disable_window_blurs 0"
    ),
    TweakDef(
        "fixed_perf", "cpu", "CPU & Daya", "CPU & Power",
        "Mode Performa Tetap", "Fixed Performance Mode",
        "Aktifkan mode performa tetap lewat layanan power Android.",
        "Enable fixed performance mode through Android power service.",
        "cpu",
        "cmd power set-fixed-performance-mode-enabled true",
        "cmd power set-fixed-performance-mode-enabled false"
    ),
    TweakDef(
        "adaptive_power", "cpu", "CPU & Daya", "CPU & Power",
        "Tahan Penghemat Daya Adaptif", "Disable Adaptive Power Saver",
        "Cegah pembatasan frekuensi mendadak saat sesi bermain.",
        "Prevent sudden throttling from adaptive power saver.",
        "power",
        "cmd power set-adaptive-power-saver-enabled false",
        "cmd power set-adaptive-power-saver-enabled true"
    ),
    TweakDef(
        "low_power_off", "cpu", "CPU & Daya", "CPU & Power",
        "Pastikan Hemat Baterai Nonaktif", "Keep Battery Saver Off",
        "Matikan flag low_power global agar clock tetap stabil.",
        "Clear global low_power flag to keep clocks steady.",
        "bat",
        "settings put global low_power 0",
        "settings put global low_power 0"
    ),
    TweakDef(
        "stay_awake_usb", "cpu", "CPU & Daya", "CPU & Power",
        "Layar Tetap Aktif Saat Cas", "Stay Awake While Charging",
        "Jaga layar tidak meredup otomatis ketika kabel daya terpasang.",
        "Keep screen awake while connected to power.",
        "usb",
        "settings put global stay_on_while_plugged_in 3",
        "settings put global stay_on_while_plugged_in 0"
    ),
    TweakDef(
        "hwui_renderer", "gpu", "GPU & Grafis", "GPU & Graphics",
        "Renderer HWUI Skiavk", "HWUI Skiavk Renderer",
        "Gunakan backend Vulkan pada renderer antarmuka HWUI.",
        "Use Vulkan backend for the HWUI UI renderer.",
        "gpu",
        "setprop debug.hwui.renderer skiavk",
        "setprop debug.hwui.renderer opengl"
    ),
    TweakDef(
        "gpu_driver_opt", "gpu", "GPU & Grafis", "GPU & Graphics",
        "Driver Grafis Game Opt-In", "Game Graphics Driver Opt-In",
        "Izinkan penggunaan driver grafis pembaruan untuk aplikasi.",
        "Allow updatable graphics driver selection for apps.",
        "driver",
        "settings put global updatable_driver_all_apps 1",
        "settings put global updatable_driver_all_apps 0"
    ),
    TweakDef(
        "hw_overlays", "gpu", "GPU & Grafis", "GPU & Graphics",
        "Komposisi GPU SurfaceFlinger", "GPU SurfaceFlinger Composition",
        "Arahkan komposisi layar melalui SurfaceFlinger GPU.",
        "Route layer composition through GPU SurfaceFlinger.",
        "sf",
        "service call SurfaceFlinger 1008 i32 1",
        "service call SurfaceFlinger 1008 i32 0"
    ),
    TweakDef(
        "shader_cache", "gpu", "GPU & Grafis", "GPU & Graphics",
        "Skia GLES Threaded Render", "Skia GLES Threaded Render",
        "Aktifkan jalur render multithread untuk beban shader berat.",
        "Enable threaded rendering path for heavy shader loads.",
        "shader",
        "setprop debug.renderengine.backend skiaglthreaded",
        "setprop debug.renderengine.backend skiagl"
    ),
    TweakDef(
        "phantom_procs", "ram", "RAM & Proses", "RAM & Processes",
        "Batas Phantom Process 128", "Phantom Process Limit 128",
        "Longgarkan batas proses latar belakang agar tidak mudah ditutup.",
        "Raise background phantom process cap to avoid abrupt kills.",
        "ram",
        "device_config put activity_manager max_phantom_processes 128 && device_config put activity_manager settings_enable_monitor_phantom_procs false",
        "device_config delete activity_manager max_phantom_processes && device_config put activity_manager settings_enable_monitor_phantom_procs true"
    ),
    TweakDef(
        "cached_freezer", "ram", "RAM & Proses", "RAM & Processes",
        "Freezer Aplikasi Cache", "Cached Apps Freezer",
        "Bekukan aplikasi di cache agar tidak mencuri siklus CPU.",
        "Freeze cached apps so they stop consuming CPU cycles.",
        "freeze",
        "device_config put activity_manager_native_boot use_freezer true",
        "device_config delete activity_manager_native_boot use_freezer"
    ),
    TweakDef(
        "wifi_scan_throttle", "ram", "RAM & Proses", "RAM & Processes",
        "Hemat Pemindaian Wi-Fi Latar", "Wi-Fi Background Scan Throttle",
        "Batasi pemindaian Wi-Fi berulang di latar belakang saat main.",
        "Throttle repeated background Wi-Fi scans while gaming.",
        "wifi",
        "settings put global wifi_scan_throttle_enabled 1",
        "settings put global wifi_scan_throttle_enabled 1"
    ),
    TweakDef(
        "ble_scan_off", "ram", "RAM & Proses", "RAM & Processes",
        "Matikan Scan Bluetooth Latar", "Disable BLE Background Scan",
        "Hentikan pemindaian BLE otomatis saat Bluetooth nonaktif.",
        "Stop passive BLE scanning when Bluetooth is off.",
        "ble",
        "settings put global ble_scan_always_enabled 0",
        "settings put global ble_scan_always_enabled 1"
    ),
    TweakDef(
        "thermal_status", "sys", "Sistem & Termal", "System & Thermal",
        "Override Status Termal Normal", "Thermal Status Override",
        "Atur status layanan termal ke level 0 (normal).",
        "Set thermal service override status to level 0 (none).",
        "thermal",
        "cmd thermalservice override-status 0",
        "cmd thermalservice reset"
    ),
    TweakDef(
        "app_standby", "sys", "Sistem & Termal", "System & Thermal",
        "Aktifkan App Standby", "Enable App Standby",
        "Batasi aktivitas aplikasi jarang dipakai di latar belakang.",
        "Restrict idle background apps via App Standby.",
        "standby",
        "settings put global app_standby_enabled 1",
        "settings put global app_standby_enabled 1"
    ),
    TweakDef(
        "storage_fstrim", "sys", "Sistem & Termal", "System & Thermal",
        "Optimasi TRIM Penyimpanan", "Storage TRIM Optimization",
        "Jalankan pembersihan blok kosong memori internal (fstrim).",
        "Run idle maintenance trim on internal flash storage.",
        "storage",
        "sm fstrim",
        "echo fstrim-done"
    ),
    TweakDef(
        "art_dexopt_bg", "sys", "Sistem & Termal", "System & Thermal",
        "Kompilasi ART Dexopt Latar", "ART Background Dexopt",
        "Picu optimasi bytecode aplikasi latar belakang Android.",
        "Trigger Android background bytecode optimization job.",
        "dexopt",
        "cmd package bg-dexopt-job",
        "echo dexopt-idle"
    ),
    TweakDef(
        "game_mode", "sys", "Sistem & Termal", "System & Thermal",
        "Mode Game Per-Paket", "Per-Package Game Mode",
        "Atur profil Game Mode Android khusus paket game pilihan.",
        "Set Android Game Mode profile for the target game package.",
        "game",
        "cmd game mode performance com.mobile.legends",
        "cmd game mode standard com.mobile.legends"
    ),
    TweakDef(
        "game_overlay", "gpu", "GPU & Grafis", "GPU & Graphics",
        "Downscale Resolusi Game", "Game Resolution Downscale",
        "Turunkan skala render internal game (fps= otomatis aktif di Android 13+).",
        "Lower internal game render scale (fps= activates on Android 13+).",
        "scale",
        "device_config put game_overlay com.mobile.legends mode=2,downscaleFactor=0.8",
        "device_config delete game_overlay com.mobile.legends"
    ),
    TweakDef(
         "compile_game", "sys", "Sistem & Termal", "System & Thermal",
"Kompilasi Game (ART)", "ART Game Compile",
"Kompilasi bytecode khusus satu paket game agar loading lebih ringan.",
"Compile bytecode for a single game package for smoother loading.",
"compile",
"cmd package compile -m speed-profile -f com.mobile.legends",
"cmd package compile --reset com.mobile.legends"
)
)
val PRESET_TWEAK_IDS: Map<String, Set<String>> = mapOf(
"Battery" to setOf(
"anim_scale", "cached_freezer", "wifi_scan_throttle", "ble_scan_off", "app_standby"
),
"Power Save" to setOf(
"anim_scale", "cached_freezer", "wifi_scan_throttle", "ble_scan_off", "app_standby"
),
"Balanced" to setOf(
"anim_scale", "cached_freezer", "wifi_scan_throttle", "ble_scan_off", "app_standby"
),
"Balance" to setOf(
"anim_scale", "cached_freezer", "wifi_scan_throttle", "ble_scan_off", "app_standby"
),
"Maximum" to setOf(
"anim_scale", "refresh_rate", "pointer_speed", "window_blur",
"fixed_perf", "adaptive_power", "low_power_off",
"phantom_procs", "cached_freezer", "wifi_scan_throttle", "ble_scan_off"
),
"Esports" to setOf(
"anim_scale", "refresh_rate", "pointer_speed", "window_blur",
"fixed_perf", "adaptive_power", "low_power_off",
"phantom_procs", "cached_freezer", "wifi_scan_throttle", "ble_scan_off"
),
"Vanguard Push" to VANGUARD_TWEAKS.map { it.id }.toSet()
)
fun TweakDef.toModel(active: Boolean): TweakItem = TweakItem(
id = id,
category = category,
categoryLabelId = categoryLabelId,
categoryLabelEn = categoryLabelEn,
titleId = titleId,
titleEn = titleEn,
descId = descId,
descEn = descEn,
iconId = iconId,
active = active
)
