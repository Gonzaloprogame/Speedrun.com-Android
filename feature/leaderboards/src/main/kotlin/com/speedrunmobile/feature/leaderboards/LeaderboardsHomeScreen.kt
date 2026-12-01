package com.speedrunmobile.feature.leaderboards

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.model.categoryId
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.ui.GameListItem
import com.speedrunmobile.core.ui.LoadStateContent
import com.speedrunmobile.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardsHomeScreen(navigator: AppNavigator, viewModel: LeaderboardsHomeViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val followed by viewModel.followedCategories.collectAsStateWithLifecycle()
    val favGames by viewModel.favoriteGames.collectAsStateWithLifecycle()
    val recent by viewModel.recentBoards.collectAsStateWithLifecycle()
    val picker by viewModel.picker.collectAsStateWithLifecycle()

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.lb_title), maxLines = 1, overflow = TextOverflow.Ellipsis) }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query, onValueChange = viewModel::onQuery,
                placeholder = { Text(stringResource(R.string.lb_pick_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { viewModel.onQuery("") }) { Icon(Icons.Rounded.Close, stringResource(UiR.string.ui_clear)) } },
                singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                if (results.isNotEmpty()) {
                    items(results, key = { "r" + it.id }) { g -> GameListItem(g, onClick = { viewModel.openPicker(g.id) }) }
                } else {
                    if (followed.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.lb_favorite_categories)) }
                        items(followed, key = { "f" + it.targetId }) { fav ->
                            BoardRow(fav.title, fav.subtitle) { fav.gameId?.let { navigator.navigate(LeaderboardRoute(it, fav.categoryId, fav.levelId)) } }
                        }
                    }
                    if (recent.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.lb_recent)) }
                        items(recent, key = { "h" + it.targetId + it.extraId }) { h ->
                            BoardRow(h.title, null) { h.gameId?.let { navigator.navigate(LeaderboardRoute(it, h.targetId, h.extraId)) } }
                        }
                    }
                    if (favGames.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.lb_favorite_games)) }
                        items(favGames, key = { "g" + it.targetId }) { fav ->
                            GameListItem(
                                com.speedrunmobile.core.model.GameSummary(fav.targetId, fav.title, null, "", fav.imageUrl),
                                onClick = { viewModel.openPicker(fav.targetId) },
                            )
                        }
                    }
                    if (followed.isEmpty() && recent.isEmpty() && favGames.isEmpty()) {
                        item { EmptyState(stringResource(R.string.lb_empty_title), stringResource(R.string.lb_empty_msg), icon = Icons.Rounded.Leaderboard) }
                    }
                }
            }
        }
    }

    picker?.let { state ->
        ModalBottomSheet(onDismissRequest = viewModel::closePicker) {
            LoadStateContent(state, onRetry = viewModel::closePicker) { game, _ ->
                LazyColumn(Modifier.heightIn(max = 560.dp).padding(bottom = 24.dp)) {
                    item { Text(game.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp)) }
                    item { SectionHeader(stringResource(R.string.lb_choose_category)) }
                    items(game.fullGameCategories, key = { it.id }) { c ->
                        BoardRow(c.name, null) { viewModel.closePicker(); navigator.navigate(LeaderboardRoute(game.id, c.id)) }
                    }
                    if (game.levels.isNotEmpty() && game.levelCategories.isNotEmpty()) {
                        game.levels.forEach { level ->
                            item(key = "lvl" + level.id) { SectionHeader(level.name) }
                            items(game.levelCategories, key = { level.id + it.id }) { c ->
                                BoardRow(c.name, level.name) { viewModel.closePicker(); navigator.navigate(LeaderboardRoute(game.id, c.id, level.id)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
}
