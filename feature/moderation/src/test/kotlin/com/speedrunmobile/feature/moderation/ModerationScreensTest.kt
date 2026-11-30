package com.speedrunmobile.feature.moderation

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.common.Resource
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.GameModerator
import com.speedrunmobile.core.domain.repository.ModeratedGame
import com.speedrunmobile.core.domain.moderation.ReviewAssignment
import com.speedrunmobile.core.domain.repository.ModerationRepository
import com.speedrunmobile.core.model.Page
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.RunStatus
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.model.UserPreferences
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.ReviewRunRoute
import com.speedrunmobile.core.testing.FakePreferencesRepository
import com.speedrunmobile.core.testing.FakeRunRepository
import com.speedrunmobile.core.testing.SampleData
import com.speedrunmobile.core.testing.resource
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private class Nav : AppNavigator {
    val routes = mutableListOf<Any>()
    var backs = 0
    override fun navigate(route: Any) { routes += route }
    override fun back() { backs++ }
    override fun openExternal(url: String) {}
}

private val pending: List<RunDetail> = (0 until 6).map { i ->
    val d = SampleData.runDetail(i, gameIndex = 0)
    d.copy(
        run = d.run.copy(id = "p$i", gameId = "sm64", categoryId = SampleData.categories[i % 2].id, status = RunStatus(RunStatusType.NEW, null, null, null),
            submitted = "2026-11-${10 + i}T10:00:00Z", videoLinks = if (i == 3) emptyList() else d.run.videoLinks),
        category = SampleData.categories[i % 2],
    )
}

private class FakeModeration(var verifyResult: Outcome<Unit> = Outcome.Success(Unit)) : ModerationRepository {
    val verified = mutableListOf<String>()
    val rejected = mutableListOf<Pair<String, String>>()
    override suspend fun getModeratedGames(userId: String, forceRefresh: Boolean): Resource<List<ModeratedGame>> =
        resource(listOf(ModeratedGame(SampleData.summaries[0], "super-moderator"), ModeratedGame(SampleData.summaries[1], "moderator")))
    override suspend fun getPendingRuns(gameId: String, offset: Int, forceRefresh: Boolean): Resource<Page<RunDetail>> =
        resource(Page(if (gameId == "sm64") pending else emptyList(), offset, false))
    override suspend fun getModerators(gameId: String, forceRefresh: Boolean): Resource<List<GameModerator>> =
        resource(listOf(GameModerator(SampleData.users[9].copy(id = "me", name = "Me"), "super-moderator")) + SampleData.users.take(3).map { GameModerator(it, "moderator") })
    override suspend fun getRecentlyReviewed(gameId: String, forceRefresh: Boolean): Resource<List<RunDetail>> = resource(
        listOf(
            pending[0].copy(run = pending[0].run.copy(id = "v1", status = RunStatus(RunStatusType.VERIFIED, "me", "2026-11-29T10:00:00Z", null))),
            pending[1].copy(run = pending[1].run.copy(id = "v2", status = RunStatus(RunStatusType.REJECTED, "u1", null, "Video is private"))),
            pending[2].copy(run = pending[2].run.copy(id = "v3", status = RunStatus(RunStatusType.VERIFIED, "u1", "2026-11-28T10:00:00Z", null))),
        ),
    )
    override suspend fun verifyRun(runId: String, gameId: String): Outcome<Unit> { verified += runId; return verifyResult }
    override suspend fun rejectRun(runId: String, gameId: String, reason: String): Outcome<Unit> { rejected += runId to reason; return Outcome.Success(Unit) }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ModerationScreensTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun account(linked: Boolean) = mockk<AccountRepository> { every { hasApiKey } returns flowOf(linked) }
    private val prefs = FakePreferencesRepository(UserPreferences(linkedUserId = "me", linkedUserName = "Me"))

