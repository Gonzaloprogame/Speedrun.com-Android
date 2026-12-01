package com.speedrunmobile.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.designsystem.theme.OverlineStyle
import com.speedrunmobile.core.designsystem.theme.SpaceGrotesk
import com.speedrunmobile.core.designsystem.theme.Spacing
import com.speedrunmobile.core.designsystem.theme.glassBorder
import com.speedrunmobile.core.designsystem.theme.initialsOf

/** Scales content down slightly while pressed, for tactile feedback. */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(stiffness = 600f), label = "pressScale")
    return this.scale(scale)
}

/** Glass card: tonal surface, light-catching gradient border and press animation when clickable. */
@Composable
fun SrCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.lg),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    border: Brush? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val interaction = remember { MutableInteractionSource() }
    val borderBrush = border ?: glassBorder()
    Column(
        modifier
            .then(if (onClick != null) Modifier.pressScale(interaction) else Modifier)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderBrush, shape)
            .then(if (onClick != null) Modifier.clickable(interaction, androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    subtitle: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.sm, top = Spacing.lg, bottom = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = 4.dp, height = if (subtitle != null) 34.dp else 20.dp).clip(RoundedCornerShape(2.dp)).background(Brand.primaryGradient))
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() }, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel, style = MaterialTheme.typography.labelLarge) }
        }
    }
}

/** Uppercase overline label with brand color. */
@Composable
fun Overline(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.secondary) {
    Text(text.uppercase(), style = OverlineStyle, color = color, modifier = modifier, maxLines = 1)
}

/** Placeholder block with a moving highlight (shimmer). */
@Composable
fun SkeletonBox(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.small) {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "shimmerProgress")
    BoxWithConstraints(modifier.clip(shape)) {
        val width = with(LocalDensity.current) { maxWidth.toPx().coerceAtLeast(1f) }
        val x = -width + progress * width * 3
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(base, highlight, base), start = Offset(x, 0f), end = Offset(x + width, 0f)),
            ),
        )
    }
}

@Composable
fun SkeletonList(rows: Int = 8, modifier: Modifier = Modifier, loadingDescription: String) {
    Column(
        modifier.fillMaxWidth().padding(Spacing.lg).semantics { contentDescription = loadingDescription },
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        SkeletonBox(Modifier.fillMaxWidth().height(150.dp), shape = MaterialTheme.shapes.large)
        repeat(rows) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkeletonBox(Modifier.size(width = 44.dp, height = 56.dp), shape = MaterialTheme.shapes.small)
                Spacer(Modifier.width(Spacing.md))
                Column(Modifier.weight(1f)) {
                    SkeletonBox(Modifier.fillMaxWidth(0.7f).height(14.dp))
                    Spacer(Modifier.height(8.dp))
                    SkeletonBox(Modifier.fillMaxWidth(0.4f).height(12.dp))
                }
                SkeletonBox(Modifier.size(width = 64.dp, height = 16.dp))
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.SportsEsports,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().padding(Spacing.xxl), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.size(112.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Brand.Violet.copy(alpha = 0.30f), Color.Transparent))))
            Box(
                Modifier.size(68.dp).clip(RoundedCornerShape(22.dp)).background(Brand.primaryGradient),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp)) }
        }
        Spacer(Modifier.height(Spacing.md))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.xs))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.lg))
            GradientButton(actionLabel, onAction)
        }
    }
}

@Composable
fun ErrorState(
    title: String,
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.CloudOff,
) {
    Column(modifier.fillMaxWidth().padding(Spacing.xxl), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(68.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.errorContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(34.dp)) }
        Spacer(Modifier.height(Spacing.md))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.xs))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.lg))
        OutlinedButton(onClick = onRetry) { Text(retryLabel) }
    }
}

