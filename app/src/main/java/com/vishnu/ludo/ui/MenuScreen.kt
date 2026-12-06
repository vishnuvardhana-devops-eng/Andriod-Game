package com.vishnu.ludo.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.Player
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.Ruleset
import kotlinx.coroutines.delay


@Composable
fun MenuScreen(
    profile: ProfileStore?,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onOpenProfile: () -> Unit,
    economy: EconomyStore? = null,
    onOpenShop: () -> Unit = {},
    onOpenDaily: () -> Unit = {},
    onOpenOnline: () -> Unit = {},
    freeCoins: Int? = null,
    onWatchAd: () -> Unit = {},
    bottomBar: (@Composable () -> Unit)? = null,
    onStart: (GameMode, List<Player>, Ruleset) -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf<GameMode?>(null) }
    var count by rememberSaveable { mutableIntStateOf(4) }
    var myColor by rememberSaveable { mutableStateOf(PlayerColor.RED) }
    var ruleset by rememberSaveable { mutableStateOf(Ruleset.CLASSIC) }

    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (profile != null) ProfileChip(profile, onOpenProfile)
                Spacer(Modifier.weight(1f))
                if (economy != null) {
                    CoinPill(economy.coins, onClick = onOpenShop)
                    Spacer(Modifier.width(8.dp))
                    GiftButton(available = remember(economy.dailyVersion) { economy.daily().available }, onClick = onOpenDaily)
                    Spacer(Modifier.width(8.dp))
                    if (freeCoins != null) {
                        FreeCoinsButton(freeCoins, onWatchAd)
                        Spacer(Modifier.width(8.dp))
                    }
                }
                GlassIconButton(if (soundOn) GameIcon.SOUND_ON else GameIcon.SOUND_OFF, onToggleSound)
            }
            // The setup panel needs the room the big logo takes, so the logo shrinks away while it is open.
            androidx.compose.animation.AnimatedVisibility(
                visible = mode == null,
                modifier = Modifier.weight(1f, fill = false),
                enter = fadeIn() + androidx.compose.animation.expandVertically(),
                exit = fadeOut() + androidx.compose.animation.shrinkVertically(),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(18.dp))
                    Hero()
                    Spacer(Modifier.height(22.dp))
                }
            }
            if (mode != null) Spacer(Modifier.height(10.dp))

            // System back closes the setup panel instead of leaving the app.
            androidx.activity.compose.BackHandler(enabled = mode != null) { mode = null }

            AnimatedContent(
                targetState = mode,
                modifier = Modifier.weight(1f, fill = false),
                transitionSpec = {
                    (slideInVertically { it / 3 } + fadeIn()) togetherWith (slideOutVertically { -it / 3 } + fadeOut())
                },
                label = "menu",
            ) { m ->
                if (m == null) {
                    Column {
                        EntranceSlide(0) {
                            RoyalBanner(
                                title = "PLAY WITH FRIENDS",
                                subtitle = "Create a room · invite with a code",
                                icon = GameIcon.GLOBE,
                                jewel = Jewel.RUBY,
                                onClick = onOpenOnline,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        EntranceSlide(1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                RoyalTile("VS COMPUTER", "Aarav, Diya, Kabir", GameIcon.ROBOT, Jewel.EMERALD, Modifier.weight(1f)) { mode = GameMode.VS_COMPUTER }
                                RoyalTile("PASS & PLAY", "2–4 on one phone", GameIcon.PAWNS, Jewel.SAPPHIRE, Modifier.weight(1f)) { mode = GameMode.PASS_AND_PLAY }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        EntranceSlide(2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                RoyalPill("SHOP", GameIcon.BAG, Jewel.AMETHYST, Modifier.weight(1f), onClick = onOpenShop)
                                RoyalPill("PROFILE", GameIcon.TROPHY, Jewel.AMBER, Modifier.weight(1f), onClick = onOpenProfile)
                            }
                        }
                    }
                } else {
                    Setup(
                        mode = m,
                        count = count,
                        onCount = { count = it },
                        myColor = myColor,
                        onColor = { myColor = it },
                        ruleset = ruleset,
                        onRuleset = { ruleset = it },
                        onBack = { mode = null },
                        onStart = {
                            val chosen = m
                            mode = null
                            onStart(chosen, buildPlayers(chosen, count, myColor, profile?.name ?: "You", profile?.avatar ?: AVATARS.first()), ruleset)
                        },
                    )
                }
            }
            Spacer(Modifier.weight(0.01f))
            Spacer(Modifier.height(8.dp))
            Text("v${com.vishnu.ludo.BuildConfig.VERSION_NAME} · Made in India", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp, letterSpacing = 1.sp)
            if (bottomBar != null) {
                Spacer(Modifier.height(6.dp))
                bottomBar()
            }
        }
    }
}

