package com.speedrunmobile.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.InputValidation
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.CacheRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.domain.repository.PreferencesRepository
import com.speedrunmobile.core.model.AppLanguage
import com.speedrunmobile.core.model.ThemeMode
import com.speedrunmobile.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface KeyState {
    data object Idle : KeyState
    data object Validating : KeyState
    data class Linked(val userName: String) : KeyState
    data class Failed(val error: AppError) : KeyState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: PreferencesRepository,
    private val account: AccountRepository,
    private val cache: CacheRepository,
    private val history: HistoryRepository,
) : ViewModel() {
    val preferences: StateFlow<UserPreferences> = prefs.preferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())
    val hasKey = account.hasApiKey.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _keyState = MutableStateFlow<KeyState>(KeyState.Idle)
    val keyState: StateFlow<KeyState> = _keyState.asStateFlow()

    private val _cacheCount = MutableStateFlow(0)
    val cacheCount: StateFlow<Int> = _cacheCount.asStateFlow()

    init { refreshCacheCount() }

    fun isKeyFormatValid(key: String) = key.isBlank() || InputValidation.isValidApiKey(key)

    fun saveKey(key: String) = viewModelScope.launch {
        _keyState.value = KeyState.Validating
        _keyState.value = when (val r = account.linkWithApiKey(key)) {
            is Outcome.Success -> KeyState.Linked(r.value.name)
            is Outcome.Failure -> KeyState.Failed(r.error)
        }
    }

    fun revokeKey() = viewModelScope.launch {
        account.unlink()
        _keyState.value = KeyState.Idle
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { prefs.setLanguage(lang) }
    fun setNotifications(enabled: Boolean) = viewModelScope.launch { prefs.setNotificationsEnabled(enabled) }
    fun setInterval(hours: Int) = viewModelScope.launch { prefs.setCheckIntervalHours(hours) }
    fun setWifiOnly(enabled: Boolean) = viewModelScope.launch { prefs.setWifiOnlySync(enabled) }
    fun setTimerMillis(enabled: Boolean) = viewModelScope.launch { prefs.setTimerShowMillis(enabled) }
    fun setKeepScreenOn(enabled: Boolean) = viewModelScope.launch { prefs.setTimerKeepScreenOn(enabled) }
    fun setHaptics(enabled: Boolean) = viewModelScope.launch { prefs.setTimerHaptics(enabled) }
    fun setInAppVideo(enabled: Boolean) = viewModelScope.launch { prefs.setInAppVideo(enabled) }
    fun setHardwareKeys(enabled: Boolean) = viewModelScope.launch { prefs.setTimerHardwareKeys(enabled) }

    fun clearCache() = viewModelScope.launch { cache.clearCache(); refreshCacheCount() }
    fun clearHistory() = viewModelScope.launch { history.clear() }

    /** The introduction is shown again immediately (MainActivity observes this flag). */
    fun replayIntroduction() = viewModelScope.launch { prefs.setOnboardingCompleted(false) }

    private fun refreshCacheCount() = viewModelScope.launch { _cacheCount.value = cache.entryCount() }
}
