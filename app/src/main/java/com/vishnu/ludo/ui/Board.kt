package com.vishnu.ludo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import com.vishnu.ludo.game.BoardGeometry
import com.vishnu.ludo.game.BoardGeometry.GRID
import com.vishnu.ludo.game.GameState
import com.vishnu.ludo.game.LudoEngine
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.Token
import kotlin.math.PI
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

/** Inset (in cells) between the board edge and the playing grid, leaving room for the frame. */
private const val FRAME = 0.28f

@Composable
fun LudoBoard(
    state: GameState,
    movable: List<Token>,
    movingToken: Token?,
    onTokenTap: (Token) -> Unit,
    modifier: Modifier = Modifier,
    effects: List<BoardEffect> = emptyList(),
    turns: Int = 0,
) {
    // Each square hop follows a small arc.
    val hop = remember { Animatable(0f) }
    LaunchedEffect(movingToken) {
        if (movingToken != null) {
            hop.snapTo(0f)
            hop.animateTo(1f, tween(140))
        }
    }

    val theme = LocalBoardTheme.current
    // Fan out tokens that share a square so every one stays visible and tappable.
    val groups = state.tokens.filter { !it.inYard }.groupBy { BoardGeometry.squareKey(it) }
    val targets = state.tokens.map { t ->
        val (cx, cy) = BoardGeometry.tokenCenter(t)
        val group = groups[BoardGeometry.squareKey(t)].orEmpty()
        val k = group.size
        val idx = group.indexOfFirst { it.sameAs(t) }
        val spread = if (k >= 3) 0.24f else 0.2f
        val (ox, oy) = when {
            k <= 1 -> 0f to 0f
            k == 2 -> (if (idx == 0) -spread else spread) to 0f
            k == 3 -> listOf(-spread to 0.08f, spread to 0.08f, 0f to -0.12f)[idx]
            else -> listOf(-spread to -0.16f, spread to -0.16f, -spread to 0.14f, spread to 0.14f)[idx % 4]
        }
        val (rx, ry) = BoardGeometry.rotate(cx, cy, turns)
        Offset(rx + ox, ry + oy) to (when { k >= 3 -> 0.78f; k == 2 -> 0.9f; else -> 1.28f })
    }

    // Pawns that just went back to base (captured): they fly home in a spinning arc.
    fun keyOf(t: Token) = "${t.color}-${t.id}"
    val yardNow = state.tokens.filter { it.inYard }.map(::keyOf).toSet()
    val prevYard = remember { mutableStateOf(yardNow) }
    val newlyHome = yardNow - prevYard.value
    androidx.compose.runtime.SideEffect { prevYard.value = yardNow }
    val flights = remember { androidx.compose.runtime.mutableStateMapOf<String, Float>() }
    val flightScope = androidx.compose.runtime.rememberCoroutineScope()
    if (newlyHome.isNotEmpty()) {
        androidx.compose.runtime.LaunchedEffect(newlyHome) {
            newlyHome.forEach { k ->
                flightScope.launch {
                    val a = Animatable(0f)
                    a.animateTo(1f, tween(FLIGHT_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { flights[k] = value }
                    flights.remove(k)
                }
            }
        }
    }

    // Each token glides to its target: hops use a quick tween, captured ones fly, the rest settle with a spring.
    val animated = state.tokens.mapIndexed { i, t ->
        val isMoving = movingToken?.sameAs(t) == true
        val flying = keyOf(t) in newlyHome || keyOf(t) in flights
        val pos by animateOffsetAsState(
            targetValue = targets[i].first,
            animationSpec = when {
                isMoving -> tween(130)
                flying -> tween(FLIGHT_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                else -> spring(dampingRatio = 0.75f, stiffness = 220f)
            },
            label = "token-${t.color}-${t.id}",
        )
        pos
    }

    // Glowing footprints on the last squares the moving pawn hopped over.
    val trail = remember { androidx.compose.runtime.mutableStateListOf<Pair<Offset, PlayerColor>>() }
    androidx.compose.runtime.LaunchedEffect(movingToken) {
        val m = movingToken
        if (m != null && !m.inYard) {
            val (cx, cy) = BoardGeometry.tokenCenter(m)
            val (rx, ry) = BoardGeometry.rotate(cx, cy, turns)
            trail.add(Offset(rx, ry) to m.color)
            while (trail.size > 4) trail.removeAt(0)
        } else {
            kotlinx.coroutines.delay(300)
            trail.clear()
        }
    }

    val pulse = rememberInfiniteTransition(label = "pulse")
    val phase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

    val latestMovable by rememberUpdatedState(movable)
    val latestPositions by rememberUpdatedState(animated)
    val latestTokens by rememberUpdatedState(state.tokens)

    Box(
        modifier
            .aspectRatio(1f)
            .drawWithCache {
                val u = size.width / (GRID + FRAME * 2)
                onDrawBehind { drawBoard(u, Offset(FRAME * u, FRAME * u), turns, theme) }
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val u = size.width / (GRID + FRAME * 2)
                    val gx = tap.x / u - FRAME
                    val gy = tap.y / u - FRAME
                    val hit = latestMovable.minByOrNull { m ->
                        val i = latestTokens.indexOfFirst { it.sameAs(m) }
                        val p = latestPositions[i]
                        // The pawn's head is drawn above its square, so accept taps slightly higher too.
                        abs(p.x - gx) + abs(p.y - 0.2f - gy)
                    }
                    if (hit != null) {
                        val p = latestPositions[latestTokens.indexOfFirst { it.sameAs(hit) }]
                        if (abs(p.x - gx) < 0.9f && abs(p.y - 0.2f - gy) < 1.0f) onTokenTap(hit)
                    }
                }
            },
    ) {
        val pawnShape = LocalPawnStyle.current.shape
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / (GRID + FRAME * 2)
            val origin = Offset(FRAME * u, FRAME * u)
            fun px(p: Offset) = Offset(origin.x + p.x * u, origin.y + p.y * u)

            // Footprints, older ones fainter.
            trail.forEachIndexed { i, (p, color) ->
                val tone = Palette.of(color)
                val a = (i + 1f) / (trail.size + 1f)
                val c = px(p) + Offset(0f, 0.3f * u)
                drawOval(
                    Brush.radialGradient(listOf(tone.light.copy(alpha = 0.75f * a), Color.Transparent), center = c, radius = 0.5f * u),
                    topLeft = Offset(c.x - 0.5f * u, c.y - 0.25f * u), size = Size(u, 0.5f * u),
                )
            }

            // Pulsing rings under pawns the player can move.
            movable.forEach { m ->
                val i = state.tokens.indexOfFirst { it.sameAs(m) }
                val c = px(animated[i]) + Offset(0f, 0.28f * u)
                val grow = 0.35f + phase * 0.35f
                drawOval(
                    color = Color.White.copy(alpha = 0.9f * (1f - phase)),
                    topLeft = Offset(c.x - grow * u, c.y - grow * u * 0.45f),
                    size = Size(grow * 2 * u, grow * u * 0.9f),
                    style = Stroke(width = 0.07f * u),
                )
            }

            // Draw back-to-front so lower pawns overlap higher ones; the moving pawn is always on top.
            val order = state.tokens.indices.sortedWith(
                compareBy<Int> { movingToken?.sameAs(state.tokens[it]) == true }.thenBy { animated[it].y }
            )
            for (i in order) {
                val t = state.tokens[i]
                val base = px(animated[i]) + Offset(0f, 0.38f * u * targets[i].second)
                val isMovable = movable.any { it.sameAs(t) }
                val isMoving = movingToken?.sameAs(t) == true
                val flight = flights[keyOf(t)] ?: if (keyOf(t) in newlyHome) 0f else null
                val lift = when {
                    flight != null -> sin(flight * PI.toFloat()) * 2.4f * u
                    isMoving -> (0.08f + sin(hop.value * PI.toFloat()) * 0.45f) * u
                    isMovable -> abs(sin(phase * PI.toFloat())) * 0.18f * u
                    else -> 0f
                }
                if (flight != null && flight < 1f) {
                    // Tumbling through the air.
                    rotate(flight * 540f, pivot = base - Offset(0f, lift + 0.5f * u)) {
                        drawPawn(base, u, Palette.of(t.color), scale = targets[i].second * (1f + 0.25f * sin(flight * PI.toFloat())), lift = lift, shape = pawnShape)
                    }
                } else {
                    drawPawn(base, u, Palette.of(t.color), scale = targets[i].second, lift = lift, shape = pawnShape)
                }
            }
        }
        val shown = effects.map { e ->
            val (x, y) = BoardGeometry.rotate(e.x, e.y, turns)
            e.copy(x = x, y = y)
        }
        BurstLayer(shown, FRAME, GRID, Modifier.fillMaxSize())
    }
}

private const val FLIGHT_MS = 750

/** Static board artwork. Cached by drawWithCache, so it is only rebuilt when the size changes. */
internal fun DrawScope.drawBoard(u: Float, o: Offset, turns: Int, theme: BoardTheme) {
    val full = size.width
    val corner = CornerRadius(u * 0.6f)
    // Ground shadow and the board's visible thickness, so it reads as a solid 3D slab on the table.
    drawRoundRect(Color.Black.copy(alpha = 0.22f), topLeft = Offset(-u * 0.1f, u * 0.62f), size = Size(full + u * 0.2f, full), cornerRadius = corner)
    drawRoundRect(Color.Black.copy(alpha = 0.3f), topLeft = Offset(0f, u * 0.45f), size = Size(full, full), cornerRadius = corner)
    drawRoundRect(
        Brush.verticalGradient(listOf(theme.frameEdge, lerp(theme.frameEdge, Color.Black, 0.45f)), startY = full * 0.6f, endY = full + u * 0.35f),
        topLeft = Offset(0f, u * 0.35f),
        size = Size(full, full),
        cornerRadius = corner,
    )
    // Top face of the frame.
    drawRoundRect(
        Brush.linearGradient(theme.frame, start = Offset.Zero, end = Offset(full, full)),
        size = Size(full, full),
        cornerRadius = corner,
    )
    // Bevel: bright top-left edge, dark inner groove.
    drawRoundRect(
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.75f), Color.Transparent, Color.Black.copy(alpha = 0.25f)), start = Offset.Zero, end = Offset(full, full)),
        size = Size(full, full),
        cornerRadius = corner,
        style = Stroke(u * 0.07f),
    )
    drawRoundRect(
        theme.frameEdge.copy(alpha = 0.65f),
        topLeft = Offset(u * 0.12f, u * 0.12f),
        size = Size(full - u * 0.24f, full - u * 0.24f),
        cornerRadius = CornerRadius(u * 0.45f),
        style = Stroke(u * 0.05f),
    )
    // Inset shadow where the playing surface sinks into the frame.
    drawRect(Color.Black.copy(alpha = 0.35f), topLeft = o - Offset(u * 0.04f, u * 0.04f), size = Size(GRID * u + u * 0.08f, GRID * u + u * 0.08f))
    drawRect(theme.cell, topLeft = o, size = Size(GRID * u, GRID * u))
    rotate(90f * turns, pivot = Offset(full / 2, full / 2)) { drawGrid(u, o, theme) }
}

