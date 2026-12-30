package com.kiki.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kiki.app.data.model.AccentPalette
import com.kiki.app.data.model.ThemeMode
import com.kiki.app.data.model.WeekStartDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kikiDataStore: DataStore<Preferences> by preferencesDataStore(name = "kiki_settings_v2")

data class UserSettings(
    val userName: String = "Friend",
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentPalette: AccentPalette = AccentPalette.ROSE,
    val defaultFocusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val notificationsEnabled: Boolean = true,
    val reminderLeadMinutes: Int = 15,
    val weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
    val showProductivitySummaryOnHome: Boolean = true,
    val aiBackendUrl: String = ""
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val DEFAULT_FOCUS_MINUTES = intPreferencesKey("default_focus_minutes")
        val SHORT_BREAK_MINUTES = intPreferencesKey("short_break_minutes")
        val LONG_BREAK_MINUTES = intPreferencesKey("long_break_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_LEAD_MINUTES = intPreferencesKey("reminder_lead_minutes")
        val WEEK_START_DAY = stringPreferencesKey("week_start_day")
        val SHOW_SUMMARY_ON_HOME = booleanPreferencesKey("show_summary_on_home")
        val AI_BACKEND_URL = stringPreferencesKey("ai_backend_url")
    }

    val settingsFlow: Flow<UserSettings> = context.kikiDataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.USER_NAME] ?: "Friend",
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.LIGHT,
            accentPalette = prefs[Keys.ACCENT_PALETTE]?.let {
                runCatching { AccentPalette.valueOf(it) }.getOrNull()
            } ?: AccentPalette.ROSE,
            defaultFocusMinutes = prefs[Keys.DEFAULT_FOCUS_MINUTES] ?: 25,
            shortBreakMinutes = prefs[Keys.SHORT_BREAK_MINUTES] ?: 5,
            longBreakMinutes = prefs[Keys.LONG_BREAK_MINUTES] ?: 15,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            reminderLeadMinutes = prefs[Keys.REMINDER_LEAD_MINUTES] ?: 15,
            weekStartDay = prefs[Keys.WEEK_START_DAY]?.let {
                runCatching { WeekStartDay.valueOf(it) }.getOrNull()
            } ?: WeekStartDay.MONDAY,
            showProductivitySummaryOnHome = prefs[Keys.SHOW_SUMMARY_ON_HOME] ?: true,
            aiBackendUrl = prefs[Keys.AI_BACKEND_URL] ?: ""
        )
    }

    suspend fun updateUserName(name: String) {
        context.kikiDataStore.edit { it[Keys.USER_NAME] = name.trim().ifEmpty { "Friend" } }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.kikiDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateAccentPalette(palette: AccentPalette) {
        context.kikiDataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    }

    suspend fun updateFocusDurations(focusMinutes: Int, shortBreak: Int, longBreak: Int) {
        context.kikiDataStore.edit {
            it[Keys.DEFAULT_FOCUS_MINUTES] = focusMinutes.coerceIn(5, 120)
            it[Keys.SHORT_BREAK_MINUTES] = shortBreak.coerceIn(1, 30)
            it[Keys.LONG_BREAK_MINUTES] = longBreak.coerceIn(5, 60)
        }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.kikiDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun updateReminderLeadMinutes(minutes: Int) {
        context.kikiDataStore.edit { it[Keys.REMINDER_LEAD_MINUTES] = minutes.coerceIn(0, 120) }
    }

    suspend fun updateWeekStartDay(day: WeekStartDay) {
        context.kikiDataStore.edit { it[Keys.WEEK_START_DAY] = day.name }
    }

    suspend fun updateShowSummaryOnHome(show: Boolean) {
        context.kikiDataStore.edit { it[Keys.SHOW_SUMMARY_ON_HOME] = show }
    }

    suspend fun updateAiBackendUrl(url: String) {
        context.kikiDataStore.edit { it[Keys.AI_BACKEND_URL] = url.trim() }
    }
}
