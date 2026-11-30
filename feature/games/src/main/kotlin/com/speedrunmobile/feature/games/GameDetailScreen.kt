package com.speedrunmobile.feature.games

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.InfoRow
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.model.Category
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.Level
import com.speedrunmobile.core.model.Variable
import com.speedrunmobile.core.model.VariableScope
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.CategoryRoute
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.ui.BackButton
import com.speedrunmobile.core.ui.FavoriteIconButton
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.LeaderboardRow
import com.speedrunmobile.core.ui.LoadStateContent
import com.speedrunmobile.core.ui.label
import com.speedrunmobile.core.ui.playerNames
import com.speedrunmobile.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(navigator: AppNavigator, viewModel: GameDetailViewModel = hiltViewModel()) {
    val state by viewModel.game.collectAsStateWithLifecycle()
    val favorite by viewModel.favorite.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val game = (state as? com.speedrunmobile.core.ui.LoadState.Content)?.data

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(game?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton(navigator::back) },
                actions = {
                    if (game != null) {
                        IconButton(onClick = viewModel::toggleFollow) {
                            Icon(
                                if (favorite?.followed == true) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                                contentDescription = stringResource(if (favorite?.followed == true) UiR.string.ui_following else UiR.string.ui_follow),
                            )
                        }
                        FavoriteIconButton(favorite != null, viewModel::toggleFavorite)
                        IconButton(onClick = { navigator.openExternal(game.weblink) }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = stringResource(UiR.string.ui_open_in_browser))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            LoadStateContent(state, onRetry = viewModel::refresh) { g, freshness ->
                Column(Modifier.fillMaxSize()) {
                    GameHeader(g)
                    FreshnessBanner(freshness, onRefresh = viewModel::refresh)
                    val tabs = listOf(R.string.games_tab_overview, R.string.games_tab_categories, R.string.games_tab_levels, R.string.games_tab_variables, R.string.games_tab_records)
                    ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
                        tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(stringResource(t)) }) }
                    }
                    when (tab) {
                        0 -> OverviewTab(g, navigator)
                        1 -> CategoriesTab(g, navigator)
                        2 -> LevelsTab(g, navigator)
                        3 -> VariablesTab(g)
                        4 -> RecordsTab(g, viewModel, navigator)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameHeader(g: Game) {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        RemoteImage(g.coverUrl, contentDescription = g.name, modifier = Modifier.size(width = 84.dp, height = 112.dp), shape = MaterialTheme.shapes.medium)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(g.name, style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            g.japaneseName?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(Modifier.height(6.dp))
            Text(
                listOfNotNull(g.releaseYear?.toString(), g.platforms.take(3).joinToString { it.name }.ifBlank { null }).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Pill(g.ruleset.defaultTime.label(), MaterialTheme.colorScheme.secondary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewTab(g: Game, navigator: AppNavigator) {
    val yes = stringResource(R.string.games_yes)
    val no = stringResource(R.string.games_no)
    fun b(v: Boolean) = if (v) yes else no
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SrCard(Modifier.fillMaxWidth()) {
                g.releaseDate?.let { InfoRow(stringResource(R.string.games_released), it) }
                g.created?.let { InfoRow(stringResource(R.string.games_added), it.take(10)) }
                InfoRow(stringResource(R.string.games_moderators), g.moderators.size.toString())
                InfoRow(stringResource(R.string.games_default_timing), g.ruleset.defaultTime.label())
                InfoRow(stringResource(R.string.games_timing), g.ruleset.runTimes.map { it.label() }.joinToString().ifBlank { "—" })
                InfoRow(stringResource(R.string.games_milliseconds), b(g.ruleset.showMilliseconds))
                InfoRow(stringResource(R.string.games_require_verification), b(g.ruleset.requireVerification))
                InfoRow(stringResource(R.string.games_require_video), b(g.ruleset.requireVideo))
                InfoRow(stringResource(R.string.games_emulators), b(g.ruleset.emulatorsAllowed))
            }
        }
        if (g.platforms.isNotEmpty()) item {
            Text(stringResource(R.string.games_platforms), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { g.platforms.forEach { SuggestionChip(onClick = {}, label = { Text(it.name) }) } }
        }
        if (g.regions.isNotEmpty()) item {
            Text(stringResource(R.string.games_regions), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { g.regions.forEach { SuggestionChip(onClick = {}, label = { Text(it.name) }) } }
        }
        item {
            SrCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MenuBook, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.games_resources), style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.games_resources_msg), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun CategoriesTab(g: Game, navigator: AppNavigator) {
    val fullGame = g.fullGameCategories
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { SectionHeader(stringResource(R.string.games_full_game)) }
        items(fullGame.filter { !it.miscellaneous }, key = { it.id }) { CategoryItem(it, g.id, navigator) }
        val misc = fullGame.filter { it.miscellaneous }
        if (misc.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.games_misc)) }
            items(misc, key = { it.id }) { CategoryItem(it, g.id, navigator) }
        }
        if (g.levelCategories.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.games_individual_levels)) }
            items(g.levelCategories, key = { it.id }) { c ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(c.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.games_tab_levels), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CategoryItem(c: Category, gameId: String, navigator: AppNavigator) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { navigator.navigate(LeaderboardRoute(gameId, c.id)) }.padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(c.name, style = MaterialTheme.typography.bodyLarge)
            playersLabel(c)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        IconButton(onClick = { navigator.navigate(CategoryRoute(gameId, c.id)) }) {
            Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.games_category_info))
        }
    }
}

