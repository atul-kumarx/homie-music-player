package com.example.data.scanner

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.model.Song
import com.example.model.SongSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class MediaScanResult(
    val songs: List<Song>,
    val scannedRows: Int,
    val skippedRows: Int,
    val scanDurationMs: Long
)

data class EmbeddedAudioMetadata(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val durationMs: Long? = null,
    val trackNumber: Int? = null,
    val albumArtUri: String? = null
)

object LocalMusicScanner {

    private val ALBUM_ART_CONTENT_URI: Uri = Uri.parse("content://media/external/audio/albumart")

    private val SUPPORTED_MIME_TYPES = arrayOf(
        "audio/mpeg",
        "audio/mp3",
        "audio/wav",
        "audio/x-wav",
        "audio/wave",
        "audio/flac",
        "audio/x-flac",
        "audio/aac",
        "audio/aac-adts",
        "audio/mp4",
        "audio/x-m4a",
        "audio/ogg",
        "application/ogg",
        "audio/opus"
    )

    private val SUPPORTED_EXTENSIONS = setOf("mp3", "wav", "flac", "aac", "m4a", "ogg", "opus")

    private val GENERIC_RAW_FILENAME_REGEX = Regex(
        pattern = "^(audio|aud|song|track|rec|recording|voice|vn|ptt|vid|clip|sound|music|file|media|whatsapp[\\s_-]*audio|new[\\s_-]*recording|unknown)[\\s_-]*\\d+.*$",
        option = RegexOption.IGNORE_CASE
    )
    private val NUMERIC_CODE_REGEX = Regex("^\\d{3,}([\\s_-]+\\d+)*$")
    private val WA_FILENAME_REGEX = Regex("^AUD-\\d{6,}-WA\\d+.*$", RegexOption.IGNORE_CASE)
    private val LEADING_TRACK_NUM_REGEX = Regex("^\\s*(?:\\[?\\d{1,3}\\]?\\s*[-._)]\\s*)")
    private val JUNK_BRACKET_REGEX = Regex(
        pattern = "\\s*[\\[\\(][^\\]\\)]*(?:kbps|official|lyric|lyrics|audio|video|hd|hq|4k|full\\s*song|mp3|flac|pagalworld|djpunjab|mr-jatt|pendujatt|songs\\.pk|y2mate|yt1s|download|ringtone)[^\\]\\)]*[\\]\\)]",
        option = RegexOption.IGNORE_CASE
    )
    private val JUNK_SUFFIX_REGEX = Regex(
        pattern = "(?:[\\s_-]+(?:\\d{2,3}\\s*kbps|pagalworld(?:\\.com)?|djpunjab|mr-jatt|songs\\.pk|yt1s|y2mate))+$",
        option = RegexOption.IGNORE_CASE
    )
    private val FILE_EXTENSION_REGEX = Regex("\\.(mp3|wav|flac|aac|m4a|ogg|opus)$", RegexOption.IGNORE_CASE)

