package com.example.model

import android.net.Uri

enum class SongSource {
    LOCAL_DEVICE,
    STORAGE_PICKER,
    HOMIE_PRESET
}

data class Song(
    val id: String,
    val title: String,
    val artist: String = "Unknown Artist",
    val album: String = "Unknown Album",
    val durationMs: Long = 0L,
    val contentUri: String,
    val albumArtUri: String? = null,
    val isFavorite: Boolean = false,
    val dateAdded: Long = System.currentTimeMillis(),
    val source: SongSource = SongSource.LOCAL_DEVICE,
    val mimeType: String? = null,
    val sizeBytes: Long = 0L,
    val folderName: String? = null,
    val trackNumber: Int = 0,
    val albumId: Long = 0L
) {
    val durationFormatted: String
        get() {
            if (durationMs <= 0) return "--:--"
            val totalSeconds = durationMs / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return "%d:%02d".format(minutes, seconds)
        }

    val formatLabel: String?
        get() = when {
            mimeType == null -> null
            mimeType.contains("mpeg", ignoreCase = true) || mimeType.contains("mp3", ignoreCase = true) -> "MP3"
            mimeType.contains("flac", ignoreCase = true) -> "FLAC"
            mimeType.contains("wav", ignoreCase = true) -> "WAV"
            mimeType.contains("aac", ignoreCase = true) -> "AAC"
            mimeType.contains("mp4", ignoreCase = true) || mimeType.contains("m4a", ignoreCase = true) -> "M4A"
            mimeType.contains("ogg", ignoreCase = true) -> "OGG"
            mimeType.contains("opus", ignoreCase = true) -> "OPUS"
            else -> mimeType.substringAfterLast('/').uppercase().take(6).takeIf { it.isNotBlank() }
        }

    val parsedUri: Uri
        get() = Uri.parse(contentUri)
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}
