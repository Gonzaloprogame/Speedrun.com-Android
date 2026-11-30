package com.speedrunmobile.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.HistoryItem
import com.speedrunmobile.core.model.HistoryType
import com.speedrunmobile.core.model.categoryId
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.CompetitionsRoute
import com.speedrunmobile.core.navigation.FavoritesRoute
import com.speedrunmobile.core.navigation.GameDetailRoute
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.navigation.LeaderboardsRoute
import com.speedrunmobile.core.navigation.NotificationsRoute
import com.speedrunmobile.core.navigation.RunRoute
import com.speedrunmobile.core.navigation.SearchRoute
import com.speedrunmobile.core.navigation.SettingsRoute
import com.speedrunmobile.core.navigation.SplitsListRoute
import com.speedrunmobile.core.navigation.TimerRoute
import com.speedrunmobile.core.navigation.UserRoute
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.GameCoverCard
import com.speedrunmobile.core.ui.LoadStateContent
import com.speedrunmobile.core.ui.RunFeedItem
import com.speedrunmobile.core.ui.formattedTime
import com.speedrunmobile.core.ui.playerNames

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navigator: AppNavigator, viewModel: HomeViewModel = hiltViewModel()) {
    val feed by viewModel.feed.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val recent by viewModel.recentlyViewed.collectAsStateWithLifecycle()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val unread by viewModel.unreadAlerts.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.home_title), fontWeight = FontWeight.Black) },
                actions = {
                    IconButton(onClick = { navigator.navigate(NotificationsRoute) }) {
                        BadgedBox(badge = { if (unread > 0) Badge { Text(unread.coerceAtMost(99).toString()) } }) {
                            Icon(Icons.Rounded.Notifications, contentDescription = stringResource(R.string.home_notifications))
                        }
                    }
                    IconButton(onClick = { navigator.navigate(SettingsRoute) }) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.home_settings))
                    }
                },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = false,
            onRefresh = viewModel::refresh,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                item { SearchEntry { navigator.navigate(SearchRoute()) } }
                item { QuickActions(navigator) }

                if (favorites.isNotEmpty()) {
                    item { SectionHeader(stringResource(R.string.home_favorites), actionLabel = stringResource(R.string.home_see_all), onAction = { navigator.navigate(FavoritesRoute) }) }
                    item {
                        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
                            items(favorites.take(15), key = { it.type.name + it.targetId }) { fav ->
                                GameCoverCard(fav.title, fav.imageUrl, onClick = { navigator.openFavorite(fav) }, subtitle = fav.subtitle)
                            }
                        }
                    }
                }

                if (recent.isNotEmpty()) {
                    item { SectionHeader(stringResource(R.string.home_recent_viewed)) }
                    item {
                        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
                            items(recent, key = { it.type.name + it.targetId }) { h ->
                                GameCoverCard(h.title, h.imageUrl, onClick = { navigator.openHistory(h) }, subtitle = h.subtitle)
                            }
                        }
                    }
                }

                item {
                    LoadStateContent(feed, onRetry = viewModel::refresh) { data, freshness ->
                        Column {
                            FreshnessBanner(freshness, onRefresh = viewModel::refresh)
                            if (data.activeGames.isNotEmpty()) {
                                SectionHeader(stringResource(R.string.home_active_games))
                                Text(
                                    stringResource(R.string.home_active_games_hint),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                                    items(data.activeGames, key = { it.id }) { g ->
                                        GameCoverCard(g.name, g.coverUrl, onClick = { navigator.navigate(GameDetailRoute(g.id)) }, subtitle = g.releaseYear?.toString())
                                    }
                                }
                            }
                            if (records.isNotEmpty()) {
                                SectionHeader(stringResource(R.string.home_featured_records))
                                records.forEach { rec -> RecordCard(rec, navigator) }
                            }
                            SectionHeader(stringResource(R.string.home_recent_activity))
                            data.recentRuns.take(12).forEach { RunFeedItem(it) { navigator.navigate(RunRoute(it.run.id)) } }
                            if (data.newGames.isNotEmpty()) {
                                SectionHeader(stringResource(R.string.home_new_games))
                                LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
                                    items(data.newGames, key = { it.id }) { g ->
                                        GameCoverCard(g.name, g.coverUrl, onClick = { navigator.navigate(GameDetailRoute(g.id)) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchEntry(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.home_search_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickActions(navigator: AppNavigator) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuickAction(Icons.Rounded.Leaderboard, stringResource(R.string.home_quick_leaderboards), Modifier.weight(1f)) { navigator.navigate(LeaderboardsRoute) }
        QuickAction(Icons.Rounded.Timer, stringResource(R.string.home_quick_timer), Modifier.weight(1f)) { navigator.navigate(TimerRoute()) }
        QuickAction(Icons.Rounded.ViewList, stringResource(R.string.home_quick_splits), Modifier.weight(1f)) { navigator.navigate(SplitsListRoute) }
        QuickAction(Icons.Rounded.Groups, stringResource(R.string.home_quick_races), Modifier.weight(1f)) { navigator.navigate(CompetitionsRoute) }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun RecordCard(rec: FeaturedRecord, navigator: AppNavigator) {
    val entry = rec.board.entries.first()
    val wrLabel = stringResource(R.string.home_world_record)
    SrCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .semantics { contentDescription = "$wrLabel ${rec.title}" },
        onClick = { navigator.navigate(LeaderboardRoute(rec.board.gameId, rec.board.categoryId, rec.board.levelId)) },
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RemoteImage(rec.gameCover, null, Modifier.size(width = 40.dp, height = 52.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(rec.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(entry.run.playerNames(rec.board.players), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = SpeedrunTheme.colors.podiumGold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(entry.run.formattedTime(rec.board.timing, showMillis = false), style = TimerTextStyles.Row)
        }
    }
}

fun AppNavigator.openFavorite(fav: Favorite) = when (fav.type) {
    FavoriteType.GAME -> navigate(GameDetailRoute(fav.targetId))
    FavoriteType.CATEGORY -> fav.gameId?.let { navigate(LeaderboardRoute(it, fav.categoryId, fav.levelId)) } ?: Unit
    FavoriteType.USER -> navigate(UserRoute(fav.targetId))
    FavoriteType.RUN -> navigate(RunRoute(fav.targetId))
}

private fun AppNavigator.openHistory(h: HistoryItem) = when (h.type) {
    HistoryType.GAME -> navigate(GameDetailRoute(h.targetId))
    HistoryType.RUN -> navigate(RunRoute(h.targetId))
    HistoryType.USER -> navigate(UserRoute(h.targetId))
    HistoryType.LEADERBOARD -> h.gameId?.let { navigate(LeaderboardRoute(it, h.targetId, h.extraId)) } ?: Unit
}