@Composable
fun FullScreenCenter(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

/** Gradient placeholder with initials, used when there is no image or it cannot be loaded. */
@Composable
fun InitialsPlaceholder(seed: String, modifier: Modifier = Modifier, showInitials: Boolean = true, verticalBias: Float = 0f) {
    BoxWithConstraints(modifier.background(Brand.gradientFor(seed)), contentAlignment = androidx.compose.ui.BiasAlignment(0f, verticalBias)) {
        if (!showInitials) return@BoxWithConstraints
        val size = (minOf(maxWidth, maxHeight).value * 0.36f).coerceIn(10f, 64f)
        // Sized from the box (dp), not scaled by the user's font size: the initials are
        // decorative and must always fit inside their avatar/cover.
        val fontSize = with(LocalDensity.current) { size.dp.toSp() }
        Text(
            initialsOf(seed), color = Color.White.copy(alpha = 0.92f),
            fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = fontSize, maxLines = 1, softWrap = false,
        )
    }
}

/**
 * Network image (Coil). While loading or on error it shows an [InitialsPlaceholder] derived from
 * [placeholderSeed]. Images remain © their owners and are loaded from their original URLs.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderSeed: String? = null,
    showInitials: Boolean = true,
    initialsBias: Float = 0f,
) {
    val seed = placeholderSeed ?: contentDescription ?: url ?: "?"
    Box(modifier.clip(shape), contentAlignment = Alignment.Center) {
        if (url.isNullOrBlank()) {
            if (placeholderSeed != null || contentDescription != null) InitialsPlaceholder(seed, Modifier.fillMaxSize(), showInitials, initialsBias)
            else Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.SportsEsports, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            SubcomposeAsyncImage(
                model = url, contentDescription = contentDescription, contentScale = contentScale, modifier = Modifier.fillMaxSize(),
                loading = { InitialsPlaceholder(seed, Modifier.fillMaxSize(), showInitials, initialsBias) },
                error = { InitialsPlaceholder(seed, Modifier.fillMaxSize(), showInitials, initialsBias) },
            )
        }
    }
}

/** Rank badge: metallic gradient medals for the podium, tonal circle otherwise. */
@Composable
fun PlaceBadge(place: Int, modifier: Modifier = Modifier, size: Dp = 34.dp) {
    val medal = when (place) {
        1 -> Brand.goldGradient
        2 -> Brand.silverGradient
        3 -> Brand.bronzeGradient
        else -> null
    }
    Box(
        modifier.size(size).clip(CircleShape)
            .background(medal ?: Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.surfaceContainerHigh))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (place > 0) place.toString() else "–",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = (size.value * 0.4f).sp),
            fontWeight = FontWeight.Bold,
            color = if (medal != null) Color(0xFF1B1300) else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/** Small colored label, e.g. "Verified", "Local", "Cached". */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Surface(modifier = modifier, color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
        }
    }
}

/** Translucent pill for use on top of images/gradients. */
@Composable
fun GlassPill(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
    }
}

/** Label/value pair for metadata grids. */
@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.45f))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.55f),
            textAlign = TextAlign.End,
        )
    }
}

/** Big number with caption, optional icon and an accent line. */
@Composable
fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    icon: ImageVector? = null,
) {
    SrCard(modifier, contentPadding = PaddingValues(Spacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(8.dp))
            }
            FitText(value, style = MaterialTheme.typography.titleLarge, color = accent, minFontSize = 12.sp)
        }
        Spacer(Modifier.height(2.dp))
        // One line that shrinks: long single words ("Moderadores", "Finalización") must never
        // be broken in the middle on narrow tiles.
        FitText(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, minFontSize = 8.sp)
    }
}

/** Primary call to action with the brand gradient. */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    brush: Brush = Brand.primaryGradient,
    height: Dp = 52.dp,
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.large
    Box(
        modifier.pressScale(interaction).height(height).clip(shape)
            .background(if (enabled) brush else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.surfaceContainerHigh)))
            .clickable(interaction, androidx.compose.material3.ripple(color = Color.White), enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (height < 52.dp) Spacing.md else Spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
            }
            FitText(text, style = textStyle, color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, minFontSize = 10.sp)
        }
    }
}

/** Rounded square with a gradient and a white icon (quick actions, list leading icons). */
@Composable
fun GradientIcon(icon: ImageVector, brush: Brush, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(modifier.size(size).clip(RoundedCornerShape(size * 0.32f)).background(brush), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.5f))
    }
}

/** Keeps the old Button import used by callers that want the default M3 button. */
@Composable
fun SrButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) = Button(onClick = onClick, modifier = modifier) { Text(text) }

