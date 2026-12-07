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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
    onOpenSpin: () -> Unit = {},
    onOpenMissions: () -> Unit = {},
    onOpenSettings: (() -> Unit)? = null,
    onOpenCoins: (() -> Unit)? = null,
    onOpenChest: () -> Unit = {},
    onOpenSeason: (() -> Unit)? = null,
    seasonBadge: Int = 0,
    onOpenLeaderboard: (() -> Unit)? = null,
    /** Starts Snakes & Ladders (null hides the game choice in the setup). */
    onStartSnakes: ((GameMode, List<Player>) -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    onStart: (GameMode, List<Player>, Ruleset, com.vishnu.ludo.game.Tables.Table) -> Unit,
) {
    var snakes by rememberSaveable { mutableStateOf(false) }
    var tableId by rememberSaveable { mutableStateOf(com.vishnu.ludo.game.Tables.ALL[1].id) }
    var mode by rememberSaveable { mutableStateOf<GameMode?>(null) }
    var count by rememberSaveable { mutableIntStateOf(4) }
    var myColor by rememberSaveable { mutableStateOf(PlayerColor.RED) }
    var ruleset by rememberSaveable { mutableStateOf(Ruleset.CLASSIC) }
    // Short phones get slightly shorter cards so everything fits without scrolling.
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 720

    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TopBar(profile, economy, soundOn, onToggleSound, onOpenProfile, onOpenCoins ?: onOpenShop, onOpenSettings, onOpenLeaderboard)

                // System back closes the setup panel instead of leaving the app.
                androidx.activity.compose.BackHandler(enabled = mode != null) { mode = null }

                AnimatedContent(
                    targetState = mode,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        (slideInVertically { it / 4 } + fadeIn()) togetherWith (slideOutVertically { -it / 4 } + fadeOut())
                    },
                    label = "menu",
                ) { m ->
                    if (m == null) {
                        Column(Modifier.fillMaxSize()) {
                            HeroArea(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                dailyReady = economy != null && remember(economy.dailyVersion) { economy.daily().available },
                                spinReady = economy != null && remember(economy.extrasVersion) { economy.spinState().freeAvailable },
                                missionBadge = if (economy == null) 0 else remember(economy.extrasVersion) { economy.missionsToCollect() },
                                freeCoins = freeCoins,
                                showExtras = economy != null,
                                onOpenDaily = onOpenDaily,
                                onOpenSpin = onOpenSpin,
                                onOpenMissions = onOpenMissions,
                                onWatchAd = onWatchAd,
                                chestReady = economy != null && run {
                                    // Re-checked every few seconds, since the chest refills with time.
                                    val now by androidx.compose.runtime.produceState(System.currentTimeMillis()) {
                                        while (true) { kotlinx.coroutines.delay(5_000); value = System.currentTimeMillis() }
                                    }
                                    economy.freeChestReady(now)
                                },
                                onOpenChest = onOpenChest,
                                onOpenSeason = onOpenSeason,
                                seasonBadge = seasonBadge,
                            )
                            MainButtons(
                                compact = compact,
                                onOpenOnline = onOpenOnline,
                                onVsComputer = { mode = GameMode.VS_COMPUTER },
                                onPassAndPlay = { mode = GameMode.PASS_AND_PLAY },
                                onOpenShop = onOpenShop,
                                onOpenProfile = onOpenProfile,
                            )
                        }
                    } else {
                        Box(Modifier.fillMaxSize().padding(top = 10.dp), contentAlignment = Alignment.TopCenter) {
                            Setup(
                                mode = m,
                                count = count,
                                onCount = { count = it },
                                myColor = myColor,
                                onColor = { myColor = it },
                                ruleset = ruleset,
                                onRuleset = { ruleset = it },
                                table = com.vishnu.ludo.game.Tables.byId(tableId),
                                onTable = { tableId = it.id },
                                level = profile?.level ?: 1,
                                coins = economy?.coins,
                                snakes = if (onStartSnakes != null) snakes else null,
                                onSnakes = { snakes = it },
                                onBack = { mode = null },
                                onStart = {
                                    val chosen = m
                                    mode = null
                                    val players = buildPlayers(chosen, count, myColor, profile?.name ?: "You", profile?.avatar ?: AVATARS.first())
                                    if (snakes && onStartSnakes != null) { onStartSnakes(chosen, players); return@Setup }
                                    onStart(
                                        chosen,
                                        players,
                                        ruleset,
                                        com.vishnu.ludo.game.Tables.byId(tableId),
                                    )
                                },
                            )
                        }
                    }
                }
                Text(
                    "v${com.vishnu.ludo.BuildConfig.VERSION_NAME} · " + tr("Made in India"),
                    color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp, letterSpacing = 1.sp,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
            // The banner sits flush on the bottom edge, above the navigation bar.
            if (bottomBar != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
                    contentAlignment = Alignment.Center,
                ) { bottomBar() }
            } else {
                Spacer(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)))
            }
        }
    }
}

