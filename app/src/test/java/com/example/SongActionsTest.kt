package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.HomieDatabase
import com.example.data.db.IndexedSongEntity
import com.example.data.demo.DemoMusicProvider
import com.example.data.repository.MusicRepository
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.model.SongSource
import com.example.player.MusicPlayerManager
import com.example.util.SongActionsHelper
import com.example.util.SongDeleteResult
import com.example.util.SongRenameResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SongActionsTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        clearFileProviderCache()
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("homie_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        File(context.filesDir, "demo_tracks").deleteRecursively()
        File(context.cacheDir, "shared_audio").deleteRecursively()
    }

    private fun clearFileProviderCache() {
        androidx.core.content.FileProvider::class.java.declaredFields
            .filter { java.lang.reflect.Modifier.isStatic(it.modifiers) }
            .forEach { field ->
                runCatching {
                    field.isAccessible = true
                    (field.get(null) as? MutableMap<*, *>)?.clear()
                }
            }
    }

    @Test
    fun `sanitizeFileName removes illegal filesystem characters cleanly`() {
        assertEquals(
            "Kesariya Live 2026",
            SongActionsHelper.sanitizeFileName("Kesariya: <Live> / 2026? *\"")
        )
        assertEquals(
            "My Track",
            SongActionsHelper.sanitizeFileName("   My   Track  ")
        )
    }

    @Test
    fun `buildRenamedDisplayName preserves original extension and avoids duplicates`() {
        val flacSong = Song(
            id = "s1",
            title = "audio9090",
            artist = "Artist",
            album = "Album",
            durationMs = 120_000L,
            contentUri = "content://media/external/audio/media/1",
            mimeType = "audio/flac"
        )
        assertEquals(
            "Acoustic Session.flac",
            SongActionsHelper.buildRenamedDisplayName("audio9090.flac", flacSong, "Acoustic Session")
        )
        assertEquals(
            "Acoustic Session.flac",
            SongActionsHelper.buildRenamedDisplayName("audio9090.flac", flacSong, "Acoustic Session.flac")
        )

        val mp3Song = flacSong.copy(mimeType = "audio/mpeg")
        assertEquals(
            "Night Drive.mp3",
            SongActionsHelper.buildRenamedDisplayName(null, mp3Song, "Night Drive")
        )
    }

    @Test
    fun `prepareShareableSongIntent uses FileProvider content uri for preset file tracks`() = runTest {
        val demoDir = File(context.filesDir, "demo_tracks").apply { mkdirs() }
        val demoFile = File(demoDir, "homie_track_1.wav").apply {
            writeBytes(ByteArray(128) { 1 })
        }
        val song = Song(
            id = "homie_demo_0",
            title = "Midnight Cyberpunk",
            artist = "HOMIE Sound Lab",
            album = "HOMIE Studio Edition",
            durationMs = 24_000L,
            contentUri = Uri.fromFile(demoFile).toString(),
            source = SongSource.HOMIE_PRESET,
            mimeType = "audio/wav"
        )

        val chooser = SongActionsHelper.prepareShareableSongIntent(context, song).getOrThrow()
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertTrue((chooser.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)

        @Suppress("DEPRECATION")
        val targetIntent = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals(Intent.ACTION_SEND, targetIntent?.action)
        assertEquals("audio/wav", targetIntent?.type)

        @Suppress("DEPRECATION")
        val streamUri = targetIntent?.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertNotNull(streamUri)
        assertEquals("content", streamUri?.scheme)
        assertEquals("${context.packageName}.fileprovider", streamUri?.authority)
        assertTrue(((targetIntent?.flags ?: 0) and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
    }

    @Test
    fun `prepareShareableSongIntent preserves content uri for MediaStore songs`() = runTest {
        val mediaUri = Uri.parse("content://media/external/audio/media/42")
        val song = Song(
            id = "mediastore_42",
            title = "Device Track",
            artist = "Local Artist",
            album = "Local Album",
            durationMs = 180_000L,
            contentUri = mediaUri.toString(),
            source = SongSource.LOCAL_DEVICE,
            mimeType = "audio/mpeg"
        )

        val chooser = SongActionsHelper.prepareShareableSongIntent(context, song).getOrThrow()
        @Suppress("DEPRECATION")
        val targetIntent = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        @Suppress("DEPRECATION")
        val streamUri = targetIntent?.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)

        assertEquals(mediaUri, streamUri)
        assertEquals("audio/mpeg", targetIntent?.type)
    }

    @Test
    fun `renameOriginalSong and deleteOriginalSong update preset files on disk and persist across rescans`() = runTest {
        val initialPresets = DemoMusicProvider.getOrGenerateDemoSongs(context)
        assertEquals(3, initialPresets.size)
        val firstSong = initialPresets.first()
        val oldFile = File(Uri.parse(firstSong.contentUri).path!!)
        assertTrue(oldFile.exists())

        val renameResult = SongActionsHelper.renameOriginalSong(context, firstSong, "Cyber Sunset")
        assertTrue(renameResult is SongRenameResult.Success)
        val renamedSong = (renameResult as SongRenameResult.Success).updatedSong
        assertEquals("Cyber Sunset", renamedSong.title)

        val renamedFile = File(Uri.parse(renamedSong.contentUri).path!!)
        assertEquals("Cyber Sunset.wav", renamedFile.name)
        assertTrue(renamedFile.exists())
        assertFalse(oldFile.exists())

        val rescannedAfterRename = DemoMusicProvider.getOrGenerateDemoSongs(context)
        assertEquals(3, rescannedAfterRename.size)
        assertEquals("Cyber Sunset", rescannedAfterRename.first { it.id == firstSong.id }.title)

        val deleteResult = SongActionsHelper.deleteOriginalSong(context, renamedSong)
        assertTrue(deleteResult is SongDeleteResult.Success)
        assertFalse(renamedFile.exists())

        val rescannedAfterDelete = DemoMusicProvider.getOrGenerateDemoSongs(context)
        assertEquals(2, rescannedAfterDelete.size)
        assertFalse(rescannedAfterDelete.any { it.id == firstSong.id })
    }

    @Test
    fun `repository applySongRenamed and applySongDeleted sync library playlists favorites and history`() = runTest {
        val repository = MusicRepository(context)
        val dao = HomieDatabase.getInstance(context).musicDao()

        val originalSong = Song(
            id = "mediastore_555",
            title = "Original Name",
            artist = "Singer",
            album = "Album",
            durationMs = 200_000L,
            contentUri = "content://media/external/audio/media/555",
            dateAdded = 10_000L,
            source = SongSource.LOCAL_DEVICE
        )
        dao.replaceIndexedSongsForSource(
            SongSource.LOCAL_DEVICE,
            listOf(IndexedSongEntity.fromSong(originalSong))
        )
        val playlistId = repository.createPlaylist("Roadtrip")
        repository.addSongToPlaylist(playlistId, originalSong)
        repository.toggleFavorite(originalSong)
        repository.recordPlayed(originalSong)

        val renamedSong = originalSong.copy(
            title = "Renamed Name",
            contentUri = "content://media/external/audio/media/555_renamed"
        )
        repository.applySongRenamed(renamedSong)

        val libraryAfterRename = repository.allSongs.first()
        assertEquals("Renamed Name", libraryAfterRename.first { it.id == originalSong.id }.title)
        assertEquals(
            "Renamed Name",
            repository.getSongsForPlaylist(playlistId).first().first { it.songId == originalSong.id }.title
        )
        assertTrue(repository.favoriteIds.first().contains(originalSong.id))
        assertTrue(repository.recentlyPlayedIds.first().contains(originalSong.id))

        repository.applySongDeleted(renamedSong)

        assertFalse(repository.allSongs.first().any { it.id == originalSong.id })
        assertTrue(repository.getSongsForPlaylist(playlistId).first().isEmpty())
        assertFalse(repository.favoriteIds.first().contains(originalSong.id))
        assertFalse(repository.recentlyPlayedIds.first().contains(originalSong.id))
    }

    @Test
    fun `computeHasNextSong hides or blocks next when no upcoming track exists`() {
        // Single song queue never has a next track even with Repeat ALL
        assertFalse(MusicPlayerManager.computeHasNextSong(queueSize = 1, currentIndex = 0, repeatMode = RepeatMode.OFF))
        assertFalse(MusicPlayerManager.computeHasNextSong(queueSize = 1, currentIndex = 0, repeatMode = RepeatMode.ONE))
        assertFalse(MusicPlayerManager.computeHasNextSong(queueSize = 1, currentIndex = 0, repeatMode = RepeatMode.ALL))

        // Multi-song queue on last index has no next track unless Repeat ALL is enabled
        assertFalse(MusicPlayerManager.computeHasNextSong(queueSize = 3, currentIndex = 2, repeatMode = RepeatMode.OFF))
        assertFalse(MusicPlayerManager.computeHasNextSong(queueSize = 3, currentIndex = 2, repeatMode = RepeatMode.ONE))
        assertTrue(MusicPlayerManager.computeHasNextSong(queueSize = 3, currentIndex = 2, repeatMode = RepeatMode.ALL))

        // Multi-song queue on earlier index has a next track
        assertTrue(MusicPlayerManager.computeHasNextSong(queueSize = 3, currentIndex = 0, repeatMode = RepeatMode.OFF))
        assertTrue(MusicPlayerManager.computeHasNextSong(queueSize = 3, currentIndex = 1, repeatMode = RepeatMode.ONE))
    }
}
