package com.speedrunmobile.feature.timer

import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import com.speedrunmobile.core.ui.share.ShareCardDialog
import com.speedrunmobile.core.ui.share.ShareCard
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.runtime.rememberUpdatedState
import com.speedrunmobile.core.common.YouTubeLink
import com.speedrunmobile.core.ui.input.HardwareKeyDispatcher
import com.speedrunmobile.core.ui.input.TimerKeyAction
import com.speedrunmobile.core.ui.input.TimerKeyMap
import com.speedrunmobile.core.ui.video.FloatingVideo
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.speedrunmobile.core.designsystem.component.GradientButton
import com.speedrunmobile.core.designsystem.component.SegmentProgress
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.designsystem.theme.glassBorder
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speedrunmobile.core.designsystem.component.FitText
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.domain.timer.Comparison
import com.speedrunmobile.core.domain.timer.SegmentRow
import com.speedrunmobile.core.domain.timer.SplitComparator
import com.speedrunmobile.core.domain.timer.TimerPhase
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.MultiTimerRoute
import com.speedrunmobile.core.navigation.SplitStatsRoute
import com.speedrunmobile.core.navigation.SplitsListRoute

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(navigator: AppNavigator, viewModel: TimerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val set by viewModel.splitSet.collectAsStateWithLifecycle()
    val sets by viewModel.splitSets.collectAsStateWithLifecycle()
    val comparison by viewModel.comparison.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val saved by viewModel.lastSaved.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current
    val decimals = if (prefs.timerShowMillis) 3 else 2

    // Display clock: re-read the monotonic clock every frame while active. The *value* never
    // depends on frame timing, only how often we look at it.
    var now by remember { mutableLongStateOf(viewModel.now()) }
    LaunchedEffect(state.phase) {
        now = viewModel.now()
        while (state.phase == TimerPhase.RUNNING) {
            withFrameNanos { }
            now = viewModel.now()
        }
    }

    // Physical buttons (volume, headset, Bluetooth remotes, keyboards) while this screen is shown.
    val keysEnabled = prefs.timerHardwareKeys
    val hapticsOn by rememberUpdatedState(prefs.timerHaptics)
    DisposableEffect(keysEnabled) {
        if (keysEnabled) {
            HardwareKeyDispatcher.handler = { event ->
                TimerKeyMap.handle(event) { action ->
                    when (action) {
                        TimerKeyAction.SPLIT -> {
                            if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.primary()
                        }
                        TimerKeyAction.UNDO -> viewModel.undo()
                        TimerKeyAction.PAUSE -> viewModel.togglePause()
                    }
                }
            }
        }
        onDispose { HardwareKeyDispatcher.handler = null }
    }
    val referenceVideo by viewModel.referenceVideo.collectAsStateWithLifecycle()
    var videoDialog by remember { mutableStateOf(false) }

    val view = LocalView.current
    val keepOn = prefs.timerKeepScreenOn && state.isActive
    DisposableEffect(keepOn) {
        view.keepScreenOn = keepOn
        onDispose { view.keepScreenOn = false }
    }

    val savedPb = stringResource(R.string.timer_saved_pb)
    val savedGolds = saved?.let { pluralStringResource(R.plurals.timer_saved_golds, it.newGolds, it.newGolds) }
    val savedPlain = stringResource(R.string.timer_saved)
    val savedChallenges = saved?.let { pluralStringResource(R.plurals.timer_saved_challenge, it.challengesCompleted, it.challengesCompleted) }
    val sharePbLabel = stringResource(com.speedrunmobile.core.ui.R.string.share_pb_action)
    var shareCard by remember { mutableStateOf<ShareCard?>(null) }
    LaunchedEffect(saved) {
        val s = saved ?: return@LaunchedEffect
        val msg = buildString {
            append(if (s.isPersonalBest) savedPb else if (s.newGolds > 0) savedGolds else savedPlain)
            if (s.challengesCompleted > 0) append(" · ").append(savedChallenges)
        }
        // New PB: offer the share card right away.
        val result = snackbar.showSnackbar(msg, actionLabel = if (s.isPersonalBest) sharePbLabel else null, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) shareCard = viewModel.splitSet.value?.let(ShareCard::fromSplitSet)
        viewModel.dismissSaved()
    }
    shareCard?.let { ShareCardDialog(it, onDismiss = { shareCard = null }) }

    val segments = viewModel.segments()
    val summary = SplitComparator.summarize(segments, state, now, comparison)
    val hasSplits = set != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(Modifier.clickable(role = Role.Button) { menu = true }) {
                        Text(set?.name ?: stringResource(R.string.timer_free), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        set?.let {
                            Text(
                                listOf(it.gameName, it.categoryName).filter { s -> s.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                            )
                        }
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.timer_free)) }, onClick = { menu = false; viewModel.selectSplitSet(null) })
                        sets.forEach { s -> DropdownMenuItem(text = { Text(s.name) }, onClick = { menu = false; viewModel.selectSplitSet(s.id) }) }
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text(stringResource(R.string.timer_manage_splits)) }, onClick = { menu = false; navigator.navigate(SplitsListRoute) })
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.timer_reference_video)) },
                            leadingIcon = { Icon(Icons.Rounded.OndemandVideo, null) },
                            onClick = { menu = false; videoDialog = true },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.timer_hardware_keys)) },
                            leadingIcon = { Icon(Icons.Rounded.SportsEsports, null) },
                            trailingIcon = { Switch(checked = keysEnabled, onCheckedChange = null) },
                            onClick = { viewModel.setHardwareKeys(!keysEnabled) },
                        )
                    }
                },
                actions = {
                    if (hasSplits) {
                        IconButton(onClick = viewModel::toggleComparison) {
                            Icon(Icons.Rounded.SwapHoriz, stringResource(if (comparison == Comparison.PERSONAL_BEST) R.string.timer_vs_best else R.string.timer_vs_pb))
                        }
                        IconButton(onClick = { set?.let { navigator.navigate(SplitStatsRoute(it.id)) } }) { Icon(Icons.Rounded.BarChart, stringResource(R.string.timer_stats)) }
                    }
                    IconButton(onClick = { navigator.navigate(SplitsListRoute) }) { Icon(Icons.Rounded.ViewList, stringResource(R.string.timer_choose_splits)) }
                    IconButton(onClick = { navigator.navigate(MultiTimerRoute) }) { Icon(Icons.Rounded.Groups, stringResource(R.string.timer_multiplayer)) }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
      BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
        // Compact layout for short screens / large fonts: smaller time and button, fewer info
        // lines, so the segment list keeps a usable height instead of collapsing to zero.
        val fontScale = LocalDensity.current.fontScale
        val compact = maxHeight < 620.dp || (fontScale > 1.25f && maxHeight < 900.dp)
        Column(Modifier.fillMaxSize()) {
            if (keysEnabled) {
                Text(
                    stringResource(R.string.timer_keys_hint), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }
            if (hasSplits) {
                Text(
                    stringResource(if (comparison == Comparison.PERSONAL_BEST) R.string.timer_vs_pb else R.string.timer_vs_best),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                val listState = rememberLazyListState()
                LaunchedEffect(state.currentSegmentIndex) {
                    if (summary.rows.isNotEmpty()) listState.animateScrollToItem((state.currentSegmentIndex - 2).coerceAtLeast(0))
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).heightIn(min = if (compact) 0.dp else 120.dp).padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, glassBorder(), MaterialTheme.shapes.large),
                ) {
                    itemsIndexed(summary.rows, key = { i, _ -> i }) { _, row -> SegmentLine(row, decimals) }
                }
            } else {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (sets.isEmpty()) EmptyState(stringResource(R.string.timer_free), stringResource(R.string.timer_no_splits), actionLabel = stringResource(R.string.timer_manage_splits), onAction = { navigator.navigate(SplitsListRoute) })
                }
            }

            // ----- Main time display (tap to split as well)
            val c = SpeedrunTheme.colors
            val currentRow = summary.rows.getOrNull(state.currentSegmentIndex)
            val lastDelta = summary.rows.getOrNull(state.splits.lastIndex)?.deltaNanos
            val targetColor = when {
                state.phase == TimerPhase.FINISHED && summary.pbNanos != null && state.finishedNanos != null && state.finishedNanos!! <= summary.pbNanos!! -> c.gold
                state.phase == TimerPhase.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
                currentRow?.liveDeltaNanos != null -> c.behind
                lastDelta != null && lastDelta < 0 -> c.ahead
                lastDelta != null && lastDelta > 0 -> c.behind
                else -> MaterialTheme.colorScheme.onSurface
            }
            val timeColor by animateColorAsState(targetColor, label = "timeColor")
            val timerLabel = TimeFormat.formatTimer(summary.currentTimeNanos, decimals)
            if (hasSplits) {
                SegmentProgress(
                    total = state.segmentCount, completed = state.splits.size,
                    goldIndices = summary.rows.filter { it.isGold }.map { it.index }.toSet(),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            Column(
                Modifier.fillMaxWidth()
                    .drawBehind {
                        drawCircle(
                            Brush.radialGradient(listOf(timeColor.copy(alpha = 0.28f), Color.Transparent), center = Offset(size.width * 0.75f, size.height * 0.55f), radius = size.width * 0.6f),
                            radius = size.width * 0.6f, center = Offset(size.width * 0.75f, size.height * 0.55f),
                        )
                    }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                        if (state.phase == TimerPhase.RUNNING && prefs.timerHaptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.primary()
                    }
                    .padding(horizontal = 16.dp, vertical = if (compact) 2.dp else 8.dp)
                    .semantics { contentDescription = timerLabel },
                horizontalAlignment = Alignment.End,
            ) {
                if (state.phase == TimerPhase.PAUSED) Text(stringResource(R.string.timer_paused), style = MaterialTheme.typography.labelLarge, color = c.pending)
                // Shrinks to fit long times (1:23:45.67) on narrow screens instead of clipping.
                FitText(
                    timerLabel,
                    style = if (compact) TimerTextStyles.Main.copy(fontSize = 44.sp) else TimerTextStyles.Main,
                    color = timeColor, minFontSize = 24.sp,
                )
                if (hasSplits && state.isActive) {
                    Text(stringResource(R.string.timer_segment) + "  " + TimeFormat.formatTimer(summary.currentSegmentNanos, 1), style = TimerTextStyles.Row, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (hasSplits) InfoPanel(summary.previousSegmentDeltaNanos, summary.pbNanos, summary.sumOfBestNanos, summary.bestPossibleNanos, summary.currentPaceNanos, decimals, set?.attemptCount ?: 0, compact)
            Controls(
                phase = state.phase,
                canUndo = state.splits.isNotEmpty(),
                canSkip = state.isActive && state.currentSegmentIndex < state.segmentCount - 1,
                onPrimary = {
                    if (state.phase == TimerPhase.RUNNING && prefs.timerHaptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.primary()
                },
                onPause = viewModel::togglePause,
                onUndo = viewModel::undo,
                onSkip = viewModel::skip,
                onReset = { if (state.phase == TimerPhase.NOT_STARTED) Unit else confirmReset = true },
                compact = compact,
            )
            Text(
                stringResource(R.string.timer_local_note), style = MaterialTheme.typography.labelSmall, color = SpeedrunTheme.colors.local,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
            )
        }
        referenceVideo?.let { url ->
            YouTubeLink.parse(url)?.let { video ->
                FloatingVideo(video, onClose = { viewModel.setReferenceVideo(null) }, onOpenExternal = { navigator.openExternal(url) })
            }
        }
      }
    }

    if (videoDialog) {
        ReferenceVideoDialog(
            current = referenceVideo,
            onDismiss = { videoDialog = false },
            onSave = { viewModel.setReferenceVideo(it); videoDialog = false },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.timer_reset_confirm_title)) },
            text = { Text(stringResource(R.string.timer_reset_confirm_msg)) },
            confirmButton = { TextButton(onClick = { confirmReset = false; viewModel.reset() }) { Text(stringResource(R.string.timer_reset)) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(com.speedrunmobile.core.ui.R.string.ui_cancel)) } },
        )
    }
}

