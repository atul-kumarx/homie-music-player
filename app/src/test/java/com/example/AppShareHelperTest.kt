package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.util.AppShareHelper
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppShareHelperTest {

    @org.junit.Before
    fun clearFileProviderCache() {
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
    fun `prepareShareableApkUri copies installed apk to cache and returns FileProvider content uri`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val fakeApk = File(context.filesDir, "base.apk").apply {
            writeText("PK\u0003\u0004fake-apk-payload")
        }

        val existingPkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PROVIDERS or PackageManager.GET_META_DATA
        ).apply {
            versionName = "1.0"
            applicationInfo?.apply {
                publicSourceDir = fakeApk.absolutePath
                sourceDir = fakeApk.absolutePath
            }
        }
        shadowOf(context.packageManager).installPackage(existingPkgInfo)

        val apkUri = AppShareHelper.prepareShareableApkUri(context).getOrThrow()
        assertEquals("content", apkUri.scheme)
        assertEquals("${context.packageName}.fileprovider", apkUri.authority)
        assertTrue(apkUri.toString().endsWith("HOMIE_v1.0.apk"))

        val cachedApk = File(context.cacheDir, "shared_apk/HOMIE_v1.0.apk")
        assertTrue(cachedApk.exists())
        assertEquals(fakeApk.length(), cachedApk.length())
    }

    @Test
    fun `buildApkShareIntent attaches apk stream and archive mime type`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testUri = Uri.parse("content://${context.packageName}.fileprovider/shared_apk/HOMIE_v1.0.apk")

        val chooserIntent = AppShareHelper.buildApkShareIntent(context, testUri)
        assertEquals(Intent.ACTION_CHOOSER, chooserIntent.action)
        assertTrue((chooserIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)

        @Suppress("DEPRECATION")
        val targetIntent = chooserIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals(Intent.ACTION_SEND, targetIntent?.action)
        assertEquals("application/vnd.android.package-archive", targetIntent?.type)

        @Suppress("DEPRECATION")
        val streamUri = targetIntent?.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertEquals(testUri, streamUri)
        assertNotNull(targetIntent?.clipData)
        assertTrue(((targetIntent?.flags ?: 0) and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
    }
}
