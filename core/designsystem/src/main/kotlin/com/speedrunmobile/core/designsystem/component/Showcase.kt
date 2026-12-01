package com.speedrunmobile.core.designsystem.component

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles

/** Soft brand glows painted behind content (top-start violet, end teal). */
fun Modifier.brandGlow(primary: Color = Brand.Violet, secondary: Color = Brand.Teal, intensity: Float = 0.22f): Modifier = drawBehind {
    drawCircle(
        Brush.radialGradient(listOf(primary.copy(alpha = intensity), Color.Transparent), center = Offset(size.width * 0.1f, size.height * 0.05f), radius = size.maxDimension * 0.65f),
        radius = size.maxDimension * 0.65f, center = Offset(size.width * 0.1f, size.height * 0.05f),
    )
    drawCircle(
        Brush.radialGradient(listOf(secondary.copy(alpha = intensity * 0.7f), Color.Transparent), center = Offset(size.width * 0.95f, size.height * 0.35f), radius = size.maxDimension * 0.5f),
        radius = size.maxDimension * 0.5f, center = Offset(size.width * 0.95f, size.height * 0.35f),
    )
}

/**
 * Backdrop for hero headers: the cover image blurred (Android 12+; older versions get a dimmed
 * image) faded into the background, with brand glows. Place header content in [content].
 */
@Composable
fun HeroBackdrop(
    imageUrl: String?,
    seed: String,
    modifier: Modifier = Modifier,
    height: Dp = 260.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val bg = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxWidth().height(height)) {
        RemoteImage(
            imageUrl, contentDescription = null, placeholderSeed = seed, shape = RoundedCornerShape(0.dp), showInitials = false,
            modifier = Modifier.fillMaxSize()
                .graphicsLayer { alpha = if (Build.VERSION.SDK_INT >= 31) 0.75f else 0.35f; scaleX = 1.2f; scaleY = 1.2f }
                .blur(28.dp),
        )
        Box(Modifier.fillMaxSize().brandGlow(intensity = 0.28f))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to bg.copy(alpha = 0.25f), 0.55f to bg.copy(alpha = 0.7f), 1f to bg)))
        content()
    }
}

/** Large cover card for carousels: image with bottom scrim and title over it. */
@Composable
fun CoverCard(
    title: String,
    coverUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 128.dp,
    subtitle: String? = null,
    badge: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    // With large system fonts the caption takes more room: one line and initials higher up.
    val largeFont = LocalDensity.current.fontScale > 1.3f
    Column((if (width != Dp.Unspecified) modifier.width(width) else modifier).pressScale(interaction)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.75f).clip(MaterialTheme.shapes.large)
                .border(1.dp, Color.White.copy(alpha = 0.08f), MaterialTheme.shapes.large)
                .clickable(interaction, androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) {},
        ) {
            RemoteImage(coverUrl, contentDescription = title, placeholderSeed = title, shape = RoundedCornerShape(0.dp), initialsBias = if (largeFont) -0.75f else -0.45f, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))))
            if (badge != null) GlassPill(badge, Modifier.align(Alignment.TopStart).padding(8.dp))
            Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = if (largeFont) 1 else 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
            }
        }
    }
}

data class PodiumEntry(val place: Int, val name: String, val time: String, val avatarUrl: String?, val onClick: () -> Unit)

/** Top-3 podium: 2nd, 1st, 3rd with metallic pedestals of different heights. */
@Composable
fun Podium(entries: List<PodiumEntry>, modifier: Modifier = Modifier) {
    val byPlace = entries.sortedBy { it.place }
    val order = listOfNotNull(byPlace.getOrNull(1), byPlace.getOrNull(0), byPlace.getOrNull(2))
    Row(modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        order.forEach { e ->
            val rank = byPlace.indexOf(e)
            val (pedestal, brush) = when (rank) {
                0 -> 112.dp to Brand.goldGradient
                1 -> 84.dp to Brand.silverGradient
                else -> 66.dp to Brand.bronzeGradient
            }
            val interaction = remember { MutableInteractionSource() }
            Column(
                Modifier.weight(1f).pressScale(interaction).clickable(interaction, null, role = Role.Button, onClick = e.onClick),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val avatar = if (rank == 0) 64.dp else 52.dp
                Box(Modifier.size(avatar + 6.dp).clip(CircleShape).background(brush), contentAlignment = Alignment.Center) {
                    RemoteImage(e.avatarUrl, contentDescription = e.name, placeholderSeed = e.name, shape = CircleShape, modifier = Modifier.size(avatar))
                }
                Spacer(Modifier.height(6.dp))
                Text(e.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                Text(e.time, style = TimerTextStyles.Small.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().height(pedestal)
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                        .background(brush)
                        .drawBehind { drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f)))) },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(
                        e.place.toString(), modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.displaySmall, color = Color(0xFF1B1300).copy(alpha = 0.75f),
                    )
                }
            }
        }
    }
}

/** Thin progress bar made of one cell per segment; completed cells use the brand gradient. */
@Composable
fun SegmentProgress(total: Int, completed: Int, modifier: Modifier = Modifier, goldIndices: Set<Int> = emptySet()) {
    if (total <= 0) return
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(modifier.fillMaxWidth().height(6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(total) { i ->
            val done = i < completed
            Box(
                Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(3.dp))
                    .background(
                        when {
                            done && i in goldIndices -> Brand.goldGradient
                            done -> Brand.primaryGradient
                            else -> Brush.linearGradient(listOf(track, track))
                        },
                    ),
            )
        }
    }
}

/** Circular progress ring with a gradient stroke (e.g. challenge progress). */
@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier, size: Dp = 56.dp, stroke: Dp = 6.dp, content: @Composable BoxScope.() -> Unit = {}) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(700), label = "ring")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(
        modifier.size(size).drawBehind {
            val s = stroke.toPx()
            drawArc(track, 0f, 360f, false, topLeft = Offset(s / 2, s / 2), size = androidx.compose.ui.geometry.Size(this.size.width - s, this.size.height - s), style = androidx.compose.ui.graphics.drawscope.Stroke(s))
            drawArc(
                Brush.sweepGradient(listOf(Brand.Violet, Brand.Teal, Brand.Violet)), -90f, 360f * animated, false,
                topLeft = Offset(s / 2, s / 2), size = androidx.compose.ui.geometry.Size(this.size.width - s, this.size.height - s),
                style = androidx.compose.ui.graphics.drawscope.Stroke(s, cap = StrokeCap.Round),
            )
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}
