package com.vishnu.ludo.ui

import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.vishnu.ludo.game.PlayerColor
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** On a small phone the vs-computer setup must still offer START and a way back home. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-xhdpi")
class MenuScreenTest {
    @get:Rule val rule = createComposeRule()

    @Test fun vsComputerCanBeStartedAndLeft() {
        var started: GameMode? = null
        var players = 0
        rule.setContent {
            MenuScreen(profile = null, soundOn = true, onToggleSound = {}, onOpenProfile = {}) { mode, list, _, _ ->
                started = mode
                players = list.size
            }
        }
        rule.mainClock.advanceTimeBy(3000)
        rule.onNodeWithText("VS COMPUTER").performClick()
        rule.mainClock.advanceTimeBy(1500)
        rule.onNodeWithText("Back to home").performScrollTo().performClick()
        rule.mainClock.advanceTimeBy(1500)
        // Back on the home page, open the setup again and start.
        rule.onNodeWithText("VS COMPUTER").performClick()
        rule.mainClock.advanceTimeBy(1500)
        val start = rule.onNodeWithText("START").performScrollTo()
        val screen = rule.onRoot().getBoundsInRoot()
        val button = start.getUnclippedBoundsInRoot()
        val visible = start.getBoundsInRoot()
        // Fully visible: not pushed below the screen and not cut off by the panel around it.
        assertTrue(
            "START must be fully visible: unclipped $button, visible $visible, screen $screen",
            button.bottom <= screen.bottom && (visible.bottom - visible.top) >= (button.bottom - button.top) - 1.dp,
        )
        start.performClick()
        rule.waitForIdle()
        assertEquals(GameMode.VS_COMPUTER, started)
        assertTrue(players in 2..4)
    }

    @Test fun botsSitOppositeInTwoPlayerGames() {
        val list = buildPlayers(GameMode.VS_COMPUTER, 2, PlayerColor.RED)
        assertEquals(listOf(PlayerColor.RED, PlayerColor.YELLOW), list.map { it.color })
    }
}