/** Profile on the left; coins and sound on the right. The profile chip gives way first on narrow phones. */
@Composable
private fun TopBar(
    profile: ProfileStore?,
    economy: EconomyStore?,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    onOpenLeaderboard: (() -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            if (profile != null) ProfileChip(profile, onOpenProfile)
        }
        Spacer(Modifier.width(8.dp))
        if (economy != null) {
            CoinPill(economy.coins, onClick = onOpenShop)
            Spacer(Modifier.width(8.dp))
        }
        if (onOpenLeaderboard != null) {
            GlassIconButton(GameIcon.TROPHY, onOpenLeaderboard)
            Spacer(Modifier.width(6.dp))
        }
        if (onOpenSettings != null) GlassIconButton(GameIcon.GEAR, onOpenSettings)
        else GlassIconButton(if (soundOn) GameIcon.SOUND_ON else GameIcon.SOUND_OFF, onToggleSound)
    }
}

/**
 * Logo and title, scaled to the room left between the top bar and the buttons, with the reward buttons on
 * rails down both sides (Daily gift and Lucky Spin on the left, Missions and free-coin video on the right).
 */
@Composable
private fun HeroArea(
    modifier: Modifier,
    dailyReady: Boolean,
    spinReady: Boolean,
    missionBadge: Int,
    freeCoins: Int?,
    showExtras: Boolean,
    onOpenDaily: () -> Unit,
    onOpenSpin: () -> Unit,
    onOpenMissions: () -> Unit,
    onWatchAd: () -> Unit,
    chestReady: Boolean = false,
    onOpenChest: () -> Unit = {},
    onOpenSeason: (() -> Unit)? = null,
    seasonBadge: Int = 0,
) {
    BoxWithConstraints(modifier) {
        val scale = ((maxHeight.value - 12f) / 300f).coerceIn(0.4f, 1f)
        // Three buttons per side: shrink them on short screens so they never run into the title.
        val rail = when {
            maxHeight < 230.dp -> 40.dp
            maxHeight < 290.dp -> 46.dp
            else -> 54.dp
        }
        val gap = if (maxHeight < 290.dp) 4.dp else 10.dp
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Hero(scale) }
        if (showExtras) {
            Column(Modifier.align(Alignment.TopStart).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
                EntranceSlide(0) { RailButton(tr("DAILY"), GameIcon.GIFT, Jewel.RUBY, rail, badge = if (dailyReady) -1 else 0, motionWanted = RailMotion.WIGGLE.takeIf { dailyReady }, onClick = onOpenDaily) }
                EntranceSlide(1) { RailButton(tr("SPIN"), GameIcon.WHEEL, Jewel.AMETHYST, rail, badge = if (spinReady) -1 else 0, motionWanted = RailMotion.SPIN.takeIf { spinReady }, onClick = onOpenSpin) }
                EntranceSlide(2) { RailButton(tr("CHEST"), GameIcon.GIFT, Jewel.AMBER, rail, badge = if (chestReady) -1 else 0, motionWanted = RailMotion.BOUNCE.takeIf { chestReady }, onClick = onOpenChest, chest = true) }
            }
            Column(Modifier.align(Alignment.TopEnd).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
                EntranceSlide(0) { RailButton(tr("MISSIONS"), GameIcon.TARGET, Jewel.SAPPHIRE, rail, badge = missionBadge, motionWanted = RailMotion.BOUNCE.takeIf { missionBadge > 0 }, onClick = onOpenMissions) }
                if (onOpenSeason != null) {
                    EntranceSlide(1) { RailButton(tr("PASS"), GameIcon.TROPHY, Jewel.AMETHYST, rail, badge = seasonBadge, motionWanted = RailMotion.WIGGLE.takeIf { seasonBadge > 0 }, onClick = onOpenSeason) }
                }
                if (freeCoins != null) {
                    EntranceSlide(2) { RailButton("+$freeCoins", GameIcon.VIDEO, Jewel.EMERALD, rail, badge = 0, motionWanted = RailMotion.PULSE, onClick = onWatchAd) }
                }
            }
        }
    }
}