/** Seats in clockwise order. Two-player games use opposite corners, like the classic board. */
fun buildPlayers(
    mode: GameMode,
    count: Int,
    myColor: PlayerColor,
    myName: String = "You",
    myAvatar: String = AVATARS.first(),
): List<Player> {
    val all = PlayerColor.entries
    val seats: List<PlayerColor> = if (mode == GameMode.VS_COMPUTER) {
        val i = all.indexOf(myColor)
        when (count) {
            2 -> listOf(myColor, all[(i + 2) % 4])
            3 -> listOf(myColor, all[(i + 1) % 4], all[(i + 2) % 4])
            else -> all
        }
    } else {
        when (count) {
            2 -> listOf(PlayerColor.RED, PlayerColor.YELLOW)
            3 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
            else -> all
        }
    }
    var bot = 0
    var human = 0
    val pnpAvatars = listOf("🦁", "🐯", "🦊", "🐼")
    return all.filter { it in seats }.map { c ->
        if (mode == GameMode.VS_COMPUTER) {
            if (c == myColor) {
                Player(c, myName, isBot = false, avatar = myAvatar)
            } else {
                val persona = Persona.entries[bot++]
                Player(c, persona.displayName, isBot = true, avatar = persona.key)
            }
        } else {
            val n = human++
            Player(c, "Player ${n + 1}", isBot = false, avatar = pnpAvatars[n])
        }
    }
}

/** Slides a child up into place shortly after the screen appears, staggered by [index]. */
@Composable
private fun EntranceSlide(index: Int, content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(120L + index * 90L)
        a.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
    }
    Box(Modifier.graphicsLayer { translationY = (1 - a.value) * 220f; alpha = a.value.coerceIn(0f, 1f) }) { content() }
}

@Composable
private fun ProfileChip(profile: ProfileStore, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f))))
            .border(1.5.dp, Palette.gold.copy(alpha = 0.55f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarImage(profile.avatar, 36.dp)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(profile.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${rankTitle(profile.stats.wins).substringAfter(' ')} · ${profile.stats.wins} wins", color = Palette.gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Hero() {
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
    val float by rememberInfiniteTransition(label = "hero").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "f",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AppIcon(
            118.dp,
            Modifier.graphicsLayer {
                scaleX = drop.value
                scaleY = drop.value
                rotationZ = (1 - drop.value) * -40f + float * 3f
                translationY = float * 8f
            },
        )
        Spacer(Modifier.height(22.dp))
        Row {
            val letters = listOf("L" to Palette.red, "U" to Palette.green, "D" to Palette.yellow, "O" to Palette.blue)
            letters.forEachIndexed { i, (ch, tone) ->
                val l = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    delay(250L + i * 80L)
                    l.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
                }
                Text(
                    ch,
                    modifier = Modifier.graphicsLayer {
                        translationY = (1 - l.value) * -160f
                        alpha = l.value.coerceIn(0f, 1f)
                        rotationZ = if (i % 2 == 0) float * 4f else -float * 4f
                    },
                    style = TextStyle(
                        brush = Brush.verticalGradient(listOf(tone.light, tone.base, tone.dark)),
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(Palette.goldDark, Offset(0f, 7f), 0f),
                    ),
                )
            }
        }
        val sub = remember { Animatable(0f) }
        LaunchedEffect(Unit) { delay(650); sub.animateTo(1f, tween(500)) }
        Ribbon(Modifier.graphicsLayer { alpha = sub.value; scaleX = 0.6f + sub.value * 0.4f; scaleY = 0.8f + sub.value * 0.2f }) {
            Text(
                "MASTI",
                style = TextStyle(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFF6D0), Palette.gold, Palette.goldDark)),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 12.sp,
                    shadow = Shadow(Color(0xAA3A0010), Offset(0f, 4f), 3f),
                ),
            )
        }
    }
}

