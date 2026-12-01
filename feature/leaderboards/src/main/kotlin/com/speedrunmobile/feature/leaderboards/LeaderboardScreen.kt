package com.speedrunmobile.feature.leaderboards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.speedrunmobile.core.designsystem.component.ErrorState
import com.speedrunmobile.core.designsystem.component.HeroBackdrop
import com.speedrunmobile.core.designsystem.component.Overline
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.Podium
import com.speedrunmobile.core.designsystem.component.PodiumEntry
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.SkeletonList
import com.speedrunmobile.core.ui.OverlayTopBar
import com.speedrunmobile.core.ui.message
import com.speedrunmobile.core.ui.scrolledPastHero
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.InfoRow
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.domain.stats.RunnerComparison
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.LeaderboardQuery
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.RunRoute
import com.speedrunmobile.core.ui.BackButton
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.LeaderboardRow
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.LoadStateContent
import com.speedrunmobile.core.ui.formattedTime
import com.speedrunmobile.core.ui.label
import com.speedrunmobile.core.ui.playerNames
import com.speedrunmobile.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(navigator: AppNavigator, viewModel: LeaderboardViewModel = hiltViewModel()) {
    val header by viewModel.header.collectAsStateWithLifecycle()
    val board by viewModel.board.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val compareMode by viewModel.compareMode.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val comparison by viewModel.comparison.collectAsStateWithLifecycle()
    val favorite by viewModel.favorite.collectAsStateWithLifecycle()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    val h = (header as? LoadState.Content)?.data
    val listState = rememberLazyListState()
    val scrolled by listState.scrolledPastHero()
    val guest = stringResource(UiR.string.ui_guest)

    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { LeaderboardHero(h, (board as? LoadState.Content)?.data) }
            h?.variables?.filter { it.isSubcategory }?.forEach { v ->
                item(key = "sub" + v.id) {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(v.values, key = { it.id }) { value ->
                            FilterChip(
                                selected = query.variableValues[v.id] == value.id,
                                onClick = { viewModel.selectVariableValue(v.id, value.id) },
                                label = { Text(value.label) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            )
                        }
                    }
                }
            }
            if (compareMode) {
                item {
                    Text(
                        stringResource(R.string.lb_compare_hint) + " (${selected.size}/2)",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }
            when (val state = board) {
                LoadState.Loading -> item { SkeletonList(rows = 6, loadingDescription = stringResource(UiR.string.ui_loading)) }
                is LoadState.Error -> item {
                    ErrorState(stringResource(UiR.string.ui_error_title), state.error.message(), stringResource(UiR.string.ui_retry), viewModel::refresh)
                }
                is LoadState.Content -> {
                    val lb = state.data
                    val showMs = h?.game?.ruleset?.showMilliseconds ?: false
                    item { FreshnessBanner(state.freshness, viewModel::refresh) }
                    if (lb.entries.isEmpty()) item { EmptyState(stringResource(UiR.string.ui_no_results), stringResource(R.string.lb_empty_board)) }
                    val podium = sort == LeaderboardSort.PLACE && !compareMode && lb.entries.size >= 3 && lb.entries.take(3).map { it.place } == listOf(1, 2, 3)
                    if (podium) {
                        item {
                            Podium(
                                lb.entries.take(3).map { e ->
                                    PodiumEntry(
                                        e.place, e.run.playerNames(lb.players, guestLabel = guest), e.run.formattedTime(lb.timing, showMs),
                                        avatarFor(e.run, lb), onClick = { navigator.navigate(RunRoute(e.run.id)) },
                                    )
                                },
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                            )
                        }
                    }
                    val rest = if (podium) lb.entries.drop(3) else lb.entries
                    if (rest.isNotEmpty()) {
                        item {
                            Text(
                                pluralStringResource(R.plurals.lb_runs_count, lb.entries.size, lb.entries.size), style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
                            )
                        }
                    }
                    items(rest, key = { it.run.id }) { e ->
                        val isSelected = e.run.id in selected
                        Column(
                            Modifier.padding(horizontal = 12.dp, vertical = 2.dp).clip(MaterialTheme.shapes.medium)
                                .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            LeaderboardRow(
                                place = e.place, run = e.run, playerNames = e.run.playerNames(lb.players, guestLabel = guest),
                                timing = lb.timing, showMillis = showMs,
                                subtitle = subtitle(e.run.date, e.run.platformId?.let { lb.platforms[it]?.name }, e.run.regionId?.let { lb.regions[it]?.name }, e.run.emulated),
                                onClick = { if (compareMode) viewModel.toggleSelected(e) else navigator.navigate(RunRoute(e.run.id)) },
                                selected = isSelected, avatarUrl = avatarFor(e.run, lb), showAvatar = true,
                            )
                        }
                    }
                    item {
                        TextButton(onClick = { navigator.openExternal(lb.weblink) }, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(UiR.string.ui_open_in_browser))
                        }
                    }
                }
            }
        }
        OverlayTopBar(
            title = listOfNotNull(h?.categoryName, h?.levelName).joinToString(" · "),
            scrolled = scrolled,
            onBack = navigator::back,
        ) {
            IconButton(onClick = viewModel::toggleFollow) {
                Icon(if (favorite != null) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications, stringResource(R.string.lb_follow), tint = if (favorite != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = viewModel::toggleCompareMode) {
                Icon(Icons.AutoMirrored.Rounded.CompareArrows, stringResource(R.string.lb_compare), tint = if (compareMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
            Box {
                IconButton(onClick = { sortMenu = true }) { Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(R.string.lb_sort)) }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    listOf(LeaderboardSort.PLACE to R.string.lb_sort_place, LeaderboardSort.DATE to R.string.lb_sort_date, LeaderboardSort.PLAYER to R.string.lb_sort_player).forEach { (s, l) ->
                        DropdownMenuItem(text = { Text(stringResource(l) + if (s == sort) "  ✓" else "") }, onClick = { viewModel.setSort(s); sortMenu = false })
                    }
                }
            }
            IconButton(onClick = { showFilters = true }) { Icon(Icons.Rounded.FilterList, stringResource(R.string.lb_filters)) }
        }
    } }

    comparison?.let { cmp ->
        ModalBottomSheet(onDismissRequest = viewModel::clearSelection) {
            val lb = (board as? LoadState.Content)?.data
            if (lb != null) ComparisonSheet(cmp, lb, h?.game?.ruleset?.showMilliseconds ?: false)
        }
    }

    if (showFilters && h != null) {
        val lb = (board as? LoadState.Content)?.data
        ModalBottomSheet(onDismissRequest = { showFilters = false }) {
            FiltersSheet(query = query, header = h, board = lb, onApply = { viewModel.applyFilters(it); showFilters = false })
        }
    }
}

private fun avatarFor(run: com.speedrunmobile.core.model.Run, lb: Leaderboard): String? =
    (run.players.firstOrNull() as? com.speedrunmobile.core.model.PlayerRef.UserRef)?.let { ref ->
        (lb.players[ref.id] as? com.speedrunmobile.core.model.Player.Registered)?.user?.let { it.iconUrl ?: it.imageUrl }
    }

@Composable
private fun LeaderboardHero(h: LeaderboardHeader?, lb: Leaderboard?) {
    val seed = h?.game?.name ?: "?"
    HeroBackdrop(h?.game?.coverUrl, seed, height = 250.dp) {
        Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            RemoteImage(
                h?.game?.coverUrl, contentDescription = h?.game?.name, placeholderSeed = seed,
                modifier = Modifier.size(width = 78.dp, height = 104.dp).border(1.dp, Color.White.copy(alpha = 0.2f), MaterialTheme.shapes.medium),
                shape = MaterialTheme.shapes.medium,
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Overline(h?.game?.name.orEmpty())
                Text(h?.categoryName.orEmpty(), style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                h?.levelName?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    lb?.let { Pill(it.timing.label(), MaterialTheme.colorScheme.secondary) }
                    lb?.let { Pill(pluralStringResource(R.plurals.lb_runs_count, it.entries.size, it.entries.size), MaterialTheme.colorScheme.primary) }
                }
            }
        }
    }
}

