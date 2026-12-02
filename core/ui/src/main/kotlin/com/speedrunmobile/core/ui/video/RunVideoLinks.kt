package com.speedrunmobile.core.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.speedrunmobile.core.common.YouTubeLink
import com.speedrunmobile.core.common.YouTubeVideo
import com.speedrunmobile.core.designsystem.component.GradientButton
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.designsystem.theme.glassBorder
import com.speedrunmobile.core.ui.R

/** Whether YouTube links play inside the app (Settings); provided by the app shell. */
val LocalInAppVideo = staticCompositionLocalOf { true }

/**
 * The video links of a run. YouTube links become an in-app player card (nothing is loaded from
 * YouTube until the user taps play, and only one video plays at a time); other links (Twitch,
 * etc.) open externally as before.
 */
@Composable
fun RunVideoLinks(
    links: List<String>,
    onOpenExternal: (String) -> Unit,
    externalLabel: @Composable (link: String) -> String,
    modifier: Modifier = Modifier,
    onPractice: ((String) -> Unit)? = null,
) {
    val inApp = LocalInAppVideo.current
    var playing by rememberSaveable(links) { mutableStateOf(-1) }
    val parsed = links.map { if (inApp) YouTubeLink.parse(it) else null }
    val firstExternal = parsed.indexOfFirst { it == null }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        links.forEachIndexed { i, link ->
            val yt = parsed[i]
            when {
                yt != null -> Column {
                    if (playing == i) {
                        YouTubePlayer(yt, onOpenExternal = { onOpenExternal(link) })
                    } else {
                        VideoPreviewCard(yt, onPlay = { playing = i })
                    }
                    // Outside the player: YouTube does not allow anything drawn over it.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "youtu.be/${yt.id}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 4.dp),
                        )
                        TextButton(onClick = { onOpenExternal(link) }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.ui_video_open_youtube))
                        }
                    }
                    if (onPractice != null) {
                        // Opens the timer with this run floating as a reference video.
                        OutlinedButton(onClick = { onPractice(link) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Timer, null); Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.ui_video_practice), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                i == firstExternal && parsed.none { it != null } ->
                    GradientButton(externalLabel(link), { onOpenExternal(link) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayCircle, brush = Brand.warmGradient)
                else -> OutlinedButton(onClick = { onOpenExternal(link) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.PlayCircle, null); Spacer(Modifier.width(8.dp))
                    Text(link.removePrefix("https://").removePrefix("http://").removePrefix("www."), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun VideoPreviewCard(video: YouTubeVideo, onPlay: () -> Unit) {
    val shape = MaterialTheme.shapes.large
    val label = stringResource(R.string.ui_video_play_here)
    Box(
        Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF1A1240), Color(0xFF3B1E5E), Color(0xFF0B2A2B))))
            .border(1.dp, glassBorder(), shape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onPlay),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(Brand.warmGradient), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(38.dp))
            }
            Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White)
            val start = video.startSeconds
            Text(
                if (start > 0) stringResource(R.string.ui_video_youtube_from, "%d:%02d".format(start / 60, start % 60)) else stringResource(R.string.ui_video_youtube),
                style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.75f),
            )
            Text(stringResource(R.string.ui_video_privacy_hint), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.55f))
        }
    }
}
