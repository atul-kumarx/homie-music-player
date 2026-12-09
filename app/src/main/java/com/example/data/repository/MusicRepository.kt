package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.db.FavoriteEntity
import com.example.data.db.HiddenSongEntity
import com.example.data.db.HistoryEntity
import com.example.data.db.HomieDatabase
import com.example.data.db.IndexedSongEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistSongEntity
import com.example.data.db.SongStatsEntity
import com.example.data.demo.DemoMusicProvider
import com.example.data.scanner.LocalMusicScanner
import com.example.model.Song
import com.example.model.SongSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class LibraryScanSummary(
    val localDeviceCount: Int,
    val presetCount: Int,
    val skippedCount: Int,
    val scanDurationMs: Long,
    val lastScannedAtMs: Long = System.currentTimeMillis()
)

class MusicRepository(private val context: Context) {

    private val db = HomieDatabase.getInstance(context)
    private val dao = db.musicDao()
    private val scanMutex = Mutex()

    val hiddenSongs: Flow<List<HiddenSongEntity>> = dao.getAllHiddenSongs()

    val allSongs: Flow<List<Song>> = combine(
        dao.getAllIndexedSongs(),
        dao.getAllHiddenSongIds()
    ) { entities, hiddenIds ->
        val hiddenSet = hiddenIds.toSet()
        entities.asSequence()
            .filterNot { hiddenSet.contains(it.id) }
            .map { it.toSong() }
            .toList()
    }

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanSummary = MutableStateFlow<LibraryScanSummary?>(null)
    val scanSummary: StateFlow<LibraryScanSummary?> = _scanSummary.asStateFlow()

    val favoriteIds: Flow<List<String>> = dao.getAllFavoriteIds()
    val recentlyPlayedIds: Flow<List<String>> = dao.getRecentlyPlayedSongIds()
    val playlists: Flow<List<PlaylistEntity>> = dao.getAllPlaylists()

    val songStats: Flow<List<SongStatsEntity>> = combine(
        dao.getAllSongStats(),
        dao.getAllHiddenSongIds()
    ) { stats, hiddenIds ->
        val hiddenSet = hiddenIds.toSet()
        stats.filterNot { hiddenSet.contains(it.songId) }
    }

    fun observeDeviceAudioChanges(): Flow<Unit> = LocalMusicScanner.observeAudioLibraryChanges(context)

    suspend fun refreshLibrary(
        hasStoragePermission: Boolean,
        triggerMediaScanner: Boolean = false
    ) = withContext(Dispatchers.IO) {
        scanMutex.withLock {
            _isScanning.value = true
            try {
                var localCount = 0
                var skippedCount = 0
                var scanDurationMs = 0L

                // 1. Scan & index device audio via ContentResolver when permission is granted
                if (hasStoragePermission) {
                    if (triggerMediaScanner) {
                        LocalMusicScanner.triggerPublicDirectoryMediaScan(context)
                    }
                    val scanResult = LocalMusicScanner.scanMediaStoreWithStats(context)
                    localCount = scanResult.songs.size
                    skippedCount = scanResult.skippedRows
                    scanDurationMs = scanResult.scanDurationMs
                    dao.replaceIndexedSongsForSource(
                        source = SongSource.LOCAL_DEVICE,
                        songs = scanResult.songs.map { IndexedSongEntity.fromSong(it) }
                    )
                } else {
                    dao.deleteSongsBySource(SongSource.LOCAL_DEVICE.name)
                }

                // 2. Ensure built-in HOMIE ambient preset tracks are indexed so library is never empty
                val demoSongs = DemoMusicProvider.getOrGenerateDemoSongs(context)
                dao.replaceIndexedSongsForSource(
                    source = SongSource.HOMIE_PRESET,
                    songs = demoSongs.map { IndexedSongEntity.fromSong(it) }
                )

                _scanSummary.value = LibraryScanSummary(
                    localDeviceCount = localCount,
                    presetCount = demoSongs.size,
                    skippedCount = skippedCount,
                    scanDurationMs = scanDurationMs
                )
            } finally {
                _isScanning.value = false
            }
        }
    }

