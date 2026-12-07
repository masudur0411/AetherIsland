package com.agupta07505.smartisland.model

import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.util.LyricsDiskCache
import com.agupta07505.smartisland.util.LyricsResult
import com.agupta07505.smartisland.util.LyricsShare
import com.agupta07505.smartisland.util.SyncedLine
import com.agupta07505.smartisland.util.SyncedWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AetherModelTest {
    private fun card(mode: IslandMode, key: String) =
        IslandNotification(key = key, packageName = "p.$key", appName = key, title = key, text = "", timeMillis = 0L, mode = mode)

    @Test
    fun scheduleWindowSameDayAndOvernight() {
        val day = AetherAppRules.Window(9 * 60, 21 * 60)
        assertTrue(day.contains(12 * 60)); assertTrue(!day.contains(22 * 60)); assertTrue(!day.contains(8 * 60 + 59))
        val night = AetherAppRules.Window(22 * 60, 6 * 60)
        assertTrue(night.contains(23 * 60)); assertTrue(night.contains(5 * 60)); assertTrue(!night.contains(12 * 60))
    }

    @Test
    fun closedPackagesFollowTheClock() {
        val raw = AetherAppRules.serializeSchedules(mapOf("a.b" to AetherAppRules.Window(540, 1260), "c.d" to AetherAppRules.Window(1320, 360)))
        assertEquals(setOf("c.d"), AetherAppRules.closedPackagesNow(raw, 12 * 60))
        assertEquals(setOf("a.b"), AetherAppRules.closedPackagesNow(raw, 23 * 60 + 30))
        assertEquals(emptySet<String>(), AetherAppRules.closedPackagesNow("", 100))
    }

    @Test
    fun badScheduleEntriesAreIgnored() {
        assertTrue(AetherAppRules.parseSchedules("x|abc|10;|1|2;y|5000|1;z|60|120").keys == setOf("z"))
    }

    @Test
    fun stylesRoundTrip() {
        val m = mapOf("a" to 0xFFFF0000L, "b" to 0xFF00FF00L)
        assertEquals(m, AetherAppRules.parseStyles(AetherAppRules.serializeStyles(m)))
    }

    @Test
    fun positionPresetsRoundTripAndSlotUpdate() {
        val p = AetherPositionPreset("Mine", 120f, 30f, 5f, 14f)
        val raw = AetherPositionPresets.withSlot("", 1, p)
        val slots = AetherPositionPresets.parse(raw)
        assertNull(slots[0]); assertEquals(p, slots[1]); assertNull(slots[2])
        assertNull(AetherPositionPresets.parse(AetherPositionPresets.withSlot(raw, 1, null))[1])
    }

    @Test
    fun edgePriorityIsAppThenAlbumThenTheme() {
        val styles = mapOf("pkg" to 0xFF123456L)
        assertEquals(0xFF123456L, AetherEdge.resolve(styles, "pkg", true, true, 10f, 1f, 0xFFAAAAAAL))
        val art = AetherEdge.resolve(styles, "other", true, true, 120f, 0.9f, 0xFFAAAAAAL)
        assertEquals(AetherEdge.artEdge(120f, 0.9f), art)
        assertEquals(0xFFAAAAAAL, AetherEdge.resolve(styles, "other", false, true, 120f, 0.9f, 0xFFAAAAAAL))
        assertNull(AetherEdge.resolve(styles, "other", true, false, null, 0f, 0L))
    }

    @Test
    fun hsvConversion() {
        assertEquals(0xFFFF0000L, AetherEdge.hsvToArgb(0f, 1f, 1f))
        assertEquals(0xFF00FF00L, AetherEdge.hsvToArgb(120f, 1f, 1f))
        assertEquals(0xFF0000FFL, AetherEdge.hsvToArgb(240f, 1f, 1f))
    }

    @Test
    fun fixedSlotsPlaceMusicAndTimer() {
        val list = listOf(card(IslandMode.Notification, "n"), card(IslandMode.Timer, "t"), card(IslandMode.Music, "m"))
        assertEquals(listOf("m", "t", "n"), AetherFixedSlots.apply(list, AetherFixedSlots.MUSIC_MAIN).map { it.key })
        assertEquals(listOf("t", "m", "n"), AetherFixedSlots.apply(list, AetherFixedSlots.TIMER_MAIN).map { it.key })
        assertEquals(list, AetherFixedSlots.apply(list, AetherFixedSlots.OFF))
    }

    @Test
    fun fixedSlotsLeaveCallsOnTop() {
        val list = listOf(card(IslandMode.IncomingCall, "c"), card(IslandMode.Timer, "t"), card(IslandMode.Music, "m"))
        assertEquals(list, AetherFixedSlots.apply(list, AetherFixedSlots.MUSIC_MAIN))
    }

    @Test
    fun chargeStyleFallsBackToClassic() {
        assertEquals("wave", AetherChargeStyles.normalize("wave"))
        assertEquals("classic", AetherChargeStyles.normalize("nonsense"))
    }

    @Test
    fun lyricsDiskCacheRoundTrip() {
        val synced = LyricsResult.Synced(listOf(
            SyncedLine(1000, "hello", listOf(SyncedWord(1000, 1500, "hello")), 2000),
            SyncedLine(3000, "नमस्ते")
        ))
        val back = LyricsDiskCache.decode(LyricsDiskCache.encode(synced)) as LyricsResult.Synced
        assertEquals(synced.lines, back.lines)
        val plain = LyricsResult.Plain("a\nb")
        assertEquals(plain, LyricsDiskCache.decode(LyricsDiskCache.encode(plain)))
        assertNull(LyricsDiskCache.decode(LyricsDiskCache.encode(LyricsResult.NotFound)))
    }

    @Test
    fun shareLinePicking() {
        val lines = listOf(SyncedLine(0, "a"), SyncedLine(1, ""), SyncedLine(2, "b"), SyncedLine(3, "c"), SyncedLine(4, "d"), SyncedLine(5, "e"))
        assertEquals(listOf("b", "c", "d", "e"), LyricsShare.pickSynced(lines, 2))
        assertEquals(listOf("x", "y"), LyricsShare.pickPlain("x\n\n y \n", 5))
    }

    @Test
    fun newSettingsSurviveBackupJson() {
        val s = SmartIslandSettings.Default.copy(
            aetherV12 = AetherV12(
                themeId = "ocean", accentColor = 0xFF22D3EEL, albumEdgeEnabled = false,
                positionPresets = "A|100.0|30.0|0.0|10.0;;", chargeAnimStyle = "wave",
                appSchedules = "com.x|540|1260", appStyles = "com.x|4278190335", fixedSlotMode = 2
            ),
            aetherEqualizerEnabled = false
        )
        val back = SmartIslandSettings.fromJson(s.toJson("test"))
        assertEquals(s.aetherThemeId, back.aetherThemeId)
        assertEquals(s.aetherAccentColor, back.aetherAccentColor)
        assertEquals(false, back.aetherAlbumEdgeEnabled)
        assertEquals(s.aetherPositionPresets, back.aetherPositionPresets)
        assertEquals("wave", back.aetherChargeAnimStyle)
        assertEquals(s.aetherAppSchedules, back.aetherAppSchedules)
        assertEquals(s.aetherAppStyles, back.aetherAppStyles)
        assertEquals(2, back.aetherFixedSlotMode)
        assertEquals(false, back.aetherEqualizerEnabled)
    }
}
