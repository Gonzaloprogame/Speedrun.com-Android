package com.speedrunmobile.feature.categories

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.CategoryRoute

fun NavGraphBuilder.categoriesGraph(navigator: AppNavigator) {
    composable<CategoryRoute> { CategoryScreen(navigator) }
}
