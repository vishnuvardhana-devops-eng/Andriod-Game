package com.vishnu.ludo

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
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
import com.vishnu.ludo.ads.AdBanner
import com.vishnu.ludo.billing.Billing
import com.vishnu.ludo.online.CloudSave
import android.widget.Toast
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.vishnu.ludo.online.AuthManager
import com.vishnu.ludo.online.FirebaseRoomBackend
import com.vishnu.ludo.online.OnlineViewModel
import com.vishnu.ludo.online.RoomService
import com.vishnu.ludo.ui.EconomyStore
import com.vishnu.ludo.ui.ShopScreen
import com.vishnu.ludo.ui.achievementValues
import com.vishnu.ludo.ui.DailyRewardDialog
import com.vishnu.ludo.ui.LuckySpinDialog
import com.vishnu.ludo.ui.MissionsDialog
import com.vishnu.ludo.ui.LocalDiceSkin
import com.vishnu.ludo.ui.LocalBoardTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier

private enum class Screen { WELCOME, AVATAR, MENU, PROFILE, SHOP, ONLINE, GAME, SNAKES }

class MainActivity : ComponentActivity() {

    private val vm: GameViewModel by viewModels()
    private val onlineVm: OnlineViewModel by viewModels()
    private val snakesVm: com.vishnu.ludo.ui.SnakesViewModel by viewModels()
    private lateinit var auth: AuthManager
    private lateinit var sound: SoundFx
    private lateinit var profile: ProfileStore
    private lateinit var settings: com.vishnu.ludo.ui.Settings
    private lateinit var economy: EconomyStore
    private lateinit var ads: Ads
    private lateinit var billing: Billing
    private var cloud: CloudSave? = null
    private lateinit var invites: com.vishnu.ludo.online.Invites
    private var leaderboard: com.vishnu.ludo.online.Leaderboard? = null

    /** A level reached that hasn't been celebrated yet (shown back on the home screen). */
    private var levelUp by mutableStateOf<Int?>(null)
    /** Entry fee of a table the player couldn't afford (opens the coin rescue). */
    private var rescueNeed by mutableStateOf<Int?>(null)

    /** Pays the coins for any levels gained and queues the celebration. */
    private fun levelled(gained: Int) {
        if (gained <= 0) return
        val now = profile.level
        for (l in now - gained + 1..now) economy.add(com.vishnu.ludo.game.Levels.levelUpCoins(l))
        levelUp = now
        Track.event("level_up", "level" to now)
    }

