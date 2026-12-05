package com.vishnu.ludo.ui

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Tiny 3D helper for the dice cube. No Android dependencies, so it is unit-tested on the JVM. */
data class V3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Float) = V3(x * k, y * k, z * k)
    infix fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    fun normalized(): V3 { val l = sqrt(this dot this); return V3(x / l, y / l, z / l) }
}

object DiceMath {
    /** One cube face: outward normal, in-plane axes (u right, v up) and the number printed on it. */
    data class Face(val n: V3, val u: V3, val v: V3, val value: Int)

    // Opposite faces add up to 7, like a real dice.
    val FACES = listOf(
        Face(V3(0f, 0f, 1f), V3(1f, 0f, 0f), V3(0f, 1f, 0f), 1),
        Face(V3(0f, 0f, -1f), V3(-1f, 0f, 0f), V3(0f, 1f, 0f), 6),
        Face(V3(1f, 0f, 0f), V3(0f, 0f, -1f), V3(0f, 1f, 0f), 3),
        Face(V3(-1f, 0f, 0f), V3(0f, 0f, 1f), V3(0f, 1f, 0f), 4),
        Face(V3(0f, 1f, 0f), V3(1f, 0f, 0f), V3(0f, 0f, -1f), 2),
        Face(V3(0f, -1f, 0f), V3(1f, 0f, 0f), V3(0f, 0f, 1f), 5),
    )

    /** Rotation (degrees about X, then Y) that turns face [value] towards the viewer (+Z). */
    fun baseAngles(value: Int): Pair<Float, Float> = when (value) {
        1 -> 0f to 0f
        6 -> 0f to 180f
        3 -> 0f to -90f
        4 -> 0f to 90f
        2 -> 90f to 0f
        5 -> -90f to 0f
        else -> 0f to 0f
    }

    /** Resting tilt so the top and right faces show, which is what makes it read as 3D. */
    const val TILT_X = 24f
    const val TILT_Y = -32f

    fun rotX(p: V3, deg: Float): V3 {
        val a = Math.toRadians(deg.toDouble()); val c = cos(a).toFloat(); val s = sin(a).toFloat()
        return V3(p.x, p.y * c - p.z * s, p.y * s + p.z * c)
    }

    fun rotY(p: V3, deg: Float): V3 {
        val a = Math.toRadians(deg.toDouble()); val c = cos(a).toFloat(); val s = sin(a).toFloat()
        return V3(p.x * c + p.z * s, p.y, -p.x * s + p.z * c)
    }

    /** Full transform: spin angles, then the fixed display tilt. */
    fun transform(p: V3, ax: Float, ay: Float): V3 = rotY(rotX(rotY(rotX(p, ax), ay), TILT_X), TILT_Y)

    /** Pip centres on a face in (u, v) units, v pointing up. */
    fun pips(value: Int): List<Pair<Float, Float>> {
        val grid = when (value) {
            1 -> listOf(1 to 1)
            2 -> listOf(0 to 0, 2 to 2)
            3 -> listOf(0 to 0, 1 to 1, 2 to 2)
            4 -> listOf(0 to 0, 2 to 0, 0 to 2, 2 to 2)
            5 -> listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2)
            else -> listOf(0 to 0, 0 to 1, 0 to 2, 2 to 0, 2 to 1, 2 to 2)
        }
        return grid.map { (col, row) -> (col - 1) * 0.52f to (1 - row) * 0.52f }
    }
}
