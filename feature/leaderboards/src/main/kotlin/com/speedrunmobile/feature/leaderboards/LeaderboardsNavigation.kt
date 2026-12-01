package com.speedrunmobile.feature.leaderboards

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.LeaderboardRoute
import com.speedrunmobile.core.navigation.LeaderboardsRoute

fun NavGraphBuilder.leaderboardsGraph(navigator: AppNavigator) {
    composable<LeaderboardsRoute> { LeaderboardsHomeScreen(navigator) }
    composable<LeaderboardRoute> { LeaderboardScreen(navigator) }
}
