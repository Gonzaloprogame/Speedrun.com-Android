package com.speedrunmobile.feature.statistics

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.designsystem.component.BarChart
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.LineChart
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.component.StatTile
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.domain.stats.SplitStatistics
import com.speedrunmobile.core.model.Attempt
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.SplitStatsRoute
import com.speedrunmobile.core.navigation.StatisticsRoute
import com.speedrunmobile.core.ui.BackButton
import java.text.DateFormat
import java.util.Date
import com.speedrunmobile.core.ui.R as UiR

private fun t(n: Long?) = n?.let { TimeFormat.formatTimer(it, 2) } ?: "—"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(navigator: AppNavigator, viewModel: StatisticsOverviewViewModel = hiltViewModel()) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val official by viewModel.official.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.stats_title), maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { BackButton(navigator::back) }) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { SectionHeader(stringResource(R.string.stats_official_title)) }
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Pill(stringResource(UiR.string.ui_official_data), SpeedrunTheme.colors.verified)
                    val o = official
                    if (o == null) {
                        Text(stringResource(R.string.stats_official_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                    } else {
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile(o.personalBests.toString(), stringResource(R.string.stats_pbs), Modifier.weight(1f))
                            StatTile(o.worldRecords.toString(), stringResource(R.string.stats_wrs), Modifier.weight(1f), accent = SpeedrunTheme.colors.podiumGold)
                            StatTile(o.podiums.toString(), stringResource(R.string.stats_podiums), Modifier.weight(1f), accent = SpeedrunTheme.colors.podiumSilver)
                        }
                    }
                }
            }
            item { SectionHeader(stringResource(R.string.stats_local_title)) }
            item { Pill(stringResource(UiR.string.ui_local_data), SpeedrunTheme.colors.local, Modifier.padding(horizontal = 16.dp)) }
            if (groups.isEmpty()) item { EmptyState(stringResource(R.string.stats_empty_title), stringResource(R.string.stats_empty_msg), icon = Icons.Rounded.BarChart) }
            items(groups, key = { it.game + "/" + it.category }) { g ->
                SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(g.game, style = MaterialTheme.typography.titleMedium)
                    Text(g.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.padding(top = 6.dp)) {
                        Text("${stringResource(R.string.stats_attempts)}: ${g.attempts}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Text("${stringResource(R.string.stats_pb)} ${t(g.bestPb)}", style = TimerTextStyles.Row)
                    }
                    g.sets.forEach { set ->
                        OutlinedButton(onClick = { navigator.navigate(SplitStatsRoute(set.id)) }, modifier = Modifier.padding(top = 4.dp)) {
                            Text(set.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitStatsScreen(navigator: AppNavigator, viewModel: SplitStatsViewModel = hiltViewModel()) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val compare by viewModel.compare.collectAsStateWithLifecycle()
    val data = ui
    Scaffold(topBar = { TopAppBar(title = { Text(data?.set?.name ?: stringResource(R.string.stats_title), maxLines = 1) }, navigationIcon = { BackButton(navigator::back) }) }) { padding ->
        if (data == null) return@Scaffold
        val s = data.stats
        val c = SpeedrunTheme.colors
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Pill(stringResource(UiR.string.ui_local_data), c.local) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(s.totalAttempts.toString(), stringResource(R.string.stats_attempts), Modifier.weight(1f))
                    StatTile(s.finishedAttempts.toString(), stringResource(R.string.stats_finished), Modifier.weight(1f))
                    StatTile("%.0f%%".format(s.completionRate * 100), stringResource(R.string.stats_completion), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(t(s.pbNanos), stringResource(R.string.stats_pb), Modifier.weight(1f), accent = c.ahead)
                    StatTile(t(s.sumOfBestNanos), stringResource(R.string.stats_sob), Modifier.weight(1f), accent = c.gold)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(t(s.averageFinishedNanos), stringResource(R.string.stats_avg), Modifier.weight(1f))
                    StatTile(TimeFormat.formatMillis(s.totalPlaytimeMillis, false), stringResource(R.string.stats_playtime), Modifier.weight(1f))
                }
            }
            if (s.pbHistory.size >= 2) {
                item { Text(stringResource(R.string.stats_pb_evolution), style = MaterialTheme.typography.titleSmall) }
                item {
                    LineChart(
                        values = s.pbHistory.map { it.timeNanos / 1e9f },
                        description = stringResource(R.string.stats_chart_desc, s.pbHistory.size, t(s.pbHistory.first().timeNanos), t(s.pbHistory.last().timeNanos)),
                        lineColor = c.ahead,
                    )
                }
            }
            if (s.finishedTimes.size >= 2) {
                item { Text(stringResource(R.string.stats_finished_times), style = MaterialTheme.typography.titleSmall) }
                item {
                    LineChart(
                        values = s.finishedTimes.map { it.timeNanos / 1e9f },
                        description = stringResource(R.string.stats_chart_desc, s.finishedTimes.size, t(s.finishedTimes.first().timeNanos), t(s.finishedTimes.last().timeNanos)),
                    )
                }
            }
            item { Text(stringResource(R.string.stats_segments), style = MaterialTheme.typography.titleSmall) }
            item {
                val scroll = rememberScrollState()
                Column(Modifier.horizontalScroll(scroll)) {
                    val headers = listOf("", stringResource(R.string.stats_seg_best), stringResource(R.string.stats_seg_avg), stringResource(R.string.stats_seg_median), stringResource(R.string.stats_seg_std), stringResource(R.string.stats_seg_consistency), stringResource(R.string.stats_seg_resets), stringResource(R.string.stats_seg_save))
                    Row { headers.forEachIndexed { i, h -> Text(h, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(if (i == 0) 120.dp else 84.dp)) } }
                    s.segments.forEach { seg ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(seg.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(120.dp))
                            listOf(t(seg.bestNanos), t(seg.averageNanos), t(seg.medianNanos), t(seg.stdDevNanos), seg.consistency?.let { "%.0f%%".format(it * 100) } ?: "—", seg.resets.toString(), t(seg.possibleTimeSaveNanos))
                                .forEachIndexed { i, v -> Text(v, style = TimerTextStyles.Row, color = if (i == 0) c.gold else MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(84.dp)) }
                        }
                    }
                }
            }
            val saves = s.segments.map { (it.possibleTimeSaveNanos ?: 0L) / 1e9f }
            if (saves.any { it > 0f }) {
                item { Text(stringResource(R.string.stats_time_save), style = MaterialTheme.typography.titleSmall) }
                item { BarChart(saves, description = s.segments.joinToString { "${it.name}: ${t(it.possibleTimeSaveNanos)}" }) }
            }
            if (data.attempts.size >= 2) {
                item { Text(stringResource(R.string.stats_compare), style = MaterialTheme.typography.titleSmall) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AttemptPicker(stringResource(R.string.stats_attempt_a), data.attempts, compare.first, viewModel::selectA, Modifier.weight(1f))
                        AttemptPicker(stringResource(R.string.stats_attempt_b), data.attempts, compare.second, viewModel::selectB, Modifier.weight(1f))
                    }
                }
                val a = data.attempts.firstOrNull { it.id == compare.first }
                val b = data.attempts.firstOrNull { it.id == compare.second }
                if (a != null && b != null) {
                    item {
                        SrCard(Modifier.fillMaxWidth()) {
                            Row { Text("", Modifier.weight(1f)); Text(stringResource(R.string.stats_diff), style = MaterialTheme.typography.labelMedium) }
                            SplitStatistics.compareAttempts(data.set, a, b).forEach { r ->
                                Row {
                                    Text(r.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text(t(r.aNanos), style = TimerTextStyles.Row, modifier = Modifier.width(80.dp))
                                    Text(t(r.bNanos), style = TimerTextStyles.Row, modifier = Modifier.width(80.dp))
                                    Text(
                                        r.diffNanos?.let { TimeFormat.formatDelta(it, 2) } ?: "—", style = TimerTextStyles.Row,
                                        color = when { r.diffNanos == null -> MaterialTheme.colorScheme.onSurface; r.diffNanos!! < 0 -> c.ahead; else -> c.behind },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (data.attempts.isNotEmpty()) {
                item { Text(stringResource(R.string.stats_history), style = MaterialTheme.typography.titleSmall) }
                items(data.attempts.reversed().take(100), key = { it.id }) { at ->
                    Row {
                        Text(attemptLabel(data.attempts.indexOf(at) + 1, at), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(
                            at.realTimeNanos?.let { t(it) } ?: stringResource(R.string.stats_reset),
                            style = TimerTextStyles.Row, color = if (at.wasPersonalBest) c.gold else if (at.finished) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun attemptLabel(n: Int, a: Attempt): String =
    stringResource(R.string.stats_attempt_label, n, DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(a.startedAtMillis)))

@Composable
private fun AttemptPicker(label: String, attempts: List<Attempt>, selected: Long?, onSelect: (Long) -> Unit, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    val finished = attempts.withIndex().filter { it.value.finished }
    androidx.compose.foundation.layout.Box(modifier) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            val sel = attempts.indexOfFirst { it.id == selected }
            Text(if (sel >= 0) "$label: #${sel + 1} ${t(attempts[sel].realTimeNanos)}" else label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            finished.reversed().take(50).forEach { (i, a) ->
                DropdownMenuItem(text = { Text("#${i + 1} · ${t(a.realTimeNanos)}") }, onClick = { open = false; onSelect(a.id) })
            }
        }
    }
}

fun NavGraphBuilder.statisticsGraph(navigator: AppNavigator) {
    composable<StatisticsRoute> { StatisticsScreen(navigator) }
    composable<SplitStatsRoute> { SplitStatsScreen(navigator) }
}