    suspend fun importAudioUri(uri: Uri): Song? = withContext(Dispatchers.IO) {
        val parsedSong = LocalMusicScanner.parseSongFromUri(context, uri)
        if (parsedSong != null) {
            dao.unhideSong(parsedSong.id)
            dao.upsertIndexedSong(IndexedSongEntity.fromSong(parsedSong))
        }
        parsedSong
    }

    suspend fun hideSong(song: Song) = withContext(Dispatchers.IO) {
        dao.hideSong(
            HiddenSongEntity(
                songId = song.id,
                title = song.title,
                artist = song.artist
            )
        )
    }

    suspend fun unhideSong(songId: String) = withContext(Dispatchers.IO) {
        dao.unhideSong(songId)
    }

    suspend fun unhideAllSongs() = withContext(Dispatchers.IO) {
        dao.unhideAllSongs()
    }

    suspend fun applySongRenamed(updatedSong: Song) = withContext(Dispatchers.IO) {
        dao.updateIndexedSongTitleAndUri(
            songId = updatedSong.id,
            newTitle = updatedSong.title,
            newContentUri = updatedSong.contentUri
        )
        dao.updatePlaylistSongTitleAndUri(
            songId = updatedSong.id,
            newTitle = updatedSong.title,
            newContentUri = updatedSong.contentUri
        )
        dao.updateStatsSongTitle(
            songId = updatedSong.id,
            newTitle = updatedSong.title
        )
    }

    suspend fun applySongDeleted(song: Song) = withContext(Dispatchers.IO) {
        dao.deleteIndexedSongById(song.id)
        dao.removeFavorite(song.id)
        dao.removeHistoryById(song.id)
        dao.removeSongFromAllPlaylists(song.id)
        dao.deleteStatsById(song.id)
        dao.unhideSong(song.id)
    }

    suspend fun toggleFavorite(song: Song) = withContext(Dispatchers.IO) {
        if (dao.isFavorite(song.id)) {
            dao.removeFavorite(song.id)
        } else {
            dao.addFavorite(FavoriteEntity(songId = song.id))
        }
    }

    suspend fun recordPlayed(song: Song) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.recordPlayed(HistoryEntity(songId = song.id, playedAt = now))
        dao.incrementSongPlayCount(song, now)
    }

    suspend fun recordListenDuration(song: Song, deltaMs: Long) = withContext(Dispatchers.IO) {
        dao.addSongListenTime(song, deltaMs)
    }

    suspend fun clearSongStats() = withContext(Dispatchers.IO) {
        dao.clearAllSongStats()
    }

    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        dao.createPlaylist(PlaylistEntity(name = name))
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.deletePlaylistById(playlistId)
    }

    suspend fun addSongToPlaylist(playlistId: Long, song: Song) = withContext(Dispatchers.IO) {
        dao.addSongToPlaylist(
            PlaylistSongEntity(
                playlistId = playlistId,
                songId = song.id,
                title = song.title,
                artist = song.artist,
                album = song.album,
                durationMs = song.durationMs,
                contentUri = song.contentUri,
                albumArtUri = song.albumArtUri
            )
        )
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: String) = withContext(Dispatchers.IO) {
        dao.removeSongFromPlaylist(playlistId, songId)
    }

    fun getSongsForPlaylist(playlistId: Long): Flow<List<PlaylistSongEntity>> {
        return combine(
            dao.getSongsForPlaylist(playlistId),
            dao.getAllHiddenSongIds()
        ) { playlistSongs, hiddenIds ->
            val hiddenSet = hiddenIds.toSet()
            playlistSongs.filterNot { hiddenSet.contains(it.songId) }
        }
    }
}
