package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.Song
import com.example.ui.theme.LocalHomiePalette
import com.example.ui.theme.liquidGlassCard

val SongFavoriteRed = Color(0xFFFF1744)

@Composable
fun SongListView(
    songs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    bottomContentPadding: Dp = 12.dp,
    emptyMessage: String = "No songs found in your library.\nTap 'Scan' or 'Pick File' above to detect songs!",
    headerContent: (@Composable () -> Unit)? = null,
    onSongClick: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onSetCallerTune: (Song) -> Unit,
    onShareSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onRenameSong: (Song) -> Unit,
    onHideSong: (Song) -> Unit,
    onDeleteSong: (Song) -> Unit
) {
    if (songs.isEmpty() && headerContent == null) {
        EmptyStateNotice(emptyMessage)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomContentPadding, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (headerContent != null) {
            item(key = "song_list_header") {
                headerContent()
            }
        }

        if (songs.isEmpty()) {
            item(key = "empty_library_notice") {
                EmptyStateNotice(emptyMessage)
            }
        } else {
            items(songs, key = { it.id }) { song ->
                SongItemCard(
                    song = song,
                    isCurrent = song.id == currentSong?.id,
                    isPlaying = isPlaying,
                    onSongClick = { onSongClick(song) },
                    onToggleFavorite = { onToggleFavorite(song) },
                    onSetCallerTune = { onSetCallerTune(song) },
                    onShareSong = { onShareSong(song) },
                    onAddToPlaylist = { onAddToPlaylist(song) },
                    onAddToQueue = { onAddToQueue(song) },
                    onRenameSong = { onRenameSong(song) },
                    onHideSong = { onHideSong(song) },
                    onDeleteSong = { onDeleteSong(song) }
                )
            }
        }
    }
}

@Composable
fun SongItemCard(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onSongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetCallerTune: () -> Unit,
    onShareSong: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onAddToQueue: () -> Unit,
    onRenameSong: () -> Unit,
    onHideSong: () -> Unit,
    onDeleteSong: () -> Unit
) {
    val palette = LocalHomiePalette.current
    val context = LocalContext.current
    var showItemMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .liquidGlassCard(
                shape = RoundedCornerShape(16.dp),
                borderColor = if (isCurrent) palette.primaryAccent.copy(alpha = 0.6f) else palette.cardBorder
            )
            .clickable(onClick = onSongClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("song_item_${song.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(song.albumArtUri ?: R.drawable.homie_default_art)
                .crossfade(true)
                .error(R.drawable.homie_default_art)
                .placeholder(R.drawable.homie_default_art)
                .build(),
            contentDescription = "Song artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (isCurrent) palette.primaryAccent else palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${song.artist} • ${song.durationFormatted}",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                song.formatLabel?.let { format ->
                    Text(
                        text = format,
                        color = palette.primaryAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.primaryAccent.copy(alpha = 0.16f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }

        if (isCurrent && isPlaying) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = "Playing",
                tint = palette.primaryAccent,
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier
                .size(36.dp)
                .testTag("song_favorite_button_${song.id}")
        ) {
            Icon(
                imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (song.isFavorite) SongFavoriteRed else palette.textTertiary,
                modifier = Modifier.size(20.dp)
            )
        }

        Box {
            IconButton(
                onClick = { showItemMenu = true },
                modifier = Modifier
                    .size(36.dp)
                    .testTag("song_more_button_${song.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More options",
                    tint = palette.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }

            DropdownMenu(
                expanded = showItemMenu,
                onDismissRequest = { showItemMenu = false },
                modifier = Modifier.background(palette.menuBackground)
            ) {
                DropdownMenuItem(
                    text = { Text("Set as Caller Tune", color = palette.textPrimary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showItemMenu = false
                        onSetCallerTune()
                    },
                    modifier = Modifier.testTag("caller_tune_menu_item_${song.id}")
                )
                DropdownMenuItem(
                    text = { Text("Share Song", color = palette.textPrimary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showItemMenu = false
                        onShareSong()
                    },
                    modifier = Modifier.testTag("share_song_menu_item_${song.id}")
                )
                DropdownMenuItem(
                    text = { Text("Add to Queue", color = palette.textPrimary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.QueueMusic,
                            contentDescription = null,
                            tint = palette.secondaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        onAddToQueue()
                        showItemMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Playlist", color = palette.textPrimary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.PlaylistAdd,
                            contentDescription = null,
                            tint = palette.secondaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        onAddToPlaylist()
                        showItemMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Rename Song", color = palette.textPrimary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showItemMenu = false
                        onRenameSong()
                    },
                    modifier = Modifier.testTag("rename_song_menu_item_${song.id}")
                )
                DropdownMenuItem(
                    text = { Text("Hide from HOMIE", color = palette.secondaryAccent) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = palette.secondaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        onHideSong()
                        showItemMenu = false
                    },
                    modifier = Modifier.testTag("hide_song_menu_item_${song.id}")
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = SongFavoriteRed) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = SongFavoriteRed,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showItemMenu = false
                        onDeleteSong()
                    },
                    modifier = Modifier.testTag("delete_song_menu_item_${song.id}")
                )
            }
        }
    }
}

@Composable
fun EmptyStateNotice(message: String) {
    val palette = LocalHomiePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = palette.textSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(24.dp)
        )
    }
}
