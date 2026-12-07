/*
 * Aether Island v1.2 — pure logic for island themes, position presets, per-app
 * style, per-app time windows and the island edge colour. No Android types, so
 * it is unit-tested on the JVM.
 */

package com.agupta07505.smartisland.model

import java.util.Calendar

/**
 * Aether v1.2 settings, kept in ONE constructor parameter of SmartIslandSettings: the JVM allows at most
 * 255 argument slots per method and that data class is close to it, so loose fields would break class loading.
 */
data class AetherV12(
    val themeId: String = "classic",
    val accentColor: Long = 0L,
    val albumEdgeEnabled: Boolean = true,
    val positionPresets: String = "",
    val chargeAnimStyle: String = "classic",
    val appSchedules: String = "",
    val appStyles: String = "",
    val fixedSlotMode: Int = 0
)

/** A ready-made island look: pill colour, optional expanded gradient and an edge accent. */
data class AetherTheme(
    val id: String,
    val label: String,
    val pillColor: Long,
    val gradientColor: Long?,
    val accent: Long
)

object AetherThemes {
    const val CUSTOM = "custom"

    val presets: List<AetherTheme> = listOf(
        AetherTheme("classic", "Classic black", 0xFF000000L, null, 0L),
        AetherTheme("midnight", "Midnight", 0xFF0B1026L, 0xFF3B4CCAL, 0xFF6C7BFFL),
        AetherTheme("aurora", "Aurora", 0xFF04140FL, 0xFF10B981L, 0xFF34D399L),
        AetherTheme("sunset", "Sunset", 0xFF1A0A0AL, 0xFFEF4444L, 0xFFFB923CL),
        AetherTheme("ocean", "Ocean", 0xFF03121CL, 0xFF06B6D4L, 0xFF22D3EEL),
        AetherTheme("rose", "Rose", 0xFF1A0612L, 0xFFEC4899L, 0xFFF472B6L)
    )

    /** Accent swatches for the "accent colour" row (edge of the island). */
    val accents: List<Pair<Long, String>> = listOf(
        0xFF4A8CFFL to "Azure", 0xFF6C7BFFL to "Indigo", 0xFFA855F7L to "Purple",
        0xFFF472B6L to "Pink", 0xFFEF4444L to "Red", 0xFFFB923CL to "Orange",
        0xFFFACC15L to "Yellow", 0xFF34D399L to "Green", 0xFF22D3EEL to "Cyan",
        0xFFFFFFFFL to "White"
    )

    fun byId(id: String): AetherTheme? = presets.firstOrNull { it.id == id }
}

/** One saved island position: width, height, x offset, y offset (dp). */
data class AetherPositionPreset(
    val name: String,
    val width: Float,
    val height: Float,
    val xOffset: Float,
    val yOffset: Float
)

object AetherPositionPresets {
    const val SLOTS = 3

    /** Built in, always available. */
    val builtIn: List<AetherPositionPreset> = listOf(
        AetherPositionPreset("Default", 112f, 34f, 0f, 12f),
        AetherPositionPreset("Compact", 90f, 28f, 0f, 10f),
        AetherPositionPreset("Wide", 150f, 36f, 0f, 12f)
    )

    /** Stored form: `name|w|h|x|y` per slot, joined by `;`. Empty slots are empty entries. */
    fun parse(raw: String): List<AetherPositionPreset?> {
        val parts = raw.split(';')
        return List(SLOTS) { i ->
            val f = parts.getOrNull(i)?.split('|') ?: return@List null
            if (f.size != 5) return@List null
            val w = f[1].toFloatOrNull() ?: return@List null
            val h = f[2].toFloatOrNull() ?: return@List null
            val x = f[3].toFloatOrNull() ?: return@List null
            val y = f[4].toFloatOrNull() ?: return@List null
            if (!(w.isFinite() && h.isFinite() && x.isFinite() && y.isFinite())) return@List null
            AetherPositionPreset(f[0].ifBlank { "Slot ${i + 1}" }, w, h, x, y)
        }
    }

    fun serialize(slots: List<AetherPositionPreset?>): String =
        List(SLOTS) { i ->
            slots.getOrNull(i)?.let { "${it.name.replace('|', ' ').replace(';', ' ')}|${it.width}|${it.height}|${it.xOffset}|${it.yOffset}" } ?: ""
        }.joinToString(";")

    fun withSlot(raw: String, index: Int, preset: AetherPositionPreset?): String {
        val slots = parse(raw).toMutableList()
        if (index in 0 until SLOTS) slots[index] = preset
        return serialize(slots)
    }
}

