package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.db.SongStatsEntity
import com.example.model.Song
import com.example.ui.components.EmptyStateNotice
import com.example.ui.theme.LocalHomiePalette
import com.example.ui.theme.liquidGlassCard

@Composable
fun StatusScreen(
    songStats: List<SongStatsEntity>,
    allSongs: List<Song>,
    favoriteCount: Int,
    totalAppTimeMs: Long,
    totalMusicListenMs: Long,
    appSessionCount: Int,
    bottomClearance: Dp,
    onPlaySongFromStats: (Song) -> Unit,
    onResetStats: () -> Unit
) {
    val palette = LocalHomiePalette.current
    val context = LocalContext.current
    var showResetConfirm by remember { mutableStateOf(false) }

    val totalPlays = remember(songStats) { songStats.sumOf { it.playCount } }
    val topSong = songStats.firstOrNull()
    val songLookup = remember(allSongs) { allSongs.associateBy { it.id } }

    val topArtists = remember(songStats) {
        songStats.groupBy { it.artist }
            .map { (artist, entries) ->
                Triple(
                    artist,
                    entries.sumOf { it.playCount },
                    entries.sumOf { it.totalListenMs }
                )
            }
            .sortedByDescending { it.second }
            .take(4)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HOMIE Status",
                        color = palette.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Offline play counts & listening duration",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }

                IconButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .liquidGlassCard(shape = CircleShape)
                        .testTag("status_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Reset Status Counters",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2x2 Summary Analytics Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusMetricCard(
                        icon = Icons.Default.AccessTime,
                        label = "App Active Time",
                        value = formatUsageDuration(totalAppTimeMs),
                        subtitle = "$appSessionCount app opens",
                        accent = palette.primaryAccent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_app_time_card")
                    )
                    StatusMetricCard(
                        icon = Icons.Default.Headphones,
                        label = "Music Listened",
                        value = formatUsageDuration(totalMusicListenMs),
                        subtitle = "Foreground & standby",
                        accent = palette.secondaryAccent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_listen_time_card")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusMetricCard(
                        icon = Icons.Default.Repeat,
                        label = "Total Plays",
                        value = "$totalPlays",
                        subtitle = "${songStats.size} unique songs",
                        accent = palette.highlightAccent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_total_plays_card")
                    )
                    StatusMetricCard(
                        icon = Icons.Default.LibraryMusic,
                        label = "Offline Library",
                        value = "${allSongs.size}",
                        subtitle = "$favoriteCount favorites",
                        accent = palette.primaryAccent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_library_card")
                    )
                }
            }
        }

        // Most Played Spotlight Card
        if (topSong != null) {
            item {
                val matchingSong = songLookup[topSong.songId]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .liquidGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            borderColor = palette.primaryAccent.copy(alpha = 0.55f)
                        )
                        .clickable(enabled = matchingSong != null) {
                            matchingSong?.let(onPlaySongFromStats)
                        }
                        .padding(14.dp)
                        .testTag("status_most_played_card"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "MOST PLAYED SONG",
                            color = palette.primaryAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(topSong.albumArtUri ?: R.drawable.homie_default_art)
                                .crossfade(true)
                                .error(R.drawable.homie_default_art)
                                .placeholder(R.drawable.homie_default_art)
                                .build(),
                            contentDescription = "Most played artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = topSong.title,
                                color = palette.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topSong.artist,
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Played ${topSong.playCount} times • ${formatUsageDuration(topSong.totalListenMs)} listened",
                                color = palette.secondaryAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (matchingSong != null) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.buttonGlowGradient)
                                    .clickable { onPlaySongFromStats(matchingSong) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play most played",
                                    tint = palette.onAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Artists Breakdown
        if (topArtists.isNotEmpty()) {
            item {
                Text(
                    text = "TOP ARTISTS",
                    color = palette.primaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassCard(shape = RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    topArtists.forEach { (artist, plays, listenMs) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = palette.secondaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = artist,
                                color = palette.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$plays plays • ${formatUsageDuration(listenMs)}",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Ranked Song Play Counts List
        item {
            Text(
                text = "SONG PLAY COUNTS",
                color = palette.primaryAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (songStats.isEmpty()) {
            item {
                EmptyStateNotice("Play any song to start tracking how many times it played and how long you listened!")
            }
        } else {
            itemsIndexed(songStats, key = { _, stat -> stat.songId }) { index, stat ->
                val matchingSong = songLookup[stat.songId]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                        .clickable(enabled = matchingSong != null) {
                            matchingSong?.let(onPlaySongFromStats)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("status_song_row_${stat.songId}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == 0) palette.primaryAccent.copy(alpha = 0.22f)
                                else palette.subtleTrackColor
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "#${index + 1}",
                            color = if (index == 0) palette.primaryAccent else palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(stat.albumArtUri ?: R.drawable.homie_default_art)
                            .crossfade(true)
                            .error(R.drawable.homie_default_art)
                            .placeholder(R.drawable.homie_default_art)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stat.title,
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${stat.artist} • ${formatUsageDuration(stat.totalListenMs)}",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "${stat.playCount}x",
                        color = palette.primaryAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.primaryAccent.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text("Reset Listening Status?", color = palette.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Clear song play counts, listening duration, and app timer counters?",
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetStats()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                ) {
                    Text("Reset", color = palette.onAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatusMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalHomiePalette.current
    Column(
        modifier = modifier
            .liquidGlassCard(
                shape = RoundedCornerShape(18.dp),
                borderColor = accent.copy(alpha = 0.35f)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            color = palette.textPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = palette.textTertiary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun formatUsageDuration(durationMs: Long): String {
    val safeSec = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = safeSec / 3600L
    val mins = (safeSec % 3600L) / 60L
    val secs = safeSec % 60L
    return when {
        hours > 0L -> "${hours}h ${mins}m"
        mins > 0L -> "${mins}m ${secs}s"
        else -> "${secs}s"
    }
}
