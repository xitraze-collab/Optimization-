package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.Uri
import android.view.Display
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.optimizerDataStore by preferencesDataStore(name = "optimiz_prefs")

class OptimizerRepository(
    private val context: Context,
    private val shizukuManager: ShizukuManager
) {
    companion object {
        private val KEY_LATENCY = booleanPreferencesKey("feature_latency_enabled")
        private val KEY_FPS = booleanPreferencesKey("feature_fps_enabled")
        private val KEY_RAM = booleanPreferencesKey("feature_ram_enabled")
    }

    val savedFeatureStatesFlow: Flow<Map<AntiLagFeatureId, Boolean>> =
        context.optimizerDataStore.data.map { prefs ->
            mapOf(
                AntiLagFeatureId.NETWORK_AND_LATENCY to (prefs[KEY_LATENCY] ?: false),
                AntiLagFeatureId.SMOOTH_FPS_BOOST to (prefs[KEY_FPS] ?: false),
                AntiLagFeatureId.RAM_AND_PRIORITY to (prefs[KEY_RAM] ?: false)
            )
        }

    suspend fun saveFeatureState(id: AntiLagFeatureId, enabled: Boolean) {
        val key = when (id) {
            AntiLagFeatureId.NETWORK_AND_LATENCY -> KEY_LATENCY
            AntiLagFeatureId.SMOOTH_FPS_BOOST -> KEY_FPS
            AntiLagFeatureId.RAM_AND_PRIORITY -> KEY_RAM
        }
        context.optimizerDataStore.edit { prefs ->
            prefs[key] = enabled
        }
    }

    suspend fun applyAntiLagFeature(
        id: AntiLagFeatureId,
        enable: Boolean
    ): Result<List<String>> {
        val commands = buildCommandsForFeature(id, enable)
        return shizukuManager.executeCommands(commands).map { results ->
            results.map { result ->
                val shortCmd = result.command.substringBefore(" com.dts").take(42)
                if (result.isSuccess) {
                    "OK: $shortCmd"
                } else {
                    "(${result.exitCode}) $shortCmd"
                }
            }
        }
    }

    private fun buildCommandsForFeature(
        id: AntiLagFeatureId,
        enable: Boolean
    ): List<String> = when (id) {
        AntiLagFeatureId.NETWORK_AND_LATENCY -> if (enable) {
            listOf(
                "settings put global window_animation_scale 0.5",
                "settings put global transition_animation_scale 0.5",
                "settings put global animator_duration_scale 0.5",
                "cmd wifi set-scan-always-available disabled",
                "cmd activity set-standby-bucket com.dts.freefireth active",
                "cmd activity set-standby-bucket com.dts.freefiremax active"
            )
        } else {
            listOf(
                "settings put global window_animation_scale 1.0",
                "settings put global transition_animation_scale 1.0",
                "settings put global animator_duration_scale 1.0"
            )
        }

        AntiLagFeatureId.SMOOTH_FPS_BOOST -> if (enable) {
            listOf(
                "cmd game mode performance com.dts.freefireth",
                "cmd game mode performance com.dts.freefiremax",
                "cmd power set-fixed-performance-mode-enabled true",
                "cmd package compile -m speed-profile -f com.dts.freefireth",
                "cmd package compile -m speed-profile -f com.dts.freefiremax"
            )
        } else {
            listOf(
                "cmd game mode standard com.dts.freefireth",
                "cmd game mode standard com.dts.freefiremax",
                "cmd power set-fixed-performance-mode-enabled false"
            )
        }

        AntiLagFeatureId.RAM_AND_PRIORITY -> if (enable) {
            listOf(
                "am kill-all",
                "pm trim-caches 512M",
                "cmd deviceidle whitelist +com.dts.freefireth",
                "cmd deviceidle whitelist +com.dts.freefiremax",
                "cmd appops set com.dts.freefireth RUN_IN_BACKGROUND allow",
                "cmd appops set com.dts.freefiremax RUN_IN_BACKGROUND allow"
            )
        } else {
            listOf(
                "cmd deviceidle whitelist -com.dts.freefireth",
                "cmd deviceidle whitelist -com.dts.freefiremax"
            )
        }
    }

    suspend fun readDeviceTelemetry(): DeviceTelemetry = withContext(Dispatchers.Default) {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)
        val totalMb = (memoryInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val freeMb = (memoryInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)

        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val hz = display?.refreshRate?.toInt()?.coerceAtLeast(60) ?: 60

        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        DeviceTelemetry(
            freeRamMb = freeMb,
            totalRamMb = totalMb,
            refreshRateHz = hz,
            cpuCores = cores
        )
    }

    fun checkInstalledGames(): List<GameAvailability> {
        return GameVariant.entries.map { variant ->
            val installed = isPackageInstalled(variant.packageName)
            GameAvailability(variant = variant, isInstalled = installed)
        }
    }

    fun launchGame(variant: GameVariant): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(variant.packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        context.startActivity(intent)
        return true
    }

    fun openGameInPlayStore(variant: GameVariant) {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=${variant.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=${variant.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        runCatching { context.startActivity(marketIntent) }
            .onFailure { runCatching { context.startActivity(webIntent) } }
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }
}
