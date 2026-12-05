package com.vishnu.ludo.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vishnu.ludo.R

/** The launcher icon drawn in-app as a rounded "squircle", so branding matches the home screen. */
@Composable
fun AppIcon(size: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier
            .size(size)
            .shadow(size * 0.18f, shape, ambientColor = Color(0xFFFF4F9A), spotColor = Color(0xFF7B2FF7))
            .clip(shape)
    ) {
        // Adaptive icon layers are 108dp with the visible area in the middle 72dp, so scale by 1.5 to crop the bleed
        // exactly like a launcher does.
        val bleed = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }
        Image(painterResource(R.drawable.ic_launcher_background), null, bleed)
        Image(painterResource(R.drawable.ic_launcher_foreground), null, bleed)
    }
}
