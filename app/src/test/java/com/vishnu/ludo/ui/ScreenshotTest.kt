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

    private fun shoot(name: String, content: @Composable () -> Unit) {
        assumeTrue(System.getProperty("screenshots") == "true")
        rule.mainClock.autoAdvance = false
        rule.setContent(content)
        rule.mainClock.advanceTimeBy(4000)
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
        rule.onNodeWithText("VS COMPUTER").performClick()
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
    @Test fun shop() = shoot("shop") { ShopScreen(EconomyStore(ctx()), onBack = {}) }

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun profile() = shoot("profile") {
        ProfileScreen(ProfileStore(ctx()).apply { updateName("Vishnu") }, account = "vishnu@gmail.com", isGuest = false, onEditAvatar = {}, onSignOut = {}, syncText = "☁️ Progress saved to your account", removeAdsPrice = "₹99") {}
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

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun leaderboardAndLevel() = shoot("level_up") { LevelUpDialog(6, 400) {} }

    @Config(sdk = [34], qualifiers = "w411dp-h731dp-xxhdpi")
    @Test fun homeMedium() = home("home_medium")

    @Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
    @Test fun homeTall() = home("home_tall")
}