/** Yards, track, home paths and centre, drawn in Red-top-left orientation (the caller rotates it). */
private fun DrawScope.drawGrid(u: Float, o: Offset, theme: BoardTheme) {

    fun cell(c: Int, r: Int) = Offset(o.x + c * u, o.y + r * u)
    val line = theme.line
    val lineW = u * 0.035f
    val dark = theme.art == BoardArt.NEON || theme.art == BoardArt.STARRY

    // Yards.
    for (color in PlayerColor.entries) {
        val tone = Palette.of(color)
        val yo = BoardGeometry.YARD_ORIGIN.getValue(color)
        val tl = cell(yo.col, yo.row)
        drawRect(
            Brush.linearGradient(listOf(tone.light, tone.base, tone.dark), start = tl, end = tl + Offset(6 * u, 6 * u)),
            topLeft = tl,
            size = Size(6 * u, 6 * u),
        )
        // Glossy diagonal sheen across the yard.
        val sheen = Path().apply {
            moveTo(tl.x, tl.y); lineTo(tl.x + 6 * u, tl.y); lineTo(tl.x, tl.y + 6 * u); close()
        }
        drawPath(sheen, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), start = tl, end = tl + Offset(3 * u, 3 * u)))
        // Decorative studs in the yard corners.
        listOf(0.38f to 0.38f, 5.62f to 0.38f, 0.38f to 5.62f, 5.62f to 5.62f).forEach { (dx, dy) ->
            drawCircle(Color.White.copy(alpha = 0.55f), radius = 0.12f * u, center = tl + Offset(dx * u, dy * u))
        }
        // Inner court with a subtle shadow, in the board's art style.
        val inner = tl + Offset(0.75f * u, 0.75f * u)
        drawRoundRect(Color.Black.copy(alpha = 0.18f), topLeft = inner + Offset(0f, 0.08f * u), size = Size(4.5f * u, 4.5f * u), cornerRadius = CornerRadius(0.45f * u))
        drawCourt(theme, inner, 4.5f * u, tone, u)
        drawRoundRect(
            Brush.linearGradient(listOf(Color.White, Color.Transparent, Color.Black.copy(alpha = 0.15f)), start = inner, end = inner + Offset(4.5f * u, 4.5f * u)),
            topLeft = inner, size = Size(4.5f * u, 4.5f * u), cornerRadius = CornerRadius(0.45f * u), style = Stroke(0.08f * u),
        )
        // Four pockets where pawns wait.
        for ((dx, dy) in BoardGeometry.YARD_SPOTS) {
            val c = tl + Offset(dx * u, dy * u)
            drawCircle(tone.dark, radius = 0.66f * u, center = c + Offset(0f, 0.05f * u))
            drawCircle(
                Brush.radialGradient(listOf(tone.base, tone.light), center = c - Offset(0.15f * u, 0.15f * u), radius = 0.8f * u),
                radius = 0.62f * u,
                center = c,
            )
            // Recessed look: shade the top inside edge, light the bottom lip.
            drawCircle(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent), startY = c.y - 0.62f * u, endY = c.y + 0.1f * u),
                radius = 0.62f * u, center = c,
            )
            drawArc(Color.White.copy(alpha = 0.6f), 20f, 140f, false, topLeft = c - Offset(0.62f * u, 0.62f * u), size = Size(1.24f * u, 1.24f * u), style = Stroke(0.05f * u))
        }
        drawRect(tone.dark, topLeft = tl, size = Size(6 * u, 6 * u), style = Stroke(lineW))
    }

    // Track squares.
    BoardGeometry.TRACK.forEachIndexed { g, c ->
        val tl = cell(c.col, c.row)
        val startOwner = PlayerColor.entries.firstOrNull { it.startIndex == g }
        if (startOwner != null) {
            drawRect(Brush.linearGradient(listOf(Palette.of(startOwner).light, Palette.of(startOwner).base), start = tl, end = tl + Offset(u, u)), topLeft = tl, size = Size(u, u))
        } else {
            drawTrackCell(theme, tl, u, g)
        }
        drawRect(line, topLeft = tl, size = Size(u, u), style = Stroke(lineW))
        val center = tl + Offset(u / 2, u / 2)
        if (LudoEngine.isSafe(g)) {
            val star = starPath(center, 0.36f * u)
            if (startOwner != null) {
                drawPath(star, Color.White.copy(alpha = 0.9f))
            } else if (dark) {
                drawPath(star, theme.accent.copy(alpha = 0.85f))
            } else {
                drawPath(star, lerp(theme.cell, Color(0xFF8E88A8), 0.25f))
                drawPath(star, lerp(theme.line, Color(0xFF8E88A8), 0.5f), style = Stroke(0.05f * u))
            }
        }
    }

    // Coloured home paths and the arrow that marks each entrance.
    for (color in PlayerColor.entries) {
        val tone = Palette.of(color)
        BoardGeometry.HOME_PATH.getValue(color).forEach { c ->
            val tl = cell(c.col, c.row)
            drawRect(Brush.linearGradient(listOf(tone.light, tone.base), start = tl, end = tl + Offset(u, u)), topLeft = tl, size = Size(u, u))
            drawRect(line, topLeft = tl, size = Size(u, u), style = Stroke(lineW))
        }
        val entry = BoardGeometry.TRACK[LudoEngine.globalIndex(color, 50)!!]
        val first = BoardGeometry.HOME_PATH.getValue(color).first()
        val dir = Offset((first.col - entry.col).toFloat(), (first.row - entry.row).toFloat())
        val c = cell(entry.col, entry.row) + Offset(u / 2, u / 2)
        val perp = Offset(-dir.y, dir.x)
        val arrow = Path().apply {
            val tip = c + dir * (0.32f * u)
            val back = c - dir * (0.28f * u)
            moveTo(tip.x, tip.y)
            lineTo(back.x + perp.x * 0.28f * u, back.y + perp.y * 0.28f * u)
            lineTo(back.x - perp.x * 0.28f * u, back.y - perp.y * 0.28f * u)
            close()
        }
        drawPath(arrow, tone.base)
    }

    // Centre: four triangles meeting in the middle.
    val m = cell(6, 6)
    val tl = m
    val tr = m + Offset(3 * u, 0f)
    val br = m + Offset(3 * u, 3 * u)
    val bl = m + Offset(0f, 3 * u)
    val mid = m + Offset(1.5f * u, 1.5f * u)
    fun tri(a: Offset, b: Offset, tone: Tone) {
        val p = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(mid.x, mid.y); close() }
        drawPath(p, Brush.linearGradient(listOf(tone.light, tone.base, tone.dark), start = (a + b) / 2f, end = mid))
        drawPath(p, Color.White.copy(alpha = 0.7f), style = Stroke(lineW * 1.4f))
    }
    tri(tl, bl, Palette.red)
    tri(tl, tr, Palette.green)
    tri(tr, br, Palette.yellow)
    tri(bl, br, Palette.blue)
    drawGem(mid, 0.55f * u)

    drawRect(Palette.boardFrame.copy(alpha = 0.6f), topLeft = o, size = Size(GRID * u, GRID * u), style = Stroke(lineW * 2))
}

