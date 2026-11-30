package com.speedrunmobile.feature.games

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.GameRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.domain.repository.PreferencesRepository
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.HistoryItem
import com.speedrunmobile.core.model.HistoryType
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.navigation.GameDetailRoute
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.toContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GameDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val games: GameRepository,
    private val favorites: FavoritesRepository,
    private val history: HistoryRepository,
    private val clock: WallClock,
    preferences: PreferencesRepository,
) : ViewModel() {
    val gameId = savedStateHandle.toRoute<GameDetailRoute>().gameId

    private val _game = MutableStateFlow<LoadState<Game>>(LoadState.Loading)
    val game: StateFlow<LoadState<Game>> = _game.asStateFlow()

    private val _records = MutableStateFlow<LoadState<List<Leaderboard>>?>(null)
    val records: StateFlow<LoadState<List<Leaderboard>>?> = _records.asStateFlow()

    val favorite: StateFlow<Favorite?> = favorites.observeByType(FavoriteType.GAME)
        .map { list -> list.firstOrNull { it.targetId == gameId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** True when the linked speedrun.com account moderates this game (moderators map of the game). */
    val canModerate: StateFlow<Boolean> = combine(_game, preferences.preferences) { state, prefs ->
        val me = prefs.linkedUserId
        me != null && (state as? LoadState.Content)?.data?.moderators?.containsKey(me) == true
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init { load(false) }

    fun refresh() { load(true); if (_records.value != null) loadRecords(true) }

    private fun load(force: Boolean) = viewModelScope.launch {
        if (_game.value !is LoadState.Content) _game.value = LoadState.Loading
        try {
            val res = games.getGame(gameId, force)
            _game.value = res.toContent()
            val g = res.data
            history.record(HistoryItem(HistoryType.GAME, g.id, g.name, g.releaseYear?.toString(), g.coverUrl, g.id, viewedAtMillis = clock.nowMillis()))
        } catch (e: Exception) {
            if (_game.value !is LoadState.Content) _game.value = LoadState.Error(e.toAppError())
        }
    }

    fun loadRecords(force: Boolean = false) = viewModelScope.launch {
        if (_records.value is LoadState.Content && !force) return@launch
        _records.value = LoadState.Loading
        _records.value = try {
            games.getGameRecords(gameId, top = 1, forceRefresh = force).toContent()
        } catch (e: Exception) {
            LoadState.Error(e.toAppError())
        }
    }

    fun toggleFavorite() = viewModelScope.launch {
        val g = (_game.value as? LoadState.Content)?.data ?: return@launch
        if (favorite.value != null) {
            favorites.remove(FavoriteType.GAME, g.id)
        } else {
            favorites.add(Favorite(FavoriteType.GAME, g.id, g.name, g.releaseYear?.toString(), g.coverUrl, g.id, followed = false, createdAtMillis = clock.nowMillis()))
        }
    }

    fun toggleFollow() = viewModelScope.launch {
        val fav = favorite.value
        if (fav == null) {
            toggleFavorite().join()
            favorites.observeIsFavorite(FavoriteType.GAME, gameId).first { it }
            favorites.setFollowed(FavoriteType.GAME, gameId, true)
        } else {
            favorites.setFollowed(FavoriteType.GAME, gameId, !fav.followed)
        }
    }
}
