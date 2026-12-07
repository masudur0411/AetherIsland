/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * MH fork addition (2026): lyrics for the expanded music card. Lyrics come
 * from the MH Music provider chain (see util/Lyrics.kt). Live karaoke
 * tracking — when a source provides word timings (Apple TTML, QQ QRC), the
 * words of the playing line light up one by one as they are sung; the playing
 * line is highlighted either way. Plain (unsynced) lyrics fall back to a
 * small scrollable area.
 *
 * v5: tapping the lyrics swaps the card to a lyrics-only focus view — no
 * artwork backdrop, just a small cover + the song name on top and at most
 * four lines (previous, current, next two), changing line by line with the
 * song. Tapping the focus view returns to the full music card.
 */

package com.agupta07505.smartisland.ui.expanded

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agupta07505.smartisland.ui.IslandText as Text
import androidx.compose.material3.Text as MaterialText
import com.agupta07505.smartisland.util.Lyrics
import com.agupta07505.smartisland.util.LyricsResult
import com.agupta07505.smartisland.util.SyncedLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface LyricsUi {
    data object Loading : LyricsUi
    data object NotFound : LyricsUi
    data class Synced(val lines: List<SyncedLine>) : LyricsUi
    data class Plain(val text: String) : LyricsUi
}

@Composable
private fun rememberLyricsUi(title: String?, artist: String?, durationMs: Long): LyricsUi {
    val trackTitle = title?.takeIf { it.isNotBlank() }
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    com.agupta07505.smartisland.util.LyricsDiskCache.init(java.io.File(appContext.filesDir, "lyrics"))
    val ui by produceState<LyricsUi>(LyricsUi.Loading, trackTitle, artist, durationMs / 1000) {
        if (trackTitle == null) {
            value = LyricsUi.NotFound
            return@produceState
        }
        val result = withContext(Dispatchers.IO) { Lyrics.fetch(trackTitle, artist, durationMs) }
        value = when (result) {
            is LyricsResult.Synced -> LyricsUi.Synced(result.lines)
            is LyricsResult.Plain -> LyricsUi.Plain(result.text)
            LyricsResult.NotFound -> LyricsUi.NotFound
        }
    }
    return ui
}

/**
 * The playing line with its karaoke sweep: words already sung render bright
 * and semi-bold; words still to come stay dim. The sung count only changes
 * when the playhead crosses a word, so this recomposes at word rate.
 */
@Composable
private fun SweptLineText(
    line: SyncedLine,
    position: LongState,
    palette: IslandPalette,
    fontSize: TextUnit
) {
    val sungCount by remember(line) {
        derivedStateOf { line.words.count { it.startMs <= position.longValue } }
    }
    val swept = remember(line, sungCount) {
        buildAnnotatedString {
            line.words.forEachIndexed { wordIndex, word ->
                if (wordIndex > 0) append(" ")
                withStyle(
                    SpanStyle(
                        color = if (wordIndex < sungCount) {
                            palette.text
                        } else {
                            palette.text.copy(alpha = 0.4f)
                        },
                        fontWeight = if (wordIndex < sungCount) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Normal
                        }
                    )
                ) { append(word.text) }
            }
        }
    }
    MaterialText(
        text = swept,
        fontSize = fontSize,
        lineHeight = fontSize * 1.35f,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}

/** The current line index for [lines] at the playhead (0 before the first line starts). */
@Composable
private fun rememberCurrentLineIndex(lines: List<SyncedLine>, position: LongState): Int {
    val currentIndex by remember(lines) {
        derivedStateOf {
            val idx = lines.indexOfLast { it.timeMs <= position.longValue }
            if (idx < 0) 0 else idx
        }
    }
    return currentIndex
}

