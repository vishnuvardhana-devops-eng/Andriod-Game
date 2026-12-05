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
import com.vishnu.ludo.ui.OnlineScreen
import com.vishnu.ludo.ui.WelcomeScreen
import com.vishnu.ludo.ui.AvatarMakerScreen
import com.vishnu.ludo.ui.AvatarLook
import com.vishnu.ludo.ads.Ads
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.vishnu.ludo.online.AuthManager
import com.vishnu.ludo.online.FirebaseRoomBackend
import com.vishnu.ludo.online.OnlineViewModel
import com.vishnu.ludo.online.RoomService
import com.vishnu.ludo.ui.EconomyStore
import com.vishnu.ludo.ui.ShopScreen
import com.vishnu.ludo.ui.DailyRewardDialog
import com.vishnu.ludo.ui.LocalDiceSkin
import com.vishnu.ludo.ui.LocalBoardTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier

private enum class Screen { WELCOME, AVATAR, MENU, PROFILE, SHOP, ONLINE, GAME }

class MainActivity : ComponentActivity() {

    private val vm: GameViewModel by viewModels()
    private val onlineVm: OnlineViewModel by viewModels()
    private lateinit var auth: AuthManager
    private lateinit var sound: SoundFx
    private lateinit var profile: ProfileStore
    private lateinit var economy: EconomyStore
    private lateinit var ads: Ads

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sound = SoundFx(this)
        profile = ProfileStore(this)
        economy = EconomyStore(this)
        ads = Ads(this)
        ads.start(this)
        vm.onMatchFinished = {
            profile.record(it)
            economy.add(it.coins.total)
            ads.onMatchFinished()
        }
        auth = AuthManager(this)
        onlineVm.onMatchFinished = {
            profile.record(it)
            economy.add(it.coins.total)
        }
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)

        setContent {
            var soundOn by rememberSaveable { mutableStateOf(prefs.getBoolean("sound", true)) }
            var showProfile by rememberSaveable { mutableStateOf(false) }
            var showShop by rememberSaveable { mutableStateOf(false) }
            var showOnline by rememberSaveable { mutableStateOf(false) }
            var editAvatar by rememberSaveable { mutableStateOf(false) }
            // Everyone signs in first (when this build has Firebase), then makes their own avatar once.
            val needsSignIn = auth.available && auth.user == null
            val needsAvatar = !needsSignIn && !AvatarLook.isLook(profile.avatar)
            LaunchedEffect(auth.user?.uid) {
                val u = auth.user ?: return@LaunchedEffect
                onlineVm.attach(RoomService(FirebaseRoomBackend()), u.uid)
                // First sign-in with Google: use the account's first name if the profile is still default.
                if (profile.name == "Player") u.name?.substringBefore(' ')?.let { profile.updateName(it) }
            }
            // Pop the daily calendar automatically once per launch when a reward is waiting.
            var showDaily by rememberSaveable { mutableStateOf(economy.daily().available) }
            val toggle = {
                soundOn = !soundOn
                prefs.edit().putBoolean("sound", soundOn).apply()
            }
            LaunchedEffect(soundOn) { sound.enabled = soundOn }
            LaunchedEffect(Unit) { vm.fx.collect { sound.play(it) } }
            LaunchedEffect(Unit) { onlineVm.fx.collect { sound.play(it) } }

            val screen = when {
                needsSignIn -> Screen.WELCOME
                needsAvatar || editAvatar -> Screen.AVATAR
                vm.state != null -> Screen.GAME
                showOnline -> Screen.ONLINE
                showShop -> Screen.SHOP
                showProfile -> Screen.PROFILE
                else -> Screen.MENU
            }

            // Between-matches ad: only when leaving a finished game for the home page.
            var prevScreen by remember { mutableStateOf(screen) }
            LaunchedEffect(screen) {
                if (prevScreen == Screen.GAME && screen == Screen.MENU) ads.maybeShowInterstitial(this@MainActivity)
                prevScreen = screen
            }
            val scope = rememberCoroutineScope()

            CompositionLocalProvider(LocalDiceSkin provides economy.dice, LocalBoardTheme provides economy.board) {
            MaterialTheme(colorScheme = darkColorScheme(primary = Palette.gold)) {
              Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        when {
                            targetState == Screen.WELCOME || initialState == Screen.WELCOME ->
                                fadeIn(tween(450)) togetherWith fadeOut(tween(300))
                            targetState == Screen.GAME ->
                                (scaleIn(tween(450), initialScale = 0.85f) + fadeIn(tween(350))) togetherWith
                                    (scaleOut(tween(350), targetScale = 1.1f) + fadeOut(tween(300)))
                            targetState == Screen.PROFILE || targetState == Screen.SHOP || targetState == Screen.ONLINE ->
                                slideInHorizontally(tween(380)) { it } togetherWith slideOutHorizontally(tween(380)) { -it / 3 } + fadeOut()
                            initialState == Screen.PROFILE || initialState == Screen.SHOP || initialState == Screen.ONLINE ->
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
                            economy = economy,
                            onOpenShop = { showShop = true },
                            onOpenDaily = { showDaily = true },
                            onOpenOnline = { showOnline = true },
                            freeCoins = if (ads.rewardReady && ads.rewardsLeft > 0) Ads.REWARD_COINS else null,
                            onWatchAd = { ads.showRewarded(this@MainActivity) { coins -> economy.add(coins); sound.play(com.vishnu.ludo.ui.Fx.WIN) } },
                        ) { mode, players, ruleset ->
                            showProfile = false
                            showShop = false
                            vm.start(mode, players, ruleset)
                        }
                        Screen.WELCOME -> WelcomeScreen(auth)
                        Screen.AVATAR -> AvatarMakerScreen(profile, firstTime = needsAvatar) { editAvatar = false }
                        Screen.PROFILE -> ProfileScreen(
                            profile = profile,
                            account = auth.user?.let { u -> if (u.isGuest) "Guest account" else u.email ?: u.phone ?: u.name },
                            isGuest = auth.user?.isGuest == true,
                            onEditAvatar = { editAvatar = true },
                            onSignOut = if (auth.user != null) ({
                                onlineVm.leaveRoom()
                                auth.signOut()
                                showProfile = false
                                showShop = false
                                showOnline = false
                            }) else null,
                            onDeleteAccount = if (auth.user != null) ({ done: (String?) -> Unit ->
                                scope.launch {
                                    val error = auth.deleteAccount(this@MainActivity)
                                    if (error == null) {
                                        onlineVm.leaveRoom()
                                        profile.clearAll()
                                        economy.clearAll()
                                        showProfile = false
                                        showShop = false
                                        showOnline = false
                                    }
                                    done(error)
                                }
                            }) else null,
                            onPrivacyOptions = if (ads.privacyOptionsRequired) ({ ads.showPrivacyOptions(this@MainActivity) }) else null,
                        ) { showProfile = false }
                        Screen.SHOP -> ShopScreen(economy, onBack = { showShop = false }, onFx = sound::play)
                        Screen.ONLINE -> OnlineScreen(auth, onlineVm, profile, soundOn, toggle) { showOnline = false }
                        Screen.GAME -> GameScreen(vm, soundOn, toggle)
                    }
                }
                if (showDaily && screen == Screen.MENU) {
                    DailyRewardDialog(economy) { showDaily = false }
                }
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
