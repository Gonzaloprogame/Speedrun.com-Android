package com.speedrunmobile.feature.runs

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.RunRoute

fun NavGraphBuilder.runsGraph(navigator: AppNavigator) {
    composable<RunRoute> { RunDetailScreen(navigator) }
}
