package com.speedrunmobile.feature.onboarding

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.model.AppLanguage
import com.speedrunmobile.core.model.User
import com.speedrunmobile.core.testing.FakePreferencesRepository
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OnboardingScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val prefs = FakePreferencesRepository()
    private val opened = mutableListOf<String>()
    private val account = mockk<AccountRepository> {
        coEvery { linkWithApiKey("myapikey12345") } returns Outcome.Success(
            User("u1", "Suigi", null, "", null, null, null, null, null, null, null, null, null, null, null, null),
        )
    }

    private fun show(): OnboardingViewModel {
        val vm = OnboardingViewModel(prefs, account)
        compose.setContent { SpeedrunTheme { OnboardingScreen(onOpenUrl = { opened += it }, viewModel = vm) } }
        return vm
    }

    @Test fun fullFlowChoosesLanguageLinksAccountAndFinishes() {
        show()
        compose.onNodeWithText("Choose your language").assertIsDisplayed()
        capture("onboarding_1_welcome")
        compose.onNodeWithText("Español").performClick()
        compose.waitForIdle()
        assertEquals(AppLanguage.SPANISH, prefs.state.value.language)

        compose.onNodeWithText("Next").performClick(); compose.waitForIdle()
        compose.onNodeWithText("Official speedrun.com data").assertIsDisplayed()
        capture("onboarding_2_explore")

        compose.onNodeWithText("Next").performClick(); compose.waitForIdle()
        compose.onNodeWithText("Practice like a pro").assertIsDisplayed()
        capture("onboarding_3_toolkit")

        compose.onNodeWithText("Next").performClick(); compose.waitForIdle()
        compose.onNodeWithText("Link your account").assertIsDisplayed()
        capture("onboarding_4_login")

        compose.onNodeWithText("Get my API key").performClick()
        assertEquals(listOf(SPEEDRUN_API_AUTH_URL), opened)

        compose.onNodeWithText("API key").performTextInput("myapikey12345")
        compose.onNodeWithText("Link").performClick()
        compose.waitUntil(3_000) { runCatching { compose.onNodeWithText("Linked as Suigi").assertExists() }.isSuccess }
        compose.onNodeWithText("Start exploring").performClick()
        compose.waitForIdle()
        assertTrue(prefs.state.value.onboardingCompleted)
    }

    @Test fun skipJumpsToLoginAndLaterFinishes() {
        show()
        compose.onNodeWithText("Next").performClick(); compose.waitForIdle()
        compose.onNodeWithText("Skip").performClick(); compose.waitForIdle()
        compose.onNodeWithText("Link your account").assertIsDisplayed()
        compose.onNodeWithText("Maybe later").performClick()
        compose.waitForIdle()
        assertTrue(prefs.state.value.onboardingCompleted)
    }

    @Test
    @Config(qualifiers = "es-w411dp-h891dp-xxhdpi")
    fun spanishWelcome() {
        show()
        compose.onNodeWithText("Elige tu idioma").assertIsDisplayed()
        capture("onboarding_1_welcome_es")
        compose.onNodeWithText("Siguiente").performClick(); compose.waitForIdle()
        compose.onNodeWithText("Saltar").performClick(); compose.waitForIdle()
        compose.onNodeWithText("Vincula tu cuenta").assertIsDisplayed()
        capture("onboarding_4_login_es")
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        File("build/outputs/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
