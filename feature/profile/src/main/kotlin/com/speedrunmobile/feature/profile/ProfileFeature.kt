package com.speedrunmobile.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.speedrunmobile.core.designsystem.component.GradientButton
import com.speedrunmobile.core.designsystem.component.GradientIcon
import com.speedrunmobile.core.designsystem.component.Overline
import com.speedrunmobile.core.designsystem.component.brandGlow
import com.speedrunmobile.core.designsystem.theme.Brand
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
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
import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.domain.repository.UserRepository
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.HistoryItem
import com.speedrunmobile.core.model.HistoryType
import com.speedrunmobile.core.model.RankedRun
import com.speedrunmobile.core.model.User
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.CompetitionsRoute
import com.speedrunmobile.core.navigation.ModerationRoute
import com.speedrunmobile.core.navigation.FavoritesRoute
import com.speedrunmobile.core.navigation.GameDetailRoute
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.navigation.NotificationsRoute
import com.speedrunmobile.core.navigation.ProfileRoute
import com.speedrunmobile.core.navigation.RunRoute
import com.speedrunmobile.core.navigation.SettingsRoute
import com.speedrunmobile.core.navigation.SplitsListRoute
import com.speedrunmobile.core.navigation.StatisticsRoute
import com.speedrunmobile.core.navigation.UserRoute
import com.speedrunmobile.core.navigation.UserSearchRoute
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.LeaderboardRow
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.UserNameText
import com.speedrunmobile.core.ui.message
import com.speedrunmobile.core.ui.relativeTime
import com.speedrunmobile.core.ui.toContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LinkedProfile(val user: User, val pbs: List<RankedRun>)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val account: AccountRepository,
    private val users: UserRepository,
    favorites: FavoritesRepository,
    private val history: HistoryRepository,
) : ViewModel() {
    val hasKey = account.hasApiKey.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val followedCounts = favorites.observeAll().map { l ->
        val f = l.filter { it.followed }
        Triple(f.count { it.type == FavoriteType.GAME }, f.count { it.type == FavoriteType.CATEGORY }, f.count { it.type == FavoriteType.USER })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Triple(0, 0, 0))
    val recent = history.observeRecent(12).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _profile = MutableStateFlow<LoadState<LinkedProfile>?>(null)
    val profile: StateFlow<LoadState<LinkedProfile>?> = _profile.asStateFlow()

    init {
        viewModelScope.launch {
            account.hasApiKey.collectLatest { linked -> if (linked) load(false) else _profile.value = null }
        }
    }

    fun refresh() = viewModelScope.launch { load(true) }

    private suspend fun load(force: Boolean) {
        if (_profile.value !is LoadState.Content) _profile.value = LoadState.Loading
        _profile.value = try {
            val me = account.getProfile(force)
            val pbs = runCatching { users.getPersonalBests(me.data.id, force).data }.getOrDefault(emptyList())
            me.map { LinkedProfile(it, pbs.sortedBy { pb -> pb.place }) }.toContent()
        } catch (e: Exception) {
            LoadState.Error(e.toAppError())
        }
    }

    fun clearHistory() = viewModelScope.launch { history.clear() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navigator: AppNavigator, viewModel: ProfileViewModel = hiltViewModel()) {
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val counts by viewModel.followedCounts.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()

    Scaffold(contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0)) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Box(Modifier.fillMaxWidth().brandGlow(intensity = 0.3f)) {
                    Column(Modifier.statusBarsPadding().padding(start = 20.dp, top = 16.dp, bottom = 4.dp)) {
                        Overline(stringResource(R.string.profile_shortcuts))
                        Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineLarge)
                    }
                }
            }
            item {
                if (!hasKey) {
                    SrCard(Modifier.fillMaxWidth().padding(16.dp), border = Brand.primaryGradient) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GradientIcon(Icons.Rounded.Key, Brand.primaryGradient, size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.profile_not_linked_title), style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(stringResource(R.string.profile_not_linked_msg), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(14.dp))
                        GradientButton(stringResource(R.string.profile_link), { navigator.navigate(SettingsRoute) }, icon = Icons.Rounded.Key)
                    }
                } else {
                    LinkedCard(profile, navigator, viewModel::refresh)
                }
            }
            val pbs = (profile as? LoadState.Content)?.data?.pbs.orEmpty()
            if (pbs.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.profile_my_pbs)) }
                items(pbs.take(8), key = { it.run.id }) { pb ->
                    LeaderboardRow(
                        pb.place, pb.run,
                        playerNames = listOfNotNull(pb.game?.name, pb.category?.name, pb.level?.name).joinToString(" · "),
                        timing = pb.gameRuleset?.defaultTime ?: com.speedrunmobile.core.model.TimingMethod.REALTIME,
                        showMillis = pb.gameRuleset?.showMilliseconds ?: false,
                        subtitle = pb.run.date,
                        onClick = { navigator.navigate(RunRoute(pb.run.id)) },
                    )
                }
            }
            item { SectionHeader(stringResource(R.string.profile_shortcuts)) }
            if (hasKey) {
                item {
                    Shortcut(Icons.Rounded.Shield, Brush.linearGradient(listOf(Color(0xFF16A34A), Brand.Teal)), stringResource(R.string.profile_moderation), stringResource(R.string.profile_moderation_sub)) {
                        navigator.navigate(ModerationRoute())
                    }
                }
            }
            item { Shortcut(Icons.Rounded.Favorite, Brush.linearGradient(listOf(Brand.Pink, Brand.Violet)), stringResource(R.string.profile_favorites), stringResource(R.string.profile_followed, pluralStringResource(R.plurals.profile_followed_games, counts.first, counts.first), pluralStringResource(R.plurals.profile_followed_categories, counts.second, counts.second), pluralStringResource(R.plurals.profile_followed_runners, counts.third, counts.third))) { navigator.navigate(FavoritesRoute) } }
            item { Shortcut(Icons.Rounded.PersonSearch, Brand.primaryGradient, stringResource(R.string.profile_find_runners), null) { navigator.navigate(UserSearchRoute) } }
            item { Shortcut(Icons.Rounded.ViewList, Brush.linearGradient(listOf(Brand.Teal, Color(0xFF2F80FF))), stringResource(R.string.profile_splits), null) { navigator.navigate(SplitsListRoute) } }
            item { Shortcut(Icons.Rounded.BarChart, Brush.linearGradient(listOf(Color(0xFF2F80FF), Brand.Violet)), stringResource(R.string.profile_statistics), null) { navigator.navigate(StatisticsRoute) } }
            item { Shortcut(Icons.Rounded.EmojiEvents, Brand.warmGradient, stringResource(R.string.profile_competitions), null) { navigator.navigate(CompetitionsRoute) } }
            item { Shortcut(Icons.Rounded.Notifications, Brush.linearGradient(listOf(Brand.Orange, Brand.Pink)), stringResource(R.string.profile_notifications), null) { navigator.navigate(NotificationsRoute) } }
            item { Shortcut(Icons.Rounded.Settings, Brush.linearGradient(listOf(Color(0xFF6B7280), Color(0xFF374151))), stringResource(R.string.profile_settings), null) { navigator.navigate(SettingsRoute) } }
            item { SectionHeader(stringResource(R.string.profile_history), actionLabel = if (recent.isNotEmpty()) stringResource(R.string.profile_clear_history) else null, onAction = viewModel::clearHistory) }
            if (recent.isEmpty()) {
                item { Text(stringResource(R.string.profile_history_empty), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp)) }
            }
            items(recent, key = { "h" + it.type + it.targetId }) { h -> HistoryRow(h) { navigator.openHistory(h) } }
        }
    }
}

