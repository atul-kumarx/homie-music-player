package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HomieAppTheme
import com.example.ui.theme.LocalHomiePalette
import com.example.ui.theme.liquidGlassCard

@Composable
fun SettingsDialog(
    selectedTheme: HomieAppTheme = HomieAppTheme.MIDNIGHT_PURPLE,
    onSelectTheme: (HomieAppTheme) -> Unit = {},
    sleepTimerRemainingSec: Int?,
    hiddenSongsCount: Int = 0,
    isSharingApk: Boolean = false,
    onShareApk: () -> Unit = {},
    onOpenHiddenSongs: () -> Unit = {},
    onOpenSleepTimer: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onImportAudio: () -> Unit = {},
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
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = palette.primaryAccent,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "HOMIE Settings",
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Section 1: Appearance & Theme
                Text(
                    text = "APPEARANCE & THEMES",
                    color = palette.primaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = palette.secondaryAccent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selectedTheme.displayName, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(selectedTheme.subtitle, color = palette.textSecondary, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                    }

                    ThemeSwatchStrip(
                        selectedTheme = selectedTheme,
                        onSelectTheme = onSelectTheme
                    )
                }

                // Section 2: Audio & Playback
                Text(
                    text = "AUDIO & LIBRARY",
                    color = palette.primaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassCard(shape = RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Audiotrack, contentDescription = null, tint = palette.primaryAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Audio Engine", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Media3 ExoPlayer • ID3 Tag & Lossless Focus", color = palette.textSecondary, fontSize = 12.sp)
                    }
                }

                // Sleep Timer Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(14.dp))
                        .clickable { onOpenSleepTimer() }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = palette.secondaryAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sleep Timer", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (sleepTimerRemainingSec != null) "Active: ${sleepTimerRemainingSec / 60}m remaining" else "Off",
                            color = if (sleepTimerRemainingSec != null) palette.secondaryAccent else palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Text("Configure", color = palette.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Library Rescan Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(14.dp))
                        .clickable { onRefreshLibrary() }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.primaryAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rescan Music Library", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Detect original names & new songs", color = palette.textSecondary, fontSize = 12.sp)
                    }
                    Text("Scan", color = palette.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Import Audio File Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(14.dp))
                        .clickable { onImportAudio() }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = palette.secondaryAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Import Audio File", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Pick MP3, FLAC, WAV or M4A manually", color = palette.textSecondary, fontSize = 12.sp)
                    }
                    Text("Pick", color = palette.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Hidden Songs Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(14.dp))
                        .clickable { onOpenHiddenSongs() }
                        .padding(12.dp)
                        .testTag("settings_hidden_songs_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = palette.secondaryAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hidden Songs", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (hiddenSongsCount > 0) "$hiddenSongsCount songs hidden from HOMIE" else "No hidden songs",
                            color = if (hiddenSongsCount > 0) palette.secondaryAccent else palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Text("Manage", color = palette.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Section 3: Notification & Background
                Text(
                    text = "NOTIFICATION & BACKGROUND",
                    color = palette.primaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassCard(shape = RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = palette.highlightAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Background MediaService", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Persistent lock-screen playback & controls", color = palette.textSecondary, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                }

                // Section 3.5: Share App Directly (APK)
                Text(
                    text = "SHARE APP",
                    color = palette.primaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(14.dp), borderColor = palette.primaryAccent.copy(alpha = 0.55f))
                        .clickable(enabled = !isSharingApk) { onShareApk() }
                        .padding(12.dp)
                        .testTag("settings_share_apk_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = palette.primaryAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Share HOMIE App (APK)", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Send direct .apk file via WhatsApp, Quick Share, etc.", color = palette.textSecondary, fontSize = 12.sp)
                    }
                    if (isSharingApk) {
                        CircularProgressIndicator(
                            color = palette.primaryAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text("Share", color = palette.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Section 4: About HOMIE & Developer
                Text(
                    text = "ABOUT HOMIE",
                    color = palette.primaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp), borderColor = palette.secondaryAccent.copy(alpha = 0.4f))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "HOMIE – Your Music, Your Space.",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "A production-grade Android music player built with Jetpack Compose, Media3 ExoPlayer, and iPhone-inspired Liquid Glass aesthetics.",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Made with care by Atul Kumar",
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "atulxcyber@gmail.com",
                            color = palette.secondaryAccent,
                            fontSize = 13.sp
                        )
                    }

                    Text(
                        text = "Version 1.0.0 • Production Build",
                        color = palette.textTertiary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("settings_done_button")
            ) {
                Text("Done", color = palette.primaryAccent, fontWeight = FontWeight.Bold)
            }
        }
    )
}