private enum class RailMotion { WIGGLE, SPIN, BOUNCE, PULSE }

/** Round jewel button with a gold rim, a label tag across its foot and an optional red badge (-1 = dot). */
@Composable
private fun RailButton(label: String, icon: GameIcon, jewel: Jewel, size: androidx.compose.ui.unit.Dp, badge: Int, motionWanted: RailMotion?, onClick: () -> Unit, chest: Boolean = false) {
    val motion = motionWanted.takeIf { !LocalLowGraphics.current }
    // No clock at all for buttons that stand still.
    val t = if (motion == null) 0f else rememberInfiniteTransition(label = "rail").animateFloat(
        0f, 1f, infiniteRepeatable(tween(if (motion == RailMotion.SPIN) 2600 else 900, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart), label = "t",
    ).value
    val wave = kotlin.math.sin(t * 2 * Math.PI).toFloat()
    Box(Modifier.width(size + 14.dp).clickable(
        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
        indication = null,
        onClick = onClick,
    ), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    when (motion) {
                        RailMotion.WIGGLE -> rotationZ = if (t < 0.5f) wave * 12f else 0f
                        RailMotion.BOUNCE -> translationY = -kotlin.math.abs(wave) * 5.dp.toPx()
                        RailMotion.PULSE -> { val k = 1f + 0.06f * wave; scaleX = k; scaleY = k }
                        else -> {}
                    }
                }
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.gold, Palette.goldDark)))
                .padding(3.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(jewel.light, jewel.deep, jewel.ledge))),
            contentAlignment = Alignment.Center,
        ) {
            if (chest) Chest(open = false, size = size * 0.72f)
            else GameIconView(icon, size * 0.5f, modifier = Modifier.graphicsLayer { if (motion == RailMotion.SPIN) rotationZ = t * 360f })
            // Glossy highlight.
            Box(Modifier.align(Alignment.TopCenter).padding(top = 3.dp).size(width = size * 0.6f, height = size * 0.22f).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
        }
        Text(
            label,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            modifier = Modifier
                .padding(top = size - 9.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(jewel.deep, jewel.ledge)))
                .border(1.dp, Palette.gold, RoundedCornerShape(50))
                .padding(horizontal = 6.dp, vertical = 1.dp),
        )
        if (badge != 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(if (badge > 0) 18.dp else 13.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF2D2D))
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (badge > 0) Text("$badge", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black) }
        }
    }
}

