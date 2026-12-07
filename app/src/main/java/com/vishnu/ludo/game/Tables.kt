package com.vishnu.ludo.game

/**
 * Coin tables for matches against the computer: everyone at the table puts in the entry fee and the winner takes
 * the whole pot. Higher tables unlock with your level and have sharper computer players. Practice is free and
 * pays the normal match rewards instead.
 */
object Tables {

    data class Table(
        val id: String,
        val name: String,
        val entry: Int,
        val unlockLevel: Int,
        /** 0..1: how often the computer plays its best move (the rest of the time it plays a random legal one). */
        val botSkill: Float,
    ) {
        val practice: Boolean get() = entry == 0
        fun pot(players: Int): Int = entry * players
    }

    val ALL: List<Table> = listOf(
        Table("practice", "Practice", 0, 1, 0.55f),
        Table("bronze", "Bronze", 100, 1, 0.7f),
        Table("silver", "Silver", 500, 3, 0.8f),
        Table("gold", "Gold", 2_500, 6, 0.9f),
        Table("diamond", "Diamond", 10_000, 10, 0.96f),
        Table("royal", "Royal", 50_000, 15, 1f),
    )

    fun byId(id: String): Table = ALL.firstOrNull { it.id == id } ?: ALL.first()

    /** Coins paid to a player at [rank] (1 = winner) when everyone paid [entry]. */
    fun payout(entry: Int, players: Int, rank: Int): Int = if (rank == 1) entry * players else 0
}
