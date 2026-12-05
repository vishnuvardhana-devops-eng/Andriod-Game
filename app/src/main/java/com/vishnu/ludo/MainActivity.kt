package com.vishnu.ludo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.vishnu.ludo.ui.GameScreen
import com.vishnu.ludo.ui.GameViewModel
import com.vishnu.ludo.ui.MenuScreen
import com.vishnu.ludo.ui.Palette
import com.vishnu.ludo.ui.ProfileScreen
import com.vishnu.ludo.ui.ProfileStore
import com.vishnu.ludo.ui.SoundFx

private enum class Screen { MENU, PROFILE, GAME }

class MainActivity : ComponentActivity() {

    private val vm: GameViewModel by viewModels()
    private lateinit var sound: SoundFx
    private lateinit var profile: ProfileStore

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sound = SoundFx(this)
        profile = ProfileStore(this)
        vm.onMatchFinished = { profile.record(it) }
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)

        setContent {
            var soundOn by rememberSaveable { mutableStateOf(prefs.getBoolean("sound", true)) }
            var showProfile by rememberSaveable { mutableStateOf(false) }
            val toggle = {
                soundOn = !soundOn
                prefs.edit().putBoolean("sound", soundOn).apply()
            }
            LaunchedEffect(soundOn) { sound.enabled = soundOn }
            LaunchedEffect(Unit) { vm.fx.collect { sound.play(it) } }

            val screen = when {
                vm.state != null -> Screen.GAME
                showProfile -> Screen.PROFILE
                else -> Screen.MENU
            }

            MaterialTheme(colorScheme = darkColorScheme(primary = Palette.gold)) {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        when {
                            targetState == Screen.GAME ->
                                (scaleIn(tween(450), initialScale = 0.85f) + fadeIn(tween(350))) togetherWith
                                    (scaleOut(tween(350), targetScale = 1.1f) + fadeOut(tween(300)))
                            targetState == Screen.PROFILE ->
                                slideInHorizontally(tween(380)) { it } togetherWith slideOutHorizontally(tween(380)) { -it / 3 } + fadeOut()
                            initialState == Screen.PROFILE ->
                                slideInHorizontally(tween(380)) { -it / 3 } + fadeIn() togetherWith slideOutHorizontally(tween(380)) { it }
                            else -> fadeIn(tween(400)) togetherWith fadeOut(tween(300))
                        }
                    },
                    label = "screen",
                ) { s ->
                    when (s) {
                        Screen.MENU -> MenuScreen(
                            profile = profile,
                            soundOn = soundOn,
                            onToggleSound = toggle,
                            onOpenProfile = { showProfile = true },
                        ) { mode, players, ruleset ->
                            showProfile = false
                            vm.start(mode, players, ruleset)
                        }
                        Screen.PROFILE -> ProfileScreen(profile) { showProfile = false }
                        Screen.GAME -> GameScreen(vm, soundOn, toggle)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        sound.release()
    }
}