    fun defaultAudioCollectionUri(sdkInt: Int = Build.VERSION.SDK_INT): Uri {
        return if (sdkInt >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
    }

    suspend fun scanMediaStoreSongs(context: Context): List<Song> {
        return scanMediaStoreWithStats(context).songs
    }

    /**
     * Nudges Android's MediaScanner to index recently downloaded/copied audio files
     * in common public directories (Music, Download) so ContentResolver sees them immediately.
     */
    fun triggerPublicDirectoryMediaScan(context: Context) {
        runCatching {
            val dirs = listOfNotNull(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            ).filter { it.exists() && it.isDirectory && it.canRead() }

            val audioPaths = dirs.flatMap { dir ->
                dir.listFiles()
                    ?.asSequence()
                    ?.filter { it.isFile && it.extension.lowercase() in SUPPORTED_EXTENSIONS }
                    ?.take(40)
                    ?.map { it.absolutePath }
                    ?.toList()
                    .orEmpty()
            }.toTypedArray()

            if (audioPaths.isNotEmpty()) {
                MediaScannerConnection.scanFile(context.applicationContext, audioPaths, null, null)
            }
        }
    }

    suspend fun scanMediaStoreWithStats(
        context: Context,
        contentResolver: ContentResolver = context.contentResolver,
        collectionUri: Uri = defaultAudioCollectionUri(),
        sdkInt: Int = Build.VERSION.SDK_INT,
        metadataExtractor: (Uri, String, Boolean) -> EmbeddedAudioMetadata? = { uri, songId, needArt ->
            extractEmbeddedMetadata(context, uri, songId, needArt)
        }
    ): MediaScanResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val songList = mutableListOf<Song>()
        var scannedRows = 0
        var skippedRows = 0

        val projection = buildProjection(sdkInt)
        val (selection, selectionArgs) = buildSelectionAndArgs(sdkInt)
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        try {
            contentResolver.query(collectionUri, projection, selection, selectionArgs, sortOrder)
                ?.use { cursor ->
                    val cols = CursorColumns.from(cursor, sdkInt)

                    while (cursor.moveToNext()) {
                        scannedRows++
                        val song = parseRow(
                            cursor = cursor,
                            cols = cols,
                            collectionUri = collectionUri,
                            metadataExtractor = metadataExtractor
                        )
                        if (song != null) {
                            songList.add(song)
                        } else {
                            skippedRows++
                        }
                    }
                }
        } catch (e: SecurityException) {
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val elapsed = (System.currentTimeMillis() - startTime).coerceAtLeast(0L)
        MediaScanResult(
            songs = songList,
            scannedRows = scannedRows,
            skippedRows = skippedRows,
            scanDurationMs = elapsed
        )
    }

    fun observeAudioLibraryChanges(context: Context): Flow<Unit> = callbackFlow {
        val contentResolver = context.contentResolver
        val handler = Handler(Looper.getMainLooper())
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }

            override fun onChange(selfChange: Boolean, uri: Uri?) {
                trySend(Unit)
            }
        }

        val urisToObserve = buildList {
            add(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val volumeExternalUri = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                if (volumeExternalUri != MediaStore.Audio.Media.EXTERNAL_CONTENT_URI) {
                    add(volumeExternalUri)
                }
            }
        }

        urisToObserve.forEach { uri ->
            runCatching {
                contentResolver.registerContentObserver(uri, true, observer)
            }
        }

