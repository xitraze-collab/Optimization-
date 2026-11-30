package com.example.data

enum class AntiLagFeatureId {
    NETWORK_AND_LATENCY,
    SMOOTH_FPS_BOOST,
    RAM_AND_PRIORITY
}

data class AntiLagFeatureState(
    val id: AntiLagFeatureId,
    val title: String,
    val description: String,
    val badge: String,
    val isEnabled: Boolean = false,
    val isApplying: Boolean = false,
    val lastStatusText: String? = null,
    val executedCommands: List<String> = emptyList()
)

enum class GameVariant(
    val displayName: String,
    val subtitle: String,
    val packageName: String
) {
    FREE_FIRE(
        displayName = "Free Fire",
        subtitle = "Обычная версия",
        packageName = "com.dts.freefireth"
    ),
    FREE_FIRE_MAX(
        displayName = "Free Fire MAX",
        subtitle = "Улучшенная графика",
        packageName = "com.dts.freefiremax"
    )
}

data class GameAvailability(
    val variant: GameVariant,
    val isInstalled: Boolean
)

data class DeviceTelemetry(
    val freeRamMb: Long = 0L,
    val totalRamMb: Long = 0L,
    val refreshRateHz: Int = 60,
    val cpuCores: Int = 4
)
