package com.lightkrusher.vanguard.data

import com.lightkrusher.vanguard.model.TelemetryState
import com.lightkrusher.vanguard.model.TweakItem

interface VanguardBackend {
    fun getCatalog(): List<TweakItem>
    fun getTelemetry(): TelemetryState
    fun getLogs(): List<String>
    fun getInstalledApps(): List<String>
    fun requestShizukuPermission()
    fun toggleTweak(id: String, active: Boolean): Boolean
    fun applyPreset(preset: String): Result<Set<String>>
    fun restoreAll(): Int
    fun exportPresetJson(profileName: String): String
    fun importPresetJson(rawJson: String): Result<Set<String>>
    fun clearLogs()
    fun runShellCommand(command: String): Boolean
    fun runShellCommandOutput(command: String): Result<String>
}

class StubVanguardBackend : VanguardBackend {
    override fun getCatalog(): List<TweakItem> = emptyList()
    override fun getTelemetry(): TelemetryState = TelemetryState()
    override fun getLogs(): List<String> = listOf("[INFO] Bridge Shizuku belum terhubung.")
    override fun getInstalledApps(): List<String> = emptyList()
    override fun requestShizukuPermission() = Unit
    override fun toggleTweak(id: String, active: Boolean): Boolean = false
    override fun applyPreset(preset: String): Result<Set<String>> =
        Result.failure(IllegalStateException("Shizuku belum terhubung."))
    override fun restoreAll(): Int = 0
    override fun exportPresetJson(profileName: String): String =
        """{"app": "LIGHT Vanguard", "profile": "$profileName", "activeTweaks": []}"""
    override fun importPresetJson(rawJson: String): Result<Set<String>> =
        Result.failure(IllegalStateException("Shizuku belum terhubung."))
    override fun clearLogs() = Unit
    override fun runShellCommand(command: String): Boolean = false
    override fun runShellCommandOutput(command: String): Result<String> =
        Result.failure(IllegalStateException("Shizuku belum terhubung."))
}
