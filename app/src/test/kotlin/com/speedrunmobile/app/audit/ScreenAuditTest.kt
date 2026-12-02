package com.speedrunmobile.app.audit

import androidx.compose.foundation.layout.Box
import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.Density
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.speedrunmobile.app.R
import com.speedrunmobile.app.ui.AppScaffold
import com.speedrunmobile.app.ui.NavItem
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.model.AlertType
import com.speedrunmobile.core.model.Challenge
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.HistoryItem
import com.speedrunmobile.core.model.HistoryType
import com.speedrunmobile.core.model.UserPreferences
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.testing.FakeAccountRepository
import com.speedrunmobile.core.testing.FakeAlertRepository
import com.speedrunmobile.core.testing.FakeCacheRepository
import com.speedrunmobile.core.testing.FakeChallengeRepository
import com.speedrunmobile.core.testing.FakeFavoritesRepository
import com.speedrunmobile.core.testing.FakeGameRepository
import com.speedrunmobile.core.testing.FakeHistoryRepository
import com.speedrunmobile.core.testing.FakeLeaderboardRepository
import com.speedrunmobile.core.testing.FakeModerationRepository
import com.speedrunmobile.core.testing.FakeMonotonicClock
import com.speedrunmobile.core.testing.FakePreferencesRepository
import com.speedrunmobile.core.testing.FakeRaceRepository
import com.speedrunmobile.core.testing.FakeRunRepository
import com.speedrunmobile.core.testing.FakeSplitsRepository
import com.speedrunmobile.core.testing.FakeTimerSessionRepository
import com.speedrunmobile.core.testing.FakeUserRepository
import com.speedrunmobile.core.testing.FakeWallClock
import com.speedrunmobile.core.testing.SampleData
import com.speedrunmobile.core.testing.attempts
import com.speedrunmobile.core.testing.splitSet
import com.speedrunmobile.feature.categories.CategoryScreen
import com.speedrunmobile.feature.categories.CategoryViewModel
import com.speedrunmobile.feature.competitions.CompetitionsScreen
import com.speedrunmobile.feature.competitions.CompetitionsViewModel
import com.speedrunmobile.feature.competitions.RaceResultScreen
import com.speedrunmobile.feature.competitions.RaceResultViewModel
import com.speedrunmobile.feature.favorites.FavoritesScreen
import com.speedrunmobile.feature.favorites.FavoritesViewModel
import com.speedrunmobile.feature.games.GameDetailScreen
import com.speedrunmobile.feature.games.GameDetailViewModel
import com.speedrunmobile.feature.games.GamesCatalogScreen
import com.speedrunmobile.feature.games.GamesCatalogViewModel
import com.speedrunmobile.feature.home.HomeScreen
import com.speedrunmobile.feature.home.HomeViewModel
import com.speedrunmobile.feature.home.SearchScreen
import com.speedrunmobile.feature.home.SearchViewModel
import com.speedrunmobile.feature.leaderboards.LeaderboardScreen
import com.speedrunmobile.feature.leaderboards.LeaderboardViewModel
import com.speedrunmobile.feature.leaderboards.LeaderboardsHomeScreen
import com.speedrunmobile.feature.leaderboards.LeaderboardsHomeViewModel
import com.speedrunmobile.feature.moderation.ModerationQueueScreen
import com.speedrunmobile.feature.moderation.ModerationQueueViewModel
import com.speedrunmobile.feature.moderation.ModerationTab
import com.speedrunmobile.feature.moderation.ReviewRunScreen
import com.speedrunmobile.feature.moderation.ReviewRunViewModel
import com.speedrunmobile.feature.notifications.AlertNotifier
import com.speedrunmobile.feature.notifications.FollowWorkScheduler
import com.speedrunmobile.feature.notifications.NotificationsScreen
import com.speedrunmobile.feature.notifications.NotificationsViewModel
import com.speedrunmobile.feature.onboarding.OnboardingScreen
import com.speedrunmobile.feature.onboarding.OnboardingViewModel
import com.speedrunmobile.feature.profile.ProfileScreen
import com.speedrunmobile.feature.profile.ProfileViewModel
import com.speedrunmobile.feature.runners.UserProfileScreen
import com.speedrunmobile.feature.runners.UserProfileViewModel
import com.speedrunmobile.feature.runners.UserSearchScreen
import com.speedrunmobile.feature.runners.UserSearchViewModel
import com.speedrunmobile.feature.runs.RunDetailScreen
import com.speedrunmobile.feature.runs.RunDetailViewModel
import com.speedrunmobile.feature.settings.SettingsScreen
import com.speedrunmobile.feature.settings.SettingsViewModel
import com.speedrunmobile.feature.splits.SplitEditorScreen
import com.speedrunmobile.feature.splits.SplitEditorViewModel
import com.speedrunmobile.feature.splits.SplitsListScreen
import com.speedrunmobile.feature.splits.SplitsListViewModel
import com.speedrunmobile.feature.statistics.SplitStatsScreen
import com.speedrunmobile.feature.statistics.SplitStatsViewModel
import com.speedrunmobile.feature.statistics.StatisticsScreen
import com.speedrunmobile.feature.statistics.StatisticsOverviewViewModel
import com.speedrunmobile.feature.timer.MultiTimerScreen
import com.speedrunmobile.feature.timer.MultiTimerViewModel
import com.speedrunmobile.feature.timer.TimerScreen
import com.speedrunmobile.feature.timer.TimerViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.util.concurrent.TimeUnit

