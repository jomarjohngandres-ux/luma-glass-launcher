package com.luma.glass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Liquid-glass surface: tonal gradient fill, fine edge highlight, no full-screen blur
 * (cheap enough for 60/120 Hz). Opacity setting scales the fill for legibility.
 */
fun Modifier.glass(opacity: Float, cornerDp: Int, accent: Color = Color.White): Modifier {
    val shape = RoundedCornerShape(cornerDp.dp)
    val a = opacity.coerceIn(0.2f, 1f)
    return this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f * a), accent.copy(alpha = 0.05f * a), Color.Black.copy(alpha = 0.35f * a))))
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.04f))), shape)
}
