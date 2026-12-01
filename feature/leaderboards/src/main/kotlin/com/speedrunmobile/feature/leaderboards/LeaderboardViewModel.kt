package com.speedrunmobile.feature.leaderboards

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.GameRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.domain.repository.LeaderboardRepository
import com.speedrunmobile.core.domain.stats.LeaderboardComparison
import com.speedrunmobile.core.domain.stats.RunnerComparison
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.HistoryItem
import com.speedrunmobile.core.model.HistoryType
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.LeaderboardEntry
import com.speedrunmobile.core.model.LeaderboardQuery
import com.speedrunmobile.core.model.Variable
import com.speedrunmobile.core.model.categoryFavoriteId
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.playerNames
import com.speedrunmobile.core.ui.toContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LeaderboardSort { PLACE, DATE, PLAYER }

data class LeaderboardHeader(val game: Game, val categoryName: String, val levelName: String?, val variables: List<Variable>)

@HiltViewModel
class LeaderboardViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val games: GameRepository,
    private val leaderboards: LeaderboardRepository,
    private val favorites: FavoritesRepository,
    private val history: HistoryRepository,
    private val clock: WallClock,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<LeaderboardRoute>()

    private val _header = MutableStateFlow<LoadState<LeaderboardHeader>>(LoadState.Loading)
    val header: StateFlow<LoadState<LeaderboardHeader>> = _header.asStateFlow()

    private val _query = MutableStateFlow(LeaderboardQuery(route.gameId, route.categoryId, route.levelId))
    val query: StateFlow<LeaderboardQuery> = _query.asStateFlow()

    private val _board = MutableStateFlow<LoadState<Leaderboard>>(LoadState.Loading)

    private val _sort = MutableStateFlow(LeaderboardSort.PLACE)
    val sort: StateFlow<LeaderboardSort> = _sort.asStateFlow()

    /** Board with client-side sorting applied (the API always ranks by time). */
    val board: StateFlow<LoadState<Leaderboard>> = combine(_board, _sort) { state, sort ->
        if (state !is LoadState.Content) return@combine state
        val lb = state.data
        val sorted = when (sort) {
            LeaderboardSort.PLACE -> lb.entries
            LeaderboardSort.DATE -> lb.entries.sortedByDescending { it.run.date ?: it.run.submitted ?: "" }
            LeaderboardSort.PLAYER -> lb.entries.sortedBy { it.run.playerNames(lb.players).lowercase() }
        }
        state.copy(data = lb.copy(entries = sorted))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    private val _compareMode = MutableStateFlow(false)
    val compareMode: StateFlow<Boolean> = _compareMode.asStateFlow()
    private val _selected = MutableStateFlow<List<String>>(emptyList())
    val selected: StateFlow<List<String>> = _selected.asStateFlow()

    val comparison: StateFlow<RunnerComparison?> = combine(_board, _selected) { state, sel ->
        val lb = (state as? LoadState.Content)?.data ?: return@combine null
        if (sel.size != 2) return@combine null
        val a = lb.entries.firstOrNull { it.run.id == sel[0] } ?: return@combine null
        val b = lb.entries.firstOrNull { it.run.id == sel[1] } ?: return@combine null
        val (slow, fast) = if (a.place >= b.place) a to b else b to a
        LeaderboardComparison.compare(slow, fast, lb.timing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val favorite: StateFlow<Favorite?> = favorites.observeByType(FavoriteType.CATEGORY)
        .map { l -> l.firstOrNull { it.targetId == categoryFavoriteId(route.categoryId, route.levelId) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var boardJob: Job? = null

    init { loadHeader(false) }

    private fun loadHeader(force: Boolean) = viewModelScope.launch {
        try {
            val game = games.getGame(route.gameId, force).data
            val category = game.categories.firstOrNull { it.id == route.categoryId }
                ?: runCatching { games.getCategory(route.categoryId).data }.getOrNull()
            val level = game.levels.firstOrNull { it.id == route.levelId }
            val variables = game.variables.filter { it.appliesTo(route.categoryId, route.levelId) }
            _header.value = LoadState.Content(LeaderboardHeader(game, category?.name ?: route.categoryId, level?.name, variables))
            // Subcategories behave like separate boards on speedrun.com: preselect their default.
            if (_query.value.variableValues.isEmpty()) {
                val defaults = variables.filter { it.isSubcategory && it.values.isNotEmpty() }
                    .associate { v -> v.id to (v.defaultValueId?.takeIf { d -> v.values.any { it.id == d } } ?: v.values.first().id) }
                _query.update { it.copy(variableValues = defaults) }
            }
            history.record(
                HistoryItem(
                    HistoryType.LEADERBOARD, route.categoryId,
                    listOfNotNull(game.name, category?.name, level?.name).joinToString(" · "),
                    game.name, game.coverUrl, game.id, route.levelId, clock.nowMillis(),
                ),
            )
            loadBoard(force)
        } catch (e: Exception) {
            _header.value = LoadState.Error(e.toAppError())
            _board.value = LoadState.Error(e.toAppError())
        }
    }

    private fun loadBoard(force: Boolean) {
        boardJob?.cancel()
        boardJob = viewModelScope.launch {
            if (_board.value !is LoadState.Content || force) _board.value = LoadState.Loading
            _board.value = try {
                leaderboards.getLeaderboard(_query.value, force).toContent()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                LoadState.Error(e.toAppError())
            }
        }
    }

    fun refresh() = if (_header.value is LoadState.Content) loadBoard(true) else { loadHeader(true); Unit }

    fun selectVariableValue(variableId: String, valueId: String?) {
        _query.update { q ->
            q.copy(variableValues = if (valueId == null) q.variableValues - variableId else q.variableValues + (variableId to valueId))
        }
        _selected.value = emptyList()
        loadBoard(false)
    }

    fun applyFilters(newQuery: LeaderboardQuery) {
        // Keep identity fields; only filters change.
        _query.value = newQuery.copy(gameId = route.gameId, categoryId = route.categoryId, levelId = route.levelId)
        _selected.value = emptyList()
        loadBoard(false)
    }

    fun setSort(sort: LeaderboardSort) { _sort.value = sort }

    fun toggleCompareMode() {
        _compareMode.value = !_compareMode.value
        _selected.value = emptyList()
    }

    fun toggleSelected(entry: LeaderboardEntry) {
        _selected.update { sel ->
            when {
                entry.run.id in sel -> sel - entry.run.id
                sel.size >= 2 -> listOf(sel[1], entry.run.id)
                else -> sel + entry.run.id
            }
        }
    }

    fun clearSelection() { _selected.value = emptyList() }

    fun toggleFollow() = viewModelScope.launch {
        val h = (_header.value as? LoadState.Content)?.data ?: return@launch
        if (favorite.value != null) {
            favorites.remove(FavoriteType.CATEGORY, categoryFavoriteId(route.categoryId, route.levelId))
        } else {
            favorites.add(
                Favorite(
                    FavoriteType.CATEGORY, categoryFavoriteId(route.categoryId, route.levelId),
                    listOfNotNull(h.game.name, h.categoryName, h.levelName).joinToString(" · "),
                    h.game.name, h.game.coverUrl, h.game.id, route.levelId, followed = true, createdAtMillis = clock.nowMillis(),
                ),
            )
        }
    }
}
