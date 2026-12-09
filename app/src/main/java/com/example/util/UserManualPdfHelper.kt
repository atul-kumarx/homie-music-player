package com.example.util

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ManualDownloadResult(
    val fileUri: Uri,
    val shareUri: Uri,
    val savedToDownloads: Boolean,
    val fileName: String = UserManualPdfHelper.MANUAL_FILE_NAME
)

object UserManualPdfHelper {

    const val MANUAL_FILE_NAME = "HOMIE_User_Manual.pdf"
    private const val MANUAL_CACHE_DIR = "shared_manual"
    const val GITHUB_URL = "https://github.com/atul-kumarx"
    const val CONTACT_EMAIL = "atulxcyber@gmail.com"

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 42f

    suspend fun downloadUserManualPdf(context: Context): Result<ManualDownloadResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cachedPdf = generateManualPdfFile(context)
            val providerUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cachedPdf
            )

            var downloadsUri: Uri? = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                downloadsUri = savePdfToMediaStoreDownloads(context, cachedPdf)
            }

            ManualDownloadResult(
                fileUri = downloadsUri ?: providerUri,
                shareUri = providerUri,
                savedToDownloads = downloadsUri != null
            )
        }
    }

    fun generateManualPdfFile(context: Context): File {
        val dir = File(context.cacheDir, MANUAL_CACHE_DIR).apply {
            if (!exists()) mkdirs()
        }
        val outFile = File(dir, MANUAL_FILE_NAME)

        val nativeSucceeded = runCatching {
            val document = PdfDocument()
            try {
                drawPageOne(document)
                drawPageTwo(document)
                FileOutputStream(outFile).use { fos ->
                    document.writeTo(fos)
                }
            } finally {
                runCatching { document.close() }
            }
        }.isSuccess

        if (!nativeSucceeded || !outFile.exists() || outFile.length() < 100L) {
            writeFallbackPdfDocument(outFile)
        }
        return outFile
    }

    private fun writeFallbackPdfDocument(outFile: File) {
        val page1Lines = listOf(
            "HOMIE - Offline Music Player",
            "Official Offline User Manual | Version 1.0 | Made by Atul Kumar",
            "",
            "1. Navigation & iPhone-Style Floating Dock",
            "- Swipe left/right anywhere or tap/slide on the bottom dock:",
            "  * Home: All Songs, Favorites, Playlists, Recent, Artists, Albums & Auto-Detector",
            "  * Search: Offline instant search by title, artist, album or format",
            "  * Status: Song play counts, listening duration, and app active time",
            "  * Settings: Full-page settings, About Song, PDF Manual, GitHub & Gmail",
            "",
            "2. Background Playback & Lock Screen Controls",
            "- Media3 Foreground Service keeps playback running with screen locked.",
            "- Supports lock screen controls, wired headphones, and Bluetooth buttons.",
            "- Blocks/hides Next button automatically when no next track exists ahead.",
            "",
            "3. Songs Auto-Detector & Real Titles",
            "- Scans MP3, WAV, FLAC, AAC, M4A, and OGG offline with ID3 real titles."
        )
        val page2Lines = listOf(
            "4. Song Actions (3-Dot Menu & Full Player)",
            "- Set as Caller Tune: Assign any track as phone ringtone.",
            "- Share Song & Share App (APK): Share songs or HOMIE .apk offline.",
            "- Rename & Delete: Rename or delete tracks and original device files.",
            "- Hide from HOMIE: Manage hidden tracks inside Settings > Hidden Songs.",
            "- Favorite Heart: Tap anytime to highlight red and save to Favorites.",
            "",
            "5. About Song, Developer & Support",
            "- About Song in Settings shows live format, size, duration & source.",
            "- Developer: Atul Kumar",
            "- GitHub: $GITHUB_URL",
            "- Email: $CONTACT_EMAIL",
            "- HOMIE - Your Music, Your Space (100% Offline)."
        )

        fun buildStream(lines: List<String>): String {
            val sb = StringBuilder("BT\n/F1 12 Tf\n")
            var y = 780
            for (line in lines) {
                val escaped = line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
                sb.append("1 0 0 1 42 $y Tm ($escaped) Tj\n")
                y -= 20
            }
            sb.append("ET")
            return sb.toString()
        }

        val stream1 = buildStream(page1Lines)
        val stream2 = buildStream(page2Lines)
        val objects = listOf(
            "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n",
            "2 0 obj << /Type /Pages /Kids [3 0 R 4 0 R] /Count 2 >> endobj\n",
            "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 5 0 R >> >> /Contents 6 0 R >> endobj\n",
            "4 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 5 0 R >> >> /Contents 7 0 R >> endobj\n",
            "5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n",
            "6 0 obj << /Length ${stream1.toByteArray().size} >> stream\n$stream1\nendstream\nendobj\n",
            "7 0 obj << /Length ${stream2.toByteArray().size} >> stream\n$stream2\nendstream\nendobj\n"
        )

        val pdf = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        for (obj in objects) {
            offsets.add(pdf.toString().toByteArray().size)
            pdf.append(obj)
        }
        val xrefOffset = pdf.toString().toByteArray().size
        pdf.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        for (offset in offsets) {
            pdf.append(String.format("%010d 00000 n \n", offset))
        }
        pdf.append("trailer << /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")

        outFile.writeBytes(pdf.toString().toByteArray(Charsets.US_ASCII))
    }

    private fun savePdfToMediaStoreDownloads(context: Context, sourceFile: File): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val resolver = context.contentResolver
            val uniqueName = "HOMIE_User_Manual_${System.currentTimeMillis() / 1000}.pdf"
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, uniqueName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val inserted = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return null
            try {
                sourceFile.inputStream().use { input ->
                    resolver.openOutputStream(inserted)?.use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                    } ?: throw IllegalStateException("Cannot write PDF to Downloads")
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(inserted, doneValues, null, null)
                inserted
            } catch (e: Exception) {
                runCatching { resolver.delete(inserted, null, null) }
                null
            }
        }.getOrNull()
    }

    fun openPdf(context: Context, result: ManualDownloadResult): Boolean {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(result.fileUri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return runCatching {
            context.startActivity(viewIntent)
            true
        }.getOrElse {
            // Fallback to provider URI share/save chooser if no direct PDF viewer handles MediaStore URI
            runCatching {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, result.shareUri)
                    putExtra(Intent.EXTRA_SUBJECT, "HOMIE Music Player User Manual")
                    clipData = ClipData.newRawUri("HOMIE User Manual", result.shareUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Open or Save HOMIE User Manual").apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                true
            }.getOrDefault(false)
        }
    }

    private fun drawPageOne(document: PdfDocument) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.parseColor("#FFFFFF") }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        // Header banner
        val bannerPaint = Paint().apply { color = Color.parseColor("#130E24") }
        canvas.drawRoundRect(
            RectF(MARGIN_X, 32f, PAGE_WIDTH - MARGIN_X, 128f),
            18f,
            18f,
            bannerPaint
        )

        val titlePaint = Paint().apply {
            color = Color.parseColor("#00E5FF")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#E4E1F5")
            textSize = 12f
            isAntiAlias = true
        }
        canvas.drawText("HOMIE — Offline Music Player", MARGIN_X + 20f, 70f, titlePaint)
        canvas.drawText("Official Offline User Manual • Version 1.0 • Made by Atul Kumar", MARGIN_X + 20f, 94f, subtitlePaint)
        canvas.drawText("Your Music, Your Space • 100% Offline Audio & Analytics", MARGIN_X + 20f, 112f, subtitlePaint)

        var y = 160f

        y = drawSection(
            canvas = canvas,
            startY = y,
            heading = "1. Navigation & iPhone-Style Floating Dock",
            bullets = listOf(
                "Swipe left/right anywhere on the screen or slide/tap on the rounded bottom taskbar to switch tabs:",
                "• Home Tab: Browse All Songs, Favorites, Playlists, Recently Played, Artists, Albums & Auto-Detector.",
                "• Search Tab: Instant offline search across song titles, artists, albums, and audio formats.",
                "• Status Tab: View how many times each song played, total listening time, and how long HOMIE ran.",
                "• Settings Tab: Full-page control center for themes, audio speed, About Song, User Manual PDF & links."
            )
        )

        y = drawSection(
            canvas = canvas,
            startY = y,
            heading = "2. Background Playback & Lock Screen Controls",
            bullets = listOf(
                "• Reliable Media3 Foreground Service keeps music playing with the screen locked or in standby.",
                "• Lock screen & notification shade show song artwork, title, artist, Previous, Play/Pause, and Next.",
                "• Supports wired headphone buttons, Bluetooth media controls, and safe pause on unplug.",
                "• When no upcoming track exists ahead in the queue, the Next button automatically blocks/hides."
            )
        )

        drawSection(
            canvas = canvas,
            startY = y,
            heading = "3. Smart Songs Auto-Detector & Real Titles",
            bullets = listOf(
                "• Automatically scans local device storage for MP3, WAV, FLAC, AAC, M4A, and OGG files.",
                "• Reads embedded ID3 metadata tags so raw filenames (like audio9090) display their real song title.",
                "• Tap 'Scan' anytime for a fresh scan or 'Pick File' to import audio via Android Storage Picker.",
                "• Works 100% offline — your personal music never leaves your device."
            )
        )

        drawFooter(canvas, pageNum = 1, totalPages = 2)
        document.finishPage(page)
    }

    private fun drawPageTwo(document: PdfDocument) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.parseColor("#FFFFFF") }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        var y = 52f

        y = drawSection(
            canvas = canvas,
            startY = y,
            heading = "4. Song Actions (3-Dot Menu & Full Player)",
            bullets = listOf(
                "• Set as Caller Tune: Assign any track as your phone ringtone directly from HOMIE.",
                "• Share Song: Send any audio file directly to friends via WhatsApp, Quick Share, etc.",
                "• Rename: Rename both the HOMIE track entry and the original audio file on device storage.",
                "• Delete: Permanently remove unwanted songs from HOMIE and original device storage.",
                "• Hide from HOMIE: Hide songs without deleting files; view or restore them only in Settings > Hidden Songs.",
                "• Favorite Heart: Tap the heart icon anytime (including while playing) to turn it red and save."
            )
        )

        y = drawSection(
            canvas = canvas,
            startY = y,
            heading = "5. Status Analytics & Themes",
            bullets = listOf(
                "• Offline Status tracks play count per song, listening time per track, total listening time, and app usage time.",
                "• Choose from 6 Liquid Glass themes (Midnight Purple, Electric Ocean, Crimson Velvet, Emerald, Gold, Frost).",
                "• Share HOMIE App (APK) directly with friends from the top bar or Settings — completely offline."
            )
        )

        drawSection(
            canvas = canvas,
            startY = y,
            heading = "6. About Song, Developer & Support",
            bullets = listOf(
                "• Check the 'About Song' card in Settings to inspect format, file size, folder source, and duration.",
                "• Developer: Atul Kumar",
                "• GitHub: $GITHUB_URL",
                "• Email: $CONTACT_EMAIL",
                "• Thank you for using HOMIE — Your Music, Your Space."
            )
        )

        drawFooter(canvas, pageNum = 2, totalPages = 2)
        document.finishPage(page)
    }

    private fun drawSection(
        canvas: android.graphics.Canvas,
        startY: Float,
        heading: String,
        bullets: List<String>
    ): Float {
        val headingPaint = Paint().apply {
            color = Color.parseColor("#4A148C")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#1D2330")
            textSize = 11f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E0E4EC")
            strokeWidth = 1f
        }

        var y = startY
        canvas.drawText(heading, MARGIN_X, y, headingPaint)
        y += 8f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
        y += 18f

        val maxWidth = PAGE_WIDTH - (MARGIN_X * 2)
        for (bullet in bullets) {
            val wrapped = wrapText(bullet, linePaint, maxWidth)
            for (line in wrapped) {
                canvas.drawText(line, MARGIN_X + 6f, y, linePaint)
                y += 16f
            }
            y += 4f
        }
        return y + 12f
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun drawFooter(canvas: android.graphics.Canvas, pageNum: Int, totalPages: Int) {
        val footerPaint = Paint().apply {
            color = Color.parseColor("#6B7280")
            textSize = 10f
            isAntiAlias = true
        }
        canvas.drawText(
            "HOMIE Music Player • Offline User Manual • Page $pageNum of $totalPages",
            MARGIN_X,
            PAGE_HEIGHT - 28f,
            footerPaint
        )
    }
}
