package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.HiddenSongEntity
import com.example.data.db.HomieDatabase
import com.example.data.db.IndexedSongEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistSongEntity
import com.example.data.repository.MusicRepository
import com.example.model.Song
import com.example.model.SongSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HiddenSongsTest {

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
    fun `hidden songs stay excluded across local rescans and reappear on unhide`() = runTest {
        val dao = db.musicDao()

        val wanted = IndexedSongEntity(
            id = "mediastore_10",
            title = "Liked Track",
            artist = "Artist A",
            album = "Album A",
            durationMs = 180_000L,
            contentUri = "content://media/external/audio/media/10",
            albumArtUri = null,
            dateAdded = 1000L,
            source = SongSource.LOCAL_DEVICE.name
        )
        val unwanted = IndexedSongEntity(
            id = "mediastore_20",
            title = "Unwanted Track",
            artist = "Artist B",
            album = "Album B",
            durationMs = 150_000L,
            contentUri = "content://media/external/audio/media/20",
            albumArtUri = null,
            dateAdded = 2000L,
            source = SongSource.LOCAL_DEVICE.name
        )

        dao.replaceIndexedSongsForSource(SongSource.LOCAL_DEVICE, listOf(wanted, unwanted))
        dao.hideSong(
            HiddenSongEntity(
                songId = unwanted.id,
                title = unwanted.title,
                artist = unwanted.artist
            )
        )

        // Simulate a fresh local scan returning the same tracks again
        dao.replaceIndexedSongsForSource(SongSource.LOCAL_DEVICE, listOf(wanted, unwanted))

        val hiddenIdsAfterRescan = dao.getAllHiddenSongIds().first().toSet()
        val visibleAfterRescan = dao.getAllIndexedSongs().first()
            .filterNot { hiddenIdsAfterRescan.contains(it.id) }

        assertEquals(listOf("mediastore_10"), visibleAfterRescan.map { it.id })
        assertEquals(1, dao.getAllHiddenSongs().first().size)

        // Unhide the song and verify it becomes visible again immediately
        dao.unhideSong(unwanted.id)
        val hiddenIdsAfterUnhide = dao.getAllHiddenSongIds().first().toSet()
        val visibleAfterUnhide = dao.getAllIndexedSongs().first()
            .filterNot { hiddenIdsAfterUnhide.contains(it.id) }

        assertTrue(hiddenIdsAfterUnhide.isEmpty())
        assertEquals(setOf("mediastore_10", "mediastore_20"), visibleAfterUnhide.map { it.id }.toSet())
    }

    @Test
    fun `unhideAllSongs restores multiple hidden tracks`() = runTest {
        val dao = db.musicDao()
        dao.hideSong(HiddenSongEntity(songId = "mediastore_1", title = "Track 1", artist = "Artist 1"))
        dao.hideSong(HiddenSongEntity(songId = "mediastore_2", title = "Track 2", artist = "Artist 2"))

        assertEquals(2, dao.getAllHiddenSongs().first().size)

        dao.unhideAllSongs()
        assertTrue(dao.getAllHiddenSongs().first().isEmpty())
        assertTrue(dao.getAllHiddenSongIds().first().isEmpty())
    }

    @Test
    fun `repository filters hidden songs from allSongs and playlists`() = runTest {
        val repository = MusicRepository(context)
        val song = Song(
            id = "mediastore_999",
            title = "Skip Me",
            artist = "Test Artist",
            album = "Test Album",
            durationMs = 120_000L,
            contentUri = "content://media/external/audio/media/999",
            albumArtUri = null,
            dateAdded = 5000L,
            source = SongSource.LOCAL_DEVICE
        )
        val playlistId = repository.createPlaylist("Mix")
        repository.addSongToPlaylist(playlistId, song)
        assertEquals(1, repository.getSongsForPlaylist(playlistId).first().size)

        repository.hideSong(song)

        val hidden = repository.hiddenSongs.first()
        assertTrue(hidden.any { it.songId == song.id })
        assertTrue(repository.getSongsForPlaylist(playlistId).first().isEmpty())
        assertFalse(repository.allSongs.first().any { it.id == song.id })

        repository.unhideSong(song.id)
        assertEquals(1, repository.getSongsForPlaylist(playlistId).first().size)
    }

    @Test
    fun `migration 2 to 3 creates hidden_songs table`() {
        val dbName = "migration_test_homie.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        // Empty v2 schema check
                    }

                    override fun onUpgrade(
                        db: SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int
                    ) = Unit
                })
                .build()
        )
        val sqliteDb = helper.writableDatabase
        HomieDatabase.MIGRATION_2_3.migrate(sqliteDb)

        sqliteDb.execSQL(
            "INSERT INTO hidden_songs (songId, title, artist, hiddenAt) VALUES ('s1', 'Title', 'Artist', 12345)"
        )
        val cursor = sqliteDb.query("SELECT songId, title, artist, hiddenAt FROM hidden_songs")
        assertTrue(cursor.moveToFirst())
        assertEquals("s1", cursor.getString(0))
        assertEquals("Title", cursor.getString(1))
        assertEquals("Artist", cursor.getString(2))
        assertEquals(12345L, cursor.getLong(3))
        cursor.close()
        sqliteDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }
}
