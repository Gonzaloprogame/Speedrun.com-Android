package com.speedrunmobile.feature.games

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.GameDetailRoute
import com.speedrunmobile.core.navigation.GamesRoute

fun NavGraphBuilder.gamesGraph(navigator: AppNavigator) {
    composable<GamesRoute> { GamesCatalogScreen(navigator) }
    composable<GameDetailRoute> { GameDetailScreen(navigator) }
}