/** A track square in the board's art style. [g] is its index, used to vary the pattern. */
private fun DrawScope.drawTrackCell(theme: BoardTheme, tl: Offset, u: Float, g: Int) {
    val size = Size(u, u)
    val c = theme.cell
    when (theme.art) {
        BoardArt.WOOD -> {
            drawRect(Brush.verticalGradient(listOf(lerp(c, Color.White, 0.15f), c, lerp(c, theme.accent, 0.4f)), startY = tl.y, endY = tl.y + u), topLeft = tl, size = size)
            // Grain.
            for (k in 0 until 3) {
                val y = tl.y + u * (0.25f + k * 0.25f) + ((g * 7 + k * 3) % 5 - 2) * u * 0.02f
                val path = Path().apply { moveTo(tl.x, y); quadraticTo(tl.x + u * 0.5f, y + u * 0.08f * (if ((g + k) % 2 == 0) 1 else -1), tl.x + u, y) }
                drawPath(path, theme.accent.copy(alpha = 0.45f), style = Stroke(u * 0.025f))
            }
        }
        BoardArt.MARBLE -> {
            drawRect(Brush.linearGradient(listOf(Color.White, c, Color(0xFFEDEAE4)), start = tl, end = tl + Offset(u, u)), topLeft = tl, size = size)
            val path = Path().apply {
                val s0 = (g % 4) * 0.2f
                moveTo(tl.x, tl.y + u * (0.2f + s0)); cubicTo(tl.x + u * 0.3f, tl.y + u * 0.1f, tl.x + u * 0.6f, tl.y + u * 0.9f, tl.x + u, tl.y + u * (0.6f - s0 / 2))
            }
            drawPath(path, theme.accent.copy(alpha = 0.35f), style = Stroke(u * 0.02f))
        }
        BoardArt.STADIUM -> {
            drawRect(if (g % 2 == 0) c else lerp(c, Color(0xFFE3F5E0), 0.8f), topLeft = tl, size = size)
        }
        BoardArt.NEON -> {
            drawRect(c, topLeft = tl, size = size)
            drawRect(theme.line.copy(alpha = 0.12f), topLeft = tl + Offset(u * 0.12f, u * 0.12f), size = Size(u * 0.76f, u * 0.76f))
        }
        BoardArt.STARRY -> {
            drawRect(Brush.verticalGradient(listOf(lerp(c, Color.White, 0.08f), c), startY = tl.y, endY = tl.y + u), topLeft = tl, size = size)
            val sx = ((g * 37) % 10) / 10f
            val sy = ((g * 53) % 10) / 10f
            drawCircle(theme.accent.copy(alpha = 0.7f), radius = u * 0.035f, center = tl + Offset(u * (0.15f + sx * 0.7f), u * (0.15f + sy * 0.7f)))
        }
        BoardArt.CANDY -> {
            drawRect(c, topLeft = tl, size = size)
            if (g % 3 == 0) drawCircle(Color(0xFFFFC2DD).copy(alpha = 0.6f), radius = u * 0.12f, center = tl + Offset(u * 0.3f, u * 0.3f))
        }
        BoardArt.RANGOLI -> {
            drawRect(c, topLeft = tl, size = size)
            drawCircle(theme.line.copy(alpha = 0.25f), radius = u * 0.08f, center = tl + Offset(u / 2, u / 2))
        }
        BoardArt.OCEAN -> {
            drawRect(Brush.verticalGradient(listOf(c, lerp(c, Color(0xFFE8D6A8), 0.4f)), startY = tl.y, endY = tl.y + u), topLeft = tl, size = size)
        }
        else -> drawRect(Brush.verticalGradient(listOf(c, lerp(c, Color(0xFFDAD6E6), 0.5f)), startY = tl.y, endY = tl.y + u), topLeft = tl, size = size)
    }
}

