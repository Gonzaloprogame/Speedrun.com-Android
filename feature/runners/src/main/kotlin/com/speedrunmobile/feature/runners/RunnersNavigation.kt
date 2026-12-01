package com.speedrunmobile.feature.runners

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.UserRoute
import com.speedrunmobile.core.navigation.UserSearchRoute

fun NavGraphBuilder.runnersGraph(navigator: AppNavigator) {
    composable<UserSearchRoute> { UserSearchScreen(navigator) }
    composable<UserRoute> { UserProfileScreen(navigator) }
}
