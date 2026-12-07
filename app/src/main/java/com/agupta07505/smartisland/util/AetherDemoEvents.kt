/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import com.agupta07505.smartisland.data.INotificationRepository
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import com.agupta07505.smartisland.model.AetherThemes
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.model.IslandNotification
import com.agupta07505.smartisland.model.IslandNotificationAction
import com.agupta07505.smartisland.model.NotificationMedia
import com.agupta07505.smartisland.model.TransferKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Demo-tab samples for the Aether feature sets (v1.1 and v1.2), posted into the notification repository exactly
 * like [DemoEvents] samples — nothing touches the system shade. All keys start with [DemoEvents.KEY_PREFIX], so
 * the Demo tab's "Clear all demo cards" removes them too.
 *
 * Two samples kinds:
 *  - Card samples post one card (the fixed-slots sample posts its music + timer pair).
 *  - Look samples (a theme, a charging-animation style) also apply that look through the settings repository —
 *    that is the only honest way to preview a settings-driven look. The user's own look is remembered in memory
 *    and written back when the sample is cleared, when another look sample replaces it, or on Clear all. Only
 *    one look sample is active at a time. If the app process dies while a look sample is showing, the preview
 *    look simply stays selected, like any theme the user picks in Settings.
 *
 * Settings-level behaviours a card cannot show (position presets, per-app time windows and edge colour, the
 * offline lyrics cache, privacy dots, invisible idle, gesture actions, the per-app gate) have no sample here.
 */
object AetherDemoEvents {
    const val KEY_PREFIX = "demo_aether_"
    const val CATEGORY_V11 = "Aether v1.1"
    const val CATEGORY_V12 = "Aether v1.2"

    enum class OverrideKind { NONE, THEME, CHARGE_STYLE }

    enum class Sample(
        val id: String,
        val category: String,
        val title: String,
        val overrideKind: OverrideKind = OverrideKind.NONE,
        val themeId: String = "",
        val chargeStyleId: String = ""
    ) {
        MUSIC_EQ("music_eq", CATEGORY_V11, "Music — equalizer + spinning art"),
        CALL_ONGOING("call_ongoing", CATEGORY_V11, "Call — timer + speakerphone"),
        TIMER_CARD("timer_card", CATEGORY_V11, "Timer card"),
        SCREENSHOT_CARD("screenshot_card", CATEGORY_V11, "Screenshot card"),
        CHARGING_WATT("charging_watt", CATEGORY_V11, "Charging — wattage + time to full"),
        PROGRESS_PINNED("progress_pinned", CATEGORY_V11, "Progress card — pinned"),
        QUICK_ACCESS("quick_access", CATEGORY_V11, "Quick access row"),

        THEME_AURORA("theme_aurora", CATEGORY_V12, "Theme — Aurora", OverrideKind.THEME, themeId = "aurora"),
        THEME_SUNSET("theme_sunset", CATEGORY_V12, "Theme — Sunset", OverrideKind.THEME, themeId = "sunset"),
        THEME_OCEAN("theme_ocean", CATEGORY_V12, "Theme — Ocean", OverrideKind.THEME, themeId = "ocean"),
        CHARGE_PULSE("charge_pulse", CATEGORY_V12, "Charging animation — Pulse", OverrideKind.CHARGE_STYLE, chargeStyleId = "pulse"),
        CHARGE_WAVE("charge_wave", CATEGORY_V12, "Charging animation — Wave", OverrideKind.CHARGE_STYLE, chargeStyleId = "wave"),
        CHARGE_BOLT("charge_bolt", CATEGORY_V12, "Charging animation — Bolt", OverrideKind.CHARGE_STYLE, chargeStyleId = "bolt"),
        MUSIC_ART_EDGE("music_art_edge", CATEGORY_V12, "Music — edge from album art"),
        KARAOKE_LYRICS("karaoke_lyrics", CATEGORY_V12, "Music — karaoke lyrics"),
        FIXED_SLOTS("fixed_slots", CATEGORY_V12, "Music + timer — fixed slots");

        val isOverride: Boolean get() = overrideKind != OverrideKind.NONE
    }

