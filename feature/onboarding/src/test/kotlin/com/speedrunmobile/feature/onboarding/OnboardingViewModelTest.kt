package com.speedrunmobile.feature.onboarding

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.model.AppLanguage
import com.speedrunmobile.core.model.User
import com.speedrunmobile.core.testing.FakePreferencesRepository
import com.speedrunmobile.core.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OnboardingViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val prefs = FakePreferencesRepository()
    private val user = User("u1", "Suigi", null, "", null, null, null, null, null, null, null, null, null, null, null, null)

    @Test fun languageIsPersistedAndExposed() = runTest {
        val vm = OnboardingViewModel(prefs, mockk())
        vm.selectLanguage(AppLanguage.SPANISH)
        assertEquals(AppLanguage.SPANISH, prefs.state.value.language)
        assertEquals(AppLanguage.SPANISH, vm.language.value)
    }

    @Test fun finishMarksOnboardingCompleted() = runTest {
        val vm = OnboardingViewModel(prefs, mockk())
        assertFalse(prefs.state.value.onboardingCompleted)
        vm.finish()
        assertTrue(prefs.state.value.onboardingCompleted)
    }

    @Test fun linkingReportsSuccessAndFailure() = runTest {
        val account = mockk<AccountRepository>()
        coEvery { account.linkWithApiKey("goodkey123") } returns Outcome.Success(user)
        coEvery { account.linkWithApiKey("revokedkey1") } returns Outcome.Failure(AppError.Unauthorized)
        val vm = OnboardingViewModel(prefs, account)
        vm.linkKey("goodkey123")
        assertEquals(LinkState.Linked("Suigi"), vm.link.value)
        vm.linkKey("revokedkey1")
        assertEquals(LinkState.Failed(AppError.Unauthorized), vm.link.value)
        assertFalse(vm.isKeyFormatValid("bad key!"))
        assertTrue(vm.isKeyFormatValid(""))
    }
}
