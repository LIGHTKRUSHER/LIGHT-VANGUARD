package com.lightkrusher.vanguard.model

enum class AppTab { HOME, TWEAKS, SYSTEM, LOGS, ABOUT }

enum class GlowTheme(val id: String, val label: String) {
    CYAN("cyan", "Cyber Cyan"),
    EMERALD("emerald", "Vanguard Emerald"),
    AMBER("amber", "Solar Amber")
}

enum class MotionMode(val id: String) {
    FULL("full"),
    REDUCED("reduced")
}

data class TweakItem(
    val id: String,
    val category: String,
    val categoryLabelId: String,
    val categoryLabelEn: String,
    val titleId: String,
    val titleEn: String,
    val descId: String,
    val descEn: String,
    val iconId: String,
    val active: Boolean
)

data class TelemetryState(
    val batteryTempC: Double = 0.0,
    val batteryLevel: Int = 0,
    val ramPercent: Int = 0,
    val ramUsedMb: Long = 0,
    val ramTotalMb: Long = 0,
    val cpuLoadPercent: Int = -1,
    val gpuLoadPercent: Int = -1,
    val accessState: String = "SHIZUKU_NOT_RUNNING"
)

data class ManualSpec(
    val options: List<String>,
    val buildCommand: (String) -> String
)

fun manualSpecFor(title: String): ManualSpec? {
    val low = title.lowercase()
    return when {
        low.contains("animasi") || low.contains("animation") || low.contains("skala") ->
            ManualSpec(listOf("0.0x", "0.25x", "0.5x", "1.0x")) { v ->
                val n = Regex("[0-9.]+").find(v)?.value ?: "0.5"
                "settings put global window_animation_scale $n && " +
                    "settings put global transition_animation_scale $n && " +
                    "settings put global animator_duration_scale $n"
            }
        low.contains("refresh") || low.contains("hz") || low.contains("fps") ->
            ManualSpec(listOf("60 Hz", "90 Hz", "120 Hz", "144 Hz")) { v ->
                val n = Regex("[0-9]+").find(v)?.value ?: "90"
                "settings put system peak_refresh_rate $n && settings put system min_refresh_rate $n"
            }
        low.contains("phantom") ->
            ManualSpec(listOf("32", "64", "128", "256")) { v ->
                "device_config put activity_manager max_phantom_processes $v && " +
                    "device_config put activity_manager settings_enable_monitor_phantom_procs false"
            }
        low.contains("thermal") || low.contains("termal") ->
            ManualSpec(listOf("0", "1", "2")) { v ->
                "cmd thermalservice override-status $v"
            }
        else -> null
    }
}

fun moduleTagFor(title: String): String {
    val low = title.lowercase()
    return when {
        low.contains("gpu") || low.contains("shader") || low.contains("gles") || low.contains("driver") -> "LIGHT GPU"
        low.contains("refresh") || low.contains("sentuhan") || low.contains("animasi") || low.contains("blur") -> "LIGHT TOUCH"
        low.contains("ram") || low.contains("phantom") || low.contains("freezer") || low.contains("scan") -> "LIGHT RAM"
        low.contains("thermal") || low.contains("termal") || low.contains("dexopt") ||
            low.contains("storage") || low.contains("standby") -> "LIGHT SYS"
        else -> "LIGHT CPU"
    }
}
