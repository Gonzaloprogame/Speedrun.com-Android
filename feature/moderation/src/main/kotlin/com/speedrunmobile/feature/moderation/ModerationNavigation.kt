package com.speedrunmobile.feature.moderation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.ModerationRoute
import com.speedrunmobile.core.navigation.ReviewRunRoute

fun NavGraphBuilder.moderationGraph(navigator: AppNavigator) {
    composable<ModerationRoute> { ModerationQueueScreen(navigator) }
    composable<ReviewRunRoute> { ReviewRunScreen(navigator) }
}
