package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalHomiePalette
import com.example.ui.theme.liquidGlassFloating

enum class HomieNavTab(
    val contentDescription: String,
    val icon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home),
    SEARCH("Search", Icons.Rounded.Search),
    STATUS("Status", Icons.Rounded.BarChart),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

@Composable
fun HomieFloatingBottomDock(
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHomiePalette.current
    val tabs = HomieNavTab.entries
    var accumulatedDragX by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(62.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(50),
                    spotColor = palette.primaryAccent.copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(50))
                .liquidGlassFloating(shape = RoundedCornerShape(50))
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.24f else 0.7f),
                            palette.primaryAccent.copy(alpha = 0.35f),
                            palette.secondaryAccent.copy(alpha = 0.25f)
                        )
                    ),
                    shape = RoundedCornerShape(50)
                )
                .pointerInput(selectedIndex) {
                    val itemWidthPx = size.width.toFloat() / tabs.size
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            accumulatedDragX = startOffset.x
                            val tappedIdx = (startOffset.x / itemWidthPx).toInt().coerceIn(0, tabs.lastIndex)
                            if (tappedIdx != selectedIndex) {
                                onSelectTab(tappedIdx)
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            accumulatedDragX = (accumulatedDragX + dragAmount).coerceIn(0f, size.width.toFloat() - 1f)
                            val targetIdx = (accumulatedDragX / itemWidthPx).toInt().coerceIn(0, tabs.lastIndex)
                            if (targetIdx != selectedIndex) {
                                onSelectTab(targetIdx)
                            }
                        }
                    )
                }
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .testTag("homie_floating_bottom_dock")
        ) {
            val slotWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "DockIndicatorOffset"
            )

            // Sliding glowing iPhone-like pill bubble behind the active icon
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp)
                    .clip(CircleShape)
                    .background(palette.accentGradient)
                    .border(
                        1.dp,
                        Color.White.copy(alpha = 0.32f),
                        CircleShape
                    )
            )

            // Icons-only row (no text labels)
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = index == selectedIndex
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) palette.onAccent else palette.textSecondary,
                        label = "DockIconTint_$index"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 0.96f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "DockIconScale_$index"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 28.dp),
                                onClick = { onSelectTab(index) }
                            )
                            .testTag("bottom_dock_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.contentDescription,
                            tint = iconTint,
                            modifier = Modifier
                                .size(25.dp)
                                .scale(iconScale)
                        )
                    }
                }
            }
        }
    }
}
