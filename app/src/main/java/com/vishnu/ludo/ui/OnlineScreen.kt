package com.vishnu.ludo.ui

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vishnu.ludo.game.Player
import com.vishnu.ludo.game.PlayerColor
import com.vishnu.ludo.game.Ruleset
import com.vishnu.ludo.online.AuthManager
import com.vishnu.ludo.online.Member
import com.vishnu.ludo.online.OnlineReferee
import com.vishnu.ludo.online.OnlineViewModel
import com.vishnu.ludo.online.PhoneStep
import com.vishnu.ludo.online.RoomStatus
import kotlinx.coroutines.launch

/** Entry point for "Play with friends": sign-in → create/join → lobby → live game. */
@Composable
fun OnlineScreen(
    auth: AuthManager,
    online: OnlineViewModel,
    profile: ProfileStore,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onBack: () -> Unit,
    /** Gives up on quick match and opens a solo game instead. */
    onPlaySolo: () -> Unit = onBack,
) {
    val room = online.room
    val user = auth.user
    when {
        !auth.available -> SimplePage("PLAY ONLINE", onBack) { SetupNeeded() }
        user == null -> SimplePage("SIGN IN", onBack) { SignIn(auth) }
        room == null -> SimplePage("PLAY ONLINE", onBack) {
            OnlineHome(auth, online, profile)
        }
        room.status == RoomStatus.LOBBY && room.isPublic -> SimplePage("QUICK MATCH", onBack = { online.cancelSearch() }) {
            FindingPlayers(online, onPlaySolo = { online.cancelSearch(); onPlaySolo() })
        }
        room.status == RoomStatus.LOBBY -> SimplePage("ROOM", onBack = { online.leaveRoom() }) { Lobby(online) }
        else -> {
            if (online.state != null) GameScreen(online, soundOn, onToggleSound)
            else SimplePage("ROOM", onBack = { online.leaveRoom() }) { Connecting() }
        }
    }
}

@Composable
internal fun SimplePage(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon("←", onBack)
                Spacer(Modifier.weight(1f))
                Text(title, color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 2.sp)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(40.dp))
            }
            Spacer(Modifier.height(18.dp))
            content()
        }
    }
}

@Composable
private fun GlassCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.05f))))
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(26.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Composable
private fun SetupNeeded() {
    GlassCard {
        Text("🌐", fontSize = 52.sp)
        Spacer(Modifier.height(8.dp))
        Text("Online play isn't switched on in this build", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "This version was built without a Firebase configuration. Add google-services.json to the project (see FIREBASE_SETUP.md) and rebuild to play with friends online.",
            color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, textAlign = TextAlign.Center,
        )
    }
}

// ---------------- Sign in ----------------

/** First screen for anyone who isn't signed in yet: sign up / sign in before reaching the home page. */
@Composable
fun WelcomeScreen(auth: AuthManager) {
    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Hero(0.85f)
            Spacer(Modifier.height(22.dp))
            SignIn(
                auth,
                showIcon = false,
                title = "Welcome! Let's get you in",
                subtitle = "New here? Signing in creates your account.",
            )
        }
    }
}

@Composable
private fun SignIn(
    auth: AuthManager,
    title: String = "Play Ludo with friends",
    subtitle: String = "Sign in so your friends can find you in rooms",
    showIcon: Boolean = true,
) {
    val activity = androidx.activity.compose.LocalActivity.current ?: return
    val scope = rememberCoroutineScope()
    if (showIcon) {
        AppIcon(96.dp)
        Spacer(Modifier.height(14.dp))
    }
    Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp, textAlign = TextAlign.Center)
    Text(subtitle, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, textAlign = TextAlign.Center)
    Spacer(Modifier.height(20.dp))

    GlassCard {
        PressableButton(
            onClick = { scope.launch { auth.signInWithGoogle(activity) } },
            depth = Color(0xFFB9B4C9),
            face = Brush.verticalGradient(listOf(Color.White, Color(0xFFF1EEF8))),
            height = 58.dp,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GoogleG(22.dp)
                Spacer(Modifier.width(12.dp))
                Text("Continue with Google", color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 17.sp)
            }
        }
        if (AuthManager.PHONE_SIGN_IN) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.2f)))
                Text("  or use your mobile  ", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                Box(Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.2f)))
            }
            Spacer(Modifier.height(16.dp))
            PhoneSignIn(auth, activity)
        }
    }
    Spacer(Modifier.height(12.dp))
    auth.error?.let { ErrorText(it) }
    Spacer(Modifier.height(8.dp))
    Text(
        "Continue as guest",
        color = Color.White.copy(alpha = 0.75f),
        fontSize = 14.sp,
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { scope.launch { auth.signInAsGuest() } }.padding(horizontal = 16.dp, vertical = 8.dp),
    )
    if (auth.busy) Spinner()
}

