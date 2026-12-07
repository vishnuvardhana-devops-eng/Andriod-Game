package com.vishnu.ludo.game

/**
 * Heuristic computer opponent. Scores every legal move and plays the best one.
 * Priorities: finish > capture > escape danger > open a token > reach safety > advance, minus risk.
 */
object BotBrain {

    /**
     * Picks a move. With [skill] below 1 the computer sometimes plays a random legal move instead of its best one,
     * which is how the cheaper coin tables get easier opponents.
     */
    fun choose(state: GameState, dice: Int, options: List<Token>, skill: Float = 1f, random: kotlin.random.Random = kotlin.random.Random.Default): Token =
        if (skill < 1f && options.size > 1 && random.nextFloat() > skill) options.random(random)
        else options.maxBy { score(state, it, dice) }

    fun score(state: GameState, token: Token, dice: Int): Int {
        val outcome = LudoEngine.applyMove(state, token, dice)
        val dest = LudoEngine.destination(token, dice)
        var s = 0

        if (outcome.reachedHome) s += 1000
        outcome.captured.forEach { s += 700 + it.progress * 6 }
        if (token.inYard) s += 550

        if (token.onMainTrack && dest > LAST_TRACK) s += 380 // escapes into the coloured home path

        val before = LudoEngine.globalIndex(token.color, token.progress)
        if (before != null && !LudoEngine.isSafe(before) && threat(state, token.color, before) > 0) {
            s += 250 + token.progress * 4 // running away is worth more the further we got
        }

        val after = LudoEngine.globalIndex(token.color, dest)
        if (after != null) {
            if (LudoEngine.isSafe(after)) {
                s += 200
            } else {
                val risk = threat(outcome.state, token.color, after)
                s -= risk * (120 + dest * 5)
            }
        }

        s += dest // tie-break: push the leading token
        return s
    }

    /** Number of opponent tokens that could land on [global] with a single roll. */
    fun threat(state: GameState, ownColor: PlayerColor, global: Int): Int =
        state.tokens.count { other ->
            other.color != ownColor && other.color !in state.winners && other.onMainTrack &&
                (LudoEngine.distanceBehind(other, global) ?: 99) in 1..6
        }
}
