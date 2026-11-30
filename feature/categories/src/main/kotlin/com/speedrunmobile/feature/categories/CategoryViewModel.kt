package com.speedrunmobile.feature.categories

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.GameRepository
import com.speedrunmobile.core.model.Category
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.Variable
import com.speedrunmobile.core.navigation.CategoryRoute
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.toContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoryDetail(
    val game: Game,
    val category: Category,
    val variables: List<Variable>,
    val records: List<Leaderboard>,
)

@HiltViewModel
class CategoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val games: GameRepository,
    private val favorites: FavoritesRepository,
    private val clock: WallClock,
) : ViewModel() {
    val route = savedStateHandle.toRoute<CategoryRoute>()

    private val _state = MutableStateFlow<LoadState<CategoryDetail>>(LoadState.Loading)
    val state: StateFlow<LoadState<CategoryDetail>> = _state.asStateFlow()

    val favorite: StateFlow<Favorite?> = favorites.observeByType(FavoriteType.CATEGORY)
        .map { l -> l.firstOrNull { it.targetId == route.categoryId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init { load(false) }

    fun refresh() = load(true)

    private fun load(force: Boolean) = viewModelScope.launch {
        if (_state.value !is LoadState.Content) _state.value = LoadState.Loading
        try {
            _state.value = coroutineScope {
                val game = async { games.getGame(route.gameId, force) }
                val vars = async { runCatching { games.getCategoryVariables(route.categoryId, force).data }.getOrDefault(emptyList()) }
                val records = async { runCatching { games.getCategoryRecords(route.categoryId, force).data }.getOrDefault(emptyList()) }
                val g = game.await()
                val category = g.data.categories.firstOrNull { it.id == route.categoryId }
                    ?: games.getCategory(route.categoryId, force).data
                val v = vars.await()
                val r = records.await()
                g.map { CategoryDetail(it, category, v, r) }.toContent()
            }
        } catch (e: Exception) {
            if (_state.value !is LoadState.Content) _state.value = LoadState.Error(e.toAppError())
        }
    }

    /** Favourite + follow in one action: categories are followed for new world records. */
    fun toggleFollow() = viewModelScope.launch {
        val d = (_state.value as? LoadState.Content)?.data ?: return@launch
        val fav = favorite.value
        if (fav != null) {
            favorites.remove(FavoriteType.CATEGORY, d.category.id)
        } else {
            favorites.add(
                Favorite(FavoriteType.CATEGORY, d.category.id, "${d.game.name} · ${d.category.name}", d.game.name, d.game.coverUrl, d.game.id, null, followed = true, createdAtMillis = clock.nowMillis()),
            )
        }
    }
}
