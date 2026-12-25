package app.chamey.android

import android.content.Context

enum class ThemeMode { Dark, Light, System }

object ThemeStore {
    private const val PREFS = "chamey_theme"
    private const val KEY = "mode"

    fun read(context: Context): ThemeMode {
        return when (context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "dark")) {
            "light" -> ThemeMode.Light
            "system" -> ThemeMode.System
            else -> ThemeMode.Dark
        }
    }

    fun write(context: Context, mode: ThemeMode) {
        val value = when (mode) {
            ThemeMode.Light -> "light"
            ThemeMode.System -> "system"
            ThemeMode.Dark -> "dark"
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, value).apply()
    }
}
