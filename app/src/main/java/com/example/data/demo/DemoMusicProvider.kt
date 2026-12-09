package com.example.data.demo

import android.content.Context
import android.net.Uri
import com.example.data.prefs.HomiePreferences
import com.example.model.Song
import com.example.model.SongSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin

object DemoMusicProvider {

    suspend fun getOrGenerateDemoSongs(context: Context): List<Song> = withContext(Dispatchers.IO) {
        val demoDir = File(context.filesDir, "demo_tracks")
        if (!demoDir.exists()) demoDir.mkdirs()

        val deletedIds = HomiePreferences.getDeletedPresetIds(context)

        val trackConfigs = listOf(
            Triple("homie_track_1.wav", "Midnight Cyberpunk", "HOMIE Sound Lab"),
            Triple("homie_track_2.wav", "Electric Glass", "Atul Kumar"),
            Triple("homie_track_3.wav", "Neon Horizon", "HOMIE Beats")
        )

        val defaultArtUri = "android.resource://${context.packageName}/drawable/homie_default_art"

        trackConfigs.mapIndexedNotNull { index, (fileName, defaultTitle, artist) ->
            val songId = "homie_demo_$index"
            if (songId in deletedIds) {
                return@mapIndexedNotNull null
            }

            val savedUri = HomiePreferences.getPresetRenamedUri(context, songId)
            val savedTitle = HomiePreferences.getPresetRenamedTitle(context, songId)
            val customFile = savedUri?.let { runCatching { Uri.parse(it).path }.getOrNull() }?.let { File(it) }

            val targetFile = if (customFile != null && customFile.exists()) {
                customFile
            } else {
                File(demoDir, fileName)
            }

            if (!targetFile.exists() || targetFile.length() < 1000) {
                generateMelodicWav(
                    targetFile,
                    rootFreq = when (index) {
                        0 -> 220.0
                        1 -> 261.63
                        else -> 329.63
                    },
                    durationSec = 24
                )
            }

            Song(
                id = songId,
                title = savedTitle ?: defaultTitle,
                artist = artist,
                album = "HOMIE Studio Edition",
                durationMs = 24_000L,
                contentUri = Uri.fromFile(targetFile).toString(),
                albumArtUri = defaultArtUri,
                isFavorite = (index == 0),
                source = SongSource.HOMIE_PRESET,
                mimeType = "audio/wav"
            )
        }
    }

    private fun generateMelodicWav(file: File, rootFreq: Double, durationSec: Int) {
        val sampleRate = 44100
        val numSamples = sampleRate * durationSec
        val bytesPerSample = 2
        val channels = 2
        val dataSize = numSamples * channels * bytesPerSample

        FileOutputStream(file).use { fos ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray())
            header.putInt(36 + dataSize)
            header.put("WAVE".toByteArray())
            header.put("fmt ".toByteArray())
            header.putInt(16)
            header.putShort(1.toShort())
            header.putShort(channels.toShort())
            header.putInt(sampleRate)
            header.putInt(sampleRate * channels * bytesPerSample)
            header.putShort((channels * bytesPerSample).toShort())
            header.putShort(16.toShort())
            header.put("data".toByteArray())
            header.putInt(dataSize)
            fos.write(header.array())

            val buffer = ByteBuffer.allocate(channels * bytesPerSample).order(ByteOrder.LITTLE_ENDIAN)
            val baseScale = doubleArrayOf(rootFreq, rootFreq * 1.25, rootFreq * 1.5, rootFreq * 1.875)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val noteIdx = ((t * 2.0).toInt()) % baseScale.size
                val freq = baseScale[noteIdx]

                val beatTime = (t * 2.0) % 1.0
                val env = (1.0 - beatTime) * (1.0 - beatTime)

                val leftSample = (sin(2.0 * Math.PI * freq * t) * 0.45 * env +
                        sin(2.0 * Math.PI * (freq * 0.5) * t) * 0.35 +
                        sin(2.0 * Math.PI * (freq * 2.0) * t) * 0.15) * 26000.0

                val rightSample = (sin(2.0 * Math.PI * (freq * 1.005) * t) * 0.45 * env +
                        sin(2.0 * Math.PI * (freq * 0.5) * t) * 0.35 +
                        sin(2.0 * Math.PI * (freq * 2.003) * t) * 0.15) * 26000.0

                buffer.clear()
                buffer.putShort(leftSample.toInt().coerceIn(-32767, 32767).toShort())
                buffer.putShort(rightSample.toInt().coerceIn(-32767, 32767).toShort())
                fos.write(buffer.array())
            }
        }
    }
}
