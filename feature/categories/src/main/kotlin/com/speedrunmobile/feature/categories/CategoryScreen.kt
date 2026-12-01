package com.speedrunmobile.feature.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.model.CategoryType
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.ui.BackButton
import com.speedrunmobile.core.ui.FavoriteIconButton
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.LeaderboardRow
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.LoadStateContent
import com.speedrunmobile.core.ui.playerNames
import com.speedrunmobile.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryScreen(navigator: AppNavigator, viewModel: CategoryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val favorite by viewModel.favorite.collectAsStateWithLifecycle()
    val detail = (state as? LoadState.Content)?.data
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(detail?.category?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton(navigator::back) },
                actions = {
                    if (detail != null) {
                        FavoriteIconButton(favorite != null, viewModel::toggleFollow)
                        IconButton(onClick = { navigator.openExternal(detail.category.weblink.ifBlank { detail.game.weblink }) }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(UiR.string.ui_open_in_browser))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            LoadStateContent(state, onRetry = viewModel::refresh) { d, freshness ->
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    item { FreshnessBanner(freshness, viewModel::refresh) }
                    item {
                        SrCard(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(d.game.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(d.category.name, style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Pill(stringResource(if (d.category.type == CategoryType.PER_GAME) R.string.cat_type_full_game else R.string.cat_type_level), MaterialTheme.colorScheme.primary)
                                if (d.category.miscellaneous) Pill(stringResource(R.string.cat_misc), MaterialTheme.colorScheme.tertiary)
                                // API "players": {"type": "exactly" | "up-to", "value": n}. Single-player categories need no pill.
                                d.category.playersValue?.takeIf { it > 1 }?.let { n ->
                                    val label = if (d.category.playersType == "up-to") stringResource(R.string.cat_players_up_to, n) else stringResource(R.string.cat_players, n)
                                    Pill(label, MaterialTheme.colorScheme.secondary)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            if (d.category.type == CategoryType.PER_GAME) {
                                Button(onClick = { navigator.navigate(LeaderboardRoute(d.game.id, d.category.id)) }) {
                                    Icon(Icons.Rounded.Leaderboard, null); Spacer(Modifier.padding(4.dp)); Text(stringResource(R.string.cat_view_leaderboard))
                                }
                            }
                            Text(stringResource(R.string.cat_follow_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    item { SectionHeader(stringResource(R.string.cat_rules)) }
                    item {
                        Text(
                            d.category.rules ?: stringResource(R.string.cat_no_rules),
                            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    if (d.variables.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.cat_variables)) }
                        items(d.variables, key = { it.id }) { v ->
                            SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                                Text(v.name, style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    v.values.forEach { SuggestionChip(onClick = {}, label = { Text(it.label) }) }
                                }
                            }
                        }
                    }
                    val boards = d.records.filter { it.entries.isNotEmpty() }
                    if (boards.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.cat_records)) }
                        boards.forEach { b ->
                            val levelName = b.level?.name ?: d.game.levels.firstOrNull { it.id == b.levelId }?.name
                            if (levelName != null) item { Text(levelName, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
                            items(b.entries, key = { b.levelId + it.run.id }) { e ->
                                LeaderboardRow(
                                    e.place, e.run, e.run.playerNames(b.players), b.timing, d.game.ruleset.showMilliseconds, e.run.date,
                                    onClick = { navigator.navigate(LeaderboardRoute(d.game.id, d.category.id, b.levelId)) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