@Composable
private fun Box(content: @Composable () -> Unit) = androidx.compose.foundation.layout.Box { content() }

@Composable
private fun subtitle(date: String?, platform: String?, region: String?, emulated: Boolean): String {
    val emu = if (emulated) stringResource(R.string.lb_emulated) else null
    return listOfNotNull(date, platform, region, emu).joinToString(" · ")
}

@Composable
private fun ComparisonSheet(cmp: RunnerComparison, lb: Leaderboard, showMs: Boolean) {
    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
        Text(stringResource(R.string.lb_compare_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(cmp.b, cmp.a).forEach { e ->
                SrCard(Modifier.weight(1f)) {
                    Text("#${e.place}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(e.run.playerNames(lb.players), style = MaterialTheme.typography.titleSmall, maxLines = 2)
                    Text(e.run.formattedTime(lb.timing, showMs), style = TimerTextStyles.Segment)
                    e.run.date?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
                    e.run.platformId?.let { lb.platforms[it]?.name }?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SrCard(Modifier.fillMaxWidth()) {
            cmp.diffMillis?.let {
                InfoRow(stringResource(R.string.lb_compare_diff), "+" + TimeFormat.formatMillis(it, showMs || it % 1000 != 0L))
            }
            InfoRow(stringResource(R.string.lb_compare_places), cmp.placeDiff.toString())
            cmp.percentSlower?.let { InfoRow(stringResource(R.string.lb_compare_percent), "%.2f %%".format(it)) }
            // Per timing method, when both runs provide it.
            TimingMethod.entries.forEach { m ->
                val ta = cmp.a.run.times.forMethod(m)
                val tb = cmp.b.run.times.forMethod(m)
                if (ta != null && tb != null && m != lb.timing) {
                    InfoRow(m.label(), "+" + TimeFormat.formatMillis(ta - tb, true))
                }
            }
        }
        Text(stringResource(UiR.string.ui_official_data), style = MaterialTheme.typography.labelSmall, color = SpeedrunTheme.colors.verified, modifier = Modifier.padding(top = 8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FiltersSheet(query: LeaderboardQuery, header: LeaderboardHeader, board: Leaderboard?, onApply: (LeaderboardQuery) -> Unit) {
    var q by remember { mutableStateOf(query) }
    var date by remember { mutableStateOf(query.date.orEmpty()) }
    val dateValid = date.isEmpty() || Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(date)
    Column(
        Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp).heightIn(max = 640.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.lb_filters), style = MaterialTheme.typography.titleLarge)
        // Non-subcategory variables
        header.variables.filter { !it.isSubcategory }.forEach { v ->
            Text(v.name, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(selected = q.variableValues[v.id] == null, onClick = { q = q.copy(variableValues = q.variableValues - v.id) }, label = { Text(stringResource(R.string.lb_any)) }) }
                items(v.values, key = { it.id }) { value ->
                    FilterChip(selected = q.variableValues[v.id] == value.id, onClick = { q = q.copy(variableValues = q.variableValues + (v.id to value.id)) }, label = { Text(value.label) })
                }
            }
        }
        val platforms = header.game.platforms.ifEmpty { board?.platforms?.values?.map { com.speedrunmobile.core.model.NamedRef(it.id, it.name) }.orEmpty() }
        if (platforms.isNotEmpty()) {
            Text(stringResource(R.string.lb_platform), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(selected = q.platformId == null, onClick = { q = q.copy(platformId = null) }, label = { Text(stringResource(R.string.lb_any)) }) }
                items(platforms, key = { it.id }) { p -> FilterChip(selected = q.platformId == p.id, onClick = { q = q.copy(platformId = p.id) }, label = { Text(p.name) }) }
            }
        }
        if (header.game.regions.isNotEmpty()) {
            Text(stringResource(R.string.lb_region), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(selected = q.regionId == null, onClick = { q = q.copy(regionId = null) }, label = { Text(stringResource(R.string.lb_any)) }) }
                items(header.game.regions, key = { it.id }) { r -> FilterChip(selected = q.regionId == r.id, onClick = { q = q.copy(regionId = r.id) }, label = { Text(r.name) }) }
            }
        }
        Text(stringResource(R.string.lb_emulators), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = q.emulators == null, onClick = { q = q.copy(emulators = null) }, label = { Text(stringResource(R.string.lb_emu_any)) })
            FilterChip(selected = q.emulators == true, onClick = { q = q.copy(emulators = true) }, label = { Text(stringResource(R.string.lb_emu_only)) })
            FilterChip(selected = q.emulators == false, onClick = { q = q.copy(emulators = false) }, label = { Text(stringResource(R.string.lb_emu_none)) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.lb_video_only), Modifier.weight(1f))
            Switch(checked = q.videoOnly, onCheckedChange = { q = q.copy(videoOnly = it) })
        }
        val methods = header.game.ruleset.runTimes.ifEmpty { listOf(header.game.ruleset.defaultTime) }
        if (methods.size > 1) {
            Text(stringResource(R.string.lb_timing), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                methods.forEach { m -> FilterChip(selected = (q.timing ?: header.game.ruleset.defaultTime) == m, onClick = { q = q.copy(timing = m) }, label = { Text(m.label()) }) }
            }
        }
        OutlinedTextField(
            value = date, onValueChange = { date = it.take(10) }, label = { Text(stringResource(R.string.lb_date)) },
            isError = !dateValid, supportingText = { if (!dateValid) Text(stringResource(R.string.lb_date_invalid)) },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onApply(LeaderboardQuery(query.gameId, query.categoryId, query.levelId, variableValues = query.variableValues.filterKeys { k -> header.variables.any { it.id == k && it.isSubcategory } })) },
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.lb_reset)) }
            Button(onClick = { onApply(q.copy(date = date.ifBlank { null })) }, enabled = dateValid, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.lb_apply)) }
        }
        Spacer(Modifier.width(1.dp))
    }
}
