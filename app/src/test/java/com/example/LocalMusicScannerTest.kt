package com.example

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.HomieDatabase
import com.example.data.db.IndexedSongEntity
import com.example.data.scanner.EmbeddedAudioMetadata
import com.example.data.scanner.LocalMusicScanner
import com.example.model.SongSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalMusicScannerTest {

    private lateinit var context: Context
    private lateinit var db: HomieDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HomieDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `scanMediaStoreWithStats detects embedded original title instead of audio9090 and cleans filenames`() = runTest {
        val columns = arrayOf(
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
            MediaStore.Audio.Media.IS_NOTIFICATION,
            MediaStore.Audio.Media.RELATIVE_PATH
        )

        val cursor = MatrixCursor(columns).apply {
            // Row 101: Valid FLAC music track
            addRow(
                arrayOf<Any?>(
                    101L,
                    "Starlight Echo",
                    "starlight_echo.flac",
                    "Synth Collective",
                    "Neon Nights",
                    42L,
                    245_000L,
                    1_700_000_000L,
                    "audio/flac",
                    32_500_000L,
                    3,
                    1,
                    0,
                    0,
                    0,
                    "Music/Lossless/"
                )
            )
            // Row 102: Generic "audio9090" MediaStore title -> embedded ID3 tag recovers real song name
            addRow(
                arrayOf<Any?>(
                    102L,
                    "audio9090",
                    "audio9090.mp3",
                    "<unknown>",
                    "<unknown>",
                    0L,
                    215_000L,
                    1_700_000_050L,
                    "audio/mpeg",
                    6_400_000L,
                    1,
                    1,
                    0,
                    0,
                    0,
                    "Download/"
                )
            )
            // Row 105: Messy downloaded filename without embedded ID3 -> cleaned & artist split
            addRow(
                arrayOf<Any?>(
                    105L,
                    "01 - Arijit_Singh - Tum_Hi_Ho (320kbps).mp3",
                    "01 - Arijit_Singh - Tum_Hi_Ho (320kbps).mp3",
                    "<unknown>",
                    "<unknown>",
                    0L,
                    260_000L,
                    1_700_000_100L,
                    "audio/mpeg",
                    7_200_000L,
                    1,
                    1,
                    0,
                    0,
                    0,
                    "Download/"
                )
            )
            // Row 103: Ringtone -> skipped
            addRow(
                arrayOf<Any?>(
                    103L,
                    "Classic Ring",
                    "ring.ogg",
                    "System",
                    "Ringtones",
                    0L,
                    4_000L,
                    1_700_000_200L,
                    "audio/ogg",
                    64_000L,
                    0,
                    0,
                    1,
                    0,
                    0,
                    "Ringtones/"
                )
            )
            // Row 104: Corrupted 0-byte 0-duration -> skipped
            addRow(
                arrayOf<Any?>(
                    104L,
                    "Broken File",
                    "broken.wav",
                    "Unknown",
                    "Unknown",
                    0L,
                    0L,
                    1_700_000_300L,
                    "audio/wav",
                    0L,
                    0,
                    1,
                    0,
                    0,
                    0,
                    "Music/"
                )
            )
        }

        val fakeProvider = object : ContentProvider() {
            override fun onCreate(): Boolean = true
            override fun query(
                uri: Uri,
                projection: Array<out String>?,
                selection: String?,
                selectionArgs: Array<out String>?,
                sortOrder: String?
            ): Cursor = cursor

            override fun getType(uri: Uri): String? = null
            override fun insert(uri: Uri, values: ContentValues?): Uri? = null
            override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
            override fun update(
                uri: Uri,
                values: ContentValues?,
                selection: String?,
                selectionArgs: Array<out String>?
            ): Int = 0
        }

        val testCollectionUri = Uri.parse("content://media/external/audio/media")
        ShadowContentResolver.registerProviderInternal("media", fakeProvider)

        val result = LocalMusicScanner.scanMediaStoreWithStats(
            context = context,
            contentResolver = context.contentResolver,
            collectionUri = testCollectionUri,
            sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            metadataExtractor = { uri, _, _ ->
                if (uri.lastPathSegment == "102") {
                    EmbeddedAudioMetadata(
                        title = "Kesariya",
                        artist = "Arijit Singh",
                        album = "Brahmastra",
                        durationMs = 215_000L,
                        albumArtUri = "file:///cache/kesariya.jpg"
                    )
                } else {
                    null
                }
            }
        )

        assertEquals(5, result.scannedRows)
        assertEquals(2, result.skippedRows)
        assertEquals(3, result.songs.size)

        val flacSong = result.songs[0]
        assertEquals("mediastore_101", flacSong.id)
        assertEquals("Starlight Echo", flacSong.title)
        assertEquals("Synth Collective", flacSong.artist)
        assertEquals("Neon Nights", flacSong.album)
        assertEquals("FLAC", flacSong.formatLabel)
        assertEquals("Lossless", flacSong.folderName)
        assertEquals("content://media/external/audio/albumart/42", flacSong.albumArtUri)

        val recoveredSong = result.songs[1]
        assertEquals("mediastore_102", recoveredSong.id)
        assertEquals("Kesariya", recoveredSong.title)
        assertEquals("Arijit Singh", recoveredSong.artist)
        assertEquals("Brahmastra", recoveredSong.album)
        assertEquals("file:///cache/kesariya.jpg", recoveredSong.albumArtUri)

        val cleanedSong = result.songs[2]
        assertEquals("mediastore_105", cleanedSong.id)
        assertEquals("Tum Hi Ho", cleanedSong.title)
        assertEquals("Arijit Singh", cleanedSong.artist)
        assertEquals("Unknown Album", cleanedSong.album)
        assertNull(cleanedSong.albumArtUri)
    }

    @Test
    fun `resolveTitleArtistAlbum prefers real displayName over generic audio9090 title`() {
        val resolved = LocalMusicScanner.resolveTitleArtistAlbum(
            embeddedTitle = null,
            embeddedArtist = null,
            embeddedAlbum = null,
            mediaStoreTitle = "audio9090",
            mediaStoreArtist = "<unknown>",
            mediaStoreAlbum = "<unknown>",
            displayName = "midnight_drive.mp3",
            fallbackLabel = "Track 1"
        )

        assertEquals("Midnight Drive", resolved.title)
        assertEquals("Unknown Artist", resolved.artist)
        assertTrue(LocalMusicScanner.isRawOrGenericTitle("audio9090", "audio9090.mp3"))
        assertTrue(LocalMusicScanner.isRawOrGenericTitle("AUD-20241201-WA0005", "AUD-20241201-WA0005.mp3"))
    }

    @Test
    fun `dao replaces local device index while preserving imported and preset songs`() = runTest {
        val dao = db.musicDao()

        val preset = IndexedSongEntity(
            id = "homie_demo_0",
            title = "Midnight Cyberpunk",
            artist = "HOMIE Sound Lab",
            album = "HOMIE Studio Edition",
            durationMs = 24_000L,
            contentUri = "file:///demo.wav",
            albumArtUri = null,
            dateAdded = 1000L,
            source = SongSource.HOMIE_PRESET.name
        )
        val safImport = IndexedSongEntity(
            id = "saf_99",
            title = "Imported Mix",
            artist = "DJ Local",
            album = "Imports",
            durationMs = 120_000L,
            contentUri = "content://com.android.providers.downloads/99",
            albumArtUri = null,
            dateAdded = 2000L,
            source = SongSource.STORAGE_PICKER.name
        )
        val oldLocal = IndexedSongEntity(
            id = "mediastore_1",
            title = "Old Song",
            artist = "Artist 1",
            album = "Album 1",
            durationMs = 150_000L,
            contentUri = "content://media/external/audio/media/1",
            albumArtUri = null,
            dateAdded = 3000L,
            source = SongSource.LOCAL_DEVICE.name
        )

        dao.upsertIndexedSongs(listOf(preset, safImport, oldLocal))

        val newLocal = IndexedSongEntity(
            id = "mediastore_2",
            title = "New Song",
            artist = "Artist 2",
            album = "Album 2",
            durationMs = 200_000L,
            contentUri = "content://media/external/audio/media/2",
            albumArtUri = "content://media/external/audio/albumart/9",
            dateAdded = 4000L,
            source = SongSource.LOCAL_DEVICE.name,
            mimeType = "audio/mp4"
        )

        dao.replaceIndexedSongsForSource(SongSource.LOCAL_DEVICE, listOf(newLocal))

        val indexed = dao.getAllIndexedSongs().first()
        val ids = indexed.map { it.id }.toSet()

        assertEquals(3, indexed.size)
        assertTrue(ids.contains("homie_demo_0"))
        assertTrue(ids.contains("saf_99"))
        assertTrue(ids.contains("mediastore_2"))
        assertTrue(!ids.contains("mediastore_1"))
    }
}
