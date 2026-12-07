/*
 * Aether Island v1.2 — offline lyrics: every lyric that loaded once is saved as a small
 * JSON file, so the same song shows its lyrics again with no internet.
 */

package com.agupta07505.smartisland.util

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

object LyricsDiskCache {
    private const val MAX_FILES = 300

    @Volatile
    private var dir: File? = null

    /** Called once with a folder inside the app's private storage. */
    fun init(folder: File) {
        if (dir == null) {
            folder.mkdirs()
            dir = folder
        }
    }

    private fun fileFor(key: String): File? {
        val d = dir ?: return null
        val hash = MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(d, "$hash.json")
    }

    fun read(key: String): LyricsResult? = runCatchingLogged("LyricsDiskCache", "read failed") {
        val f = fileFor(key)?.takeIf { it.isFile } ?: return@runCatchingLogged null
        decode(f.readText())
    }

    fun write(key: String, result: LyricsResult) {
        runCatchingLogged("LyricsDiskCache", "write failed") {
            val f = fileFor(key) ?: return@runCatchingLogged
            f.writeText(encode(result))
            trim()
        }
    }

    private fun trim() {
        val files = dir?.listFiles { x -> x.extension == "json" } ?: return
        if (files.size <= MAX_FILES) return
        files.sortedBy { it.lastModified() }.take(files.size - MAX_FILES).forEach { it.delete() }
    }

    fun encode(result: LyricsResult): String = when (result) {
        is LyricsResult.Plain -> JSONObject().put("type", "plain").put("text", result.text).toString()
        is LyricsResult.Synced -> {
            val lines = JSONArray()
            result.lines.forEach { line ->
                val words = JSONArray()
                line.words.forEach { w ->
                    words.put(JSONObject().put("s", w.startMs).put("e", w.endMs).put("t", w.text))
                }
                val o = JSONObject().put("t", line.timeMs).put("x", line.text).put("w", words)
                line.endMs?.let { o.put("e", it) }
                lines.put(o)
            }
            JSONObject().put("type", "synced").put("lines", lines).toString()
        }
        LyricsResult.NotFound -> JSONObject().put("type", "none").toString()
    }

    fun decode(raw: String): LyricsResult? {
        val root = JSONObject(raw)
        return when (root.optString("type")) {
            "plain" -> root.optString("text").takeIf { it.isNotBlank() }?.let { LyricsResult.Plain(it) }
            "synced" -> {
                val arr = root.optJSONArray("lines") ?: return null
                val lines = ArrayList<SyncedLine>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val wArr = o.optJSONArray("w")
                    val words = ArrayList<SyncedWord>()
                    if (wArr != null) for (j in 0 until wArr.length()) {
                        val w = wArr.optJSONObject(j) ?: continue
                        words += SyncedWord(w.optLong("s"), w.optLong("e"), w.optString("t"))
                    }
                    lines += SyncedLine(
                        timeMs = o.optLong("t"),
                        text = o.optString("x"),
                        words = words,
                        endMs = if (o.has("e")) o.optLong("e") else null
                    )
                }
                if (lines.any { it.text.isNotBlank() }) LyricsResult.Synced(lines) else null
            }
            else -> null
        }
    }
}
