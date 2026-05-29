package com.example.wallpaper

import android.content.Context
import android.content.SharedPreferences

enum class WallpaperTheme(
    val id: String,
    val displayName: String,
    val backgroundColor: Long,
    val accentColor1: Long,
    val accentColor2: Long,
    val waveColor: Long
) {
    COSMIC("COSMIC", "Cosmic Space", 0xFF0A0C1B, 0xFF3DCEE3, 0xFF8A2BE2, 0x243DCEE3),
    CYBERPUNK("CYBERPUNK", "Cyberpunk Neon", 0xFF05050A, 0xFFFF007F, 0xFF00F0FF, 0x1AFFFF00),
    SUNSET("SUNSET", "Sunset Breeze", 0xFF15091D, 0xFFFF5E62, 0xFFFF9966, 0x22FF5E62),
    EMERALD("EMERALD", "Emerald Aura", 0xFF051008, 0xFF00FF87, 0xFF60EFFF, 0x1D00FF87),
    MATRIX("MATRIX", "Matrix Rain", 0xFF000500, 0xFF00FF41, 0xFF008F11, 0x1500FF41),
    MONOCHROME("MONOCHROME", "Monochrome Slate", 0xFF121212, 0xFFE0E0E0, 0xFF757575, 0x1CE0E0E0);

    companion object {
        fun fromId(id: String): WallpaperTheme {
            return entries.find { it.id == id } ?: COSMIC
        }
    }
}

data class WallpaperConfig(
    val theme: WallpaperTheme = WallpaperTheme.COSMIC,
    val particleCount: Int = 60,
    val particleSpeed: Float = 2.0f,
    val particleSize: Float = 5.0f,
    val connectParticles: Boolean = true,
    val waveAmplitude: Float = 40.0f, // in dp
    val waveSpeed: Float = 1.5f,
    val touchRipples: Boolean = true
)

object WallpaperConfigRepository {
    private const val PREFS_NAME = "quantum_flow_prefs"
    private const val KEY_THEME = "theme"
    private const val KEY_PARTICLE_COUNT = "particle_count"
    private const val KEY_PARTICLE_SPEED = "particle_speed"
    private const val KEY_PARTICLE_SIZE = "particle_size"
    private const val KEY_CONNECT_PARTICLES = "connect_particles"
    private const val KEY_WAVE_AMPLITUDE = "wave_amplitude"
    private const val KEY_WAVE_SPEED = "wave_speed"
    private const val KEY_TOUCH_RIPPLES = "touch_ripples"

    fun loadConfig(context: Context): WallpaperConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val themeId = prefs.getString(KEY_THEME, WallpaperTheme.COSMIC.id) ?: WallpaperTheme.COSMIC.id
        return WallpaperConfig(
            theme = WallpaperTheme.fromId(themeId),
            particleCount = prefs.getInt(KEY_PARTICLE_COUNT, 60),
            particleSpeed = prefs.getFloat(KEY_PARTICLE_SPEED, 2.0f),
            particleSize = prefs.getFloat(KEY_PARTICLE_SIZE, 5.0f),
            connectParticles = prefs.getBoolean(KEY_CONNECT_PARTICLES, true),
            waveAmplitude = prefs.getFloat(KEY_WAVE_AMPLITUDE, 40.0f),
            waveSpeed = prefs.getFloat(KEY_WAVE_SPEED, 1.5f),
            touchRipples = prefs.getBoolean(KEY_TOUCH_RIPPLES, true)
        )
    }

    fun saveConfig(context: Context, config: WallpaperConfig) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_THEME, config.theme.id)
            .putInt(KEY_PARTICLE_COUNT, config.particleCount)
            .putFloat(KEY_PARTICLE_SPEED, config.particleSpeed)
            .putFloat(KEY_PARTICLE_SIZE, config.particleSize)
            .putBoolean(KEY_CONNECT_PARTICLES, config.connectParticles)
            .putFloat(KEY_WAVE_AMPLITUDE, config.waveAmplitude)
            .putFloat(KEY_WAVE_SPEED, config.waveSpeed)
            .putBoolean(KEY_TOUCH_RIPPLES, config.touchRipples)
            .apply()
    }

    fun registerListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }
}
