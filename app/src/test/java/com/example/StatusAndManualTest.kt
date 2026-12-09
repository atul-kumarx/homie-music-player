package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.HomieDatabase
import com.example.data.prefs.HomiePreferences
import com.example.data.repository.MusicRepository
import com.example.model.Song
import com.example.model.SongSource
import com.example.ui.components.HomieNavTab
import com.example.ui.screens.formatUsageDuration
import com.example.util.UserManualPdfHelper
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StatusAndManualTest {

    private lateinit var context: Context
    private lateinit var db: HomieDatabase

    @Before
    fun setUp() {
        clearFileProviderCache()
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("homie_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        File(context.cacheDir, "shared_manual").deleteRecursively()
        db = Room.inMemoryDatabaseBuilder(context, HomieDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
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
    fun `song play counts and listening duration accumulate offline and sync on rename or delete`() = runTest {
        val dao = db.musicDao()
        val songA = Song(
            id = "track_a",
            title = "Midnight Vibes",
            artist = "Atul Kumar",
            album = "HOMIE",
            durationMs = 180_000L,
            contentUri = "content://media/external/audio/media/101",
            source = SongSource.LOCAL_DEVICE
        )
        val songB = songA.copy(id = "track_b", title = "Neon Sky")

        dao.incrementSongPlayCount(songA, 1000L)
        dao.incrementSongPlayCount(songA, 2000L)
        dao.addSongListenTime(songA, 45_000L, 3000L)
        dao.incrementSongPlayCount(songB, 4000L)
        dao.addSongListenTime(songB, 12_000L, 5000L)

        val stats = dao.getAllSongStats().first()
        assertEquals(2, stats.size)
        assertEquals("track_a", stats[0].songId)
        assertEquals(2, stats[0].playCount)
        assertEquals(45_000L, stats[0].totalListenMs)
        assertEquals(1, stats[1].playCount)
        assertEquals(12_000L, stats[1].totalListenMs)

        // Rename updates stats title cleanly
        dao.updateStatsSongTitle("track_a", "Midnight Vibes (Acoustic)")
        val afterRename = dao.getSongStatsById("track_a")!!
        assertEquals("Midnight Vibes (Acoustic)", afterRename.title)
        assertEquals(2, afterRename.playCount)

        // Delete removes song stats entry
        dao.deleteStatsById("track_b")
        assertEquals(1, dao.getAllSongStats().first().size)

        // Reset clears all stats
        dao.clearAllSongStats()
        assertTrue(dao.getAllSongStats().first().isEmpty())
    }

    @Test
    fun `preferences track app active duration music listen duration and sessions offline`() {
        assertEquals(0L, HomiePreferences.getTotalAppTimeMs(context))
        assertEquals(0L, HomiePreferences.getTotalMusicListenMs(context))
        assertEquals(0, HomiePreferences.getAppSessionCount(context))

        HomiePreferences.addAppTimeMs(context, 12_000L)
        HomiePreferences.addAppTimeMs(context, 8_000L)
        HomiePreferences.addMusicListenMs(context, 65_000L)
        HomiePreferences.incrementAppSessionCount(context)
        HomiePreferences.incrementAppSessionCount(context)

        assertEquals(20_000L, HomiePreferences.getTotalAppTimeMs(context))
        assertEquals(65_000L, HomiePreferences.getTotalMusicListenMs(context))
        assertEquals(2, HomiePreferences.getAppSessionCount(context))

        HomiePreferences.resetUsageCounters(context)
        assertEquals(0L, HomiePreferences.getTotalAppTimeMs(context))
        assertEquals(0L, HomiePreferences.getTotalMusicListenMs(context))
    }

    @Test
    fun `migration 3 to 4 creates song_stats table cleanly`() {
        val dbName = "migration_3_4_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqliteDb = helper.writableDatabase
        HomieDatabase.MIGRATION_3_4.migrate(sqliteDb)

        sqliteDb.execSQL(
            """
            INSERT INTO song_stats (songId, title, artist, album, albumArtUri, playCount, totalListenMs, lastPlayedAt)
            VALUES ('s10', 'Song Ten', 'Artist Ten', 'Album', NULL, 5, 90000, 123456)
            """.trimIndent()
        )
        val cursor = sqliteDb.query("SELECT songId, playCount, totalListenMs FROM song_stats")
        assertTrue(cursor.moveToFirst())
        assertEquals("s10", cursor.getString(0))
        assertEquals(5, cursor.getInt(1))
        assertEquals(90_000L, cursor.getLong(2))
        cursor.close()
        sqliteDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `formatUsageDuration renders readable seconds minutes and hours`() {
        assertEquals("0s", formatUsageDuration(0L))
        assertEquals("45s", formatUsageDuration(45_000L))
        assertEquals("3m 15s", formatUsageDuration(195_000L))
        assertEquals("2h 5m", formatUsageDuration(7_500_000L))
    }

    @Test
    fun `offline user manual pdf generates valid pdf document and links match developer profile`() = runTest {
        assertEquals("https://github.com/atul-kumarx", UserManualPdfHelper.GITHUB_URL)
        assertEquals("atulxcyber@gmail.com", UserManualPdfHelper.CONTACT_EMAIL)

        val pdfFile = UserManualPdfHelper.generateManualPdfFile(context)
        assertTrue(pdfFile.exists())
        assertTrue(pdfFile.length() > 500)
        val header = pdfFile.inputStream().use { stream ->
            val buf = ByteArray(5)
            stream.read(buf)
            String(buf)
        }
        assertEquals("%PDF-", header)

        val downloadResult = UserManualPdfHelper.downloadUserManualPdf(context).getOrThrow()
        assertEquals("content", downloadResult.shareUri.scheme)
        assertEquals("${context.packageName}.fileprovider", downloadResult.shareUri.authority)
    }

    @Test
    fun `bottom navigation tabs contain home search status and settings in exact order`() {
        assertEquals(
            listOf(HomieNavTab.HOME, HomieNavTab.SEARCH, HomieNavTab.STATUS, HomieNavTab.SETTINGS),
            HomieNavTab.entries
        )
        assertFalse(HomieNavTab.entries.isEmpty())
    }

    @Test
    fun `repository recordPlayed increments playCount automatically`() = runTest {
        val repository = MusicRepository(context)
        val song = Song(
            id = "repo_stat_1",
            title = "Glass Beat",
            artist = "HOMIE",
            album = "Studio",
            durationMs = 24_000L,
            contentUri = "file:///tmp/glass.wav",
            source = SongSource.HOMIE_PRESET
        )
        repository.recordPlayed(song)
        repository.recordPlayed(song)
        repository.recordListenDuration(song, 15_000L)

        val stats = repository.songStats.first()
        val stat = stats.first { it.songId == song.id }
        assertEquals(2, stat.playCount)
        assertEquals(15_000L, stat.totalListenMs)
    }
}
