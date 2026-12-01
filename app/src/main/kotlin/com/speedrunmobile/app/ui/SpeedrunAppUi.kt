package com.speedrunmobile.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.speedrunmobile.app.R
import com.speedrunmobile.core.navigation.GamesRoute
import com.speedrunmobile.core.navigation.HomeRoute
import com.speedrunmobile.core.navigation.LeaderboardsRoute
import com.speedrunmobile.core.navigation.NavControllerNavigator
import com.speedrunmobile.core.navigation.ProfileRoute
import com.speedrunmobile.core.navigation.TimerRoute
import com.speedrunmobile.feature.categories.categoriesGraph
import com.speedrunmobile.feature.competitions.competitionsGraph
import com.speedrunmobile.feature.favorites.favoritesGraph
import com.speedrunmobile.feature.games.gamesGraph
import com.speedrunmobile.feature.home.homeGraph
import com.speedrunmobile.feature.leaderboards.leaderboardsGraph
import com.speedrunmobile.feature.moderation.moderationGraph
import com.speedrunmobile.feature.notifications.notificationsGraph
import com.speedrunmobile.feature.profile.profileGraph
import com.speedrunmobile.feature.runners.runnersGraph
import com.speedrunmobile.feature.runs.runsGraph
import com.speedrunmobile.feature.settings.settingsGraph
import com.speedrunmobile.feature.splits.splitsGraph
import com.speedrunmobile.feature.statistics.statisticsGraph
import com.speedrunmobile.feature.timer.timerGraph
import kotlin.reflect.KClass

private data class TopLevel(
    val route: Any,
    val routeClass: KClass<*>,
    val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val MAX_CONTENT_WIDTH = 840.dp

private val topLevels = listOf(
    TopLevel(HomeRoute, HomeRoute::class, R.string.nav_home, Icons.Outlined.Home, Icons.Rounded.Home),
    TopLevel(GamesRoute, GamesRoute::class, R.string.nav_games, Icons.Outlined.SportsEsports, Icons.Rounded.SportsEsports),
    TopLevel(LeaderboardsRoute, LeaderboardsRoute::class, R.string.nav_leaderboards, Icons.Outlined.Leaderboard, Icons.Rounded.Leaderboard),
    TopLevel(TimerRoute(), TimerRoute::class, R.string.nav_timer, Icons.Outlined.Timer, Icons.Rounded.Timer),
    TopLevel(ProfileRoute, ProfileRoute::class, R.string.nav_profile, Icons.Outlined.Person, Icons.Rounded.Person),
)

/**
 * App shell: bottom navigation on phones, navigation rail on tablets / landscape (>= 600dp).
 */
@Composable
fun SpeedrunAppUi(navController: NavHostController = rememberNavController()) {
    val context = LocalContext.current
    val navigator = remember(navController) { NavControllerNavigator(navController, context.applicationContext) }
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val wide = LocalConfiguration.current.screenWidthDp >= 600

    fun select(item: TopLevel) {
        navController.navigate(item.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val items = topLevels.map { item ->
        NavItem(
            label = stringResource(item.label), icon = item.icon, selectedIcon = item.selectedIcon,
            selected = destination?.hierarchy?.any { it.hasRoute(item.routeClass) } == true,
            onClick = { select(item) },
        )
    }
    // Navigation is only shown on the five top-level destinations; detail screens get the full
    // height (and screens with their own bottom action bar, like run review, don't stack two bars).
    val onTopLevel = destination == null || items.any { it.selected }
    AppScaffold(items = items, showNavigation = onTopLevel, wide = wide) { contentModifier ->
            NavHost(navController = navController, startDestination = HomeRoute, modifier = contentModifier) {
                homeGraph(navigator)
                gamesGraph(navigator)
                categoriesGraph(navigator)
                leaderboardsGraph(navigator)
                runsGraph(navigator)
                runnersGraph(navigator)
                profileGraph(navigator)
                favoritesGraph(navigator)
                settingsGraph(navigator)
                notificationsGraph(navigator)
                timerGraph(navigator)
                splitsGraph(navigator)
                statisticsGraph(navigator)
                competitionsGraph(navigator)
                moderationGraph(navigator)
            }
    }
}

/**
 * Shared shell: floating bottom bar on phones, navigation rail on wide screens (>= 600dp).
 * [content] receives the modifier to apply to the destination container.
 */
@Composable
fun AppScaffold(
    items: List<NavItem>,
    showNavigation: Boolean,
    wide: Boolean,
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = { if (!wide && showNavigation) FloatingNavBar(items) },
    ) { padding ->
        // consumeWindowInsets: inner screens must not add the navigation-bar inset a second time.
        Row(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (wide && showNavigation) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Spacer(Modifier.weight(1f))
                    items.forEach { item ->
                        NavigationRailItem(
                            selected = item.selected,
                            onClick = item.onClick,
                            icon = { Icon(if (item.selected) item.selectedIcon else item.icon, contentDescription = null) },
                            label = { Text(item.label, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            // On tablets the content is centered with a readable maximum width instead of
            // stretching lists, forms and hero headers across the whole landscape screen.
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                content(if (wide) Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxSize() else Modifier.fillMaxSize())
            }
        }
    }
}
