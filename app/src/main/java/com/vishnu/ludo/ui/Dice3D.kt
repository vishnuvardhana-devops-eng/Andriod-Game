package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.max

private val LIGHT = V3(-0.45f, 0.75f, 0.55f).normalized()

/**
 * A real 3D dice: a lit cube with perspective that tumbles while [rolling] and settles with a springy
 * spin onto [face], tilted so three sides are visible. Colours come from the equipped [DiceSkin].
 */
@Composable
fun Dice3D(
    face: Int,
    rolling: Boolean,
    modifier: Modifier = Modifier,
    skin: DiceSkin = LocalDiceSkin.current,
    dimmed: Boolean = false,
) {
    val start = remember { DiceMath.baseAngles(face) }
    val ax = remember { Animatable(start.first) }
    val ay = remember { Animatable(start.second) }
    val landFace = if (rolling) -1 else face

    LaunchedEffect(rolling, landFace) {
        if (rolling) {
            coroutineScope {
                launch { while (isActive) ax.animateTo(ax.value + 360f, tween(380, easing = LinearEasing)) }
                launch { while (isActive) ay.animateTo(ay.value + 360f, tween(520, easing = LinearEasing)) }
            }
        } else {
            val (bx, by) = DiceMath.baseAngles(face)
            // Always finish spinning forwards, never snap backwards.
            val tx = bx + 360f * ceil((ax.value - bx) / 360f)
            val ty = by + 360f * ceil((ay.value - by) / 360f)
            coroutineScope {
                launch { ax.animateTo(tx, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
                launch { ay.animateTo(ty, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
            }
        }
    }

    Canvas(modifier.graphicsLayer { alpha = if (dimmed) 0.35f else 1f }) {
        val half = size.minDimension / 2
        val s = half / 1.85f
        val center = Offset(size.width / 2, size.height / 2 - half * 0.06f)
        val camera = 7f
        fun project(p: V3): Offset {
            val f = camera / (camera - p.z)
            return Offset(center.x + p.x * s * f, center.y - p.y * s * f)
        }

        // Soft contact shadow.
        drawOval(
            Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.38f), Color.Transparent), center = Offset(center.x, center.y + s * 1.55f), radius = s * 1.4f),
            topLeft = Offset(center.x - s * 1.4f, center.y + s * 1.25f),
            size = Size(s * 2.8f, s * 0.6f),
        )

        val a = ax.value
        val b = ay.value
        val faces = DiceMath.FACES
            .map { f -> f to DiceMath.transform(f.n, a, b) }
            .filter { (_, n) -> n.z > 0.02f }
            .sortedBy { (_, n) -> n.z }

        for ((f, n) in faces) {
            val corners = listOf(
                f.n - f.u + f.v, f.n + f.u + f.v, f.n + f.u - f.v, f.n - f.u - f.v,
            ).map { project(DiceMath.transform(it, a, b)) }
            val path = Path().apply {
                moveTo(corners[0].x, corners[0].y)
                for (i in 1..3) lineTo(corners[i].x, corners[i].y)
                close()
            }
            val light = 0.38f + 0.62f * max(0f, n dot LIGHT)
            val base = lerp(skin.faceDark, skin.faceLight, light)
            drawPath(
                path,
                Brush.linearGradient(
                    listOf(lerp(base, Color.White, 0.18f * light), base, lerp(base, skin.faceDark, 0.25f)),
                    start = corners[0],
                    end = corners[2],
                ),
            )
            // Bevelled edge.
            drawPath(path, skin.edge.copy(alpha = 0.55f), style = Stroke(width = s * 0.09f, join = StrokeJoin.Round))
            drawPath(path, Color.White.copy(alpha = 0.35f * light), style = Stroke(width = s * 0.03f, join = StrokeJoin.Round))

            // Pips, projected onto the face so they foreshorten with it.
            val pipColor = if (f.value == 1) skin.pipOne else skin.pip
            val r = if (f.value == 1) 0.26f else 0.17f
            for ((pu, pv) in DiceMath.pips(f.value)) {
                val c3 = f.n * 1.002f + f.u * pu + f.v * pv
                val pip = Path()
                for (k in 0 until 16) {
                    val t = (k / 16f) * 2f * Math.PI.toFloat()
                    val p = c3 + f.u * (kotlin.math.cos(t) * r) + f.v * (kotlin.math.sin(t) * r)
                    val o = project(DiceMath.transform(p, a, b))
                    if (k == 0) pip.moveTo(o.x, o.y) else pip.lineTo(o.x, o.y)
                }
                pip.close()
                drawPath(pip, lerp(pipColor, Color.Black, 0.25f * (1 - light)))
                drawPath(pip, Color.Black.copy(alpha = 0.18f), style = Stroke(s * 0.025f))
            }
        }
    }
}
