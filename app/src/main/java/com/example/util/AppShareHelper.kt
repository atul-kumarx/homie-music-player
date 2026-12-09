package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object AppShareHelper {

    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    private const val SHARED_APK_DIR = "shared_apk"

    suspend fun prepareShareableApkUri(context: Context): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(
                    context.packageName,
                    PackageManager.ApplicationInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getApplicationInfo(context.packageName, 0)
            }

            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }

            val versionName = pkgInfo.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
            val sourcePath = appInfo.publicSourceDir ?: appInfo.sourceDir
                ?: throw IllegalStateException("APK source path unavailable")

            val sourceApk = File(sourcePath)
            if (!sourceApk.exists() || !sourceApk.canRead()) {
                throw IllegalStateException("Cannot read installed APK file")
            }

            val shareDir = File(context.cacheDir, SHARED_APK_DIR).apply {
                if (!exists()) mkdirs()
            }

            val targetName = "HOMIE_v${versionName}.apk"
            val destApk = File(shareDir, targetName)

            // Clean up outdated cached APKs in shared_apk directory
            shareDir.listFiles()?.forEach { existing ->
                if (existing.name != targetName) {
                    existing.delete()
                }
            }

            // Copy only if missing or size/timestamp changed
            if (!destApk.exists() ||
                destApk.length() != sourceApk.length() ||
                destApk.lastModified() < sourceApk.lastModified()
            ) {
                sourceApk.inputStream().use { input ->
                    destApk.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
            }

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                destApk
            )
        }
    }

    fun buildApkShareIntent(context: Context, apkUri: Uri): Intent {
        val versionName = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                ).versionName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0"

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = APK_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_SUBJECT, "HOMIE Music Player v$versionName (APK)")
            putExtra(
                Intent.EXTRA_TEXT,
                "Install HOMIE – Your Music, Your Space. Direct APK attached."
            )
            clipData = ClipData.newRawUri("HOMIE_v$versionName.apk", apkUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(sendIntent, "Share HOMIE APK").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        // Grant read URI permission to all potential targets for older Android versions
        val resInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(
                sendIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentActivities(sendIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        resInfos.forEach { resolveInfo ->
            val packageName = resolveInfo.activityInfo?.packageName ?: return@forEach
            context.grantUriPermission(
                packageName,
                apkUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        return chooser
    }

    suspend fun shareAppApk(context: Context): Result<Unit> {
        val uriResult = prepareShareableApkUri(context)
        return uriResult.mapCatching { apkUri ->
            withContext(Dispatchers.Main) {
                val chooser = buildApkShareIntent(context, apkUri)
                context.startActivity(chooser)
            }
        }
    }
}