@Composable
private fun SegmentLine(row: SegmentRow, decimals: Int) {
    val c = SpeedrunTheme.colors
    val bg = if (row.isCurrent) Brush.horizontalGradient(listOf(Brand.Violet.copy(alpha = 0.30f), Color.Transparent)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    Row(Modifier.fillMaxWidth().background(bg).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (row.isCurrent) {
            Box(Modifier.size(width = 3.dp, height = 18.dp).clip(RoundedCornerShape(2.dp)).background(Brand.primaryGradient))
            Spacer(Modifier.width(8.dp))
        }
        Text(row.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        val delta = row.deltaNanos ?: row.liveDeltaNanos
        if (delta != null) {
            val color = when {
                row.isGold -> c.gold
                delta < 0 -> c.ahead
                else -> c.behind
            }
            Text(TimeFormat.formatDelta(delta, 1), style = TimerTextStyles.Row, color = color)
            Spacer(Modifier.width(12.dp))
        }
        val shown = row.splitNanos ?: row.comparisonSplitNanos
        Text(
            when {
                row.isSkipped -> "—"
                shown != null -> TimeFormat.formatTimer(shown, decimals.coerceAtMost(2))
                else -> "-"
            },
            style = TimerTextStyles.Row,
            color = if (row.splitNanos != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun InfoPanel(prevDelta: Long?, pb: Long?, sob: Long?, bpt: Long?, pace: Long?, decimals: Int, attempts: Int, compact: Boolean) {
    val c = SpeedrunTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        @Composable
        fun line(label: String, value: String?, color: Color = MaterialTheme.colorScheme.onSurface) {
            Row {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(value ?: "—", style = TimerTextStyles.Row, color = color)
            }
        }
        line(stringResource(R.string.timer_prev_segment), prevDelta?.let { TimeFormat.formatDelta(it, 1) }, if ((prevDelta ?: 0) < 0) c.ahead else if ((prevDelta ?: 0) > 0) c.behind else MaterialTheme.colorScheme.onSurface)
        line(stringResource(R.string.timer_pb), pb?.let { TimeFormat.formatTimer(it, decimals) })
        line(stringResource(R.string.timer_sob), sob?.let { TimeFormat.formatTimer(it, decimals) }, c.gold)
        if (compact) return@Column
        line(stringResource(R.string.timer_bpt), bpt?.let { TimeFormat.formatTimer(it, decimals) })
        line(stringResource(R.string.timer_pace), pace?.let { TimeFormat.formatTimer(it, decimals) })
        Text(stringResource(R.string.timer_attempts, attempts), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Controls(
    phase: TimerPhase,
    canUndo: Boolean,
    canSkip: Boolean,
    onPrimary: () -> Unit,
    onPause: () -> Unit,
    onUndo: () -> Unit,
    onSkip: () -> Unit,
    onReset: () -> Unit,
    compact: Boolean,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 6.dp else 16.dp)) {
        GradientButton(
            text = stringResource(
                when (phase) {
                    TimerPhase.NOT_STARTED -> R.string.timer_start
                    TimerPhase.RUNNING -> R.string.timer_split
                    TimerPhase.PAUSED -> R.string.timer_resume
                    TimerPhase.FINISHED -> R.string.timer_finished
                },
            ),
            onClick = onPrimary,
            enabled = phase != TimerPhase.FINISHED,
            brush = if (phase == TimerPhase.NOT_STARTED || phase == TimerPhase.PAUSED) Brush.linearGradient(listOf(Brand.Teal, Color(0xFF2F80FF))) else Brand.primaryGradient,
            modifier = Modifier.fillMaxWidth(),
            height = if (compact) 60.dp else 84.dp,
            textStyle = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(if (compact) 4.dp else 12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            FilledTonalIconButton(onClick = onPause, enabled = phase == TimerPhase.RUNNING || phase == TimerPhase.PAUSED) {
                Icon(if (phase == TimerPhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, stringResource(if (phase == TimerPhase.PAUSED) R.string.timer_resume else R.string.timer_pause))
            }
            FilledTonalIconButton(onClick = onUndo, enabled = canUndo) { Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.timer_undo)) }
            FilledTonalIconButton(onClick = onSkip, enabled = canSkip) { Icon(Icons.Rounded.SkipNext, stringResource(R.string.timer_skip)) }
            FilledTonalIconButton(onClick = onReset, enabled = phase != TimerPhase.NOT_STARTED) { Icon(Icons.Rounded.RestartAlt, stringResource(R.string.timer_reset)) }
        }
    }
}


/** Paste a YouTube link to keep it floating over the timer while practising. */
@Composable
private fun ReferenceVideoDialog(current: String?, onDismiss: () -> Unit, onSave: (String?) -> Unit) {
    var text by remember { mutableStateOf(current.orEmpty()) }
    val valid = YouTubeLink.parse(text) != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.timer_reference_video)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.timer_reference_hint), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    text, { text = it.take(300) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.timer_reference_link)) },
                    isError = text.isNotBlank() && !valid,
                    supportingText = { if (text.isNotBlank() && !valid) Text(stringResource(R.string.timer_reference_invalid)) },
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }, enabled = valid) { Text(stringResource(R.string.timer_reference_show)) } },
        dismissButton = {
            if (current != null) TextButton(onClick = { onSave(null) }) { Text(stringResource(R.string.timer_reference_remove)) }
            else TextButton(onClick = onDismiss) { Text(stringResource(com.speedrunmobile.core.ui.R.string.ui_cancel)) }
        },
    )
}
