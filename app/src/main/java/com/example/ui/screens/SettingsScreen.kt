package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Song
import com.example.model.SongSource
import com.example.ui.components.ThemeSwatchStrip
import com.example.ui.theme.HomieAppTheme
import com.example.ui.theme.LocalHomiePalette
import com.example.ui.theme.liquidGlassCard
import com.example.util.ManualDownloadResult
import com.example.util.UserManualPdfHelper
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    selectedTheme: HomieAppTheme,
    onSelectTheme: (HomieAppTheme) -> Unit,
    currentSong: Song?,
    librarySongCount: Int,
    sleepTimerRemainingSec: Int?,
    playbackSpeed: Float,
    hiddenSongsCount: Int,
    isSharingApk: Boolean,
    bottomClearance: Dp,
    onSetPlaybackSpeed: (Float) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onImportAudio: () -> Unit,
    onOpenHiddenSongs: () -> Unit,
    onShareApk: () -> Unit
) {
    val palette = LocalHomiePalette.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var isGeneratingPdf by remember { mutableStateOf(false) }
    var lastDownloadedManual by remember { mutableStateOf<ManualDownloadResult?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("settings_full_page"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "Settings",
                    color = palette.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Full-page offline control center • HOMIE",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Section 1: Appearance & Themes
        item {
            SettingsSectionLabel("APPEARANCE & LIQUID GLASS THEMES")
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(shape = RoundedCornerShape(18.dp))
                    .padding(14.dp),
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
        }

        // Section 2: Audio & Playback
        item {
            SettingsSectionLabel("AUDIO & PLAYBACK")
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Audiotrack, contentDescription = null, tint = palette.primaryAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Audio Engine", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Media3 ExoPlayer • ID3 Tag & Lossless Focus", color = palette.textSecondary, fontSize = 12.sp)
                    }
                }

                // Playback Speed Selector
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Speed, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(18.dp))
                        Text("Playback Speed (${playbackSpeed}x)", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            val isSelected = playbackSpeed == speed
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) palette.accentGradient
                                        else Brush.linearGradient(listOf(palette.subtleTrackColor, palette.subtleTrackColor))
                                    )
                                    .clickable { onSetPlaybackSpeed(speed) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${speed}x",
                                    color = if (isSelected) palette.onAccent else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Sleep Timer Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                        .clickable { onOpenSleepTimer() }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = palette.secondaryAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sleep Timer", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (sleepTimerRemainingSec != null) "Active: ${sleepTimerRemainingSec / 60}m ${sleepTimerRemainingSec % 60}s left" else "Off",
                            color = if (sleepTimerRemainingSec != null) palette.secondaryAccent else palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Text("Configure", color = palette.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Background MediaService Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = palette.highlightAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Background MediaService", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Persistent lock-screen & headphone controls", color = palette.textSecondary, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Section 3: Library & Hidden Songs (ONLY visible here in Settings!)
        item {
            SettingsSectionLabel("LIBRARY & HIDDEN SONGS")
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                        .clickable { onRefreshLibrary() }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.primaryAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rescan Music Library", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Detect original titles & new songs offline", color = palette.textSecondary, fontSize = 12.sp)
                    }
                    Text("Scan", color = palette.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                        .clickable { onImportAudio() }
                        .padding(14.dp),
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                        .clickable { onOpenHiddenSongs() }
                        .padding(14.dp)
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
            }
        }

        // Section 4: About Song
        item {
            SettingsSectionLabel("ABOUT SONG")
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        borderColor = palette.primaryAccent.copy(alpha = 0.4f)
                    )
                    .padding(14.dp)
                    .testTag("settings_about_song_card"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (currentSong != null) "Current Track Info" else "Offline Audio Details",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (currentSong != null) {
                    AboutSongRow("Title", currentSong.title)
                    AboutSongRow("Artist", currentSong.artist)
                    AboutSongRow("Album", currentSong.album)
                    AboutSongRow("Format", currentSong.formatLabel ?: "Audio")
                    AboutSongRow("Duration", currentSong.durationFormatted)
                    AboutSongRow("File Size", formatFileSize(currentSong.sizeBytes))
                    AboutSongRow(
                        "Source",
                        when (currentSong.source) {
                            SongSource.LOCAL_DEVICE -> "Device Storage (${currentSong.folderName ?: "Music"})"
                            SongSource.STORAGE_PICKER -> "Imported via Picker"
                            SongSource.HOMIE_PRESET -> "HOMIE Built-in Studio Track"
                        }
                    )
                } else {
                    Text(
                        text = "Play any song to inspect its live ID3 title, artist, album, format, bitrate source, and file size. HOMIE currently has $librarySongCount offline tracks indexed and supports MP3, WAV, FLAC, AAC, M4A, and OGG.",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Section 5: User Manual — Offline PDF Download
        item {
            SettingsSectionLabel("USER MANUAL (OFFLINE PDF)")
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        borderColor = palette.secondaryAccent.copy(alpha = 0.45f)
                    )
                    .padding(14.dp)
                    .testTag("settings_user_manual_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = palette.secondaryAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HOMIE User Manual (PDF)",
                            color = palette.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Complete offline guide — features, gestures, caller tune & tips",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.buttonGlowGradient)
                            .clickable(enabled = !isGeneratingPdf) {
                                isGeneratingPdf = true
                                coroutineScope.launch {
                                    val result = UserManualPdfHelper.downloadUserManualPdf(context)
                                    isGeneratingPdf = false
                                    result.onSuccess { manual ->
                                        lastDownloadedManual = manual
                                        val msg = if (manual.savedToDownloads) {
                                            "User Manual PDF saved to Downloads!"
                                        } else {
                                            "User Manual PDF ready!"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            err.localizedMessage ?: "Failed to generate PDF",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("settings_download_manual_pdf_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isGeneratingPdf) {
                            CircularProgressIndicator(
                                color = palette.onAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Download PDF",
                                tint = palette.onAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (isGeneratingPdf) "Creating..." else "Download PDF",
                            color = palette.onAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    lastDownloadedManual?.let { manual ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, palette.primaryAccent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .clickable { UserManualPdfHelper.openPdf(context, manual) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("settings_open_manual_pdf_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "Open PDF",
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Open",
                                color = palette.primaryAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Section 6: Share HOMIE APK
        item {
            SettingsSectionLabel("SHARE APP (OFFLINE APK)")
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .liquidGlassCard(shape = RoundedCornerShape(16.dp), borderColor = palette.primaryAccent.copy(alpha = 0.5f))
                    .clickable(enabled = !isSharingApk) { onShareApk() }
                    .padding(14.dp)
                    .testTag("settings_share_apk_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = palette.primaryAccent)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Share HOMIE App (APK)", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Send direct .apk file offline via Quick Share or WhatsApp", color = palette.textSecondary, fontSize = 12.sp)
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
        }

        // Section 7: About HOMIE & Clickable Developer Links (GitHub + Gmail)
        item {
            SettingsSectionLabel("DEVELOPER & LINKS")
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(shape = RoundedCornerShape(18.dp), borderColor = palette.secondaryAccent.copy(alpha = 0.4f))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "HOMIE – Your Music, Your Space.",
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "A 100% offline Android music player crafted with Jetpack Compose, Media3 ExoPlayer, and iPhone-inspired Liquid Glass design.",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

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

                // Clickable GitHub Link
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.primaryAccent.copy(alpha = 0.12f))
                        .border(1.dp, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .clickable {
                            openExternalUrl(context, UserManualPdfHelper.GITHUB_URL)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("settings_github_link"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Code, contentDescription = "GitHub", tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("GitHub Profile", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = UserManualPdfHelper.GITHUB_URL,
                            color = palette.primaryAccent,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open GitHub",
                        tint = palette.primaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Clickable Gmail Link
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.secondaryAccent.copy(alpha = 0.12f))
                        .border(1.dp, palette.secondaryAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .clickable {
                            openEmailClient(context, UserManualPdfHelper.CONTACT_EMAIL)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("settings_gmail_link"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Email, contentDescription = "Gmail", tint = palette.secondaryAccent, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gmail / Contact", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = UserManualPdfHelper.CONTACT_EMAIL,
                            color = palette.secondaryAccent,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open Gmail",
                        tint = palette.secondaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = "Version 1.0.0 • Offline Edition",
                    color = palette.textTertiary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(title: String) {
    val palette = LocalHomiePalette.current
    Text(
        text = title,
        color = palette.primaryAccent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp
    )
}

@Composable
private fun AboutSongRow(label: String, value: String) {
    val palette = LocalHomiePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Built-in / Unknown"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) "%.2f MB".format(mb) else "%.0f KB".format(kb)
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "Could not open link: $url", Toast.LENGTH_SHORT).show()
    }
}

private fun openEmailClient(context: Context, email: String) {
    val launched = runCatching {
        val mailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")).apply {
            putExtra(Intent.EXTRA_SUBJECT, "HOMIE Music Player")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(mailIntent)
        true
    }.getOrDefault(false)

    if (!launched) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("HOMIE Support Email", email))
        }
        Toast.makeText(context, "Email copied: $email", Toast.LENGTH_SHORT).show()
    }
}
