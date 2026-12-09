package com.example.ui.screens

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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Song
import com.example.ui.components.SongListView
import com.example.ui.theme.LocalHomiePalette

private enum class SearchFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    MP3("MP3"),
    FLAC("FLAC"),
    WAV("WAV"),
    M4A("M4A")
}

@Composable
fun SearchScreen(
    allSongs: List<Song>,
    searchQuery: String,
    currentSong: Song?,
    isPlaying: Boolean,
    bottomClearance: Dp,
    onSearchQueryChange: (String) -> Unit,
    onSongClick: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onSetCallerTune: (Song) -> Unit,
    onShareSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onRenameSong: (Song) -> Unit,
    onHideSong: (Song) -> Unit,
    onDeleteSong: (Song) -> Unit
) {
    val palette = LocalHomiePalette.current
    var activeFilter by remember { mutableStateOf(SearchFilter.ALL) }

    val matchingSongs = remember(allSongs, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        allSongs.filter { song ->
            val matchesQuery = q.isBlank() ||
                song.title.lowercase().contains(q) ||
                song.artist.lowercase().contains(q) ||
                song.album.lowercase().contains(q) ||
                (song.formatLabel?.lowercase()?.contains(q) == true)

            val matchesFilter = when (activeFilter) {
                SearchFilter.ALL -> true
                SearchFilter.FAVORITES -> song.isFavorite
                SearchFilter.MP3 -> song.formatLabel.equals("MP3", ignoreCase = true)
                SearchFilter.FLAC -> song.formatLabel.equals("FLAC", ignoreCase = true)
                SearchFilter.WAV -> song.formatLabel.equals("WAV", ignoreCase = true)
                SearchFilter.M4A -> song.formatLabel.equals("M4A", ignoreCase = true)
            }
            matchesQuery && matchesFilter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Search Library",
                    color = palette.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${matchingSongs.size} offline tracks ready",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Liquid Glass Search Box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    "Search song title, artist, album or format...",
                    color = palette.textSecondary,
                    fontSize = 14.sp
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = palette.primaryAccent
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.clip(CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = palette.textSecondary
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                focusedBorderColor = palette.primaryAccent,
                unfocusedBorderColor = palette.cardBorder,
                focusedContainerColor = palette.cardBgStart,
                unfocusedContainerColor = palette.cardBgEnd
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("search_screen_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilter.entries) { filter ->
                val selected = activeFilter == filter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) palette.accentGradient
                            else Brush.linearGradient(listOf(palette.cardBgStart, palette.cardBgEnd))
                        )
                        .border(
                            1.dp,
                            if (selected) Color.Transparent else palette.cardBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { activeFilter = filter }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("search_filter_${filter.name.lowercase()}")
                ) {
                    Text(
                        text = filter.label,
                        color = if (selected) palette.onAccent else palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f)) {
            SongListView(
                songs = matchingSongs,
                currentSong = currentSong,
                isPlaying = isPlaying,
                bottomContentPadding = bottomClearance,
                emptyMessage = if (searchQuery.isBlank()) {
                    "No tracks match the '${activeFilter.label}' filter."
                } else {
                    "No songs found matching \"$searchQuery\"."
                },
                onSongClick = { song -> onSongClick(song, matchingSongs) },
                onToggleFavorite = onToggleFavorite,
                onSetCallerTune = onSetCallerTune,
                onShareSong = onShareSong,
                onAddToPlaylist = onAddToPlaylist,
                onAddToQueue = onAddToQueue,
                onRenameSong = onRenameSong,
                onHideSong = onHideSong,
                onDeleteSong = onDeleteSong
            )
        }
    }
}