    val samples: List<Sample> = Sample.entries.toList()

    fun keyFor(sample: Sample): String = KEY_PREFIX + sample.id

    /** Every card key a sample posts (the fixed-slots pair posts two). */
    fun keysFor(sample: Sample): List<String> =
        if (sample == Sample.FIXED_SLOTS) {
            listOf(keyFor(sample) + "_music", keyFor(sample) + "_timer")
        } else {
            listOf(keyFor(sample))
        }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** The look sample currently applied, if any; the Demo tab reads it for the rows' Show/Clear state. */
    val activeOverride = MutableStateFlow<Sample?>(null)

    /** The user's own look, remembered while a look sample is applied. In memory only, see the class doc. */
    private var savedLook: SavedLook? = null

    private data class SavedLook(
        val pillColor: Long,
        val gradientEnabled: Boolean,
        val gradientColor: Long,
        val accentColor: Long,
        val themeId: String,
        val chargeAnimStyle: String
    )

    fun show(
        context: Context,
        repo: INotificationRepository,
        settingsRepository: SmartIslandSettingsRepository?,
        settings: SmartIslandSettings,
        sample: Sample,
        autoExpand: Boolean = true
    ) {
        if (!sample.isOverride) {
            postCards(context, repo, sample, autoExpand)
            return
        }
        val settingsRepo = settingsRepository ?: return
        if (activeOverride.value == sample) {
            // Already applied; just put the card back (it may have been swiped away on the island).
            postCards(context, repo, sample, autoExpand)
            return
        }
        scope.launch {
            val previous = activeOverride.value
            if (previous != null) {
                keysFor(previous).forEach { repo.removeNotification(it) }
                restoreLook(settingsRepo)
            }
            if (savedLook == null) {
                savedLook = SavedLook(
                    pillColor = settings.pillColor,
                    gradientEnabled = settings.expandedGradientEnabled,
                    gradientColor = settings.expandedGradientColor,
                    accentColor = settings.aetherAccentColor,
                    themeId = settings.aetherThemeId,
                    chargeAnimStyle = settings.aetherChargeAnimStyle
                )
            }
            when (sample.overrideKind) {
                OverrideKind.THEME -> AetherThemes.byId(sample.themeId)?.let { theme ->
                    settingsRepo.setPillColor(theme.pillColor)
                    settingsRepo.setExpandedGradientEnabled(theme.gradientColor != null)
                    theme.gradientColor?.let { settingsRepo.setExpandedGradientColor(it) }
                    settingsRepo.setAetherAccentColor(theme.accent)
                    settingsRepo.setAetherThemeId(theme.id)
                }
                OverrideKind.CHARGE_STYLE -> settingsRepo.setAetherChargeAnimStyle(sample.chargeStyleId)
                OverrideKind.NONE -> Unit
            }
            activeOverride.value = sample
            postCards(context, repo, sample, autoExpand)
        }
    }

    fun clear(
        repo: INotificationRepository,
        settingsRepository: SmartIslandSettingsRepository?,
        sample: Sample
    ) {
        keysFor(sample).forEach { repo.removeNotification(it) }
        if (sample.isOverride && activeOverride.value == sample) {
            val settingsRepo = settingsRepository ?: return
            scope.launch {
                restoreLook(settingsRepo)
                savedLook = null
                activeOverride.value = null
            }
        }
    }

    /** Puts the user's look back after the Demo tab's Clear all (the cards themselves go via [DemoEvents.clearAll]). */
    fun restoreOverride(settingsRepository: SmartIslandSettingsRepository) {
        if (activeOverride.value == null) return
        scope.launch {
            restoreLook(settingsRepository)
            savedLook = null
            activeOverride.value = null
        }
    }

