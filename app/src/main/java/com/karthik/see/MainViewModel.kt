package com.karthik.see

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.karthik.see.domain.model.AiProviderConfig
import com.karthik.see.domain.model.AppLanguage
import com.karthik.see.domain.model.AppSettings
import com.karthik.see.domain.model.HistoryRecord
import com.karthik.see.domain.model.ThemeMode
import com.karthik.see.util.LocaleHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {

    val settings: StateFlow<AppSettings> = container.settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppSettings()
        )

    val allHistory: StateFlow<List<HistoryRecord>> = container.historyRepository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val recentHistory: StateFlow<List<HistoryRecord>> = container.historyRepository.observeRecent(5)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val historyCount: StateFlow<Int> = container.historyRepository.observeCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            container.settingsRepository.setThemeMode(mode)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            container.settingsRepository.setLanguage(language)
            LocaleHelper.applyLanguage(language)
        }
    }

    fun setSaveHistory(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setSaveHistory(enabled)
        }
    }

    fun saveAiConfig(config: AiProviderConfig) {
        viewModelScope.launch {
            container.settingsRepository.saveAiConfig(config)
        }
    }

    fun clearAiConfig() {
        viewModelScope.launch {
            container.settingsRepository.clearAiConfig()
        }
    }

    fun deleteHistoryRecord(id: Long) {
        viewModelScope.launch {
            container.historyRepository.deleteById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            container.historyRepository.clearAll()
        }
    }
}
