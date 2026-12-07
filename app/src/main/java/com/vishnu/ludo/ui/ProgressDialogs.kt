package com.vishnu.ludo.ui

import androidx.compose.animation.core.animateFloatAsState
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
 * The free season pass: a track of 30 levels. Each level has a free reward and, next to it, a bonus reward
 * that opens with a video ([onWatchAd] null hides those). [onSpin] opens the wheel for a won free spin.
 */
@Composable
fun SeasonPassDialog(
    economy: EconomyStore,
    onClose: () -> Unit,
    onFx: (Fx) -> Unit = {},
    onWatchAd: ((onGranted: () -> Unit) -> Unit)?,
    onSpin: () -> Unit,
) {
    val level = economy.seasonLevel()
    val today = java.time.LocalDate.now().toEpochDay()
    var toast by remember { mutableStateOf<String?>(null) }
    fun claim(l: Int, bonus: Boolean) {
        val r = economy.claimSeason(l, bonus) ?: return
        onFx(Fx.HOME)
        toast = when {
            r == "spin" -> { onSpin(); null }
            r.startsWith("item:") -> "🎉 Season item unlocked! Find it in the Shop."
            else -> r
        }
    }
    GameDialog("${tr("SEASON PASS")} ${Season.index(today)}", onClose, celebrate = toast != null) {
        Text("Ends in ${Season.daysLeft(today)} days · win season items at levels 10, 20, 30", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LevelBadge(level.coerceAtLeast(1), 46.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Season level $level / ${Season.LEVELS}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                val f by animateFloatAsState(Season.progress(economy.seasonXp), tween(800), label = "sp")
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Color(0xFFB98CFF), Palette.gold))))
                }
                Text("Play matches to earn season XP", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
            }
        }
        toast?.let { Text(it, color = Color(0xFF8BF0A9), fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 6.dp)) }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            Text("FREE", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 11.sp, modifier = Modifier.weight(1f).padding(start = 48.dp))
            Text("▶ BONUS", color = Color(0xFF8BF0A9), fontWeight = FontWeight.Black, fontSize = 11.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
        }
        for (l in 1..Season.LEVELS) {
            val reached = l <= level
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(if (reached) Palette.gold else Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) { Text("$l", color = if (reached) Palette.ink else Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.Black, fontSize = 14.sp) }
                Spacer(Modifier.width(8.dp))
                RewardCell(Season.free(l), reached, l in economy.seasonFree, video = false, Modifier.weight(1f)) { claim(l, bonus = false) }
                Spacer(Modifier.width(6.dp))
                RewardCell(Season.bonus(l), reached && onWatchAd != null, l in economy.seasonBonus, video = true, Modifier.weight(1f)) {
                    onWatchAd?.invoke { claim(l, bonus = true) }
                }
            }
        }
    }
}

@Composable
private fun RewardCell(reward: Season.Reward, open: Boolean, claimed: Boolean, video: Boolean, modifier: Modifier, onClaim: () -> Unit) {
    val (icon, label) = when (reward) {
        is Season.Reward.Coins -> "🪙" to formatCoins(reward.amount)
        is Season.Reward.FreeSpin -> "🎡" to "Spin"
        is Season.Reward.Item -> when (reward.kind) {
            "dice" -> "🎲" to "Dice ✨"
            "frame" -> "🖼" to "Frame ✨"
            else -> "🏁" to "Board ✨"
        }
    }
    val special = reward is Season.Reward.Item
    Row(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    claimed -> Brush.horizontalGradient(listOf(Color(0xFF1EA84B).copy(alpha = 0.35f), Color(0xFF1EA84B).copy(alpha = 0.15f)))
                    open -> Brush.horizontalGradient(listOf(Palette.gold.copy(alpha = 0.4f), Palette.gold.copy(alpha = 0.15f)))
                    else -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.04f)))
                }
            )
            .border(if (special) 1.5.dp else 0.dp, if (special) Color(0xFFB98CFF) else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(enabled = open && !claimed, onClick = onClaim)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon == "🪙") Coin(18.dp) else Text(icon, fontSize = 18.sp)
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        when {
            claimed -> Text("✓", color = Color(0xFF8BF0A9), fontWeight = FontWeight.Black)
            open -> Text(if (video) "▶" else tr("CLAIM"), color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 10.sp,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Palette.gold).padding(horizontal = 6.dp, vertical = 2.dp))
            else -> Text("🔒", fontSize = 12.sp)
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
