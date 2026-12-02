package com.speedrunmobile.feature.runs

import com.speedrunmobile.core.ui.share.ShareCardDialog
import com.speedrunmobile.core.ui.share.ShareCard
import com.speedrunmobile.core.model.RunStatusType
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import com.speedrunmobile.core.designsystem.component.HeroBackdrop
import com.speedrunmobile.core.designsystem.component.Overline
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.ui.OverlayTopBar
import com.speedrunmobile.core.ui.message
import com.speedrunmobile.core.ui.scrolledPastHero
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.designsystem.component.InfoRow
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.component.FitText
import com.speedrunmobile.core.ui.video.RunVideoLinks
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.model.Player
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.GameDetailRoute
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.navigation.TimerRoute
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
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scrolled by listState.scrolledPastHero()
    val detail = (state as? com.speedrunmobile.core.ui.LoadState.Content)?.data
    var shareCard by remember { mutableStateOf<ShareCard?>(null) }
    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Box(Modifier.fillMaxSize()) {
        when (val s = state) {
            com.speedrunmobile.core.ui.LoadState.Loading -> com.speedrunmobile.core.designsystem.component.SkeletonList(loadingDescription = stringResource(UiR.string.ui_loading), modifier = Modifier.padding(top = 80.dp))
            is com.speedrunmobile.core.ui.LoadState.Error -> com.speedrunmobile.core.designsystem.component.ErrorState(
                stringResource(UiR.string.ui_error_title), s.error.message(), stringResource(UiR.string.ui_retry), viewModel::refresh, Modifier.padding(top = 80.dp),
            )
            is com.speedrunmobile.core.ui.LoadState.Content -> RunContent(s.data, s.freshness, navigator, viewModel::refresh, listState)
        }
        OverlayTopBar(detail?.game?.name ?: stringResource(R.string.run_title), scrolled, navigator::back) {
            FavoriteIconButton(isFavorite, viewModel::toggleFavorite)
            detail?.let { d -> IconButton(onClick = { shareCard = d.toShareCard() }) { Icon(Icons.Rounded.Share, stringResource(UiR.string.share_action)) } }
            detail?.run?.weblink?.let { link ->
                IconButton(onClick = { navigator.openExternal(link) }) { Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.run_open_original)) }
            }
        }
    } }
    shareCard?.let { ShareCardDialog(it, onDismiss = { shareCard = null }) }
}

/** Official run → share card (status and data exactly as returned by the API). */
private fun RunDetail.toShareCard(): ShareCard.OfficialRun {
    val showMs = gameRuleset?.showMilliseconds ?: false
    return ShareCard.OfficialRun(
        gameName = game?.name ?: run.gameId,
        categoryName = listOfNotNull(category?.name, level?.name).joinToString(" · "),
        time = TimeFormat.formatMillis(run.times.primaryMillis, showMs || run.times.primaryMillis % 1000 != 0L),
        runners = players.joinToString(", ") { p -> when (p) { is Player.Registered -> p.user.name; is Player.Guest -> p.name } },
        verified = run.status.type == RunStatusType.VERIFIED,
        date = run.date,
        platform = platform?.name,
        weblink = run.weblink,
    )
}

@Composable
private fun RunContent(d: RunDetail, freshness: com.speedrunmobile.core.ui.Freshness?, navigator: AppNavigator, onRefresh: () -> Unit, listState: androidx.compose.foundation.lazy.LazyListState) {
    val run = d.run
    val showMs = d.gameRuleset?.showMilliseconds ?: false
    val yes = stringResource(R.string.run_yes)
    val no = stringResource(R.string.run_no)
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            HeroBackdrop(d.game?.coverUrl, d.game?.name ?: run.gameId, height = 330.dp) {
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RemoteImage(d.game?.coverUrl, d.game?.name, Modifier.size(width = 54.dp, height = 72.dp), shape = MaterialTheme.shapes.medium, placeholderSeed = d.game?.name ?: run.gameId)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f).clickable(role = Role.Button) { d.game?.let { navigator.navigate(LeaderboardRoute(it.id, run.categoryId, run.levelId)) } }) {
                            Overline(d.game?.name ?: run.gameId)
                            Text(listOfNotNull(d.category?.name, d.level?.name).joinToString(" · "), style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    FitText(
                        TimeFormat.formatMillis(run.times.primaryMillis, showMs || run.times.primaryMillis % 1000 != 0L),
                        style = TimerTextStyles.Main.copy(fontSize = TimerTextStyles.Main.fontSize * 0.85f, brush = Brand.primaryGradient),
                        minFontSize = 24.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Pill(run.status.type.label(), run.status.type.color())
                        d.gameRuleset?.defaultTime?.let { Pill(it.label(), MaterialTheme.colorScheme.secondary) }
                        run.date?.let { Pill(it, MaterialTheme.colorScheme.primary) }
                    }
                }
            }
        }
        item { FreshnessBanner(freshness, onRefresh) }
        val method = d.gameRuleset?.defaultTime
        val otherTimes = TimingMethod.entries.mapNotNull { m -> run.times.forMethod(m)?.takeIf { m != method }?.let { m to it } }
        if (otherTimes.isNotEmpty()) {
            item {
                SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    otherTimes.forEach { (m, t) -> InfoRow(m.label(), TimeFormat.formatMillis(t, true)) }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.run_players)) }
        d.players.forEach { p ->
            item(key = "p" + p.name) {
                SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), contentPadding = PaddingValues(0.dp)) {
                    when (p) {
                        is Player.Registered -> UserListItem(p.user, onClick = { navigator.navigate(UserRoute(p.user.id)) })
                        is Player.Guest -> Text("${p.name} (${stringResource(UiR.string.ui_guest)})", modifier = Modifier.padding(16.dp))
                    }
                }
            }
        }
        item {
            SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                InfoRow(stringResource(R.string.run_date), run.date ?: "—")
                run.submitted?.let { InfoRow(stringResource(R.string.run_submitted), it.replace('T', ' ').removeSuffix("Z")) }
                InfoRow(stringResource(R.string.run_platform), d.platform?.name ?: run.platformId ?: "—")
                InfoRow(stringResource(R.string.run_region), d.region?.name ?: run.regionId ?: "—")
                InfoRow(stringResource(R.string.run_emulator), if (run.emulated) yes else no)
                d.game?.let { g -> InfoRow(stringResource(R.string.run_game), g.name + " ›", onClick = { navigator.navigate(GameDetailRoute(g.id)) }) }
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
                RunVideoLinks(
                    run.videoLinks, onOpenExternal = navigator::openExternal, externalLabel = { stringResource(R.string.run_watch) },
                    onPractice = { navigator.navigate(TimerRoute(videoUrl = it)) },
                )
                run.videoText?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                run.splitsUrl?.let { url ->
                    TextButton(onClick = { navigator.openExternal(url) }) { Icon(Icons.Rounded.Timeline, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.run_splits)) }
                }
            }
        }
        run.comment?.let { c ->
            item { SectionHeader(stringResource(R.string.run_comment)) }
            item {
                SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Text("“$c”", style = MaterialTheme.typography.bodyLarge) }
            }
        }
        item {
            Column(Modifier.padding(16.dp)) {
                OutlinedButton(onClick = { navigator.openExternal(run.weblink) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.run_open_original)) }
                Text(stringResource(R.string.run_follow_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}
