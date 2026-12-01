package com.speedrunmobile.feature.timer

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.MultiTimerRoute
import com.speedrunmobile.core.navigation.TimerRoute

fun NavGraphBuilder.timerGraph(navigator: AppNavigator) {
    composable<TimerRoute> { TimerScreen(navigator) }
    composable<MultiTimerRoute> { MultiTimerScreen(navigator) }
}
