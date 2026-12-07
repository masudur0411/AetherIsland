/*
 * Aether Island v1.2 — lyrics share card: the current lyric lines drawn on a picture card
 * (song, artist, lines, app name) and handed to the system share sheet.
 */

package com.agupta07505.smartisland.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object LyricsShare {
    const val MAX_LINES = 4
    private const val W = 1080
    private const val H = 1350
    private const val PAD = 90f

    /** The lines to put on the card: from the playing line on, blanks skipped. */
    fun pickSynced(lines: List<SyncedLine>, currentIndex: Int, count: Int = MAX_LINES): List<String> =
        lines.drop(currentIndex.coerceAtLeast(0)).map { it.text.trim() }.filter { it.isNotEmpty() }.take(count)

    fun pickPlain(text: String, count: Int = MAX_LINES + 2): List<String> =
        text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.take(count).toList()

    fun render(title: String, artist: String?, lines: List<String>, accent: Int = 0xFF6C7BFF.toInt()): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), intArrayOf(0xFF0B1026.toInt(), 0xFF000000.toInt()), null, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)
        val bar = Paint().apply { color = accent }
        c.drawRect(PAD, PAD, PAD + 14f, PAD + 150f, bar)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 56f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFB8BED0.toInt(); textSize = 38f }
        val width = (W - PAD * 2 - 40f).toInt()
        c.save(); c.translate(PAD + 40f, PAD - 6f)
        StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, width)
            .setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).build().draw(c)
        c.restore()
        if (!artist.isNullOrBlank()) c.drawText(TextUtils.ellipsize(artist, artistPaint, width.toFloat(), TextUtils.TruncateAt.END).toString(), PAD + 40f, PAD + 140f, artistPaint)

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 66f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val body = lines.joinToString("\n").ifBlank { "\u266A" }
        c.save(); c.translate(PAD, 420f)
        StaticLayout.Builder.obtain(body, 0, body.length, bodyPaint, (W - PAD * 2).toInt())
            .setLineSpacing(14f, 1f).setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(9).setEllipsize(TextUtils.TruncateAt.END).build().draw(c)
        c.restore()

        val foot = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8A91A8.toInt(); textSize = 34f }
        c.drawText("Aether Island", PAD, H - PAD, foot)
        return bmp
    }

    /** Renders the card, saves it in the share cache and opens the share sheet. Returns false if it failed. */
    fun share(context: Context, title: String, artist: String?, lines: List<String>): Boolean =
        runCatchingLogged("LyricsShare", "share failed") {
            val dir = File(context.cacheDir, "lyrics_share").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "lyrics_${System.currentTimeMillis()}.png")
            val bmp = render(title, artist, lines)
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, context.packageName + ".share", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n") + "\n\n" + title + (artist?.let { " - $it" } ?: ""))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, "Share lyrics").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        } ?: false
}
