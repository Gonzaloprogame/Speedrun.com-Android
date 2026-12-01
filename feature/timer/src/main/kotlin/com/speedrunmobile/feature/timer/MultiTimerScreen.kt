package com.speedrunmobile.feature.timer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import com.speedrunmobile.core.designsystem.component.FitText
import com.speedrunmobile.core.designsystem.component.GradientButton
import com.speedrunmobile.core.designsystem.theme.Brand
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.designsystem.component.PlaceBadge
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.domain.timer.MultiTimer
import com.speedrunmobile.core.domain.timer.RaceLane
import com.speedrunmobile.core.domain.timer.TimerEngine
import com.speedrunmobile.core.domain.timer.TimerPhase
import com.speedrunmobile.core.model.RaceMode
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.RaceResultRoute
import com.speedrunmobile.core.ui.BackButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiTimerScreen(navigator: AppNavigator, viewModel: MultiTimerViewModel = hiltViewModel()) {
    val lanes by viewModel.lanes.collectAsStateWithLifecycle()
    val setup by viewModel.setup.collectAsStateWithLifecycle()
    val savedId by viewModel.savedRaceId.collectAsStateWithLifecycle()
    LaunchedEffect(savedId) { savedId?.let { navigator.navigate(RaceResultRoute(it)) } }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(if (lanes == null) R.string.race_setup else R.string.race_title), maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { BackButton(navigator::back) }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            val l = lanes
            if (l == null) SetupForm(viewModel, setup) else RaceView(viewModel, l, setup.mode)
        }
    }
}

