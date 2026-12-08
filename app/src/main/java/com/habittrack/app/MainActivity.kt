package com.habittrack.app

import android.graphics.Color
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.UiModeManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.viewModels
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.habittrack.app.viewmodel.HabitViewModel
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittrack.app.data.ThemeMode
import com.habittrack.app.ui.components.LocalLumenHaptics
import com.habittrack.app.ui.components.LumenHaptics
import com.habittrack.app.ui.screens.HabitListScreen
import com.habittrack.app.ui.theme.HabitTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as HabitTrackApp).settings
        // Same instance HabitListScreen gets from viewModel(): hold the splash only until the
        // first habit state arrives (capped so it never blocks noticeably).
        val vm: HabitViewModel by viewModels { HabitViewModel.Factory }
        val start = SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            settings.hasCompletedOnboarding.value && vm.uiState.value.isLoading && SystemClock.uptimeMillis() - start < 600
        }
        splashScreen.setOnExitAnimationListener { provider ->
            val view = provider.view
            val icon: View = provider.iconView
            AnimatorSet().apply {
                playTogether(
                    ObjectAnimator.ofFloat(icon, View.SCALE_X, 1f, 1.08f),
                    ObjectAnimator.ofFloat(icon, View.SCALE_Y, 1f, 1.08f),
                    ObjectAnimator.ofFloat(view, View.ALPHA, 1f, 0f),
                )
                duration = 280
                interpolator = AccelerateDecelerateInterpolator()
                doOnEnd { provider.remove() }
                start()
            }
        }
        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Keep status/navigation bar icons legible when the app theme overrides the system.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { darkTheme },
                )
                onDispose {}
            }
            // Tell the system the app's own Light/Dark choice so the next launch's splash
            // already matches it (Android 12+); uiMode config changes are handled in place.
            DisposableEffect(themeMode) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    getSystemService(UiModeManager::class.java)?.setApplicationNightMode(
                        when (themeMode) {
                            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                        }
                    )
                }
                onDispose {}
            }
            val onboarded by settings.hasCompletedOnboarding.collectAsStateWithLifecycle()
            val context = androidx.compose.ui.platform.LocalContext.current
            val haptics = androidx.compose.runtime.remember { LumenHaptics(context.applicationContext) { settings.hapticStyle.value } }
            // Also route stray Compose HapticFeedback calls through the user's chosen style.
            val composeHaptics = androidx.compose.runtime.remember(haptics) {
                object : androidx.compose.ui.hapticfeedback.HapticFeedback {
                    override fun performHapticFeedback(hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType) {
                        if (hapticFeedbackType == androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) haptics.heavy() else haptics.tick()
                    }
                }
            }
            androidx.compose.runtime.CompositionLocalProvider(
                LocalLumenHaptics provides haptics,
                androidx.compose.ui.platform.LocalHapticFeedback provides composeHaptics,
            ) {
            HabitTrackTheme(darkTheme = darkTheme) {
                androidx.compose.animation.Crossfade(onboarded, animationSpec = androidx.compose.animation.core.tween(450), label = "route") { done: Boolean ->
                    if (done) HabitListScreen(vm)
                    else com.habittrack.app.ui.screens.OnboardingScreen(onFinish = { settings.setOnboardingDone(true) })
                }
            }
            }
        }
    }

    private companion object {
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
