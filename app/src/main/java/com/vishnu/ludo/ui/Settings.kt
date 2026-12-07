package com.vishnu.ludo.ui

import android.app.ActivityManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** Graphics quality. AUTO picks LOW on phones with little memory or few cores. */
enum class GraphicsMode { AUTO, HIGH, LOW }

/** Player settings kept on the phone (not synced: they belong to the device). */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** True when this phone looks too weak for the full effects. */
    val weakPhone: Boolean = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        am.isLowRamDevice || mem.totalMem < 3L * 1024 * 1024 * 1024 || Runtime.getRuntime().availableProcessors() <= 4
    }.getOrDefault(false)

    var sound by mutableStateOf(prefs.getBoolean("sound", true))
        private set
    var haptics by mutableStateOf(prefs.getBoolean("haptics", true))
        private set
    var graphics by mutableStateOf(runCatching { GraphicsMode.valueOf(prefs.getString("graphics", "AUTO")!!) }.getOrDefault(GraphicsMode.AUTO))
        private set
    var notifications by mutableStateOf(prefs.getBoolean("notifications", true))
        private set
    var language by mutableStateOf(prefs.getString("language", "en")!!)
        private set

    val lowGraphics: Boolean
        get() = graphics == GraphicsMode.LOW || (graphics == GraphicsMode.AUTO && weakPhone)

    fun updateSound(on: Boolean) { sound = on; prefs.edit().putBoolean("sound", on).apply() }
    fun updateHaptics(on: Boolean) { haptics = on; prefs.edit().putBoolean("haptics", on).apply() }
    fun updateGraphics(mode: GraphicsMode) { graphics = mode; prefs.edit().putString("graphics", mode.name).apply() }
    fun updateNotifications(on: Boolean) { notifications = on; prefs.edit().putBoolean("notifications", on).apply() }
    fun updateLanguage(code: String) { language = code; prefs.edit().putString("language", code).apply() }
}

/** True when effects should be cut back (static background, fewer particles, no idle animations). */
val LocalLowGraphics = staticCompositionLocalOf { false }
