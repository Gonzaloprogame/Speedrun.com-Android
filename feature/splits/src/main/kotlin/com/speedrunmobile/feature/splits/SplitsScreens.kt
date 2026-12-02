package com.speedrunmobile.feature.splits

import com.speedrunmobile.core.ui.share.ShareCardDialog
import com.speedrunmobile.core.ui.share.ShareCard
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.SplitEditorRoute
import com.speedrunmobile.core.navigation.SplitStatsRoute
import com.speedrunmobile.core.navigation.SplitsListRoute
import com.speedrunmobile.core.navigation.TimerRoute
import com.speedrunmobile.core.ui.BackButton
import com.speedrunmobile.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitsListScreen(navigator: AppNavigator, viewModel: SplitsListViewModel = hiltViewModel()) {
    val sets by viewModel.sets.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var exportId by rememberSaveable { mutableStateOf<Long?>(null) }
    var toDelete by remember { mutableStateOf<SplitSet?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::import) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/xml")) { uri ->
        val id = exportId
        if (uri != null && id != null) viewModel.export(id, uri)
        exportId = null
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { e ->
            snackbar.showSnackbar(
                when (e) {
                    is SplitsEvent.Imported -> context.resources.getQuantityString(R.plurals.splits_imported, e.attempts, e.name, e.attempts)
                    SplitsEvent.Exported -> context.getString(R.string.splits_exported)
                    is SplitsEvent.Error -> context.getString(R.string.splits_import_error, e.message ?: "?")
                    SplitsEvent.TooBig -> context.getString(R.string.splits_file_too_big)
                },
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.splits_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton(navigator::back) },
                actions = {
                    IconButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) { Icon(Icons.Rounded.FileDownload, stringResource(R.string.splits_import)) }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { navigator.navigate(SplitEditorRoute(0)) }, icon = { Icon(Icons.Rounded.Add, null) }, text = { Text(stringResource(R.string.splits_new)) })
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (sets.isEmpty()) {
                item {
                    EmptyState(
                        stringResource(R.string.splits_empty_title), stringResource(R.string.splits_empty_msg), icon = Icons.Rounded.ViewList,
                        actionLabel = stringResource(R.string.splits_import), onAction = { importLauncher.launch(arrayOf("*/*")) },
                    )
                }
            }
            items(sets, key = { it.id }) { set ->
                SplitSetCard(
                    set,
                    onRun = { navigator.navigate(TimerRoute(set.id)) },
                    onEdit = { navigator.navigate(SplitEditorRoute(set.id)) },
                    onStats = { navigator.navigate(SplitStatsRoute(set.id)) },
                    onExport = { exportId = set.id; exportLauncher.launch(set.name.replace(Regex("[^A-Za-z0-9 _-]"), "_") + ".lss") },
                    onDelete = { toDelete = set },
                )
            }
            item { Text(stringResource(R.string.splits_formats_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }

    toDelete?.let { set ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.splits_delete_title, set.name)) },
            text = { Text(stringResource(R.string.splits_delete_msg)) },
            confirmButton = { TextButton(onClick = { viewModel.delete(set.id); toDelete = null }) { Text(stringResource(UiR.string.ui_delete)) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(UiR.string.ui_cancel)) } },
        )
    }
}

