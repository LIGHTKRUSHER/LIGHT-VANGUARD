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