@Composable
private fun MenuButton(label: String, icon: String, tone: Tone, compact: Boolean = false, onClick: () -> Unit) {
    PressableButton(onClick = onClick, depth = tone.dark, face = Brush.verticalGradient(listOf(tone.light, tone.base)), height = if (compact) 58.dp else 64.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = if (compact) 18.sp else 24.sp)
            Spacer(Modifier.size(if (compact) 6.dp else 12.dp))
            Text(label, color = Color.White, fontSize = if (compact) 15.sp else 19.sp, maxLines = 1, fontWeight = FontWeight.Black, letterSpacing = 1.sp,
                style = TextStyle(shadow = Shadow(tone.dark, Offset(0f, 3f), 0f)))
        }
    }
}

@Composable
fun GoldButton(label: String, onClick: () -> Unit) {
    PressableButton(
        onClick = onClick,
        depth = Palette.goldDark,
        face = Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)),
        height = 60.dp,
    ) { Text(label, color = Palette.ink, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp) }
}

/** A chunky 3D game button that physically sinks when pressed. */
@Composable
fun PressableButton(
    onClick: () -> Unit,
    depth: Color,
    face: Brush,
    height: androidx.compose.ui.unit.Dp,
    content: @Composable () -> Unit,
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, spring(stiffness = Spring.StiffnessHigh), label = "sink")
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Box(Modifier.fillMaxSize().padding(top = 6.dp).clip(shape).background(depth))
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = 6.dp)
                .graphicsLayer { translationY = sink * 5.dp.toPx() }
                .clip(shape)
                .background(face)
                .shine(),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

