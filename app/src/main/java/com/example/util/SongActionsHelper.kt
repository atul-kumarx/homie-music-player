package com.example.util

import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.data.prefs.HomiePreferences
import com.example.model.Song
import com.example.model.SongSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed class CallerTuneResult {
    data object Success : CallerTuneResult()
    data object NeedsWriteSettingsPermission : CallerTuneResult()
    data class Failure(val message: String) : CallerTuneResult()
}

sealed class SongRenameResult {
    data class Success(val updatedSong: Song) : SongRenameResult()
    data class NeedsSystemPermission(val intentSender: IntentSender) : SongRenameResult()
    data class Failure(val message: String) : SongRenameResult()
}

sealed class SongDeleteResult {
    data object Success : SongDeleteResult()
    data class NeedsSystemPermission(val intentSender: IntentSender) : SongDeleteResult()
    data class Failure(val message: String) : SongDeleteResult()
}

object SongActionsHelper {

    private const val SHARED_AUDIO_DIR = "shared_audio"

    fun canWriteSystemSettings(context: Context): Boolean {
        return Settings.System.canWrite(context)
    }

    fun createWriteSettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
    }

    suspend fun setAsCallerTune(context: Context, song: Song): CallerTuneResult = withContext(Dispatchers.IO) {
        if (!canWriteSystemSettings(context)) {
            return@withContext CallerTuneResult.NeedsWriteSettingsPermission
        }

        try {
            val songUri = song.parsedUri
            val ringtoneUri = if (song.source == SongSource.LOCAL_DEVICE && songUri.scheme == "content") {
                val directSuccess = runCatching {
                    RingtoneManager.setActualDefaultRingtoneUri(
                        context,
                        RingtoneManager.TYPE_RINGTONE,
                        songUri
                    )
                }.isSuccess

                if (directSuccess) {
                    return@withContext CallerTuneResult.Success
                }
                copySongIntoMediaStoreRingtones(context, song)
            } else {
                copySongIntoMediaStoreRingtones(context, song)
            }

            if (ringtoneUri == null) {
                return@withContext CallerTuneResult.Failure("Could not prepare audio file for Caller Tune")
            }

            RingtoneManager.setActualDefaultRingtoneUri(
                context,
                RingtoneManager.TYPE_RINGTONE,
                ringtoneUri
            )
            CallerTuneResult.Success
        } catch (e: SecurityException) {
            CallerTuneResult.NeedsWriteSettingsPermission
        } catch (e: Exception) {
            CallerTuneResult.Failure(e.localizedMessage ?: "Failed to set Caller Tune")
        }
    }

    private fun copySongIntoMediaStoreRingtones(context: Context, song: Song): Uri? {
        val resolver = context.contentResolver
        val ext = inferExtension(null, song)
        val sanitizedTitle = sanitizeFileName(song.title).ifBlank { "HOMIE_Ringtone" }
        val fileName = "$sanitizedTitle.$ext"
        val mimeType = song.mimeType ?: mimeTypeForExtension(ext)

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, song.title)
            put(MediaStore.Audio.Media.ARTIST, song.artist)
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
            put(MediaStore.Audio.Media.IS_RINGTONE, 1)
            put(MediaStore.Audio.Media.IS_MUSIC, 0)
            put(MediaStore.Audio.Media.IS_NOTIFICATION, 0)
            put(MediaStore.Audio.Media.IS_ALARM, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_RINGTONES}/HOMIE")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }

        val insertedUri = resolver.insert(collection, values) ?: return null
        return try {
            openSongInputStream(context, song)?.use { input ->
                resolver.openOutputStream(insertedUri)?.use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                } ?: throw IllegalStateException("Cannot open ringtone output stream")
            } ?: throw IllegalStateException("Cannot read source audio")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                resolver.update(insertedUri, doneValues, null, null)
            }
            insertedUri
        } catch (e: Exception) {
            runCatching { resolver.delete(insertedUri, null, null) }
            null
        }
    }

    suspend fun prepareShareableSongIntent(context: Context, song: Song): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceUri = song.parsedUri
            val shareUri = when (sourceUri.scheme) {
                "content" -> sourceUri
                "file" -> {
                    val sourcePath = sourceUri.path ?: throw IllegalStateException("Invalid song file path")
                    val sourceFile = File(sourcePath)
                    if (!sourceFile.exists() || !sourceFile.canRead()) {
                        throw IllegalStateException("Song file is missing or unreadable")
                    }
                    // Try FileProvider directly if inside demo_tracks, else copy to cache/shared_audio
                    val directProviderUri = runCatching {
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            sourceFile
                        )
                    }.getOrNull()

                    directProviderUri ?: run {
                        val shareDir = File(context.cacheDir, SHARED_AUDIO_DIR).apply {
                            if (!exists()) mkdirs()
                        }
                        val ext = inferExtension(sourceFile.name, song)
                        val dest = File(shareDir, "${sanitizeFileName(song.title)}.$ext")
                        sourceFile.inputStream().use { input ->
                            dest.outputStream().use { output ->
                                input.copyTo(output, bufferSize = 32 * 1024)
                            }
                        }
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            dest
                        )
                    }
                }
                else -> throw IllegalStateException("Unsupported URI scheme for sharing")
            }

            val mimeType = song.mimeType ?: mimeTypeForExtension(inferExtension(null, song))
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, song.title)
                putExtra(Intent.EXTRA_TEXT, "Listen to '${song.title}' by ${song.artist} (shared via HOMIE)")
                clipData = ClipData.newRawUri(song.title, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(sendIntent, "Share '${song.title}'").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }

            val resInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.queryIntentActivities(
                    sendIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.queryIntentActivities(sendIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resInfos.forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                runCatching {
                    context.grantUriPermission(pkg, shareUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }

            chooser
        }
    }

    suspend fun shareSong(context: Context, song: Song): Result<Unit> {
        return prepareShareableSongIntent(context, song).mapCatching { chooser ->
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
        }
    }

    suspend fun renameOriginalSong(
        context: Context,
        song: Song,
        rawNewTitle: String
    ): SongRenameResult = withContext(Dispatchers.IO) {
        val cleanedTitle = rawNewTitle.trim()
        if (cleanedTitle.isBlank()) {
            return@withContext SongRenameResult.Failure("Song name cannot be empty")
        }

        val uri = song.parsedUri
        when (song.source) {
            SongSource.HOMIE_PRESET -> {
                val path = uri.path ?: return@withContext SongRenameResult.Failure("Preset path unavailable")
                val oldFile = File(path)
                val ext = oldFile.extension.ifBlank { inferExtension(oldFile.name, song) }
                val newFileName = "${sanitizeFileName(cleanedTitle)}.$ext"
                val newFile = File(oldFile.parentFile ?: context.filesDir, newFileName)
                val targetFile = if (oldFile.exists() && oldFile.absolutePath != newFile.absolutePath) {
                    if (oldFile.renameTo(newFile)) newFile else oldFile
                } else {
                    oldFile
                }
                val newUri = Uri.fromFile(targetFile).toString()
                HomiePreferences.savePresetRename(context, song.id, cleanedTitle, newUri)
                SongRenameResult.Success(song.copy(title = cleanedTitle, contentUri = newUri))
            }

            SongSource.STORAGE_PICKER -> {
                try {
                    val currentDisplayName = queryDisplayName(context, uri)
                    val newDisplayName = buildRenamedDisplayName(currentDisplayName, song, cleanedTitle)
                    val renamedUri = DocumentsContract.renameDocument(context.contentResolver, uri, newDisplayName)
                    if (renamedUri != null) {
                        SongRenameResult.Success(
                            song.copy(title = cleanedTitle, contentUri = renamedUri.toString())
                        )
                    } else {
                        SongRenameResult.Failure("This storage folder does not support file renaming")
                    }
                } catch (e: Exception) {
                    SongRenameResult.Failure(e.localizedMessage ?: "Unable to rename imported audio file")
                }
            }

            SongSource.LOCAL_DEVICE -> {
                val resolver = context.contentResolver
                val currentDisplayName = queryDisplayName(context, uri)
                val newDisplayName = buildRenamedDisplayName(currentDisplayName, song, cleanedTitle)

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    // Legacy storage: rename physical File + MediaStore row
                    return@withContext renameLegacyMediaStoreSong(context, song, uri, cleanedTitle, newDisplayName)
                }

                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.TITLE, cleanedTitle)
                    put(MediaStore.Audio.Media.DISPLAY_NAME, newDisplayName)
                }

                try {
                    val updatedRows = resolver.update(uri, values, null, null)
                    if (updatedRows > 0) {
                        SongRenameResult.Success(song.copy(title = cleanedTitle))
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val pending = MediaStore.createWriteRequest(resolver, listOf(uri))
                        SongRenameResult.NeedsSystemPermission(pending.intentSender)
                    } else {
                        SongRenameResult.Failure("Unable to rename this audio file")
                    }
                } catch (e: SecurityException) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val pending = MediaStore.createWriteRequest(resolver, listOf(uri))
                        SongRenameResult.NeedsSystemPermission(pending.intentSender)
                    } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                        SongRenameResult.NeedsSystemPermission(e.userAction.actionIntent.intentSender)
                    } else {
                        SongRenameResult.Failure("Write permission required to rename original file")
                    }
                } catch (e: Exception) {
                    SongRenameResult.Failure(e.localizedMessage ?: "Failed to rename audio file")
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun renameLegacyMediaStoreSong(
        context: Context,
        song: Song,
        uri: Uri,
        cleanedTitle: String,
        newDisplayName: String
    ): SongRenameResult {
        val resolver = context.contentResolver
        var oldDataPath: String? = null
        runCatching {
            resolver.query(uri, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                    if (idx >= 0) oldDataPath = cursor.getString(idx)
                }
            }
        }

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, cleanedTitle)
            put(MediaStore.Audio.Media.DISPLAY_NAME, newDisplayName)
        }

        oldDataPath?.let { path ->
            val oldFile = File(path)
            val parent = oldFile.parentFile
            if (oldFile.exists() && parent != null) {
                val targetFile = File(parent, newDisplayName)
                if (oldFile.absolutePath == targetFile.absolutePath || oldFile.renameTo(targetFile)) {
                    values.put(MediaStore.Audio.Media.DATA, targetFile.absolutePath)
                }
            }
        }

        return try {
            val rows = resolver.update(uri, values, null, null)
            if (rows > 0) {
                oldDataPath?.let { path ->
                    val target = File(File(path).parentFile, newDisplayName)
                    if (target.exists()) {
                        MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), null, null)
                    }
                }
                SongRenameResult.Success(song.copy(title = cleanedTitle))
            } else {
                SongRenameResult.Failure("Unable to rename file on device storage")
            }
        } catch (e: Exception) {
            SongRenameResult.Failure(e.localizedMessage ?: "Failed to rename original file")
        }
    }

    suspend fun deleteOriginalSong(
        context: Context,
        song: Song
    ): SongDeleteResult = withContext(Dispatchers.IO) {
        val uri = song.parsedUri
        when (song.source) {
            SongSource.HOMIE_PRESET -> {
                runCatching {
                    uri.path?.let { File(it).delete() }
                }
                HomiePreferences.markPresetDeleted(context, song.id)
                SongDeleteResult.Success
            }

            SongSource.STORAGE_PICKER -> {
                try {
                    val deleted = DocumentsContract.deleteDocument(context.contentResolver, uri)
                    if (deleted) {
                        SongDeleteResult.Success
                    } else {
                        SongDeleteResult.Failure("Storage provider declined deleting this file")
                    }
                } catch (e: Exception) {
                    SongDeleteResult.Failure(e.localizedMessage ?: "Unable to delete imported audio file")
                }
            }

            SongSource.LOCAL_DEVICE -> {
                val resolver = context.contentResolver
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    return@withContext try {
                        val deletedRows = resolver.delete(uri, null, null)
                        if (deletedRows > 0) {
                            SongDeleteResult.Success
                        } else {
                            val pending = MediaStore.createDeleteRequest(resolver, listOf(uri))
                            SongDeleteResult.NeedsSystemPermission(pending.intentSender)
                        }
                    } catch (_: SecurityException) {
                        val pending = MediaStore.createDeleteRequest(resolver, listOf(uri))
                        SongDeleteResult.NeedsSystemPermission(pending.intentSender)
                    } catch (e: Exception) {
                        SongDeleteResult.Failure(e.localizedMessage ?: "Failed to delete audio file")
                    }
                }

                // API 24-29
                @Suppress("DEPRECATION")
                var legacyPath: String? = null
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    @Suppress("DEPRECATION")
                    runCatching {
                        resolver.query(uri, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val idx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                                if (idx >= 0) legacyPath = cursor.getString(idx)
                            }
                        }
                    }
                }

                try {
                    val deletedRows = resolver.delete(uri, null, null)
                    if (deletedRows > 0) {
                        legacyPath?.let { runCatching { File(it).delete() } }
                        SongDeleteResult.Success
                    } else {
                        SongDeleteResult.Failure("Unable to delete song from device storage")
                    }
                } catch (e: SecurityException) {
                    if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                        SongDeleteResult.NeedsSystemPermission(e.userAction.actionIntent.intentSender)
                    } else {
                        SongDeleteResult.Failure("Storage permission required to delete original file")
                    }
                } catch (e: Exception) {
                    SongDeleteResult.Failure(e.localizedMessage ?: "Failed to delete audio file")
                }
            }
        }
    }

    internal fun sanitizeFileName(rawName: String): String {
        return rawName
            .replace(Regex("[\\\\/:*?\"<>|]"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }

    internal fun buildRenamedDisplayName(
        currentDisplayName: String?,
        song: Song,
        newTitle: String
    ): String {
        val ext = inferExtension(currentDisplayName, song)
        val cleanBase = sanitizeFileName(newTitle).ifBlank { "Track" }
        return if (cleanBase.endsWith(".$ext", ignoreCase = true)) {
            cleanBase
        } else {
            "$cleanBase.$ext"
        }
    }

    private fun inferExtension(displayName: String?, song: Song): String {
        val fromDisplay = displayName?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.isNotBlank() && it.length <= 5 }
        if (fromDisplay != null) return fromDisplay

        val fromUri = song.contentUri.substringAfterLast('/', "").substringAfterLast('.', "").lowercase()
            .takeIf { it.isNotBlank() && it.length <= 5 && !it.contains('?') }
        if (fromUri != null) return fromUri

        return when {
            song.mimeType?.contains("flac", ignoreCase = true) == true -> "flac"
            song.mimeType?.contains("wav", ignoreCase = true) == true -> "wav"
            song.mimeType?.contains("mp4", ignoreCase = true) == true ||
                song.mimeType?.contains("m4a", ignoreCase = true) == true -> "m4a"
            song.mimeType?.contains("aac", ignoreCase = true) == true -> "aac"
            song.mimeType?.contains("ogg", ignoreCase = true) == true -> "ogg"
            song.mimeType?.contains("opus", ignoreCase = true) == true -> "opus"
            else -> "mp3"
        }
    }

    private fun mimeTypeForExtension(ext: String): String = when (ext.lowercase()) {
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        "m4a" -> "audio/mp4"
        "aac" -> "audio/aac"
        "ogg" -> "audio/ogg"
        "opus" -> "audio/opus"
        else -> "audio/mpeg"
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun openSongInputStream(context: Context, song: Song) = runCatching {
        val uri = song.parsedUri
        if (uri.scheme == "file") {
            val file = File(uri.path ?: return@runCatching null)
            if (file.exists()) file.inputStream() else null
        } else {
            context.contentResolver.openInputStream(uri)
        }
    }.getOrNull()
}
