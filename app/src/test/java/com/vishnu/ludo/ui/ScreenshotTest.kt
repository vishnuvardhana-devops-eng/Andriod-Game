package com.vishnu.ludo.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.test.core.app.ApplicationProvider
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the main screens to PNGs in app/build/screenshots, for checking layouts by eye.
 * Skipped unless run with -Dscreenshots=true (./gradlew :app:testDebugUnitTest -Pscreenshots --tests '*ScreenshotTest*').
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun shoot(name: String, waitMs: Long = 6000, content: @Composable () -> Unit) {
        assumeTrue(System.getProperty("screenshots") == "true")
        rule.mainClock.autoAdvance = false
        rule.setContent(content)
        rule.mainClock.advanceTimeBy(waitMs - 2000)
        save(name)
    }

    private fun save(name: String) {
        rule.mainClock.advanceTimeBy(2000)
        var bmp: Bitmap? = null
        rule.runOnIdle {
            val root = rule.onRoot().fetchSemanticsNode().root!!.let { (it as androidx.compose.ui.node.RootForTest) }
            val view = (root as androidx.compose.ui.platform.ViewRootForTest).view.rootView
            bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
        }
        val dir = File(System.getProperty("screenshotDir") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun FakeBanner() {
        Box(Modifier.fillMaxWidth().height(50.dp).background(Color(0xFFEEEEEE)), contentAlignment = Alignment.Center) {
            Text("Test banner ad", color = Color.DarkGray)
        }
    }

    private fun home(name: String) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val profile = ProfileStore(ctx).apply { updateName("Vishnuvardhan") }
        val economy = EconomyStore(ctx)
        shoot(name) {
            MenuScreen(
                profile = profile,
                soundOn = true,
                onToggleSound = {},
                onOpenProfile = {},
                economy = economy,
                freeCoins = 100,
                bottomBar = { FakeBanner() },
            ) { _, _, _, _ -> }
        }
    }

    private fun ctx() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun spin() {
        val economy = EconomyStore(ctx())
        shoot("spin") { Box { MenuScreen(null, true, {}, {}, economy) { _, _, _, _ -> }; LuckySpinDialog(economy, onClose = {}, onWatchAd = {}) } }
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun missions() {
        val economy = EconomyStore(ctx())
        economy.recordMatch(MatchResult(rank = 1, players = 4, captures = 3, pawnsHome = 4, ruleset = com.vishnu.ludo.game.Ruleset.CLASSIC))
        economy.claimMission(0)
        shoot("missions") { Box { MenuScreen(null, true, {}, {}, economy) { _, _, _, _ -> }; MissionsDialog(economy, onClose = {}) } }
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun setupSmall() {
        assumeTrue(System.getProperty("screenshots") == "true")
        rule.setContent { MenuScreen(ProfileStore(ctx()), true, {}, {}, EconomyStore(ctx()), freeCoins = 100, bottomBar = { FakeBanner() }) { _, _, _, _ -> } }
        rule.mainClock.advanceTimeBy(2000)
        rule.onNodeWithText("PLAY SOLO").performClick()
        save("setup_small")
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun gallery() = shoot("gallery") {
        androidx.compose.foundation.layout.Column(Modifier.background(Palette.bgTop)) {
            Cosmetics.dice.chunked(5).forEach { row ->
                androidx.compose.foundation.layout.Row { row.forEachIndexed { i, s -> LudoDice(face = 1 + (i + row.size) % 6, rolling = false, skin = s, modifier = Modifier.size(78.dp)) } }
            }
            androidx.compose.foundation.layout.Row {
                LudoDice(face = 4, rolling = true, modifier = Modifier.size(78.dp))
            }
            androidx.compose.foundation.layout.Row {
                Cosmetics.pawns.forEach { p ->
                    androidx.compose.foundation.Canvas(Modifier.size(64.dp)) {
                        drawPawn(androidx.compose.ui.geometry.Offset(size.width / 2, size.height * 0.92f), size.height / 1.3f, Palette.green, shape = p.shape)
                    }
                }
            }
            Cosmetics.frames.drop(1).chunked(4).forEach { row ->
                androidx.compose.foundation.layout.Row { row.forEach { f -> Framed(f, 64.dp) { AvatarImage("🦁", 64.dp) } } }
            }
        }
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun coinStore() = shoot("coin_store") {
        CoinStoreDialog(
            coins = 1250,
            free = listOf(
                CoinOffer("🎬", "Watch a short video", "5 left today", "+100") {},
                CoinOffer("🧰", "Free chest", "Ready to open!", "FREE") {},
                CoinOffer("🎡", "Lucky Spin", "Win up to 1,000 coins", "FREE") {},
                CoinOffer("🎯", "Daily missions", "Coins for every mission", "2") {},
                CoinOffer("💬", "Invite a friend", "You get 500 when they join", "+500") {},
            ),
            starterPrice = "₹10", onStarter = {}, packPrice = "₹10", packCoins = 3000, onPack = {},
            vipPrice = "₹50", vipActive = false, onVip = {}, onClose = {},
        )
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun boards() = shoot("boards") {
        androidx.compose.foundation.layout.Column(Modifier.background(Palette.bgTop)) {
            Cosmetics.boards.chunked(3).forEach { row ->
                androidx.compose.foundation.layout.Row {
                    row.forEach { t ->
                        androidx.compose.runtime.CompositionLocalProvider(LocalBoardTheme provides t) {
                            Box(Modifier.size(130.dp).padding(3.dp)) {
                                val players = buildPlayers(GameMode.VS_COMPUTER, 4, com.vishnu.ludo.game.PlayerColor.RED, "x")
                                LudoBoard(com.vishnu.ludo.game.LudoEngine.newGame(players, com.vishnu.ludo.game.Ruleset.CLASSIC), emptyList(), null, {}, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun shop() = shoot("shop") { ShopScreen(EconomyStore(ctx()), onBack = {}) }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun profile() = shoot("profile") {
        ProfileScreen(ProfileStore(ctx()).apply { updateName("Vishnu") }, account = "vishnu@gmail.com", isGuest = false, onEditAvatar = {}, onSignOut = {}, syncText = "☁️ Progress saved to your account", removeAdsPrice = "₹99", onOpenAchievements = {}, achievementsBadge = 2, onInvite = {}) {}
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun shopTrial() {
        val e = EconomyStore(ctx()); e.clearAll()
        e.startTrial("dice", "gold")
        shoot("shop_trial") { ShopScreen(e, onBack = {}, onWatchAd = { it() }) }
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun findingPlayers() {
        val vm = com.vishnu.ludo.online.OnlineViewModel()
        val backend = com.vishnu.ludo.online.InMemoryRoomBackend()
        vm.attach(com.vishnu.ludo.online.RoomService(backend), "me")
        vm.quickMatch(com.vishnu.ludo.online.Member("me", "Vishnu", "😎", 0), com.vishnu.ludo.game.Ruleset.CLASSIC, 4)
        shoot("finding_bot") {
            SimplePage("QUICK MATCH", {}) { FindingPlayers(vm) {} }
        }
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun game() {
        val vm = GameViewModel()
        vm.start(GameMode.VS_COMPUTER, buildPlayers(GameMode.VS_COMPUTER, 4, com.vishnu.ludo.game.PlayerColor.RED, "Vishnu"))
        shoot("game") { GameScreen(vm, true, {}) }
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun welcome() = shoot("welcome") { WelcomeScreen(com.vishnu.ludo.online.AuthManager(ctx())) }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun homeSmall() = home("home_small")

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun homeHindi() {
        val profile = ProfileStore(ctx()).apply { updateName("Vishnu") }
        val economy = EconomyStore(ctx())
        shoot("home_hindi") {
            androidx.compose.runtime.CompositionLocalProvider(LocalLanguage provides "hi") {
                Box {
                    MenuScreen(profile, true, {}, {}, economy, freeCoins = 100, onOpenSeason = {}, seasonBadge = 1, onOpenSettings = {}, onOpenLeaderboard = {}) { _, _, _, _ -> }
                }
            }
        }
    }

    private class StubGame(override val state: com.vishnu.ludo.game.GameState, override val lastResult: MatchResult?) : GameController {
        override val headline = "PLAY SOLO"
        override val rolling = false
        override val diceFace = 6
        override val movingToken: com.vishnu.ludo.game.Token? = null
        override val effects = emptyList<BoardEffect>()
        override val banner: Banner? = null
        override val turnSerial = 0
        override val viewTurns = 0
        override val turnSeconds = 20
        override val playAgainLabel = "PLAY AGAIN · 100"
        override val reactions = mapOf(com.vishnu.ludo.game.PlayerColor.GREEN to Reaction(1, "p:0"), com.vishnu.ludo.game.PlayerColor.YELLOW to Reaction(2, "e:😂"))
        override val canReact = true
        override fun movableNow() = emptyList<com.vishnu.ludo.game.Token>()
        override fun canRoll(color: com.vishnu.ludo.game.PlayerColor) = false
        override fun onDiceTapped(color: com.vishnu.ludo.game.PlayerColor) {}
        override fun onTokenTapped(token: com.vishnu.ludo.game.Token) {}
        override fun autoPlay(serial: Int) {}
        override fun isYou(p: com.vishnu.ludo.game.Player) = !p.isBot
        override fun restart() {}
        override fun quit() {}
    }

    private fun gameState(over: Boolean): com.vishnu.ludo.game.GameState {
        val players = buildPlayers(GameMode.VS_COMPUTER, 4, com.vishnu.ludo.game.PlayerColor.RED, "Vishnu")
        val s = com.vishnu.ludo.game.LudoEngine.newGame(players, com.vishnu.ludo.game.Ruleset.CLASSIC)
        return if (!over) s.copy(message = "Aarav rolled 6") else s.copy(
            phase = com.vishnu.ludo.game.Phase.GAME_OVER,
            winners = listOf(com.vishnu.ludo.game.PlayerColor.RED, com.vishnu.ludo.game.PlayerColor.GREEN, com.vishnu.ludo.game.PlayerColor.YELLOW, com.vishnu.ludo.game.PlayerColor.BLUE),
        )
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun snakes() {
        val vm = SnakesViewModel()
        vm.start(GameMode.VS_COMPUTER, buildPlayers(GameMode.VS_COMPUTER, 4, com.vishnu.ludo.game.PlayerColor.RED, "Vishnu"))
        shoot("snakes", waitMs = 2500) { SnakesScreen(vm, true, {}) }
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun seasonPass() {
        val e = EconomyStore(ctx()); e.clearAll(); e.addSeasonXp(1700); e.claimSeason(1, gold = false)
        shoot("season") { SeasonPassDialog(e, onClose = {}, onWatchAd = {}, onSpin = {}, goldPrice = "₹10") }
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun achievements() {
        val p = ProfileStore(ctx())
        p.record(MatchResult(1, 4, 12, 4, com.vishnu.ludo.game.Ruleset.CLASSIC, sixes = 30))
        shoot("achievements") { AchievementsDialog(EconomyStore(ctx()), p.achievementValues(), onClose = {}) }
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun shopStore() = shoot("shop_store") {
        ShopScreen(EconomyStore(ctx()), onBack = {}, packs = listOf(StorePack("a", 5000, "₹49", null), StorePack("b", 15000, "₹129", "POPULAR"), StorePack("c", 50000, "₹349", "BEST VALUE")), vipPrice = "₹149")
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun winScreen() = shoot("win") {
        GameScreen(StubGame(gameState(true), MatchResult(1, 4, 3, 4, com.vishnu.ludo.game.Ruleset.CLASSIC, entry = 100)), true, {})
    }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun reactionsInGame() = shoot("reactions", waitMs = 2500) { GameScreen(StubGame(gameState(false), null), true, {}) }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun leaderboardAndLevel() = shoot("level_up") { LevelUpDialog(6, 400) {} }

    @Config(sdk = [34], qualifiers = "w411dp-h731dp-xxhdpi")
    @Test fun homeMedium() = home("home_medium")

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun homeTall() = home("home_tall")
}
