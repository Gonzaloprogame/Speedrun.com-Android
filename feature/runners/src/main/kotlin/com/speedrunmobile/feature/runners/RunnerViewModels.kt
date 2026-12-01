package com.speedrunmobile.feature.runners

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.InputValidation
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.domain.repository.RunFilter
import com.speedrunmobile.core.domain.repository.RunOrder
import com.speedrunmobile.core.domain.repository.RunRepository
import com.speedrunmobile.core.domain.repository.UserRepository
import com.speedrunmobile.core.domain.stats.RunnerStatistics
import com.speedrunmobile.core.domain.stats.RunnerStats
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.HistoryItem
import com.speedrunmobile.core.model.HistoryType
import com.speedrunmobile.core.model.RankedRun
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.User
import com.speedrunmobile.core.navigation.UserRoute
import com.speedrunmobile.core.ui.Freshness
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.PagedState
import com.speedrunmobile.core.ui.toContent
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class UserSearchViewModel @Inject constructor(private val users: UserRepository) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    private val _results = MutableStateFlow<LoadState<List<User>>?>(null)
    val results: StateFlow<LoadState<List<User>>?> = _results.asStateFlow()

    init {
        viewModelScope.launch {
            _query.debounce(400).collectLatest { raw ->
                val q = InputValidation.sanitizeQuery(raw)
                if (q.length < 2) { _results.value = null; return@collectLatest }
                _results.value = LoadState.Loading
                _results.value = try { users.searchUsers(q, 0).map { it.items }.toContent() } catch (e: Exception) { LoadState.Error(e.toAppError()) }
            }
        }
    }

    fun onQuery(q: String) { _query.value = q.take(60) }
}

data class PbGroup(val gameId: String, val gameName: String, val coverUrl: String?, val runs: List<RankedRun>)

@HiltViewModel
class UserProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val users: UserRepository,
    private val runs: RunRepository,
    private val favorites: FavoritesRepository,
    private val history: HistoryRepository,
    private val clock: WallClock,
) : ViewModel() {
    val userId = savedStateHandle.toRoute<UserRoute>().userId

    private val _user = MutableStateFlow<LoadState<User>>(LoadState.Loading)
    val user: StateFlow<LoadState<User>> = _user.asStateFlow()

    private val _pbs = MutableStateFlow<LoadState<List<PbGroup>>>(LoadState.Loading)
    val pbs: StateFlow<LoadState<List<PbGroup>>> = _pbs.asStateFlow()

    private val _stats = MutableStateFlow<RunnerStats?>(null)
    val stats: StateFlow<RunnerStats?> = _stats.asStateFlow()

    private val _history = MutableStateFlow(PagedState<RunDetail>())
    val runHistory: StateFlow<PagedState<RunDetail>> = _history.asStateFlow()

    val favorite: StateFlow<Favorite?> = favorites.observeByType(FavoriteType.USER)
        .map { l -> l.firstOrNull { it.targetId == userId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init { load(false) }

    fun refresh() { load(true); _history.value = PagedState(); loadMoreHistory(force = true) }

    private fun load(force: Boolean) {
        viewModelScope.launch {
            if (_user.value !is LoadState.Content) _user.value = LoadState.Loading
            try {
                val res = users.getUser(userId, force)
                _user.value = res.toContent()
                history.record(HistoryItem(HistoryType.USER, userId, res.data.name, res.data.countryName, res.data.iconUrl ?: res.data.imageUrl, null, viewedAtMillis = clock.nowMillis()))
            } catch (e: Exception) {
                if (_user.value !is LoadState.Content) _user.value = LoadState.Error(e.toAppError())
            }
        }
        viewModelScope.launch {
            try {
                val res = users.getPersonalBests(userId, force)
                _stats.value = RunnerStatistics.fromPersonalBests(res.data)
                _pbs.value = res.map { list ->
                    list.groupBy { it.run.gameId }.map { (gameId, runs) ->
                        PbGroup(gameId, runs.firstNotNullOfOrNull { it.game?.name } ?: gameId, runs.firstNotNullOfOrNull { it.game?.coverUrl }, runs.sortedBy { it.place })
                    }.sortedBy { it.gameName.lowercase() }
                }.toContent()
            } catch (e: Exception) {
                if (_pbs.value !is LoadState.Content) _pbs.value = LoadState.Error(e.toAppError())
            }
        }
    }

    fun loadMoreHistory(force: Boolean = false) {
        val s = _history.value
        if (s.loadingMore || (s.endReached && !force)) return
        val offset = s.items.size
        _history.update { it.copy(loadingMore = true, error = null) }
        viewModelScope.launch {
            try {
                val res = runs.getRuns(RunFilter(userId = userId, orderBy = RunOrder.DATE), offset, pageSize = 30, forceRefresh = force)
                _history.update {
                    it.copy(
                        items = it.items + res.data.items, loadingInitial = false, loadingMore = false, endReached = !res.data.hasNext,
                        freshness = Freshness(res.origin, res.fetchedAtMillis, res.isStale, res.refreshError),
                    )
                }
            } catch (e: Exception) {
                _history.update { it.copy(loadingInitial = false, loadingMore = false, error = e.toAppError()) }
            }
        }
    }

    fun toggleFollow() = viewModelScope.launch {
        val u = (_user.value as? LoadState.Content)?.data ?: return@launch
        if (favorite.value != null) favorites.remove(FavoriteType.USER, userId)
        else favorites.add(Favorite(FavoriteType.USER, userId, u.name, u.countryName, u.iconUrl ?: u.imageUrl, null, null, followed = true, createdAtMillis = clock.nowMillis()))
    }
}
