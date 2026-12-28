package com.karthik.see.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.karthik.see.domain.model.AiProviderConfig
import com.karthik.see.domain.model.AppLanguage
import com.karthik.see.domain.model.AppSettings
import com.karthik.see.domain.model.ProviderMode
import com.karthik.see.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "see_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val AI_MODE = stringPreferencesKey("ai_mode")
        val AI_ENDPOINT = stringPreferencesKey("ai_endpoint")
        val AI_MODEL = stringPreferencesKey("ai_model")
    }

    // Session-only API token in memory so secrets are never written to plain preferences or APK.
    private val sessionTokenFlow = MutableStateFlow("")

    val settingsFlow: Flow<AppSettings> = combine(
        context.dataStore.data.map { prefs ->
            AppSettings(
                themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
                language = AppLanguage.fromTag(prefs[Keys.LANGUAGE]),
                saveHistoryEnabled = prefs[Keys.SAVE_HISTORY] ?: true,
                aiConfig = AiProviderConfig(
                    mode = ProviderMode.fromId(prefs[Keys.AI_MODE]),
                    endpointUrl = prefs[Keys.AI_ENDPOINT] ?: "",
                    modelName = prefs[Keys.AI_MODEL] ?: "gpt-4o-mini"
                )
            )
        },
        sessionTokenFlow
    ) { settings, token ->
        settings.copy(
            aiConfig = settings.aiConfig.copy(sessionApiToken = token)
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.tag }
    }

    suspend fun setSaveHistory(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SAVE_HISTORY] = enabled }
    }

    suspend fun saveAiConfig(config: AiProviderConfig) {
        sessionTokenFlow.value = config.sessionApiToken.trim()
        context.dataStore.edit { prefs ->
            prefs[Keys.AI_MODE] = config.mode.id
            prefs[Keys.AI_ENDPOINT] = config.endpointUrl.trim()
            prefs[Keys.AI_MODEL] = config.modelName.trim().ifEmpty { "gpt-4o-mini" }
        }
    }

    suspend fun clearAiConfig() {
        sessionTokenFlow.value = ""
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.AI_MODE)
            prefs.remove(Keys.AI_ENDPOINT)
            prefs.remove(Keys.AI_MODEL)
        }
    }
}
