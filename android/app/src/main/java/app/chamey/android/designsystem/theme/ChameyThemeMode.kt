package app.chamey.android.designsystem.theme

enum class ChameyThemeMode {
    DarkOled,
    Light,
    System,
}

object ChameyThemeResolution {
    fun isDark(mode: ChameyThemeMode, systemDark: Boolean): Boolean = when (mode) {
        ChameyThemeMode.DarkOled -> true
        ChameyThemeMode.Light -> false
        ChameyThemeMode.System -> systemDark
    }
}
