package com.speedrunmobile.feature.runs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.designsystem.component.InfoRow
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.model.Player
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.GameDetailRoute
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.navigation.UserRoute
import com.speedrunmobile.core.ui.BackButton
import com.speedrunmobile.core.ui.FavoriteIconButton
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.LoadStateContent
import com.speedrunmobile.core.ui.UserListItem
import com.speedrunmobile.core.ui.color
import com.speedrunmobile.core.ui.label
import com.speedrunmobile.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunDetailScreen(navigator: AppNavigator, viewModel: RunDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isFavorite by viewModel.isFavorite.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.run_title)) },
                navigationIcon = { BackButton(navigator::back) },
                actions = {
                    FavoriteIconButton(isFavorite, viewModel::toggleFavorite)
                    (state as? com.speedrunmobile.core.ui.LoadState.Content)?.data?.run?.weblink?.let { link ->
                        IconButton(onClick = { navigator.openExternal(link) }) { Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.run_open_original)) }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            LoadStateContent(state, onRetry = viewModel::refresh) { d, freshness -> RunContent(d, freshness, navigator, viewModel::refresh) }
        }
    }
}

@Composable
private fun RunContent(d: RunDetail, freshness: com.speedrunmobile.core.ui.Freshness?, navigator: AppNavigator, onRefresh: () -> Unit) {
    val run = d.run
    val showMs = d.gameRuleset?.showMilliseconds ?: false
    val yes = stringResource(R.string.run_yes)
    val no = stringResource(R.string.run_no)
    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
        item { FreshnessBanner(freshness, onRefresh) }
        item {
            SrCard(
                Modifier.fillMaxWidth().padding(16.dp),
                onClick = { d.game?.let { navigator.navigate(LeaderboardRoute(it.id, run.categoryId, run.levelId)) } },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RemoteImage(d.game?.coverUrl, null, Modifier.size(width = 56.dp, height = 74.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.game?.name ?: run.gameId, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(d.category?.name, d.level?.name).joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Pill(run.status.type.label(), run.status.type.color())
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(TimeFormat.formatMillis(run.times.primaryMillis, showMs || run.times.primaryMillis % 1000 != 0L), style = TimerTextStyles.Main.copy(fontSize = TimerTextStyles.Main.fontSize * 0.7f))
                val method = d.gameRuleset?.defaultTime
                method?.let { Text(stringResource(R.string.run_primary) + " · " + it.label(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                TimingMethod.entries.forEach { m ->
                    val t = run.times.forMethod(m)
                    if (t != null && m != method) InfoRow(m.label(), TimeFormat.formatMillis(t, true))
                }
            }
        }
        item { SectionHeader(stringResource(R.string.run_players)) }
        d.players.forEach { p ->
            item(key = "p" + p.name) {
                when (p) {
                    is Player.Registered -> UserListItem(p.user, onClick = { navigator.navigate(UserRoute(p.user.id)) })
                    is Player.Guest -> Text("${p.name} (${stringResource(UiR.string.ui_guest)})", modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                }
            }
        }
        item {
            SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                InfoRow(stringResource(R.string.run_date), run.date ?: "—")
                run.submitted?.let { InfoRow(stringResource(R.string.run_submitted), it.replace('T', ' ').removeSuffix("Z")) }
                InfoRow(stringResource(R.string.run_platform), d.platform?.name ?: run.platformId ?: "—")
                InfoRow(stringResource(R.string.run_region), d.region?.name ?: run.regionId ?: "—")
                InfoRow(stringResource(R.string.run_emulator), if (run.emulated) yes else no)
                d.game?.let { g -> InfoRow(g.name, stringResource(UiR.string.ui_more), onClick = { navigator.navigate(GameDetailRoute(g.id)) }) }
            }
        }
        if (run.values.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.run_variables)) }
            item {
                SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    run.values.forEach { (varId, valueId) ->
                        val v = d.variables.firstOrNull { it.id == varId }
                        InfoRow(v?.name ?: varId, v?.values?.firstOrNull { it.id == valueId }?.label ?: valueId)
                    }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.run_verification)) }
        item {
            SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                InfoRow(stringResource(R.string.run_status), run.status.type.label())
                d.examiner?.let { ex -> InfoRow(stringResource(R.string.run_verifier), ex.name, onClick = { navigator.navigate(UserRoute(ex.id)) }) }
                    ?: run.status.examinerId?.let { InfoRow(stringResource(R.string.run_verifier), it) }
                run.status.verifyDate?.let { InfoRow(stringResource(R.string.run_verify_date), it.replace('T', ' ').removeSuffix("Z")) }
                run.status.reason?.let { InfoRow(stringResource(R.string.run_reason), it) }
            }
        }
        item { SectionHeader(stringResource(R.string.run_videos)) }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (run.videoLinks.isEmpty() && run.videoText.isNullOrBlank()) {
                    Text(stringResource(R.string.run_no_video), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                run.videoLinks.forEach { link ->
                    OutlinedButton(onClick = { navigator.openExternal(link) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.PlayCircle, null); Spacer(Modifier.width(8.dp))
                        Text(link.removePrefix("https://").removePrefix("http://").removePrefix("www."), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                run.videoText?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                run.splitsUrl?.let { url ->
                    TextButton(onClick = { navigator.openExternal(url) }) { Icon(Icons.Rounded.Timeline, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.run_splits)) }
                }
            }
        }
        run.comment?.let { c ->
            item { SectionHeader(stringResource(R.string.run_comment)) }
            item { Text(c, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp)) }
        }
        item {
            Column(Modifier.padding(16.dp)) {
                OutlinedButton(onClick = { navigator.openExternal(run.weblink) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.run_open_original)) }
                Text(stringResource(R.string.run_follow_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}
