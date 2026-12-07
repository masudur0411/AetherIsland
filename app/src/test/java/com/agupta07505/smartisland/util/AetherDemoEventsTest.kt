/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import com.agupta07505.smartisland.model.AetherChargeStyles
import com.agupta07505.smartisland.model.AetherThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AetherDemoEventsTest {

    @Test
    fun sampleIdsAndKeysAreUnique() {
        val ids = AetherDemoEvents.samples.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        val keys = AetherDemoEvents.samples.flatMap { AetherDemoEvents.keysFor(it) }
        assertEquals(keys.size, keys.toSet().size)
        // Every sample card is a demo card, so Clear all and the showing count see them.
        assertTrue(keys.all { DemoEvents.isDemoKey(it) })
    }

    @Test
    fun categoriesCoverBothFeatureSets() {
        val byCategory = AetherDemoEvents.samples.groupBy { it.category }
        assertEquals(
            setOf(AetherDemoEvents.CATEGORY_V11, AetherDemoEvents.CATEGORY_V12),
            byCategory.keys
        )
        assertEquals(7, byCategory.getValue(AetherDemoEvents.CATEGORY_V11).size)
        assertEquals(9, byCategory.getValue(AetherDemoEvents.CATEGORY_V12).size)
    }

    @Test
    fun onlyTheFixedSlotsSamplePostsTwoCards() {
        AetherDemoEvents.samples.forEach { sample ->
            val expected = if (sample == AetherDemoEvents.Sample.FIXED_SLOTS) 2 else 1
            assertEquals(sample.id, expected, AetherDemoEvents.keysFor(sample).size)
        }
    }

    @Test
    fun lookSamplesPointAtRealThemesAndStyles() {
        val themes = AetherDemoEvents.samples.filter {
            it.overrideKind == AetherDemoEvents.OverrideKind.THEME
        }
        assertEquals(3, themes.size)
        themes.forEach { assertTrue(it.id, AetherThemes.byId(it.themeId) != null) }

        val styles = AetherDemoEvents.samples.filter {
            it.overrideKind == AetherDemoEvents.OverrideKind.CHARGE_STYLE
        }
        assertEquals(3, styles.size)
        val realStyleIds = AetherChargeStyles.all.map { it.first }
        styles.forEach { assertTrue(it.id, it.chargeStyleId in realStyleIds) }

        // The card-only samples must not carry look ids.
        AetherDemoEvents.samples.filter { !it.isOverride }.forEach {
            assertTrue(it.id, it.themeId.isEmpty() && it.chargeStyleId.isEmpty())
        }
    }
}
