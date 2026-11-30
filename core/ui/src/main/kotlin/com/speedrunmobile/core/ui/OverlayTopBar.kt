package com.speedrunmobile.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow

/** True once the list has scrolled past its hero header. */
@Composable
fun LazyListState.scrolledPastHero(thresholdPx: Int = 280): State<Boolean> = remember(this) {
    derivedStateOf { firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > thresholdPx }
}

/**
 * Top bar drawn over a hero header: fully transparent at the top, solid with title once
 * [scrolled]. Place it after the list inside a Box so it overlays the content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverlayTopBar(
    title: String,
    scrolled: Boolean,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val container by animateColorAsState(if (scrolled) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent, label = "topbar")
    TopAppBar(
        modifier = modifier,
        title = {
            AnimatedVisibility(scrolled, enter = fadeIn(), exit = fadeOut()) {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        navigationIcon = { if (onBack != null) BackButton(onBack) },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = container, scrolledContainerColor = container),
    )
}
