package com.vishnu.ludo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.LuckySpin
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

private val SLICE_COLORS = listOf(
    Palette.red, Palette.yellow, Palette.green,
    Tone(Color(0xFF2A1A0A), Color(0xFF5A3A12), Color(0xFF120A02)), // jackpot: black and gold
    Palette.blue, Tone(Color(0xFF9B4DFF), Color(0xFFC79BFF), Color(0xFF5B1FB8)),
    Tone(Color(0xFFFF8A1F), Color(0xFFFFC07A), Color(0xFFB35500)), Tone(Color(0xFFE0457B), Color(0xFFFF8DB3), Color(0xFF8E1A45)),
)

/**
 * Lucky Spin: a free spin every day and up to three more for watching a video.
 * [onWatchAd] shows a rewarded video and calls its argument only when the video was watched to the end
 * (null when videos can't be shown right now).
 */
@Composable
fun LuckySpinDialog(
    economy: EconomyStore,
    onClose: () -> Unit,
    onFx: (Fx) -> Unit = {},
    onWatchAd: ((onGranted: () -> Unit) -> Unit)? = null,
) {
    val state = remember(economy.extrasVersion) { economy.spinState() }
    val rotation = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var prizeIndex by remember { mutableStateOf<Int?>(null) }
    var showPrize by remember { mutableStateOf(false) }
    var ticks by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }

    // A click and a pointer kick every time a slice boundary passes the pointer.
    LaunchedEffect(Unit) {
        var last = 0
        snapshotFlow { floor(rotation.value / 45f).toInt() }.collect { n ->
            if (n != last && spinning) { ticks++; onFx(Fx.STEP) }
            last = n
        }
    }
    val kick = remember { Animatable(0f) }
    LaunchedEffect(ticks) {
        if (ticks == 0) return@LaunchedEffect
        kick.snapTo(1f)
        kick.animateTo(0f, tween(140))
    }

    fun start(free: Boolean) {
        if (spinning) return
        val index = economy.spin(free) ?: return
        prizeIndex = index
        showPrize = false
        spinning = true
        scope.launch {
            val sliceCentre = index * 45f + 22.5f
            val jitter = Random.nextInt(-16, 17).toFloat()
            val now = rotation.value
            val base = now - (now % 360f)
            val target = base + 360f * 7 + (360f - sliceCentre) + jitter
            rotation.animateTo(target, tween(4600, easing = CubicBezierEasing(0.12f, 0.75f, 0.18f, 1f)))
            spinning = false
            showPrize = true
            onFx(if (LuckySpin.PRIZES[index].jackpot) Fx.WIN else Fx.HOME)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f * appear.value.coerceIn(0f, 1f)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (!spinning) onClose() },
        contentAlignment = Alignment.Center,
    ) {
        if (showPrize) Confetti(Modifier.fillMaxSize())
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
                .graphicsLayer { scaleX = appear.value; scaleY = appear.value }
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF5B3BD6), Color(0xFF2A1C7A), Color(0xFF1A1250))))
                .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(30.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        tr("LUCKY SPIN"),
                        style = TextStyle(
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFF6D0), Palette.gold, Palette.goldDark)),
                            fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp,
                            shadow = Shadow(Color(0xAA1A0A40), Offset(0f, 4f), 2f),
                        ),
                    )
                    Text(tr("Win up to 1,000 coins every day"), color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                }
                if (!spinning) {
                    Box(Modifier.align(Alignment.TopEnd)) { CloseButton(onClose) }
                }
            }
            Spacer(Modifier.height(10.dp))
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val side = minOf(maxWidth, 330.dp)
                Box(Modifier.size(side), contentAlignment = Alignment.Center) {
                    Wheel(rotation.value, highlight = if (showPrize) prizeIndex else null, Modifier.fillMaxSize())
                    Pointer(kick.value, Modifier.align(Alignment.TopCenter))
                    Hub(enabled = !spinning && state.freeAvailable, size = side * 0.24f) { start(free = true) }
                }
            }
            Spacer(Modifier.height(12.dp))

            val prize = prizeIndex?.let { LuckySpin.PRIZES[it] }
            Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                when {
                    showPrize && prize != null -> PrizeBanner(prize)
                    spinning -> Text(tr("Good luck!"), color = Color.White.copy(alpha = 0.85f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    else -> Text(
                        if (state.freeAvailable) tr("Your free spin is ready!") else tr("Free spin used today"),
                        color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            when {
                spinning -> Spacer(Modifier.height(60.dp))
                state.freeAvailable -> GoldButton(tr("SPIN FREE")) { start(free = true) }
                state.adSpinsLeft > 0 && onWatchAd != null -> {
                    PressableButton(
                        onClick = { onWatchAd { start(free = false) } },
                        depth = Color(0xFF054A24),
                        face = Brush.verticalGradient(listOf(Color(0xFF6BE08F), Color(0xFF0E8A45))),
                        height = 58.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GameIconView(GameIcon.VIDEO, 22.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(tr("WATCH VIDEO · SPIN AGAIN"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                Text("${state.adSpinsLeft} bonus ${if (state.adSpinsLeft == 1) "spin" else "spins"} left today", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                        }
                    }
                }
                else -> {
                    NextResetText(tr("Next free spin in"))
                    Spacer(Modifier.height(10.dp))
                    GoldButton("OK", onClose)
                }
            }
            if (!spinning && state.freeAvailable.not() && state.adSpinsLeft > 0 && onWatchAd != null) {
                Spacer(Modifier.height(8.dp))
                NextResetText(tr("Free spin in"))
            }
        }
    }
}

/** The wheel itself: shaded slices, prize labels, a gold rim with blinking bulbs. */
@Composable
private fun Wheel(angle: Float, highlight: Int?, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val blink by rememberInfiniteTransition(label = "bulbs").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "b",
    )
    val glow by rememberInfiniteTransition(label = "win").animateFloat(
        0.3f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "g",
    )
    Canvas(modifier) {
        val r = size.minDimension / 2
        val c = Offset(size.width / 2, size.height / 2)
        val rim = r * 0.1f
        val inner = r - rim
        // Drop shadow and the gold rim.
        drawCircle(Color.Black.copy(alpha = 0.35f), radius = r, center = c + Offset(0f, r * 0.04f))
        drawCircle(Brush.linearGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark, Color(0xFF8A5A00)), start = c - Offset(r, r), end = c + Offset(r, r)), radius = r, center = c)
        drawCircle(Color(0xFF5A2E00), radius = inner + rim * 0.12f, center = c)

        rotate(angle, pivot = c) {
            val n = LuckySpin.PRIZES.size
            val sweep = 360f / n
            for (i in 0 until n) {
                val tone = SLICE_COLORS[i % SLICE_COLORS.size]
                // Slices start at the top (-90°) and run clockwise.
                val start = -90f + i * sweep
                drawArc(
                    Brush.radialGradient(listOf(tone.light, tone.base, tone.dark), center = c, radius = inner),
                    startAngle = start, sweepAngle = sweep, useCenter = true,
                    topLeft = c - Offset(inner, inner), size = Size(inner * 2, inner * 2),
                )
                if (highlight == i) {
                    drawArc(
                        Color.White.copy(alpha = 0.35f * glow), startAngle = start, sweepAngle = sweep, useCenter = true,
                        topLeft = c - Offset(inner, inner), size = Size(inner * 2, inner * 2),
                    )
                }
                // Gold divider.
                val a = Math.toRadians(start.toDouble())
                drawLine(Palette.gold, c, c + Offset((cos(a) * inner).toFloat(), (sin(a) * inner).toFloat()), strokeWidth = r * 0.018f)
            }
            // Labels, written along each slice's centre line.
            for (i in 0 until n) {
                val prize = LuckySpin.PRIZES[i]
                rotate(i * sweep + sweep / 2, pivot = c) {
                    val label = if (prize.jackpot) "JACKPOT\n${formatCoins(prize.coins)}" else formatCoins(prize.coins)
                    val style = TextStyle(
                        color = if (prize.jackpot) Palette.gold else Color.White,
                        fontSize = (r / density * if (prize.jackpot) 0.085f else 0.12f).sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 3f), 3f),
                        lineHeight = (r / density * 0.1f).sp,
                    )
                    val layout = measurer.measure(label, style)
                    drawText(layout, topLeft = Offset(c.x - layout.size.width / 2f, c.y - inner * 0.86f))
                    // A small coin under the amount.
                    val coinY = c.y - inner * 0.86f + layout.size.height + r * 0.07f
                    drawCircle(Color(0xFF8A5A00), radius = r * 0.05f, center = Offset(c.x, coinY + r * 0.006f))
                    drawCircle(Brush.linearGradient(listOf(Color(0xFFFFF0A0), Palette.gold), start = Offset(c.x - r * 0.05f, coinY - r * 0.05f), end = Offset(c.x + r * 0.05f, coinY + r * 0.05f)), radius = r * 0.045f, center = Offset(c.x, coinY))
                }
            }
        }
        // Inner shine.
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), center = c - Offset(inner * 0.3f, inner * 0.4f), radius = inner), radius = inner, center = c)
        // Bulbs around the rim, chasing.
        val bulbs = 16
        for (i in 0 until bulbs) {
            val a = Math.toRadians(i * 360.0 / bulbs)
            val p = c + Offset((cos(a) * (r - rim / 2)).toFloat(), (sin(a) * (r - rim / 2)).toFloat())
            val on = ((i + (blink * 2).toInt()) % 2 == 0)
            if (on) drawCircle(Color(0xFFFFF6C0).copy(alpha = 0.45f), radius = rim * 0.55f, center = p)
            drawCircle(if (on) Color(0xFFFFFDF0) else Color(0xFFB37A10), radius = rim * 0.28f, center = p)
        }
        drawCircle(Palette.goldDark, radius = inner, center = c, style = Stroke(r * 0.02f))
    }
}