@Composable
private fun Setup(
    mode: GameMode,
    count: Int,
    onCount: (Int) -> Unit,
    myColor: PlayerColor,
    onColor: (PlayerColor) -> Unit,
    ruleset: Ruleset,
    onRuleset: (Ruleset) -> Unit,
    onBack: () -> Unit,
    onStart: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.05f))))
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(28.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.align(Alignment.CenterStart)) { GlassIconButton(GameIcon.BACK, onBack) }
            Text(
                if (mode == GameMode.VS_COMPUTER) "VS COMPUTER" else "PASS & PLAY",
                color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 2.sp,
            )
        }
        Spacer(Modifier.height(14.dp))

        SectionLabel("Game mode")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Ruleset.entries.forEach { r ->
                val selected = r == ruleset
                val scale by animateFloatAsState(if (selected) 1f else 0.94f, spring(dampingRatio = 0.5f), label = "rs")
                Column(
                    Modifier
                        .weight(1f)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (selected) Brush.verticalGradient(listOf(Color(0xFF9B6BFF), Color(0xFF6A35E8)))
                            else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.08f)))
                        )
                        .border(2.dp, if (selected) Palette.gold else Color.Transparent, RoundedCornerShape(18.dp))
                        .clickable { onRuleset(r) }
                        .padding(vertical = 12.dp, horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(if (r == Ruleset.CLASSIC) "👑" else "⚡", fontSize = 22.sp)
                    Text(r.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Text(
                        r.tagline,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 14.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("Players")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (n in 2..4) {
                val selected = n == count
                val scale by animateFloatAsState(if (selected) 1.08f else 1f, spring(dampingRatio = 0.45f), label = "n")
                Box(
                    Modifier
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) Palette.gold else Color.White.copy(alpha = 0.1f))
                        .clickable { onCount(n) },
                    contentAlignment = Alignment.Center,
                ) { Text("$n", color = if (selected) Palette.ink else Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black) }
            }
        }
        if (mode == GameMode.VS_COMPUTER) {
            Spacer(Modifier.height(16.dp))
            SectionLabel("Your colour")
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for (c in PlayerColor.entries) {
                    val tone = Palette.of(c)
                    val selected = c == myColor
                    val scale by animateFloatAsState(if (selected) 1.15f else 1f, spring(dampingRatio = 0.4f), label = "c")
                    Box(
                        Modifier
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(tone.light, tone.base, tone.dark)))
                            .border(if (selected) 4.dp else 0.dp, Color.White, CircleShape)
                            .clickable { onColor(c) },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.animation.AnimatedVisibility(selected, enter = scaleIn(spring(dampingRatio = 0.4f)) + fadeIn(), exit = fadeOut()) {
                            Text("✓", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        GoldButton("START", onStart)
        Spacer(Modifier.height(4.dp))
        Text(
            "Back to home",
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBack).padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    Spacer(Modifier.height(8.dp))
}

/** Gift box that wiggles and shows a red dot while today's reward is waiting. */
@Composable
private fun GiftButton(available: Boolean, onClick: () -> Unit) {
    val wiggle by rememberInfiniteTransition(label = "gift").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(260), RepeatMode.Reverse), label = "w",
    )
    Box {
        Box(
            Modifier
                .size(40.dp)
                .graphicsLayer { rotationZ = if (available) wiggle * 12f else 0f }
                .clip(CircleShape)
                .background(if (available) Brush.verticalGradient(listOf(Color(0xFFFF7A9C), Color(0xFFE0457B))) else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.06f))))
                .border(1.5.dp, Palette.gold.copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { GameIconView(GameIcon.GIFT, 22.dp) }
        if (available) {
            Box(Modifier.align(Alignment.TopEnd).size(12.dp).clip(CircleShape).background(Color(0xFFFF2D2D)).border(2.dp, Color.White, CircleShape))
        }
    }
}


/** Jewel tones for the home-page cards: light face, deep face, and the shadow ledge. */
enum class Jewel(val light: Color, val deep: Color, val ledge: Color) {
    RUBY(Color(0xFFFF5C8A), Color(0xFFC0124F), Color(0xFF6E0629)),
    EMERALD(Color(0xFF3BD67F), Color(0xFF0E8A45), Color(0xFF054A24)),
    SAPPHIRE(Color(0xFF4FA3FF), Color(0xFF1453C4), Color(0xFF0A2C6E)),
    AMETHYST(Color(0xFFB57BFF), Color(0xFF6A2BD1), Color(0xFF35127A)),
    AMBER(Color(0xFFFFB347), Color(0xFFD9700A), Color(0xFF7A3A00)),
}

/** Gold coin-like medallion holding an icon. */
@Composable
private fun Medallion(icon: GameIcon, size: androidx.compose.ui.unit.Dp, jewel: Jewel) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark)))
            .padding(size * 0.08f)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(jewel.light, jewel.deep))),
        contentAlignment = Alignment.Center,
    ) { GameIconView(icon, size * 0.5f) }
}

/** The big headline card at the top of the menu. */
@Composable
private fun RoyalBanner(title: String, subtitle: String, icon: GameIcon, jewel: Jewel, onClick: () -> Unit) {
    PressableButton(
        onClick = onClick,
        depth = jewel.ledge,
        face = Brush.linearGradient(listOf(jewel.light, jewel.deep)),
        height = 84.dp,
    ) {
        Box(Modifier.fillMaxSize().border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(20.dp))) {
            Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Medallion(icon, 54.dp, jewel)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, maxLines = 1,
                        style = TextStyle(shadow = Shadow(jewel.ledge, Offset(0f, 3f), 0f)))
                    Text(subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) { GameIconView(GameIcon.PLAY, 16.dp) }
            }
        }
    }
}

