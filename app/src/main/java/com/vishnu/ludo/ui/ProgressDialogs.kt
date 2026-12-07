package com.vishnu.ludo.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.Achievements
import com.vishnu.ludo.game.Season

/**
 * The season pass: 30 levels with a FREE reward and a GOLD reward each. The gold track opens with that season's
 * Gold Pass, bought through Google Play ([goldPrice], null when Play doesn't offer it) or with coins.
 * [onWatchAd] (null hides it) gives a little season XP for a short video. [onSpin] opens the wheel for a won spin.
 */
@Composable
fun SeasonPassDialog(
    economy: EconomyStore,
    onClose: () -> Unit,
    onFx: (Fx) -> Unit = {},
    onWatchAd: ((onGranted: () -> Unit) -> Unit)?,
    onSpin: () -> Unit,
    goldPrice: String? = null,
    onBuyGold: () -> Unit = {},
) {
    val level = economy.seasonLevel()
    val gold = economy.hasGoldPass()
    val today = java.time.LocalDate.now().toEpochDay()
    val index = Season.index(today)
    val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM")
    var toast by remember { mutableStateOf<String?>(null) }
    var confirmCoins by remember { mutableStateOf(false) }
    fun claim(l: Int, isGold: Boolean) {
        val r = economy.claimSeason(l, isGold) ?: return
        onFx(Fx.HOME)
        toast = when {
            r == "spin" -> { onSpin(); null }
            r.startsWith("item:") -> "🎉 Season item unlocked! Wear it from the Shop."
            else -> r
        }
    }
    GameDialog("${tr("SEASON")} $index", onClose, celebrate = toast != null) {
        Text(Season.name(index), color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp)
        Text(
            "${Season.startDate(index).format(fmt)} – ${Season.endDate(index).format(fmt)} · " + tr("ends in {0} days", Season.daysLeft(today)),
            color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LevelBadge(level.coerceAtLeast(1), 46.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Level {0} / {1}", level, Season.LEVELS), color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                val f by animateFloatAsState(Season.progress(economy.seasonXp), tween(800), label = "sp")
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Color(0xFFB98CFF), Palette.gold))))
                }
                val into = if (level >= Season.LEVELS) Season.XP_PER_LEVEL else economy.seasonXp % Season.XP_PER_LEVEL
                Text(
                    "$into / ${Season.XP_PER_LEVEL} XP " + tr("to the next level") + if (gold) " · +${Season.GOLD_XP_BONUS_PERCENT}% XP" else "",
                    color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // Where season XP comes from (the same XP as levelling up).
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("🎮" to tr("Play +20"), "🏆" to tr("Win +50"), "⚔️" to tr("Capture +5"), "🏠" to tr("Home +3")).forEach { (i, t) ->
                Text("$i $t", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.1f)).padding(horizontal = 7.dp, vertical = 4.dp))
            }
        }
        if (onWatchAd != null && economy.seasonVideosLeft() > 0 && level < Season.LEVELS) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF0E8A45).copy(alpha = 0.9f))
                    .clickable { onWatchAd { if (economy.claimSeasonVideo() > 0) { onFx(Fx.HOME); toast = "+${Season.VIDEO_XP} season XP" } } }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GameIconView(GameIcon.VIDEO, 14.dp)
                Spacer(Modifier.width(6.dp))
                Text(tr("+{0} XP · {1} left today", Season.VIDEO_XP, economy.seasonVideosLeft()), color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        GoldPassCard(gold, economy.coins, goldPrice, onBuyGold = onBuyGold, onBuyCoins = { confirmCoins = true })
        toast?.let { Text(it, color = Color(0xFF8BF0A9), fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp)) }
        val ready = economy.seasonToCollect()
        if (ready > 1) {
            val collectedText = tr("{0} rewards collected!", "#")
            Spacer(Modifier.height(10.dp))
            GoldButton(tr("COLLECT ALL ({0})", ready)) {
                val got = economy.claimAllSeason()
                if (got.isNotEmpty()) {
                    onFx(Fx.HOME)
                    toast = if (got.any { it.startsWith("item:") }) "🎉 Rewards collected · season item unlocked!" else "🎉 " + collectedText.replace("#", got.size.toString())
                    if ("spin" in got) onSpin()
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        // The track: FREE rewards (everyone) on the left, GOLD PASS rewards on the right, levels in the middle.
        val needPass = tr("Get the Gold Pass to collect gold rewards")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TrackHeader(tr("FREE"), "", Brush.horizontalGradient(listOf(Color(0xFF2BC07E), Color(0xFF0D6B2C))), Modifier.weight(1f))
            Text(tr("LEVEL"), color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.Black, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.width(48.dp))
            TrackHeader(tr("GOLD PASS"), if (gold) "🏆" else "🔒", Brush.horizontalGradient(listOf(Color(0xFFFFD54A), Color(0xFFE59A00))), Modifier.weight(1f), dark = true)
        }
        Spacer(Modifier.height(6.dp))
        for (l in 1..Season.LEVELS) {
            val reached = l <= level
            val current = l == level + 1
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                RewardCell(Season.free(l), reached, l in economy.seasonFree, locked = false, Modifier.weight(1f).padding(vertical = 3.dp)) { claim(l, isGold = false) }
                // Level node on a progress line.
                Box(Modifier.width(48.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(4.dp).fillMaxHeight().background(if (reached) Palette.gold else Color.White.copy(alpha = 0.15f)))
                    Box(
                        Modifier.size(if (current) 36.dp else 32.dp).clip(CircleShape)
                            .background(if (reached) Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.gold)) else Brush.verticalGradient(listOf(Color(0xFF3A2470), Color(0xFF24154A))))
                            .border(if (current) 2.dp else 1.dp, if (current) Palette.gold else Color.White.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text("$l", color = if (reached) Palette.ink else Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp) }
                }
                RewardCell(Season.gold(l), reached, l in economy.seasonBonus, locked = !gold, Modifier.weight(1f).padding(vertical = 3.dp)) {
                    if (gold) claim(l, isGold = true) else toast = "🔒 $needPass"
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Season items are yours to keep. A new season with new rewards starts when this one ends."),
            color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, textAlign = TextAlign.Center,
        )
    }
    if (confirmCoins) {
        val unlockedText = "🏆 " + tr("Gold Pass unlocked!")
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmCoins = false },
            title = { Text(tr("Unlock the Gold Pass?")) },
            text = { Text(tr("{0} coins for this season's Gold Pass. Gold rewards for the levels you've reached are ready at once.", formatCoins(Season.GOLD_PASS_COINS))) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    confirmCoins = false
                    if (economy.buyGoldPassWithCoins()) { onFx(Fx.WIN); toast = unlockedText }
                }) { Text(tr("Unlock")) }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmCoins = false }) { Text(tr("Cancel")) } },
        )
    }
}