@Composable
private fun MainButtons(
    compact: Boolean,
    onOpenOnline: () -> Unit,
    onVsComputer: () -> Unit,
    onPassAndPlay: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        EntranceSlide(0) {
            RoyalBanner(
                title = tr("PLAY ONLINE"),
                subtitle = tr("Real players or your friends"),
                icon = GameIcon.GLOBE,
                jewel = Jewel.RUBY,
                height = if (compact) 74.dp else 84.dp,
                onClick = onOpenOnline,
            )
        }
        Spacer(Modifier.height(12.dp))
        EntranceSlide(1) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoyalTile(tr("PLAY SOLO"), tr("Beat Aarav, Diya & Kabir"), GameIcon.ROBOT, Jewel.EMERALD, if (compact) 108.dp else 124.dp, Modifier.weight(1f), onVsComputer)
                RoyalTile(tr("FAMILY MODE"), tr("2–4 players, one phone"), GameIcon.PAWNS, Jewel.SAPPHIRE, if (compact) 108.dp else 124.dp, Modifier.weight(1f), onPassAndPlay)
            }
        }
        Spacer(Modifier.height(12.dp))
        EntranceSlide(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoyalPill(tr("SHOP"), GameIcon.BAG, Jewel.AMETHYST, if (compact) 52.dp else 56.dp, Modifier.weight(1f), onClick = onOpenShop)
                RoyalPill(tr("PROFILE"), GameIcon.TROPHY, Jewel.AMBER, if (compact) 52.dp else 56.dp, Modifier.weight(1f), onClick = onOpenProfile)
            }
        }
    }
}

/** Single-line text that shrinks to fit its width instead of being cut off. */
@Composable
fun FitText(text: String, style: TextStyle, maxSize: androidx.compose.ui.unit.TextUnit, minSize: androidx.compose.ui.unit.TextUnit = 10.sp, modifier: Modifier = Modifier) {
    androidx.compose.foundation.text.BasicText(
        text,
        modifier = modifier,
        style = style,
        maxLines = 1,
        softWrap = false,
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = minSize, maxFontSize = maxSize, stepSize = 0.5.sp),
    )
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
        Framed(LocalAvatarFrame.current, 34.dp) { AvatarImage(profile.avatar, 34.dp) }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f, fill = false)) {
            Text(profile.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val rank = com.vishnu.ludo.game.Levels.rankFor(profile.level)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${rank.emoji} ${tr("LEVEL")} ${profile.level}", color = Palette.gold, fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                // Thin XP bar.
                Box(Modifier.size(width = 34.dp, height = 5.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.18f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(com.vishnu.ludo.game.Levels.progress(profile.stats.xp)).clip(RoundedCornerShape(50)).background(Palette.gold))
                }
            }
        }
    }
}

/** Logo, LUDO letters and the MASTI ribbon, sized by [scale]. */
@Composable
fun Hero(scale: Float = 1f) {
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
    val float by rememberInfiniteTransition(label = "hero").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "f",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            // Soft halo and twinkles behind the icon.
            androidx.compose.foundation.Canvas(Modifier.size(170.dp * scale)) {
                drawCircle(Brush.radialGradient(listOf(Palette.gold.copy(alpha = 0.35f), Color.Transparent)))
                val tw = (float + 1f) / 2f
                listOf(Offset(0.12f, 0.3f) to tw, Offset(0.86f, 0.22f) to 1 - tw, Offset(0.8f, 0.82f) to tw).forEach { (p, a) ->
                    sparkle(Offset(p.x * size.width, p.y * size.height), size.width * (0.04f + 0.03f * a), Color.White.copy(alpha = 0.4f + 0.6f * a))
                }
            }
            AppIcon(
                118.dp * scale,
                Modifier.graphicsLayer {
                    scaleX = drop.value
                    scaleY = drop.value
                    rotationZ = (1 - drop.value) * -40f + float * 3f
                    translationY = float * 8f * scale
                },
            )
        }
        Row(Modifier.padding(top = 4.dp * scale)) {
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
                        fontSize = 62.sp * scale,
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(Palette.goldDark, Offset(0f, 7f * scale), 0f),
                        lineHeight = 66.sp * scale,
                    ),
                )
            }
        }
        val sub = remember { Animatable(0f) }
        LaunchedEffect(Unit) { delay(650); sub.animateTo(1f, tween(500)) }
        Ribbon(scale, Modifier.graphicsLayer { alpha = sub.value; scaleX = 0.6f + sub.value * 0.4f; scaleY = 0.8f + sub.value * 0.2f }) {
            Text(
                "MASTI",
                style = TextStyle(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFF6D0), Palette.gold, Palette.goldDark)),
                    fontSize = 26.sp * scale,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 9.sp * scale,
                    shadow = Shadow(Color(0xAA3A0010), Offset(0f, 4f * scale), 3f),
                    lineHeight = 30.sp * scale,
                ),
            )
        }
    }
}

