package com.speedrunmobile.feature.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.GameFilter
import com.speedrunmobile.core.domain.repository.GameOrder
import com.speedrunmobile.core.domain.repository.GameRepository
import com.speedrunmobile.core.model.GameSummary
import com.speedrunmobile.core.model.Platform
import com.speedrunmobile.core.model.Series
import com.speedrunmobile.core.ui.Freshness
import com.speedrunmobile.core.ui.PagedState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class GamesCatalogViewModel @Inject constructor(
    private val games: GameRepository,
) : ViewModel() {

    private val _filter = MutableStateFlow(GameFilter())
    val filter: StateFlow<GameFilter> = _filter.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _state = MutableStateFlow(PagedState<GameSummary>())
    val state: StateFlow<PagedState<GameSummary>> = _state.asStateFlow()

    private val _platforms = MutableStateFlow<List<Platform>>(emptyList())
    val platforms: StateFlow<List<Platform>> = _platforms.asStateFlow()

    private val _series = MutableStateFlow<List<Series>>(emptyList())
    val series: StateFlow<List<Series>> = _series.asStateFlow()

    private val _selectedSeries = MutableStateFlow<Series?>(null)
    val selectedSeries: StateFlow<Series?> = _selectedSeries.asStateFlow()

    private var loadJob: Job? = null

    init {
        reload()
        _query.drop(1).debounce(400).distinctUntilChanged().onEach { q ->
            _filter.update {
                it.copy(name = q.ifBlank { null }, orderBy = if (q.isNotBlank()) GameOrder.SIMILARITY else if (it.orderBy == GameOrder.SIMILARITY) GameOrder.NAME else it.orderBy)
            }
            reload()
        }.launchIn(viewModelScope)
    }

    fun onQueryChange(q: String) { _query.value = q.take(100) }

    fun applyFilter(newFilter: GameFilter) {
        _filter.value = newFilter.copy(name = _filter.value.name, seriesId = _selectedSeries.value?.id)
        reload()
    }

    fun selectSeries(series: Series?) {
        _selectedSeries.value = series
        _filter.update { it.copy(seriesId = series?.id) }
        reload()
    }

    fun loadPlatforms() {
        if (_platforms.value.isNotEmpty()) return
        viewModelScope.launch { runCatching { games.getPlatforms().data }.onSuccess { _platforms.value = it.sortedBy { p -> p.name } } }
    }

    fun searchSeries(q: String) {
        viewModelScope.launch { runCatching { games.searchSeries(q.ifBlank { null }, 0).data.items }.onSuccess { _series.value = it } }
    }

    fun refresh() = reload(force = true)

    private fun reload(force: Boolean = false) {
        loadJob?.cancel()
        _state.value = PagedState()
        loadJob = viewModelScope.launch { loadPage(0, force) }
    }

    fun loadMore() {
        val s = _state.value
        if (s.loadingInitial || s.loadingMore || s.endReached) return
        loadJob = viewModelScope.launch { loadPage(s.items.size, false) }
    }

    private suspend fun loadPage(offset: Int, force: Boolean) {
        _state.update { if (offset == 0) it.copy(loadingInitial = true, error = null) else it.copy(loadingMore = true, error = null) }
        try {
            val res = games.getGames(_filter.value, offset, force)
            _state.update {
                it.copy(
                    items = (if (offset == 0) emptyList() else it.items) + res.data.items.filter { g -> it.items.none { e -> e.id == g.id } || offset == 0 },
                    loadingInitial = false, loadingMore = false,
                    endReached = !res.data.hasNext,
                    freshness = Freshness(res.origin, res.fetchedAtMillis, res.isStale, res.refreshError),
                )
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            _state.update { it.copy(loadingInitial = false, loadingMore = false, error = e.toAppError()) }
        }
    }
}