    private val notificationPermission = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) settings.updateNotifications(false)
    }

    /** Asks for the notification permission (Android 13+) once, at a moment that makes sense to the player. */
    private fun askForNotifications(force: Boolean = false) {
        if (android.os.Build.VERSION.SDK_INT < 33) return
        if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) return
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        if (!force && prefs.getBoolean("askedNotifications", false)) return
        prefs.edit().putBoolean("askedNotifications", true).apply()
        notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    /**
     * After a player's 3rd win (and never more than once every 30 days), on the home screen, open Google Play's
     * in-app rating sheet. Happy moments get honest good ratings, and good ratings bring new players.
     */
    private fun maybeAskForRating() {
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (profile.stats.wins < 3 || now - prefs.getLong("ratingAskedAt", 0L) < 30L * 24 * 60 * 60 * 1000) return
        prefs.edit().putLong("ratingAskedAt", now).apply()
        val manager = com.google.android.play.core.review.ReviewManagerFactory.create(this)
        manager.requestReviewFlow().addOnCompleteListener { task ->
            if (task.isSuccessful) manager.launchReviewFlow(this, task.result)
        }
        Track.event("rating_prompt")
    }

    /** A "watch a video for X" action for [placement], or null when videos can't be shown right now. */
    private fun rewarded(placement: String): ((onGranted: () -> Unit) -> Unit)? =
        if (ads.canShowAds) ({ granted -> ads.showRewarded(this, daily = false, placement = placement) { granted() } }) else null

    /** Whether the last finished match was a win (the rating prompt waits for a happy moment). */
    private var lastWon = false

    private fun matchFinished(it: com.vishnu.ludo.ui.MatchResult, mode: String) {
        lastWon = it.won
        val gained = profile.record(it)
        economy.addSeasonXp(it.xp)
        economy.add(it.coins.total)
        missionToast(economy.recordMatch(it))
        levelled(gained)
        // Wins online and at coin tables count on the weekly leaderboard.
        val uid = auth.user?.uid
        if (it.won && !it.withBots && (it.online || it.entry > 0) && uid != null) {
            lifecycleScope.launch { leaderboard?.recordWin(uid, profile.name, profile.avatar) }
        }
        ads.onMatchFinished()
        Track.event("match_finished", "mode" to mode, "rank" to it.rank, "players" to it.players, "ruleset" to it.ruleset.name, "entry" to it.entry)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sound = SoundFx(this)
        settings = com.vishnu.ludo.ui.Settings(this)
        profile = ProfileStore(this)
        economy = EconomyStore(this)
        ads = Ads(this)
        ads.start(this)
        billing = Billing(
            this,
            onOwnedChanged = { owned -> ads.setRemoved(owned) },
            onCoins = { coins -> economy.add(coins) },
            onVipChanged = { vip ->
                economy.setVip(vip)
                ads.setVip(vip)
                val paid = economy.claimVipDaily(Billing.VIP_DAILY_COINS)
                if (paid > 0) Toast.makeText(this, "👑 VIP daily bonus: +$paid coins", Toast.LENGTH_LONG).show()
            },
            onStarter = { economy.grantItem("dice", "lucky") },
            onSeasonPass = { economy.unlockGoldPass() },
        )
        billing.start()
        vm.onMatchFinished = { matchFinished(it, "computer") }
        vm.payEntry = { economy.spend(it) }
        snakesVm.onMatchFinished = { matchFinished(it, "snakes") }
        snakesVm.onPassAndPlayFinished = { vm.onPassAndPlayFinished?.invoke() }
        vm.onCantAfford = { rescueNeed = it }
        vm.onPassAndPlayFinished = {
            // The phone's owner gets a little for hosting a local game.
            economy.add(PASS_AND_PLAY_COINS)
            economy.recordPassAndPlay()
            levelled(profile.addXp(PASS_AND_PLAY_XP))
            economy.addSeasonXp(PASS_AND_PLAY_XP)
            ads.onMatchFinished()
            Track.event("match_finished", "mode" to "pass_and_play")
        }
        Reminders.schedule(this)
        invites = com.vishnu.ludo.online.Invites(this)
        lifecycleScope.launch { runCatching { invites.readInstallReferrer() } }
        auth = AuthManager(this)
        if (auth.available) {
            cloud = CloudSave(this, profile, economy)
            leaderboard = com.vishnu.ludo.online.Leaderboard()
        }
        onlineVm.onMatchFinished = { matchFinished(it, "online") }
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)

        setContent {
            val soundOn = settings.sound
            var showSettings by rememberSaveable { mutableStateOf(false) }
            var showProfile by rememberSaveable { mutableStateOf(false) }
            var showShop by rememberSaveable { mutableStateOf(false) }
            var showOnline by rememberSaveable { mutableStateOf(false) }
            var friendsJoined by rememberSaveable { mutableStateOf(0) }
            var editAvatar by rememberSaveable { mutableStateOf(false) }
            // Everyone signs in first (when this build has Firebase), then makes their own avatar once.
            val needsSignIn = auth.available && auth.user == null
            // Wait for a returning player's saved avatar before asking them to make a new one.
            val needsAvatar = !needsSignIn && cloud?.restoring != true && !AvatarLook.isLook(profile.avatar)
            LaunchedEffect(auth.user?.uid) {
                val u = auth.user ?: return@LaunchedEffect
                onlineVm.attach(RoomService(FirebaseRoomBackend()), u.uid)
                // Bring back this account's saved progress (stats, coins, shop items) before anything else.
                cloud?.attach(u.uid)
                // First sign-in with Google: use the account's first name if the profile is still default.
                if (profile.name == "Player") u.name?.substringBefore(' ')?.let { profile.updateName(it) }
                // Invites: credit whoever invited this phone, pay this player for friends who joined, open the room.
                if (invites.creditInviter(u.uid)) {
                    economy.add(com.vishnu.ludo.online.Invites.FRIEND_BONUS)
                    Toast.makeText(this@MainActivity, "🎁 Welcome! +${com.vishnu.ludo.online.Invites.FRIEND_BONUS} coins for joining with a friend's invite", Toast.LENGTH_LONG).show()
                    Track.event("referral_joined")
                }
                invites.countReferrals(u.uid)?.let { n ->
                    friendsJoined = n
                    val paid = economy.payReferrals(n, com.vishnu.ludo.online.Invites.INVITER_REWARD, com.vishnu.ludo.online.Invites.MAX_PAID_REFERRALS)
                    if (paid > 0) Toast.makeText(this@MainActivity, "🎉 Friends joined with your invite! +$paid coins", Toast.LENGTH_LONG).show()
                }
                // Last week's top 3 get their prize once.
                leaderboard?.top(com.vishnu.ludo.online.Leaderboard.lastWeekKey(), 3)?.let { top ->
                    val place = top.indexOfFirst { e -> e.uid == u.uid }
                    if (place >= 0 && economy.payWeeklyPrize(com.vishnu.ludo.online.Leaderboard.lastWeekKey(), com.vishnu.ludo.online.Leaderboard.PRIZES[place])) {
                        Toast.makeText(this@MainActivity, "🏆 You finished #${place + 1} on last week's leaderboard! +${com.vishnu.ludo.online.Leaderboard.PRIZES[place]} coins", Toast.LENGTH_LONG).show()
                    }
                }
                invites.consumeRoom()?.let { code -> onlineVm.pendingCode = code; showOnline = true }
            }
            // Pop the daily calendar automatically once per launch when a reward is waiting.
            var showDaily by rememberSaveable { mutableStateOf(economy.daily().available) }
            var showSpin by rememberSaveable { mutableStateOf(false) }
            var signingOut by remember { mutableStateOf(false) }
            var showMissions by rememberSaveable { mutableStateOf(false) }
            var showChest by rememberSaveable { mutableStateOf(false) }
            var showBoard by rememberSaveable { mutableStateOf(false) }
            var showSeason by rememberSaveable { mutableStateOf(false) }
            var showAchievements by rememberSaveable { mutableStateOf(false) }
            var showCoins by rememberSaveable { mutableStateOf(false) }
            // Shop items unlocked with a video are worn for one match: used up when that match ends or is left.
            val inMatch = vm.state != null || snakesVm.state != null || onlineVm.room?.game != null
            LaunchedEffect(inMatch) { if (inMatch) economy.beginTrialMatch() else economy.endTrialMatch() }
            val toggle = { settings.updateSound(!settings.sound) }
            LaunchedEffect(soundOn) { sound.enabled = soundOn }
            LaunchedEffect(settings.haptics) { sound.haptics = settings.haptics }
            LaunchedEffect(Unit) { vm.fx.collect { sound.play(it) } }
            LaunchedEffect(Unit) { onlineVm.fx.collect { sound.play(it) } }
            LaunchedEffect(Unit) { snakesVm.fx.collect { sound.play(it) } }

            val screen = when {
                needsSignIn -> Screen.WELCOME
                needsAvatar || editAvatar -> Screen.AVATAR
                vm.state != null -> Screen.GAME
                snakesVm.state != null -> Screen.SNAKES
                showOnline -> Screen.ONLINE
                showShop -> Screen.SHOP
                showProfile -> Screen.PROFILE
                else -> Screen.MENU
            }

            // Between-matches ad: only when leaving a finished game (vs computer, or an online room).
            var prevScreen by remember { mutableStateOf(screen) }
            LaunchedEffect(screen) {
                if ((prevScreen == Screen.GAME || prevScreen == Screen.SNAKES) && screen == Screen.MENU) {
                    ads.maybeShowInterstitial(this@MainActivity)
                    // After the first match is a natural moment to ask about reminders.
                    if (settings.notifications && profile.stats.played + 0 >= 1) askForNotifications()
                    if (lastWon) maybeAskForRating()
                }
                prevScreen = screen
            }
            val inRoom = onlineVm.room != null
            var wasInRoom by remember { mutableStateOf(inRoom) }
            LaunchedEffect(inRoom) {
                if (wasInRoom && !inRoom) ads.maybeShowInterstitial(this@MainActivity)
                wasInRoom = inRoom
            }
            billing.message?.let { msg ->
                LaunchedEffect(msg) {
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                    billing.message = null
                }
            }
            val scope = rememberCoroutineScope()
            val doubleCoins: (com.vishnu.ludo.ui.MatchResult, () -> Unit) -> Unit = { result, granted ->
                ads.showRewarded(this@MainActivity, daily = false) {
                    economy.add(result.coins.total)
                    sound.play(com.vishnu.ludo.ui.Fx.WIN)
                    granted()
                }
            }

            CompositionLocalProvider(
                LocalDiceSkin provides economy.dice,
                LocalBoardTheme provides economy.board,
                com.vishnu.ludo.ui.LocalPawnStyle provides economy.pawn,
                com.vishnu.ludo.ui.LocalAvatarFrame provides economy.frame,
                com.vishnu.ludo.ui.LocalLowGraphics provides settings.lowGraphics,
                com.vishnu.ludo.ui.LocalLanguage provides settings.language,
            ) {
            MaterialTheme(colorScheme = darkColorScheme(primary = Palette.gold)) {
              Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        when {
                            targetState == Screen.WELCOME || initialState == Screen.WELCOME ->
                                fadeIn(tween(450)) togetherWith fadeOut(tween(300))
                            targetState == Screen.GAME || targetState == Screen.SNAKES ->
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
                            freeCoins = if (ads.canShowAds && ads.rewardsLeft > 0) Ads.REWARD_COINS else null,
                            onWatchAd = { ads.showRewarded(this@MainActivity) { coins -> economy.add(coins); sound.play(com.vishnu.ludo.ui.Fx.WIN) } },
                            onOpenSpin = { showSpin = true; Track.event("open_lucky_spin") },
                            onOpenMissions = { showMissions = true; Track.event("open_missions") },
                            onOpenSettings = { showSettings = true },
                            onOpenCoins = { showCoins = true; Track.event("open_coin_store") },
                            onOpenChest = { showChest = true; Track.event("open_free_chest") },
                            onOpenSeason = { showSeason = true; Track.event("open_season") },
                            onStartSnakes = { mode, players ->
                                showProfile = false
                                showShop = false
                                snakesVm.start(mode, players)
                                Track.event("snakes_start", "mode" to mode.name)
                            },
                            seasonBadge = economy.seasonXp.let { economy.seasonToCollect() },
                            onOpenLeaderboard = if (leaderboard != null && auth.user != null) ({ showBoard = true; Track.event("open_leaderboard") }) else null,
                            bottomBar = if (ads.showBanner) ({ AdBanner() }) else null,
                        ) { mode, players, ruleset, table ->
                            showProfile = false
                            showShop = false
                            if (!vm.start(mode, players, ruleset, table)) rescueNeed = table.entry
                            else if (table.entry > 0) Track.event("table_start", "table" to table.id)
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
                                showProfile = false
                                showShop = false
                                showOnline = false
                                signingOut = true
                                scope.launch {
                                    // Upload the latest progress while still signed in, then sign out.
                                    cloud?.detach()
                                    auth.signOut()
                                    signingOut = false
                                }
                            }) else null,
                            onDeleteAccount = if (auth.user != null) ({ done: (String?) -> Unit ->
                                scope.launch {
                                    val uid = auth.user?.uid
                                    onlineVm.leaveRoom()
                                    // Delete the cloud copy while still signed in (the rules only let the owner do it).
                                    if (uid != null) cloud?.deleteEverything(uid)
                                    val error = auth.deleteAccount(this@MainActivity)
                                    if (error == null) {
                                        profile.clearAll()
                                        economy.clearAll()
                                        showProfile = false
                                        showShop = false
                                        showOnline = false
                                    } else if (uid != null) {
                                        cloud?.restoreAfterFailedDelete(uid)
                                    }
                                    done(error)
                                }
                            }) else null,
                            onPrivacyOptions = if (ads.privacyOptionsRequired) ({ ads.showPrivacyOptions(this@MainActivity) }) else null,
                            syncText = when (cloud?.status) {
                                CloudSave.Status.SYNCED -> "☁️ Progress saved to your account"
                                CloudSave.Status.SYNCING -> "☁️ Saving progress…"
                                CloudSave.Status.OFFLINE -> "Offline · progress will sync when you're back online"
                                else -> null
                            },
                            removeAdsPrice = billing.price,
                            adsRemoved = ads.adsRemoved,
                            onRemoveAds = { billing.buy(this@MainActivity) },
                            onInvite = auth.user?.let { u ->
                                {
                                    com.vishnu.ludo.online.Invites.share(this@MainActivity, com.vishnu.ludo.online.Invites.inviteText(this@MainActivity, u.uid, null))
                                    Track.event("invite_share")
                                }
                            },
                            friendsJoined = friendsJoined,
                            onOpenAchievements = { showAchievements = true },
                            achievementsBadge = com.vishnu.ludo.game.Achievements.claimable(profile.achievementValues(), economy.achievementsClaimed),
                        ) { showProfile = false }
                        Screen.SHOP -> ShopScreen(economy, onBack = { showShop = false }, onFx = sound::play, avatar = profile.avatar, onWatchAd = rewarded("skin_trial"),
                            packs = Billing.PACKS.mapNotNull { p -> billing.packPrices[p.id]?.let { com.vishnu.ludo.ui.StorePack(p.id, p.coins, it, p.tag) } },
                            onBuyPack = { id -> billing.buyPack(this@MainActivity, id) },
                            vipPrice = billing.vipPrice,
                            onBuyVip = { billing.buyVip(this@MainActivity) },
                            onOpenCoins = { showCoins = true })
                        Screen.ONLINE -> OnlineScreen(auth, onlineVm, profile, soundOn, toggle, onBack = { showOnline = false })
                        Screen.GAME -> GameScreen(vm, soundOn, toggle, onDoubleCoins = doubleCoins)
                        Screen.SNAKES -> com.vishnu.ludo.ui.SnakesScreen(snakesVm, soundOn, toggle)
                    }
                }
                if (showDaily && screen == Screen.MENU) {
                    DailyRewardDialog(economy) { showDaily = false }
                }
                if (showSpin && screen == Screen.MENU) {
                    LuckySpinDialog(
                        economy,
                        onClose = { showSpin = false },
                        onFx = sound::play,
                        onWatchAd = if (ads.canShowAds) ({ granted ->
                            ads.showRewarded(this@MainActivity, daily = false, placement = "lucky_spin") { granted() }
                        }) else null,
                    )
                }
                if (showMissions && screen == Screen.MENU) {
                    MissionsDialog(economy, onClose = { showMissions = false }, onFx = sound::play, onWatchAd = rewarded("mission_double"))
                }
                levelUp?.let { l ->
                    if (screen == Screen.MENU) com.vishnu.ludo.ui.LevelUpDialog(l, com.vishnu.ludo.game.Levels.levelUpCoins(l)) { levelUp = null }
                }
                rescueNeed?.let { need ->
                    if (screen == Screen.MENU) {
                        val rescue = (need - economy.coins).coerceIn(RESCUE_MIN, RESCUE_MAX)
                        com.vishnu.ludo.ui.CoinRescueDialog(
                            need = need,
                            have = economy.coins,
                            rescueCoins = rescue,
                            onWatch = if (ads.canShowAds) ({
                                ads.showRewarded(this@MainActivity, daily = false, placement = "coin_rescue") {
                                    economy.add(rescue)
                                    sound.play(com.vishnu.ludo.ui.Fx.WIN)
                                    rescueNeed = null
                                }
                            }) else null,
                            onShop = { rescueNeed = null; showShop = true },
                            onClose = { rescueNeed = null },
                        )
                    }
                }
                if (showChest && screen == Screen.MENU) {
                    com.vishnu.ludo.ui.FreeChestDialog(economy, onClose = { showChest = false }, onFx = sound::play, onWatchAd = rewarded("free_chest"))
                }
                if (showCoins && (screen == Screen.MENU || screen == Screen.SHOP)) {
                    val close = { showCoins = false }
                    val user = auth.user
                    com.vishnu.ludo.ui.CoinStoreDialog(
                        coins = economy.coins,
                        free = listOf(
                            com.vishnu.ludo.ui.CoinOffer(
                                "🎬", "Watch a short video", "${ads.rewardsLeft} left today", "+${Ads.REWARD_COINS}",
                                if (ads.canShowAds && ads.rewardsLeft > 0) ({ ads.showRewarded(this@MainActivity) { c -> economy.add(c); sound.play(com.vishnu.ludo.ui.Fx.WIN) } }) else null,
                            ),
                            com.vishnu.ludo.ui.CoinOffer(
                                "🧰", "Free chest", if (economy.freeChestReady()) "Ready to open!" else "Refills every 4 hours", "FREE",
                                { close(); showChest = true },
                            ),
                            com.vishnu.ludo.ui.CoinOffer(
                                "🎡", "Lucky Spin", "Win up to 1,000 coins", if (economy.spinState().freeAvailable) "FREE" else "SPIN",
                                { close(); showSpin = true },
                            ),
                            com.vishnu.ludo.ui.CoinOffer(
                                "🎯", "Daily missions", "Coins for every mission", "${economy.missionsToCollect()}".takeIf { economy.missionsToCollect() > 0 },
                                { close(); showMissions = true },
                            ),
                            com.vishnu.ludo.ui.CoinOffer(
                                "💬", "Invite a friend", "You get 500 when they join", "+500",
                                user?.let { u -> { com.vishnu.ludo.online.Invites.share(this@MainActivity, com.vishnu.ludo.online.Invites.inviteText(this@MainActivity, u.uid, null)) } },
                            ),
                        ),
                        starterPrice = billing.starterPrice,
                        onStarter = { billing.buyStarter(this@MainActivity) },
                        packPrice = billing.packPrices[Billing.PACKS.first().id],
                        packCoins = Billing.PACKS.first().coins,
                        onPack = { billing.buyPack(this@MainActivity, Billing.PACKS.first().id) },
                        vipPrice = billing.vipPrice,
                        vipActive = economy.vipActive,
                        onVip = { billing.buyVip(this@MainActivity) },
                        onClose = close,
                    )
                }
                if (showSeason && screen == Screen.MENU) {
                    com.vishnu.ludo.ui.SeasonPassDialog(
                        economy,
                        onClose = { showSeason = false },
                        onFx = sound::play,
                        onWatchAd = rewarded("season_xp"),
                        onSpin = { showSeason = false; showSpin = true },
                        goldPrice = billing.seasonPassPrice,
                        onBuyGold = { billing.buySeasonPass(this@MainActivity) },
                    )
                }
                if (showAchievements && screen == Screen.PROFILE) {
                    com.vishnu.ludo.ui.AchievementsDialog(economy, profile.achievementValues(), onClose = { showAchievements = false }, onFx = sound::play)
                }
                if (showBoard && screen == Screen.MENU) {
                    leaderboard?.let { com.vishnu.ludo.ui.LeaderboardDialog(it, auth.user?.uid) { showBoard = false } }
                }
                if (showSettings && screen == Screen.MENU) {
                    com.vishnu.ludo.ui.SettingsDialog(settings, onClose = { showSettings = false }, onNotifications = { on ->
                        settings.updateNotifications(on)
                        if (on) askForNotifications(force = true)
                    })
                }
                if (signingOut) com.vishnu.ludo.ui.BusyOverlay(com.vishnu.ludo.ui.tr("Saving your progress…"))
              }
            }
            }
        }
    }

    companion object {
        const val PASS_AND_PLAY_COINS = 25
        const val PASS_AND_PLAY_XP = 15
        const val RESCUE_MIN = 150
        const val RESCUE_MAX = 1_000
    }

    /** Tells the player when a match finished one of today's missions. */
    private fun missionToast(completed: Int) {
        if (completed <= 0) return
        val text = if (completed == 1) "🎯 Mission complete! Collect your coins in Missions on the home screen."
        else "🎯 $completed missions complete! Collect your coins in Missions on the home screen."
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
        Track.event("mission_complete", "count" to completed)
    }

    override fun onResume() {
        super.onResume()
        billing.start()
    }

    private var started = false

    override fun onStart() {
        super.onStart()
        // Not on the first start: the app-open ad is only for players coming back to the app.
        if (started) ads.maybeShowAppOpen(this, inGame = vm.state != null || onlineVm.room != null)
        started = true
    }

    override fun onStop() {
        super.onStop()
        ads.onBackground()
        Reminders.markUsed(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        sound.release()
    }
}
