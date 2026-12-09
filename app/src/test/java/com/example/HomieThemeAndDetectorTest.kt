package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.prefs.HomiePreferences
import com.example.ui.theme.HomieAppTheme
import com.example.ui.theme.toPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomieThemeAndDetectorTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `theme selection persists across preference reads and produces distinct palettes`() {
        assertEquals(HomieAppTheme.MIDNIGHT_PURPLE, HomiePreferences.getSelectedTheme(context))

        HomieAppTheme.entries.forEach { theme ->
            HomiePreferences.setSelectedTheme(context, theme)
            assertEquals(theme, HomiePreferences.getSelectedTheme(context))

            val palette = theme.toPalette()
            assertEquals(theme, palette.theme)
            if (theme == HomieAppTheme.FROSTED_LIGHT) {
                assertFalse(palette.isDark)
            } else {
                assertTrue(palette.isDark)
            }
        }

        assertNotEquals(
            HomieAppTheme.MIDNIGHT_PURPLE.toPalette().primaryAccent,
            HomieAppTheme.EMERALD_AURORA.toPalette().primaryAccent
        )
        assertNotEquals(
            HomieAppTheme.CYBER_NEON.toPalette().primaryAccent,
            HomieAppTheme.ROYAL_GOLD.toPalette().primaryAccent
        )
    }

    @Test
    fun `auto detect preference defaults to true and persists toggle`() {
        assertTrue(HomiePreferences.isAutoDetectEnabled(context))

        HomiePreferences.setAutoDetectEnabled(context, false)
        assertFalse(HomiePreferences.isAutoDetectEnabled(context))

        HomiePreferences.setAutoDetectEnabled(context, true)
        assertTrue(HomiePreferences.isAutoDetectEnabled(context))
    }
}