@Composable
private fun SplitSetCard(set: SplitSet, onRun: () -> Unit, onEdit: () -> Unit, onStats: () -> Unit, onExport: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var share by remember { mutableStateOf<ShareCard?>(null) }
    share?.let { ShareCardDialog(it, onDismiss = { share = null }) }
    SrCard(Modifier.fillMaxWidth(), onClick = onRun) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(set.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOf(set.gameName, set.categoryName).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(pluralStringResource(R.plurals.splits_segments, set.segments.size, set.segments.size) + " · " + pluralStringResource(R.plurals.splits_attempts, set.attemptCount, set.attemptCount), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                set.pbNanos?.let { Text(stringResource(R.string.splits_pb, TimeFormat.formatTimer(it, 2)), style = TimerTextStyles.Row) }
                set.sumOfBestNanos?.let { Text(stringResource(R.string.splits_sob, TimeFormat.formatTimer(it, 2)), style = TimerTextStyles.Row, color = SpeedrunTheme.colors.gold) }
            }
            androidx.compose.foundation.layout.Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(UiR.string.ui_more)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.splits_run)) }, onClick = { menu = false; onRun() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.splits_edit)) }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.splits_stats)) }, onClick = { menu = false; onStats() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.splits_export)) }, onClick = { menu = false; onExport() })
                    ShareCard.fromSplitSet(set)?.let { card ->
                        DropdownMenuItem(text = { Text(stringResource(UiR.string.share_pb_action)) }, onClick = { menu = false; share = card })
                    }
                    DropdownMenuItem(text = { Text(stringResource(R.string.splits_delete)) }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitEditorScreen(navigator: AppNavigator, viewModel: SplitEditorViewModel = hiltViewModel()) {
    val st by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(st.saved) { if (st.saved) navigator.back() }
    val errors = if (st.showErrors) viewModel.errors(st) else emptySet()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (viewModel.isNew) R.string.editor_title_new else R.string.editor_title_edit), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = navigator::back) { Icon(Icons.Rounded.Close, stringResource(UiR.string.ui_cancel)) } },
                actions = { IconButton(onClick = viewModel::save) { Icon(Icons.Rounded.Check, stringResource(UiR.string.ui_save)) } },
            )
        },
    ) { padding ->
        if (!st.loaded) return@Scaffold
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                OutlinedTextField(
                    st.name, viewModel::setName, label = { Text(stringResource(R.string.editor_name)) }, singleLine = true,
                    isError = EditorError.NAME in errors, supportingText = { if (EditorError.NAME in errors) Text(stringResource(R.string.editor_name_required)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item { OutlinedTextField(st.gameName, viewModel::setGame, label = { Text(stringResource(R.string.editor_game)) }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(st.categoryName, viewModel::setCategory, label = { Text(stringResource(R.string.editor_category)) }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item {
                val ok = viewModel.parseOffset(st.offsetText) != null
                OutlinedTextField(
                    st.offsetText, viewModel::setOffset, label = { Text(stringResource(R.string.editor_offset)) }, singleLine = true,
                    isError = !ok, supportingText = { if (!ok) Text(stringResource(R.string.editor_invalid_time)) }, modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Text(stringResource(R.string.editor_segments), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.editor_time_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (EditorError.SEGMENTS in errors) Text(stringResource(R.string.editor_segments_required), color = MaterialTheme.colorScheme.error)
                if (EditorError.PB_ORDER in errors) Text(stringResource(R.string.editor_pb_order), color = MaterialTheme.colorScheme.error)
            }
            itemsIndexed(st.segments, key = { _, s -> s.key }) { index, seg ->
                SrCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    // Header with the actions, then a full-width name field: the name keeps
                    // enough room on narrow screens instead of sharing a row with three buttons.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.editor_segment_name, index + 1), style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        IconButton(onClick = { viewModel.move(seg.key, -1) }, enabled = index > 0) { Icon(Icons.Rounded.ArrowUpward, stringResource(R.string.editor_move_up)) }
                        IconButton(onClick = { viewModel.move(seg.key, 1) }, enabled = index < st.segments.lastIndex) { Icon(Icons.Rounded.ArrowDownward, stringResource(R.string.editor_move_down)) }
                        IconButton(onClick = { viewModel.removeSegment(seg.key) }) { Icon(Icons.Rounded.Close, stringResource(R.string.editor_remove)) }
                    }
                    OutlinedTextField(
                        seg.name, { v -> viewModel.updateSegment(seg.key) { it.copy(name = v.take(80)) } },
                        label = { Text(stringResource(R.string.editor_name)) }, singleLine = true,
                        isError = st.showErrors && seg.name.isBlank(), modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val pbOk = viewModel.isTimeValid(seg.pbText)
                        val bestOk = viewModel.isTimeValid(seg.bestText)
                        OutlinedTextField(
                            seg.pbText, { v -> viewModel.updateSegment(seg.key) { it.copy(pbText = v.take(16)) } },
                            label = { Text(stringResource(R.string.editor_pb_split), maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true, isError = !pbOk, modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            seg.bestText, { v -> viewModel.updateSegment(seg.key) { it.copy(bestText = v.take(16)) } },
                            label = { Text(stringResource(R.string.editor_best_segment), maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true, isError = !bestOk, modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item {
                OutlinedButton(onClick = viewModel::addSegment, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.editor_add_segment))
                }
            }
        }
    }
}

fun NavGraphBuilder.splitsGraph(navigator: AppNavigator) {
    composable<SplitsListRoute> { SplitsListScreen(navigator) }
    composable<SplitEditorRoute> { SplitEditorScreen(navigator) }
}

