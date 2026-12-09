package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistSongEntity
import com.example.data.db.SongStatsEntity
import com.example.data.prefs.HomiePreferences
import com.example.data.repository.MusicRepository
import com.example.model.Song
import com.example.player.MusicPlayerManager
import com.example.ui.theme.HomieAppTheme
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class HomeTab(val label: String) {
    ALL("All Songs"),
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists"),
    RECENT("Recently Played"),
    ARTISTS("Artists"),
    ALBUMS("Albums")
}

enum class SortOption(val label: String) {
    DATE_ADDED("Recently Added"),
    TITLE("Song Title"),
    ARTIST("Artist Name"),
    DURATION("Duration")
}

class HomieViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    val playerManager = MusicPlayerManager(application)

    private val favoriteIds = repository.favoriteIds.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val recentIds = repository.recentlyPlayedIds.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val currentSong: StateFlow<Song?> = combine(
        playerManager.currentSong,
        repository.allSongs,
        favoriteIds
    ) { playing, all, favs ->
        playing?.let { current ->
            val latest = all.firstOrNull { it.id == current.id } ?: current
            latest.copy(isFavorite = favs.contains(current.id))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isPlaying = playerManager.isPlaying
    val currentPositionMs = playerManager.currentPositionMs
    val durationMs = playerManager.durationMs
    val isShuffle = playerManager.isShuffle
    val repeatMode = playerManager.repeatMode
    val playbackSpeed = playerManager.playbackSpeed
    val queue = playerManager.queue
    val currentIndex = playerManager.currentIndex
    val hasNextSong = playerManager.hasNextSong
    val sleepTimerRemainingSec = playerManager.sleepTimerRemainingSec

    private val _selectedTheme = MutableStateFlow(HomiePreferences.getSelectedTheme(application))
    val selectedTheme: StateFlow<HomieAppTheme> = _selectedTheme.asStateFlow()

    private val _autoDetectEnabled = MutableStateFlow(HomiePreferences.isAutoDetectEnabled(application))
    val autoDetectEnabled: StateFlow<Boolean> = _autoDetectEnabled.asStateFlow()

    private val _totalAppTimeMs = MutableStateFlow(HomiePreferences.getTotalAppTimeMs(application))
    val totalAppTimeMs: StateFlow<Long> = _totalAppTimeMs.asStateFlow()

    private val _totalMusicListenMs = MutableStateFlow(HomiePreferences.getTotalMusicListenMs(application))
    val totalMusicListenMs: StateFlow<Long> = _totalMusicListenMs.asStateFlow()

    private val _appSessionCount = MutableStateFlow(HomiePreferences.incrementAppSessionCount(application))
    val appSessionCount: StateFlow<Int> = _appSessionCount.asStateFlow()

    val songStats: StateFlow<List<SongStatsEntity>> = repository.songStats.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _hasStoragePermission = MutableStateFlow(false)
    val hasStoragePermission: StateFlow<Boolean> = _hasStoragePermission.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeTab = MutableStateFlow(HomeTab.ALL)
    val activeTab: StateFlow<HomeTab> = _activeTab.asStateFlow()

    private val _sortBy = MutableStateFlow(SortOption.DATE_ADDED)
    val sortBy: StateFlow<SortOption> = _sortBy.asStateFlow()

    private val _sortAscending = MutableStateFlow(false)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _isQueueSheetVisible = MutableStateFlow(false)
    val isQueueSheetVisible: StateFlow<Boolean> = _isQueueSheetVisible.asStateFlow()

    private val _songForPlaylistDialog = MutableStateFlow<Song?>(null)
    val songForPlaylistDialog: StateFlow<Song?> = _songForPlaylistDialog.asStateFlow()

    private val _viewingPlaylist = MutableStateFlow<PlaylistEntity?>(null)
    val viewingPlaylist: StateFlow<PlaylistEntity?> = _viewingPlaylist.asStateFlow()

    private val _viewingPlaylistSongs = MutableStateFlow<List<PlaylistSongEntity>>(emptyList())
    val viewingPlaylistSongs: StateFlow<List<PlaylistSongEntity>> = _viewingPlaylistSongs.asStateFlow()

    val isScanning = repository.isScanning
    val scanSummary = repository.scanSummary
    val hiddenSongs = repository.hiddenSongs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )
    val playlists = repository.playlists.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )


    // All visible songs sorted for Home, Status, and Search base
    val allSortedSongs: StateFlow<List<Song>> = combine(
        repository.allSongs,
        favoriteIds,
        _sortBy,
        _sortAscending
    ) { all, favs, sort, asc ->
        val favSet = favs.toSet()
        val mapped = all.map { song ->
            if (favSet.contains(song.id) != song.isFavorite) {
                song.copy(isFavorite = favSet.contains(song.id))
            } else song
        }

        val sorted = when (sort) {
            SortOption.TITLE -> mapped.sortedBy { it.title.lowercase() }
            SortOption.ARTIST -> mapped.sortedBy { it.artist.lowercase() }
            SortOption.DURATION -> mapped.sortedBy { it.durationMs }
            SortOption.DATE_ADDED -> mapped.sortedBy { it.dateAdded }
        }

        if (asc) sorted else sorted.reversed()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered and sorted songs
    val filteredSongs: StateFlow<List<Song>> = combine(
        allSortedSongs,
        _searchQuery
    ) { sorted, query ->
        if (query.isBlank()) {
            sorted
        } else {
            val q = query.trim().lowercase()
            sorted.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recently played songs resolved from allSongs
    val recentlyPlayedSongs: StateFlow<List<Song>> = combine(
        repository.allSongs,
        recentIds
    ) { all, ids ->
        val songMap = all.associateBy { it.id }
        ids.mapNotNull { songMap[it] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Favorite songs
    val favoriteSongs: StateFlow<List<Song>> = combine(
        repository.allSongs,
        favoriteIds
    ) { all, favs ->
        val favSet = favs.toSet()
        all.filter { favSet.contains(it.id) }.map { it.copy(isFavorite = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var mediaObserverStarted = false
    private var appUsageTimerJob: Job? = null
    private var pendingAppMsBuffer = 0L
    private var pendingSongListenBufferMs = 0L
    private var pendingSongListenTarget: Song? = null

    init {
        playerManager.onSongPlayed = { playedSong ->
            viewModelScope.launch {
                repository.recordPlayed(playedSong)
            }
        }
        playerManager.onListeningTick = { activeSong, deltaMs ->
            val updatedTotal = _totalMusicListenMs.value + deltaMs
            _totalMusicListenMs.value = updatedTotal
            HomiePreferences.addMusicListenMs(getApplication(), deltaMs)

            if (pendingSongListenTarget?.id != activeSong.id) {
                val prevSong = pendingSongListenTarget
                val prevMs = pendingSongListenBufferMs
                pendingSongListenTarget = activeSong
                pendingSongListenBufferMs = deltaMs
                if (prevSong != null && prevMs > 0L) {
                    viewModelScope.launch {
                        repository.recordListenDuration(prevSong, prevMs)
                    }
                }
            } else {
                pendingSongListenBufferMs += deltaMs
                if (pendingSongListenBufferMs >= 2000L) {
                    val flushMs = pendingSongListenBufferMs
                    pendingSongListenBufferMs = 0L
                    viewModelScope.launch {
                        repository.recordListenDuration(activeSong, flushMs)
                    }
                }
            }
        }
    }

    fun selectTheme(theme: HomieAppTheme) {
        _selectedTheme.value = theme
        HomiePreferences.setSelectedTheme(getApplication(), theme)
    }

    fun setAutoDetectEnabled(enabled: Boolean) {
        _autoDetectEnabled.value = enabled
        HomiePreferences.setAutoDetectEnabled(getApplication(), enabled)
        if (enabled && _hasStoragePermission.value) {
            refreshLibrary(triggerMediaScanner = true)
        }
    }

    fun updatePermission(granted: Boolean) {
        _hasStoragePermission.value = granted
        if (granted && !mediaObserverStarted) {
            mediaObserverStarted = true
            startMediaStoreObserver()
        }
        viewModelScope.launch {
            repository.refreshLibrary(granted, triggerMediaScanner = granted && _autoDetectEnabled.value)
        }
    }

    fun onAppResumed() {
        startAppUsageTimer()
        if (!_hasStoragePermission.value || !_autoDetectEnabled.value) return
        val lastScan = scanSummary.value?.lastScannedAtMs ?: 0L
        if (System.currentTimeMillis() - lastScan < 4000L) return
        viewModelScope.launch {
            repository.refreshLibrary(hasStoragePermission = true, triggerMediaScanner = true)
        }
    }

    fun onAppPaused() {
        appUsageTimerJob?.cancel()
        appUsageTimerJob = null
        if (pendingAppMsBuffer > 0L) {
            HomiePreferences.addAppTimeMs(getApplication(), pendingAppMsBuffer)
            pendingAppMsBuffer = 0L
        }
        val flushSong = pendingSongListenTarget
        val flushSongMs = pendingSongListenBufferMs
        if (flushSong != null && flushSongMs > 0L) {
            pendingSongListenBufferMs = 0L
            viewModelScope.launch {
                repository.recordListenDuration(flushSong, flushSongMs)
            }
        }
    }

    private fun startAppUsageTimer() {
        if (appUsageTimerJob?.isActive == true) return
        appUsageTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _totalAppTimeMs.value = _totalAppTimeMs.value + 1000L
                pendingAppMsBuffer += 1000L
                if (pendingAppMsBuffer >= 5000L) {
                    val flush = pendingAppMsBuffer
                    pendingAppMsBuffer = 0L
                    HomiePreferences.addAppTimeMs(getApplication(), flush)
                }
            }
        }
    }

    fun resetListeningStats() {
        pendingAppMsBuffer = 0L
        pendingSongListenBufferMs = 0L
        _totalAppTimeMs.value = 0L
        _totalMusicListenMs.value = 0L
        HomiePreferences.resetUsageCounters(getApplication())
        viewModelScope.launch {
            repository.clearSongStats()
        }
    }

    @OptIn(FlowPreview::class)
    private fun startMediaStoreObserver() {
        viewModelScope.launch {
            repository.observeDeviceAudioChanges()
                .debounce(1000L)
                .collect {
                    if (_hasStoragePermission.value && _autoDetectEnabled.value) {
                        repository.refreshLibrary(hasStoragePermission = true, triggerMediaScanner = false)
                    }
                }
        }
    }

    fun refreshLibrary(triggerMediaScanner: Boolean = true) {
        viewModelScope.launch {
            repository.refreshLibrary(_hasStoragePermission.value, triggerMediaScanner = triggerMediaScanner)
        }
    }

    fun importSafUri(uri: Uri) {
        viewModelScope.launch {
            val song = repository.importAudioUri(uri)
            if (song != null) {
                playerManager.playSong(song, listOf(song))
            }
        }
    }

    fun playSong(song: Song, queue: List<Song> = listOf(song)) {
        playerManager.playSong(song, queue)
    }

    fun togglePlayPause() = playerManager.togglePlayPause()
    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)
    fun skipToNext() = playerManager.skipToNext()
    fun skipToPrevious() = playerManager.skipToPrevious()
    fun toggleShuffle() = playerManager.toggleShuffle()
    fun toggleRepeat() = playerManager.toggleRepeat()
    fun setPlaybackSpeed(speed: Float) = playerManager.setPlaybackSpeed(speed)
    fun setSleepTimer(minutes: Int) = playerManager.setSleepTimer(minutes)
    fun cancelSleepTimer() = playerManager.cancelSleepTimer()

    fun toggleFavorite(song: Song) {
        viewModelScope.launch {
            repository.toggleFavorite(song)
        }
    }

    fun hideSong(song: Song) {
        playerManager.removeSongById(song.id)
        viewModelScope.launch {
            repository.hideSong(song)
        }
    }

    fun applyRenamedSong(updatedSong: Song) {
        playerManager.updateSongInQueue(updatedSong)
        viewModelScope.launch {
            repository.applySongRenamed(updatedSong)
        }
    }

    fun applyDeletedSong(song: Song) {
        playerManager.removeSongById(song.id)
        viewModelScope.launch {
            repository.applySongDeleted(song)
        }
    }

    fun unhideSong(songId: String) {
        viewModelScope.launch {
            repository.unhideSong(songId)
        }
    }

    fun unhideAllSongs() {
        viewModelScope.launch {
            repository.unhideAllSongs()
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setActiveTab(tab: HomeTab) {
        _activeTab.value = tab
    }

    fun setSort(option: SortOption) {
        if (_sortBy.value == option) {
            _sortAscending.value = !_sortAscending.value
        } else {
            _sortBy.value = option
            _sortAscending.value = false
        }
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _isPlayerExpanded.value = expanded
    }

    fun setQueueSheetVisible(visible: Boolean) {
        _isQueueSheetVisible.value = visible
    }

    fun showAddToPlaylistDialog(song: Song?) {
        _songForPlaylistDialog.value = song
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.createPlaylist(name.trim())
            _songForPlaylistDialog.value?.let { song ->
                repository.addSongToPlaylist(id, song)
                _songForPlaylistDialog.value = null
            }
        }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
            if (_viewingPlaylist.value?.id == playlist.id) {
                _viewingPlaylist.value = null
            }
        }
    }

    fun addSongToPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlistId, song)
            _songForPlaylistDialog.value = null
        }
    }

    fun openPlaylist(playlist: PlaylistEntity) {
        _viewingPlaylist.value = playlist
        viewModelScope.launch {
            repository.getSongsForPlaylist(playlist.id).collect { songs ->
                _viewingPlaylistSongs.value = songs
            }
        }
    }

    fun closePlaylist() {
        _viewingPlaylist.value = null
        _viewingPlaylistSongs.value = emptyList()
    }

    fun playPlaylist(playlistSongs: List<PlaylistSongEntity>, startIndex: Int = 0) {
        if (playlistSongs.isEmpty()) return
        val songs = playlistSongs.map { entity ->
            Song(
                id = entity.songId,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                durationMs = entity.durationMs,
                contentUri = entity.contentUri,
                albumArtUri = entity.albumArtUri
            )
        }
        val target = songs.getOrElse(startIndex) { songs.first() }
        playSong(target, songs)
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: String) {
        viewModelScope.launch {
            repository.removeSongFromPlaylist(playlistId, songId)
        }
    }

    override fun onCleared() {
        super.onCleared()
        onAppPaused()
        playerManager.release()
    }
}
