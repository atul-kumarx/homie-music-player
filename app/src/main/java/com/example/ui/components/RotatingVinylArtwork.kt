package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.LocalHomiePalette

@Composable
fun RotatingVinylArtwork(
    artworkUri: String?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 260.dp
) {
    val palette = LocalHomiePalette.current
    val infiniteTransition = rememberInfiniteTransition(label = "VinylRotation")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    val currentAngle = if (isPlaying) rotationAngle else 0f

    Box(
        modifier = modifier
            .size(size)
            .shadow(24.dp, CircleShape, ambientColor = Color(0x99000000), spotColor = palette.secondaryAccent)
            .clip(CircleShape)
            .background(palette.surface)
            .border(
                width = 2.dp,
                brush = Brush.sweepGradient(
                    colors = listOf(
                        palette.primaryAccent,
                        palette.secondaryAccent,
                        palette.highlightAccent,
                        palette.secondaryAccent
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .rotate(currentAngle),
            contentAlignment = Alignment.Center
        ) {
            val context = LocalContext.current
            val imageRequest = ImageRequest.Builder(context)
                .data(artworkUri ?: R.drawable.homie_default_art)
                .crossfade(true)
                .error(R.drawable.homie_default_art)
                .placeholder(R.drawable.homie_default_art)
                .build()

            AsyncImage(
                model = imageRequest,
                contentDescription = "Album Artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(this.size.width / 2, this.size.height / 2)
                val radius = this.size.width / 2

                for (r in listOf(0.4f, 0.55f, 0.7f, 0.82f, 0.92f)) {
                    drawCircle(
                        color = Color(0x33FFFFFF),
                        radius = radius * r,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x22FFFFFF),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }

            Box(
                modifier = Modifier
                    .size(size * 0.18f)
                    .clip(CircleShape)
                    .background(palette.surface)
                    .border(2.dp, Brush.linearGradient(listOf(palette.primaryAccent, palette.secondaryAccent)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(palette.primaryAccent)
                )
            }
        }
    }
}
