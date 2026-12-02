package com.speedrunmobile.core.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.speedrunmobile.core.common.YouTubeVideo
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.ui.R
import kotlin.math.roundToInt

private val BAR_HEIGHT = 40.dp

/**
 * Draggable mini player floating over a screen (the timer), so a reference run can be watched
 * while practising. Must be placed inside a full-size Box. The drag bar and buttons sit above the
 * video, never over it, and the video keeps the 200px minimum height YouTube requires.
 */
@Composable
fun FloatingVideo(video: YouTubeVideo, onClose: () -> Unit, onOpenExternal: () -> Unit, modifier: Modifier = Modifier) {
    var large by rememberSaveable { mutableStateOf(false) }
    var fx by rememberSaveable { mutableFloatStateOf(1f) } // position as a fraction of the free space
    var fy by rememberSaveable { mutableFloatStateOf(0.02f) }
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        // YouTube: the player viewport must be at least 200x200 px.
        val minWidth: Dp = with(density) { (200f * 16f / 9f).toDp() }
        val width = maxOf(if (large) maxWidth * 0.92f else 228.dp, minWidth).coerceAtMost(maxWidth)
        val height = width * 9f / 16f + BAR_HEIGHT
        val freeX = with(density) { (maxWidth - width).toPx().coerceAtLeast(0f) }
        val freeY = with(density) { (maxHeight - height).toPx().coerceAtLeast(0f) }
        Column(
            Modifier
                .offset { IntOffset((fx * freeX).roundToInt(), (fy * freeY).roundToInt()) }
                .width(width)
                .shadow(16.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0C0E14))
                .border(1.dp, Brand.Violet.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
        ) {
            Row(
                Modifier.fillMaxWidth().height(BAR_HEIGHT).background(Color(0xFF1A1240))
                    .pointerInput(freeX, freeY) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            if (freeX > 0f) fx = (fx + drag.x / freeX).coerceIn(0f, 1f)
                            if (freeY > 0f) fy = (fy + drag.y / freeY).coerceIn(0f, 1f)
                        }
                    }
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.DragIndicator, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    stringResource(R.string.ui_video_reference), color = Color.White, style = MaterialTheme.typography.labelMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { large = !large }, modifier = Modifier.size(36.dp)) {
                    Icon(if (large) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull, stringResource(if (large) R.string.ui_video_smaller else R.string.ui_video_bigger), tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onOpenExternal, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.ui_video_open_youtube), tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.ui_video_close), tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Box(Modifier.fillMaxWidth()) {
                YouTubePlayer(video, onOpenExternal = onOpenExternal, square = true)
            }
        }
    }
}
