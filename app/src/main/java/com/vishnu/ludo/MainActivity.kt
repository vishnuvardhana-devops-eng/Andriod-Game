package com.vishnu.ludo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.vishnu.ludo.ui.GameScreen
import com.vishnu.ludo.ui.GameViewModel
import com.vishnu.ludo.ui.MenuScreen
import com.vishnu.ludo.ui.Palette
import com.vishnu.ludo.ui.SoundFx

class MainActivity : ComponentActivity() {

    private val vm: GameViewModel by viewModels()
    private lateinit var sound: SoundFx

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sound = SoundFx(this)
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)

        setContent {
            var soundOn by rememberSaveable { mutableStateOf(prefs.getBoolean("sound", true)) }
            val toggle = {
                soundOn = !soundOn
                prefs.edit().putBoolean("sound", soundOn).apply()
            }
            LaunchedEffect(soundOn) { sound.enabled = soundOn }
            LaunchedEffect(Unit) { vm.fx.collect { sound.play(it) } }

            MaterialTheme(colorScheme = darkColorScheme(primary = Palette.gold)) {
                Crossfade(targetState = vm.state == null, label = "screen") { onMenu ->
                    if (onMenu) {
                        MenuScreen(soundOn, toggle) { mode, players -> vm.start(mode, players) }
                    } else {
                        GameScreen(vm, soundOn, toggle)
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
