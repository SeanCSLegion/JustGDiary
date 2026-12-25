package com.cov.justdiary.app

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.cov.justdiary.model.AppLanguage
import com.cov.justdiary.service.SettingsEffects

internal class PlatformAppearance {
    fun applyNightMode(themeMode: String) {
        val mode = when (SettingsEffects.nightModeFor(themeMode)) {
            SettingsEffects.NightMode.Light -> AppCompatDelegate.MODE_NIGHT_NO
            SettingsEffects.NightMode.Dark -> AppCompatDelegate.MODE_NIGHT_YES
            SettingsEffects.NightMode.FollowSystem -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun applyLanguage(appLanguage: String) {
        val tag = AppLanguage.localeTag(appLanguage)
        val locales = if (tag == null) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
