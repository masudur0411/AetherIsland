/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Size
import androidx.core.content.ContextCompat
import com.agupta07505.smartisland.ScreenshotActionActivity
import com.agupta07505.smartisland.data.INotificationRepository
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.model.IslandNotification
import com.agupta07505.smartisland.model.IslandNotificationAction
import com.agupta07505.smartisland.model.NotificationMedia

/**
 * Aether v1.1 screenshot card (idea from Shima — original code): watches the media store
 * for a NEW screenshot and posts an island card carrying the picture with Share / Edit /
 * Delete actions (handled by [ScreenshotActionActivity]).
 *
 * Reading the screenshot needs photo access (READ_MEDIA_IMAGES / READ_EXTERNAL_STORAGE);
 * without it the watcher stays silent — it never pretends to have seen a screenshot it
 * could not read. The card clears itself after [CARD_TTL_MS] or when the screenshot is
 * deleted through it.
 */
object ScreenshotWatcher {

    const val KEY = "aether_screenshot"
    private const val CARD_TTL_MS = 30_000L
    private const val FRESH_WINDOW_SEC = 20L

    private var started = false
    private var appContext: Context? = null
    private var repository: INotificationRepository? = null
    private var observer: ContentObserver? = null
    private var lastHandledAddedSec: Long = 0L
    private val handler = Handler(Looper.getMainLooper())

    private val removeCardRunnable = Runnable {
        repository?.removeNotification(KEY)
    }

    @Synchronized
    fun start(context: Context, repo: INotificationRepository) {
        if (started) {
            repository = repo
            return
        }
        started = true
        val app = context.applicationContext
        appContext = app
        repository = repo
        // Only screenshots taken from now on count — never replay the gallery's history.
        lastHandledAddedSec = System.currentTimeMillis() / 1000L
        val obs = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                checkLatestScreenshot()
            }
        }
        observer = obs
        runCatching {
            app.contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                false,
                obs
            )
        }
    }

    @Synchronized
    fun stop() {
        if (!started) return
        started = false
        observer?.let { obs ->
            runCatching { appContext?.contentResolver?.unregisterContentObserver(obs) }
        }
        observer = null
        handler.removeCallbacks(removeCardRunnable)
        repository?.removeNotification(KEY)
        repository = null
        appContext = null
    }

    /** The screenshot was deleted through the card: the card goes away now, not at its TTL. */
    fun clearCard() {
        handler.removeCallbacks(removeCardRunnable)
        repository?.removeNotification(KEY)
    }

    private fun hasMediaPermission(context: Context): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkLatestScreenshot() {
        val context = appContext ?: return
        val repo = repository ?: return
        if (!hasMediaPermission(context)) return
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = mutableListOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection += MediaStore.Images.Media.RELATIVE_PATH
        }
        val latest = runCatching {
            resolver.query(
                collection,
                projection.toTypedArray(),
                null,
                null,
                MediaStore.Images.Media.DATE_ADDED + " DESC"
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)) ?: ""
                val added = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED))
                val path = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val idx = cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                    if (idx >= 0) cursor.getString(idx) ?: "" else ""
                } else ""
                Triple(id, name, added) to path
            }
        }.getOrNull() ?: return
        val (id, name, addedSec) = latest.first
        val relativePath = latest.second
        val nowSec = System.currentTimeMillis() / 1000L
        if (addedSec <= lastHandledAddedSec || nowSec - addedSec > FRESH_WINDOW_SEC) return
        val looksLikeScreenshot = relativePath.contains("screenshot", ignoreCase = true) ||
            name.contains("screenshot", ignoreCase = true)
        if (!looksLikeScreenshot) return
        lastHandledAddedSec = addedSec

        val uri = ContentUris.withAppendedId(collection, id)
        val bitmap = loadThumbnail(context, uri) ?: return

        repo.postNotification(
            IslandNotification(
                key = KEY,
                packageName = "com.android.systemui",
                appName = "System",
                title = "Screenshot",
                text = name,
                timeMillis = System.currentTimeMillis(),
                media = listOf(NotificationMedia(bitmap)),
                contentIntent = viewIntent(context, uri),
                actionIntents = listOf(
                    IslandNotificationAction("Share", actionIntent(context, ScreenshotActionActivity.ACTION_SHARE, uri, 1)),
                    IslandNotificationAction("Edit", actionIntent(context, ScreenshotActionActivity.ACTION_EDIT, uri, 2)),
                    IslandNotificationAction("Delete", actionIntent(context, ScreenshotActionActivity.ACTION_DELETE, uri, 3))
                ),
                mode = IslandMode.Notification
            ),
            autoExpand = true
        )
        handler.removeCallbacks(removeCardRunnable)
        handler.postDelayed(removeCardRunnable, CARD_TTL_MS)
    }

    private fun loadThumbnail(context: Context, uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.loadThumbnail(uri, Size(720, 720), null)
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
                android.graphics.BitmapFactory.decodeStream(stream, null, options)
            }
        }
    }.getOrNull()

    private fun viewIntent(context: Context, uri: Uri): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "image/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionIntent(context: Context, action: String, uri: Uri, requestCode: Int): PendingIntent {
        val intent = Intent(context, ScreenshotActionActivity::class.java)
            .setAction(action)
            .putExtra(ScreenshotActionActivity.EXTRA_URI, uri.toString())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
