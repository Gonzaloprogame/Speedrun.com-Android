package com.speedrunmobile.feature.runners

import androidx.compose.ui.text.style.TextOverflow
import com.speedrunmobile.core.designsystem.component.FitText
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import com.speedrunmobile.core.designsystem.component.brandGlow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.StatTile
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.model.User
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.RunRoute
import com.speedrunmobile.core.navigation.UserRoute
import com.speedrunmobile.core.ui.BackButton
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.LeaderboardRow
import com.speedrunmobile.core.ui.LoadMoreFooter
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.LoadStateContent
import com.speedrunmobile.core.ui.OnReachedEnd
import com.speedrunmobile.core.ui.RunFeedItem
import com.speedrunmobile.core.ui.UserListItem
import com.speedrunmobile.core.ui.UserNameText
import com.speedrunmobile.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserSearchScreen(navigator: AppNavigator, viewModel: UserSearchViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.runners_search_title), maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { BackButton(navigator::back) }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                query, viewModel::onQuery, placeholder = { Text(stringResource(R.string.runners_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) }, singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
            val state = results
            if (state == null) {
                EmptyState(stringResource(R.string.runners_search_title), stringResource(R.string.runners_search_empty), icon = Icons.Rounded.Search)
            } else {
                LoadStateContent(state, onRetry = { viewModel.onQuery(query) }) { users, _ ->
                    if (users.isEmpty()) EmptyState(stringResource(UiR.string.ui_no_results), query)
                    LazyColumn { items(users, key = { it.id }) { u -> UserListItem(u, onClick = { navigator.navigate(UserRoute(u.id)) }) } }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(navigator: AppNavigator, viewModel: UserProfileViewModel = hiltViewModel()) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val favorite by viewModel.favorite.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val u = (user as? LoadState.Content)?.data
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(u?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton(navigator::back) },
                actions = {
                    u?.let { IconButton(onClick = { navigator.openExternal(it.weblink) }) { Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(UiR.string.ui_open_in_browser)) } }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            LoadStateContent(user, onRetry = viewModel::refresh) { usr, freshness ->
                Column {
                    UserHeader(usr, isFollowed = favorite != null, onFollow = viewModel::toggleFollow, navigator = navigator)
                    FreshnessBanner(freshness, viewModel::refresh)
                    SecondaryTabRow(selectedTabIndex = tab) {
                        listOf(R.string.runners_tab_pbs, R.string.runners_tab_history, R.string.runners_tab_stats).forEachIndexed { i, t ->
                            Tab(selected = tab == i, onClick = { tab = i }, text = { FitText(stringResource(t)) })
                        }
                    }
                    when (tab) {
                        0 -> PbsTab(viewModel, navigator)
                        1 -> HistoryTab(viewModel, navigator)
                        2 -> StatsTab(viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun UserHeader(u: User, isFollowed: Boolean, onFollow: () -> Unit, navigator: AppNavigator) {
    Column(Modifier.fillMaxWidth().brandGlow(intensity = 0.25f).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(84.dp).clip(CircleShape).background(com.speedrunmobile.core.designsystem.theme.Brand.primaryGradient),
                contentAlignment = Alignment.Center,
            ) { RemoteImage(u.imageUrl ?: u.iconUrl, null, Modifier.size(76.dp), shape = CircleShape, placeholderSeed = u.name) }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                UserNameText(u, style = MaterialTheme.typography.headlineSmall)
                Text(listOfNotNull(u.countryName, u.regionName?.takeIf { it != u.countryName }, u.pronouns).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                u.signup?.let { Text(stringResource(R.string.runners_signup, it.take(10)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                u.role?.takeIf { it != "user" }?.let { Pill(it, MaterialTheme.colorScheme.primary) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = onFollow) {
                Icon(if (isFollowed) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd, null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (isFollowed) R.string.runners_unfollow else R.string.runners_follow))
            }
            u.twitchUrl?.let { TextButton(onClick = { navigator.openExternal(it) }) { Text("Twitch") } }
            u.youtubeUrl?.let { TextButton(onClick = { navigator.openExternal(it) }) { Text("YouTube") } }
        }
        if (isFollowed) Text(stringResource(R.string.runners_follow_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PbsTab(viewModel: UserProfileViewModel, navigator: AppNavigator) {
    val pbs by viewModel.pbs.collectAsStateWithLifecycle()
    LoadStateContent(pbs, onRetry = viewModel::refresh) { groups, _ ->
        if (groups.isEmpty()) {
            EmptyState(stringResource(R.string.runners_tab_pbs), stringResource(R.string.runners_no_pbs))
            return@LoadStateContent
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            groups.forEach { g ->
                item(key = "g" + g.gameId) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RemoteImage(g.coverUrl, null, Modifier.size(width = 30.dp, height = 40.dp), placeholderSeed = g.gameName)
                        Spacer(Modifier.width(10.dp))
                        Text(g.gameName, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                items(g.runs, key = { it.run.id }) { pb ->
                    LeaderboardRow(
                        place = pb.place, run = pb.run,
                        playerNames = listOfNotNull(pb.category?.name, pb.level?.name).joinToString(" · ").ifBlank { pb.run.categoryId },
                        timing = pb.gameRuleset?.defaultTime ?: com.speedrunmobile.core.model.TimingMethod.REALTIME,
                        showMillis = pb.gameRuleset?.showMilliseconds ?: false,
                        subtitle = pb.run.date,
                        onClick = { navigator.navigate(RunRoute(pb.run.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryTab(viewModel: UserProfileViewModel, navigator: AppNavigator) {
    val state by viewModel.runHistory.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) { if (state.items.isEmpty() && !state.endReached) viewModel.loadMoreHistory() }
    listState.OnReachedEnd { viewModel.loadMoreHistory() }
    LazyColumn(state = listState) {
        item { FreshnessBanner(state.freshness) }
        items(state.items, key = { it.run.id }) { d -> RunFeedItem(d) { navigator.navigate(RunRoute(d.run.id)) } }
        item { LoadMoreFooter(state.loadingMore || state.loadingInitial, state.error, state.endReached) { viewModel.loadMoreHistory() } }
    }
}

@Composable
private fun StatsTab(viewModel: UserProfileViewModel) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val s = stats ?: return
    val c = SpeedrunTheme.colors
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(s.personalBests.toString(), stringResource(R.string.runners_pbs), Modifier.weight(1f))
                StatTile(s.worldRecords.toString(), stringResource(R.string.runners_wrs), Modifier.weight(1f), accent = c.podiumGold)
                StatTile(s.podiums.toString(), stringResource(R.string.runners_podiums), Modifier.weight(1f), accent = c.podiumSilver)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(s.games.toString(), stringResource(R.string.runners_games_played), Modifier.weight(1f))
                StatTile(s.fullGameRuns.toString(), stringResource(R.string.runners_full_game), Modifier.weight(1f))
                StatTile(s.levelRuns.toString(), stringResource(R.string.runners_levels), Modifier.weight(1f))
            }
        }
        s.averagePlace?.let { item { StatTile("%.1f".format(it), stringResource(R.string.runners_avg_place), Modifier.fillMaxWidth(), accent = MaterialTheme.colorScheme.secondary) } }
        item {
            Pill(stringResource(UiR.string.ui_official_data), c.verified)
            Text(stringResource(R.string.runners_stats_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

