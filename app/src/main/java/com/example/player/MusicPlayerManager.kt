package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.service.HomieMusicService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MusicPlayerManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _hasNextSong = MutableStateFlow(false)
    val hasNextSong: StateFlow<Boolean> = _hasNextSong.asStateFlow()

    private val _sleepTimerRemainingSec = MutableStateFlow<Int?>(null)
    val sleepTimerRemainingSec: StateFlow<Int?> = _sleepTimerRemainingSec.asStateFlow()

    private var sleepTimerJob: Job? = null
    private var progressJob: Job? = null
    private val songMap = mutableMapOf<String, Song>()

    var onSongPlayed: ((Song) -> Unit)? = null
    var onListeningTick: ((Song, Long) -> Unit)? = null

    init {
        initializeController()
        startProgressUpdater()
    }

    private fun initializeController() {
        val sessionToken = SessionToken(context, ComponentName(context, HomieMusicService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            try {
                mediaController = controllerFuture?.get()?.apply {
                    addListener(playerListener)
                    syncPlayerState(this)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            updatePosition()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePosition()
            mediaController?.let { controller ->
                _durationMs.value = if (controller.duration > 0) controller.duration else 0L
            }
            updateHasNextSong()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            updateHasNextSong()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaItem?.let { item ->
                val song = songMap[item.mediaId] ?: songFromMediaItem(item)
                _currentSong.value = song
                val idx = mediaController?.currentMediaItemIndex ?: -1
                _currentIndex.value = idx
                onSongPlayed?.invoke(song)
            } ?: run {
                _currentSong.value = null
                _currentIndex.value = -1
            }
            updatePosition()
            updateHasNextSong()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _isShuffle.value = shuffleModeEnabled
            updateHasNextSong()
        }

        override fun onRepeatModeChanged(repeatModeVal: Int) {
            _repeatMode.value = when (repeatModeVal) {
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                else -> RepeatMode.OFF
            }
            updateHasNextSong()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _playbackSpeed.value = playbackParameters.speed
        }
    }

    private fun syncPlayerState(controller: MediaController) {
        _isPlaying.value = controller.isPlaying
        _isShuffle.value = controller.shuffleModeEnabled
        _repeatMode.value = when (controller.repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            else -> RepeatMode.OFF
        }
        _playbackSpeed.value = controller.playbackParameters.speed
        _durationMs.value = if (controller.duration > 0) controller.duration else 0L
        _currentPositionMs.value = controller.currentPosition.coerceAtLeast(0L)

        controller.currentMediaItem?.let { item ->
            val song = songMap[item.mediaId] ?: songFromMediaItem(item)
            _currentSong.value = song
            _currentIndex.value = controller.currentMediaItemIndex
        }
        updateHasNextSong()
    }

    private fun updateHasNextSong() {
        val controller = mediaController
        val currentQueue = _queue.value
        val idx = _currentIndex.value
        val hasNext = when {
            currentQueue.size <= 1 -> false
            controller != null -> controller.hasNextMediaItem()
            else -> computeHasNextSong(currentQueue.size, idx, _repeatMode.value)
        }
        _hasNextSong.value = hasNext
    }

    private fun updatePosition() {
        mediaController?.let {
            _currentPositionMs.value = it.currentPosition.coerceAtLeast(0L)
            _durationMs.value = if (it.duration > 0) it.duration else 0L
        }
    }

    private fun startProgressUpdater() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var lastTickMs = System.currentTimeMillis()
            while (isActive) {
                val now = System.currentTimeMillis()
                val elapsed = (now - lastTickMs).coerceIn(0L, 2000L)
                lastTickMs = now
                if (_isPlaying.value) {
                    updatePosition()
                    _currentSong.value?.let { activeSong ->
                        if (elapsed > 0L) {
                            onListeningTick?.invoke(activeSong, elapsed)
                        }
                    }
                }
                delay(400)
            }
        }
    }

    fun playSong(song: Song, newQueue: List<Song> = listOf(song)) {
        val controller = mediaController ?: return
        newQueue.forEach { songMap[it.id] = it }
        _queue.value = newQueue

        val mediaItems = newQueue.map { item ->
            MediaItem.Builder()
                .setMediaId(item.id)
                .setUri(Uri.parse(item.contentUri))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(item.title)
                        .setArtist(item.artist)
                        .setAlbumTitle(item.album)
                        .setArtworkUri(item.albumArtUri?.let { Uri.parse(it) })
                        .build()
                )
                .build()
        }

        val targetIndex = newQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        controller.setMediaItems(mediaItems, targetIndex, 0L)
        controller.prepare()
        controller.play()

        _currentSong.value = song
        _currentIndex.value = targetIndex
        updateHasNextSong()
        onSongPlayed?.invoke(song)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && _currentSong.value != null) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _currentPositionMs.value = positionMs
    }

    fun skipToNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        }
    }

    fun skipToPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        val newShuffle = !controller.shuffleModeEnabled
        controller.shuffleModeEnabled = newShuffle
        _isShuffle.value = newShuffle
        updateHasNextSong()
    }

    fun toggleRepeat() {
        val controller = mediaController ?: return
        val nextMode = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        val exoMode = when (nextMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        controller.repeatMode = exoMode
        _repeatMode.value = nextMode
        updateHasNextSong()
    }

    fun setPlaybackSpeed(speed: Float) {
        val controller = mediaController ?: return
        controller.setPlaybackSpeed(speed)
        _playbackSpeed.value = speed
    }

    fun addToQueue(song: Song) {
        val controller = mediaController ?: return
        songMap[song.id] = song
        val updated = _queue.value.toMutableList().apply { add(song) }
        _queue.value = updated

        val mediaItem = MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(Uri.parse(song.contentUri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.albumArtUri?.let { Uri.parse(it) })
                    .build()
            )
            .build()
        controller.addMediaItem(mediaItem)
        updateHasNextSong()
    }

    fun playQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekTo(index, 0L)
            controller.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.removeMediaItem(index)
            val updated = _queue.value.toMutableList().apply {
                if (index < size) removeAt(index)
            }
            _queue.value = updated
            if (updated.isEmpty()) {
                _currentSong.value = null
                _currentIndex.value = -1
            } else {
                _currentIndex.value = controller.currentMediaItemIndex
            }
            updateHasNextSong()
        }
    }

    fun updateSongInQueue(updatedSong: Song) {
        songMap[updatedSong.id] = updatedSong
        _queue.value = _queue.value.map { if (it.id == updatedSong.id) updatedSong else it }
        if (_currentSong.value?.id == updatedSong.id) {
            _currentSong.value = updatedSong
        }
    }

    fun removeSongById(songId: String) {
        val controller = mediaController
        val currentQueue = _queue.value.toMutableList()
        for (i in currentQueue.indices.reversed()) {
            if (currentQueue[i].id == songId) {
                if (controller != null && i < controller.mediaItemCount) {
                    controller.removeMediaItem(i)
                }
                currentQueue.removeAt(i)
            }
        }
        _queue.value = currentQueue
        if (currentQueue.isEmpty()) {
            _currentSong.value = null
            _currentIndex.value = -1
        } else if (controller != null) {
            _currentIndex.value = controller.currentMediaItemIndex
        }
        updateHasNextSong()
    }

    fun clearQueue() {
        val controller = mediaController ?: return
        controller.clearMediaItems()
        _queue.value = emptyList()
        _currentSong.value = null
        _currentIndex.value = -1
        updateHasNextSong()
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerRemainingSec.value = null
            return
        }

        var remainingSeconds = minutes * 60
        _sleepTimerRemainingSec.value = remainingSeconds

        sleepTimerJob = scope.launch {
            while (remainingSeconds > 0 && isActive) {
                delay(1000)
                remainingSeconds--
                _sleepTimerRemainingSec.value = remainingSeconds
            }
            mediaController?.pause()
            _sleepTimerRemainingSec.value = null
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _sleepTimerRemainingSec.value = null
    }

    private fun songFromMediaItem(item: MediaItem): Song {
        val meta = item.mediaMetadata
        return Song(
            id = item.mediaId,
            title = meta.title?.toString() ?: "Unknown Title",
            artist = meta.artist?.toString() ?: "Unknown Artist",
            album = meta.albumTitle?.toString() ?: "Unknown Album",
            durationMs = 0L,
            contentUri = item.requestMetadata.mediaUri?.toString() ?: "",
            albumArtUri = meta.artworkUri?.toString()
        )
    }

    fun release() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
    }

    companion object {
        fun computeHasNextSong(
            queueSize: Int,
            currentIndex: Int,
            repeatMode: RepeatMode
        ): Boolean {
            if (queueSize <= 1) return false
            if (repeatMode == RepeatMode.ALL) return true
            return currentIndex in 0 until (queueSize - 1)
        }
    }
}
