package com.speedrunmobile.feature.games

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.ErrorState
import com.speedrunmobile.core.designsystem.component.GradientIcon
import com.speedrunmobile.core.designsystem.component.HeroBackdrop
import com.speedrunmobile.core.designsystem.component.InfoRow
import com.speedrunmobile.core.designsystem.component.Overline
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SkeletonList
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.component.StatTile
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.model.Category
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.Variable
import com.speedrunmobile.core.model.VariableScope
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.CategoryRoute
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.navigation.ModerationRoute
import com.speedrunmobile.core.designsystem.component.GradientButton
import androidx.compose.ui.graphics.Brush
import com.speedrunmobile.core.ui.FavoriteIconButton
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.LeaderboardRow
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.OverlayTopBar
import com.speedrunmobile.core.ui.label
import com.speedrunmobile.core.ui.message
import com.speedrunmobile.core.ui.playerNames
import com.speedrunmobile.core.ui.scrolledPastHero
import com.speedrunmobile.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(navigator: AppNavigator, viewModel: GameDetailViewModel = hiltViewModel(), initialTab: Int = 0) {
    val state by viewModel.game.collectAsStateWithLifecycle()
    val favorite by viewModel.favorite.collectAsStateWithLifecycle()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val canModerate by viewModel.canModerate.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    var levelSheet by rememberSaveable { mutableStateOf<String?>(null) }
    val game = (state as? LoadState.Content)?.data
    val listState = rememberLazyListState()
    val scrolled by listState.scrolledPastHero()
    LaunchedEffect(tab) { if (tab == 4) viewModel.loadRecords() }

    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Box(Modifier.fillMaxSize()) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            when (val s = state) {
                LoadState.Loading -> item { SkeletonList(loadingDescription = stringResource(UiR.string.ui_loading), modifier = Modifier.padding(top = 80.dp)) }
                is LoadState.Error -> item {
                    ErrorState(stringResource(UiR.string.ui_error_title), s.error.message(), stringResource(UiR.string.ui_retry), viewModel::refresh, Modifier.padding(top = 80.dp))
                }
                is LoadState.Content -> {
                    val g = s.data
                    item { GameHero(g) }
                    if (canModerate) {
                        item {
                            GradientButton(
                                stringResource(R.string.games_review_pending), { navigator.navigate(ModerationRoute(g.id)) },
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), icon = Icons.Rounded.Shield,
                                brush = Brush.linearGradient(listOf(Color(0xFF16A34A), Brand.Teal)),
                            )
                        }
                    }
                    item { FreshnessBanner(s.freshness, onRefresh = viewModel::refresh) }
                    item {
                        val tabs = listOf(R.string.games_tab_overview, R.string.games_tab_categories, R.string.games_tab_levels, R.string.games_tab_variables, R.string.games_tab_records)
                        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 16.dp, containerColor = Color.Transparent, divider = {}) {
                            tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(stringResource(t), style = MaterialTheme.typography.titleSmall, maxLines = 1, softWrap = false) }) }
                        }
                    }
                    when (tab) {
                        0 -> overviewItems(g, navigator)
                        1 -> categoryItems(g, navigator)
                        2 -> levelItems(g) { levelSheet = it }
                        3 -> variableItems(g)
                        4 -> recordItems(g, records, navigator) { viewModel.loadRecords(true) }
                    }
                }
            }
        }
        OverlayTopBar(game?.name.orEmpty(), scrolled, navigator::back) {
            if (game != null) {
                IconButton(onClick = viewModel::toggleFollow) {
                    Icon(
                        if (favorite?.followed == true) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                        contentDescription = stringResource(if (favorite?.followed == true) UiR.string.ui_following else UiR.string.ui_follow),
                        tint = if (favorite?.followed == true) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                    )
                }
                FavoriteIconButton(favorite != null, viewModel::toggleFavorite)
                IconButton(onClick = { navigator.openExternal(game.weblink) }) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = stringResource(UiR.string.ui_open_in_browser))
                }
            }
        }
    } }

    val level = game?.levels?.firstOrNull { it.id == levelSheet }
    if (game != null && level != null) {
        ModalBottomSheet(onDismissRequest = { levelSheet = null }) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
                Text(level.name, style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.games_choose_category), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                game.levelCategories.forEach { c ->
                    NavRow(c.name, null) { levelSheet = null; navigator.navigate(LeaderboardRoute(game.id, c.id, level.id)) }
                }
                level.rules?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.games_rules), style = MaterialTheme.typography.titleSmall)
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun GameHero(g: Game) {
    Column {
        HeroBackdrop(g.coverUrl, g.name, height = 300.dp) {
            Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.Bottom) {
                RemoteImage(
                    g.coverUrl, contentDescription = g.name, placeholderSeed = g.name, shape = MaterialTheme.shapes.large,
                    modifier = Modifier.size(width = 112.dp, height = 150.dp).border(1.dp, Color.White.copy(alpha = 0.2f), MaterialTheme.shapes.large),
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Overline(listOfNotNull(g.releaseYear?.toString(), g.abbreviation).joinToString(" · "))
                    Text(g.name, style = MaterialTheme.typography.headlineMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    g.japaneseName?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill(g.ruleset.defaultTime.label(), MaterialTheme.colorScheme.secondary)
                        if (g.ruleset.requireVideo) Pill(stringResource(R.string.games_require_video), MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(g.fullGameCategories.size.toString(), stringResource(R.string.games_stat_categories), Modifier.weight(1f), accent = Brand.Violet, icon = Icons.Rounded.Category)
            StatTile(g.levels.size.toString(), stringResource(R.string.games_stat_levels), Modifier.weight(1f), accent = Brand.Teal, icon = Icons.Rounded.Map)
            StatTile(g.moderators.size.toString(), stringResource(R.string.games_stat_mods), Modifier.weight(1f), accent = Brand.Pink, icon = Icons.Rounded.Shield)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.overviewItems(g: Game, navigator: AppNavigator) {
    item {
        val yes = stringResource(R.string.games_yes)
        val no = stringResource(R.string.games_no)
        fun b(v: Boolean) = if (v) yes else no
        SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            g.releaseDate?.let { InfoRow(stringResource(R.string.games_released), it) }
            g.created?.let { InfoRow(stringResource(R.string.games_added), it.take(10)) }
            InfoRow(stringResource(R.string.games_default_timing), g.ruleset.defaultTime.label())
            InfoRow(stringResource(R.string.games_timing), g.ruleset.runTimes.map { it.label() }.joinToString().ifBlank { "—" })
            InfoRow(stringResource(R.string.games_milliseconds), b(g.ruleset.showMilliseconds))
            InfoRow(stringResource(R.string.games_require_verification), b(g.ruleset.requireVerification))
            InfoRow(stringResource(R.string.games_require_video), b(g.ruleset.requireVideo))
            InfoRow(stringResource(R.string.games_emulators), b(g.ruleset.emulatorsAllowed))
        }
    }
    if (g.platforms.isNotEmpty()) item {
        SectionHeader(stringResource(R.string.games_platforms))
        FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { g.platforms.forEach { Pill(it.name, MaterialTheme.colorScheme.primary, Modifier.padding(bottom = 6.dp)) } }
    }
    if (g.regions.isNotEmpty()) item {
        SectionHeader(stringResource(R.string.games_regions))
        FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { g.regions.forEach { Pill(it.name, MaterialTheme.colorScheme.secondary, Modifier.padding(bottom = 6.dp)) } }
    }
    item {
        SrCard(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GradientIcon(Icons.Rounded.MenuBook, Brand.primaryGradient, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.games_resources), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.games_resources_msg), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row {
                TextButton(onClick = { navigator.openExternal(g.weblink) }) { Text(stringResource(UiR.string.ui_open_in_browser)) }
                g.discordUrl?.let { url ->
                    TextButton(onClick = { navigator.openExternal(url) }) {
                        Icon(Icons.Rounded.Forum, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.games_discord))
                    }
                }
            }
        }
    }
}

private fun LazyListScope.categoryItems(g: Game, navigator: AppNavigator) {
    item { SectionHeader(stringResource(R.string.games_full_game)) }
    items(g.fullGameCategories.filter { !it.miscellaneous }, key = { "c" + it.id }) { CategoryItem(it, g.id, navigator) }
    val misc = g.fullGameCategories.filter { it.miscellaneous }
    if (misc.isNotEmpty()) {
        item { SectionHeader(stringResource(R.string.games_misc)) }
        items(misc, key = { "m" + it.id }) { CategoryItem(it, g.id, navigator) }
    }
    if (g.levelCategories.isNotEmpty()) {
        item { SectionHeader(stringResource(R.string.games_individual_levels)) }
        items(g.levelCategories, key = { "l" + it.id }) { c ->
            Text(c.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun CategoryItem(c: Category, gameId: String, navigator: AppNavigator) {
    SrCard(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        onClick = { navigator.navigate(LeaderboardRoute(gameId, c.id)) },
        contentPadding = PaddingValues(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GradientIcon(Icons.Rounded.SportsEsports, Brand.gradientFor(c.name), size = 34.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.titleMedium)
                playersLabel(c)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            IconButton(onClick = { navigator.navigate(CategoryRoute(gameId, c.id)) }) {
                Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.games_category_info), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun playersLabel(c: Category): String? {
    val v = c.playersValue ?: return null
    if (v <= 1) return null
    return if (c.playersType == "up-to") stringResource(R.string.games_players_up_to, v) else stringResource(R.string.games_players_exactly, v)
}

@Composable
private fun NavRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun LazyListScope.levelItems(g: Game, onSelect: (String) -> Unit) {
    if (g.levels.isEmpty()) {
        item { EmptyState(stringResource(R.string.games_tab_levels), stringResource(R.string.games_no_levels)) }
        return
    }
    items(g.levels, key = { "lv" + it.id }) { level ->
        SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), onClick = { onSelect(level.id) }, contentPadding = PaddingValues(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GradientIcon(Icons.Rounded.Map, Brand.gradientFor(level.name), size = 34.dp)
                Spacer(Modifier.width(12.dp))
                Text(level.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun LazyListScope.variableItems(g: Game) {
    if (g.variables.isEmpty()) {
        item { EmptyState(stringResource(R.string.games_tab_variables), stringResource(R.string.games_no_variables)) }
        return
    }
    items(g.variables, key = { "v" + it.id }) { VariableCard(it, g) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VariableCard(v: Variable, g: Game) {
    SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(v.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (v.isSubcategory) Pill(stringResource(R.string.games_subcategory), MaterialTheme.colorScheme.primary)
            if (v.mandatory) { Spacer(Modifier.width(4.dp)); Pill(stringResource(R.string.games_mandatory), MaterialTheme.colorScheme.tertiary) }
        }
        val scope = when (v.scope) {
            VariableScope.GLOBAL -> stringResource(R.string.games_scope_global)
            VariableScope.FULL_GAME -> stringResource(R.string.games_scope_full_game)
            VariableScope.ALL_LEVELS -> stringResource(R.string.games_scope_all_levels)
            VariableScope.SINGLE_LEVEL -> stringResource(R.string.games_scope_single_level) + (g.levels.firstOrNull { it.id == v.scopeLevelId }?.let { ": ${it.name}" } ?: "")
        }
        val category = v.categoryId?.let { id -> g.categories.firstOrNull { it.id == id }?.name }
        Text(listOfNotNull(scope, category).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            v.values.forEach { value -> SuggestionChip(onClick = {}, label = { Text(value.label + if (value.id == v.defaultValueId) " ★" else "") }) }
        }
    }
}

private fun LazyListScope.recordItems(g: Game, records: LoadState<List<Leaderboard>>?, navigator: AppNavigator, onRetry: () -> Unit) {
    when (records) {
        null, LoadState.Loading -> item { SkeletonList(rows = 4, loadingDescription = stringResource(UiR.string.ui_loading)) }
        is LoadState.Error -> item { ErrorState(stringResource(UiR.string.ui_error_title), records.error.message(), stringResource(UiR.string.ui_retry), onRetry) }
        is LoadState.Content -> {
            val boards = records.data.filter { it.entries.isNotEmpty() }
            if (boards.isEmpty()) item { EmptyState(stringResource(R.string.games_tab_records), stringResource(R.string.games_no_records)) }
            boards.forEach { board ->
                val name = board.category?.name ?: g.categories.firstOrNull { it.id == board.categoryId }?.name ?: board.categoryId
                item(key = "r" + board.categoryId + board.levelId + board.appliedValues) {
                    SrCard(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                        onClick = { navigator.navigate(LeaderboardRoute(g.id, board.categoryId, board.levelId)) },
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        Overline(name, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                        board.entries.forEach { e ->
                            LeaderboardRow(
                                place = e.place, run = e.run, playerNames = e.run.playerNames(board.players),
                                timing = board.timing, showMillis = g.ruleset.showMilliseconds, subtitle = e.run.date,
                                onClick = { navigator.navigate(LeaderboardRoute(g.id, board.categoryId, board.levelId)) },
                            )
                        }
                    }
                }
            }
        }
    }
}
