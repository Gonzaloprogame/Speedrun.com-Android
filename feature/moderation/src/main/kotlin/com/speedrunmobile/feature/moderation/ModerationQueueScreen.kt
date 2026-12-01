package com.speedrunmobile.feature.moderation

import com.speedrunmobile.core.designsystem.component.FitText
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.speedrunmobile.core.domain.repository.GameModerator
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.ui.LoadState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.ErrorState
import com.speedrunmobile.core.designsystem.component.Overline
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.SkeletonList
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.component.brandGlow
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.domain.repository.ModeratedGame
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.ReviewRunRoute
import com.speedrunmobile.core.navigation.SettingsRoute
import com.speedrunmobile.core.ui.BackButton
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.LoadMoreFooter
import com.speedrunmobile.core.ui.OnReachedEnd
import com.speedrunmobile.core.ui.formattedTime
import com.speedrunmobile.core.ui.message
import com.speedrunmobile.core.ui.playerNames
import com.speedrunmobile.core.ui.relativeTime
import java.time.Instant
import com.speedrunmobile.core.ui.R as UiR

@Composable
fun ModerationQueueScreen(navigator: AppNavigator, viewModel: ModerationQueueViewModel = hiltViewModel()) {
    val gate by viewModel.gate.collectAsStateWithLifecycle()
    val selected by viewModel.selectedGame.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val category by viewModel.category.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val moderators by viewModel.moderators.collectAsStateWithLifecycle()
    val assignment by viewModel.assignment.collectAsStateWithLifecycle()
    val counts by viewModel.assignedCounts.collectAsStateWithLifecycle()
    val modFilter by viewModel.moderatorFilter.collectAsStateWithLifecycle()
    val myId by viewModel.myId.collectAsStateWithLifecycle()
    val reviewed by viewModel.reviewed.collectAsStateWithLifecycle()
    val modById = moderators.associateBy { it.user.id }
    val listState = rememberLazyListState()
    listState.OnReachedEnd { viewModel.loadMore() }
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                Box(Modifier.fillMaxWidth().brandGlow(primary = Brand.Teal, intensity = 0.28f)) {
                    Column(Modifier.statusBarsPadding().padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BackButton(navigator::back)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = viewModel::refresh) { Icon(Icons.Rounded.Refresh, stringResource(UiR.string.ui_refresh)) }
                        }
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Overline(stringResource(R.string.mod_overline))
                            Text(stringResource(R.string.mod_title), style = MaterialTheme.typography.headlineLarge)
                        }
                    }
                }
            }
            when (val g = gate) {
                ModerationGate.Loading -> item { SkeletonList(rows = 5, loadingDescription = stringResource(UiR.string.ui_loading)) }
                ModerationGate.NeedsKey -> item {
                    EmptyState(
                        stringResource(R.string.mod_need_key_title), stringResource(R.string.mod_need_key_msg), icon = Icons.Rounded.Key,
                        actionLabel = stringResource(R.string.mod_open_settings), onAction = { navigator.navigate(SettingsRoute) },
                    )
                }
                ModerationGate.NoGames -> item { EmptyState(stringResource(R.string.mod_no_games_title), stringResource(R.string.mod_no_games_msg), icon = Icons.Rounded.Shield) }
                is ModerationGate.Error -> item {
                    ErrorState(stringResource(UiR.string.ui_error_title), g.error.message(), stringResource(UiR.string.ui_retry), viewModel::refresh)
                }
                is ModerationGate.Ready -> {
                    item {
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(g.games, key = { it.game.id }) { mg -> GameChip(mg, mg.game.id == selected) { viewModel.selectGame(mg.game.id) } }
                        }
                    }
                    item {
                        SecondaryTabRow(selectedTabIndex = tab.ordinal, containerColor = Color.Transparent, modifier = Modifier.padding(top = 8.dp)) {
                            Tab(selected = tab == ModerationTab.PENDING, onClick = { viewModel.selectTab(ModerationTab.PENDING) }, text = { FitText(stringResource(R.string.mod_tab_pending)) })
                            Tab(selected = tab == ModerationTab.REVIEWED, onClick = { viewModel.selectTab(ModerationTab.REVIEWED) }, text = { FitText(stringResource(R.string.mod_tab_reviewed)) })
                        }
                    }
                    if (categories.size > 1 && tab == ModerationTab.PENDING) {
                        item {
                            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item { CategoryChip(stringResource(R.string.mod_all_categories), category == null) { viewModel.selectCategory(null) } }
                                items(categories, key = { it.first }) { (id, name) -> CategoryChip(name, category == id) { viewModel.selectCategory(id) } }
                            }
                        }
                    }
                    if (tab == ModerationTab.PENDING) {
                        if (moderators.isNotEmpty()) {
                            item {
                                Overline(stringResource(R.string.mod_team), Modifier.padding(start = 16.dp, top = 6.dp))
                                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item { CategoryChip(stringResource(R.string.mod_everyone), modFilter == null) { viewModel.selectModerator(null) } }
                                    if (myId != null && modById.containsKey(myId)) {
                                        item { CategoryChip(stringResource(R.string.mod_mine, counts[myId] ?: 0), modFilter == FILTER_MINE) { viewModel.selectModerator(FILTER_MINE) } }
                                    }
                                    items(moderators, key = { it.user.id }) { m ->
                                        ModeratorChip(m.user.name, m.user.iconUrl, counts[m.user.id] ?: 0, modFilter == m.user.id) { viewModel.selectModerator(m.user.id) }
                                    }
                                }
                            }
                        }
                        item {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!queue.loadingInitial) Pill(pluralStringResource(R.plurals.mod_pending_count, queue.items.size, queue.items.size) + if (!queue.endReached) "+" else "", Brand.Pink)
                                FreshnessBanner(queue.freshness, onRefresh = viewModel::refresh)
                            }
                        }
                        when {
                            queue.loadingInitial -> item { SkeletonList(rows = 4, loadingDescription = stringResource(UiR.string.ui_loading)) }
                            queue.error != null && queue.items.isEmpty() -> item {
                                ErrorState(stringResource(UiR.string.ui_error_title), queue.error!!.message(), stringResource(UiR.string.ui_retry), viewModel::refresh)
                            }
                            queue.items.isEmpty() && modFilter != null -> item {
                                EmptyState(stringResource(R.string.mod_none_assigned_title), stringResource(R.string.mod_none_assigned_msg), icon = Icons.Rounded.TaskAlt)
                            }
                            queue.items.isEmpty() -> item {
                                EmptyState(stringResource(R.string.mod_queue_empty_title), stringResource(R.string.mod_queue_empty_msg), icon = Icons.Rounded.TaskAlt)
                            }
                            else -> {
                                items(queue.items, key = { it.run.id }) { d ->
                                    val assignee = assignment[d.run.id]?.let { modById[it] }
                                    PendingRunCard(d, assignee?.user?.name, assignee?.user?.iconUrl, assignee != null && assignee.user.id == myId) {
                                        navigator.navigate(ReviewRunRoute(d.run.id))
                                    }
                                }
                                item { LoadMoreFooter(queue.loadingMore, queue.error, queue.endReached, viewModel::loadMore) }
                            }
                        }
                        if (moderators.isNotEmpty()) {
                            item {
                                Text(stringResource(R.string.mod_assignment_note), style = MaterialTheme.typography.bodySmall, color = SpeedrunTheme.colors.local, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
                            }
                        }
                    } else {
                        reviewedItems(reviewed, modById, myId, navigator, onRetry = { viewModel.loadReviewed(true) })
                    }
                    item {
                        Text(
                            stringResource(R.string.mod_scope_note), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameChip(mg: ModeratedGame, selected: Boolean, onClick: () -> Unit) {
    SrCard(
        onClick = onClick,
        contentPadding = PaddingValues(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) Brand.primaryGradient else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RemoteImage(mg.game.coverUrl, null, Modifier.size(width = 34.dp, height = 44.dp), placeholderSeed = mg.game.name, shape = RoundedCornerShape(8.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(mg.game.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(150.dp))
                Text(
                    stringResource(if (mg.role == "super-moderator") R.string.mod_role_super else R.string.mod_role_moderator),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) }, shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary),
    )
}

private fun waitingDays(submitted: String?): Long? = submitted?.let {
    runCatching { (System.currentTimeMillis() - Instant.parse(it).toEpochMilli()) / 86_400_000L }.getOrNull()
}

private fun submittedMillis(submitted: String?): Long? = submitted?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }

@Composable
private fun ModeratorChip(name: String, iconUrl: String?, count: Int, selected: Boolean, onClick: () -> Unit) {
    SrCard(
        onClick = onClick,
        contentPadding = PaddingValues(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) Brand.primaryGradient else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RemoteImage(iconUrl, null, Modifier.size(28.dp), placeholderSeed = name, shape = CircleShape)
            Spacer(Modifier.width(8.dp))
            Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            Text(count.toString(), style = TimerTextStyles.Small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = if (count > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Small avatar + label row ("Assigned to …", "Verified by …"). */
@Composable
private fun PersonTag(text: String, iconUrl: String?, seed: String, highlight: Boolean) {
    Row(
        Modifier.clip(RoundedCornerShape(50))
            .background(if (highlight) Brand.Teal.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(start = 3.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RemoteImage(iconUrl, null, Modifier.size(20.dp), placeholderSeed = seed, shape = CircleShape)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = if (highlight) Brand.Teal else MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun LazyListScope.reviewedItems(
    state: LoadState<List<RunDetail>>?,
    modById: Map<String, GameModerator>,
    myId: String?,
    navigator: AppNavigator,
    onRetry: () -> Unit,
) {
    when (state) {
        null, LoadState.Loading -> item { SkeletonList(rows = 4, loadingDescription = stringResource(UiR.string.ui_loading)) }
        is LoadState.Error -> item { ErrorState(stringResource(UiR.string.ui_error_title), state.error.message(), stringResource(UiR.string.ui_retry), onRetry) }
        is LoadState.Content -> {
            val runs = state.data
            item { FreshnessBanner(state.freshness, onRefresh = onRetry) }
            if (runs.isEmpty()) {
                item { EmptyState(stringResource(R.string.mod_tab_reviewed), stringResource(R.string.mod_reviewed_empty), icon = Icons.Rounded.TaskAlt) }
                return
            }
            val byExaminer = runs.mapNotNull { it.run.status.examinerId }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
            item {
                Overline(stringResource(R.string.mod_reviewed_by_team), Modifier.padding(start = 16.dp, top = 6.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(byExaminer, key = { it.key }) { (id, count) ->
                        val m = modById[id]
                        ModeratorChip(m?.user?.name ?: stringResource(R.string.mod_unknown_moderator), m?.user?.iconUrl, count, selected = false) {}
                    }
                }
            }
            items(runs, key = { "rv" + it.run.id }) { d ->
                val examinerId = d.run.status.examinerId
                val m = examinerId?.let { modById[it] }
                val who = when {
                    examinerId != null && examinerId == myId -> stringResource(R.string.mod_you)
                    m != null -> m.user.name
                    else -> stringResource(R.string.mod_unknown_moderator)
                }
                ReviewedRunCard(d, who, m?.user?.iconUrl, m?.user?.name ?: who, examinerId == myId) { navigator.navigate(ReviewRunRoute(d.run.id)) }
            }
            item {
                Text(stringResource(R.string.mod_reviewed_note), style = MaterialTheme.typography.bodySmall, color = SpeedrunTheme.colors.verified, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

@Composable
private fun ReviewedRunCard(d: RunDetail, reviewer: String, reviewerIcon: String?, reviewerSeed: String, isMe: Boolean, onClick: () -> Unit) {
    val run = d.run
    val verified = run.status.type == RunStatusType.VERIFIED
    SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp), onClick = onClick, contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(run.playerNames(embedded = d.players), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(d.category?.name, d.level?.name).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Text(run.formattedTime(null, d.gameRuleset?.showMilliseconds ?: false), style = TimerTextStyles.Row.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (verified) Icons.Rounded.Verified else Icons.Rounded.Block, null,
                tint = if (verified) SpeedrunTheme.colors.verified else SpeedrunTheme.colors.rejected, modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            PersonTag(stringResource(if (verified) R.string.mod_verified_by else R.string.mod_rejected_by, reviewer), reviewerIcon, reviewerSeed, isMe)
            Spacer(Modifier.weight(1f))
            submittedMillis(run.status.verifyDate ?: run.submitted)?.let {
                Text(relativeTime(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        run.status.reason?.takeIf { !verified && it.isNotBlank() }?.let {
            Spacer(Modifier.height(6.dp))
            Text("“$it”", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PendingRunCard(d: RunDetail, assigneeName: String?, assigneeIcon: String?, assignedToMe: Boolean, onClick: () -> Unit) {
    val run = d.run
    SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp), onClick = onClick, contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RemoteImage(d.players.firstOrNull()?.let { (it as? com.speedrunmobile.core.model.Player.Registered)?.user?.iconUrl }, null, Modifier.size(44.dp), placeholderSeed = run.playerNames(embedded = d.players), shape = CircleShape)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(run.playerNames(embedded = d.players), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(d.category?.name, d.level?.name).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            Text(run.formattedTime(null, d.gameRuleset?.showMilliseconds ?: false), style = TimerTextStyles.Row.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
        }
        if (assigneeName != null) {
            Spacer(Modifier.height(8.dp))
            PersonTag(
                if (assignedToMe) stringResource(R.string.mod_assigned_to_you) else stringResource(R.string.mod_assigned_to, assigneeName),
                assigneeIcon, assigneeName, assignedToMe,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (run.videoLinks.isEmpty()) Pill(stringResource(R.string.mod_no_video), SpeedrunTheme.colors.behind, icon = Icons.Rounded.VideocamOff)
            else Pill("${run.videoLinks.size}", MaterialTheme.colorScheme.secondary, icon = Icons.Rounded.Videocam)
            waitingDays(run.submitted)?.takeIf { it >= 1 }?.let { days ->
                Pill(stringResource(R.string.mod_waiting_days, days.toInt()), if (days >= 14) SpeedrunTheme.colors.behind else SpeedrunTheme.colors.pending)
            }
            Spacer(Modifier.weight(1f))
            submittedMillis(run.submitted)?.let {
                Text(stringResource(R.string.mod_submitted, relativeTime(it)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

