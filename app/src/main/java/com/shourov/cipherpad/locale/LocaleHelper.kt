package com.shourov.cipherpad.locale

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocaleHelper {
    private const val PREFS = "cipherpad_prefs"
    private const val KEY = "app_language"
    const val SYSTEM = "system"

    val options: List<Pair<String, String>> = listOf(
        "en" to "English",
        "bn" to "বাংলা"
    )

    fun saved(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY, SYSTEM) ?: SYSTEM
    }

    fun save(context: Context, tag: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, tag)
            .apply()
    }

    fun wrap(base: Context): Context {
        val tag = saved(base)
        if (tag == SYSTEM) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
