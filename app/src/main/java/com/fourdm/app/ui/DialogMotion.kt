package com.fourdm.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** Shared 0.9→1.0 scale and fade used by every 4DM dialog. */
@Composable
fun rememberDialogMotionModifier(durationMillis: Int = 180): Modifier {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.9f,
        animationSpec = tween(durationMillis),
        label = "dialogScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis),
        label = "dialogAlpha",
    )
    return Modifier.graphicsLayer(
        scaleX = scale,
        scaleY = scale,
        alpha = alpha,
    )
}
