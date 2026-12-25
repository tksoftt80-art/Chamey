package app.chamey.android

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocaleStore {
    private const val PREFS = "chamey_locale"
    private const val KEY = "locale"

    fun read(context: Context): String {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        if (stored == "en" || stored == "ro") {
            return stored
        }
        val device = Locale.getDefault().language.lowercase(Locale.ROOT)
        return if (device == "ro") "ro" else "en"
    }

    fun write(context: Context, locale: String) {
        val normalized = if (locale == "ro") "ro" else "en"
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, normalized)
            .apply()
    }

    fun wrap(context: Context): Context {
        val locale = Locale.forLanguageTag(read(context))
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }
}
