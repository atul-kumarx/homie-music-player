package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.LibraryScanSummary
import com.example.ui.theme.LocalHomiePalette
import com.example.ui.theme.liquidGlassCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SongsDetectorCard(
    hasStoragePermission: Boolean,
    isScanning: Boolean,
    autoDetectEnabled: Boolean,
    scanSummary: LibraryScanSummary?,
    visibleSongCount: Int,
    onScanNow: () -> Unit,
    onToggleAutoDetect: () -> Unit,
    onGrantPermission: () -> Unit,
    onImportAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHomiePalette.current

    val pulseTransition = rememberInfiniteTransition(label = "DetectorPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .liquidGlassCard(
                shape = RoundedCornerShape(20.dp),
                borderColor = if (isScanning || (hasStoragePermission && autoDetectEnabled)) {
                    palette.primaryAccent.copy(alpha = 0.5f)
                } else {
                    palette.cardBorder
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("dashboard_songs_detector_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Animated Detector Orb
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .scale(if (isScanning || (hasStoragePermission && autoDetectEnabled)) pulseScale else 1f)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.primaryAccent.copy(alpha = 0.35f),
                                palette.secondaryAccent.copy(alpha = 0.14f)
                            )
                        )
                    )
                    .border(1.dp, palette.primaryAccent.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isScanning) Icons.Default.GraphicEq else Icons.Default.Radar,
                    contentDescription = "Songs Auto-Detector",
                    tint = palette.primaryAccent,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Songs Auto-Detector",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val statusText = when {
                        isScanning -> "Scanning"
                        !hasStoragePermission -> "Locked"
                        autoDetectEnabled -> "Live"
                        else -> "Manual"
                    }
                    Text(
                        text = statusText,
                        color = if (hasStoragePermission && (autoDetectEnabled || isScanning)) {
                            palette.primaryAccent
                        } else {
                            palette.secondaryAccent
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.primaryAccent.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                val detailText = when {
                    !hasStoragePermission -> "Grant audio permission to auto-detect device songs & real titles"
                    isScanning -> "Reading embedded ID3 tags & scanning device folders..."
                    scanSummary != null -> {
                        val lastTime = formatScanTime(scanSummary.lastScannedAtMs)
                        "${scanSummary.localDeviceCount} device • $visibleSongCount ready • $lastTime"
                    }
                    else -> "Watching storage for new MP3, FLAC, M4A & WAV files"
                }

                Text(
                    text = detailText,
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Primary Action CTA
            if (!hasStoragePermission) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.buttonGlowGradient)
                        .clickable(onClick = onGrantPermission)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("grant_permission_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Enable",
                        color = palette.onAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.buttonGlowGradient)
                        .clickable(enabled = !isScanning, onClick = onScanNow)
                        .padding(horizontal = 11.dp, vertical = 8.dp)
                        .testTag("dashboard_scan_now_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            color = palette.onAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Scanning",
                            color = palette.onAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = null,
                            tint = palette.onAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Scan",
                            color = palette.onAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Bottom controls row: Auto-Watch toggle + Quick Import
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (autoDetectEnabled) palette.primaryAccent.copy(alpha = 0.14f)
                        else palette.subtleTrackColor
                    )
                    .clickable(onClick = onToggleAutoDetect)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("dashboard_auto_detect_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = if (autoDetectEnabled) palette.primaryAccent else palette.textTertiary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (autoDetectEnabled) "Auto-Detect: ON" else "Auto-Detect: OFF",
                    color = if (autoDetectEnabled) palette.primaryAccent else palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.secondaryAccent.copy(alpha = 0.14f))
                    .clickable(onClick = onImportAudio)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("dashboard_import_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = palette.secondaryAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Pick File",
                    color = palette.secondaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        AnimatedVisibility(visible = isScanning) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .testTag("library_scanning_banner"),
                color = palette.primaryAccent,
                trackColor = palette.subtleTrackColor
            )
        }
    }
}

private fun formatScanTime(timestampMs: Long): String {
    val diffMs = System.currentTimeMillis() - timestampMs
    return when {
        diffMs < 60_000L -> "just now"
        diffMs < 3_600_000L -> "${diffMs / 60_000L}m ago"
        else -> SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestampMs))
    }
}
