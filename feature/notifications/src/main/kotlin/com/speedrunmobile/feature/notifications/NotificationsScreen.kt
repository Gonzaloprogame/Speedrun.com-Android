package com.speedrunmobile.feature.notifications

import androidx.compose.ui.text.style.TextOverflow
import com.speedrunmobile.core.designsystem.component.FitText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.AlertRepository
import com.speedrunmobile.core.model.LocalAlert
import com.speedrunmobile.core.model.Page
import com.speedrunmobile.core.model.SrcNotification
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.GameDetailRoute
import com.speedrunmobile.core.navigation.NotificationsRoute
import com.speedrunmobile.core.navigation.RunRoute
import com.speedrunmobile.core.navigation.UserRoute
import com.speedrunmobile.core.ui.BackButton
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.LoadStateContent
import com.speedrunmobile.core.ui.relativeTime
import com.speedrunmobile.core.ui.toContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val alerts: AlertRepository,
    private val account: AccountRepository,
    private val scheduler: FollowWorkScheduler,
    val notifier: AlertNotifier,
) : ViewModel() {
    val localAlerts = alerts.observeAlerts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val checking = scheduler.observeRunning().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val hasKey = account.hasApiKey.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _official = MutableStateFlow<LoadState<Page<SrcNotification>>?>(null)
    val official: StateFlow<LoadState<Page<SrcNotification>>?> = _official.asStateFlow()

    fun loadOfficial(force: Boolean = false) = viewModelScope.launch {
        if (!account.hasApiKey.first()) { _official.value = null; return@launch }
        _official.value = LoadState.Loading
        _official.value = try { account.getNotifications(0, force).toContent() } catch (e: Exception) { LoadState.Error(e.toAppError()) }
    }

    fun checkNow() = scheduler.runNow()
    fun markAllRead() = viewModelScope.launch { alerts.markAllRead() }
    fun clear() = viewModelScope.launch { alerts.clear() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(navigator: AppNavigator, viewModel: NotificationsViewModel = hiltViewModel()) {
    val alerts by viewModel.localAlerts.collectAsStateWithLifecycle()
    val checking by viewModel.checking.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notif_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton(navigator::back) },
                actions = {
                    if (tab == 0) {
                        IconButton(onClick = viewModel::markAllRead) { Icon(Icons.Rounded.DoneAll, stringResource(R.string.notif_mark_read)) }
                        IconButton(onClick = viewModel::clear) { Icon(Icons.Rounded.DeleteSweep, stringResource(R.string.notif_clear)) }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SecondaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { FitText(stringResource(R.string.notif_tab_alerts)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { FitText(stringResource(R.string.notif_tab_official)) })
            }
            if (tab == 0) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = viewModel::checkNow, enabled = !checking) {
                        if (checking) CircularProgressIndicator(Modifier.size(18.dp)) else Icon(Icons.Rounded.Refresh, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(if (checking) R.string.notif_checking else R.string.notif_check_now))
                    }
                }
                if (alerts.isEmpty()) {
                    EmptyState(stringResource(R.string.notif_alerts_empty_title), stringResource(R.string.notif_alerts_empty_msg), icon = Icons.Rounded.NotificationsNone)
                } else {
                    LazyColumn { items(alerts, key = { it.id }) { AlertRow(it, viewModel.notifier, navigator) } }
                }
            } else {
                OfficialTab(viewModel, navigator)
            }
        }
    }
}

@Composable
private fun AlertRow(alert: LocalAlert, notifier: AlertNotifier, navigator: AppNavigator) {
    Column(
        Modifier.fillMaxWidth().clickable(role = Role.Button) {
            when {
                alert.runId != null -> navigator.navigate(RunRoute(alert.runId!!))
                alert.userId != null -> navigator.navigate(UserRoute(alert.userId!!))
                alert.gameId != null -> navigator.navigate(GameDetailRoute(alert.gameId!!))
            }
        }.padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(notifier.title(alert.type), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            if (!alert.read) Pill(stringResource(R.string.notif_unread), MaterialTheme.colorScheme.secondary)
        }
        Text(alert.title, style = MaterialTheme.typography.titleSmall)
        Text(notifier.body(alert), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(2.dp))
        Text(relativeTime(alert.createdAtMillis) + " · " + stringResource(R.string.notif_local_label), style = MaterialTheme.typography.labelSmall, color = SpeedrunTheme.colors.local)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun OfficialTab(viewModel: NotificationsViewModel, navigator: AppNavigator) {
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    val official by viewModel.official.collectAsStateWithLifecycle()
    LaunchedEffect(hasKey) { viewModel.loadOfficial() }
    if (!hasKey) {
        EmptyState(stringResource(R.string.notif_tab_official), stringResource(R.string.notif_official_need_key), icon = Icons.Rounded.NotificationsNone)
        return
    }
    val state = official ?: return
    LoadStateContent(state, onRetry = { viewModel.loadOfficial(true) }) { page, freshness ->
        LazyColumn {
            item { FreshnessBanner(freshness, onRefresh = { viewModel.loadOfficial(true) }) }
            if (page.items.isEmpty()) item { EmptyState(stringResource(R.string.notif_tab_official), stringResource(R.string.notif_official_empty)) }
            items(page.items, key = { it.id }) { n ->
                Column(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) {
                        when {
                            n.runId != null -> navigator.navigate(RunRoute(n.runId!!))
                            n.gameId != null -> navigator.navigate(GameDetailRoute(n.gameId!!))
                            n.itemUri != null -> navigator.openExternal(n.itemUri!!)
                        }
                    }.padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(n.text, style = MaterialTheme.typography.bodyMedium, color = if (n.read) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                    n.created?.let { Text(it.replace('T', ' ').removeSuffix("Z"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

fun NavGraphBuilder.notificationsGraph(navigator: AppNavigator) {
    composable<NotificationsRoute> { NotificationsScreen(navigator) }
}
