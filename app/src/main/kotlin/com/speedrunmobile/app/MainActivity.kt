package com.speedrunmobile.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.app.ui.SpeedrunAppUi
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.model.AppLanguage
import com.speedrunmobile.core.ui.input.HardwareKeyDispatcher
import com.speedrunmobile.core.ui.video.LocalInAppVideo
import com.speedrunmobile.core.model.ThemeMode
import com.speedrunmobile.feature.onboarding.OnboardingScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { viewModel.state.value is MainUiState.Loading }
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val prefs = (state as? MainUiState.Ready)?.preferences
            val dark = when (prefs?.themeMode ?: ThemeMode.DARK) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            LaunchedEffect(prefs?.language) {
                prefs?.language?.let(::applyLanguage)
            }
            SpeedrunTheme(darkTheme = dark) {
                when {
                    prefs == null -> Unit // splash screen still visible
                    !prefs.onboardingCompleted -> OnboardingScreen(onOpenUrl = ::openWebLink)
                    else -> CompositionLocalProvider(LocalInAppVideo provides prefs.inAppVideo) { SpeedrunAppUi() }
                }
            }
        }
    }

    /** Physical buttons (volume, headset, Bluetooth remotes) can drive the timer while it is shown. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        HardwareKeyDispatcher.dispatch(event) || super.dispatchKeyEvent(event)

    /** Opens only https links in the browser (used by the introduction). */
    private fun openWebLink(url: String) {
        val uri = Uri.parse(url)
        if (uri.scheme != "https") return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            // No browser available.
        }
    }

    /** Per-app language via AppCompat (backported to API 26+; uses LocaleManager on 33+). */
    private fun applyLanguage(language: AppLanguage) {
        val desired = if (language == AppLanguage.SYSTEM) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(language.tag)
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != desired.toLanguageTags()) {
            AppCompatDelegate.setApplicationLocales(desired)
        }
    }
}