/** The inner court of a yard (where the four pockets sit), in the board's art style. */
private fun DrawScope.drawCourt(theme: BoardTheme, tl: Offset, w: Float, tone: Tone, u: Float) {
    val size = Size(w, w)
    val r = CornerRadius(0.45f * u)
    val court = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(tl.x, tl.y, tl.x + w, tl.y + w, r)) }
    val centre = tl + Offset(w / 2, w / 2)
    when (theme.art) {
        BoardArt.WOOD -> {
            drawPath(court, Brush.linearGradient(listOf(Color(0xFFE8C08A), Color(0xFFC98E55), Color(0xFFA86A35)), start = tl, end = tl + Offset(w, w)))
            clipPath(court) {
                for (k in 0 until 9) {
                    val y = tl.y + w * (k + 0.5f) / 9f
                    val path = Path().apply { moveTo(tl.x, y); cubicTo(tl.x + w * 0.3f, y - u * 0.15f, tl.x + w * 0.7f, y + u * 0.15f, tl.x + w, y) }
                    drawPath(path, Color(0xFF7A4A1E).copy(alpha = 0.35f), style = Stroke(u * 0.04f))
                }
            }
        }
        BoardArt.STADIUM -> {
            drawPath(court, Color(0xFF3FAE52))
            clipPath(court) {
                for (k in 0 until 6) if (k % 2 == 0) drawRect(Color(0xFF52C266), topLeft = Offset(tl.x, tl.y + w * k / 6f), size = Size(w, w / 6f))
                // Pitch in the middle.
                drawRect(Color(0xFFE3D39A), topLeft = centre - Offset(w * 0.08f, w * 0.3f), size = Size(w * 0.16f, w * 0.6f))
                drawCircle(Color.White.copy(alpha = 0.5f), radius = w * 0.42f, center = centre, style = Stroke(u * 0.05f))
            }
        }
        BoardArt.NEON -> {
            drawPath(court, Color(0xFF0B0626))
            drawPath(court, tone.light, style = Stroke(u * 0.09f))
            drawPath(court, Brush.radialGradient(listOf(tone.base.copy(alpha = 0.35f), Color.Transparent), center = centre, radius = w * 0.7f))
        }
        BoardArt.STARRY -> {
            drawPath(court, Brush.radialGradient(listOf(Color(0xFF2E2A7A), Color(0xFF0E0B33)), center = centre, radius = w * 0.75f))
            clipPath(court) {
                for (k in 0 until 14) {
                    val x = ((k * 37) % 100) / 100f
                    val y = ((k * 61) % 100) / 100f
                    drawCircle(Color.White.copy(alpha = 0.4f + (k % 3) * 0.2f), radius = u * (0.03f + (k % 3) * 0.02f), center = tl + Offset(w * x, w * y))
                }
                drawCircle(Color(0xFFFFF4C2), radius = u * 0.35f, center = tl + Offset(w * 0.8f, w * 0.18f))
                drawCircle(Color(0xFF2E2A7A), radius = u * 0.3f, center = tl + Offset(w * 0.86f, w * 0.13f))
            }
            drawPath(court, tone.light.copy(alpha = 0.8f), style = Stroke(u * 0.06f))
        }
        BoardArt.CANDY -> {
            drawPath(court, Color(0xFFFFF0F7))
            clipPath(court) {
                for (i in 0 until 5) for (j in 0 until 5) {
                    drawCircle(tone.light.copy(alpha = 0.45f), radius = u * 0.12f, center = tl + Offset(w * (i + 0.5f) / 5f, w * (j + 0.5f) / 5f))
                }
            }
        }
        BoardArt.RANGOLI -> {
            drawPath(court, Color(0xFFFFF6E5))
            // Petals in rings, in the yard's colour.
            for ((ring, count) in listOf(0.38f to 12, 0.26f to 8)) {
                for (k in 0 until count) {
                    val a = k * 2 * Math.PI / count
                    val p = centre + Offset((kotlin.math.cos(a) * w * ring).toFloat(), (kotlin.math.sin(a) * w * ring).toFloat())
                    rotate(Math.toDegrees(a).toFloat() + 90f, pivot = p) {
                        drawOval(if (ring > 0.3f) tone.base.copy(alpha = 0.55f) else Palette.gold.copy(alpha = 0.7f), topLeft = p - Offset(u * 0.12f, u * 0.28f), size = Size(u * 0.24f, u * 0.56f))
                    }
                }
            }
            drawCircle(tone.dark.copy(alpha = 0.4f), radius = w * 0.1f, center = centre)
        }
        BoardArt.OCEAN -> {
            drawPath(court, Brush.verticalGradient(listOf(Color(0xFF9BE8F2), Color(0xFF3CB6D3)), startY = tl.y, endY = tl.y + w))
            clipPath(court) {
                for (k in 0 until 5) {
                    val y = tl.y + w * (k + 0.6f) / 5f
                    val path = Path().apply {
                        moveTo(tl.x, y)
                        for (i in 0 until 4) { val x0 = tl.x + w * i / 4f; quadraticTo(x0 + w / 8f, y - u * 0.25f, x0 + w / 4f, y) }
                    }
                    drawPath(path, Color.White.copy(alpha = 0.45f), style = Stroke(u * 0.05f))
                }
            }
        }
        BoardArt.MARBLE -> {
            drawPath(court, Brush.linearGradient(listOf(Color.White, Color(0xFFF1EEE8), Color(0xFFE4E0D8)), start = tl, end = tl + Offset(w, w)))
            clipPath(court) {
                for (k in 0 until 3) {
                    val path = Path().apply { moveTo(tl.x, tl.y + w * (0.2f + k * 0.3f)); cubicTo(tl.x + w * 0.4f, tl.y + w * (k * 0.3f), tl.x + w * 0.6f, tl.y + w * (0.5f + k * 0.2f), tl.x + w, tl.y + w * (0.3f + k * 0.25f)) }
                    drawPath(path, Color(0xFF9AA0AE).copy(alpha = 0.4f), style = Stroke(u * 0.03f))
                }
            }
            drawPath(court, Palette.gold, style = Stroke(u * 0.06f))
        }
        BoardArt.PALACE -> {
            drawPath(court, Brush.radialGradient(listOf(Color(0xFFFFFDF5), Color(0xFFF1E6FF)), center = centre, radius = w * 0.75f))
            drawCircle(Palette.gold.copy(alpha = 0.5f), radius = w * 0.4f, center = centre, style = Stroke(u * 0.05f))
            drawPath(court, Palette.gold, style = Stroke(u * 0.06f))
        }
        BoardArt.CLASSIC -> drawRoundRect(
            Brush.linearGradient(listOf(Color.White, theme.cell, Color(0xFFE6E2F0)), start = tl, end = tl + Offset(w, w)),
            topLeft = tl, size = size, cornerRadius = r,
        )
    }
}

