package com.speedrunmobile.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.InputValidation
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.PreferencesRepository
import com.speedrunmobile.core.model.AppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LinkState {
    data object Idle : LinkState
    data object Validating : LinkState
    data class Linked(val userName: String) : LinkState
    data class Failed(val error: AppError) : LinkState
}

/**
 * First-launch introduction. The chosen language is stored right away (MainActivity applies it,
 * so the remaining pages are shown in that language). Linking the account is optional.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
    private val account: AccountRepository,
) : ViewModel() {

    val language: StateFlow<AppLanguage> = preferences.preferences.map { it.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.SYSTEM)

    private val _link = MutableStateFlow<LinkState>(LinkState.Idle)
    val link: StateFlow<LinkState> = _link.asStateFlow()

    fun selectLanguage(language: AppLanguage) = viewModelScope.launch { preferences.setLanguage(language) }

    fun isKeyFormatValid(key: String) = key.isBlank() || InputValidation.isValidApiKey(key)

    fun linkKey(key: String) = viewModelScope.launch {
        _link.value = LinkState.Validating
        _link.value = when (val r = account.linkWithApiKey(key)) {
            is Outcome.Success -> LinkState.Linked(r.value.name)
            is Outcome.Failure -> LinkState.Failed(r.error)
        }
    }

    /** Marks the introduction as seen; the app then shows the main navigation. */
    fun finish() = viewModelScope.launch { preferences.setOnboardingCompleted(true) }
}