@Composable
private fun LinkedCard(profile: LoadState<LinkedProfile>?, navigator: AppNavigator, onRefresh: () -> Unit) {
    when (profile) {
        null, LoadState.Loading -> SrCard(Modifier.fillMaxWidth().padding(16.dp)) { Text(stringResource(com.speedrunmobile.core.ui.R.string.ui_loading)) }
        is LoadState.Error -> SrCard(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(if (profile.error == AppError.Unauthorized) stringResource(R.string.profile_key_invalid) else profile.error.message(), color = MaterialTheme.colorScheme.error)
            Row {
                TextButton(onClick = onRefresh) { Text(stringResource(com.speedrunmobile.core.ui.R.string.ui_retry)) }
                TextButton(onClick = { navigator.navigate(SettingsRoute) }) { Text(stringResource(R.string.profile_settings)) }
            }
        }
        is LoadState.Content -> {
            val u = profile.data.user
            SrCard(Modifier.fillMaxWidth().padding(16.dp), border = Brand.primaryGradient) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(72.dp).clip(CircleShape).background(Brand.primaryGradient), contentAlignment = Alignment.Center) {
                        RemoteImage(u.imageUrl ?: u.iconUrl, null, Modifier.size(64.dp), shape = CircleShape, placeholderSeed = u.name)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.profile_linked_as), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        UserNameText(u, style = MaterialTheme.typography.titleLarge)
                        u.countryName?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { navigator.navigate(UserRoute(u.id)) }) { Text(stringResource(R.string.profile_public_profile)) }
            }
            FreshnessBanner(profile.freshness, onRefresh)
        }
    }
}

@Composable
private fun Shortcut(icon: ImageVector, brush: Brush, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        GradientIcon(icon, brush, size = 40.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HistoryRow(h: HistoryItem, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RemoteImage(h.imageUrl, null, Modifier.size(36.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(h.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(relativeTime(h.viewedAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun AppNavigator.openHistory(h: HistoryItem) {
    when (h.type) {
        HistoryType.GAME -> navigate(GameDetailRoute(h.targetId))
        HistoryType.RUN -> navigate(RunRoute(h.targetId))
        HistoryType.USER -> navigate(UserRoute(h.targetId))
        HistoryType.LEADERBOARD -> h.gameId?.let { navigate(LeaderboardRoute(it, h.targetId, h.extraId)) }
    }
}

fun NavGraphBuilder.profileGraph(navigator: AppNavigator) {
    composable<ProfileRoute> { ProfileScreen(navigator) }
}
