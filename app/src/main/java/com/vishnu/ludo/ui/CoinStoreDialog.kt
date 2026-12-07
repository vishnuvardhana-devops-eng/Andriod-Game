package com.vishnu.ludo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One way to get coins, free or paid. [action] null = not available right now (shown greyed). */
data class CoinOffer(val icon: String, val title: String, val sub: String, val badge: String?, val action: (() -> Unit)?)

/**
 * "Get coins", opened from the + next to the coin counter: every free way to earn first, then the small
 * paid options (₹10 packs), then VIP.
 */
@Composable
fun CoinStoreDialog(
    coins: Int,
    free: List<CoinOffer>,
    starterPrice: String?,
    onStarter: () -> Unit,
    packPrice: String?,
    packCoins: Int,
    onPack: () -> Unit,
    vipPrice: String?,
    vipActive: Boolean,
    onVip: () -> Unit,
    onClose: () -> Unit,
) {
    GameDialog(tr("GET COINS"), onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Coin(30.dp)
            Spacer(Modifier.width(8.dp))
            Text(formatCoins(coins), color = Color.White, fontWeight = FontWeight.Black, fontSize = 26.sp)
        }
        Spacer(Modifier.height(12.dp))
        Section(tr("FREE COINS"))
        free.forEach { OfferRow(it) }
        if (starterPrice != null || packPrice != null) {
            Spacer(Modifier.height(10.dp))
            Section(tr("COIN PACKS"))
            if (starterPrice != null) {
                PaidCard(
                    title = "STARTER BUNDLE",
                    lines = "5,000 coins + Lucky Charm dice",
                    tag = "ONE-TIME OFFER",
                    price = starterPrice,
                    colors = listOf(Color(0xFFFF6B3D), Color(0xFFC8102E)),
                    onClick = onStarter,
                ) { Text("🎁", fontSize = 34.sp) }
                Spacer(Modifier.height(8.dp))
            }
            if (packPrice != null) {
                PaidCard(
                    title = "${formatCoins(packCoins)} COINS",
                    lines = "Buy as often as you like",
                    tag = null,
                    price = packPrice,
                    colors = listOf(Color(0xFF3A2A8C), Color(0xFF1E1650)),
                    onClick = onPack,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        for (i in 0 until 3) Box(Modifier.padding(start = (i * 9).dp, top = (i * 4).dp)) { Coin(26.dp) }
                    }
                }
            }
        }
        if (vipActive || vipPrice != null) {
            Spacer(Modifier.height(10.dp))
            PaidCard(
                title = if (vipActive) "YOU'RE VIP 👑" else "VIP",
                lines = "No ads · +500 coins every day · VIP Crown frame",
                tag = if (vipActive) null else "PER MONTH",
                price = if (vipActive) "ACTIVE" else vipPrice!!,
                colors = listOf(Color(0xFF6A2BD1), Color(0xFF2A0C66)),
                onClick = if (vipActive) ({}) else onVip,
            ) { Framed(Cosmetics.frameById("vip"), 34.dp) { Text("👑", fontSize = 24.sp) } }
        }
        Spacer(Modifier.height(8.dp))
        Text("Payments are handled safely by Google Play.", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
    }
}

@Composable
private fun Section(text: String) {
    Text(text, color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 1.5.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp))
}

@Composable
private fun OfferRow(o: CoinOffer) {
    val on = o.action != null
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = if (on) 0.12f else 0.05f))
            .clickable(enabled = on) { o.action?.invoke() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(o.icon, fontSize = 24.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(o.title, color = Color.White.copy(alpha = if (on) 1f else 0.5f), fontWeight = FontWeight.Black, fontSize = 14.sp)
            Text(o.sub, color = Color.White.copy(alpha = if (on) 0.7f else 0.4f), fontSize = 11.sp)
        }
        if (o.badge != null) {
            Text(
                o.badge,
                color = if (on) Palette.ink else Color.White.copy(alpha = 0.6f),
                fontWeight = FontWeight.Black, fontSize = 12.sp,
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(if (on) Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)) else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.1f))))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun PaidCard(title: String, lines: String, tag: String?, price: String, colors: List<Color>, onClick: () -> Unit, art: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(colors))
            .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(20.dp))
            .shine()
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) { art() }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            if (tag != null) Text(tag, color = Palette.gold, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
            Text(lines, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
        }
        Text(
            price,
            color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 15.sp,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold))).padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}
