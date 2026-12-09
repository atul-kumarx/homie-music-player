package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HomieAppTheme
import com.example.ui.theme.LocalHomiePalette
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.toPalette

@Composable
fun ThemePickerDialog(
    selectedTheme: HomieAppTheme,
    onSelectTheme: (HomieAppTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHomiePalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = palette.primaryAccent,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "HOMIE Themes",
                        color = palette.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Choose your Liquid Glass vibe",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(HomieAppTheme.entries) { themeOption ->
                    val themePalette = themeOption.toPalette()
                    val isSelected = themeOption == selectedTheme

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .liquidGlassCard(
                                shape = RoundedCornerShape(16.dp),
                                borderColor = if (isSelected) palette.primaryAccent else palette.cardBorder,
                                borderWidth = if (isSelected) 1.5.dp else 1.dp
                            )
                            .clickable { onSelectTheme(themeOption) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("theme_option_${themeOption.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Color orb swatch preview
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            themePalette.backgroundMid,
                                            themePalette.primaryAccent,
                                            themePalette.secondaryAccent
                                        )
                                    )
                                )
                                .border(1.5.dp, themePalette.primaryAccent, CircleShape)
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = themeOption.displayName,
                                color = palette.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = themeOption.subtitle,
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Selected theme",
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("theme_picker_done_button")
            ) {
                Text("Done", color = palette.primaryAccent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun ThemeSwatchStrip(
    selectedTheme: HomieAppTheme,
    onSelectTheme: (HomieAppTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHomiePalette.current

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(HomieAppTheme.entries) { themeOption ->
            val preview = themeOption.toPalette()
            val isSelected = themeOption == selectedTheme

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .liquidGlassCard(
                        shape = RoundedCornerShape(14.dp),
                        borderColor = if (isSelected) palette.primaryAccent else palette.cardBorder,
                        borderWidth = if (isSelected) 1.5.dp else 1.dp
                    )
                    .clickable { onSelectTheme(themeOption) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("settings_theme_chip_${themeOption.id}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(preview.primaryAccent, preview.secondaryAccent)
                            )
                        )
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) palette.textPrimary else preview.cardBorder,
                            shape = CircleShape
                        )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = themeOption.displayName.substringBefore(' '),
                    color = if (isSelected) palette.primaryAccent else palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}
