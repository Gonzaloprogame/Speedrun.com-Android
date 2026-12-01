package com.speedrunmobile.feature.leaderboards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speedrunmobile.core.common.InputValidation
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.GameFilter
import com.speedrunmobile.core.domain.repository.GameOrder
import com.speedrunmobile.core.domain.repository.GameRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.GameSummary
import com.speedrunmobile.core.model.HistoryType
import com.speedrunmobile.core.ui.LoadState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class LeaderboardsHomeViewModel @Inject constructor(
    private val games: GameRepository,
    favorites: FavoritesRepository,
    history: HistoryRepository,
) : ViewModel() {
    val followedCategories = favorites.observeByType(FavoriteType.CATEGORY).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val favoriteGames = favorites.observeByType(FavoriteType.GAME).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recentBoards = history.observeRecent(50).map { l -> l.filter { it.type == HistoryType.LEADERBOARD }.take(10) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    private val _results = MutableStateFlow<List<GameSummary>>(emptyList())
    val results: StateFlow<List<GameSummary>> = _results.asStateFlow()

    private val _picker = MutableStateFlow<LoadState<Game>?>(null)
    val picker: StateFlow<LoadState<Game>?> = _picker.asStateFlow()

    init {
        viewModelScope.launch {
            _query.debounce(400).collectLatest { raw ->
                val q = InputValidation.sanitizeQuery(raw)
                _results.value = if (q.length < 2) emptyList()
                else runCatching { games.getGames(GameFilter(name = q, orderBy = GameOrder.SIMILARITY), 0).data.items.take(10) }.getOrDefault(emptyList())
            }
        }
    }

    fun onQuery(q: String) { _query.value = q.take(100) }

    fun openPicker(gameId: String) = viewModelScope.launch {
        _picker.value = LoadState.Loading
        _picker.value = try { LoadState.Content(games.getGame(gameId).data) } catch (e: Exception) { LoadState.Error(e.toAppError()) }
    }

    fun closePicker() { _picker.value = null }
}
