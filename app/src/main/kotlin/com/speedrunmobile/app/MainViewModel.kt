package com.speedrunmobile.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.PreferencesRepository
import com.speedrunmobile.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(val preferences: UserPreferences) : MainUiState
}

@HiltViewModel
class MainViewModel @Inject constructor(preferences: PreferencesRepository, account: AccountRepository) : ViewModel() {
    /** The speedrun.com session is restored behind the splash screen (bounded, never blocks start-up). */
    private val sessionRestored = flow {
        withTimeoutOrNull(SESSION_RESTORE_TIMEOUT_MS) { account.restoreSession() }
        emit(Unit)
    }

    val state: StateFlow<MainUiState> = combine(preferences.preferences, sessionRestored) { prefs, _ -> MainUiState.Ready(prefs) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState.Loading)

    private companion object {
        const val SESSION_RESTORE_TIMEOUT_MS = 3_000L
    }
}
