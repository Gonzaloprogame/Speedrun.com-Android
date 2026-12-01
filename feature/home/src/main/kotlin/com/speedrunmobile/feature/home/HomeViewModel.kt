package com.speedrunmobile.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.AlertRepository
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.GameFilter
import com.speedrunmobile.core.domain.repository.GameOrder
import com.speedrunmobile.core.domain.repository.GameRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.domain.repository.LeaderboardRepository
import com.speedrunmobile.core.domain.repository.RunFilter
import com.speedrunmobile.core.domain.repository.RunOrder
import com.speedrunmobile.core.domain.repository.RunRepository
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.GameSummary
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.LeaderboardQuery
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.categoryId
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.toContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A featured record: a leaderboard's first place with the names needed to display it. */
data class FeaturedRecord(val title: String, val gameId: String, val gameCover: String?, val board: Leaderboard)

data class HomeFeed(
    val recentRuns: List<RunDetail>,
    val activeGames: List<GameSummary>,
    val newGames: List<GameSummary>,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val runs: RunRepository,
    private val games: GameRepository,
    private val leaderboards: LeaderboardRepository,
    private val favoritesRepo: FavoritesRepository,
    history: HistoryRepository,
    alerts: AlertRepository,
) : ViewModel() {

    val favorites = favoritesRepo.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recentlyViewed = history.observeRecent(15).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val unreadAlerts = alerts.observeUnreadCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _feed = MutableStateFlow<LoadState<HomeFeed>>(LoadState.Loading)
    val feed: StateFlow<LoadState<HomeFeed>> = _feed.asStateFlow()

    private val _records = MutableStateFlow<List<FeaturedRecord>>(emptyList())
    val records: StateFlow<List<FeaturedRecord>> = _records.asStateFlow()

    init { load(false) }

    fun refresh() = load(true)

    private fun load(force: Boolean) {
        viewModelScope.launch {
            if (_feed.value !is LoadState.Content) _feed.value = LoadState.Loading
            try {
                val (recent, newest) = coroutineScope {
                    val r = async { runs.getRuns(RunFilter(status = "verified", orderBy = RunOrder.VERIFY_DATE), 0, pageSize = 25, forceRefresh = force) }
                    val n = async { runCatching { games.getGames(GameFilter(orderBy = GameOrder.CREATED, descending = true), 0, force).data.items }.getOrDefault(emptyList()) }
                    r.await() to n.await()
                }
                val active = recent.data.items.mapNotNull { it.game }.distinctBy { it.id }.take(10)
                _feed.value = recent.map { HomeFeed(it.items, active, newest.take(12)) }.toContent()
                loadRecords(active, force)
            } catch (e: Exception) {
                if (_feed.value !is LoadState.Content) _feed.value = LoadState.Error(e.toAppError())
            }
        }
    }

    /**
     * Featured records: current world records of the user's favourite categories; when there are
     * none, the records of the two most active games. Limited to a handful of requests.
     */
    private suspend fun loadRecords(active: List<GameSummary>, force: Boolean) {
        val favCategories = favoritesRepo.observeByType(FavoriteType.CATEGORY).first().take(4)
        val result = mutableListOf<FeaturedRecord>()
        if (favCategories.isNotEmpty()) {
            for (fav in favCategories) {
                val gameId = fav.gameId ?: continue
                runCatching { leaderboards.getLeaderboard(LeaderboardQuery(gameId, fav.categoryId, fav.levelId, top = 1), force).data }
                    .getOrNull()?.takeIf { it.entries.isNotEmpty() }
                    ?.let { result += FeaturedRecord(fav.title, gameId, fav.imageUrl, it) }
            }
        } else {
            for (game in active.take(2)) {
                runCatching { games.getGameRecords(game.id, top = 1, forceRefresh = force).data }.getOrNull()
                    ?.filter { it.entries.isNotEmpty() }?.take(2)
                    ?.forEach { result += FeaturedRecord("${game.name} · ${it.category?.name.orEmpty()}", game.id, game.coverUrl, it) }
            }
        }
        _records.value = result
    }
}