        awaitClose {
            runCatching {
                contentResolver.unregisterContentObserver(observer)
            }
        }
    }

    private fun buildProjection(sdkInt: Int): Array<String> {
        val columns = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.IS_MUSIC,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_ALARM,
            MediaStore.Audio.Media.IS_NOTIFICATION
        )

        if (sdkInt >= Build.VERSION_CODES.Q) {
            columns.add(MediaStore.Audio.Media.RELATIVE_PATH)
            columns.add(MediaStore.Audio.Media.IS_PENDING)
        } else {
            @Suppress("DEPRECATION")
            columns.add(MediaStore.Audio.Media.DATA)
        }
        return columns.toTypedArray()
    }

    private fun buildSelectionAndArgs(sdkInt: Int): Pair<String, Array<String>> {
        val mimePlaceholders = SUPPORTED_MIME_TYPES.joinToString(",") { "?" }
        val baseSelection = buildString {
            append("(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} IN ($mimePlaceholders))")
            append(" AND ${MediaStore.Audio.Media.IS_RINGTONE} = 0")
            append(" AND ${MediaStore.Audio.Media.IS_ALARM} = 0")
            append(" AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0")
            if (sdkInt >= Build.VERSION_CODES.Q) {
                append(" AND ${MediaStore.Audio.Media.IS_PENDING} = 0")
            }
        }
        return baseSelection to SUPPORTED_MIME_TYPES
    }

    private fun parseRow(
        cursor: Cursor,
        cols: CursorColumns,
        collectionUri: Uri,
        metadataExtractor: (Uri, String, Boolean) -> EmbeddedAudioMetadata?
    ): Song? {
        if (cols.id < 0) return null
        val id = cursor.getLong(cols.id)
        if (id <= 0L) return null

        // Safety checks for non-music system tones
        val isRingtone = cols.isRingtone.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0
        val isAlarm = cols.isAlarm.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0
        val isNotification = cols.isNotification.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0
        if (isRingtone != 0 || isAlarm != 0 || isNotification != 0) {
            return null
        }

        val mimeType = cols.mimeType.takeIf { it >= 0 }?.let { cursor.getString(it) }
        val displayName = cols.displayName.takeIf { it >= 0 }?.let { cursor.getString(it) }
        val sizeBytes = cols.size.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: -1L
        val duration = cols.duration.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L

        if (sizeBytes == 0L && duration <= 0L) {
            return null
        }

        if (!isSupportedAudio(mimeType, displayName, cols.isMusic.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 1)) {
            return null
        }

        val songId = "mediastore_$id"
        val parsedContentUri = ContentUris.withAppendedId(collectionUri, id)
        val rawTitle = cols.title.takeIf { it >= 0 }?.let { cursor.getString(it) }
        val rawArtist = cols.artist.takeIf { it >= 0 }?.let { cursor.getString(it) }
        val rawAlbum = cols.album.takeIf { it >= 0 }?.let { cursor.getString(it) }

        val albumId = cols.albumId.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
        val mediaStoreArtUri = if (albumId > 0L) {
            ContentUris.withAppendedId(ALBUM_ART_CONTENT_URI, albumId).toString()
        } else {
            null
        }

        // Probe embedded ID3/MP4/Vorbis metadata if MediaStore title looks like a raw/generic filename
        // (e.g. "audio9090", "AUD-2024...-WA001") or if artist/album/duration is missing.
        val needsProbe = shouldProbeEmbeddedMetadata(
            rawTitle = rawTitle,
            displayName = displayName,
            rawArtist = rawArtist,
            rawAlbum = rawAlbum,
            durationMs = duration
        )
        val embedded = if (needsProbe) {
            metadataExtractor(parsedContentUri, songId, mediaStoreArtUri == null)
        } else {
            null
        }

        val resolved = resolveTitleArtistAlbum(
            embeddedTitle = embedded?.title,
            embeddedArtist = embedded?.artist,
            embeddedAlbum = embedded?.album,
            mediaStoreTitle = rawTitle,
            mediaStoreArtist = rawArtist,
            mediaStoreAlbum = rawAlbum,
            displayName = displayName,
            fallbackLabel = "Track $id"
        )

        val resolvedDuration = when {
            duration > 0L -> duration
            (embedded?.durationMs ?: 0L) > 0L -> embedded!!.durationMs!!
            else -> 0L
        }

        val rawDateAdded = cols.dateAdded.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
        val normalizedDateAdded = when {
            rawDateAdded <= 0L -> System.currentTimeMillis()
            rawDateAdded < 10_000_000_000L -> rawDateAdded * 1000L
            else -> rawDateAdded
        }

        val trackNumber = (cols.track.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0)
            .takeIf { it > 0 } ?: (embedded?.trackNumber ?: 0)

        val relativePath = cols.relativePath.takeIf { it >= 0 }?.let { cursor.getString(it) }
        val legacyDataPath = cols.data.takeIf { it >= 0 }?.let { cursor.getString(it) }
        val folderName = extractFolderName(relativePath, legacyDataPath)

        return Song(
            id = songId,
            title = resolved.title,
            artist = resolved.artist,
            album = resolved.album,
            durationMs = resolvedDuration.coerceAtLeast(0L),
            contentUri = parsedContentUri.toString(),
            albumArtUri = mediaStoreArtUri ?: embedded?.albumArtUri,
            dateAdded = normalizedDateAdded,
            source = SongSource.LOCAL_DEVICE,
            mimeType = mimeType,
            sizeBytes = sizeBytes.coerceAtLeast(0L),
            folderName = folderName,
            trackNumber = trackNumber,
            albumId = albumId
        )
    }

    internal data class ResolvedMetadata(
        val title: String,
        val artist: String,
        val album: String
    )

    internal fun shouldProbeEmbeddedMetadata(
        rawTitle: String?,
        displayName: String?,
        rawArtist: String?,
        rawAlbum: String?,
        durationMs: Long
    ): Boolean {
        if (isRawOrGenericTitle(rawTitle, displayName)) return true
        if (isUnknownValue(rawArtist)) return true
        if (isUnknownValue(rawAlbum)) return true
        if (durationMs <= 0L) return true
        return false
    }

    internal fun isUnknownValue(value: String?): Boolean {
        if (value.isNullOrBlank()) return true
        val trimmed = value.trim()
        return trimmed.equals("<unknown>", ignoreCase = true) ||
            trimmed.equals("unknown", ignoreCase = true) ||
            trimmed.equals("unknown artist", ignoreCase = true) ||
            trimmed.equals("unknown album", ignoreCase = true)
    }

    internal fun isPlaceholderCodeTitle(rawTitle: String?): Boolean {
        if (isUnknownValue(rawTitle)) return true
        val trimmed = FILE_EXTENSION_REGEX.replace(rawTitle!!.trim(), "").trim()
        if (trimmed.isBlank()) return true
        if (WA_FILENAME_REGEX.matches(trimmed)) return true
        if (GENERIC_RAW_FILENAME_REGEX.matches(trimmed)) return true
        if (NUMERIC_CODE_REGEX.matches(trimmed)) return true
        return false
    }

    internal fun isRawOrGenericTitle(rawTitle: String?, displayName: String?): Boolean {
        if (isPlaceholderCodeTitle(rawTitle)) return true
        val trimmed = rawTitle!!.trim()
        val displayBase = displayName?.substringBeforeLast('.')?.trim()
        if (!displayBase.isNullOrBlank() && trimmed.equals(displayBase, ignoreCase = true)) {
            return true
        }
        if (!displayName.isNullOrBlank() && trimmed.equals(displayName.trim(), ignoreCase = true)) {
            return true
        }
        if (FILE_EXTENSION_REGEX.containsMatchIn(trimmed)) return true
        if (trimmed.contains('_')) return true
        return false
    }

    internal fun resolveTitleArtistAlbum(
        embeddedTitle: String?,
        embeddedArtist: String?,
        embeddedAlbum: String?,
        mediaStoreTitle: String?,
        mediaStoreArtist: String?,
        mediaStoreAlbum: String?,
        displayName: String?,
        fallbackLabel: String
    ): ResolvedMetadata {
        // 1. Prefer real non-generic embedded ID3/MP4/FLAC title first
        val validEmbeddedTitle = embeddedTitle?.trim()?.takeIf { !isUnknownValue(it) }
        val validMediaStoreTitle = mediaStoreTitle?.trim()?.takeIf { !isUnknownValue(it) }
        val cleanDisplayBase = displayName?.substringBeforeLast('.')?.trim()?.takeIf { it.isNotBlank() }

        var chosenArtist = when {
            !isUnknownValue(embeddedArtist) -> embeddedArtist!!.trim()
            !isUnknownValue(mediaStoreArtist) -> mediaStoreArtist!!.trim()
            else -> null
        }

        val chosenAlbum = when {
            !isUnknownValue(embeddedAlbum) -> embeddedAlbum!!.trim()
            !isUnknownValue(mediaStoreAlbum) -> mediaStoreAlbum!!.trim()
            else -> "Unknown Album"
        }

        val candidateTitle = when {
            validEmbeddedTitle != null && !isRawOrGenericTitle(validEmbeddedTitle, displayName) -> validEmbeddedTitle
            validMediaStoreTitle != null && !isRawOrGenericTitle(validMediaStoreTitle, displayName) -> validMediaStoreTitle
            validEmbeddedTitle != null && !isPlaceholderCodeTitle(validEmbeddedTitle) -> validEmbeddedTitle
            validMediaStoreTitle != null && !isPlaceholderCodeTitle(validMediaStoreTitle) -> validMediaStoreTitle
            cleanDisplayBase != null && !isPlaceholderCodeTitle(cleanDisplayBase) -> cleanDisplayBase
            validEmbeddedTitle != null -> validEmbeddedTitle
            validMediaStoreTitle != null -> validMediaStoreTitle
            cleanDisplayBase != null -> cleanDisplayBase
            else -> fallbackLabel
        }

        var cleanedTitle = cleanDisplayTitle(candidateTitle)

        // Attempt to split "Artist - Song Title" when artist is still unknown
        if (chosenArtist == null && cleanedTitle.contains(" - ")) {
            val parts = cleanedTitle.split(" - ", limit = 2)
            val possibleArtist = parts[0].trim()
            val possibleTitle = parts[1].trim()
            if (possibleArtist.isNotBlank() &&
                possibleTitle.isNotBlank() &&
                !NUMERIC_CODE_REGEX.matches(possibleArtist) &&
                !possibleArtist.equals("AUD", ignoreCase = true)
            ) {
                chosenArtist = possibleArtist
                cleanedTitle = possibleTitle
            }
        }

        // If title is still purely raw/numeric like "audio9090" or "AUD 20240501 WA0001",
        // format it cleanly or use album name if album holds the real name
        if ((GENERIC_RAW_FILENAME_REGEX.matches(cleanedTitle) ||
                WA_FILENAME_REGEX.matches(cleanedTitle) ||
                NUMERIC_CODE_REGEX.matches(cleanedTitle)) &&
            chosenAlbum != "Unknown Album" &&
            !isRawOrGenericTitle(chosenAlbum, displayName)
        ) {
            cleanedTitle = "$chosenAlbum ($cleanedTitle)"
        }

        val finalTitle = cleanedTitle.ifBlank { fallbackLabel }
        val finalArtist = chosenArtist ?: "Unknown Artist"

        return ResolvedMetadata(
            title = finalTitle,
            artist = finalArtist,
            album = chosenAlbum
        )
    }

    internal fun cleanDisplayTitle(raw: String): String {
        var text = raw.trim()
        text = FILE_EXTENSION_REGEX.replace(text, "")
        text = JUNK_BRACKET_REGEX.replace(text, "")
        text = JUNK_SUFFIX_REGEX.replace(text, "")
        text = LEADING_TRACK_NUM_REGEX.replace(text, "")
        text = text.replace('_', ' ')
        text = text.replace(Regex("\\s{2,}"), " ").trim()

        // Title-case all-lowercase filename words (while preserving intentional casing like ID3 tags)
        if (text.isNotBlank() && text == text.lowercase() && text.any { it.isLetter() }) {
            text = text.split(' ').joinToString(" ") { word ->
                word.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                }
            }
        }
        return text
    }

    private fun extractEmbeddedMetadata(
        context: Context,
        uri: Uri,
        songId: String,
        extractArtwork: Boolean
    ): EmbeddedAudioMetadata? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { !isUnknownValue(it) }
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                    ?.takeIf { !isUnknownValue(it) }
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_AUTHOR)
                    ?.takeIf { !isUnknownValue(it) }
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COMPOSER)
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
            val trackNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore('/')
                ?.trim()
                ?.toIntOrNull()

            var albumArtUri: String? = null
            if (extractArtwork) {
                val pictureBytes = retriever.embeddedPicture
                if (pictureBytes != null && pictureBytes.isNotEmpty()) {
                    val artFile = File(context.cacheDir, "art_$songId.jpg")
                    FileOutputStream(artFile).use { fos ->
                        fos.write(pictureBytes)
                    }
                    albumArtUri = Uri.fromFile(artFile).toString()
                }
            }

            EmbeddedAudioMetadata(
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                trackNumber = trackNumber,
                albumArtUri = albumArtUri
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun isSupportedAudio(mimeType: String?, displayName: String?, isMusic: Int): Boolean {
        if (isMusic != 0) return true
        if (!mimeType.isNullOrBlank()) {
            if (mimeType.startsWith("audio/", ignoreCase = true) ||
                mimeType.equals("application/ogg", ignoreCase = true)
            ) {
                return true
            }
        }
        val ext = displayName?.substringAfterLast('.', "")?.lowercase()
        return ext != null && ext in SUPPORTED_EXTENSIONS
    }

    private fun extractFolderName(relativePath: String?, dataPath: String?): String? {
        if (!relativePath.isNullOrBlank()) {
            val cleaned = relativePath.trimEnd('/')
            val folder = cleaned.substringAfterLast('/', cleaned)
            if (folder.isNotBlank()) return folder
        }
        if (!dataPath.isNullOrBlank()) {
            val parent = File(dataPath).parentFile?.name
            if (!parent.isNullOrBlank()) return parent
        }
        return null
    }

    suspend fun parseSongFromUri(context: Context, uri: Uri): Song? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        runCatching {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        var displayName: String? = null
        var sizeBytes = 0L
        runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }

        val mimeType = runCatching { resolver.getType(uri) }.getOrNull()
        val songId = "saf_${uri.toString().hashCode()}"
        val embedded = extractEmbeddedMetadata(context, uri, songId, extractArtwork = true)

        val fallbackName = displayName?.substringBeforeLast('.')
            ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
            ?: "Imported Track"

        val resolved = resolveTitleArtistAlbum(
            embeddedTitle = embedded?.title,
            embeddedArtist = embedded?.artist,
            embeddedAlbum = embedded?.album ?: "Local Import",
            mediaStoreTitle = null,
            mediaStoreArtist = null,
            mediaStoreAlbum = "Local Import",
            displayName = displayName ?: fallbackName,
            fallbackLabel = "Imported Track"
        )

        Song(
            id = songId,
            title = resolved.title,
            artist = resolved.artist,
            album = resolved.album,
            durationMs = (embedded?.durationMs ?: 0L).coerceAtLeast(0L),
            contentUri = uri.toString(),
            albumArtUri = embedded?.albumArtUri,
            source = SongSource.STORAGE_PICKER,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            trackNumber = embedded?.trackNumber ?: 0
        )
    }

    private data class CursorColumns(
        val id: Int,
        val title: Int,
        val displayName: Int,
        val artist: Int,
        val album: Int,
        val albumId: Int,
        val duration: Int,
        val dateAdded: Int,
        val mimeType: Int,
        val size: Int,
        val track: Int,
        val isMusic: Int,
        val isRingtone: Int,
        val isAlarm: Int,
        val isNotification: Int,
        val relativePath: Int,
        val data: Int
    ) {
        companion object {
            fun from(cursor: Cursor, sdkInt: Int): CursorColumns = CursorColumns(
                id = cursor.getColumnIndex(MediaStore.Audio.Media._ID),
                title = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE),
                displayName = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME),
                artist = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST),
                album = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM),
                albumId = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID),
                duration = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION),
                dateAdded = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED),
                mimeType = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE),
                size = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE),
                track = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK),
                isMusic = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC),
                isRingtone = cursor.getColumnIndex(MediaStore.Audio.Media.IS_RINGTONE),
                isAlarm = cursor.getColumnIndex(MediaStore.Audio.Media.IS_ALARM),
                isNotification = cursor.getColumnIndex(MediaStore.Audio.Media.IS_NOTIFICATION),
                relativePath = if (sdkInt >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1,
                data = @Suppress("DEPRECATION") cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            )
        }
    }
}
