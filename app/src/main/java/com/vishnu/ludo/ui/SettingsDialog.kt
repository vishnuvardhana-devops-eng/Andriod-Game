package com.vishnu.ludo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Sound, vibration, graphics quality, reminders and language. */
@Composable
fun SettingsDialog(settings: Settings, onClose: () -> Unit, onNotifications: (Boolean) -> Unit = settings::updateNotifications) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF5B3BD6), Color(0xFF2A1C7A), Color(0xFF1A1250))))
                .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(28.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(18.dp),
        ) {
            Box(Modifier.fillMaxWidth()) {
                Text(tr("SETTINGS"), color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 22.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.Center))
                Box(Modifier.align(Alignment.CenterEnd)) { CloseButton(onClose) }
            }
            Spacer(Modifier.height(14.dp))
            ToggleRow("🔊", tr("Sound"), settings.sound, settings::updateSound)
            ToggleRow("📳", tr("Vibration"), settings.haptics, settings::updateHaptics)
            ToggleRow("🔔", tr("Reminders"), settings.notifications, onNotifications)
            Spacer(Modifier.height(8.dp))
            Label("✨  " + tr("Graphics"))
            Choice(
                listOf(GraphicsMode.AUTO to tr("Auto"), GraphicsMode.HIGH to tr("High"), GraphicsMode.LOW to tr("Smooth")),
                settings.graphics, settings::updateGraphics,
            )
            Text(
                if (settings.lowGraphics) tr("Fewer effects for a smoother game on this phone.") else tr("Full effects and animations."),
                color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
            )
            Label("🌐  " + tr("Language"))
            Choice(Strings.LANGUAGES, settings.language, settings::updateLanguage)
            Spacer(Modifier.height(14.dp))
            var rules by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            Text(
                (if (rules) "▾  " else "▸  ") + tr("How to play"),
                color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 15.sp,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { rules = !rules }.padding(vertical = 6.dp),
            )
            if (rules) {
                listOf(
                    "🎲 Roll a 6 to bring a pawn out of your yard (in Quick mode pawns start out).",
                    "👣 Move pawns round the board by the number rolled, then up your coloured path to the centre.",
                    "⚔️ Land on a rival's pawn to send it back to their yard — and roll again.",
                    "⭐ Star squares are safe: nobody can be captured there.",
                    "6️⃣ A six, a capture or a pawn reaching home gives another roll. Three sixes in a row lose the turn.",
                    "🏆 Classic: get all 4 pawns home first. Quick: the first 2 home wins.",
                    "⏱️ Take too long and the game plays your move for you.",
                ).forEach { Text(tr(it), color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp)) }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun ToggleRow(icon: String, label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onChange(!on) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, fontSize = 18.sp)
        Spacer(Modifier.width(10.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
        // Pill switch.
        Box(
            Modifier
                .size(width = 50.dp, height = 28.dp)
                .clip(RoundedCornerShape(50))
                .background(if (on) Brush.horizontalGradient(listOf(Color(0xFF6BE08F), Color(0xFF1EA84B))) else Brush.horizontalGradient(listOf(Color(0xFF55507A), Color(0xFF3A3560))))
                .padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White)) }
    }
}

@Composable
private fun <T> Choice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.25f)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
                    .clickable { onSelect(value) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (on) Palette.ink else Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1) }
        }
    }
}
