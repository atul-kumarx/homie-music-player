package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalHomiePalette

@Composable
fun EqualizerVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 18,
    barWidth: Dp = 4.dp,
    barSpacing: Dp = 3.dp,
    maxHeight: Dp = 36.dp
) {
    val palette = LocalHomiePalette.current
    val transition = rememberInfiniteTransition(label = "EqualizerTransition")

    val anim1 by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq1"
    )

    val anim2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(580, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq2"
    )

    val anim3 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(340, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq3"
    )

    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(barSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val barGradients = listOf(
            Brush.verticalGradient(listOf(palette.secondaryAccent, palette.primaryAccent)),
            Brush.verticalGradient(listOf(palette.primaryAccent, palette.highlightAccent)),
            Brush.verticalGradient(listOf(palette.highlightAccent, palette.secondaryAccent))
        )

        for (i in 0 until barCount) {
            val scaleFactor = when (i % 3) {
                0 -> anim1
                1 -> anim2
                else -> anim3
            }

            val heightFraction = if (isPlaying) {
                val waveOffset = kotlin.math.sin((i.toDouble() / barCount) * Math.PI).toFloat()
                (scaleFactor * 0.7f + waveOffset * 0.3f).coerceIn(0.18f, 1.0f)
            } else {
                0.15f
            }

            Box(
                modifier = Modifier
                    .width(barWidth)
                    .fillMaxHeight(heightFraction)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barGradients[i % barGradients.size])
            )
        }
    }
}