/** Rendering configuration of the audit. */
data class AuditConfig(
    val qualifiers: String,
    val dark: Boolean,
    val fontScale: Float,
    val onlyScreens: Set<String>? = null,
    /** Google Play screenshots: fictional demo data, opt-in with -PstoreAssets=true. */
    val store: Boolean = false,
)

private val STORE_PHONE = setOf("onboarding", "home", "leaderboard", "game_detail", "timer_finished", "split_stats", "multitimer_race", "moderation_queue")
private val STORE_TABLET = setOf("home", "leaderboard", "game_detail", "timer_finished")
/** Promo video: the timer at successive moments of a run, plus light-theme shots. */
private val VIDEO_TIMER = (0..6).map { "timer_seq_$it" }.toSet()

private val CORE = setOf("home", "games", "game_detail", "leaderboard", "run_detail", "timer_finished", "settings", "profile_linked", "onboarding", "moderation_review")

val AUDIT_CONFIGS = linkedMapOf(
    "1_dark_en" to AuditConfig("en-w411dp-h891dp-xxhdpi", dark = true, fontScale = 1f),
    "2_es_small_font130" to AuditConfig("es-w360dp-h640dp-xhdpi", dark = true, fontScale = 1.3f),
    "3_light_es" to AuditConfig("es-w411dp-h891dp-xxhdpi", dark = false, fontScale = 1f),
    "4_tablet_land" to AuditConfig("en-w1280dp-h800dp-land-xhdpi", dark = true, fontScale = 1f, onlyScreens = CORE),
    "5_font200" to AuditConfig("en-w411dp-h891dp-xxhdpi", dark = true, fontScale = 2f, onlyScreens = CORE),
    "store_phone_es" to AuditConfig("es-w360dp-h720dp-xxhdpi", dark = true, fontScale = 1f, onlyScreens = STORE_PHONE, store = true),
    "store_phone_en" to AuditConfig("en-w360dp-h720dp-xxhdpi", dark = true, fontScale = 1f, onlyScreens = STORE_PHONE, store = true),
    "store_tablet_es" to AuditConfig("es-w960dp-h600dp-land-xhdpi", dark = true, fontScale = 1f, onlyScreens = STORE_TABLET, store = true),
    "store_tablet_en" to AuditConfig("en-w960dp-h600dp-land-xhdpi", dark = true, fontScale = 1f, onlyScreens = STORE_TABLET, store = true),
    "video_timer_es" to AuditConfig("es-w360dp-h720dp-xxhdpi", dark = true, fontScale = 1f, onlyScreens = VIDEO_TIMER, store = true),
    "video_extra_es" to AuditConfig("es-w360dp-h720dp-xxhdpi", dark = true, fontScale = 1f, onlyScreens = setOf("moderation_review", "run_detail"), store = true),
    "video_light_es" to AuditConfig("es-w360dp-h720dp-xxhdpi", dark = false, fontScale = 1f, onlyScreens = setOf("home", "leaderboard", "timer_finished"), store = true),
)

