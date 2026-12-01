package com.speedrunmobile.feature.favorites

import com.speedrunmobile.core.designsystem.component.FitText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import androidx.compose.foundation.shape.CircleShape
import com.speedrunmobile.core.model.categoryId
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.FavoritesRoute
import com.speedrunmobile.core.navigation.GameDetailRoute
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.navigation.RunRoute
import com.speedrunmobile.core.navigation.UserRoute
import com.speedrunmobile.core.ui.BackButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(private val repo: FavoritesRepository) : ViewModel() {
    val favorites = repo.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun remove(f: Favorite) = viewModelScope.launch { repo.remove(f.type, f.targetId) }
    fun toggleFollow(f: Favorite) = viewModelScope.launch { repo.setFollowed(f.type, f.targetId, !f.followed) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(navigator: AppNavigator, viewModel: FavoritesViewModel = hiltViewModel()) {
    val all by viewModel.favorites.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf<Pair<Int, FavoriteType?>>(
        R.string.fav_all to null, R.string.fav_games to FavoriteType.GAME, R.string.fav_categories to FavoriteType.CATEGORY,
        R.string.fav_users to FavoriteType.USER, R.string.fav_runs to FavoriteType.RUN,
    )
    val filtered = tabs[tab].second?.let { t -> all.filter { it.type == t } } ?: all
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.fav_title), maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { BackButton(navigator::back) }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
                tabs.forEachIndexed { i, (label, _) -> Tab(selected = tab == i, onClick = { tab = i }, text = { FitText(stringResource(label)) }) }
            }
            if (filtered.isEmpty()) {
                EmptyState(stringResource(R.string.fav_empty_title), stringResource(R.string.fav_empty_msg), icon = Icons.Rounded.FavoriteBorder)
            } else {
                Text(stringResource(R.string.fav_tracking_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                LazyColumn {
                    items(filtered, key = { it.type.name + it.targetId }) { f ->
                        Row(
                            Modifier.fillMaxWidth().clickable(role = Role.Button) { navigator.open(f) }.padding(start = 16.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Runners get a round avatar; games/categories/runs a cover-shaped thumbnail.
                            if (f.type == FavoriteType.USER) RemoteImage(f.imageUrl, null, Modifier.size(44.dp), shape = CircleShape, placeholderSeed = f.title)
                            else RemoteImage(f.imageUrl, null, Modifier.size(width = 40.dp, height = 52.dp), placeholderSeed = f.title)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(f.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                f.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) }
                            }
                            IconButton(onClick = { viewModel.toggleFollow(f) }) {
                                Icon(
                                    if (f.followed) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                    contentDescription = stringResource(if (f.followed) R.string.fav_notify_on else R.string.fav_notify_off),
                                    tint = if (f.followed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { viewModel.remove(f) }) { Icon(Icons.Rounded.Delete, stringResource(R.string.fav_remove)) }
                        }
                    }
                }
            }
        }
    }
}

private fun AppNavigator.open(f: Favorite) {
    when (f.type) {
        FavoriteType.GAME -> navigate(GameDetailRoute(f.targetId))
        FavoriteType.CATEGORY -> f.gameId?.let { navigate(LeaderboardRoute(it, f.categoryId, f.levelId)) }
        FavoriteType.USER -> navigate(UserRoute(f.targetId))
        FavoriteType.RUN -> navigate(RunRoute(f.targetId))
    }
}

fun NavGraphBuilder.favoritesGraph(navigator: AppNavigator) {
    composable<FavoritesRoute> { FavoritesScreen(navigator) }
}
