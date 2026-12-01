package com.speedrunmobile.feature.competitions

import com.speedrunmobile.core.designsystem.component.FitText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.PlaceBadge
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.domain.stats.ChallengeEvaluator
import com.speedrunmobile.core.model.Challenge
import com.speedrunmobile.core.model.RaceMode
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.CompetitionsRoute
import com.speedrunmobile.core.navigation.MultiTimerRoute
import com.speedrunmobile.core.navigation.RaceResultRoute
import com.speedrunmobile.core.ui.BackButton
import java.text.DateFormat
import java.util.Date
import com.speedrunmobile.core.ui.R as UiR

private fun date(millis: Long) = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
private fun t(n: Long?) = n?.let { TimeFormat.formatTimer(it, 2) } ?: "—"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompetitionsScreen(navigator: AppNavigator, viewModel: CompetitionsViewModel = hiltViewModel()) {
    val challenges by viewModel.challengeList.collectAsStateWithLifecycle()
    val races by viewModel.raceList.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var recording by remember { mutableStateOf<Challenge?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.comp_title), maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { BackButton(navigator::back) }) },
        floatingActionButton = {
            if (tab == 0) ExtendedFloatingActionButton(onClick = { creating = true }, icon = { Icon(Icons.Rounded.Add, null) }, text = { Text(stringResource(R.string.comp_new_challenge)) })
            else ExtendedFloatingActionButton(onClick = { navigator.navigate(MultiTimerRoute) }, icon = { Icon(Icons.Rounded.Groups, null) }, text = { Text(stringResource(R.string.comp_new_race)) })
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SecondaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { FitText(stringResource(R.string.comp_tab_challenges)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { FitText(stringResource(R.string.comp_tab_races)) })
            }
            Text(stringResource(R.string.comp_disclaimer), style = MaterialTheme.typography.labelSmall, color = SpeedrunTheme.colors.local, modifier = Modifier.padding(16.dp, 8.dp))
            LazyColumn(contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tab == 0) {
                    if (challenges.isEmpty()) item { EmptyState(stringResource(R.string.comp_tab_challenges), stringResource(R.string.comp_empty_challenges), icon = Icons.Rounded.EmojiEvents) }
                    items(challenges, key = { it.id }) { c -> ChallengeCard(c, viewModel.now(), onRecord = { recording = c }, onDelete = { viewModel.deleteChallenge(c.id) }) }
                } else {
                    if (races.isEmpty()) item { EmptyState(stringResource(R.string.comp_tab_races), stringResource(R.string.comp_empty_races), icon = Icons.Rounded.Groups) }
                    items(races, key = { it.id }) { r ->
                        SrCard(Modifier.fillMaxWidth(), onClick = { navigator.navigate(RaceResultRoute(r.id)) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        date(r.startedAtMillis) + " · " + stringResource(if (r.mode == RaceMode.COMPETITIVE) R.string.comp_race_mode_competitive else R.string.comp_race_mode_coop),
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    val winner = r.participants.filter { it.place == 1 }.joinToString { it.name }
                                    if (winner.isNotEmpty()) Text("🏆 $winner", style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = { viewModel.deleteRace(r.id) }) { Icon(Icons.Rounded.Delete, stringResource(R.string.comp_delete)) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating) CreateChallengeDialog(viewModel, onDismiss = { creating = false })
    recording?.let { c ->
        var text by remember { mutableStateOf("") }
        var error by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { recording = null },
            title = { Text(stringResource(R.string.comp_record_result)) },
            text = {
                OutlinedTextField(text, { text = it.take(16); error = false }, label = { Text(stringResource(R.string.comp_result_time)) }, isError = error,
                    supportingText = { if (error) Text(stringResource(R.string.comp_invalid_time)) }, singleLine = true)
            },
            confirmButton = { TextButton(onClick = { if (viewModel.recordResult(c, text)) recording = null else error = true }) { Text(stringResource(UiR.string.ui_save)) } },
            dismissButton = { TextButton(onClick = { recording = null }) { Text(stringResource(UiR.string.ui_cancel)) } },
        )
    }
}

@Composable
private fun ChallengeCard(c: Challenge, now: Long, onRecord: () -> Unit, onDelete: () -> Unit) {
    val colors = SpeedrunTheme.colors
    SrCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(c.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(listOf(c.gameName, c.categoryName).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, stringResource(R.string.comp_delete)) }
        }
        // Wraps to two lines on narrow screens / large fonts instead of breaking inside a time.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.comp_target_label, t(c.targetNanos)), style = TimerTextStyles.Row, maxLines = 1)
            Text(stringResource(R.string.comp_best, t(c.bestAttemptNanos)), style = TimerTextStyles.Row, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { ChallengeEvaluator.progress(c) },
            modifier = Modifier.fillMaxWidth(),
            color = if (c.completedAtMillis != null) colors.gold else MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            when {
                c.completedAtMillis != null -> Pill(stringResource(R.string.comp_completed, date(c.completedAtMillis!!)), colors.gold)
                ChallengeEvaluator.isExpired(c, now) -> Pill(stringResource(R.string.comp_expired), colors.behind)
                c.deadlineMillis != null -> Text(stringResource(R.string.comp_deadline, date(c.deadlineMillis!!)), style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.weight(1f))
            if (c.splitSetId == null && c.completedAtMillis == null) TextButton(onClick = onRecord) { Text(stringResource(R.string.comp_record_result)) }
        }
    }
}

@Composable
private fun CreateChallengeDialog(viewModel: CompetitionsViewModel, onDismiss: () -> Unit) {
    val sets by viewModel.splitSets.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var game by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("") }
    var setId by remember { mutableStateOf<Long?>(null) }
    var menu by remember { mutableStateOf(false) }
    var invalid by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.comp_new_challenge)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(title, { title = it.take(80) }, label = { Text(stringResource(R.string.comp_challenge_title)) }, singleLine = true, isError = invalid && title.isBlank())
                OutlinedTextField(
                    target, { target = it.take(16) }, label = { Text(stringResource(R.string.comp_target)) }, placeholder = { Text("1:23:45.6") }, singleLine = true,
                    isError = invalid && TimeFormat.parseToNanos(target) == null,
                )
                Text(stringResource(R.string.comp_link_splits), style = MaterialTheme.typography.labelMedium)
                androidx.compose.foundation.layout.Box {
                    OutlinedButton(onClick = { menu = true }) { Text(sets.firstOrNull { it.id == setId }?.name ?: stringResource(R.string.comp_no_link), maxLines = 1) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.comp_no_link)) }, onClick = { setId = null; menu = false })
                        sets.forEach { s -> DropdownMenuItem(text = { Text(s.name) }, onClick = { setId = s.id; menu = false }) }
                    }
                }
                if (setId == null) {
                    OutlinedTextField(game, { game = it.take(120) }, label = { Text(stringResource(R.string.comp_game)) }, singleLine = true)
                    OutlinedTextField(category, { category = it.take(120) }, label = { Text(stringResource(R.string.comp_category)) }, singleLine = true)
                }
                OutlinedTextField(days, { v -> days = v.filter { it.isDigit() }.take(4) }, label = { Text(stringResource(R.string.comp_deadline_days)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (viewModel.createChallenge(title, target, setId, game, category, days.toIntOrNull())) onDismiss() else invalid = true
            }) { Text(stringResource(R.string.comp_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.ui_cancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RaceResultScreen(navigator: AppNavigator, viewModel: RaceResultViewModel = hiltViewModel()) {
    val race by viewModel.race.collectAsStateWithLifecycle()
    val r = race
    Scaffold(topBar = { TopAppBar(title = { Text(r?.name ?: stringResource(R.string.comp_race_results), maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { BackButton(navigator::back) }) }) { padding ->
        if (r == null) return@Scaffold
        val winnerTime = r.participants.filter { it.place == 1 }.mapNotNull { it.finalNanos }.minOrNull()
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(date(r.startedAtMillis) + " · " + stringResource(if (r.mode == RaceMode.COMPETITIVE) R.string.comp_race_mode_competitive else R.string.comp_race_mode_coop), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.comp_disclaimer), style = MaterialTheme.typography.labelSmall, color = SpeedrunTheme.colors.local)
            }
            items(r.participants.sortedWith(compareBy({ it.place ?: Int.MAX_VALUE }, { it.slot })), key = { it.slot }) { p ->
                SrCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlaceBadge(p.place ?: 0)
                        Spacer(Modifier.width(12.dp))
                        Text(p.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Column(horizontalAlignment = Alignment.End) {
                            Text(if (p.forfeited) stringResource(R.string.comp_forfeited) else t(p.finalNanos), style = TimerTextStyles.Segment)
                            if (r.mode == RaceMode.COMPETITIVE && p.finalNanos != null && winnerTime != null && p.finalNanos != winnerTime) {
                                Text(stringResource(R.string.comp_vs_winner) + " " + TimeFormat.formatDelta(p.finalNanos!! - winnerTime, 2), style = TimerTextStyles.Row, color = SpeedrunTheme.colors.behind)
                            }
                        }
                    }
                    if (p.splitNanos.size > 1) {
                        Text(stringResource(R.string.comp_splits), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                        p.splitNanos.forEachIndexed { i, s ->
                            Row {
                                Text(r.segmentNames.getOrNull(i) ?: "#${i + 1}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text(t(s), style = TimerTextStyles.Row)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun NavGraphBuilder.competitionsGraph(navigator: AppNavigator) {
    composable<CompetitionsRoute> { CompetitionsScreen(navigator) }
    composable<RaceResultRoute> { RaceResultScreen(navigator) }
}
