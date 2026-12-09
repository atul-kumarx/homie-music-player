package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.Song
import com.example.model.SongSource

@Entity(
    tableName = "indexed_songs",
    indices = [
        Index(value = ["source"]),
        Index(value = ["artist"]),
        Index(value = ["album"]),
        Index(value = ["dateAdded"])
    ]
)
data class IndexedSongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: String,
    val albumArtUri: String?,
    val dateAdded: Long,
    val source: String,
    val mimeType: String? = null,
    val sizeBytes: Long = 0L,
    val folderName: String? = null,
    val trackNumber: Int = 0,
    val albumId: Long = 0L,
    val indexedAt: Long = System.currentTimeMillis()
) {
    fun toSong(): Song {
        val parsedSource = try {
            SongSource.valueOf(source)
        } catch (_: Exception) {
            SongSource.LOCAL_DEVICE
        }
        return Song(
            id = id,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            contentUri = contentUri,
            albumArtUri = albumArtUri,
            dateAdded = dateAdded,
            source = parsedSource,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            folderName = folderName,
            trackNumber = trackNumber,
            albumId = albumId
        )
    }

    companion object {
        fun fromSong(song: Song): IndexedSongEntity = IndexedSongEntity(
            id = song.id,
            title = song.title,
            artist = song.artist,
            album = song.album,
            durationMs = song.durationMs,
            contentUri = song.contentUri,
            albumArtUri = song.albumArtUri,
            dateAdded = song.dateAdded,
            source = song.source.name,
            mimeType = song.mimeType,
            sizeBytes = song.sizeBytes,
            folderName = song.folderName,
            trackNumber = song.trackNumber,
            albumId = song.albumId
        )
    }
}

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val songId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "hidden_songs")
data class HiddenSongEntity(
    @PrimaryKey val songId: String,
    val title: String,
    val artist: String,
    val hiddenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playback_history")
data class HistoryEntity(
    @PrimaryKey val songId: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["playlistId"])]
)
data class PlaylistSongEntity(
    val playlistId: Long,
    val songId: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: String,
    val albumArtUri: String?,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "song_stats")
data class SongStatsEntity(
    @PrimaryKey val songId: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtUri: String?,
    val playCount: Int = 0,
    val totalListenMs: Long = 0L,
    val lastPlayedAt: Long = System.currentTimeMillis()
)
