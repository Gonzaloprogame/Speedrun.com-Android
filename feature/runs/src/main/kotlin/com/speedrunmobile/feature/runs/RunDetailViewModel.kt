package com.speedrunmobile.feature.runs

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.domain.repository.RunRepository
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.HistoryItem
import com.speedrunmobile.core.model.HistoryType
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.navigation.RunRoute
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.toContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RunDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val runs: RunRepository,
    private val favorites: FavoritesRepository,
    private val history: HistoryRepository,
    private val clock: WallClock,
) : ViewModel() {
    private val runId = savedStateHandle.toRoute<RunRoute>().runId

    private val _state = MutableStateFlow<LoadState<RunDetail>>(LoadState.Loading)
    val state: StateFlow<LoadState<RunDetail>> = _state.asStateFlow()

    val isFavorite = favorites.observeIsFavorite(FavoriteType.RUN, runId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init { load(false) }

    fun refresh() = load(true)

    private fun load(force: Boolean) = viewModelScope.launch {
        if (_state.value !is LoadState.Content) _state.value = LoadState.Loading
        try {
            val res = runs.getRun(runId, force)
            _state.value = res.toContent()
            val d = res.data
            history.record(
                HistoryItem(HistoryType.RUN, runId, title(d), d.players.joinToString { it.name }, d.game?.coverUrl, d.run.gameId, viewedAtMillis = clock.nowMillis()),
            )
        } catch (e: Exception) {
            if (_state.value !is LoadState.Content) _state.value = LoadState.Error(e.toAppError())
        }
    }

    private fun title(d: RunDetail) = listOfNotNull(d.game?.name, d.category?.name, d.level?.name).joinToString(" · ") +
        " · " + TimeFormat.formatMillis(d.run.times.primaryMillis, d.gameRuleset?.showMilliseconds ?: false)

    fun toggleFavorite() = viewModelScope.launch {
        val d = (_state.value as? LoadState.Content)?.data ?: return@launch
        if (isFavorite.value) {
            favorites.remove(FavoriteType.RUN, runId)
        } else {
            favorites.add(Favorite(FavoriteType.RUN, runId, title(d), d.players.joinToString { it.name }, d.game?.coverUrl, d.run.gameId, null, followed = true, createdAtMillis = clock.nowMillis()))
        }
    }
}
