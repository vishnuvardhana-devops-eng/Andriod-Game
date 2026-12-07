package com.vishnu.ludo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.animation.togetherWith
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    profile: ProfileStore,
    account: String?,
    isGuest: Boolean,
    onEditAvatar: () -> Unit,
    onSignOut: (() -> Unit)?,
    onDeleteAccount: ((done: (String?) -> Unit) -> Unit)? = null,
    onPrivacyOptions: (() -> Unit)? = null,
    /** Cloud-save line under the account, e.g. "Progress saved to your account". */
    syncText: String? = null,
    /** Price of "Remove ads" (null hides the offer), and whether it is already bought. */
    removeAdsPrice: String? = null,
    adsRemoved: Boolean = false,
    onRemoveAds: () -> Unit = {},
    /** Shares an invite link (null when there is no account to credit). */
    onInvite: (() -> Unit)? = null,
    friendsJoined: Int = 0,
    onOpenAchievements: (() -> Unit)? = null,
    achievementsBadge: Int = 0,
    onBack: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }
    // The name being typed. It is saved whenever the player leaves the field or this screen in any way
    // (Done, back arrow, phone Back, Edit avatar, Sign out, app sent to background), not only on Done.
    var nameDraft by rememberSaveable(profile.name) { mutableStateOf(profile.name) }
    fun commitName() {
        val clean = nameDraft.trim()
        if (clean.isNotEmpty() && clean != profile.name) profile.updateName(clean)
    }
    val back = { commitName(); onBack() }
    BackHandler(onBack = back)
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) commitName() }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var showStats by rememberSaveable { mutableStateOf(false) }
    val stats = profile.stats

    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon("←", back)
                Spacer(Modifier.weight(1f))
                Text(tr("MY PROFILE"), color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 2.sp)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(40.dp))
            }
            Spacer(Modifier.height(18.dp))
            BigAvatar(profile.avatar, stats.winRate)
            Spacer(Modifier.height(14.dp))
            NameField(nameDraft, onChange = { nameDraft = it }, saved = nameDraft.trim() == profile.name, onSave = ::commitName)
            LevelCard(stats.xp)

            Spacer(Modifier.height(14.dp))
            Text(
                "✏️  " + tr("EDIT AVATAR"),
                color = Palette.ink,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)))
                    .clickable { commitName(); onEditAvatar() }
                    .padding(horizontal = 22.dp, vertical = 10.dp),
            )

            Spacer(Modifier.height(16.dp))
            if (onOpenAchievements != null) {
                PressableButton(
                    onClick = onOpenAchievements,
                    depth = Color(0xFF8A5A00),
                    face = Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)),
                    height = 54.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🏅  " + tr("ACHIEVEMENTS"), color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 16.sp)
                        if (achievementsBadge > 0) {
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.size(22.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xFFFF2D2D)), contentAlignment = Alignment.Center) {
                                Text("$achievementsBadge", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            PressableButton(
                onClick = { showStats = true },
                depth = Color(0xFF3A1A8C),
                face = Brush.verticalGradient(listOf(Color(0xFF9B6BFF), Color(0xFF6A35E8))),
                height = 54.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📊  " + tr("STATISTICS"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        tr("{0} played · {1} wins", stats.played, stats.wins),
                        color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (onSignOut != null) {
                Spacer(Modifier.height(14.dp))
                Card {
                    CardTitle("Account")
                    Text(account ?: "Signed in", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (syncText != null) {
                        Text(syncText, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Sign out",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFE53935).copy(alpha = 0.85f))
                            .clickable { confirmSignOut = true }
                            .padding(vertical = 12.dp),
                    )
                    if (onDeleteAccount != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (deleting) "Deleting…" else "Delete account",
                            color = Color(0xFFFF8A80),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !deleting) { confirmDelete = true }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                    deleteError?.let {
                        Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                    }
                }
            }
            if (onInvite != null) {
                Spacer(Modifier.height(14.dp))
                Card {
                    CardTitle(tr("Invite friends"))
                    Text(
                        tr("Each friend who joins with your link gets 300 coins, and you get 500."),
                        color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp,
                    )
                    if (friendsJoined > 0) Text("🎉 $friendsJoined friends joined so far", color = Palette.gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    PressableButton(
                        onClick = onInvite,
                        depth = Palette.green.dark,
                        face = Brush.verticalGradient(listOf(Palette.green.light, Palette.green.base)),
                        height = 52.dp,
                    ) { Text(tr("💬  INVITE ON WHATSAPP"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp) }
                }
            }
            if (adsRemoved || removeAdsPrice != null) {
                Spacer(Modifier.height(14.dp))
                Card {
                    CardTitle("Ads")
                    if (adsRemoved) {
                        Text("Ads removed. Thank you for supporting Ludo Masti! ❤️", color = Color.White, fontSize = 14.sp)
                    } else {
                        Text("No banner and no ads between matches. Optional videos for coins stay.", color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp)
                        Spacer(Modifier.height(10.dp))
                        GoldButton("REMOVE ADS · $removeAdsPrice", onRemoveAds)
                    }
                }
            }
            if (onPrivacyOptions != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Privacy choices for ads",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onPrivacyOptions).padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showStats) {
        GameDialog(tr("STATISTICS"), onClose = { showStats = false }) {
            Text(tr("Solo & online matches"), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            val items = listOf(
                Triple("🎮", "Played", stats.played.toString()),
                Triple("🏆", "Wins", stats.wins.toString()),
                Triple("📈", "Win rate", "${(stats.winRate * 100).roundToInt()}%"),
                Triple("🔥", "Best streak", stats.bestStreak.toString()),
                Triple("⚔️", "Captures", stats.captures.toString()),
                Triple("🏠", "Pawns home", stats.pawnsHome.toString()),
                Triple("⚡", "Quick wins", stats.quickWins.toString()),
                Triple("✨", "Current streak", stats.streak.toString()),
            )
            items.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    pair.forEachIndexed { col, (icon, label, value) ->
                        StatTile(icon, label, value, delayMs = (row * 2 + col) * 70L, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (stats.played > 0) {
                Text(
                    "Reset statistics",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { confirmReset = true }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            GoldButton("OK", { showStats = false })
        }
    }

    if (confirmDelete && onDeleteAccount != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete your account?") },
            text = { Text("This permanently deletes your Ludo Masti account and its saved progress (name, avatar, coins, stats and shop items), on this phone and in the cloud. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    deleting = true
                    deleteError = null
                    onDeleteAccount { err -> deleting = false; deleteError = err }
                }) { Text("Delete", color = Color(0xFFE53935)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }

    if (confirmSignOut && onSignOut != null) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out?") },
            text = {
                Text(
                    if (isGuest) "You're playing as a guest. A guest account can't be signed back into, so its coins and stats will be lost. Sign in with Google to keep your progress."
                    else "Your coins, stats and shop items are saved to your account. Sign in again (on this or any phone) to get them back."
                )
            },
            confirmButton = { TextButton(onClick = { confirmSignOut = false; commitName(); onSignOut() }) { Text("Sign out") } },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") } },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset statistics?") },
            text = { Text("Your wins, streaks and other stats will go back to zero. This can't be undone.") },
            confirmButton = { TextButton(onClick = { profile.resetStats(); confirmReset = false }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

fun rankTitle(wins: Int): String = when {
    wins >= 100 -> "👑 Ludo Legend"
    wins >= 50 -> "💎 Grandmaster"
    wins >= 25 -> "🥇 Master"
    wins >= 10 -> "🥈 Pro"
    wins >= 3 -> "🥉 Rising Star"
    else -> "🌱 Rookie"
}

/** Avatar inside a rotating gradient halo, with a ring that fills to the player's win rate. */
@Composable
private fun BigAvatar(avatar: String, winRate: Float) {
    val frame = LocalAvatarFrame.current
    if (frame.kind != FrameKind.NONE) {
        // A bought frame replaces the rainbow halo.
        Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
            Framed(frame, 100.dp) {
                androidx.compose.animation.AnimatedContent(targetState = avatar, label = "avatarF") { AvatarImage(it, 100.dp) }
            }
        }
        return
    }
    val spin by rememberInfiniteTransition(label = "halo").animateFloat(
        0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "s",
    )
    val ring = remember { Animatable(0f) }
    LaunchedEffect(winRate) { ring.animateTo(winRate, tween(1200, easing = FastOutSlowInEasing)) }
    Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            rotate(spin) {
                drawCircle(
                    Brush.sweepGradient(listOf(Palette.red.base, Palette.green.base, Palette.yellow.base, Palette.blue.base, Palette.red.base)),
                    radius = size.minDimension / 2 - 4.dp.toPx(),
                    style = Stroke(6.dp.toPx()),
                )
            }
            drawCircle(Color.Black.copy(alpha = 0.35f), radius = size.minDimension / 2 - 16.dp.toPx(), style = Stroke(6.dp.toPx()))
            drawArc(
                Palette.gold,
                startAngle = -90f,
                sweepAngle = 360f * ring.value,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(16.dp.toPx(), 16.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(size.width - 32.dp.toPx(), size.height - 32.dp.toPx()),
                style = Stroke(6.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        androidx.compose.animation.AnimatedContent(
            targetState = avatar,
            transitionSpec = {
                (androidx.compose.animation.scaleIn(spring(dampingRatio = 0.45f)) + androidx.compose.animation.fadeIn()) togetherWith
                    (androidx.compose.animation.scaleOut() + androidx.compose.animation.fadeOut())
            },
            label = "avatar",
        ) { AvatarImage(it, 96.dp) }
    }
}

/** Rank badge, level and XP bar towards the next level. */
@Composable
fun LevelCard(xp: Int) {
    val level = com.vishnu.ludo.game.Levels.levelFor(xp)
    val rank = com.vishnu.ludo.game.Levels.rankFor(level)
    val start = com.vishnu.ludo.game.Levels.xpAtStart(level)
    val need = com.vishnu.ludo.game.Levels.xpToNext(level)
    val fraction by androidx.compose.animation.core.animateFloatAsState(com.vishnu.ludo.game.Levels.progress(xp), androidx.compose.animation.core.tween(900), label = "xp")
    Column(Modifier.padding(top = 8.dp).width(240.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${rank.emoji} ${rank.title} · ${tr("LEVEL")} $level", color = Palette.gold, fontSize = 14.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFFE58A), Palette.gold, Palette.goldDark))),
            )
            Text("${xp - start} / $need XP", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun NameField(text: String, onChange: (String) -> Unit, saved: Boolean, onSave: () -> Unit) {
    val focus = LocalFocusManager.current
    Row(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .border(1.5.dp, if (saved) Color.Transparent else Palette.gold, RoundedCornerShape(16.dp))
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = text,
            onValueChange = { if (it.length <= ProfileStore.MAX_NAME) onChange(it) },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(Palette.gold),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSave(); focus.clearFocus() }),
            modifier = Modifier.width(190.dp).onFocusChanged { if (!it.isFocused) onSave() },
        )
        if (saved) {
            Text("✏️", fontSize = 16.sp, modifier = Modifier.padding(horizontal = 6.dp))
        } else {
            // Unsaved change: an explicit save tick.
            Box(
                Modifier
                    .size(32.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF6BE08F), Color(0xFF1EA84B))))
                    .clickable { onSave(); focus.clearFocus() },
                contentAlignment = Alignment.Center,
            ) { Text("✓", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp) }
        }
    }
}

@Composable
private fun StatTile(icon: String, label: String, value: String, delayMs: Long, modifier: Modifier = Modifier) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs)
        a.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
    }
    Column(
        modifier
            .graphicsLayer { alpha = a.value.coerceIn(0f, 1f); translationY = (1 - a.value) * 60f }
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.05f))))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 18.sp)
            Spacer(Modifier.width(6.dp))
            Text(label, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
        }
        Text(value, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun Card(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
            .padding(16.dp),
        content = content,
    )
}

@Composable
private fun CardTitle(text: String) {
    Text(text.uppercase(), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    Spacer(Modifier.height(10.dp))
}
