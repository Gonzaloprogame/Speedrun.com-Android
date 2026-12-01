package com.speedrunmobile.core.ui

import androidx.compose.ui.text.style.TextOverflow
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.DataOrigin
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.designsystem.component.ErrorState
import com.speedrunmobile.core.designsystem.component.SkeletonList
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.model.Run
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.model.User
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
fun AppError.message(): String = when (this) {
    AppError.Network -> stringResource(R.string.ui_error_network)
    AppError.Unauthorized -> stringResource(R.string.ui_error_unauthorized)
    AppError.NotFound -> stringResource(R.string.ui_error_not_found)
    is AppError.RateLimited -> stringResource(R.string.ui_error_rate_limited)
    is AppError.Server -> stringResource(R.string.ui_error_server, code)
    is AppError.Parsing -> stringResource(R.string.ui_error_parsing)
    is AppError.Validation -> stringResource(R.string.ui_error_validation, detail)
    is AppError.Unknown -> stringResource(R.string.ui_error_unknown)
}

@Composable
fun relativeTime(millis: Long): String =
    DateUtils.getRelativeTimeSpanString(millis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()

/** Shows whether data is live, cached or stale (offline). Hidden for very fresh network data. */
@Composable
fun FreshnessBanner(freshness: Freshness?, onRefresh: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    freshness ?: return
    val stale = freshness.isStale
    val color = if (stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    val text = when {
        stale -> stringResource(R.string.ui_fresh_stale, relativeTime(freshness.fetchedAtMillis))
        freshness.origin == DataOrigin.CACHE -> stringResource(R.string.ui_fresh_cached, relativeTime(freshness.fetchedAtMillis))
        else -> stringResource(R.string.ui_fresh_live, relativeTime(freshness.fetchedAtMillis))
    }
    Surface(
        color = if (stale) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f),
        shape = RoundedCornerShape(50),
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (stale) Icons.Rounded.CloudOff else if (freshness.origin == DataOrigin.CACHE) Icons.Rounded.Inventory2 else Icons.Rounded.CloudDone,
                contentDescription = null, tint = color, modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = color, modifier = Modifier.weight(1f, fill = false))
            if (onRefresh != null) {
                IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.ui_refresh), tint = color, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** Renders Loading / Error / Content consistently. */
@Composable
fun <T> LoadStateContent(
    state: LoadState<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T, Freshness?) -> Unit,
) {
    when (state) {
        LoadState.Loading -> SkeletonList(modifier = modifier, loadingDescription = stringResource(R.string.ui_loading))
        is LoadState.Error -> ErrorState(
            title = stringResource(R.string.ui_error_title),
            message = state.error.message(),
            retryLabel = stringResource(R.string.ui_retry),
            onRetry = onRetry,
            modifier = modifier,
        )
        is LoadState.Content -> content(state.data, state.freshness)
    }
}

@Composable
fun BackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.ui_back))
    }
}

@Composable
fun FavoriteIconButton(isFavorite: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(
            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = stringResource(if (isFavorite) R.string.ui_remove_favorite else R.string.ui_add_favorite),
            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun LoadMoreFooter(loading: Boolean, error: AppError?, endReached: Boolean, onLoadMore: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        when {
            loading -> CircularProgressIndicator(Modifier.size(28.dp))
            error != null -> TextButton(onClick = onLoadMore) { Text(error.message() + " · " + stringResource(R.string.ui_retry)) }
            !endReached -> TextButton(onClick = onLoadMore) { Text(stringResource(R.string.ui_load_more)) }
        }
    }
}

/** Calls [onEnd] when the list is scrolled near its last item (infinite scrolling). */
@Composable
fun LazyListState.OnReachedEnd(buffer: Int = 4, onEnd: () -> Unit) {
    val shouldLoad by remember {
        derivedStateOf {
            val last = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            layoutInfo.totalItemsCount > 0 && last >= layoutInfo.totalItemsCount - 1 - buffer
        }
    }
    LaunchedEffect(this) {
        snapshotFlow { shouldLoad }.distinctUntilChanged().filter { it }.collect { onEnd() }
    }
}

// ---------- Speedrun specific formatting ----------

/** Time of a run for the leaderboard's timing method, respecting the game's millisecond setting. */
fun Run.formattedTime(timing: TimingMethod? = null, showMillis: Boolean): String {
    val millis = timing?.let { times.forMethod(it) } ?: times.primaryMillis
    // Show ms when the ruleset asks for it or when the time actually has a fractional part.
    return TimeFormat.formatMillis(millis, showMillis || millis % 1000 != 0L)
}

@Composable
fun TimingMethod.label(): String = when (this) {
    TimingMethod.REALTIME -> stringResource(R.string.ui_timing_realtime)
    TimingMethod.REALTIME_NO_LOADS -> stringResource(R.string.ui_timing_realtime_noloads)
    TimingMethod.INGAME -> stringResource(R.string.ui_timing_ingame)
}

@Composable
fun RunStatusType.label(): String = when (this) {
    RunStatusType.VERIFIED -> stringResource(R.string.ui_verified)
    RunStatusType.NEW -> stringResource(R.string.ui_pending)
    RunStatusType.REJECTED -> stringResource(R.string.ui_rejected)
}

@Composable
fun RunStatusType.color(): Color = when (this) {
    RunStatusType.VERIFIED -> SpeedrunTheme.colors.verified
    RunStatusType.NEW -> SpeedrunTheme.colors.pending
    RunStatusType.REJECTED -> SpeedrunTheme.colors.rejected
}

/** Username rendered with the user's speedrun.com name style (solid or gradient colors). */
@Composable
fun UserNameText(user: User, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleSmall) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val from = user.nameStyle?.let { if (dark) it.colorFromDark else it.colorFromLight }?.toColorOrNull()
    val to = user.nameStyle?.let { if (dark) it.colorToDark else it.colorToLight }?.toColorOrNull()
    if (from != null && to != null && from != to) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(brush = Brush.horizontalGradient(listOf(from, to)), fontWeight = FontWeight.SemiBold)) { append(user.name) }
            },
            style = style, modifier = modifier, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    } else {
        Text(user.name, style = style, color = from ?: MaterialTheme.colorScheme.onSurface, modifier = modifier, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

private fun String.toColorOrNull(): Color? = runCatching {
    Color(android.graphics.Color.parseColor(this))
}.getOrNull()

@Composable
fun SpacedRow(content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}