/** Red pointer at the top of the wheel; [kick] tips it back when a slice boundary passes. */
@Composable
private fun Pointer(kick: Float, modifier: Modifier) {
    Canvas(modifier.size(width = 34.dp, height = 44.dp).graphicsLayer { rotationZ = -kick * 22f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.2f) }) {
        val w = size.width
        val h = size.height
        val path = Path().apply { moveTo(w * 0.1f, 0f); lineTo(w * 0.9f, 0f); lineTo(w * 0.5f, h); close() }
        drawPath(path, Color.Black.copy(alpha = 0.35f), )
        val p2 = Path().apply { moveTo(w * 0.1f, -2f); lineTo(w * 0.9f, -2f); lineTo(w * 0.5f, h - 4f); close() }
        drawPath(p2, Brush.verticalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFC8102E))))
        drawPath(p2, Palette.gold, style = Stroke(w * 0.08f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF1B8), Palette.gold)), radius = w * 0.16f, center = Offset(w / 2, h * 0.22f))
    }
}

/** Gold hub in the middle of the wheel; tapping it spins when the free spin is ready. */
@Composable
private fun Hub(enabled: Boolean, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "hub").animateFloat(
        1f, 1.08f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "p",
    )
    Box(
        Modifier
            .size(size)
            .graphicsLayer { val k = if (enabled) pulse else 1f; scaleX = k; scaleY = k }
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark)))
            .padding(size * 0.08f)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFFFF5C8A), Color(0xFFC0124F))))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(tr("SPIN"), color = Color.White, fontWeight = FontWeight.Black, fontSize = (size.value * 0.22f).sp, style = TextStyle(shadow = Shadow(Color(0xFF6E0629), Offset(0f, 3f), 0f)))
    }
}

