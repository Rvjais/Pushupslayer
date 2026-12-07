package com.example.pushupsslayer.domain.config

/**
 * Configurable product identity and brand strings for PushUp Slayer.
 */
data class BrandConfig(
    val appName: String = "PushUp Slayer",
    val subtitle: String = "COMPETITIVE FITNESS ARENA",
    val supportedDurationsSeconds: List<Int> = listOf(30, 60, 90),
    val defaultBackendUrl: String = "https://pushup-slayer-backend.onrender.com",
) {
    companion object {
        val Default = BrandConfig()
    }
}