private class Nav : AppNavigator {
    override fun navigate(route: Any) {}
    override fun back() {}
    override fun openExternal(url: String) {}
}

/**
 * Visual audit: renders every screen of the app with production composables and fake data in
 * several stress configurations (Spanish, small phone + large font, light theme, tablet,
 * 200% font) and writes PNGs to app/build/outputs/audit/<config>/<screen>.png for review.
 * Opt-in because it is slow: ./gradlew :app:testDebugUnitTest -PuiAudit=true --tests '*ScreenAudit*'
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenAuditTest(private val screen: String, private val configName: String) {

    companion object {
        val SCREENS = listOf(
            "onboarding", "onboarding_login", "home", "search", "games", "game_detail", "game_detail_categories", "category",
            "leaderboards_home", "leaderboard", "run_detail", "user_search", "user_profile", "profile", "profile_linked",
            "favorites", "settings", "notifications", "timer_idle", "timer_finished", "timer_video", "multitimer_setup", "multitimer_race",
            "splits", "split_editor", "statistics", "split_stats", "competitions", "race_result",
            "moderation_queue", "moderation_reviewed", "moderation_review",
        )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{1}-{0}")
        fun params(): List<Array<Any>> = AUDIT_CONFIGS.flatMap { (name, cfg) ->
            (cfg.onlyScreens?.toList() ?: SCREENS).map { arrayOf<Any>(it, name) }
        }
    }

    @get:Rule val compose = createEmptyComposeRule()

    private val clock = FakeMonotonicClock()
    private val wall = FakeWallClock(1_764_600_000_000L)

    @Test fun capture() {
        val cfg = AUDIT_CONFIGS.getValue(configName)
        if (cfg.store) assumeTrue("Store assets disabled (use -PstoreAssets=true)", System.getProperty("storeAssets") == "true")
        else assumeTrue("UI audit disabled (use -PuiAudit=true)", System.getProperty("uiAudit") == "true")
        SampleData.demo = cfg.store
        try { render(cfg) } finally { SampleData.demo = false }
    }

    private fun render(cfg: AuditConfig) {
        RuntimeEnvironment.setQualifiers(cfg.qualifiers)
        val context = ApplicationProvider.getApplicationContext<Application>()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val built = buildScreen(screen, context)
        val content = if (usesShell || screen.startsWith("onboarding")) built else detailShell(built)
        val needsManualClock = screen == "multitimer_race" || screen.startsWith("timer_seq_")
        if (needsManualClock) compose.mainClock.autoAdvance = false
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, cfg.fontScale)) {
                        SpeedrunTheme(darkTheme = cfg.dark) { content() }
                    }
                }
            }
            settle(needsManualClock)
            scenario.onActivity { activity ->
                val view = activity.window.decorView
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(android.graphics.Canvas(bitmap))
                File(if (cfg.store) "build/outputs/store/$configName" else "build/outputs/audit/$configName").apply { mkdirs() }.resolve("$screen.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }

    private fun settle(manual: Boolean) {
        repeat(6) {
            ShadowLooper.idleMainLooper(250, TimeUnit.MILLISECONDS)
            if (manual) compose.mainClock.advanceTimeBy(100) else compose.waitForIdle()
        }
    }

    // ---------------------------------------------------------------- screens

    /** True when the screen was wrapped in the top-level shell (with navigation). */
    private var usesShell = false

    /** Detail screens: same shell as the app but without navigation (max width on tablets). */
    private fun detailShell(body: @Composable () -> Unit): @Composable () -> Unit = {
        AppScaffold(emptyList(), showNavigation = false, wide = LocalConfiguration.current.screenWidthDp >= 600) { m -> Box(m) { body() } }
    }

    private fun shell(selected: Int, body: @Composable () -> Unit): @Composable () -> Unit {
      usesShell = true
      return {
        val labels = listOf(R.string.nav_home, R.string.nav_games, R.string.nav_leaderboards, R.string.nav_timer, R.string.nav_profile)
            .map { androidx.compose.ui.res.stringResource(it) }
        val icons = listOf(
            Icons.Outlined.Home to Icons.Rounded.Home, Icons.Outlined.SportsEsports to Icons.Rounded.SportsEsports,
            Icons.Outlined.Leaderboard to Icons.Rounded.Leaderboard, Icons.Outlined.Timer to Icons.Rounded.Timer,
            Icons.Outlined.Person to Icons.Rounded.Person,
        )
        val items = labels.mapIndexed { i, l -> NavItem(l, icons[i].first, icons[i].second, i == selected) {} }
        AppScaffold(items, showNavigation = true, wide = LocalConfiguration.current.screenWidthDp >= 600) { m -> Box(m) { body() } }
      }
    }

    private fun prefs(linked: Boolean = false) = FakePreferencesRepository(
        UserPreferences(linkedUserId = if (linked) "me" else null, linkedUserName = if (linked) SampleData.users[0].name else null, notificationsEnabled = true),
    )

    private fun games() = FakeGameRepository(mapOf("sm64" to SampleData.game)).apply {
        extraSummaries = SampleData.summaries
        records = listOf(SampleData.leaderboard(), SampleData.leaderboard().copy(categoryId = "c120", category = SampleData.categories[0]))
    }

    private fun favorites() = FakeFavoritesRepository().also {
        runBlocking {
            val g = SampleData.game.name
            val c = SampleData.categories
            val u = SampleData.users
            it.add(Favorite(FavoriteType.GAME, "celeste", SampleData.summaries[1].name, "2018", null, "celeste", null, true, 0))
            it.add(Favorite(FavoriteType.CATEGORY, "c70", "$g · ${c[1].name}", g, null, "sm64", null, true, 1))
            it.add(Favorite(FavoriteType.USER, "u1", u[1].name, "Japan", null, null, null, false, 2))
            it.add(Favorite(FavoriteType.RUN, "feed0", "$g · ${c[0].name} · 16:40.000", u[0].name, null, "sm64", null, true, 3))
        }
    }

    private fun history() = FakeHistoryRepository().also {
        runBlocking {
            it.record(HistoryItem(HistoryType.GAME, "hk", SampleData.summaries[2].name, "2017", null, "hk", viewedAtMillis = 1_764_500_000_000L))
            it.record(HistoryItem(HistoryType.RUN, "feed1", "${SampleData.summaries[1].name} · ${SampleData.categories[1].name} · 28:51.337", SampleData.users[1].name, null, "celeste", viewedAtMillis = 1_764_400_000_000L))
        }
    }

    private fun splits(withSet: Boolean = true) = FakeSplitsRepository().also { repo ->
        if (withSet) runBlocking {
            val id = repo.save(SampleData.splitSet().copy(id = 0, segments = SampleData.splitSet().segments.map { it.copy(id = 0) }))
            val saved = repo.getSplitSet(id)!!
            SampleData.attempts().forEach { a ->
                repo.attempts.value = repo.attempts.value + a.copy(splitSetId = id, segmentTimes = a.segmentTimes.mapIndexed { i, st -> st.copy(segmentId = saved.segments[i].id) })
            }
            repo.save(saved.copy(name = "${SampleData.summaries[1].name} Any% — practice", gameName = SampleData.summaries[1].name, categoryName = "Any%", id = 0, segments = saved.segments.take(3).map { it.copy(id = 0) }, attemptCount = 3))
        }
    }

    private fun handle(vararg pairs: Pair<String, Any?>) = SavedStateHandle(mapOf(*pairs))

    @Suppress("LongMethod", "CyclomaticComplexMethod")
    private fun buildScreen(name: String, context: Application): @Composable () -> Unit {
        val nav = Nav()
        val scope = CoroutineScope(Dispatchers.Unconfined)
        return when (name) {
            "onboarding" -> { val vm = OnboardingViewModel(prefs(), FakeAccountRepository()); { OnboardingScreen({}, vm) } }
            "onboarding_login" -> { val vm = OnboardingViewModel(prefs(), FakeAccountRepository()); { OnboardingScreen({}, vm, initialPage = 3) } }
            "home" -> {
                val alerts = FakeAlertRepository().also { runBlocking { it.add(AlertType.NEW_RECORD, "SM64", "x", null, null, null, null) } }
                val vm = HomeViewModel(FakeRunRepository(), games(), FakeLeaderboardRepository { SampleData.leaderboard() }, favorites(), history(), alerts)
                shell(0) { HomeScreen(nav, vm) }
            }
            "search" -> { val vm = SearchViewModel(handle("query" to "super"), games(), FakeUserRepository()); { SearchScreen(nav, vm) } }
            "games" -> { val vm = GamesCatalogViewModel(games()); shell(1) { GamesCatalogScreen(nav, vm) } }
            "game_detail" -> { val vm = GameDetailViewModel(handle("gameId" to "sm64"), games(), favorites(), history(), wall, prefs(linked = true).also { runBlocking { it.setLinkedUser("m1", "Me") } }); { GameDetailScreen(nav, vm) } }
            "game_detail_categories" -> { val vm = GameDetailViewModel(handle("gameId" to "sm64"), games(), favorites(), history(), wall, prefs()); { GameDetailScreen(nav, vm, initialTab = 1) } }
            "category" -> { val vm = CategoryViewModel(handle("gameId" to "sm64", "categoryId" to "c70"), games(), favorites(), wall); { CategoryScreen(nav, vm) } }
            "leaderboards_home" -> { val vm = LeaderboardsHomeViewModel(games(), favorites(), history()); shell(2) { LeaderboardsHomeScreen(nav, vm) } }
            "leaderboard" -> {
                val vm = LeaderboardViewModel(handle("gameId" to "sm64", "categoryId" to "c70"), games(), FakeLeaderboardRepository { SampleData.leaderboard(it.variableValues) }, favorites(), history(), wall)
                ;{ LeaderboardScreen(nav, vm) }
            }
            "run_detail" -> { val vm = RunDetailViewModel(handle("runId" to "feed5"), FakeRunRepository(), favorites(), history(), wall); { RunDetailScreen(nav, vm) } }
            "user_search" -> { val vm = UserSearchViewModel(FakeUserRepository()).also { it.onQuery("e") }; { UserSearchScreen(nav, vm) } }
            "user_profile" -> { val vm = UserProfileViewModel(handle("userId" to "u5"), FakeUserRepository(), FakeRunRepository(), favorites(), history(), wall); { UserProfileScreen(nav, vm) } }
            "profile" -> { val vm = ProfileViewModel(FakeAccountRepository(linked = false), FakeUserRepository(), favorites(), history()); shell(4) { ProfileScreen(nav, vm) } }
            "profile_linked" -> { val vm = ProfileViewModel(FakeAccountRepository(linked = true), FakeUserRepository(), favorites(), history()); shell(4) { ProfileScreen(nav, vm) } }
            "favorites" -> { val vm = FavoritesViewModel(favorites()); { FavoritesScreen(nav, vm) } }
            "settings" -> { val vm = SettingsViewModel(prefs(linked = true), FakeAccountRepository(linked = true), FakeCacheRepository(), history()); { SettingsScreen(nav, vm) } }
            "notifications" -> {
                val alerts = FakeAlertRepository().also {
                    runBlocking {
                        it.add(AlertType.NEW_RECORD, "Super Mario 64 · 70 Star", "Suigi · 46:11.000", "r1", "sm64", "c70", null)
                        it.add(AlertType.NEW_RUN, "Weegee", "Celeste · Any% · 26:03.120 (#4)", "r2", "celeste", null, "u1")
                        it.add(AlertType.GAME_UPDATE, "Hollow Knight", "+3", null, "hk", null, null)
                    }
                }
                val vm = NotificationsViewModel(alerts, FakeAccountRepository(linked = true), FollowWorkScheduler(context), AlertNotifier(context))
                ;{ NotificationsScreen(nav, vm) }
            }
            "timer_idle", "timer_finished" -> {
                val repo = splits()
                val vm = TimerViewModel(handle("splitSetId" to 1L), repo, FakeTimerSessionRepository(), FakeChallengeRepository(), clock, wall, prefs(), scope)
                ShadowLooper.idleMainLooper()
                if (name == "timer_finished") {
                    vm.primary(); listOf(57.0, 90.0, 74.0, 73.0, 120.0).forEach { clock.advanceSeconds(it); vm.primary() }
                }
                shell(3) { TimerScreen(nav, vm) }
            }
            "timer_seq_0", "timer_seq_1", "timer_seq_2", "timer_seq_3", "timer_seq_4", "timer_seq_5", "timer_seq_6" -> {
                // k = 0 idle, 1..5 running after k-1 splits, 6 finished.
                val k = name.removePrefix("timer_seq_").toInt()
                val vm = TimerViewModel(handle("splitSetId" to 1L), splits(), FakeTimerSessionRepository(), FakeChallengeRepository(), clock, wall, prefs(), scope)
                ShadowLooper.idleMainLooper()
                val segments = listOf(57.0, 90.0, 74.0, 73.0, 120.0)
                val partial = listOf(0.0, 21.4, 6.2, 13.5, 39.8, 86.1, 0.0)
                if (k > 0) {
                    vm.primary()
                    segments.take((k - 1).coerceAtMost(5) + if (k == 6) 1 else 0).forEach { clock.advanceSeconds(it); vm.primary() }
                    if (k < 6) clock.advanceSeconds(partial[k])
                }
                shell(3) { TimerScreen(nav, vm) }
            }
            "timer_video" -> {
                val vm = TimerViewModel(
                    handle("splitSetId" to 1L, "videoUrl" to "https://youtu.be/dQw4w9WgXcQ?t=95"), splits(), FakeTimerSessionRepository(), FakeChallengeRepository(),
                    clock, wall, FakePreferencesRepository(UserPreferences(timerHardwareKeys = true)), scope,
                )
                ShadowLooper.idleMainLooper()
                shell(3) { TimerScreen(nav, vm) }
            }
            "multitimer_setup" -> { val vm = MultiTimerViewModel(FakeRaceRepository(), splits(), clock, wall).also { it.setPlayers(3) }; { MultiTimerScreen(nav, vm) } }
            "multitimer_race" -> {
                val vm = MultiTimerViewModel(FakeRaceRepository(), splits(), clock, wall).also {
                    it.setPlayers(4)
                    if (SampleData.demo) listOf("Nova", "Kairo", "Mika", "Juno").forEachIndexed { i, n -> it.setPlayerName(i, n) }
                    else it.setPlayerName(3, "ExtremelyLongPlayerName")
                    it.setSegmentCount(3); it.start { i -> "Player $i" }
                    clock.advanceSeconds(65.0); it.split(0); it.split(1); clock.advanceSeconds(12.0); it.forfeit(2)
                }
                ;{ MultiTimerScreen(nav, vm) }
            }
            "splits" -> { val vm = SplitsListViewModel(context, splits(), wall); { SplitsListScreen(nav, vm) } }
            "split_editor" -> { val vm = SplitEditorViewModel(handle("splitSetId" to 1L), splits(), wall); { SplitEditorScreen(nav, vm) } }
            "statistics" -> { val vm = StatisticsOverviewViewModel(splits(), FakeAccountRepository(linked = true), FakeUserRepository()); { StatisticsScreen(nav, vm) } }
            "split_stats" -> { val vm = SplitStatsViewModel(handle("splitSetId" to 1L), splits()); { SplitStatsScreen(nav, vm) } }
            "competitions" -> {
                val challenges = FakeChallengeRepository().also {
                    runBlocking {
                        it.save(Challenge(0, "Sub 5:00 in 16 Star", 1, "Super Mario 64", "16 Star", 300_000_000_000L, 1_766_000_000_000L, 0, null, 309_000_000_000L))
                        it.save(Challenge(0, "Celeste sub 30", null, "Celeste", "Any%", 1_800_000_000_000L, null, 0, 1_764_000_000_000L, 1_790_000_000_000L))
                    }
                }
                val vm = CompetitionsViewModel(challenges, FakeRaceRepository(), splits(), wall)
                ;{ CompetitionsScreen(nav, vm) }
            }
            "race_result" -> { val vm = RaceResultViewModel(handle("raceId" to 1L), FakeRaceRepository()); { RaceResultScreen(nav, vm) } }
            "moderation_queue", "moderation_reviewed" -> {
                val vm = ModerationQueueViewModel(handle("gameId" to null), FakeAccountRepository(linked = true), prefs(linked = true), FakeModerationRepository())
                if (name == "moderation_reviewed") vm.selectTab(ModerationTab.REVIEWED)
                ;{ ModerationQueueScreen(nav, vm) }
            }
            "moderation_review" -> {
                val mod = FakeModerationRepository()
                val vm = ReviewRunViewModel(handle("runId" to "p0"), FakeRunRepository(mod.pending), mod, prefs(linked = true))
                ;{ ReviewRunScreen(nav, vm) }
            }
            else -> error("Unknown screen $name")
        }
    }
}
