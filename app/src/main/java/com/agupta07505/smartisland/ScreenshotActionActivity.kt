/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import com.agupta07505.smartisland.util.ScreenshotWatcher

/**
 * Aether v1.1: performs the screenshot card's Share / Edit / Delete for the island.
 * A transparent, recents-excluded activity: the card's PendingIntents land here, the
 * action runs, and it finishes. Delete on Android 11+ goes through the system's own
 * delete confirmation (MediaStore.createDeleteRequest) — the island never deletes a
 * picture silently.
 */
class ScreenshotActionActivity : Activity() {

    companion object {
        const val EXTRA_URI = "aether_screenshot_uri"
        const val ACTION_SHARE = "com.aetherisland.app.action.SCREENSHOT_SHARE"
        const val ACTION_EDIT = "com.aetherisland.app.action.SCREENSHOT_EDIT"
        const val ACTION_DELETE = "com.aetherisland.app.action.SCREENSHOT_DELETE"
        private const val REQUEST_DELETE = 41
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.getStringExtra(EXTRA_URI)?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (uri == null) {
            finish()
            return
        }
        when (intent.action) {
            ACTION_SHARE -> {
                share(uri)
                finish()
            }
            ACTION_EDIT -> {
                edit(uri)
                finish()
            }
            ACTION_DELETE -> delete(uri)
            else -> {
                openImage(uri)
                finish()
            }
        }
    }

    private fun share(uri: Uri) {
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/*")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching {
            startActivity(Intent.createChooser(send, "Share screenshot"))
        }.onFailure { openImage(uri) }
    }

    private fun edit(uri: Uri) {
        val edit = Intent(Intent.ACTION_EDIT)
            .setDataAndType(uri, "image/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        runCatching { startActivity(edit) }.onFailure { openImage(uri) }
    }

    private fun openImage(uri: Uri) {
        runCatching {
            startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "image/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun delete(uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val request = runCatching {
                MediaStore.createDeleteRequest(contentResolver, listOf(uri))
            }.getOrNull()
            if (request == null) {
                finish()
                return
            }
            runCatching {
                @Suppress("DEPRECATION")
                startIntentSenderForResult(request.intentSender, REQUEST_DELETE, null, 0, 0, 0)
            }.onFailure { finish() }
            return
        }
        val deleted = runCatching { contentResolver.delete(uri, null, null) }.getOrDefault(0)
        if (deleted > 0) {
            ScreenshotWatcher.clearCard()
            Toast.makeText(this, "Screenshot deleted", Toast.LENGTH_SHORT).show()
        } else {
            // Owned by another app and no system delete prompt on this Android: open it
            // in the gallery, where the user can delete it there.
            Toast.makeText(this, "Open the screenshot to delete it", Toast.LENGTH_LONG).show()
            openImage(uri)
        }
        finish()
    }

    @Deprecated("Deprecated in the activity API, still the route for startIntentSenderForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_DELETE) {
            if (resultCode == RESULT_OK) {
                ScreenshotWatcher.clearCard()
                Toast.makeText(this, "Screenshot deleted", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }
}