    private suspend fun restoreLook(settingsRepo: SmartIslandSettingsRepository) {
        val saved = savedLook ?: return
        settingsRepo.setPillColor(saved.pillColor)
        settingsRepo.setExpandedGradientEnabled(saved.gradientEnabled)
        settingsRepo.setExpandedGradientColor(saved.gradientColor)
        settingsRepo.setAetherAccentColor(saved.accentColor)
        settingsRepo.setAetherThemeId(saved.themeId)
        settingsRepo.setAetherChargeAnimStyle(saved.chargeAnimStyle)
    }

    private fun postCards(
        context: Context,
        repo: INotificationRepository,
        sample: Sample,
        autoExpand: Boolean
    ) {
        build(context, sample).forEach { repo.postNotification(it, autoExpand = autoExpand) }
    }

    private fun noop(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent("com.agupta07505.smartisland.action.DEMO_NOOP").setPackage(context.packageName),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun build(context: Context, sample: Sample): List<IslandNotification> {
        val now = System.currentTimeMillis()
        val key = keyFor(sample)
        val pi = noop(context)
        fun button(title: String) = IslandNotificationAction(title = title, pendingIntent = pi)
        fun music(cardKey: String, title: String, artist: String, art: Bitmap, positionMs: Long) = IslandNotification(
            key = cardKey, packageName = "com.spotify.music", appName = "Music",
            title = title, text = artist,
            icon = art, largeIcon = art,
            actionIntents = listOf(button("Previous"), button("Pause"), button("Next")),
            mediaPositionMs = positionMs, mediaDurationMs = 243_000L, mediaIsPlaying = true,
            mode = IslandMode.Music, timeMillis = now
        )
        fun charging(cardKey: String) = IslandNotification(
            key = cardKey, packageName = "com.android.systemui", appName = "System",
            title = "Plugged in", text = "78%", category = "battery_plugged_in",
            mode = IslandMode.Battery, timeMillis = now,
            chargingDetail = "18.4 W · ~42 min to full"
        )
        fun timer(cardKey: String) = IslandNotification(
            key = cardKey, packageName = "com.google.android.deskclock", appName = "Clock",
            title = "Timer", text = "05:00",
            actionIntents = listOf(button("Pause"), button("Stop")),
            mode = IslandMode.Timer, timeMillis = now + 300_000L
        )

        return when (sample) {
            Sample.MUSIC_EQ -> listOf(
                music(key, "Midnight City", "M83", artwork(0xFF1D4ED8.toInt(), 0xFF7C3AED.toInt()), 92_000L)
            )
            Sample.CALL_ONGOING -> listOf(
                IslandNotification(
                    // No Answer action: the card is an ongoing call, so it shows the call timer and,
                    // with no speaker button of its own, the island's speakerphone toggle.
                    key = key, packageName = "com.google.android.dialer", appName = "Phone",
                    title = "Alex Morgan", text = "Active call",
                    actionIntents = listOf(button("Mute"), button("End call")),
                    mode = IslandMode.IncomingCall, timeMillis = now - 75_000L
                )
            )
            Sample.TIMER_CARD -> listOf(timer(key))
            Sample.SCREENSHOT_CARD -> listOf(
                IslandNotification(
                    // Same shape ScreenshotWatcher posts: the picture plus Share / Edit / Delete.
                    // The demo buttons are inert, like every demo card's buttons.
                    key = key, packageName = "com.android.systemui", appName = "System",
                    title = "Screenshot", text = "Screenshot_2026-12-06.png",
                    media = listOf(NotificationMedia(sampleScreenshot())),
                    actionIntents = listOf(button("Share"), button("Edit"), button("Delete")),
                    mode = IslandMode.Notification, timeMillis = now
                )
            )
            Sample.CHARGING_WATT -> listOf(charging(key))
            Sample.PROGRESS_PINNED -> listOf(
                IslandNotification(
                    key = key, packageName = "com.android.chrome", appName = "Chrome",
                    title = "holiday-video.mp4", text = "62% • 4.2 MB/s",
                    progress = 62, progressMax = 100,
                    mode = IslandMode.DownloadUpload, transferKind = TransferKind.DOWNLOAD,
                    transferDetail = "4.2 MB/s • 3 min left",
                    pinned = true, timeMillis = now
                )
            )
            Sample.QUICK_ACCESS -> listOf(
                IslandNotification(
                    // Any expanded card carries the quick access row under it; this sample exists
                    // so the row is one tap away.
                    key = key, packageName = "com.google.android.apps.messaging", appName = "Messages",
                    title = "Sam", text = "Are we still on for tonight?",
                    bigText = "Are we still on for tonight? I booked the table for 8, let me know if that works.",
                    mode = IslandMode.Notification, timeMillis = now
                )
            )
            Sample.THEME_AURORA, Sample.THEME_SUNSET, Sample.THEME_OCEAN -> listOf(
                IslandNotification(
                    key = key, packageName = "com.google.android.apps.messaging", appName = "Messages",
                    title = "${AetherThemes.byId(sample.themeId)?.label ?: sample.themeId} theme",
                    text = "Sample card in this look — clear the sample to get your look back",
                    mode = IslandMode.Notification, timeMillis = now
                )
            )
            Sample.CHARGE_PULSE, Sample.CHARGE_WAVE, Sample.CHARGE_BOLT -> listOf(charging(key))
            Sample.MUSIC_ART_EDGE -> listOf(
                music(key, "Blinding Lights", "The Weeknd", artwork(0xFFF59E0B.toInt(), 0xFFDC2626.toInt()), 35_000L)
            )
            Sample.KARAOKE_LYRICS -> listOf(
                music(key, "Midnight City", "M83", artwork(0xFF0D9488.toInt(), 0xFF22C55E.toInt()), 45_000L)
            )
            Sample.FIXED_SLOTS -> listOf(
                music(key + "_music", "Midnight City", "M83", artwork(0xFF1D4ED8.toInt(), 0xFF7C3AED.toInt()), 92_000L),
                timer(key + "_timer")
            )
        }
    }

    /** A small generated album cover: diagonal gradient with a vinyl disc on it. */
    private fun artwork(topColor: Int, bottomColor: Int): Bitmap {
        val size = 288
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(), topColor, bottomColor, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null
        val centre = size / 2f
        paint.color = 0x2EFFFFFF
        canvas.drawCircle(centre, centre, size * 0.36f, paint)
        paint.color = 0xFF101418.toInt()
        canvas.drawCircle(centre, centre, size * 0.32f, paint)
        paint.color = 0x33FFFFFF
        canvas.drawCircle(centre, centre, size * 0.23f, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(centre, centre, size * 0.06f, paint)
        return bmp
    }

    /** A small generated picture standing in for a screenshot: pale screen, bars and blocks. */
    private fun sampleScreenshot(): Bitmap {
        val w = 360
        val h = 640
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = 0xFFF2F5F9.toInt()
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.color = 0xFF2563EB.toInt()
        canvas.drawRect(0f, 0f, w.toFloat(), 84f, paint)
        paint.color = Color.WHITE
        paint.textSize = 30f
        canvas.drawText("Sample screenshot", 24f, 54f, paint)
        val block = RectF()
        listOf(0xFFCBD5E1, 0xFF93C5FD, 0xFFE2E8F0, 0xFFBFDBFE, 0xFFE2E8F0).forEachIndexed { i, color ->
            paint.color = color.toInt()
            val top = 116f + i * 100f
            block.set(24f, top, w - 24f, top + 76f)
            canvas.drawRoundRect(block, 16f, 16f, paint)
        }
        return bmp
    }
}