@Composable
private fun playersLabel(c: Category): String? {
    val v = c.playersValue ?: return null
    if (v <= 1) return null
    return if (c.playersType == "up-to") stringResource(R.string.games_players_up_to, v) else stringResource(R.string.games_players_exactly, v)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LevelsTab(g: Game, navigator: AppNavigator) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    if (g.levels.isEmpty()) {
        EmptyState(stringResource(R.string.games_tab_levels), stringResource(R.string.games_no_levels))
        return
    }
    LazyColumn {
        items(g.levels, key = { it.id }) { level ->
            Text(
                level.name, style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { selected = level.id }.padding(horizontal = 16.dp, vertical = 14.dp),
            )
            HorizontalDivider()
        }
    }
    val level: Level? = g.levels.firstOrNull { it.id == selected }
    if (level != null) {
        ModalBottomSheet(onDismissRequest = { selected = null }) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
                Text(level.name, style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.games_choose_category), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                g.levelCategories.forEach { c ->
                    TextButton(onClick = { selected = null; navigator.navigate(LeaderboardRoute(g.id, c.id, level.id)) }) { Text(c.name) }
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
private fun VariablesTab(g: Game) {
    if (g.variables.isEmpty()) {
        EmptyState(stringResource(R.string.games_tab_variables), stringResource(R.string.games_no_variables))
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(g.variables, key = { it.id }) { VariableCard(it, g) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VariableCard(v: Variable, g: Game) {
    SrCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(v.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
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

@Composable
private fun RecordsTab(g: Game, viewModel: GameDetailViewModel, navigator: AppNavigator) {
    val records by viewModel.records.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadRecords() }
    val state = records ?: return
    LoadStateContent(state, onRetry = { viewModel.loadRecords(true) }) { boards, freshness ->
        LazyColumn {
            item { FreshnessBanner(freshness) }
            if (boards.none { it.entries.isNotEmpty() }) item { EmptyState(stringResource(R.string.games_tab_records), stringResource(R.string.games_no_records)) }
            boards.filter { it.entries.isNotEmpty() }.forEach { board ->
                val name = board.category?.name ?: g.categories.firstOrNull { it.id == board.categoryId }?.name ?: board.categoryId
                item(key = board.categoryId + board.levelId + board.appliedValues) {
                    SectionHeader(name)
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
