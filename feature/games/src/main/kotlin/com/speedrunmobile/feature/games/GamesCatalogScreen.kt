package com.speedrunmobile.feature.games

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.speedrunmobile.core.designsystem.component.CoverCard
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.designsystem.component.ErrorState
import com.speedrunmobile.core.designsystem.component.SkeletonList
import com.speedrunmobile.core.domain.repository.GameFilter
import com.speedrunmobile.core.domain.repository.GameOrder
import com.speedrunmobile.core.model.Platform
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.GameDetailRoute
import com.speedrunmobile.core.ui.FreshnessBanner
import com.speedrunmobile.core.ui.GameListItem
import com.speedrunmobile.core.ui.LoadMoreFooter
import com.speedrunmobile.core.ui.message
import com.speedrunmobile.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesCatalogScreen(navigator: AppNavigator, viewModel: GamesCatalogViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val selectedSeries by viewModel.selectedSeries.collectAsStateWithLifecycle()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showSeries by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.games_title), style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    IconButton(onClick = { viewModel.loadPlatforms(); showFilters = true }) {
                        Icon(Icons.Rounded.FilterList, contentDescription = stringResource(R.string.games_filters))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query, onValueChange = viewModel::onQueryChange,
                placeholder = { Text(stringResource(R.string.games_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { viewModel.onQueryChange("") }) { Icon(Icons.Rounded.Close, stringResource(UiR.string.ui_clear)) } },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSeries != null,
                        onClick = { viewModel.searchSeries(""); showSeries = true },
                        label = { Text(selectedSeries?.name ?: stringResource(R.string.games_series)) },
                        trailingIcon = if (selectedSeries != null) { { Icon(Icons.Rounded.Close, stringResource(R.string.games_series_clear), Modifier.padding(0.dp)) } } else null,
                    )
                }
                if (filter.platformId != null || filter.releasedYear != null || filter.descending || (filter.orderBy != GameOrder.NAME && filter.orderBy != GameOrder.SIMILARITY)) {
                    item { AssistChip(onClick = { viewModel.applyFilter(GameFilter()) }, label = { Text(stringResource(R.string.games_reset)) }) }
                }
            }
            FreshnessBanner(state.freshness, onRefresh = viewModel::refresh)
            when {
                state.loadingInitial -> SkeletonList(loadingDescription = stringResource(UiR.string.ui_loading))
                state.error != null && state.items.isEmpty() -> ErrorState(
                    stringResource(UiR.string.ui_error_title), state.error!!.message(), stringResource(UiR.string.ui_retry), viewModel::refresh,
                )
                state.items.isEmpty() -> EmptyState(stringResource(UiR.string.ui_no_results), stringResource(R.string.games_empty))
                else -> {
                    val gridState = rememberLazyGridState()
                    val nearEnd by remember {
                        derivedStateOf {
                            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                            gridState.layoutInfo.totalItemsCount > 0 && last >= gridState.layoutInfo.totalItemsCount - 6
                        }
                    }
                    LaunchedEffect(nearEnd) { if (nearEnd) viewModel.loadMore() }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 110.dp),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(state.items, key = { it.id }) { g ->
                            CoverCard(g.name, g.coverUrl, onClick = { navigator.navigate(GameDetailRoute(g.id)) }, width = Dp.Unspecified, subtitle = g.releaseYear?.toString())
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) { LoadMoreFooter(state.loadingMore, state.error, state.endReached, viewModel::loadMore) }
                    }
                }
            }
        }
    }

    if (showFilters) {
        val platforms by viewModel.platforms.collectAsStateWithLifecycle()
        ModalBottomSheet(onDismissRequest = { showFilters = false }) {
            FilterSheet(filter, platforms, onApply = { viewModel.applyFilter(it); showFilters = false })
        }
    }
    if (showSeries) {
        val series by viewModel.series.collectAsStateWithLifecycle()
        var seriesQuery by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showSeries = false }) {
            Column(Modifier.padding(16.dp).heightIn(max = 480.dp)) {
                OutlinedTextField(seriesQuery, { seriesQuery = it.take(60); viewModel.searchSeries(seriesQuery) }, label = { Text(stringResource(R.string.games_series_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyColumn {
                    item {
                        OutlinedButton(onClick = { viewModel.selectSeries(null); showSeries = false }, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(stringResource(R.string.games_series_clear))
                        }
                    }
                    items(series, key = { it.id }) { s ->
                        GameListItem(com.speedrunmobile.core.model.GameSummary(s.id, s.name, s.abbreviation, s.weblink, s.coverUrl), onClick = { viewModel.selectSeries(s); showSeries = false })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(initial: GameFilter, platforms: List<Platform>, onApply: (GameFilter) -> Unit) {
    var platformId by remember { mutableStateOf(initial.platformId) }
    var year by remember { mutableStateOf(initial.releasedYear?.toString().orEmpty()) }
    var order by remember { mutableStateOf(if (initial.orderBy == GameOrder.SIMILARITY) GameOrder.NAME else initial.orderBy) }
    var desc by remember { mutableStateOf(initial.descending) }
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.games_filters), style = MaterialTheme.typography.titleLarge)
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = platforms.firstOrNull { it.id == platformId }?.name ?: stringResource(R.string.games_any_platform),
                onValueChange = {}, readOnly = true, label = { Text(stringResource(R.string.games_platform)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 360.dp)) {
                DropdownMenuItem(text = { Text(stringResource(R.string.games_any_platform)) }, onClick = { platformId = null; expanded = false })
                platforms.forEach { p -> DropdownMenuItem(text = { Text(p.name) }, onClick = { platformId = p.id; expanded = false }) }
            }
        }
        OutlinedTextField(
            value = year, onValueChange = { v -> year = v.filter { it.isDigit() }.take(4) },
            label = { Text(stringResource(R.string.games_release_year)) }, placeholder = { Text(stringResource(R.string.games_any_year), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.games_order), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(GameOrder.NAME to R.string.games_order_name, GameOrder.RELEASED to R.string.games_order_released, GameOrder.CREATED to R.string.games_order_created)
                .forEach { (o, label) -> FilterChip(selected = order == o, onClick = { order = o }, label = { Text(stringResource(label)) }) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.games_descending), Modifier.weight(1f))
            Switch(checked = desc, onCheckedChange = { desc = it })
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onApply(GameFilter()) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.games_reset)) }
            Button(
                onClick = { onApply(GameFilter(platformId = platformId, releasedYear = year.toIntOrNull()?.takeIf { it in 1950..2100 }, orderBy = order, descending = desc)) },
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.games_apply)) }
        }
    }
}