@Composable
private fun PhoneSignIn(auth: AuthManager, activity: Activity) {
    val scope = rememberCoroutineScope()
    var number by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    AnimatedContent(
        targetState = auth.phoneStep,
        transitionSpec = { (slideInVertically { it / 4 } + fadeIn()) togetherWith fadeOut() },
        label = "phone",
    ) { step ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            when (step) {
                PhoneStep.EnterNumber, PhoneStep.Sending -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FieldBox(Modifier.width(92.dp)) { Text("🇮🇳 +91", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, softWrap = false) }
                        Spacer(Modifier.width(8.dp))
                        FieldBox(Modifier.weight(1f)) {
                            InputText(number, { number = it.filter(Char::isDigit).take(10) }, "Mobile number", KeyboardType.Phone)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    GoldButton(if (step == PhoneStep.Sending) "SENDING…" else "SEND OTP") {
                        if (step != PhoneStep.Sending) {
                            if (number.length == 10) auth.sendCode(activity, "+91$number")
                            else auth.error = "Enter your 10-digit mobile number."
                        }
                    }
                }
                is PhoneStep.EnterCode, PhoneStep.Verifying -> {
                    val sentTo = (step as? PhoneStep.EnterCode)?.number ?: ""
                    Text("Enter the 6-digit code sent to $sentTo", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    CodeBoxes(code) { code = it.filter(Char::isDigit).take(6) }
                    Spacer(Modifier.height(12.dp))
                    GoldButton(if (step == PhoneStep.Verifying || auth.busy) "VERIFYING…" else "VERIFY") {
                        if (code.length == 6) scope.launch { auth.verifyCode(code) }
                    }
                    Row(Modifier.padding(top = 6.dp)) {
                        SmallLink("Change number") { code = ""; auth.backToNumber() }
                        if (step is PhoneStep.EnterCode) {
                            var left by remember(step) { mutableIntStateOf(30) }
                            LaunchedEffect(step) { while (left > 0) { kotlinx.coroutines.delay(1000); left-- } }
                            SmallLink(if (left > 0) "Resend in ${left}s" else "Resend code") {
                                if (left == 0) auth.sendCode(activity, step.number, step.token)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Six boxes for the OTP, backed by one hidden text field. */
@Composable
private fun CodeBoxes(value: String, onChange: (String) -> Unit) {
    Box(contentAlignment = Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0 until 6) {
                val ch = value.getOrNull(i)?.toString() ?: ""
                val active = i == value.length
                Box(
                    Modifier
                        .size(44.dp, 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.3f))
                        .border(2.dp, if (active) Palette.gold else Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text(ch, color = Color.White, fontWeight = FontWeight.Black, fontSize = 24.sp) }
            }
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            textStyle = TextStyle(color = Color.Transparent),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier.matchParentSizeCompat(),
        )
    }
}

private fun Modifier.matchParentSizeCompat(): Modifier = this.size(44.dp * 6 + 40.dp, 52.dp)

@Composable
private fun FieldBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.3f))
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) { content() }
}

@Composable
private fun InputText(value: String, onChange: (String) -> Unit, hint: String, type: KeyboardType, big: Boolean = false) {
    Box(contentAlignment = Alignment.CenterStart) {
        if (value.isEmpty()) Text(hint, color = Color.White.copy(alpha = 0.4f), fontSize = if (big) 22.sp else 16.sp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = type),
            textStyle = TextStyle(color = Color.White, fontSize = if (big) 26.sp else 17.sp, fontWeight = FontWeight.Bold, letterSpacing = if (big) 8.sp else 0.sp),
            cursorBrush = SolidColor(Palette.gold),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SmallLink(text: String, onClick: () -> Unit) {
    Text(text, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp))
}

@Composable
private fun ErrorText(text: String) {
    Text(
        "⚠️ $text",
        color = Color(0xFFFFB4B4),
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x33FF4F4F)).padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun Spinner() {
    val a by rememberInfiniteTransition(label = "spin").animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "a")
    Canvas(Modifier.padding(8.dp).size(28.dp).graphicsLayer { rotationZ = a }) {
        drawArc(Palette.gold, 0f, 270f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(5f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
}

/** Google "G" mark drawn as four coloured arcs. */
@Composable
private fun GoogleG(size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.2f)
        val inset = w * 0.1f
        val tl = Offset(inset, inset)
        val sz = androidx.compose.ui.geometry.Size(w - 2 * inset, w - 2 * inset)
        drawArc(Color(0xFFEA4335), 200f, 110f, false, tl, sz, style = stroke)
        drawArc(Color(0xFFFBBC05), 130f, 70f, false, tl, sz, style = stroke)
        drawArc(Color(0xFF34A853), 40f, 90f, false, tl, sz, style = stroke)
        drawArc(Color(0xFF4285F4), -45f, 85f, false, tl, sz, style = stroke)
        drawRect(Color(0xFF4285F4), topLeft = Offset(w * 0.5f, w * 0.42f), size = androidx.compose.ui.geometry.Size(w * 0.42f, w * 0.17f))
    }
}

// ---------------- Create / join ----------------

@Composable
private fun OnlineHome(auth: AuthManager, online: OnlineViewModel, profile: ProfileStore) {
    var code by rememberSaveable { mutableStateOf("") }
    var players by rememberSaveable { mutableIntStateOf(4) }
    var ruleset by rememberSaveable { mutableStateOf(Ruleset.CLASSIC) }
    val me = Member("", profile.name, profile.avatar, 0)

    Row(verticalAlignment = Alignment.CenterVertically) {
        AvatarImage(profile.avatar, 54.dp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text("Hi, ${profile.name}!", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
            val who = auth.user?.let { it.phone ?: it.name ?: if (it.isGuest) "Guest" else null } ?: ""
            Text("Signed in · $who", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
    Spacer(Modifier.height(18.dp))

    // Quick match: real players looking for the same game right now.
    var qPlayers by rememberSaveable { mutableIntStateOf(2) }
    var qRules by rememberSaveable { mutableStateOf(Ruleset.QUICK) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Palette.red.light, Palette.red.base, Palette.red.dark)))
            .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Palette.goldDark)), RoundedCornerShape(26.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("⚡  QUICK MATCH", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp, letterSpacing = 1.sp)
        Text("Play with real players from anywhere", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("👥 2 players", qPlayers == 2, Modifier.weight(1f)) { qPlayers = 2 }
            Chip("👥 4 players", qPlayers == 4, Modifier.weight(1f)) { qPlayers = 4 }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Ruleset.entries.forEach { r ->
                Chip((if (r == Ruleset.QUICK) "⚡ " else "👑 ") + r.title, r == qRules, Modifier.weight(1f)) { qRules = r }
            }
        }
        Spacer(Modifier.height(14.dp))
        GoldButton(if (online.working) "SEARCHING…" else "FIND PLAYERS") { online.quickMatch(me, qRules, qPlayers) }
    }
    Spacer(Modifier.height(14.dp))

    GlassCard {
        Text("🏠  CREATE A ROOM", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 1.sp)
        Text("Get a code and share it with friends", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Ruleset.entries.forEach { r ->
                Chip((if (r == Ruleset.QUICK) "⚡ " else "👑 ") + r.title, r == ruleset, Modifier.weight(1f)) { ruleset = r }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (n in 2..4) Chip("$n players", n == players, Modifier.weight(1f)) { players = n }
        }
        Spacer(Modifier.height(14.dp))
        GoldButton(if (online.working) "CREATING…" else "CREATE ROOM") { online.create(me, ruleset, players) }
    }
    Spacer(Modifier.height(14.dp))
    GlassCard {
        Text("🔑  JOIN A ROOM", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 1.sp)
        Text("Enter the 6-digit code your friend shared", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        FieldBox(Modifier.fillMaxWidth()) { InputText(code, { code = it.filter(Char::isDigit).take(6) }, "Room code", KeyboardType.Number, big = true) }
        // Opened from an invite link: fill in the friend's room and join it.
        LaunchedEffect(online.pendingCode) {
            online.pendingCode?.let { c -> code = c; online.pendingCode = null; online.join(c, me) }
        }
        Spacer(Modifier.height(12.dp))
        PressableButton(
            onClick = { if (code.length == 6) online.join(code, me) else online.lobbyError = "Room codes have 6 digits." },
            depth = Palette.blue.dark,
            face = Brush.verticalGradient(listOf(Palette.blue.light, Palette.blue.base)),
            height = 58.dp,
        ) { Text(if (online.working) "JOINING…" else "JOIN ROOM", color = Color.White, fontWeight = FontWeight.Black, fontSize = 19.sp) }
    }
    Spacer(Modifier.height(10.dp))
    online.lobbyError?.let { ErrorText(it) }
    Spacer(Modifier.height(6.dp))
    // Signing out lives in Profile, where it also keeps your progress safe in the cloud.
}

@Composable
private fun Chip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Brush.verticalGradient(listOf(Color(0xFF9B6BFF), Color(0xFF6A35E8))) else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.08f))))
            .border(2.dp, if (selected) Palette.gold else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
}

// ---------------- Lobby ----------------

@Composable
private fun Lobby(online: OnlineViewModel) {
    val room = online.room ?: return
    val context = LocalContext.current
    Text("Share this code with your friends", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        room.code.forEachIndexed { i, ch ->
            val pop = remember { Animatable(0f) }
            LaunchedEffect(Unit) { kotlinx.coroutines.delay(i * 70L); pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)) }
            Box(
                Modifier
                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .size(46.dp, 60.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFE58A), Palette.gold)))
                    .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(ch.toString(), color = Palette.ink, fontWeight = FontWeight.Black, fontSize = 30.sp) }
        }
    }
    Spacer(Modifier.height(14.dp))
    PressableButton(
        onClick = {
            com.vishnu.ludo.online.Invites.share(context, com.vishnu.ludo.online.Invites.inviteText(context, online.myUid, room.code))
        },
        depth = Palette.green.dark,
        face = Brush.verticalGradient(listOf(Palette.green.light, Palette.green.base)),
        height = 56.dp,
    ) { Text("💬  INVITE ON WHATSAPP", color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp) }

    Spacer(Modifier.height(18.dp))
    GlassCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("PLAYERS", color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.weight(1f))
            Text("${room.members.size}/${room.maxPlayers} · ${room.ruleset.title}", color = Palette.gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        // Seats are assigned exactly as the game will: two players face each other across the board.
        val members = room.ordered
        val colors = OnlineReferee.seatColors(maxOf(2, members.size))
        for (i in 0 until room.maxPlayers) {
            val m = members.getOrNull(i)
            val seatColor = colors.getOrElse(i) { PlayerColor.entries.first { it !in colors } }
            SeatRow(m, seatColor, isHost = m?.uid == room.host, index = i)
        }
    }
    Spacer(Modifier.height(16.dp))
    if (online.isHost) {
        val ready = room.members.size >= 2
        GoldButton(if (ready) "START GAME" else "WAITING FOR PLAYERS…") { if (ready) online.startGame() }
        if (ready && room.members.size < room.maxPlayers) {
            Text("You can start now, or wait for more friends", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
    } else {
        WaitingDots("Waiting for the host to start")
    }
    Spacer(Modifier.height(8.dp))
    online.lobbyError?.let { ErrorText(it) }
    SmallLink("Leave room") { online.leaveRoom() }
}

@Composable
private fun SeatRow(m: Member?, color: PlayerColor, isHost: Boolean, index: Int) {
    val tone = Palette.of(color)
    val appear = remember(m?.uid) { Animatable(if (m == null) 1f else 0f) }
    LaunchedEffect(m?.uid) { appear.animateTo(1f, spring(dampingRatio = 0.55f)) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .graphicsLayer { translationX = (1 - appear.value) * 200f; alpha = appear.value.coerceIn(0f, 1f) }
            .clip(RoundedCornerShape(16.dp))
            .background(if (m != null) tone.base.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (m != null) {
            Box {
                PlayerAvatar(Player(color, m.name, false, m.avatar), 42.dp)
                Box(Modifier.align(Alignment.BottomEnd).size(12.dp).clip(CircleShape).background(if (m.online) Color(0xFF3DDC84) else Color.Gray).border(2.dp, Color.White, CircleShape))
            }
            Spacer(Modifier.width(12.dp))
            Text(m.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
            if (isHost) Text("👑 HOST", color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 11.sp)
        } else {
            val pulse by rememberInfiniteTransition(label = "empty$index").animateFloat(0.3f, 0.8f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "p")
            Box(Modifier.size(42.dp).clip(CircleShape).border(2.dp, Color.White.copy(alpha = pulse), CircleShape), contentAlignment = Alignment.Center) {
                Text("?", color = Color.White.copy(alpha = pulse), fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
            Text("Waiting for player…", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
        }
    }
}

@Composable
private fun WaitingDots(text: String) {
    val t by rememberInfiniteTransition(label = "wait").animateFloat(0f, 4f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "t")
    Text(text + ".".repeat(t.toInt().coerceAtMost(3)), color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Connecting() {
    Spacer(Modifier.height(60.dp))
    Spinner()
    WaitingDots("Connecting to the table")
}

/** Quick match waiting room: a radar while seats fill with real players, and an honest way out if nobody comes. */
@Composable
internal fun FindingPlayers(online: OnlineViewModel, onPlaySolo: () -> Unit) {
    val room = online.room ?: return
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(1000); now = System.currentTimeMillis() } }
    val waited = ((now - online.searchStartedAt.takeIf { it > 0 }.let { it ?: now }) / 1000).coerceAtLeast(0)
    val radar by androidx.compose.animation.core.rememberInfiniteTransition(label = "radar").animateFloat(
        0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1800)), label = "r",
    )
    Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val c = center
            for (k in 0 until 3) {
                val t = (radar + k / 3f) % 1f
                drawCircle(Palette.gold.copy(alpha = 0.6f * (1 - t)), radius = size.minDimension / 2 * t, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(4f))
            }
            drawArc(
                androidx.compose.ui.graphics.Brush.sweepGradient(listOf(Color.Transparent, Palette.gold.copy(alpha = 0.5f)), center = c),
                startAngle = radar * 360f - 60f, sweepAngle = 60f, useCenter = true,
            )
        }
        AppIcon(84.dp)
    }
    Spacer(Modifier.height(10.dp))
    val full = room.members.size >= room.maxPlayers
    Text(
        if (full) "Players found! Starting…" else "Finding players… ${room.members.size}/${room.maxPlayers}",
        color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp,
    )
    Text(
        "${room.ruleset.title} · ${room.maxPlayers} players · %d:%02d".format(waited / 60, waited % 60),
        color = Palette.gold, fontSize = 13.sp, fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(16.dp))
    // Seats fill in as players join.
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val members = room.ordered
        for (i in 0 until room.maxPlayers) {
            val m = members.getOrNull(i)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
                if (m != null) {
                    val pop = remember(m.uid) { Animatable(0f) }
                    LaunchedEffect(m.uid) { pop.animateTo(1f, spring(dampingRatio = 0.4f)) }
                    Box(Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }) { AvatarImage(if (m.isBot) "🤖" else m.avatar, 56.dp) }
                    Text(m.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                } else {
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).border(2.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text("?", color = Color.White.copy(alpha = 0.5f), fontSize = 22.sp, fontWeight = FontWeight.Black) }
                    Text("…", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                }
            }
        }
    }
    Spacer(Modifier.height(18.dp))
    if (!full) {
        // Nobody waits forever: computer players take the empty seats after 30 seconds.
        val left = ((com.vishnu.ludo.online.RoomService.BOT_FILL_MS - (now - room.createdAt)) / 1000).coerceIn(0, 30)
        val alone = room.humans.size <= 1
        GlassCard {
            Text(
                if (left > 0) "🤖 " + tr("Starting in {0}s", left) else "🤖 " + tr("Adding a bot…"),
                color = Palette.gold, fontWeight = FontWeight.Black, fontSize = 15.sp, textAlign = TextAlign.Center,
            )
            Text(
                if (alone) tr("If no one joins, a bot will play with you.")
                else tr("If the table isn't full, bots will take the empty seats."),
                color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(10.dp))
    }
    Text(
        "Cancel",
        color = Color.White.copy(alpha = 0.8f),
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { online.cancelSearch() }.padding(horizontal = 18.dp, vertical = 8.dp),
    )
}
