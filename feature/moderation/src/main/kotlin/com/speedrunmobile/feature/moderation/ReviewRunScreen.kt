package com.speedrunmobile.feature.moderation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.designsystem.component.ErrorState
import com.speedrunmobile.core.designsystem.component.FitText
import com.speedrunmobile.core.designsystem.component.GradientButton
import com.speedrunmobile.core.designsystem.component.HeroBackdrop
import com.speedrunmobile.core.designsystem.component.InfoRow
import com.speedrunmobile.core.designsystem.component.Overline
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SkeletonList
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.model.Player
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.UserRoute
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.OverlayTopBar
import com.speedrunmobile.core.ui.UserListItem
import com.speedrunmobile.core.ui.color
import com.speedrunmobile.core.ui.label
import com.speedrunmobile.core.ui.message
import com.speedrunmobile.core.ui.scrolledPastHero
import com.speedrunmobile.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewRunScreen(navigator: AppNavigator, viewModel: ReviewRunViewModel = hiltViewModel()) {
    val state by viewModel.run.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val ownRun by viewModel.isOwnRun.collectAsStateWithLifecycle()
    val assignee by viewModel.assignee.collectAsStateWithLifecycle()
    var confirmVerify by rememberSaveable { mutableStateOf(false) }
    var rejecting by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scrolled by listState.scrolledPastHero()
    val detail = (state as? LoadState.Content)?.data

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    when (val s = state) {
                        LoadState.Loading -> SkeletonList(loadingDescription = stringResource(UiR.string.ui_loading), modifier = Modifier.padding(top = 80.dp))
                        is LoadState.Error -> ErrorState(stringResource(UiR.string.ui_error_title), s.error.message(), stringResource(UiR.string.ui_retry), { viewModel.load() }, Modifier.padding(top = 80.dp))
                        is LoadState.Content -> ReviewContent(s.data, ownRun, assignee, navigator, listState)
                    }
                }
                if (detail != null) ActionBar(detail, action, onVerify = { confirmVerify = true }, onReject = { rejecting = true }, onBack = navigator::back)
            }
            OverlayTopBar(stringResource(R.string.mod_review_title), scrolled, navigator::back) {
                detail?.run?.weblink?.let { link ->
                    IconButton(onClick = { navigator.openExternal(link) }) { Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(UiR.string.ui_open_in_browser)) }
                }
            }
        }
    }

    if (confirmVerify) {
        AlertDialog(
            onDismissRequest = { confirmVerify = false },
            icon = { Icon(Icons.Rounded.Verified, null, tint = SpeedrunTheme.colors.verified) },
            title = { Text(stringResource(R.string.mod_verify_confirm_title)) },
            text = { Text(stringResource(R.string.mod_verify_confirm_msg)) },
            confirmButton = { TextButton(onClick = { confirmVerify = false; viewModel.verify() }) { Text(stringResource(R.string.mod_verify)) } },
            dismissButton = { TextButton(onClick = { confirmVerify = false }) { Text(stringResource(UiR.string.ui_cancel)) } },
        )
    }
    if (rejecting) {
        ModalBottomSheet(onDismissRequest = { rejecting = false }) {
            RejectSheet(onReject = { reason -> rejecting = false; viewModel.reject(reason) })
        }
    }
    (action as? ReviewAction.Failed)?.let { failed ->
        AlertDialog(
            onDismissRequest = viewModel::dismissError,
            icon = { Icon(Icons.Rounded.Warning, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(UiR.string.ui_error_title)) },
            text = { Text(if (failed.error == AppError.Unauthorized) stringResource(R.string.mod_error_forbidden) else failed.error.message()) },
            confirmButton = { TextButton(onClick = viewModel::dismissError) { Text(stringResource(UiR.string.ui_ok)) } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewContent(
    d: RunDetail,
    ownRun: Boolean,
    assignee: Pair<com.speedrunmobile.core.domain.repository.GameModerator, Boolean>?,
    navigator: AppNavigator,
    listState: androidx.compose.foundation.lazy.LazyListState,
) {
    val run = d.run
    val showMs = d.gameRuleset?.showMilliseconds ?: false
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            HeroBackdrop(d.game?.coverUrl, d.game?.name ?: run.gameId, height = 300.dp) {
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RemoteImage(d.game?.coverUrl, d.game?.name, Modifier.size(width = 50.dp, height = 66.dp), shape = MaterialTheme.shapes.medium, placeholderSeed = d.game?.name ?: run.gameId)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Overline(d.game?.name ?: run.gameId)
                            Text(listOfNotNull(d.category?.name, d.level?.name).joinToString(" · "), style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    FitText(
                        TimeFormat.formatMillis(run.times.primaryMillis, showMs || run.times.primaryMillis % 1000 != 0L),
                        style = TimerTextStyles.Large.copy(brush = Brand.primaryGradient), minFontSize = 22.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill(run.status.type.label(), run.status.type.color())
                        d.gameRuleset?.defaultTime?.let { Pill(it.label(), MaterialTheme.colorScheme.secondary) }
                    }
                }
            }
        }
        if (run.status.type != RunStatusType.NEW) {
            item {
                val reviewer = d.examiner?.name ?: stringResource(R.string.mod_unknown_moderator)
                Banner(
                    stringResource(R.string.mod_already_reviewed, run.status.type.label()) + " " +
                        stringResource(if (run.status.type == RunStatusType.VERIFIED) R.string.mod_verified_by else R.string.mod_rejected_by, reviewer) + ".",
                    SpeedrunTheme.colors.pending,
                )
            }
        } else if (assignee != null) {
            item {
                val (mod, isMe) = assignee
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background((if (isMe) Brand.Teal else MaterialTheme.colorScheme.primary).copy(alpha = 0.12f)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RemoteImage(mod.user.iconUrl, null, Modifier.size(28.dp), placeholderSeed = mod.user.name, shape = androidx.compose.foundation.shape.CircleShape)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            if (isMe) stringResource(R.string.mod_assigned_to_you) else stringResource(R.string.mod_assigned_to, mod.user.name),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(stringResource(R.string.mod_team), style = MaterialTheme.typography.labelSmall, color = SpeedrunTheme.colors.local)
                    }
                }
            }
        }
        if (ownRun) item { Banner(stringResource(R.string.mod_own_run), SpeedrunTheme.colors.behind) }

        item { SectionHeader(stringResource(R.string.mod_videos)) }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                run.videoLinks.forEachIndexed { i, link ->
                    if (i == 0) GradientButton(stringResource(R.string.mod_watch, link.host()), { navigator.openExternal(link) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayCircle, brush = Brand.warmGradient)
                    else OutlinedButton(onClick = { navigator.openExternal(link) }, modifier = Modifier.fillMaxWidth()) { Text(link.shortLink(), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                if (run.videoLinks.isEmpty()) Banner(stringResource(R.string.mod_no_video), SpeedrunTheme.colors.behind, padded = false)
                run.splitsUrl?.let { url -> TextButton(onClick = { navigator.openExternal(url) }) { Icon(Icons.Rounded.Timeline, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.mod_splits)) } }
            }
        }
        item {
            SrCard(Modifier.fillMaxWidth().padding(16.dp)) {
                TimingMethod.entries.forEach { m -> run.times.forMethod(m)?.let { InfoRow(m.label(), TimeFormat.formatMillis(it, true)) } }
                run.date?.let { InfoRow(stringResource(R.string.mod_info_date), it) }
                run.submitted?.let { InfoRow(stringResource(R.string.mod_info_submitted), it.replace('T', ' ').removeSuffix("Z")) }
                InfoRow(stringResource(R.string.mod_info_platform), d.platform?.name ?: run.platformId ?: "—")
                InfoRow(stringResource(R.string.mod_info_region), d.region?.name ?: run.regionId ?: "—")
                InfoRow(stringResource(R.string.mod_info_emulator), stringResource(if (run.emulated) R.string.mod_yes else R.string.mod_no))
                run.values.forEach { (varId, valueId) ->
                    val v = d.variables.firstOrNull { it.id == varId }
                    InfoRow(v?.name ?: varId, v?.values?.firstOrNull { it.id == valueId }?.label ?: valueId)
                }
            }
        }
        item {
            Column {
                d.players.forEach { p ->
                    SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), contentPadding = PaddingValues(0.dp)) {
                        when (p) {
                            is Player.Registered -> UserListItem(p.user, onClick = { navigator.navigate(UserRoute(p.user.id)) })
                            is Player.Guest -> Text("${p.name} (${stringResource(UiR.string.ui_guest)})", modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            }
        }
        run.comment?.let { c -> item { SrCard(Modifier.fillMaxWidth().padding(16.dp)) { Text("“$c”", style = MaterialTheme.typography.bodyLarge) } } }
        d.category?.rules?.let { rules ->
            item {
                SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Overline(d.category?.name.orEmpty())
                    Text(rules, style = MaterialTheme.typography.bodySmall, maxLines = 12, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item { Checklist() }
    }
}

@Composable
private fun Checklist() {
    val labels = listOf(R.string.mod_check_video, R.string.mod_check_time, R.string.mod_check_category, R.string.mod_check_rules)
    val checked = rememberSaveable(saver = listSaver<MutableList<Boolean>, Boolean>({ it.toList() }, { mutableStateListOf(*it.toTypedArray()) })) {
        mutableStateListOf(false, false, false, false)
    }
    SrCard(Modifier.fillMaxWidth().padding(16.dp)) {
        Text(stringResource(R.string.mod_checklist), style = MaterialTheme.typography.titleMedium)
        labels.forEachIndexed { i, label ->
            Row(
                Modifier.fillMaxWidth().toggleable(value = checked[i], role = Role.Checkbox, onValueChange = { checked[i] = it }).padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = checked[i], onCheckedChange = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text(stringResource(R.string.mod_check_note), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun <T : Any, S : Any> listSaver(save: (T) -> List<S>, restore: (List<S>) -> T) =
    androidx.compose.runtime.saveable.listSaver<T, S>({ save(it) }, restore)

@Composable
private fun Banner(text: String, color: Color, padded: Boolean = true) {
    Row(
        (if (padded) Modifier.padding(horizontal = 16.dp, vertical = 6.dp) else Modifier).fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.14f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Warning, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun ActionBar(d: RunDetail, action: ReviewAction, onVerify: () -> Unit, onReject: () -> Unit, onBack: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().shadow(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Box(Modifier.navigationBarsPadding().padding(16.dp)) {
            when {
                action is ReviewAction.Done -> Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (action.verified) Icons.Rounded.CheckCircle else Icons.Rounded.Block, null, tint = if (action.verified) SpeedrunTheme.colors.verified else SpeedrunTheme.colors.rejected)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(if (action.verified) R.string.mod_done_verified else R.string.mod_done_rejected), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    GradientButton(stringResource(R.string.mod_title), onBack, Modifier.fillMaxWidth())
                }
                d.run.status.type != RunStatusType.NEW -> GradientButton(stringResource(R.string.mod_title), onBack, Modifier.fillMaxWidth())
                else -> {
                    val sending = action == ReviewAction.Sending
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = onReject, enabled = !sending, modifier = Modifier.weight(1f).height(52.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SpeedrunTheme.colors.rejected),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(Icons.Rounded.Block, null); Spacer(Modifier.width(6.dp)); FitText(stringResource(R.string.mod_reject), style = MaterialTheme.typography.labelLarge, minFontSize = 10.sp)
                        }
                        GradientButton(
                            stringResource(if (sending) R.string.mod_sending else R.string.mod_verify), onVerify,
                            Modifier.weight(1f), icon = Icons.Rounded.Verified, enabled = !sending,
                            brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF16A34A), Brand.Teal)),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RejectSheet(onReject: (String) -> Unit) {
    var reason by rememberSaveable { mutableStateOf("") }
    var touched by rememberSaveable { mutableStateOf(false) }
    val quick = listOf(R.string.mod_reason_video, R.string.mod_reason_timing, R.string.mod_reason_category, R.string.mod_reason_rules, R.string.mod_reason_info).map { stringResource(it) }
    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp).heightIn(max = 640.dp).verticalScroll(rememberScrollState())) {
        Text(stringResource(R.string.mod_reject_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            quick.forEach { q -> SuggestionChip(onClick = { reason = q; touched = true }, label = { Text(q, maxLines = 2) }) }
        }
        Spacer(Modifier.height(10.dp))
        val error = touched && reason.isBlank()
        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it.take(com.speedrunmobile.core.domain.repository.ModerationRepository.MAX_REASON_LENGTH); touched = true },
            label = { Text(stringResource(R.string.mod_reject_reason)) },
            isError = error,
            supportingText = {
                Text(if (error) stringResource(R.string.mod_reject_reason_required) else "${reason.length}/${com.speedrunmobile.core.domain.repository.ModerationRepository.MAX_REASON_LENGTH}")
            },
            minLines = 3, modifier = Modifier.fillMaxWidth(),
        )
        GradientButton(
            stringResource(R.string.mod_reject), { onReject(reason) }, Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Block, enabled = reason.isNotBlank(), brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFDC2626), Brand.Pink)),
        )
    }
}

private fun String.host(): String = runCatching { java.net.URI(trim()).host?.removePrefix("www.") }.getOrNull() ?: shortLink()

private fun String.shortLink() = removePrefix("https://").removePrefix("http://").removePrefix("www.")
