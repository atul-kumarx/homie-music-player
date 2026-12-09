package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.Song
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("HOMIE", appName)
  }

  @Test
  fun `song duration formatted properly`() {
    val song = Song(
      id = "test_1",
      title = "Midnight Cyberpunk",
      durationMs = 215_000L, // 3 mins 35 secs
      contentUri = "content://audio/1"
    )
    assertEquals("3:35", song.durationFormatted)
  }
}