@Composable
private fun PrizeBanner(prize: LuckySpin.Prize) {
    val pop = remember(prize) { Animatable(0f) }
    LaunchedEffect(prize) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow)) }
    val spin by rememberInfiniteTransition(label = "prizeCoin").animateFloat(0f, 1f, infiniteRepeatable(tween(1400)), label = "s")
    Row(
        Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Coin(36.dp, spin = spin)
        Spacer(Modifier.width(8.dp))
        Text(
            (if (prize.jackpot) "JACKPOT! +" else "+") + formatCoins(prize.coins),
            style = TextStyle(
                brush = Brush.verticalGradient(listOf(Color.White, Palette.gold)),
                fontSize = 30.sp, fontWeight = FontWeight.Black,
            ),
        )
    }
}

/** Small round ✕ button for dialogs. */
@Composable
fun CloseButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.5.dp, Palette.gold.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text("✕", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black) }
}

/** "<prefix> 5h 12m 09s": a live countdown to local midnight, when daily things reset. */
@Composable
fun NextResetText(prefix: String) {
    var left by remember { mutableStateOf(untilMidnight()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            left = untilMidnight()
        }
    }
    Text("$prefix $left", color = Palette.gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}

fun untilMidnight(now: java.time.LocalDateTime = java.time.LocalDateTime.now()): String {
    val next = now.toLocalDate().plusDays(1).atStartOfDay()
    val s = java.time.Duration.between(now, next).seconds.coerceAtLeast(0)
    return "%dh %02dm %02ds".format(s / 3600, (s % 3600) / 60, s % 60)
}
