package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.PlaylistEntity
import com.example.model.Song
import com.example.ui.HomeTab
import com.example.ui.HomieViewModel
import com.example.ui.SortOption
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.CallerTunePermissionDialog
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.DeleteSongConfirmDialog
import com.example.ui.components.EmptyStateNotice
import com.example.ui.components.HiddenSongsDialog
import com.example.ui.components.HomieFloatingBottomDock
import com.example.ui.components.HomieNavTab
import com.example.ui.components.MiniPlayer
import com.example.ui.components.PlaylistDetailSheet
import com.example.ui.components.QueueSheet
import com.example.ui.components.RenameSongDialog
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.SongListView
import com.example.ui.components.SongsDetectorCard
import com.example.ui.components.ThemePickerDialog
import com.example.ui.theme.LocalHomiePalette
import com.example.ui.theme.liquidGlassCard
import com.example.util.AppShareHelper
import com.example.util.CallerTuneResult
import com.example.util.SongActionsHelper
import com.example.util.SongDeleteResult
import com.example.util.SongRenameResult
import kotlinx.coroutines.launch

private sealed class PendingMediaMutation {
    data class Rename(val song: Song, val newTitle: String) : PendingMediaMutation()
    data class Delete(val song: Song) : PendingMediaMutation()
}

@Composable
fun HomeScreen(
    viewModel: HomieViewModel,
    onRequestStoragePermission: () -> Unit
) {
    val palette = LocalHomiePalette.current

    val songs by viewModel.allSortedSongs.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val hasNextSong by viewModel.hasNextSong.collectAsState()
    val currentPositionMs by viewModel.currentPositionMs.collectAsState()
    val durationMs by viewModel.durationMs.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortBy by viewModel.sortBy.collectAsState()
    val hasStoragePermission by viewModel.hasStoragePermission.collectAsState()
    val isPlayerExpanded by viewModel.isPlayerExpanded.collectAsState()
    val isQueueSheetVisible by viewModel.isQueueSheetVisible.collectAsState()
    val queue by viewModel.queue.collectAsState()
    val currentIndex by viewModel.currentIndex.collectAsState()
    val sleepTimerRemainingSec by viewModel.sleepTimerRemainingSec.collectAsState()
    val isShuffle by viewModel.isShuffle.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()

    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val autoDetectEnabled by viewModel.autoDetectEnabled.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val songForPlaylistDialog by viewModel.songForPlaylistDialog.collectAsState()
    val viewingPlaylist by viewModel.viewingPlaylist.collectAsState()
    val viewingPlaylistSongs by viewModel.viewingPlaylistSongs.collectAsState()
    val favoriteSongs by viewModel.favoriteSongs.collectAsState()
    val recentlyPlayedSongs by viewModel.recentlyPlayedSongs.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val scanSummary by viewModel.scanSummary.collectAsState()
    val hiddenSongs by viewModel.hiddenSongs.collectAsState()

    // Status Analytics State
    val songStats by viewModel.songStats.collectAsState()
    val totalAppTimeMs by viewModel.totalAppTimeMs.collectAsState()
    val totalMusicListenMs by viewModel.totalMusicListenMs.collectAsState()
    val appSessionCount by viewModel.appSessionCount.collectAsState()

    var showSortMenu by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showHiddenSongsDialog by remember { mutableStateOf(false) }
    var isSharingApk by remember { mutableStateOf(false) }

    // Song actions state (Caller Tune, Rename, Delete)
    var songToRename by remember { mutableStateOf<Song?>(null) }
    var songToDelete by remember { mutableStateOf<Song?>(null) }
    var callerTunePermissionSong by remember { mutableStateOf<Song?>(null) }
    var pendingCallerTuneSong by remember { mutableStateOf<Song?>(null) }
    var pendingMediaMutation by remember { mutableStateOf<PendingMediaMutation?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { HomieNavTab.entries.size }
    )

    BackHandler(enabled = pagerState.currentPage != 0 && !isPlayerExpanded && !isQueueSheetVisible && viewingPlaylist == null) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(0)
        }
    }

    val executeSetCallerTune: (Song) -> Unit = { song ->
        coroutineScope.launch {
            when (val result = SongActionsHelper.setAsCallerTune(context, song)) {
                CallerTuneResult.Success -> {
                    Toast.makeText(
                        context,
                        "'${song.title}' set as Caller Tune!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                CallerTuneResult.NeedsWriteSettingsPermission -> {
                    callerTunePermissionSong = song
                }
                is CallerTuneResult.Failure -> {
                    Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val writeSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val song = pendingCallerTuneSong
        pendingCallerTuneSong = null
        if (song != null) {
            if (SongActionsHelper.canWriteSystemSettings(context)) {
                executeSetCallerTune(song)
            } else {
                Toast.makeText(
                    context,
                    "Allow 'Modify system settings' to set Caller Tune",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val mediaPermissionRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val pending = pendingMediaMutation
        pendingMediaMutation = null
        if (pending == null) return@rememberLauncherForActivityResult

        if (activityResult.resultCode != Activity.RESULT_OK) {
            Toast.makeText(context, "Permission cancelled", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }

        coroutineScope.launch {
            when (pending) {
                is PendingMediaMutation.Rename -> {
                    when (val res = SongActionsHelper.renameOriginalSong(context, pending.song, pending.newTitle)) {
                        is SongRenameResult.Success -> {
                            viewModel.applyRenamedSong(res.updatedSong)
                            Toast.makeText(context, "Renamed to '${res.updatedSong.title}'", Toast.LENGTH_SHORT).show()
                        }
                        is SongRenameResult.Failure -> {
                            Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                        }
                        is SongRenameResult.NeedsSystemPermission -> {
                            Toast.makeText(context, "Write permission still required", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                is PendingMediaMutation.Delete -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        viewModel.applyDeletedSong(pending.song)
                        Toast.makeText(context, "Deleted '${pending.song.title}' from device", Toast.LENGTH_SHORT).show()
                    } else {
                        when (val res = SongActionsHelper.deleteOriginalSong(context, pending.song)) {
                            SongDeleteResult.Success -> {
                                viewModel.applyDeletedSong(pending.song)
                                Toast.makeText(context, "Deleted '${pending.song.title}' from device", Toast.LENGTH_SHORT).show()
                            }
                            is SongDeleteResult.Failure -> {
                                Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                            }
                            is SongDeleteResult.NeedsSystemPermission -> {
                                Toast.makeText(context, "Delete permission still required", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
        }
    }

    val executeShareSong: (Song) -> Unit = { song ->
        coroutineScope.launch {
            val res = SongActionsHelper.shareSong(context, song)
            res.onFailure { err ->
                Toast.makeText(
                    context,
                    err.localizedMessage ?: "Unable to share song",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val executeRenameSong: (Song, String) -> Unit = { song, newTitle ->
        coroutineScope.launch {
            when (val res = SongActionsHelper.renameOriginalSong(context, song, newTitle)) {
                is SongRenameResult.Success -> {
                    viewModel.applyRenamedSong(res.updatedSong)
                    Toast.makeText(context, "Renamed to '${res.updatedSong.title}'", Toast.LENGTH_SHORT).show()
                }
                is SongRenameResult.NeedsSystemPermission -> {
                    pendingMediaMutation = PendingMediaMutation.Rename(song, newTitle)
                    mediaPermissionRequestLauncher.launch(IntentSenderRequest.Builder(res.intentSender).build())
                }
                is SongRenameResult.Failure -> {
                    Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val executeDeleteSong: (Song) -> Unit = { song ->
        coroutineScope.launch {
            when (val res = SongActionsHelper.deleteOriginalSong(context, song)) {
                SongDeleteResult.Success -> {
                    viewModel.applyDeletedSong(song)
                    Toast.makeText(context, "Deleted '${song.title}' from device", Toast.LENGTH_SHORT).show()
                }
                is SongDeleteResult.NeedsSystemPermission -> {
                    pendingMediaMutation = PendingMediaMutation.Delete(song)
                    mediaPermissionRequestLauncher.launch(IntentSenderRequest.Builder(res.intentSender).build())
                }
                is SongDeleteResult.Failure -> {
                    Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val triggerDirectApkShare: () -> Unit = {
        if (!isSharingApk) {
            isSharingApk = true
            coroutineScope.launch {
                val result = AppShareHelper.shareAppApk(context)
                isSharingApk = false
                result.onFailure { error ->
                    Toast.makeText(
                        context,
                        error.localizedMessage ?: "Unable to prepare APK for sharing",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val safPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.importSafUri(it) }
    }

    val bottomClearance = if (currentSong != null) 182.dp else 104.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.backgroundGradient)
    ) {
        // Swipeable 4-tab Pager: Home (0), Search (1), Status (2), Settings (3)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1
        ) { pageIndex ->
            when (HomieNavTab.entries[pageIndex]) {
                HomieNavTab.HOME -> {
                    HomeFeedPage(
                        songs = songs,
                        favoriteSongs = favoriteSongs,
                        recentlyPlayedSongs = recentlyPlayedSongs,
                        playlists = playlists,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        activeTab = activeTab,
                        sortBy = sortBy,
                        showSortMenu = showSortMenu,
                        hasStoragePermission = hasStoragePermission,
                        isScanning = isScanning,
                        autoDetectEnabled = autoDetectEnabled,
                        scanSummary = scanSummary,
                        isSharingApk = isSharingApk,
                        bottomClearance = bottomClearance,
                        onShowThemeDialog = { showThemeDialog = true },
                        onShareApk = triggerDirectApkShare,
                        onSelectTab = { viewModel.setActiveTab(it) },
                        onToggleSortMenu = { showSortMenu = it },
                        onSelectSort = {
                            viewModel.setSort(it)
                            showSortMenu = false
                        },
                        onRefreshLibrary = { triggerScan ->
                            viewModel.refreshLibrary(triggerMediaScanner = triggerScan)
                            if (triggerScan) {
                                Toast.makeText(context, "Scanning device for songs & real titles...", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onToggleAutoDetect = {
                            val next = !autoDetectEnabled
                            viewModel.setAutoDetectEnabled(next)
                            Toast.makeText(
                                context,
                                if (next) "Auto-Detect ON: new songs will appear automatically" else "Auto-Detect paused",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onRequestStoragePermission = onRequestStoragePermission,
                        onImportAudio = { safPickerLauncher.launch(arrayOf("audio/*")) },
                        onSongClick = { song, queueList -> viewModel.playSong(song, queueList) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onSetCallerTune = executeSetCallerTune,
                        onShareSong = executeShareSong,
                        onAddToPlaylist = { viewModel.showAddToPlaylistDialog(it) },
                        onAddToQueue = { viewModel.playerManager.addToQueue(it) },
                        onRenameSong = { songToRename = it },
                        onHideSong = { song ->
                            viewModel.hideSong(song)
                            Toast.makeText(context, "Hidden '${song.title}' from HOMIE", Toast.LENGTH_SHORT).show()
                        },
                        onDeleteSong = { songToDelete = it },
                        onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                        onPlaylistClick = { viewModel.openPlaylist(it) }
                    )
                }

                HomieNavTab.SEARCH -> {
                    SearchScreen(
                        allSongs = songs,
                        searchQuery = searchQuery,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        bottomClearance = bottomClearance,
                        onSearchQueryChange = { viewModel.setSearchQuery(it) },
                        onSongClick = { song, list -> viewModel.playSong(song, list) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onSetCallerTune = executeSetCallerTune,
                        onShareSong = executeShareSong,
                        onAddToPlaylist = { viewModel.showAddToPlaylistDialog(it) },
                        onAddToQueue = { viewModel.playerManager.addToQueue(it) },
                        onRenameSong = { songToRename = it },
                        onHideSong = { song ->
                            viewModel.hideSong(song)
                            Toast.makeText(context, "Hidden '${song.title}' from HOMIE", Toast.LENGTH_SHORT).show()
                        },
                        onDeleteSong = { songToDelete = it }
                    )
                }

                HomieNavTab.STATUS -> {
                    StatusScreen(
                        songStats = songStats,
                        allSongs = songs,
                        favoriteCount = favoriteSongs.size,
                        totalAppTimeMs = totalAppTimeMs,
                        totalMusicListenMs = totalMusicListenMs,
                        appSessionCount = appSessionCount,
                        bottomClearance = bottomClearance,
                        onPlaySongFromStats = { song ->
                            viewModel.playSong(song, songs.ifEmpty { listOf(song) })
                        },
                        onResetStats = {
                            viewModel.resetListeningStats()
                            Toast.makeText(context, "Status counters cleared", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                HomieNavTab.SETTINGS -> {
                    SettingsScreen(
                        selectedTheme = selectedTheme,
                        onSelectTheme = { viewModel.selectTheme(it) },
                        currentSong = currentSong,
                        librarySongCount = songs.size,
                        sleepTimerRemainingSec = sleepTimerRemainingSec,
                        playbackSpeed = playbackSpeed,
                        hiddenSongsCount = hiddenSongs.size,
                        isSharingApk = isSharingApk,
                        bottomClearance = bottomClearance,
                        onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                        onOpenSleepTimer = { showSleepTimerDialog = true },
                        onRefreshLibrary = {
                            viewModel.refreshLibrary(triggerMediaScanner = true)
                            Toast.makeText(context, "Scanning device for songs & real titles...", Toast.LENGTH_SHORT).show()
                        },
                        onImportAudio = { safPickerLauncher.launch(arrayOf("audio/*")) },
                        onOpenHiddenSongs = { showHiddenSongsDialog = true },
                        onShareApk = triggerDirectApkShare
                    )
                }
            }
        }

        // Bottom Floating Overlay: MiniPlayer + iPhone-style Circular Rounded Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (currentSong != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    MiniPlayer(
                        song = currentSong!!,
                        isPlaying = isPlaying,
                        hasNextSong = hasNextSong,
                        currentPositionMs = currentPositionMs,
                        durationMs = durationMs,
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onSkipNext = { viewModel.skipToNext() },
                        onClick = { viewModel.setPlayerExpanded(true) }
                    )
                }
            }

            HomieFloatingBottomDock(
                selectedIndex = pagerState.currentPage,
                onSelectTab = { index ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(index)
                    }
                }
            )
        }

        // Full Screen Player Overlay
        AnimatedVisibility(
            visible = isPlayerExpanded,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            FullScreenPlayer(
                song = currentSong,
                isPlaying = isPlaying,
                hasNextSong = hasNextSong,
                currentPositionMs = currentPositionMs,
                durationMs = durationMs,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                playbackSpeed = playbackSpeed,
                sleepTimerRemainingSec = sleepTimerRemainingSec,
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onSeekTo = { viewModel.seekTo(it) },
                onSkipNext = { viewModel.skipToNext() },
                onSkipPrevious = { viewModel.skipToPrevious() },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onToggleRepeat = { viewModel.toggleRepeat() },
                onToggleFavorite = { viewModel.toggleFavorite(it) },
                onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                onOpenQueue = { viewModel.setQueueSheetVisible(true) },
                onOpenSleepTimer = { showSleepTimerDialog = true },
                onSetCallerTune = executeSetCallerTune,
                onShareSong = executeShareSong,
                onRenameSong = { songToRename = it },
                onDeleteSong = { songToDelete = it },
                onDismiss = { viewModel.setPlayerExpanded(false) }
            )
        }

        if (isQueueSheetVisible) {
            QueueSheet(
                queue = queue,
                currentIndex = currentIndex,
                isPlaying = isPlaying,
                onSongClick = { viewModel.playerManager.playQueueIndex(it) },
                onRemoveSong = { viewModel.playerManager.removeFromQueue(it) },
                onClearQueue = { viewModel.playerManager.clearQueue() },
                onDismiss = { viewModel.setQueueSheetVisible(false) }
            )
        }

        if (showCreatePlaylistDialog) {
            CreatePlaylistDialog(
                onDismiss = { showCreatePlaylistDialog = false },
                onCreate = { name -> viewModel.createPlaylist(name) }
            )
        }

        songForPlaylistDialog?.let { song ->
            AddToPlaylistDialog(
                song = song,
                playlists = playlists,
                onSelectPlaylist = { playlistId -> viewModel.addSongToPlaylist(playlistId, song) },
                onCreateNewPlaylist = { showCreatePlaylistDialog = true },
                onDismiss = { viewModel.showAddToPlaylistDialog(null) }
            )
        }

        viewingPlaylist?.let { playlist ->
            PlaylistDetailSheet(
                playlist = playlist,
                songs = viewingPlaylistSongs,
                onPlayAll = { viewModel.playPlaylist(viewingPlaylistSongs) },
                onPlaySong = { idx -> viewModel.playPlaylist(viewingPlaylistSongs, idx) },
                onRemoveSong = { songId -> viewModel.removeSongFromPlaylist(playlist.id, songId) },
                onDeletePlaylist = { viewModel.deletePlaylist(playlist) },
                onDismiss = { viewModel.closePlaylist() }
            )
        }

        if (showSleepTimerDialog) {
            SleepTimerDialog(
                currentRemainingSec = sleepTimerRemainingSec,
                onSetTimer = { mins -> viewModel.setSleepTimer(mins) },
                onCancelTimer = { viewModel.cancelSleepTimer() },
                onDismiss = { showSleepTimerDialog = false }
            )
        }

        if (showThemeDialog) {
            ThemePickerDialog(
                selectedTheme = selectedTheme,
                onSelectTheme = { viewModel.selectTheme(it) },
                onDismiss = { showThemeDialog = false }
            )
        }

        if (showHiddenSongsDialog) {
            HiddenSongsDialog(
                hiddenSongs = hiddenSongs,
                onUnhideSong = { songId -> viewModel.unhideSong(songId) },
                onUnhideAll = { viewModel.unhideAllSongs() },
                onDismiss = { showHiddenSongsDialog = false }
            )
        }

        // Rename Original Song Dialog
        songToRename?.let { target ->
            RenameSongDialog(
                song = target,
                onDismiss = { songToRename = null },
                onConfirm = { newTitle ->
                    songToRename = null
                    executeRenameSong(target, newTitle)
                }
            )
        }

        // Delete Song Confirmation Dialog
        songToDelete?.let { target ->
            DeleteSongConfirmDialog(
                song = target,
                onDismiss = { songToDelete = null },
                onConfirm = {
                    songToDelete = null
                    executeDeleteSong(target)
                }
            )
        }

        // Caller Tune (WRITE_SETTINGS) Permission Rationale Dialog
        callerTunePermissionSong?.let { target ->
            CallerTunePermissionDialog(
                song = target,
                onOpenSettings = {
                    callerTunePermissionSong = null
                    pendingCallerTuneSong = target
                    writeSettingsLauncher.launch(SongActionsHelper.createWriteSettingsIntent(context))
                },
                onDismiss = { callerTunePermissionSong = null }
            )
        }
    }
}

@Composable
private fun HomeFeedPage(
    songs: List<Song>,
    favoriteSongs: List<Song>,
    recentlyPlayedSongs: List<Song>,
    playlists: List<PlaylistEntity>,
    currentSong: Song?,
    isPlaying: Boolean,
    activeTab: HomeTab,
    sortBy: SortOption,
    showSortMenu: Boolean,
    hasStoragePermission: Boolean,
    isScanning: Boolean,
    autoDetectEnabled: Boolean,
    scanSummary: com.example.data.repository.LibraryScanSummary?,
    isSharingApk: Boolean,
    bottomClearance: Dp,
    onShowThemeDialog: () -> Unit,
    onShareApk: () -> Unit,
    onSelectTab: (HomeTab) -> Unit,
    onToggleSortMenu: (Boolean) -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onRefreshLibrary: (Boolean) -> Unit,
    onToggleAutoDetect: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onImportAudio: () -> Unit,
    onSongClick: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onSetCallerTune: (Song) -> Unit,
    onShareSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onRenameSong: (Song) -> Unit,
    onHideSong: (Song) -> Unit,
    onDeleteSong: (Song) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onPlaylistClick: (PlaylistEntity) -> Unit
) {
    val palette = LocalHomiePalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header: HOMIE Logo, Greeting, Theme & Direct APK Share
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AsyncImage(
                    model = R.drawable.ic_launcher_homie,
                    contentDescription = "HOMIE Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .shadow(8.dp, RoundedCornerShape(12.dp), spotColor = palette.primaryAccent)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            1.5.dp,
                            Brush.linearGradient(listOf(palette.primaryAccent, palette.secondaryAccent)),
                            RoundedCornerShape(12.dp)
                        )
                )

                Column {
                    Text(
                        text = "Welcome to HOMIE",
                        color = palette.textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Your Music, Your Space",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onShowThemeDialog,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .liquidGlassCard(shape = CircleShape, borderColor = palette.secondaryAccent.copy(alpha = 0.45f))
                        .testTag("home_theme_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "Change HOMIE Theme",
                        tint = palette.secondaryAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onShareApk,
                    enabled = !isSharingApk,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .liquidGlassCard(shape = CircleShape, borderColor = palette.primaryAccent.copy(alpha = 0.45f))
                        .testTag("home_share_app_button")
                ) {
                    if (isSharingApk) {
                        CircularProgressIndicator(
                            color = palette.primaryAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(17.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share HOMIE APK",
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Category Tabs Row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HomeTab.entries) { tab ->
                val isSelected = activeTab == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) palette.accentGradient
                            else Brush.linearGradient(listOf(palette.cardBgStart, palette.cardBgEnd))
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) Color.Transparent else palette.cardBorder,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) palette.onAccent else palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Quick Stats & Controls Bar (no hidden count badge shown here!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statsLabel = when (activeTab) {
                HomeTab.ALL -> {
                    val deviceCount = scanSummary?.localDeviceCount ?: 0
                    if (hasStoragePermission && deviceCount > 0) {
                        "${songs.size} Songs • $deviceCount on device"
                    } else {
                        "${songs.size} Songs"
                    }
                }
                HomeTab.FAVORITES -> "${favoriteSongs.size} Favorites"
                HomeTab.PLAYLISTS -> "${playlists.size} Playlists"
                HomeTab.RECENT -> "${recentlyPlayedSongs.size} Recent"
                HomeTab.ARTISTS -> "Artists"
                HomeTab.ALBUMS -> "Albums"
            }

            Text(
                text = statsLabel,
                color = palette.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (activeTab == HomeTab.ALL) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .liquidGlassCard(shape = RoundedCornerShape(12.dp))
                            .clickable(enabled = !isScanning) { onRefreshLibrary(true) }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("library_rescan_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Rescan library",
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (activeTab == HomeTab.ALL && songs.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .liquidGlassCard(shape = RoundedCornerShape(12.dp))
                            .clickable {
                                val shuffled = songs.shuffled()
                                onSongClick(shuffled.first(), shuffled)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Shuffle, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(16.dp))
                        Text("Shuffle", color = palette.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .liquidGlassCard(shape = RoundedCornerShape(12.dp))
                            .clickable { onToggleSortMenu(true) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Sort, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        Text(sortBy.label, color = palette.textSecondary, fontSize = 12.sp)
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { onToggleSortMenu(false) },
                        modifier = Modifier.background(palette.menuBackground)
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        option.label,
                                        color = if (sortBy == option) palette.primaryAccent else palette.textPrimary
                                    )
                                },
                                onClick = { onSelectSort(option) }
                            )
                        }
                    }
                }
            }
        }

        // Tab Content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (activeTab) {
                HomeTab.ALL -> {
                    SongListView(
                        songs = songs,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        bottomContentPadding = bottomClearance,
                        headerContent = {
                            SongsDetectorCard(
                                hasStoragePermission = hasStoragePermission,
                                isScanning = isScanning,
                                autoDetectEnabled = autoDetectEnabled,
                                scanSummary = scanSummary,
                                visibleSongCount = songs.size,
                                onScanNow = { onRefreshLibrary(true) },
                                onToggleAutoDetect = onToggleAutoDetect,
                                onGrantPermission = onRequestStoragePermission,
                                onImportAudio = onImportAudio
                            )
                        },
                        onSongClick = { song -> onSongClick(song, songs) },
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

                HomeTab.FAVORITES -> {
                    if (favoriteSongs.isEmpty()) {
                        EmptyStateNotice("No favorite songs yet.\nTap the heart icon on any song to save here!")
                    } else {
                        SongListView(
                            songs = favoriteSongs,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            bottomContentPadding = bottomClearance,
                            onSongClick = { song -> onSongClick(song, favoriteSongs) },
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

                HomeTab.PLAYLISTS -> {
                    PlaylistsView(
                        playlists = playlists,
                        bottomClearance = bottomClearance,
                        onCreatePlaylistClick = onCreatePlaylistClick,
                        onPlaylistClick = onPlaylistClick
                    )
                }

                HomeTab.RECENT -> {
                    if (recentlyPlayedSongs.isEmpty()) {
                        EmptyStateNotice("No recently played songs.\nPlay your favorite tracks to build history!")
                    } else {
                        SongListView(
                            songs = recentlyPlayedSongs,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            bottomContentPadding = bottomClearance,
                            onSongClick = { song -> onSongClick(song, recentlyPlayedSongs) },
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

                HomeTab.ARTISTS -> {
                    ArtistsView(
                        songs = songs,
                        bottomClearance = bottomClearance,
                        onArtistClick = { artistSongs ->
                            if (artistSongs.isNotEmpty()) {
                                onSongClick(artistSongs.first(), artistSongs)
                            }
                        }
                    )
                }

                HomeTab.ALBUMS -> {
                    AlbumsView(
                        songs = songs,
                        bottomClearance = bottomClearance,
                        onAlbumClick = { albumSongs ->
                            if (albumSongs.isNotEmpty()) {
                                onSongClick(albumSongs.first(), albumSongs)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistsView(
    playlists: List<PlaylistEntity>,
    bottomClearance: Dp,
    onCreatePlaylistClick: () -> Unit,
    onPlaylistClick: (PlaylistEntity) -> Unit
) {
    val palette = LocalHomiePalette.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .liquidGlassCard(shape = RoundedCornerShape(18.dp), borderColor = palette.primaryAccent.copy(alpha = 0.5f))
                    .clickable(onClick = onCreatePlaylistClick)
                    .padding(16.dp)
                    .testTag("create_playlist_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.primaryAccent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = palette.primaryAccent)
                }
                Column {
                    Text("Create New Playlist", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Curate your favorite tracks in a custom space", color = palette.textSecondary, fontSize = 12.sp)
                }
            }
        }

        if (playlists.isEmpty()) {
            item {
                EmptyStateNotice("No custom playlists yet.\nTap 'Create New Playlist' to get started!")
            }
        } else {
            items(playlists) { playlist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                        .clickable { onPlaylistClick(playlist) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("playlist_item_${playlist.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.secondaryAccent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.QueueMusic, contentDescription = null, tint = palette.secondaryAccent)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlist.name,
                            color = palette.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap to view and play songs",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistsView(
    songs: List<Song>,
    bottomClearance: Dp,
    onArtistClick: (List<Song>) -> Unit
) {
    val palette = LocalHomiePalette.current
    val artistGroups = remember(songs) {
        songs.groupBy { it.artist }.toList().sortedByDescending { it.second.size }
    }

    if (artistGroups.isEmpty()) {
        EmptyStateNotice("No artists found in library.")
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(artistGroups) { (artist, artistSongs) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                    .clickable { onArtistClick(artistSongs) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.primaryAccent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = palette.primaryAccent)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = artist, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(text = "${artistSongs.size} tracks", color = palette.textSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun AlbumsView(
    songs: List<Song>,
    bottomClearance: Dp,
    onAlbumClick: (List<Song>) -> Unit
) {
    val palette = LocalHomiePalette.current
    val albumGroups = remember(songs) {
        songs.groupBy { it.album }.toList().sortedByDescending { it.second.size }
    }

    if (albumGroups.isEmpty()) {
        EmptyStateNotice("No albums found in library.")
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(albumGroups) { (album, albumSongs) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .liquidGlassCard(shape = RoundedCornerShape(16.dp))
                    .clickable { onAlbumClick(albumSongs) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.secondaryAccent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Album, contentDescription = null, tint = palette.secondaryAccent)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = album, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(text = "${albumSongs.size} tracks", color = palette.textSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}