/** Square-ish card with a medallion on top, for the two local game modes. */
@Composable
private fun RoyalTile(title: String, subtitle: String, icon: GameIcon, jewel: Jewel, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier) {
        PressableButton(onClick = onClick, depth = jewel.ledge, face = Brush.verticalGradient(listOf(jewel.light, jewel.deep)), height = 128.dp) {
            Box(Modifier.fillMaxSize().border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(20.dp))) {
                Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Medallion(icon, 50.dp, jewel)
                    Spacer(Modifier.height(8.dp))
                    Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp, maxLines = 1,
                        style = TextStyle(shadow = Shadow(jewel.ledge, Offset(0f, 3f), 0f)))
                    Text(subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

/** Slim secondary button with an icon. */
@Composable
private fun RoyalPill(title: String, icon: GameIcon, jewel: Jewel, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier) {
        PressableButton(onClick = onClick, depth = jewel.ledge, face = Brush.verticalGradient(listOf(jewel.light, jewel.deep)), height = 56.dp) {
            Box(Modifier.fillMaxSize().border(1.5.dp, Palette.gold.copy(alpha = 0.7f), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameIconView(icon, 22.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp,
                        style = TextStyle(shadow = Shadow(jewel.ledge, Offset(0f, 3f), 0f)))
                }
            }
        }
    }
}

/** Red ribbon banner with folded tails, behind the "MASTI" word. */
@Composable
private fun Ribbon(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.padding(top = 2.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val tail = h * 0.55f
            val fold = Color(0xFF7A0A22)
            // Tails.
            val left = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, h * 0.25f); lineTo(tail, h * 0.25f); lineTo(tail, h * 1.05f); lineTo(0f, h * 1.05f); lineTo(tail * 0.45f, h * 0.65f); close()
            }
            val right = androidx.compose.ui.graphics.Path().apply {
                moveTo(w, h * 0.25f); lineTo(w - tail, h * 0.25f); lineTo(w - tail, h * 1.05f); lineTo(w, h * 1.05f); lineTo(w - tail * 0.45f, h * 0.65f); close()
            }
            drawPath(left, fold)
            drawPath(right, fold)
            // Main band.
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFFF4D6D), Color(0xFFC8102E), Color(0xFF8E0A24))),
                topLeft = Offset(tail * 0.7f, 0f),
                size = androidx.compose.ui.geometry.Size(w - tail * 1.4f, h * 0.88f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.12f),
            )
            drawRoundRect(
                Palette.gold,
                topLeft = Offset(tail * 0.7f + 4f, 4f),
                size = androidx.compose.ui.geometry.Size(w - tail * 1.4f - 8f, h * 0.88f - 8f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.1f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(3f),
            )
        }
        Box(Modifier.padding(start = 46.dp, end = 34.dp, top = 4.dp, bottom = 10.dp)) { content() }
    }
}

/** Round glass button with a gold rim and a drawn icon. */
@Composable
fun GlassIconButton(icon: GameIcon, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f))))
            .border(1.5.dp, Palette.gold.copy(alpha = 0.55f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { GameIconView(icon, 22.dp) }
}


/** "Watch a video for coins" button: a pulsing play badge with the reward amount. */
@Composable
private fun FreeCoinsButton(coins: Int, onClick: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "free").animateFloat(
        1f, 1.1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "p",
    )
    Box {
        Box(
            Modifier
                .size(40.dp)
                .graphicsLayer { scaleX = pulse; scaleY = pulse }
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF6BE08F), Color(0xFF0E8A45))))
                .border(1.5.dp, Palette.gold, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { GameIconView(GameIcon.PLAY, 18.dp) }
        Text(
            "+$coins",
            color = Palette.ink,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 6.dp)
                .clip(RoundedCornerShape(50))
                .background(Palette.gold)
                .padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}
