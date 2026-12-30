package com.kiki.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kiki.app.data.model.CheckboxStyle
import com.kiki.app.data.model.HandwritingStyle
import com.kiki.app.data.model.InkColor
import com.kiki.app.data.model.PaperTemplate
import com.kiki.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kikiDataStore: DataStore<Preferences> by preferencesDataStore(name = "kiki_settings")

data class UserSettings(
    val userName: String = "Kiki Friend",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val reminderLeadMinutes: Int = 15,
    val handwritingStyle: HandwritingStyle = HandwritingStyle.CAVEAT,
    val paperTemplate: PaperTemplate = PaperTemplate.RULED_CREAM,
    val inkColor: InkColor = InkColor.MIDNIGHT,
    val checkboxStyle: CheckboxStyle = CheckboxStyle.SQUARE,
    val fontSizeSp: Float = 20f,
    val lineSpacingMultiplier: Float = 1.45f,
    val marginDp: Float = 28f,
    val aiBackendUrl: String = "",
    val aiAuthToken: String = "",
    val offlineCommandMode: Boolean = false,
    val saveAiHistoryLocally: Boolean = true
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_LEAD_MINUTES = intPreferencesKey("reminder_lead_minutes")
        val HANDWRITING_STYLE = stringPreferencesKey("handwriting_style")
        val PAPER_TEMPLATE = stringPreferencesKey("paper_template")
        val INK_COLOR = stringPreferencesKey("ink_color")
        val CHECKBOX_STYLE = stringPreferencesKey("checkbox_style")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val MARGIN_DP = floatPreferencesKey("margin_dp")
        val AI_BACKEND_URL = stringPreferencesKey("ai_backend_url")
        val AI_AUTH_TOKEN = stringPreferencesKey("ai_auth_token")
        val OFFLINE_COMMAND_MODE = booleanPreferencesKey("offline_command_mode")
        val SAVE_AI_HISTORY = booleanPreferencesKey("save_ai_history")
    }

    val settingsFlow: Flow<UserSettings> = context.kikiDataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.USER_NAME] ?: "Kiki Friend",
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            reminderLeadMinutes = prefs[Keys.REMINDER_LEAD_MINUTES] ?: 15,
            handwritingStyle = prefs[Keys.HANDWRITING_STYLE]?.let {
                runCatching { HandwritingStyle.valueOf(it) }.getOrNull()
            } ?: HandwritingStyle.CAVEAT,
            paperTemplate = prefs[Keys.PAPER_TEMPLATE]?.let {
                runCatching { PaperTemplate.valueOf(it) }.getOrNull()
            } ?: PaperTemplate.RULED_CREAM,
            inkColor = prefs[Keys.INK_COLOR]?.let {
                runCatching { InkColor.valueOf(it) }.getOrNull()
            } ?: InkColor.MIDNIGHT,
            checkboxStyle = prefs[Keys.CHECKBOX_STYLE]?.let {
                runCatching { CheckboxStyle.valueOf(it) }.getOrNull()
            } ?: CheckboxStyle.SQUARE,
            fontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 20f,
            lineSpacingMultiplier = prefs[Keys.LINE_SPACING] ?: 1.45f,
            marginDp = prefs[Keys.MARGIN_DP] ?: 28f,
            aiBackendUrl = prefs[Keys.AI_BACKEND_URL] ?: "",
            aiAuthToken = prefs[Keys.AI_AUTH_TOKEN] ?: "",
            offlineCommandMode = prefs[Keys.OFFLINE_COMMAND_MODE] ?: false,
            saveAiHistoryLocally = prefs[Keys.SAVE_AI_HISTORY] ?: true
        )
    }

    suspend fun updateUserName(name: String) {
        context.kikiDataStore.edit { it[Keys.USER_NAME] = name.trim().ifEmpty { "Kiki Friend" } }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.kikiDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.kikiDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun updateReminderLeadMinutes(minutes: Int) {
        context.kikiDataStore.edit { it[Keys.REMINDER_LEAD_MINUTES] = minutes.coerceIn(0, 120) }
    }

    suspend fun updateHandwritingDefaults(
        style: HandwritingStyle,
        paper: PaperTemplate,
        ink: InkColor,
        checkbox: CheckboxStyle,
        fontSizeSp: Float,
        lineSpacing: Float,
        marginDp: Float
    ) {
        context.kikiDataStore.edit {
            it[Keys.HANDWRITING_STYLE] = style.name
            it[Keys.PAPER_TEMPLATE] = paper.name
            it[Keys.INK_COLOR] = ink.name
            it[Keys.CHECKBOX_STYLE] = checkbox.name
            it[Keys.FONT_SIZE_SP] = fontSizeSp
            it[Keys.LINE_SPACING] = lineSpacing
            it[Keys.MARGIN_DP] = marginDp
        }
    }

    suspend fun updateAiConfig(backendUrl: String, authToken: String) {
        context.kikiDataStore.edit {
            it[Keys.AI_BACKEND_URL] = backendUrl.trim()
            it[Keys.AI_AUTH_TOKEN] = authToken.trim()
        }
    }

    suspend fun updateOfflineCommandMode(enabled: Boolean) {
        context.kikiDataStore.edit { it[Keys.OFFLINE_COMMAND_MODE] = enabled }
    }

    suspend fun updateSaveAiHistory(enabled: Boolean) {
        context.kikiDataStore.edit { it[Keys.SAVE_AI_HISTORY] = enabled }
    }
}