@Composable
fun LyricsSection(
    title: String?,
    artist: String?,
    durationMs: Long,
    position: LongState,
    onTap: () -> Unit = {}
) {
    val palette = LocalIslandPalette.current
    val ui = rememberLyricsUi(title, artist, durationMs)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // MH fork: taps inside the lyrics block are consumed here (they used to
            // bubble to the card and open the player app). A tap switches the card
            // to the lyrics-only focus view.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
    ) {
        val shareContext = androidx.compose.ui.platform.LocalContext.current
        val shareIndex = (ui as? LyricsUi.Synced)?.let { rememberCurrentLineIndex(it.lines, position) } ?: 0
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                "LYRICS",
                color = palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            val shareable = ui is LyricsUi.Synced || ui is LyricsUi.Plain
            if (shareable) {
                Text(
                    "Share card",
                    color = palette.text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val picked = when (val u = ui) {
                                is LyricsUi.Synced -> com.agupta07505.smartisland.util.LyricsShare.pickSynced(u.lines, shareIndex)
                                is LyricsUi.Plain -> com.agupta07505.smartisland.util.LyricsShare.pickPlain(u.text)
                                else -> emptyList()
                            }
                            com.agupta07505.smartisland.util.LyricsShare.share(
                                shareContext,
                                title?.takeIf { it.isNotBlank() } ?: "Song",
                                artist,
                                picked
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        // Aether v1.2.2: the lyrics display is its own tap target for the focus view
        // (see lyricsFocusTap below). The header row above keeps the section's
        // clickable; the lines themselves sit inside scrollable containers, which
        // used to keep taps on them from ever reaching that clickable.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .lyricsFocusTap(onTap)
        ) {
        when (val state = ui) {
            LyricsUi.Loading -> Text(
                "Loading lyrics…",
                color = palette.textSecondary,
                fontSize = 12.sp
            )
            LyricsUi.NotFound -> Text(
                "Lyrics not found for this song",
                color = palette.textSecondary,
                fontSize = 12.sp
            )
            is LyricsUi.Plain -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    state.text,
                    color = palette.text.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
            is LyricsUi.Synced -> {
                val listState = rememberLazyListState()
                val currentIndex = rememberCurrentLineIndex(state.lines, position)
                LaunchedEffect(currentIndex) {
                    if (state.lines.isNotEmpty()) {
                        listState.animateScrollToItem(maxOf(0, currentIndex - 2))
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                ) {
                    itemsIndexed(state.lines) { index, line ->
                        val active = index == currentIndex
                        if (active && line.words.isNotEmpty()) {
                            SweptLineText(line, position, palette, 15.sp)
                        } else {
                            Text(
                                line.text.ifBlank { "♪" },
                                color = if (active) palette.text else palette.textSecondary,
                                fontSize = if (active) 15.sp else 13.sp,
                                lineHeight = 20.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/**
 * Aether v1.2.2: tap target for the lyrics display area. The synced line list (and
 * the plain-text scroller) are scrollable, and a scrollable child keeps the taps
 * that land on it away from the section Column's own clickable — so taps on the
 * lines never reached the focus view. This watcher runs in the INITIAL pointer
 * pass, ahead of the child's scroll handling: it fires [onTap] when a press is
 * released without ever moving past the touch slop, and it consumes nothing, so
 * scrolling the lines, the karaoke auto-scroll and every other control on the
 * card behave exactly as before.
 */
private fun Modifier.lyricsFocusTap(onTap: () -> Unit): Modifier =
    pointerInput(onTap) {
        awaitEachGesture {
            val down = awaitFirstDown(pass = PointerEventPass.Initial)
            var scrolled = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    scrolled = true
                }
                if (change.changedToUp()) {
                    if (!scrolled) onTap()
                    break
                }
                if (!change.pressed) break
            }
        }
    }

/**
 * MH fork (v5): the lyrics-only focus view that replaces the whole music card
 * when the lyrics are tapped. No artwork backdrop — a small cover and the
 * song name on top, then at most four lines at a time (previous, current,
 * next two), moving line by line with the song. Tapping anywhere returns to
 * the full music card.
 */
@Composable
fun LyricsFocusView(
    title: String?,
    artist: String?,
    durationMs: Long,
    position: LongState,
    songTitle: String,
    artBitmap: ImageBitmap?,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalIslandPalette.current
    val ui = rememberLyricsUi(title, artist, durationMs)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onExit
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (artBitmap != null) {
                Image(
                    bitmap = artBitmap,
                    contentDescription = "Album cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
            Text(
                songTitle,
                color = palette.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "LYRICS",
            color = palette.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        when (val state = ui) {
            LyricsUi.Loading -> Text(
                "Loading lyrics…",
                color = palette.textSecondary,
                fontSize = 13.sp
            )
            LyricsUi.NotFound -> Text(
                "Lyrics not found for this song",
                color = palette.textSecondary,
                fontSize = 13.sp
            )
            is LyricsUi.Plain -> Text(
                state.text,
                color = palette.text.copy(alpha = 0.9f),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            is LyricsUi.Synced -> {
                val currentIndex = rememberCurrentLineIndex(state.lines, position)
                Crossfade(
                    targetState = currentIndex,
                    animationSpec = tween(250),
                    label = "lyricsFocusLine"
                ) { index ->
                    Column {
                        for (i in (index - 1)..(index + 2)) {
                            val line = state.lines.getOrNull(i) ?: continue
                            when {
                                i == index && line.words.isNotEmpty() ->
                                    SweptLineText(line, position, palette, 17.sp)
                                i == index -> Text(
                                    line.text.ifBlank { "♪" },
                                    color = palette.text,
                                    fontSize = 17.sp,
                                    lineHeight = 23.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                                else -> Text(
                                    line.text.ifBlank { "♪" },
                                    color = palette.textSecondary.copy(
                                        alpha = if (i == index + 1) 0.85f else 0.55f
                                    ),
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Tap to go back",
            color = palette.textSecondary.copy(alpha = 0.7f),
            fontSize = 10.sp
        )
    }
}
