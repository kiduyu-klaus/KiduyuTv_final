package com.kiduyuk.klausk.kiduyutv.util

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

/**
 * Applies the language picked in Settings.
 *
 * Every activity funnels its base context through [wrap], so Compose and the
 * resource system resolve strings in the chosen locale. Wrapping the base
 * context (instead of relying on AppCompat's per-app locales) keeps the
 * behaviour identical on every supported API level and for the plain
 * ComponentActivity screens the app is built on.
 */
object AppLocale {

    /** Returns [base] untouched while the user follows the device language. */
    fun wrap(base: Context): Context {
        val tag = SettingsManager.readAppLanguage(base)
        if (tag.isBlank()) return base
        val locale = Locale.forLanguageTag(tag)
        if (locale.language.isEmpty()) return base

        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLocales(LocaleList(locale))
        return base.createConfigurationContext(configuration)
    }

    /** Persists [language] and recreates [activity] so the new locale takes effect. */
    fun apply(activity: Activity, language: AppLanguage) {
        SettingsManager(activity).saveAppLanguage(language.tag)
        activity.recreate()
    }
}
