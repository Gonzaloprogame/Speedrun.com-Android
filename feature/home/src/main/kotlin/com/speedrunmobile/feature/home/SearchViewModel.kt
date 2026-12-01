package com.speedrunmobile.feature.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.InputValidation
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.GameFilter
import com.speedrunmobile.core.domain.repository.GameOrder
import com.speedrunmobile.core.domain.repository.GameRepository
import com.speedrunmobile.core.domain.repository.UserRepository
import com.speedrunmobile.core.model.GameSummary
import com.speedrunmobile.core.model.User
import com.speedrunmobile.core.navigation.SearchRoute
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.toContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchResults(val games: List<GameSummary>, val users: List<User>)

/** Global search: games (fuzzy, by similarity) and users (name contains) in parallel. */
@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val games: GameRepository,
    private val users: UserRepository,
) : ViewModel() {
    private val initial = savedStateHandle.toRoute<SearchRoute>().query
    private val _query = MutableStateFlow(initial)
    val query: StateFlow<String> = _query.asStateFlow()

    private val _results = MutableStateFlow<LoadState<SearchResults>?>(null)
    val results: StateFlow<LoadState<SearchResults>?> = _results.asStateFlow()

    init {
        viewModelScope.launch {
            // Debounce typing to avoid a request per keystroke (rate limit friendly).
            _query.debounce(400).distinctUntilChanged().collectLatest { search(it) }
        }
    }

    fun onQueryChange(q: String) { _query.value = q.take(100) }
    fun retry() = viewModelScope.launch { search(_query.value) }

    private suspend fun search(raw: String) {
        val q = InputValidation.sanitizeQuery(raw)
        if (q.length < 2) { _results.value = null; return }
        _results.value = LoadState.Loading
        _results.value = try {
            coroutineScope {
                val g = async { games.getGames(GameFilter(name = q, orderBy = GameOrder.SIMILARITY), 0) }
                val u = async { runCatching { users.searchUsers(q, 0).data.items }.getOrDefault(emptyList()) }
                val gr = g.await()
                val foundUsers = u.await()
                gr.map { SearchResults(it.items, foundUsers) }.toContent()
            }
        } catch (e: Exception) {
            LoadState.Error(e.toAppError())
        }
    }
}
