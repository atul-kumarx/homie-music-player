package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.liquidGlassCard(
    shape: Shape = RoundedCornerShape(22.dp),
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    elevation: Dp = 0.dp
): Modifier {
    val palette = LocalHomiePalette.current
    val resolvedStart = backgroundColor ?: palette.cardBgStart
    val resolvedEnd = if (backgroundColor != null) {
        backgroundColor.copy(alpha = (backgroundColor.alpha * 0.65f).coerceIn(0.12f, 0.9f))
    } else {
        palette.cardBgEnd
    }
    val resolvedBorder = borderColor ?: palette.cardBorder
    val highlightSpecular = if (palette.isDark) Color(0x18FFFFFF) else Color(0x88FFFFFF)

    return this
        .then(
            if (elevation > 0.dp) {
                Modifier.shadow(elevation, shape, spotColor = Color(0x55000000))
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(resolvedStart, resolvedEnd)
            )
        )
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(
                    resolvedBorder,
                    highlightSpecular,
                    resolvedBorder.copy(alpha = 0.18f)
                )
            ),
            shape = shape
        )
}

@Composable
fun Modifier.liquidGlassFloating(
    shape: Shape = RoundedCornerShape(28.dp),
    borderColor: Color? = null
): Modifier {
    val palette = LocalHomiePalette.current
    val resolvedBorder = borderColor ?: palette.cardBorder

    return this
        .shadow(
            elevation = 16.dp,
            shape = shape,
            ambientColor = Color(0x66000000),
            spotColor = palette.primaryAccent.copy(alpha = 0.35f)
        )
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    palette.floatingBgTop,
                    palette.floatingBgBottom
                )
            )
        )
        .border(
            width = 1.2.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    palette.primaryAccent.copy(alpha = 0.5f),
                    resolvedBorder,
                    palette.secondaryAccent.copy(alpha = 0.4f)
                )
            ),
            shape = shape
        )
}
