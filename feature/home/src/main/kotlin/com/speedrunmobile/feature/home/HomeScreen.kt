package com.speedrunmobile.feature.home

import androidx.compose.ui.unit.sp
import com.speedrunmobile.core.designsystem.component.FitText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.GradientIcon
import com.speedrunmobile.core.designsystem.component.Overline
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.component.brandGlow
import com.speedrunmobile.core.designsystem.component.pressScale
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.designsystem.theme.glassBorder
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

    Scaffold(contentWindowInsets = WindowInsets(0)) { padding ->
        PullToRefreshBox(isRefreshing = false, onRefresh = viewModel::refresh, modifier = Modifier.padding(padding).fillMaxSize()) {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                item { HomeHeader(unread, navigator) }
                item { QuickActions(navigator) }

                if (records.isNotEmpty()) {
                    item { SectionHeader(stringResource(R.string.home_featured_records)) }
                    item {
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(records, key = { it.board.categoryId + it.board.levelId + it.gameId }) { RecordCard(it, navigator) }
                        }
                    }
                }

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

                item {
                    LoadStateContent(feed, onRetry = viewModel::refresh) { data, freshness ->
                        Column {
                            if (data.activeGames.isNotEmpty()) {
                                SectionHeader(stringResource(R.string.home_active_games), subtitle = stringResource(R.string.home_active_subtitle))
                                LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
                                    itemsIndexed(data.activeGames, key = { _, g -> g.id }) { i, g ->
                                        GameCoverCard(g.name, g.coverUrl, onClick = { navigator.navigate(GameDetailRoute(g.id)) }, subtitle = g.releaseYear?.toString(), badge = "#${i + 1}")
                                    }
                                }
                            }
                            SectionHeader(stringResource(R.string.home_recent_activity))
                            FreshnessBanner(freshness, onRefresh = viewModel::refresh)
                            data.recentRuns.take(10).forEach { RunFeedItem(it) { navigator.navigate(RunRoute(it.run.id)) } }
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
            }
        }
    }
}

@Composable
private fun HomeHeader(unread: Int, navigator: AppNavigator) {
    Box(Modifier.fillMaxWidth().brandGlow(intensity = 0.32f)) {
        Column(Modifier.statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Overline(stringResource(R.string.home_greeting))
                    Text(
                        buildAnnotatedString {
                            append("Speedrun ")
                            withStyle(SpanStyle(brush = Brand.primaryGradient)) { append("Mobile") }
                        },
                        style = MaterialTheme.typography.headlineLarge,
                    )
                }
                IconButton(onClick = { navigator.navigate(NotificationsRoute) }) {
                    BadgedBox(badge = { if (unread > 0) Badge(containerColor = Brand.Pink) { Text(unread.coerceAtMost(99).toString()) } }) {
                        Icon(Icons.Rounded.Notifications, contentDescription = stringResource(R.string.home_notifications))
                    }
                }
                IconButton(onClick = { navigator.navigate(SettingsRoute) }) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.home_settings))
                }
            }
            Spacer(Modifier.height(14.dp))
            SearchPill { navigator.navigate(SearchRoute()) }
        }
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier.padding(end = 12.dp).fillMaxWidth().pressScale(interaction).height(54.dp).clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
            .border(1.dp, glassBorder(), shape)
            .clickable(interaction, androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.width(12.dp))
        Text(stringResource(R.string.home_search_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickActions(navigator: AppNavigator) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickAction(Icons.Rounded.Leaderboard, stringResource(R.string.home_quick_leaderboards), Brand.primaryGradient, Modifier.weight(1f)) { navigator.navigate(LeaderboardsRoute) }
        QuickAction(Icons.Rounded.Timer, stringResource(R.string.home_quick_timer), Brand.warmGradient, Modifier.weight(1f)) { navigator.navigate(TimerRoute()) }
        QuickAction(Icons.AutoMirrored.Rounded.ViewList, stringResource(R.string.home_quick_splits), Brush.linearGradient(listOf(Brand.Teal, Color(0xFF2F80FF))), Modifier.weight(1f)) { navigator.navigate(SplitsListRoute) }
        QuickAction(Icons.Rounded.Groups, stringResource(R.string.home_quick_races), Brush.linearGradient(listOf(Brand.Orange, Brand.Pink)), Modifier.weight(1f)) { navigator.navigate(CompetitionsRoute) }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, brush: Brush, modifier: Modifier, onClick: () -> Unit) {
    SrCard(modifier, onClick = onClick, contentPadding = PaddingValues(vertical = 12.dp, horizontal = 4.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            GradientIcon(icon, brush, size = 42.dp)
            Spacer(Modifier.height(8.dp))
            FitText(label, style = MaterialTheme.typography.labelMedium, minFontSize = 8.sp)
        }
    }
}

@Composable
private fun RecordCard(rec: FeaturedRecord, navigator: AppNavigator) {
    val entry = rec.board.entries.first()
    val wrLabel = stringResource(R.string.home_world_record)
    val shape = MaterialTheme.shapes.extraLarge
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier.width(290.dp).height(168.dp).pressScale(interaction).clip(shape)
            .border(1.dp, glassBorder(), shape)
            .clickable(interaction, androidx.compose.material3.ripple(), role = Role.Button) {
                navigator.navigate(LeaderboardRoute(rec.board.gameId, rec.board.categoryId, rec.board.levelId))
            }
            .semantics(mergeDescendants = true) { contentDescription = "$wrLabel ${rec.title}" },
    ) {
        RemoteImage(rec.gameCover, contentDescription = null, placeholderSeed = rec.title, shape = RoundedCornerShape(0.dp), showInitials = false, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.Black.copy(alpha = 0.88f), Brand.VioletDeep.copy(alpha = 0.55f)))))
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EmojiEvents, null, tint = Brand.Amber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Overline(wrLabel, color = Brand.Amber)
            }
            Column {
                Text(rec.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(entry.run.playerNames(rec.board.players), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
            }
            FitText(
                entry.run.formattedTime(rec.board.timing, showMillis = false),
                style = TimerTextStyles.Large.copy(brush = Brand.goldGradient), minFontSize = 18.sp,
            )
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
