package com.birthdayheadsup.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.birthdayheadsup.app.data.model.AccentColor
import com.birthdayheadsup.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "birthday_heads_up_settings"
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.DEFAULT,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0,
    val permissionsPromptedOnce: Boolean = false
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val DEFAULT_REMINDER_HOUR = intPreferencesKey("default_reminder_hour")
        val DEFAULT_REMINDER_MINUTE = intPreferencesKey("default_reminder_minute")
        val PERMISSIONS_PROMPTED = booleanPreferencesKey("permissions_prompted_once")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            themeMode = ThemeMode.fromStorage(prefs[Keys.THEME_MODE]),
            accentColor = AccentColor.fromStorage(prefs[Keys.ACCENT_COLOR]),
            defaultReminderHour = prefs[Keys.DEFAULT_REMINDER_HOUR] ?: 9,
            defaultReminderMinute = prefs[Keys.DEFAULT_REMINDER_MINUTE] ?: 0,
            permissionsPromptedOnce = prefs[Keys.PERMISSIONS_PROMPTED] ?: false
        )
    }

    suspend fun getSettingsOnce(): AppSettings = settings.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentColor(accent: AccentColor) {
        context.settingsDataStore.edit { it[Keys.ACCENT_COLOR] = accent.name }
    }

    suspend fun setDefaultReminderTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit {
            it[Keys.DEFAULT_REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DEFAULT_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setPermissionsPromptedOnce(prompted: Boolean) {
        context.settingsDataStore.edit { it[Keys.PERMISSIONS_PROMPTED] = prompted }
    }

    suspend fun applyBackupSettings(
        themeMode: ThemeMode,
        accentColor: AccentColor,
        defaultHour: Int,
        defaultMinute: Int
    ) {
        context.settingsDataStore.edit {
            it[Keys.THEME_MODE] = themeMode.name
            it[Keys.ACCENT_COLOR] = accentColor.name
            it[Keys.DEFAULT_REMINDER_HOUR] = defaultHour.coerceIn(0, 23)
            it[Keys.DEFAULT_REMINDER_MINUTE] = defaultMinute.coerceIn(0, 59)
        }
    }
}