/** Four-pointed twinkle. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.sparkle(c: Offset, r: Float, color: Color) {
    val p = androidx.compose.ui.graphics.Path().apply {
        moveTo(c.x, c.y - r); quadraticTo(c.x, c.y, c.x + r, c.y); quadraticTo(c.x, c.y, c.x, c.y + r)
        quadraticTo(c.x, c.y, c.x - r, c.y); quadraticTo(c.x, c.y, c.x, c.y - r); close()
    }
    drawPath(p, color)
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
    table: com.vishnu.ludo.game.Tables.Table = com.vishnu.ludo.game.Tables.ALL.first(),
    onTable: (com.vishnu.ludo.game.Tables.Table) -> Unit = {},
    level: Int = 1,
    coins: Int? = null,
    /** Snakes & Ladders chosen (null: the choice isn't offered). */
    snakes: Boolean? = null,
    onSnakes: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onStart: () -> Unit,
) {
    // Coin tables only exist for Ludo against the computer, and only when there's a wallet.
    val tables = mode == GameMode.VS_COMPUTER && coins != null && snakes != true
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
                if (mode == GameMode.VS_COMPUTER) tr("PLAY SOLO") else tr("FAMILY MODE"),
                color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 2.sp,
            )
        }
        Spacer(Modifier.height(14.dp))

        if (snakes != null) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.3f)).padding(4.dp),
            ) {
                listOf(false to "🎲  Ludo", true to "🐍  Snakes & Ladders").forEach { (v, label) ->
                    val on = snakes == v
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (on) Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
                            .clickable { onSnakes(v) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, color = if (on) Palette.ink else Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1) }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        if (tables) {
            SectionLabel(tr("Table"))
            TablePicker(table, onTable, level, coins ?: 0, count)
            Spacer(Modifier.height(16.dp))
        }
        if (snakes != true) SectionLabel(tr("Game mode"))
        if (snakes != true) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Text(tr(r.title), color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Text(
                        tr(r.tagline),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 14.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel(tr("Players"))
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
            SectionLabel(tr("Your colour"))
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
        if (tables && table.entry > 0) {
            GoldButton(tr("START") + " · " + formatCoins(table.entry), onStart)
            Text(
                tr("Win") + " " + formatCoins(table.pot(count)) + " coins",
                color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp),
            )
        } else {
            GoldButton(tr("START"), onStart)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            tr("Back to home"),
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBack).padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}

private fun tableJewel(id: String): Jewel = when (id) {
    "practice" -> Jewel.SAPPHIRE
    "bronze" -> Jewel.AMBER
    "silver" -> Jewel.AMETHYST
    "gold" -> Jewel.AMBER
    "diamond" -> Jewel.SAPPHIRE
    else -> Jewel.RUBY
}

private fun tableEmoji(id: String): String = when (id) {
    "practice" -> "🎯"
    "bronze" -> "🥉"
    "silver" -> "🥈"
    "gold" -> "🥇"
    "diamond" -> "💎"
    else -> "👑"
}

/** Horizontal strip of coin tables: entry fee, prize for the chosen player count, and the level lock. */
@Composable
private fun TablePicker(selected: com.vishnu.ludo.game.Tables.Table, onTable: (com.vishnu.ludo.game.Tables.Table) -> Unit, level: Int, coins: Int, players: Int) {
    val scroll = androidx.compose.foundation.rememberScrollState()
    Row(Modifier.fillMaxWidth().horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        com.vishnu.ludo.game.Tables.ALL.forEach { t ->
            val locked = level < t.unlockLevel
            val on = t.id == selected.id
            val jewel = tableJewel(t.id)
            val scale by animateFloatAsState(if (on) 1f else 0.93f, spring(dampingRatio = 0.5f), label = "tbl")
            Column(
                Modifier
                    .width(104.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (locked) 0.55f else 1f }
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(jewel.light, jewel.deep)))
                    .border(if (on) 3.dp else 1.dp, if (on) Palette.gold else Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                    .clickable(enabled = !locked) { onTable(t) }
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(if (locked) "🔒" else tableEmoji(t.id), fontSize = 24.sp)
                Text(tr(t.name), color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                if (t.practice) {
                    Text(tr("Free"), color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(tr("Practice"), color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Coin(13.dp)
                        Spacer(Modifier.width(3.dp))
                        Text(formatCoins(t.entry), color = if (coins >= t.entry) Color.White else Color(0xFFFFB3B3), fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                    Text(
                        if (locked) tr("Unlocks at level {0}", t.unlockLevel) else tr("Win") + " " + formatCoins(t.pot(players)),
                        color = Palette.gold, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 2,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    Spacer(Modifier.height(8.dp))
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
private fun RoyalBanner(title: String, subtitle: String, icon: GameIcon, jewel: Jewel, height: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val glow by rememberInfiniteTransition(label = "live").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "g",
    )
    PressableButton(
        onClick = onClick,
        depth = jewel.ledge,
        face = Brush.linearGradient(listOf(jewel.light, jewel.deep)),
        height = height,
    ) {
        Box(Modifier.fillMaxSize().border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(20.dp))) {
            // Diagonal pattern for texture.
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val step = 22.dp.toPx()
                var x = -size.height
                while (x < size.width) {
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 6.dp.toPx())
                    x += step
                }
            }
            Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Medallion(icon, height * 0.66f, jewel)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    FitText(
                        title,
                        style = TextStyle(color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp, shadow = Shadow(jewel.ledge, Offset(0f, 3f), 0f)),
                        maxSize = 21.sp, minSize = 13.sp,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF6BFF9C).copy(alpha = glow)))
                        Spacer(Modifier.width(5.dp))
                        Text(subtitle, color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { GameIconView(GameIcon.PLAY, 15.dp) }
            }
        }
    }
}

/** Square-ish card with a medallion on top, for the two local game modes. */
@Composable
private fun RoyalTile(title: String, subtitle: String, icon: GameIcon, jewel: Jewel, height: androidx.compose.ui.unit.Dp, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier) {
        PressableButton(onClick = onClick, depth = jewel.ledge, face = Brush.verticalGradient(listOf(jewel.light, jewel.deep)), height = height) {
            Box(Modifier.fillMaxSize().border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(20.dp))) {
                // Soft spotlight behind the medallion.
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.25f), Color.Transparent), center = Offset(size.width / 2, size.height * 0.34f), radius = size.width * 0.45f), center = Offset(size.width / 2, size.height * 0.34f), radius = size.width * 0.45f)
                }
                Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Medallion(icon, height * 0.4f, jewel)
                    Spacer(Modifier.height(6.dp))
                    FitText(
                        title,
                        style = TextStyle(color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp, shadow = Shadow(jewel.ledge, Offset(0f, 3f), 0f)),
                        maxSize = 16.sp, minSize = 11.sp,
                    )
                    Text(subtitle, color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Slim secondary button with an icon. */
@Composable
private fun RoyalPill(title: String, icon: GameIcon, jewel: Jewel, height: androidx.compose.ui.unit.Dp, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier) {
        PressableButton(onClick = onClick, depth = jewel.ledge, face = Brush.verticalGradient(listOf(jewel.light, jewel.deep)), height = height) {
            Box(Modifier.fillMaxSize().border(1.5.dp, Palette.gold.copy(alpha = 0.7f), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameIconView(icon, 22.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, maxLines = 1,
                        style = TextStyle(shadow = Shadow(jewel.ledge, Offset(0f, 3f), 0f)))
                }
            }
        }
    }
}

/** Red ribbon banner with folded tails, behind the "MASTI" word. */
@Composable
private fun Ribbon(scale: Float = 1f, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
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
        Box(Modifier.padding(start = 44.dp * scale, end = 36.dp * scale, top = 4.dp * scale, bottom = 10.dp * scale)) { content() }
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
