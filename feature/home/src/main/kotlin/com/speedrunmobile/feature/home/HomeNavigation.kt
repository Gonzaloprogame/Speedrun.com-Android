package com.speedrunmobile.feature.home

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.HomeRoute
import com.speedrunmobile.core.navigation.SearchRoute

fun NavGraphBuilder.homeGraph(navigator: AppNavigator) {
    composable<HomeRoute> { HomeScreen(navigator) }
    composable<SearchRoute> { SearchScreen(navigator) }
}
