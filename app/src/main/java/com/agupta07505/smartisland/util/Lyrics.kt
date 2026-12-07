/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * MH fork addition (2026), v3: the lyrics engine is a port of MH Music's own
 * provider chain (its `data/lyrics` package), restricted to the sources that
 * answer to a name + duration — all a media session can tell another app:
 *
 *   1. BiniLyrics          — Apple Music TTML, word-by-word timings; MH Music's
 *                            first source. It can also match by ISRC, but its
 *                            search answers to a name + duration too, so the
 *                            island can use it (v3 skipped it by mistake;
 *                            restored at the owner's question, verified live)
 *   2. BetterLyrics        — Apple Music TTML, word-by-word timings
 *   3. KuGou               — line-synced LRC, strong outside the English catalogue
 *   4. LRCLIB              — line-synced LRC, matched with the same title
 *                            cleaning and duration logic MH Music uses
 *
 * Two evidence-based deviations from MH Music's order, both verified live on
 * 2026-11-14 against "Chand Sifarish" (the fork owner's test track):
 *  - BetterLyrics' Portato endpoint is not called: it answers 404 now, and
 *    the main endpoint refuses uncached queries without an API key (cached
 *    ones still answer, so it stays first — a miss costs one fast call).
 *  - Script preference: if the winning synced result carries no Devanagari
 *    while LRCLIB has a synced Devanagari version, LRCLIB wins — KuGou serves
 *    this Hindi track Romanised, LRCLIB serves it in Devanagari, and lyrics
 *    should appear in the language the song is sung in.
 *
 * (MH Music's recording/video-matched sources — BiniLyrics by ISRC, SimpMusic
 * by video id — cannot run here: a media session does not hand those ids to
 * other apps.)
 *
 * Title/artist cleaning follows MH Music's LyricsQuery: strip credits and
 * upload packaging ("(feat. …)", "(Official Video)"), keep anything that names
 * a different recording ("(Remix)", "(Live)").
 */

package com.agupta07505.smartisland.util

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource

/** One timed word (or syllable-merged word) inside a synced line. */
data class SyncedWord(val startMs: Long, val endMs: Long, val text: String)

/** One line of time-synced lyrics; [timeMs] is the playback position where the line starts. */
data class SyncedLine(
    val timeMs: Long,
    val text: String,
    val words: List<SyncedWord> = emptyList(),
    val endMs: Long? = null
)

sealed interface LyricsResult {
    data class Synced(val lines: List<SyncedLine>) : LyricsResult
    data class Plain(val text: String) : LyricsResult
    data object NotFound : LyricsResult
}

object Lyrics {
    private const val TAG = "Lyrics"
    private const val AGENT = "AetherIsland/1.0"

    private val cache = ConcurrentHashMap<String, LyricsResult>()

    /**
     * Blocking network lookup — call from an IO dispatcher. Successful results
     * are cached per (title, artist, duration) for the life of the process.
     */
    fun fetch(title: String, artist: String?, durationMs: Long): LyricsResult {
        val key = title.trim().lowercase() + "|" + artist.orEmpty().trim().lowercase() +
            "|" + (durationMs / 1000)
        cache[key]?.let { return it }
        // Aether v1.2: lyrics that loaded once are kept on the phone and show without internet.
        LyricsDiskCache.read(key)?.let { cache[key] = it; return it }
        val result = try {
            lookup(title, artist, durationMs)
        } catch (e: Exception) {
            Log.w(TAG, "Lyrics lookup failed: ${e.message}")
            LyricsResult.NotFound
        }
        if (result !is LyricsResult.NotFound) {
            cache[key] = result
            LyricsDiskCache.write(key, result)
        }
        return result
    }

    private fun lookup(rawTitle: String, rawArtist: String?, durationMs: Long): LyricsResult {
        val title = cleanTitleForSearch(rawTitle)
        val artist = cleanArtistForSearch(rawArtist.orEmpty())
        if (title.isBlank()) return LyricsResult.NotFound

        var plainFallback: LyricsResult.Plain? = null
        var winner: LyricsResult.Synced? = null

        fun absorb(result: LyricsResult?) {
            when (result) {
                is LyricsResult.Synced ->
                    if (winner == null && result.lines.any { it.text.isNotBlank() }) winner = result
                is LyricsResult.Plain -> if (plainFallback == null) plainFallback = result
                else -> Unit
            }
        }

        // 1) BiniLyrics — MH Music's first source (Apple TTML, word-by-word).
        absorb(biniLyrics(title, artist, durationMs))
        // 2) BetterLyrics (Apple TTML, word-by-word when it answers).
        if (winner == null) absorb(betterLyrics(BETTER_LYRICS_BASE, title, artist, durationMs))
        // 3) KuGou.
        if (winner == null) {
            kuGou(title, artist, durationMs)?.let { lines ->
                if (lines.any { it.text.isNotBlank() }) winner = LyricsResult.Synced(lines)
            }
        }
        // 3) LRCLIB, MH Music's way — always consulted: it is the script
        // tie-breaker (see the header note) and the last synced chance.
        val lrc = lrcLib(title, artist, durationMs)
        if (lrc is LyricsResult.Plain && plainFallback == null) plainFallback = lrc

        val champion = winner
        if (champion != null) {
            if (!hasDevanagari(champion) && lrc is LyricsResult.Synced && hasDevanagari(lrc)) {
                return lrc
            }
            return champion
        }
        if (lrc is LyricsResult.Synced && lrc.lines.any { it.text.isNotBlank() }) return lrc
        return plainFallback ?: LyricsResult.NotFound
    }

    private fun hasDevanagari(synced: LyricsResult.Synced): Boolean =
        synced.lines.any { line -> line.text.any { it in 'ऀ'..'ॿ' } }

    // ------------------------------------------------------------------
    // Query cleaning (ported from MH Music's LyricsQuery + LrcLib.clean)
    // ------------------------------------------------------------------

    private val WHITESPACE = Regex("""\s+""")

    private val CREDIT_PATTERNS = listOf(
        Regex("""\s*[(\[]\s*(feat|ft|featuring|with)\b[^)\]]*[)\]]""", RegexOption.IGNORE_CASE),
        Regex("""\s+(feat|ft|featuring)\.?\s+.*$""", RegexOption.IGNORE_CASE),
        Regex(
            """\s*[(\[]\s*(official\s*)?(music\s*)?(video|audio|visuali[sz]er|lyrics?\s*video|lyrics?|m/?v|hd|hq|4k|full\s*song)\s*[)\]]""",
            RegexOption.IGNORE_CASE
        ),
        Regex("""\s*[(\[]\s*official\s*[)\]]""", RegexOption.IGNORE_CASE)
    )

    private fun cleanTitleForSearch(raw: String): String {
        var name = raw
        CREDIT_PATTERNS.forEach { pattern -> name = pattern.replace(name, " ") }
        return name.replace(WHITESPACE, " ").trim().trimEnd(',', '-', '–', '—').trim()
            .ifBlank { raw.trim() }
    }

    private fun cleanArtistForSearch(raw: String): String =
        raw.removeSuffix(" - Topic").trim().ifBlank { raw.trim() }

    private val LRC_NOISE = Regex(
        """\((?:from|feat\.?|official|lyrical|video|audio|remix)[^)]*\)|\[[^]]*]|""" +
            """\b(?:official (?:video|audio|music video)|lyrical|full song|4k video)\b""",
        RegexOption.IGNORE_CASE
    )

    private fun cleanForLrcLib(raw: String): String = raw
        .replace(LRC_NOISE, " ")
        .substringBefore(" | ")
        .replace(WHITESPACE, " ")
        .trim()
        .ifBlank { raw }

    // ------------------------------------------------------------------
    // BetterLyrics (Apple TTML / QQ QRC via one key-less call)
    // ------------------------------------------------------------------

    private const val BETTER_LYRICS_BASE = "https://lyrics-api.boidu.dev/getLyrics"

    // ------------------------------------------------------------------
    // BiniLyrics — search by name (or ISRC, which the island never has),
    // then fetch the TTML document its hit points at (MH Music's BiniLyrics)
    // ------------------------------------------------------------------

    private fun biniLyrics(title: String, artist: String, durationMs: Long): LyricsResult? {
        val url = StringBuilder("https://lyrics-api.binimum.org/")
            .append("?track=").append(enc(title))
            .append("&artist=").append(enc(artist))
        val seconds = durationMs / 1000
        if (seconds > 0) url.append("&duration=").append(seconds)
        val body = httpGet(url.toString()) ?: return null
        val root = try {
            JSONObject(body)
        } catch (e: Exception) {
            return null
        }
        val results = root.optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        val documentUrl = results.optJSONObject(0)?.optString("lyricsUrl").orEmpty()
        if (documentUrl.isBlank()) return null
        val document = httpGet(documentUrl) ?: return null
        return parseProviderPayload(document)
    }

    private fun betterLyrics(endpoint: String, title: String, artist: String, durationMs: Long): LyricsResult? {
        val url = StringBuilder(endpoint)
            .append("?s=").append(enc(title))
            .append("&a=").append(enc(artist))
        val seconds = durationMs / 1000
        if (seconds > 0) url.append("&d=").append(seconds)
        val body = httpGet(url.toString()) ?: return null
        return parseProviderPayload(body)
    }

    // ------------------------------------------------------------------
    // Provider payloads: JSON envelope unwrap + format dispatch
    // (ported from MH Music's ProviderLyrics)
    // ------------------------------------------------------------------

    private val CONTENT_KEYS = listOf(
        "ttml", "ttmlContent", "lyrics", "lrc", "content", "text",
        "plainLyrics", "syncedLyrics", "line", "lines", "lyric",
        "data", "result", "response"
    )

    private fun parseProviderPayload(raw: String): LyricsResult? {
        val content = unescapeTtml(unwrapPayload(raw) ?: return null)
        return when {
            content.contains(Regex("""<tt(?:\s|>)""", RegexOption.IGNORE_CASE)) ||
                content.contains("http://www.w3.org/ns/ttml", ignoreCase = true) -> {
                val lines = parseTtml(content)
                if (lines.any { it.text.isNotBlank() }) LyricsResult.Synced(lines) else null
            }
            looksLikeQrc(content) -> {
                val lines = parseQrc(content)
                if (lines.any { it.text.isNotBlank() }) LyricsResult.Synced(lines) else null
            }
            content.trimStart().startsWith("<") -> null
            LRC_STAMP.containsMatchIn(content) -> {
                val lines = parseLrc(content)
                if (lines.any { it.text.isNotBlank() }) LyricsResult.Synced(lines) else null
            }
            else -> plainTextResult(content)
        }
    }

    private fun plainTextResult(content: String): LyricsResult? {
        if (content.contains(Regex("""(?i)\b(?:lyrics? (?:not found|unavailable)|error)\b"""))) return null
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }
            .filterNot { it.matches(Regex("""\[[A-Za-z]+:.*]""")) }
            .toList()
        if (lines.isEmpty()) return null
        return LyricsResult.Plain(lines.joinToString("\n"))
    }

    private fun unwrapPayload(raw: String): String? {
        var value = raw.replace("\uFEFF", "").trim()
        if (value.startsWith("```")) {
            val lines = value.lineSequence().drop(1).toList()
            value = (if (lines.lastOrNull()?.trim() == "```") lines.dropLast(1) else lines)
                .joinToString("\n").trim()
        }
        if (value.isBlank()) return null
        if (!value.startsWith("{") && !value.startsWith("[")) return value
        val json = try {
            if (value.startsWith("{")) JSONObject(value) else JSONArray(value)
        } catch (e: Exception) {
            return value
        }
        return extractContent(json)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun extractContent(node: Any?): String? = when (node) {
        null, JSONObject.NULL -> null
        is String -> {
            val text = node.trim()
            val nested = try {
                if (text.startsWith("{")) JSONObject(text)
                else if (text.startsWith("[")) JSONArray(text)
                else null
            } catch (e: Exception) {
                null
            }
            if (nested != null) extractContent(nested) else text
        }
        is JSONArray -> (0 until node.length()).mapNotNull { extractContent(node.opt(it)) }
            .joinToString("\n").takeIf { it.isNotBlank() }
        is JSONObject -> {
            val errored = node.optBoolean("isError", false) ||
                (node.has("ok") && !node.optBoolean("ok", true)) ||
                (node.has("error") && node.opt("error") != JSONObject.NULL &&
                    node.opt("error").toString() !in setOf("false", "\"\""))
            if (errored) {
                null
            } else {
                CONTENT_KEYS.asSequence().mapNotNull { key ->
                    if (node.has(key)) extractContent(node.opt(key)) else null
                }.firstOrNull()
                    ?: (node.opt("metadata") as? JSONObject)?.let { extractContent(it) }
                    ?: if (node.has("words")) extractContent(node.opt("words")) else null
            }
        }
        else -> null
    }

    private fun unescapeTtml(value: String): String =
        if (value.contains("&lt;tt", ignoreCase = true)) {
            value.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&apos;", "'").replace("&amp;", "&")
        } else {
            value
        }

    private fun decodeEntities(value: String): String = value
        .replace("&quot;", "\"").replace("&apos;", "'").replace("&#39;", "'")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")

    // ------------------------------------------------------------------
    // TTML (Apple Music word timings) — DOM parse, ported from MH Music's
    // TtmlLyrics, including its Android attribute-name workaround.
    // Background-vocal spans are skipped: the lead line is what the island
    // tracks.
    // ------------------------------------------------------------------

    private val SKIPPED_ROLES = setOf("x-translation", "x-roman", "x-bg")

    private sealed interface TtmlPiece {
        data class Text(val text: String) : TtmlPiece
        data class Timed(val text: String, val start: Long, val end: Long) : TtmlPiece
    }

    private fun parseTtml(ttml: String): List<SyncedLine> = try {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { isExpandEntityReferences = false }
        }
        val document = factory.newDocumentBuilder().parse(InputSource(StringReader(ttml)))
        val paragraphs = document.getElementsByTagName("p")
        val out = ArrayList<SyncedLine>()
        for (i in 0 until paragraphs.length) {
            val paragraph = paragraphs.item(i) as? Element ?: continue
            val pieces = ArrayList<TtmlPiece>()
            collectTtml(paragraph, pieces)
            val words = mergeTtmlWords(pieces)
            if (words.isEmpty()) {
                val text = paragraph.textContent?.trim().orEmpty()
                val begin = ttmlTime(paragraph.getAttribute("begin")) ?: continue
                if (text.isEmpty()) continue
                val end = ttmlTime(paragraph.getAttribute("end"))?.takeIf { it > begin }
                out += SyncedLine(begin, text, emptyList(), end)
            } else {
                val pBegin = ttmlTime(paragraph.getAttribute("begin"))
                val begin = minOf(pBegin ?: words.first().startMs, words.first().startMs)
                val pEnd = ttmlTime(paragraph.getAttribute("end"))
                out += SyncedLine(begin, words.joinToString(" ") { it.text }, words, pEnd)
            }
        }
        out.sortedBy { it.timeMs }
    } catch (e: Exception) {
        Log.w(TAG, "TTML parse failed: ${e.message}")
        emptyList()
    }

    private fun collectTtml(node: Node, out: MutableList<TtmlPiece>) {
        val children = node.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i) ?: continue
            if (child is Element) {
                val role = child.qualifiedAttr("ttm:role")
                if (role in SKIPPED_ROLES) continue
                val begin = ttmlTime(child.getAttribute("begin"))
                val end = ttmlTime(child.getAttribute("end"))
                if (begin != null && end != null && !hasTimedChild(child)) {
                    out += TtmlPiece.Timed(child.textContent.orEmpty(), begin, end)
                } else {
                    collectTtml(child, out)
                }
            } else if (child.nodeType == Node.TEXT_NODE) {
                val text = child.textContent.orEmpty()
                if (text.isNotEmpty()) out += TtmlPiece.Text(text)
            }
        }
    }

    private fun hasTimedChild(element: Element): Boolean {
        val children = element.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i) as? Element ?: continue
            if (child.getAttribute("begin").isNotEmpty() || hasTimedChild(child)) return true
        }
        return false
    }

    /**
     * Android's DOM files prefixed attributes under their local name, so ask
     * for the whole name first, then scan for a suffix match (MH Music's fix).
     */
    private fun Element.qualifiedAttr(name: String): String {
        getAttribute(name).takeIf { it.isNotEmpty() }?.let { return it }
        val local = name.substringAfter(':')
        val attrs = attributes ?: return ""
        for (i in 0 until attrs.length) {
            val attribute = attrs.item(i) ?: continue
            if (attribute.nodeName == name || attribute.nodeName == local ||
                attribute.localName == local
            ) {
                return attribute.nodeValue.orEmpty()
            }
        }
        return ""
    }

    /** Glues syllable spans back into words: whitespace, not the span edge, ends a word. */
    private fun mergeTtmlWords(pieces: List<TtmlPiece>): List<SyncedWord> {
        val words = ArrayList<SyncedWord>()
        val current = StringBuilder()
        var start = 0L
        var end = 0L
        var timed = false

        fun flush() {
            val text = current.toString().trim()
            current.setLength(0)
            if (text.isNotEmpty() && timed) words += SyncedWord(start, end, text)
            timed = false
        }

        pieces.forEach { piece ->
            when (piece) {
                is TtmlPiece.Text -> when {
                    piece.text.isBlank() -> flush()
                    timed -> current.append(piece.text)
                    else -> Unit
                }
                is TtmlPiece.Timed -> {
                    if (piece.text.isBlank()) return@forEach
                    if (piece.text.first().isWhitespace()) flush()
                    if (current.isEmpty()) start = piece.start
                    current.append(piece.text.trim())
                    end = piece.end
                    timed = true
                    if (piece.text.last().isWhitespace()) flush()
                }
            }
        }
        flush()
        return words
    }

    /** TTML clock values: "27.395", "1:05.20", "1:02:03.4", "12s", "500ms" → ms. */
    private fun ttmlTime(value: String?): Long? {
        val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (raw.endsWith("ms")) return raw.dropLast(2).toDoubleOrNull()?.toLong()
        val stripped = raw.removeSuffix("s")
        val parts = stripped.split(':')
        val seconds = when (parts.size) {
            1 -> parts[0].toDoubleOrNull()
            2 -> {
                val m = parts[0].toDoubleOrNull()
                val s = parts[1].toDoubleOrNull()
                if (m != null && s != null) m * 60 + s else null
            }
            3 -> {
                val h = parts[0].toDoubleOrNull()
                val m = parts[1].toDoubleOrNull()
                val s = parts[2].toDoubleOrNull()
                if (h != null && m != null && s != null) h * 3600 + m * 60 + s else null
            }
            else -> null
        } ?: return null
        return (seconds * 1000).toLong()
    }

    // ------------------------------------------------------------------
    // QRC (QQ Music karaoke) — ported from MH Music's KaraokeLrc
    // ------------------------------------------------------------------

    private val QRC_LINE = Regex("""^\[(\d{1,8}),(\d{1,8})](.*)$""")
    private val QRC_WORD_PREFIX = Regex("""\((\d{1,8}),(\d{1,8})(?:,\d{1,8})?\)([^()]*)""")
    private val QRC_WORD_SUFFIX = Regex("""([^()]*)\((\d{1,8}),(\d{1,8})(?:,\d{1,8})?\)""")
    private val QRC_WORD_TIME = Regex("""\(\d{1,8},\d{1,8}(?:,\d{1,8})?\)""")
    private val QRC_CONTENT = Regex("""LyricContent\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE)

    private fun qrcContent(raw: String): String =
        QRC_CONTENT.find(raw)?.groupValues?.get(1)?.let { decodeEntities(it) } ?: raw

    private fun looksLikeQrc(raw: String): Boolean =
        qrcContent(raw).lineSequence().any { line ->
            QRC_LINE.matchEntire(line.trim())?.groupValues?.get(3)?.let { body ->
                QRC_WORD_PREFIX.containsMatchIn(body) || QRC_WORD_SUFFIX.containsMatchIn(body)
            } == true
        }

    private fun parseQrc(raw: String): List<SyncedLine> {
        val out = ArrayList<SyncedLine>()
        for (source in qrcContent(raw).lineSequence()) {
            val match = QRC_LINE.matchEntire(source.trim()) ?: continue
            val lineStart = match.groupValues[1].toLong()
            val lineDuration = match.groupValues[2].toLong()
            val body = match.groupValues[3]
            val prefixed = QRC_WORD_PREFIX.findAll(body).mapNotNull { word ->
                val text = decodeEntities(word.groupValues[3]).trim()
                val startMs = word.groupValues[1].toLongOrNull() ?: return@mapNotNull null
                val durMs = word.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                if (text.isEmpty()) null else SyncedWord(startMs, startMs + durMs, text)
            }.toList()
            val suffixed = QRC_WORD_SUFFIX.findAll(body).mapNotNull { word ->
                val text = decodeEntities(word.groupValues[1]).trim()
                val startMs = word.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                val durMs = word.groupValues[3].toLongOrNull() ?: return@mapNotNull null
                if (text.isEmpty()) null else SyncedWord(startMs, startMs + durMs, text)
            }.toList()
            val words =
                if (prefixed.sumOf { it.text.length } >= suffixed.sumOf { it.text.length }) prefixed else suffixed
            if (words.isEmpty()) continue
            val text = decodeEntities(body.replace(QRC_WORD_TIME, "")).trim()
            if (text.isEmpty()) continue
            out += SyncedLine(
                timeMs = minOf(lineStart, words.first().startMs),
                text = text,
                words = words,
                endMs = (lineStart + lineDuration).takeIf { lineDuration > 0 }
            )
        }
        return out.sortedBy { it.timeMs }
    }

    // ------------------------------------------------------------------
    // LRC parsing — plain [mm:ss.xx] lines, plus "enhanced" lines that
    // carry <mm:ss.xx> word stamps (ported from MH Music's LrcLib)
    // ------------------------------------------------------------------

    private val LRC_STAMP = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val LRC_WORD_STAMP = Regex("""<(\d{1,3}):(\d{2})[.:](\d{2,3})>""")

    fun parseLrc(lrc: String): List<SyncedLine> {
        val out = ArrayList<SyncedLine>()
        for (raw in lrc.lineSequence()) {
            val tags = LRC_STAMP.findAll(raw).toList()
            if (tags.isEmpty()) continue
            val body = raw.substring(tags.last().range.last + 1)
            val words = parseLrcWordRuns(body)
            val text = body.replace(LRC_WORD_STAMP, "").trim()
            for (tag in tags) {
                val timeMs = stampMs(tag.groupValues[1], tag.groupValues[2], tag.groupValues[3])
                    ?: continue
                out += SyncedLine(timeMs, text, words)
            }
        }
        return out.sortedBy { it.timeMs }
    }

    private fun stampMs(minutes: String, seconds: String, fraction: String): Long? {
        val min = minutes.toLongOrNull() ?: return null
        val sec = seconds.toLongOrNull() ?: return null
        val fracMs = when (fraction.length) {
            0 -> 0L
            1 -> (fraction.toLongOrNull() ?: 0L) * 100L
            2 -> (fraction.toLongOrNull() ?: 0L) * 10L
            else -> fraction.take(3).toLongOrNull() ?: 0L
        }
        return min * 60_000L + sec * 1_000L + fracMs
    }

    /** The `<mm:ss.xx>` runs of an enhanced line, as words; a bare closing stamp only ends the last word. */
    private fun parseLrcWordRuns(body: String): List<SyncedWord> {
        val marks = LRC_WORD_STAMP.findAll(body).toList()
        if (marks.isEmpty()) return emptyList()
        val runs = marks.mapIndexed { index, mark ->
            val until = marks.getOrNull(index + 1)?.range?.first ?: body.length
            val start = stampMs(mark.groupValues[1], mark.groupValues[2], mark.groupValues[3])
                ?: return emptyList()
            start to body.substring(mark.range.last + 1, until)
        }
        return runs.mapIndexedNotNull { index, (startMs, text) ->
            val clean = text.trim()
            if (clean.isEmpty()) return@mapIndexedNotNull null
            val endMs = runs.getOrNull(index + 1)?.first ?: startMs
            SyncedWord(startMs, maxOf(endMs, startMs), clean)
        }
    }

    // ------------------------------------------------------------------
    // KuGou — three chained key-less calls (ported from MH Music's KuGou)
    // ------------------------------------------------------------------

    private const val KUGOU_DURATION_TOLERANCE_SECONDS = 8

    private fun kuGou(title: String, artist: String, durationMs: Long): List<SyncedLine>? {
        val seconds = (durationMs / 1000).toInt()
        val keyword = stripParenthetical(title) + " - " + stripParenthetical(artist)

        var candidate: Pair<String, String>? = null
        val hashes = searchKugouSongs(keyword, seconds).orEmpty()
        for (hash in hashes) {
            candidate = searchKugouLyrics(hash = hash)?.firstOrNull()
            if (candidate != null) break
        }
        if (candidate == null) {
            candidate = searchKugouLyrics(keyword = keyword, seconds = seconds)?.firstOrNull()
        }
        val (id, accessKey) = candidate ?: return null
        val lrc = downloadKugou(id, accessKey) ?: return null
        return parseLrc(stripKugouCredits(lrc)).takeIf { it.isNotEmpty() }
    }

    private fun stripParenthetical(value: String): String =
        value.replace(Regex("""[(（].*?[)）]"""), "").trim().ifBlank { value }

    private fun searchKugouSongs(keyword: String, seconds: Int): List<String>? {
        val url = "https://mobileservice.kugou.com/api/v3/search/song" +
            "?version=9108&plat=0&pagesize=8&showtype=0&keyword=" + enc(keyword)
        val body = httpGet(url) ?: return null
        val info = try {
            JSONObject(body).optJSONObject("data")?.optJSONArray("info")
        } catch (e: Exception) {
            null
        } ?: return null
        val songs = ArrayList<Pair<String, Int>>()
        for (i in 0 until info.length()) {
            val item = info.optJSONObject(i) ?: continue
            val hash = item.optString("hash")
            if (hash.isBlank()) continue
            songs += hash to item.optInt("duration", -1)
        }
        return songs
            .filter { seconds <= 0 || it.second < 0 ||
                kotlin.math.abs(it.second - seconds) <= KUGOU_DURATION_TOLERANCE_SECONDS }
            .sortedBy { if (it.second < 0) Int.MAX_VALUE else kotlin.math.abs(it.second - seconds) }
            .map { it.first }
    }

    private fun searchKugouLyrics(
        hash: String? = null,
        keyword: String? = null,
        seconds: Int = -1
    ): List<Pair<String, String>>? {
        val url = StringBuilder("https://lyrics.kugou.com/search?ver=1&man=yes&client=pc")
        when {
            hash != null -> url.append("&hash=").append(enc(hash))
            keyword != null -> {
                url.append("&keyword=").append(enc(keyword))
                if (seconds > 0) url.append("&duration=").append(seconds * 1000)
            }
            else -> return null
        }
        val body = httpGet(url.toString()) ?: return null
        val candidates = try {
            JSONObject(body).optJSONArray("candidates")
        } catch (e: Exception) {
            null
        } ?: return null
        val out = ArrayList<Pair<String, String>>()
        for (i in 0 until candidates.length()) {
            val item = candidates.optJSONObject(i) ?: continue
            val id = item.optString("id")
            val key = item.optString("accesskey")
            if (id.isNotBlank() && key.isNotBlank()) out += id to key
        }
        return out
    }

    private fun downloadKugou(id: String, accessKey: String): String? {
        val url = "https://lyrics.kugou.com/download?fmt=lrc&charset=utf8&client=pc&ver=1" +
            "&id=" + enc(id) + "&accesskey=" + enc(accessKey)
        val body = httpGet(url) ?: return null
        val content = try {
            JSONObject(body).optString("content")
        } catch (e: Exception) {
            null
        } ?: return null
        if (content.isBlank()) return null
        return try {
            String(java.util.Base64.getDecoder().decode(content), Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    private val KUGOU_STAMPED = Regex("""\[\d{2}:\d{2}\.\d{2,3}].*""")
    private val KUGOU_CREDIT = Regex(""".+][^\[]+[:：].+""")

    /** KuGou files open/close with songwriter credits stamped as lyric lines; cut them like MH Music does. */
    private fun stripKugouCredits(lrc: String): String {
        val lines = lrc.lineSequence().filter { KUGOU_STAMPED.matches(it) }.toList()
        if (lines.isEmpty()) return ""
        val headLimit = minOf(30, lines.lastIndex)
        val headCut = (headLimit downTo 0).firstOrNull { KUGOU_CREDIT.matches(lines[it]) }
            ?.let { it + 1 } ?: 0
        val body = lines.drop(headCut)
        if (body.isEmpty()) return ""
        val tailLimit = minOf(30, body.lastIndex)
        val tailCut = (0..tailLimit).firstOrNull { KUGOU_CREDIT.matches(body[body.lastIndex - it]) }
            ?.let { it + 1 } ?: 0
        return body.dropLast(tailCut).joinToString("\n")
    }

    // ------------------------------------------------------------------
    // LRCLIB — exact get keyed on title + artist + duration, then a fuzzy
    // search that keeps the hit closest in length (MH Music's LrcLib)
    // ------------------------------------------------------------------

    private fun lrcLib(rawTitle: String, rawArtist: String, durationMs: Long): LyricsResult? {
        val title = cleanForLrcLib(rawTitle)
        val artist = cleanForLrcLib(rawArtist)
        val seconds = (durationMs / 1000).toInt()

        var plainFallback: LyricsResult.Plain? = null

        // Exact match.
        val exactUrl = StringBuilder("https://lrclib.net/api/get")
            .append("?track_name=").append(enc(title))
            .append("&artist_name=").append(enc(artist))
        if (seconds > 0) exactUrl.append("&duration=").append(seconds)
        httpGetJson(exactUrl.toString())?.let { obj ->
            val synced = obj.optString("syncedLyrics")
            if (synced.isNotBlank()) {
                val lines = parseLrc(synced)
                if (lines.any { it.text.isNotBlank() }) return LyricsResult.Synced(lines)
            }
            val plain = obj.optString("plainLyrics")
            if (plain.isNotBlank()) plainFallback = LyricsResult.Plain(plain.trim())
        }

        // Fuzzy search, closest duration wins.
        val searchUrl = "https://lrclib.net/api/search?track_name=" + enc(title) +
            "&artist_name=" + enc(artist)
        val hits = httpGetJsonArray(searchUrl)
        if (hits != null) {
            var bestSynced: String? = null
            var bestDiff = Long.MAX_VALUE
            for (i in 0 until hits.length()) {
                val hit = hits.optJSONObject(i) ?: continue
                val synced = hit.optString("syncedLyrics")
                if (synced.isBlank()) {
                    if (plainFallback == null) {
                        val plain = hit.optString("plainLyrics")
                        if (plain.isNotBlank()) plainFallback = LyricsResult.Plain(plain.trim())
                    }
                    continue
                }
                val diff = if (seconds > 0) {
                    val d = hit.optDouble("duration", -1.0)
                    if (d >= 0) kotlin.math.abs((d - seconds) * 1000).toLong() else Long.MAX_VALUE - 1
                } else {
                    0L
                }
                if (bestSynced == null || diff < bestDiff) {
                    bestSynced = synced
                    bestDiff = diff
                }
            }
            bestSynced?.let { synced ->
                val lines = parseLrc(synced)
                if (lines.any { it.text.isNotBlank() }) return LyricsResult.Synced(lines)
            }
        }
        return plainFallback
    }

    // ------------------------------------------------------------------
    // HTTP plumbing (6s deadlines, like MH Music's lyrics client)
    // ------------------------------------------------------------------

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun httpGetJson(url: String): JSONObject? =
        httpGet(url)?.let { text -> try { JSONObject(text) } catch (e: Exception) { null } }

    private fun httpGetJsonArray(url: String): JSONArray? =
        httpGet(url)?.let { text -> try { JSONArray(text) } catch (e: Exception) { null } }

    private fun httpGet(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                setRequestProperty("User-Agent", AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) null
            else connection.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            Log.w(TAG, "Lyrics fetch failed: ${e.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }
}