/** Faceted golden gem in the centre of the board. */
private fun DrawScope.drawGem(c: Offset, r: Float) {
    val sides = 8
    fun pt(i: Int, rad: Float): Offset {
        val a = Math.toRadians(-90.0 + i * 360.0 / sides + 22.5)
        return Offset(c.x + rad * kotlin.math.cos(a).toFloat(), c.y + rad * kotlin.math.sin(a).toFloat())
    }
    drawCircle(Color.Black.copy(alpha = 0.3f), radius = r * 1.02f, center = c + Offset(0f, r * 0.18f))
    for (i in 0 until sides) {
        val facet = Path().apply {
            val a = pt(i, r); val b = pt(i + 1, r); val d = pt(i + 1, r * 0.55f); val e = pt(i, r * 0.55f)
            moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(d.x, d.y); lineTo(e.x, e.y); close()
        }
        val shade = 0.5f + 0.5f * kotlin.math.cos(Math.toRadians(i * 45.0 - 135.0)).toFloat()
        drawPath(facet, lerp(Palette.goldDark, Color(0xFFFFF4C2), shade))
    }
    val table = Path().apply {
        for (i in 0..sides) { val p = pt(i, r * 0.55f); if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        close()
    }
    drawPath(table, Brush.linearGradient(listOf(Color(0xFFFFF7D6), Palette.gold, Palette.goldDark), start = c - Offset(r, r), end = c + Offset(r, r)))
    drawPath(starPath(c - Offset(r * 0.18f, r * 0.2f), r * 0.16f, r * 0.05f), Color.White.copy(alpha = 0.9f))
}
