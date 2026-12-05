package com.vishnu.ludo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Build-your-own avatar. [firstTime] is the welcome version shown right after sign-up: it also asks for
 * the player's name and has no back button, so every new player leaves with their own character.
 */
@Composable
fun AvatarMakerScreen(profile: ProfileStore, firstTime: Boolean, onDone: () -> Unit) {
    var code by rememberSaveable { mutableStateOf(if (AvatarLook.isLook(profile.avatar)) profile.avatar else AvatarLook.random().encode()) }
    val look = AvatarLook.decode(code) ?: AvatarLook()
    var partIndex by rememberSaveable { mutableStateOf(0) }
    val part = AvatarPart.entries[partIndex]
    var name by rememberSaveable { mutableStateOf(if (profile.name == "Player") "" else profile.name) }
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    fun change(newLook: AvatarLook) {
        code = newLook.encode()
        scope.launch { pop.snapTo(0.92f); pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium)) }
    }
    fun save() {
        profile.updateAvatar(code)
        profile.updateName(name.ifBlank { profile.name })
        onDone()
    }
    if (!firstTime) BackHandler(onBack = onDone)

    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (firstTime) Spacer(Modifier.size(40.dp)) else RoundIcon("←", onDone)
                Spacer(Modifier.weight(1f))
                Text(
                    if (firstTime) "CREATE YOUR PLAYER" else "AVATAR MAKER",
                    color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 2.sp,
                )
                Spacer(Modifier.weight(1f))
                RoundIcon("🎲") { change(AvatarLook.random()) }
            }
            if (firstTime) {
                Spacer(Modifier.height(6.dp))
                Text("Make a character that looks like you. Friends will see it in every game.", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(16.dp))

            Box(
                Modifier.size(190.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .border(5.dp, Brush.sweepGradient(listOf(Palette.red.base, Palette.green.base, Palette.yellow.base, Palette.blue.base, Palette.red.base)), CircleShape)
                    .padding(9.dp),
                contentAlignment = Alignment.Center,
            ) { AvatarImage(code, 172.dp) }

            Spacer(Modifier.height(14.dp))
            NameBox(name, placeholder = if (firstTime) "Your name" else profile.name) { name = it }

            Spacer(Modifier.height(18.dp))
            // Part tabs.
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AvatarPart.entries.forEachIndexed { i, p ->
                    val sel = i == partIndex
                    Text(
                        "${p.icon} ${p.title}",
                        color = if (sel) Palette.ink else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)) else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.08f))))
                            .clickable { partIndex = i }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            // Choices for the selected part.
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp)).padding(14.dp),
            ) {
                (0 until part.count).chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { i ->
                            OptionTile(part, i, look, selected = look.get(part) == i, modifier = Modifier.weight(1f)) { change(look.with(part, i)) }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            GoldButton(if (firstTime) "LET'S PLAY!" else "SAVE AVATAR") { save() }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun OptionTile(part: AvatarPart, index: Int, look: AvatarLook, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.06f else 1f, spring(dampingRatio = 0.45f), label = "tile")
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
            .border(if (selected) 3.dp else 1.dp, if (selected) Palette.gold else Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (part.isColour) {
            val c = AvatarPalette.swatch(part, index)
            val brush = if (part == AvatarPart.BACKGROUND) {
                val (a, b) = AvatarPalette.backgrounds[index]
                Brush.linearGradient(listOf(a, b))
            } else {
                Brush.radialGradient(listOf(c, c.copy(alpha = 0.85f)))
            }
            Box(Modifier.size(46.dp).clip(CircleShape).background(brush).border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape))
        } else {
            // A still preview of the whole character wearing this choice.
            AvatarImage(look.with(part, index).encode(), 52.dp, animated = false)
            Spacer(Modifier.height(4.dp))
            Text(part.labels[index], color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun NameBox(value: String, placeholder: String, onChange: (String) -> Unit) {
    Box(
        Modifier.width(240.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.1f)).padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (value.isEmpty()) Text(placeholder, color = Color.White.copy(alpha = 0.4f), fontSize = 20.sp, fontWeight = FontWeight.Black)
        BasicTextField(
            value = value,
            onValueChange = { if (it.length <= ProfileStore.MAX_NAME) onChange(it) },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(Palette.gold),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