@Composable
private fun SetupForm(viewModel: MultiTimerViewModel, setup: RaceSetup) {
    val sets by viewModel.splitSets.collectAsStateWithLifecycle()
    var setMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(setup.name, viewModel::setName, label = { Text(stringResource(R.string.race_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text(stringResource(R.string.race_players), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (2..4).forEach { n -> FilterChip(selected = setup.playerNames.size == n, onClick = { viewModel.setPlayers(n) }, label = { Text("$n") }) }
        }
        setup.playerNames.forEachIndexed { i, name ->
            OutlinedTextField(name, { viewModel.setPlayerName(i, it) }, label = { Text(stringResource(R.string.race_player_name, i + 1)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        Text(stringResource(R.string.race_mode), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = setup.mode == RaceMode.COMPETITIVE, onClick = { viewModel.setMode(RaceMode.COMPETITIVE) }, label = { Text(stringResource(R.string.race_competitive)) })
            FilterChip(selected = setup.mode == RaceMode.COOPERATIVE, onClick = { viewModel.setMode(RaceMode.COOPERATIVE) }, label = { Text(stringResource(R.string.race_cooperative)) })
        }
        Text(stringResource(R.string.race_segments), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = { viewModel.setSegmentCount(setup.segmentCount - 1) }) { Icon(Icons.Rounded.Remove, stringResource(R.string.race_fewer_segments)) }
            Text("${setup.segmentCount}", style = TimerTextStyles.Segment, modifier = Modifier.widthIn(min = 32.dp), textAlign = TextAlign.Center)
            FilledTonalIconButton(onClick = { viewModel.setSegmentCount(setup.segmentCount + 1) }) { Icon(Icons.Rounded.Add, stringResource(R.string.race_more_segments)) }
        }
        if (sets.isNotEmpty()) {
            androidx.compose.foundation.layout.Box {
                OutlinedButton(onClick = { setMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Rounded.ViewList, null); Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.race_use_splits), maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
                DropdownMenu(expanded = setMenu, onDismissRequest = { setMenu = false }) {
                    sets.forEach { s -> DropdownMenuItem(text = { Text(s.name) }, onClick = { setMenu = false; viewModel.useSplitSet(s.id) }) }
                }
            }
        }
        if (setup.segmentNames.isNotEmpty()) Text(setup.segmentNames.joinToString(" → "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        GradientButton(
            stringResource(R.string.race_start), { viewModel.start { i -> context.getString(R.string.race_player_name, i) } },
            Modifier.fillMaxWidth(), icon = Icons.Rounded.Flag, height = 64.dp, textStyle = MaterialTheme.typography.titleLarge,
            brush = Brush.linearGradient(listOf(Brand.Orange, Brand.Pink)),
        )
        Text(stringResource(R.string.race_local_note), style = MaterialTheme.typography.labelSmall, color = SpeedrunTheme.colors.local)
    }
}

@Composable
private fun RaceView(viewModel: MultiTimerViewModel, lanes: List<RaceLane>, mode: RaceMode) {
    var now by remember { mutableLongStateOf(viewModel.now()) }
    val running = lanes.any { it.state.phase == TimerPhase.RUNNING }
    LaunchedEffect(running) {
        while (running) { withFrameNanos { }; now = viewModel.now() }
        now = viewModel.now()
    }
    val over = MultiTimer.isOver(lanes)
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = viewModel::togglePauseAll, enabled = !over) {
                Text(stringResource(if (lanes.any { it.state.phase == TimerPhase.PAUSED }) R.string.race_resume_all else R.string.race_pause_all))
            }
            OutlinedButton(onClick = viewModel::backToSetup) { Text(stringResource(R.string.race_reset_all)) }
        }
        if (over) {
            val defaultRaceName = stringResource(R.string.race_title)
            Results(lanes, mode, onSave = { viewModel.saveResults(defaultRaceName) }, onNew = viewModel::backToSetup)
        } else {
            val rows = if (wide || lanes.size > 2) lanes.chunked(2) else lanes.map { listOf(it) }
            Column(Modifier.weight(1f).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { row ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { lane -> LaneCard(lane, now, Modifier.weight(1f), viewModel) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LaneCard(lane: RaceLane, now: Long, modifier: Modifier, viewModel: MultiTimerViewModel) {
    val done = lane.state.phase == TimerPhase.FINISHED
    val c = SpeedrunTheme.colors
    Surface(
        modifier = modifier.fillMaxSize().clickable(enabled = !done && !lane.forfeited && lane.state.phase == TimerPhase.RUNNING, role = Role.Button) { viewModel.split(lane.slot) },
        shape = MaterialTheme.shapes.large,
        color = when {
            lane.forfeited -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
            done -> c.ahead.copy(alpha = 0.15f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(lane.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // A forfeited lane stops showing a running clock: it shows DNF, like the results.
            FitText(
                if (lane.forfeited) stringResource(R.string.race_dnf) else TimeFormat.formatTimer(TimerEngine.currentTime(lane.state, now), 2),
                style = TimerTextStyles.Main.copy(fontSize = 40.sp), minFontSize = 16.sp,
                color = when {
                    lane.forfeited -> MaterialTheme.colorScheme.error
                    done -> c.ahead
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                when {
                    lane.forfeited -> stringResource(R.string.race_forfeited)
                    done -> stringResource(R.string.race_done)
                    else -> "${lane.state.splits.size}/${lane.state.segmentCount}"
                },
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row {
                IconButton(onClick = { viewModel.undo(lane.slot) }, enabled = lane.state.splits.isNotEmpty() && !lane.forfeited) { Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.timer_undo)) }
                IconButton(onClick = { viewModel.forfeit(lane.slot) }, enabled = !done && !lane.forfeited) { Icon(Icons.Rounded.Flag, stringResource(R.string.race_forfeit)) }
                Spacer(Modifier.weight(1f))
                Text(stringResource(R.string.timer_split), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
    }
}

@Composable
private fun Results(lanes: List<RaceLane>, mode: RaceMode, onSave: () -> Unit, onNew: () -> Unit) {
    val standings = MultiTimer.standings(lanes, mode)
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.race_results), style = MaterialTheme.typography.headlineSmall)
        if (mode == RaceMode.COOPERATIVE) {
            MultiTimer.teamTime(lanes)?.let { Text(stringResource(R.string.race_team_time) + ": " + TimeFormat.formatTimer(it, 2), style = TimerTextStyles.Segment) }
        }
        standings.forEach { s ->
            SrCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlaceBadge(s.place ?: 0)
                    Spacer(Modifier.padding(6.dp))
                    Text(s.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (s.forfeited) stringResource(R.string.race_forfeited) else s.timeNanos?.let { TimeFormat.formatTimer(it, 2) } ?: "—", style = TimerTextStyles.Row)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSave, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.race_save)) }
            OutlinedButton(onClick = onNew, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.race_new)) }
        }
        Text(stringResource(R.string.race_local_note), style = MaterialTheme.typography.labelSmall, color = SpeedrunTheme.colors.local)
    }
}
