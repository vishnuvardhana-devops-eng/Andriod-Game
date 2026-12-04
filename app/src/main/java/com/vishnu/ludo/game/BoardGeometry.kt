package com.vishnu.ludo.game

/**
 * Maps game positions onto a 15x15 board grid. Coordinates are (column, row) with (0,0) top-left.
 *
 *   Red yard: top-left      Green yard: top-right
 *   Blue yard: bottom-left  Yellow yard: bottom-right
 *
 * Tokens travel clockwise. Each value is the cell's top-left corner; add 0.5 for the centre.
 */
object BoardGeometry {
    const val GRID = 15

    data class Cell(val col: Int, val row: Int)

    /** The 52 shared track squares, starting at Red's start square and running clockwise. */
    val TRACK: List<Cell> = buildList {
        // Left arm, top row -> towards centre
        for (c in 1..5) add(Cell(c, 6))
        // Top arm, left column -> up
        for (r in 5 downTo 0) add(Cell(6, r))
        add(Cell(7, 0))
        // Top arm, right column -> down (Green start is (8,1))
        for (r in 0..5) add(Cell(8, r))
        // Right arm, top row -> right
        for (c in 9..14) add(Cell(c, 6))
        add(Cell(14, 7))
        // Right arm, bottom row -> left (Yellow start is (13,8))
        for (c in 14 downTo 9) add(Cell(c, 8))
        // Bottom arm, right column -> down
        for (r in 9..14) add(Cell(8, r))
        add(Cell(7, 14))
        // Bottom arm, left column -> up (Blue start is (6,13))
        for (r in 14 downTo 9) add(Cell(6, r))
        // Left arm, bottom row -> left
        for (c in 5 downTo 0) add(Cell(c, 8))
        add(Cell(0, 7))
        add(Cell(0, 6))
    }

    /** The 5 coloured squares leading to the centre, in travel order. */
    val HOME_PATH: Map<PlayerColor, List<Cell>> = mapOf(
        PlayerColor.RED to (1..5).map { Cell(it, 7) },
        PlayerColor.GREEN to (1..5).map { Cell(7, it) },
        PlayerColor.YELLOW to (13 downTo 9).map { Cell(it, 7) },
        PlayerColor.BLUE to (13 downTo 9).map { Cell(7, it) },
    )

    /** Top-left corner of each 6x6 yard. */
    val YARD_ORIGIN: Map<PlayerColor, Cell> = mapOf(
        PlayerColor.RED to Cell(0, 0),
        PlayerColor.GREEN to Cell(9, 0),
        PlayerColor.YELLOW to Cell(9, 9),
        PlayerColor.BLUE to Cell(0, 9),
    )

    /** Centres of the four waiting spots inside a yard, relative to its origin. */
    val YARD_SPOTS: List<Pair<Float, Float>> = listOf(2f to 2f, 4f to 2f, 2f to 4f, 4f to 4f)

    /** Where finished tokens rest inside the centre triangle of their colour. */
    val FINISH_SPOT: Map<PlayerColor, Pair<Float, Float>> = mapOf(
        PlayerColor.RED to (6.55f to 7.5f),
        PlayerColor.GREEN to (7.5f to 6.55f),
        PlayerColor.YELLOW to (8.45f to 7.5f),
        PlayerColor.BLUE to (7.5f to 8.45f),
    )

    /** Centre of a token in grid units. */
    fun tokenCenter(token: Token): Pair<Float, Float> = when {
        token.inYard -> {
            val o = YARD_ORIGIN.getValue(token.color)
            val (dx, dy) = YARD_SPOTS[token.id]
            (o.col + dx) to (o.row + dy)
        }
        token.isFinished -> FINISH_SPOT.getValue(token.color)
        token.inHomePath -> HOME_PATH.getValue(token.color)[token.progress - LAST_TRACK - 1].center()
        else -> TRACK[LudoEngine.globalIndex(token.color, token.progress)!!].center()
    }

    /** Key identifying the square a token stands on, used to fan out stacked tokens. */
    fun squareKey(token: Token): String = when {
        token.inYard -> "yard-${token.color}-${token.id}"
        token.isFinished -> "finish-${token.color}"
        token.inHomePath -> "home-${token.color}-${token.progress}"
        else -> "track-${LudoEngine.globalIndex(token.color, token.progress)}"
    }

    private fun Cell.center() = (col + 0.5f) to (row + 0.5f)

    /**
     * Number of clockwise quarter turns that bring [color]'s yard to the bottom-left of the screen.
     * Yards sit clockwise as TL=Red, TR=Green, BR=Yellow, BL=Blue.
     */
    fun turnsToBottomLeft(color: PlayerColor): Int = (3 - color.ordinal + 4) % 4

    /** Rotates a grid point clockwise by [turns] quarter turns around the board centre. */
    fun rotate(x: Float, y: Float, turns: Int): Pair<Float, Float> {
        var px = x
        var py = y
        repeat(((turns % 4) + 4) % 4) {
            val nx = GRID - py
            py = px
            px = nx
        }
        return px to py
    }

    /** The colour whose yard appears in screen corner [corner] (0=TL, 1=TR, 2=BR, 3=BL) after [turns]. */
    fun colorAtCorner(corner: Int, turns: Int): PlayerColor = PlayerColor.entries[((corner - turns) % 4 + 4) % 4]
}
