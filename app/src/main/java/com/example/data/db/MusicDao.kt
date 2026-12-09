package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.model.Song
import com.example.model.SongSource
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    // Indexed Library Songs
    @Query("SELECT * FROM indexed_songs ORDER BY dateAdded DESC")
    fun getAllIndexedSongs(): Flow<List<IndexedSongEntity>>

    @Query("SELECT COUNT(*) FROM indexed_songs WHERE source = :source")
    suspend fun getSongCountBySource(source: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIndexedSongs(songs: List<IndexedSongEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIndexedSong(song: IndexedSongEntity)

    @Query("UPDATE indexed_songs SET title = :newTitle, contentUri = :newContentUri WHERE id = :songId")
    suspend fun updateIndexedSongTitleAndUri(songId: String, newTitle: String, newContentUri: String)

    @Query("DELETE FROM indexed_songs WHERE id = :songId")
    suspend fun deleteIndexedSongById(songId: String)

    @Query("DELETE FROM indexed_songs WHERE source = :source")
    suspend fun deleteSongsBySource(source: String)

    @Transaction
    suspend fun replaceIndexedSongsForSource(
        source: SongSource,
        songs: List<IndexedSongEntity>
    ) {
        deleteSongsBySource(source.name)
        if (songs.isNotEmpty()) {
            upsertIndexedSongs(songs)
        }
    }

    // Favorites
    @Query("SELECT songId FROM favorites ORDER BY addedAt DESC")
    fun getAllFavoriteIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE songId = :songId)")
    suspend fun isFavorite(songId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songId = :songId")
    suspend fun removeFavorite(songId: String)

    // Hidden Songs
    @Query("SELECT songId FROM hidden_songs")
    fun getAllHiddenSongIds(): Flow<List<String>>

    @Query("SELECT * FROM hidden_songs ORDER BY hiddenAt DESC")
    fun getAllHiddenSongs(): Flow<List<HiddenSongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideSong(hiddenSong: HiddenSongEntity)

    @Query("DELETE FROM hidden_songs WHERE songId = :songId")
    suspend fun unhideSong(songId: String)

    @Query("DELETE FROM hidden_songs")
    suspend fun unhideAllSongs()

    // History
    @Query("SELECT songId FROM playback_history ORDER BY playedAt DESC LIMIT 50")
    fun getRecentlyPlayedSongIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordPlayed(history: HistoryEntity)

    @Query("DELETE FROM playback_history WHERE songId = :songId")
    suspend fun removeHistoryById(songId: String)

    @Query("DELETE FROM playback_history")
    suspend fun clearHistory()

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun createPlaylist(playlist: PlaylistEntity): Long

    @Delete
    suspend fun deletePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    // Playlist songs
    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY addedAt ASC")
    fun getSongsForPlaylist(playlistId: Long): Flow<List<PlaylistSongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addSongToPlaylist(song: PlaylistSongEntity)

    @Query("UPDATE playlist_songs SET title = :newTitle, contentUri = :newContentUri WHERE songId = :songId")
    suspend fun updatePlaylistSongTitleAndUri(songId: String, newTitle: String, newContentUri: String)

    @Query("DELETE FROM playlist_songs WHERE songId = :songId")
    suspend fun removeSongFromAllPlaylists(songId: String)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: String)

    @Query("SELECT COUNT(*) FROM playlist_songs WHERE playlistId = :playlistId")
    fun getPlaylistSongCount(playlistId: Long): Flow<Int>

    // Song Play & Listening Stats (100% offline)
    @Query("SELECT * FROM song_stats ORDER BY playCount DESC, totalListenMs DESC, lastPlayedAt DESC")
    fun getAllSongStats(): Flow<List<SongStatsEntity>>

    @Query("SELECT * FROM song_stats WHERE songId = :songId LIMIT 1")
    suspend fun getSongStatsById(songId: String): SongStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSongStats(stats: SongStatsEntity)

    @Transaction
    suspend fun incrementSongPlayCount(song: Song, timestampMs: Long = System.currentTimeMillis()) {
        val existing = getSongStatsById(song.id)
        val updated = if (existing != null) {
            existing.copy(
                title = song.title,
                artist = song.artist,
                album = song.album,
                albumArtUri = song.albumArtUri,
                playCount = existing.playCount + 1,
                lastPlayedAt = timestampMs
            )
        } else {
            SongStatsEntity(
                songId = song.id,
                title = song.title,
                artist = song.artist,
                album = song.album,
                albumArtUri = song.albumArtUri,
                playCount = 1,
                totalListenMs = 0L,
                lastPlayedAt = timestampMs
            )
        }
        upsertSongStats(updated)
    }

    @Transaction
    suspend fun addSongListenTime(song: Song, deltaMs: Long, timestampMs: Long = System.currentTimeMillis()) {
        if (deltaMs <= 0L) return
        val existing = getSongStatsById(song.id)
        val updated = if (existing != null) {
            existing.copy(
                title = song.title,
                artist = song.artist,
                album = song.album,
                albumArtUri = song.albumArtUri,
                totalListenMs = existing.totalListenMs + deltaMs,
                lastPlayedAt = timestampMs
            )
        } else {
            SongStatsEntity(
                songId = song.id,
                title = song.title,
                artist = song.artist,
                album = song.album,
                albumArtUri = song.albumArtUri,
                playCount = 1,
                totalListenMs = deltaMs,
                lastPlayedAt = timestampMs
            )
        }
        upsertSongStats(updated)
    }

    @Query("UPDATE song_stats SET title = :newTitle WHERE songId = :songId")
    suspend fun updateStatsSongTitle(songId: String, newTitle: String)

    @Query("DELETE FROM song_stats WHERE songId = :songId")
    suspend fun deleteStatsById(songId: String)

    @Query("DELETE FROM song_stats")
    suspend fun clearAllSongStats()
}