    @Test fun queueShowsGamesPendingRunsAndFiltersByCategory() {
        val nav = Nav()
        val vm = ModerationQueueViewModel(SavedStateHandle(), account(true), prefs, FakeModeration())
        compose.setContent { SpeedrunTheme { ModerationQueueScreen(nav, vm) } }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("6 pending").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Super moderator").assertIsDisplayed()
        compose.onNodeWithText("No video").assertExists()
        capture("moderation_queue")

        compose.onAllNodesWithText("120 Star")[0].performClick()
        compose.waitForIdle()
        assertEquals(3, vm.queue.value.items.size)

        compose.onAllNodes(hasScrollToNodeAction())[0].performScrollToNode(hasText("16:40.000"))
        compose.onNodeWithText("16:40.000").performClick()
        assertEquals(ReviewRunRoute("p0"), nav.routes.last())

        compose.onNodeWithText("Celeste").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Queue is clear!").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun pendingRunsAreSplitAmongModeratorsAndReviewedShowExaminer() {
        val vm = ModerationQueueViewModel(SavedStateHandle(), account(true), prefs, FakeModeration())
        compose.setContent { SpeedrunTheme { ModerationQueueScreen(Nav(), vm) } }
        compose.waitUntil(5_000) { vm.assignment.value.size == 6 }
        val expected = ReviewAssignment.assign(pending.map { it.run.id }, listOf("me", "u0", "u1", "u2"))
        assertEquals(expected, vm.assignment.value)
        val mine = expected.count { it.value == "me" }
        compose.onNodeWithText("Assigned to me ($mine)").performClick()
        compose.waitForIdle()
        assertEquals(mine, vm.queue.value.items.size)
        capture("moderation_assigned")
        compose.onNodeWithText("Everyone").performClick()
        compose.onNodeWithText("Reviewed").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Verified by you").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Rejected by Weegee").assertExists()
        capture("moderation_reviewed")
    }

    @Test fun queueAsksToLinkAccountWithoutKey() {
        val vm = ModerationQueueViewModel(SavedStateHandle(), account(false), prefs, FakeModeration())
        compose.setContent { SpeedrunTheme { ModerationQueueScreen(Nav(), vm) } }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Link your account to moderate").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun reviewVm(mod: FakeModeration) = ReviewRunViewModel(
        SavedStateHandle(mapOf("runId" to "p0")), FakeRunRepository(pending), mod, prefs,
    )

    @Test fun verifyRequiresConfirmationThenShowsResult() {
        val mod = FakeModeration()
        val vm = reviewVm(mod)
        compose.setContent { SpeedrunTheme { ReviewRunScreen(Nav(), vm) } }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Verify").fetchSemanticsNodes().isNotEmpty() }
        capture("moderation_review")
        compose.onNodeWithText("Verify").performClick()
        compose.onNodeWithText("Verify this run?").assertIsDisplayed()
        assertEquals(0, mod.verified.size)
        compose.onAllNodesWithText("Verify").let { it[it.fetchSemanticsNodes().size - 1].performClick() }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Run verified").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(listOf("p0"), mod.verified)
    }

    @Test fun rejectNeedsReasonAndSendsIt() {
        val mod = FakeModeration()
        val vm = reviewVm(mod)
        compose.setContent { SpeedrunTheme { ReviewRunScreen(Nav(), vm) } }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Reject").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Reject").performClick()
        compose.onNodeWithText("Reject this run").assertIsDisplayed()
        val submit = compose.onAllNodes(hasText("Reject") and hasClickAction()).let { it[it.fetchSemanticsNodes().size - 1] }
        submit.assertIsNotEnabled()
        compose.onNodeWithText("The video is missing, private or unavailable.").performClick()
        capture("moderation_reject")
        submit.assertIsEnabled()
        submit.performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Run rejected").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(listOf("p0" to "The video is missing, private or unavailable."), mod.rejected)
    }

    @Test fun forbiddenErrorIsExplained() {
        val vm = reviewVm(FakeModeration(verifyResult = Outcome.Failure(AppError.Unauthorized)))
        compose.setContent { SpeedrunTheme { ReviewRunScreen(Nav(), vm) } }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Verify").fetchSemanticsNodes().isNotEmpty() }
        vm.verify()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("speedrun.com refused the change", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        File("build/outputs/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
