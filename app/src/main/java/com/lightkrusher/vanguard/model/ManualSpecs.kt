package com.lightkrusher.vanguard.model

import android.os.Build

const val DEFAULT_GAME_PACKAGE = "com.mobile.legends"

data class ManualSpec(
    val options: List<String>,
    val needsPackage: Boolean = false,
    val buildCommand: (value: String, targetPackage: String) -> String
)

private fun safePkg(raw: String): String {
    val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9._]"), "")
    return cleaned.ifEmpty { DEFAULT_GAME_PACKAGE }
}

fun manualSpecFor(titleOrId: String): ManualSpec? {
    val k = titleOrId.lowercase()
    return when {
        k.contains("anim") || k.contains("アニメ") || k.contains("动画") || k.contains("анимац") -> ManualSpec(
            options = listOf("0.0x", "0.25x", "0.5x", "0.75x", "1.0x"),
            buildCommand = { v, _ ->
                val n = v.removeSuffix("x")
                "settings put global window_animation_scale $n && settings put global transition_animation_scale $n && settings put global animator_duration_scale $n"
            }
        )
        k.contains("refresh") || k.contains("hz") || k.contains("リフレッシュ") || k.contains("刷新率") || k.contains("герцов") -> ManualSpec(
            options = listOf("60 Hz", "90 Hz", "120 Hz", "Auto"),
            buildCommand = { v, _ ->
                if (v == "Auto") {
                    "settings delete system peak_refresh_rate && settings delete system min_refresh_rate"
                } else {
                    val hz = v.substringBefore(" ")
                    "settings put system peak_refresh_rate $hz && settings put system min_refresh_rate $hz"
                }
            }
        )
        k.contains("pointer") || k.contains("sentuh") || k.contains("タッチ") || k.contains("触控") || k.contains("táctil") || k.contains("toque") || k.contains("касани") -> ManualSpec(
            options = listOf("0", "2", "4", "6", "7"),
            buildCommand = { v, _ -> "settings put system pointer_speed $v" }
        )
        k.contains("blur") || k.contains("ぼかし") || k.contains("模糊") || k.contains("размыт") -> ManualSpec(
            options = listOf("Mati (1)", "Aktif (0)"),
            buildCommand = { v, _ ->
                val flag = if (v.contains("(1)")) "1" else "0"
                "settings put global disable_window_blurs $flag"
            }
        )
        k.contains("fixed_perf") || k.contains("performa tetap") || k.contains("performance mode") || k.contains("固定パフォーマンス") || k.contains("固定性能") || k.contains("rendimiento fijo") || k.contains("desempenho fixo") || k.contains("фиксированная") -> ManualSpec(
            options = listOf("ON", "OFF"),
            buildCommand = { v, _ ->
                "cmd power set-fixed-performance-mode-enabled ${if (v == "ON") "true" else "false"}"
            }
        )
        k.contains("adaptive_power") || k.contains("adaptif") || k.contains("adaptive") || k.contains("適応型") || k.contains("自适应") || k.contains("adaptativo") || k.contains("адаптивн") -> ManualSpec(
            options = listOf("Tahan (false)", "Normal (true)"),
            buildCommand = { v, _ ->
                val b = if (v.contains("false")) "false" else "true"
                "cmd power set-adaptive-power-saver-enabled $b"
            }
        )
        k.contains("low_power") || k.contains("hemat baterai") || k.contains("battery saver") || k.contains("省電力") || k.contains("省电") || k.contains("ahorro") || k.contains("economia") || k.contains("энергосбер") -> ManualSpec(
            options = listOf("Mati (0)", "Aktif (1)"),
            buildCommand = { v, _ ->
                val flag = if (v.contains("(0)")) "0" else "1"
                "settings put global low_power $flag"
            }
        )
        k.contains("stay_awake") || k.contains("saat cas") || k.contains("charging") || k.contains("充電中") || k.contains("充电时") || k.contains("cargar") || k.contains("carregar") || k.contains("зарядк") -> ManualSpec(
            options = listOf("0 (Off)", "1 (AC)", "2 (USB)", "3 (AC+USB)"),
            buildCommand = { v, _ ->
                "settings put global stay_on_while_plugged_in ${v.substringBefore(" ")}"
            }
        )
        k.contains("hwui") || k.contains("skiavk") -> ManualSpec(
            options = listOf("skiavk", "skiagl", "opengl"),
            buildCommand = { v, _ -> "setprop debug.hwui.renderer $v" }
        )
        k.contains("driver") || k.contains("ドライバ") || k.contains("驱动") || k.contains("драйвер") -> ManualSpec(
            options = listOf("Default (0)", "All Apps (1)"),
            buildCommand = { v, _ ->
                val flag = if (v.contains("(1)")) "1" else "0"
                "settings put global updatable_driver_all_apps $flag"
            }
        )
        k.contains("surfaceflinger") || k.contains("hw_overlays") -> ManualSpec(
            options = listOf("GPU (1)", "Normal (0)"),
            buildCommand = { v, _ ->
                val flag = if (v.contains("(1)")) "1" else "0"
                "service call SurfaceFlinger 1008 i32 $flag"
            }
        )
        k.contains("shader") || k.contains("renderengine") || k.contains("threaded") || k.contains("マルチスレッド") || k.contains("多线程") || k.contains("multihilo") || k.contains("multithread") || k.contains("многопоточ") -> ManualSpec(
            options = listOf("skiaglthreaded", "skiavkthreaded", "skiagl"),
            buildCommand = { v, _ -> "setprop debug.renderengine.backend $v" }
        )
        k.contains("phantom") || k.contains("幻影") -> ManualSpec(
            options = listOf("32", "64", "128", "256"),
            buildCommand = { v, _ ->
                "device_config put activity_manager max_phantom_processes $v && device_config put activity_manager settings_enable_monitor_phantom_procs false"
            }
        )
        k.contains("freezer") || k.contains("凍結") || k.contains("冻结") || k.contains("congel") || k.contains("замороз") -> ManualSpec(
            options = listOf("true", "false", "default"),
            buildCommand = { v, _ ->
                if (v == "default") {
                    "device_config delete activity_manager_native_boot use_freezer"
                } else {
                    "device_config put activity_manager_native_boot use_freezer $v"
                }
            }
        )
        k.contains("wifi") || k.contains("wi-fi") -> ManualSpec(
            options = listOf("Throttle (1)", "Bebas (0)"),
            buildCommand = { v, _ ->
                val flag = if (v.contains("(1)")) "1" else "0"
                "settings put global wifi_scan_throttle_enabled $flag"
            }
        )
        k.contains("ble") || k.contains("bluetooth") -> ManualSpec(
            options = listOf("Mati (0)", "Aktif (1)"),
            buildCommand = { v, _ ->
                val flag = if (v.contains("(0)")) "0" else "1"
                "settings put global ble_scan_always_enabled $flag"
            }
        )
        k.contains("thermal") || k.contains("termal") || k.contains("温度") || k.contains("温控") || k.contains("térmic") || k.contains("термо") -> ManualSpec(
            options = listOf("0 (None)", "1 (Light)", "2 (Moderate)", "Reset"),
            buildCommand = { v, _ ->
                if (v == "Reset") {
                    "cmd thermalservice reset"
                } else {
                    "cmd thermalservice override-status ${v.substringBefore(" ")}"
                }
            }
        )
        k.contains("standby") || k.contains("スタンバイ") || k.contains("待机") -> ManualSpec(
            options = listOf("Aktif (1)", "Mati (0)"),
            buildCommand = { v, _ ->
                val flag = if (v.contains("(1)")) "1" else "0"
                "settings put global app_standby_enabled $flag"
            }
        )
        k.contains("fstrim") || k.contains("trim") -> ManualSpec(
            options = listOf("Jalankan TRIM"),
            buildCommand = { _, _ -> "sm fstrim" }
        )
        k.contains("game_mode") || k.contains("mode game") || k.contains("game mode") -> ManualSpec(
            options = listOf("performance", "standard", "battery"),
            needsPackage = true,
            buildCommand = { v, rawPkg ->
                val pkg = safePkg(rawPkg)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    "cmd game mode $v $pkg"
                } else {
                    "echo Game Mode butuh Android 12+"
                }
            }
        )
        k.contains("game_overlay") || k.contains("downscale") -> ManualSpec(
            options = listOf("1.0", "0.9", "0.85", "0.8", "0.75", "0.7", "reset"),
            needsPackage = true,
            buildCommand = { v, rawPkg ->
                val pkg = safePkg(rawPkg)
                when {
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ->
                        "echo game_overlay butuh Android 12+"
                    v == "reset" ->
                        "device_config delete game_overlay $pkg"
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                        "device_config put game_overlay $pkg mode=2,downscaleFactor=$v,fps=60"
                    else ->
                        "device_config put game_overlay $pkg mode=2,downscaleFactor=$v"
                }
            }
        )
        k.contains("compile_game") || k.contains("kompilasi game") || k.contains("art game compile") -> ManualSpec(
            options = listOf("speed-profile", "quicken", "speed", "reset"),
            needsPackage = true,
            buildCommand = { v, rawPkg ->
                val pkg = safePkg(rawPkg)
                if (v == "reset") {
                    "cmd package compile --reset $pkg"
                } else {
                    "cmd package compile -m $v -f $pkg"
                }
            }
        )
        k.contains("dexopt") -> ManualSpec(
          options = listOf("bg-dexopt-job", "speed-profile", "quicken"),
buildCommand = { v, _ ->
if (v == "bg-dexopt-job") {
"cmd package bg-dexopt-job"
} else {
"cmd package compile -m $v -a"
}
}
)
else -> null
}
}