/** The Gold Pass offer (or, once bought, its status). */
@Composable
private fun GoldPassCard(owned: Boolean, coins: Int, price: String?, onBuyGold: () -> Unit, onBuyCoins: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3A1270), Color(0xFF8A2BE2), Color(0xFF3A1270))))
            .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(22.dp))
            .shine()
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LudoDice(face = 6, rolling = false, skin = Cosmetics.diceById("goldpass"), modifier = Modifier.size(44.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (owned) "✓ " + tr("GOLD PASS ACTIVE") else tr("GOLD PASS"), color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Text(
                    if (owned) tr("Gold rewards unlocked · +{0}% season XP", Season.GOLD_XP_BONUS_PERCENT)
                    else tr("30 gold rewards worth {0}+ coins, the Gold Pass dice, Champion Arena board and +{1}% season XP", formatCoins(Season.goldValue / 1000 * 1000), Season.GOLD_XP_BONUS_PERCENT),
                    color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp,
                )
            }
        }
        if (!owned) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (price != null) {
                    Text(
                        tr("BUY · {0}", price),
                        color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 14.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(50))
                            .background(Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)))
                            .clickable(onClick = onBuyGold).padding(vertical = 10.dp),
                    )
                }
                val afford = coins >= Season.GOLD_PASS_COINS
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(50))
                        .background(if (afford) Brush.verticalGradient(listOf(Color(0xFF9B6BFF), Color(0xFF6A35E8))) else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.1f))))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(50))
                        .clickable(enabled = afford, onClick = onBuyCoins).padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Coin(18.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(formatCoins(Season.GOLD_PASS_COINS), color = Color.White.copy(alpha = if (afford) 1f else 0.6f), fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
            }
            if (coins < Season.GOLD_PASS_COINS && price == null) {
                Text(tr("Need {0} more", formatCoins(Season.GOLD_PASS_COINS - coins)), color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun TrackHeader(label: String, icon: String, bg: Brush, modifier: Modifier, dark: Boolean = false) {
    Text(
        (if (icon.isNotEmpty()) "$icon " else "") + label,
        color = if (dark) Palette.ink else Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp, textAlign = TextAlign.Center,
        modifier = modifier.clip(RoundedCornerShape(50)).background(bg).padding(vertical = 6.dp),
    )
}

/**
 * One reward on the season track. Like the passes in big mobile games: rewards you haven't reached yet are simply
 * shown (no lock), reached ones say COLLECT, collected ones are ticked, and only the Gold track is locked (🔒)
 * until the Gold Pass is bought.
 */
@Composable
private fun RewardCell(reward: Season.Reward, reached: Boolean, claimed: Boolean, locked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val (icon, label) = when (reward) {
        is Season.Reward.Coins -> "🪙" to formatCoins(reward.amount)
        is Season.Reward.FreeSpin -> "🎡" to tr("Spin")
        is Season.Reward.Item -> when (reward.kind) {
            "dice" -> "🎲" to tr("Dice")
            "frame" -> "🖼" to tr("Frame")
            else -> "🏁" to tr("Board")
        }
    }
    val special = reward is Season.Reward.Item
    val ready = reached && !claimed && !locked
    val pulse = rememberInfiniteTransition(label = "ready")
    val glow by pulse.animateFloat(0.55f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "g")
    Box(modifier.alpha(if (locked) 0.6f else 1f)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    when {
                        claimed -> Brush.verticalGradient(listOf(Color(0xFF1EA84B).copy(alpha = 0.45f), Color(0xFF0D6B2C).copy(alpha = 0.35f)))
                        ready -> Brush.verticalGradient(listOf(Color(0xFFFFE58A).copy(alpha = 0.5f), Palette.gold.copy(alpha = 0.25f)))
                        special -> Brush.verticalGradient(listOf(Color(0xFF8A2BE2).copy(alpha = 0.5f), Color(0xFF3A1270).copy(alpha = 0.5f)))
                        else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.06f)))
                    }
                )
                .border(
                    if (ready) 2.dp else 1.dp,
                    when {
                        ready -> Palette.gold.copy(alpha = glow)
                        special -> Color(0xFFB98CFF)
                        else -> Color.White.copy(alpha = 0.12f)
                    },
                    RoundedCornerShape(14.dp),
                )
                .clickable(enabled = ready || locked, onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon == "🪙") Coin(18.dp) else Text(icon, fontSize = 18.sp)
                Spacer(Modifier.width(4.dp))
                Text(label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            when {
                claimed -> Text("✓ " + tr("COLLECTED"), color = Color(0xFF8BF0A9), fontWeight = FontWeight.Black, fontSize = 9.sp)
                ready -> Text(
                    tr("COLLECT"), color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 10.sp,
                    modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(50)).background(Palette.gold).padding(horizontal = 10.dp, vertical = 2.dp),
                )
                special -> Text(tr("Season item"), color = Color(0xFFD9C2FF), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (locked) {
            Text("🔒", fontSize = 13.sp, modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp))
        }
    }
}