/** Per-app time windows and per-app island style, both stored as small strings in the settings. */
object AetherAppRules {
    /** A window in minutes since midnight; start > end means it runs past midnight. */
    data class Window(val startMin: Int, val endMin: Int) {
        fun contains(nowMin: Int): Boolean =
            if (startMin == endMin) true
            else if (startMin < endMin) nowMin in startMin until endMin
            else nowMin >= startMin || nowMin < endMin
    }

    fun parseSchedules(raw: String): Map<String, Window> {
        val out = LinkedHashMap<String, Window>()
        raw.split(';').forEach { entry ->
            val f = entry.split('|')
            if (f.size != 3) return@forEach
            val s = f[1].toIntOrNull() ?: return@forEach
            val e = f[2].toIntOrNull() ?: return@forEach
            if (f[0].isBlank() || s !in 0..1439 || e !in 0..1439) return@forEach
            out[f[0]] = Window(s, e)
        }
        return out
    }

    fun serializeSchedules(map: Map<String, Window>): String =
        map.entries.joinToString(";") { "${it.key}|${it.value.startMin}|${it.value.endMin}" }

    fun currentMinute(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    /** Packages whose window is closed at [nowMin]: their notifications stay out of the island. */
    fun closedPackagesNow(raw: String, nowMin: Int = currentMinute()): Set<String> =
        if (raw.isEmpty()) emptySet()
        else parseSchedules(raw).filterValues { !it.contains(nowMin) }.keys

    fun parseStyles(raw: String): Map<String, Long> {
        val out = LinkedHashMap<String, Long>()
        raw.split(';').forEach { entry ->
            val f = entry.split('|')
            if (f.size != 2 || f[0].isBlank()) return@forEach
            val c = f[1].toLongOrNull() ?: return@forEach
            out[f[0]] = c
        }
        return out
    }

    fun serializeStyles(map: Map<String, Long>): String =
        map.entries.joinToString(";") { "${it.key}|${it.value}" }

    fun minuteLabel(min: Int): String = "%02d:%02d".format(min / 60, min % 60)
}

/** Which colour the island edge takes: the app's own style, then the album art, then the theme accent. */
object AetherEdge {
    /** HSV (hue 0..360, saturation/value 0..1) to opaque ARGB. */
    fun hsvToArgb(hue: Float, saturation: Float, value: Float): Long {
        val h = ((hue % 360f) + 360f) % 360f / 60f
        val c = value * saturation
        val x = c * (1f - kotlin.math.abs(h % 2f - 1f))
        val m = value - c
        val (r, g, b) = when (h.toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun ch(v: Float) = ((v + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
        return 0xFF000000L or (ch(r).toLong() shl 16) or (ch(g).toLong() shl 8) or ch(b).toLong()
    }

    /** Edge colour for an album-art tint: the art's hue, pushed bright enough to read on black. */
    fun artEdge(hue: Float, saturation: Float): Long =
        hsvToArgb(hue, saturation.coerceIn(0.45f, 1f), 0.95f)

    fun resolve(
        appStyles: Map<String, Long>,
        packageName: String?,
        albumEdgeEnabled: Boolean,
        isMusic: Boolean,
        artHue: Float?,
        artSaturation: Float,
        themeAccent: Long
    ): Long? {
        if (packageName != null) appStyles[packageName]?.takeIf { it != 0L }?.let { return it }
        if (albumEdgeEnabled && isMusic && artHue != null) return artEdge(artHue, artSaturation)
        return themeAccent.takeIf { it != 0L }
    }
}

object AetherChargeStyles {
    val all: List<Pair<String, String>> = listOf(
        "classic" to "Classic",
        "pulse" to "Pulse",
        "wave" to "Wave",
        "bolt" to "Bolt"
    )

    fun normalize(id: String): String = if (all.any { it.first == id }) id else "classic"
}

/** Fixed slots for the dual island: music and timer keep their own side instead of following arrival order. */
object AetherFixedSlots {
    const val OFF = 0
    const val MUSIC_MAIN = 1
    const val TIMER_MAIN = 2

    fun apply(ordered: List<IslandNotification>, mode: Int): List<IslandNotification> {
        if (mode != MUSIC_MAIN && mode != TIMER_MAIN) return ordered
        if (ordered.size < 2) return ordered
        // Calls and navigation keep their top priority.
        if (ordered.any { it.mode == IslandMode.IncomingCall || it.mode == IslandMode.Navigation }) return ordered
        val music = ordered.firstOrNull { it.mode == IslandMode.Music } ?: return ordered
        val timer = ordered.firstOrNull { it.mode == IslandMode.Timer || it.mode == IslandMode.Stopwatch }
            ?: return ordered
        val pair = if (mode == MUSIC_MAIN) listOf(music, timer) else listOf(timer, music)
        return pair + ordered.filter { it !== music && it !== timer }
    }
}
