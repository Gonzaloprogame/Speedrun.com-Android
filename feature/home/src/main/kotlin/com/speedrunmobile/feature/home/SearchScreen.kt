package com.speedrunmobile.feature.home

import androidx.compose.ui.text.style.TextOverflow
import com.speedrunmobile.core.designsystem.component.FitText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.EmptyState
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.GameDetailRoute
import com.speedrunmobile.core.navigation.UserRoute
import com.speedrunmobile.core.ui.BackButton
import com.speedrunmobile.core.ui.GameListItem
import com.speedrunmobile.core.ui.LoadStateContent
import com.speedrunmobile.core.ui.UserListItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(navigator: AppNavigator, viewModel: SearchViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focus.requestFocus() }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.home_search_title), maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { BackButton(navigator::back) }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text(stringResource(R.string.home_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { viewModel.onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(com.speedrunmobile.core.ui.R.string.ui_clear))
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).focusRequester(focus),
            )
            SecondaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { FitText(stringResource(R.string.home_tab_games)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { FitText(stringResource(R.string.home_tab_runners)) })
            }
            val state = results
            if (state == null) {
                EmptyState(stringResource(R.string.home_search_empty_title), stringResource(R.string.home_search_empty_msg), icon = Icons.Rounded.Search)
            } else {
                LoadStateContent(state, onRetry = { viewModel.retry() }) { data, _ ->
                    LazyColumn(Modifier.fillMaxSize()) {
                        if (tab == 0) {
                            if (data.games.isEmpty()) item { EmptyState(stringResource(com.speedrunmobile.core.ui.R.string.ui_no_results), query) }
                            items(data.games, key = { it.id }) { g -> GameListItem(g, onClick = { navigator.navigate(GameDetailRoute(g.id)) }) }
                        } else {
                            if (data.users.isEmpty()) item { EmptyState(stringResource(com.speedrunmobile.core.ui.R.string.ui_no_results), query) }
                            items(data.users, key = { it.id }) { u -> UserListItem(u, onClick = { navigator.navigate(UserRoute(u.id)) }) }
                        }
                    }
                }
            }
        }
    }
}