/** Lifetime achievements: medals with tiers, progress to the next tier, coins to collect. */
@Composable
fun AchievementsDialog(economy: EconomyStore, values: Map<Achievements.Stat, Int>, onClose: () -> Unit, onFx: (Fx) -> Unit = {}) {
    var paid by remember { mutableStateOf(0) }
    GameDialog(tr("ACHIEVEMENTS"), onClose, celebrate = paid > 0) {
        if (paid > 0) Text("+${formatCoins(paid)} coins!", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 18.sp)
        Achievements.ALL.forEach { a ->
            val value = values[a.stat] ?: 0
            val done = economy.achievementsClaimed[a.id] ?: 0
            val reached = Achievements.tiersReached(a, value)
            val next = a.tiers.getOrNull(done)
            val canClaim = reached > done
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (canClaim) Palette.gold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                    .border(if (canClaim) 1.5.dp else 0.dp, if (canClaim) Palette.gold else Color.Transparent, RoundedCornerShape(18.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(46.dp).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFFFFF1B8), medalColor(done)))),
                    contentAlignment = Alignment.Center,
                ) { Text(a.emoji, fontSize = 22.sp) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(a.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Spacer(Modifier.width(6.dp))
                        Text("★".repeat(done) + "☆".repeat(a.tiers.size - done), color = Palette.gold, fontSize = 11.sp)
                    }
                    if (next != null) {
                        val text = a.describe.replace("{0}", formatCoins(next)).let { if (next == 1) it.replace("matches", "match").replace("pawns", "pawn") else it }
                        Text(text, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                        val f = (value.toFloat() / next).coerceIn(0f, 1f)
                        Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f))) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Color(0xFFFFE58A), Palette.gold))))
                        }
                        Text("${formatCoins(value.coerceAtMost(next))} / ${formatCoins(next)}", color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp)
                    } else {
                        Text("All tiers complete!", color = Color(0xFF8BF0A9), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (canClaim) {
                    Spacer(Modifier.width(6.dp))
                    Column(
                        Modifier.clip(RoundedCornerShape(14.dp)).background(Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)))
                            .clickable {
                                val p = economy.claimAchievement(a, value)
                                if (p > 0) { paid += p; onFx(Fx.HOME) }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(tr("CLAIM"), color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        Text(formatCoins(Achievements.reward(done)), color = Palette.ink, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) { GoldButton("OK", onClose) }
    }
}

private fun medalColor(tier: Int): Color = when (tier) {
    0 -> Color(0xFF6A5ACD)
    1 -> Color(0xFFCD7F32)
    2 -> Color(0xFFC0C0C0)
    3 -> Palette.gold
    else -> Color(0xFF7CF7FF)
}

/** The player's lifetime numbers, as achievement inputs. */
fun ProfileStore.achievementValues(): Map<Achievements.Stat, Int> {
    val s = stats
    return mapOf(
        Achievements.Stat.WINS to s.wins,
        Achievements.Stat.PLAYED to s.played,
        Achievements.Stat.CAPTURES to s.captures,
        Achievements.Stat.PAWNS_HOME to s.pawnsHome,
        Achievements.Stat.ONLINE_WINS to s.onlineWins,
        Achievements.Stat.SIXES to s.sixes,
        Achievements.Stat.FLAWLESS to s.flawlessWins,
        Achievements.Stat.BEST_STREAK to s.bestStreak,
        Achievements.Stat.LEVEL to s.level,
        Achievements.Stat.BIGGEST_POT to s.biggestPot,
        Achievements.Stat.QUICK_WINS to s.quickWins,
    )
}
