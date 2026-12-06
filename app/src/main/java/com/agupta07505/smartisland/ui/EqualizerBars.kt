/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Aether v1.1: equalizer bars for the expanded music card. Visual only — the bars are
 * driven by the playing state (they dance while playing, rest at their low marks when
 * paused); they are NOT an audio spectrum readout.
 */
@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "aether_equalizer")
    // (low mark, high mark, cycle ms) per bar — varied so the row does not move in lockstep.
    val bars = listOf(
        Triple(0.35f, 1.0f, 420),
        Triple(0.55f, 0.85f, 360),
        Triple(0.25f, 0.95f, 480),
        Triple(0.5f, 0.75f, 390),
        Triple(0.3f, 0.9f, 450)
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        bars.forEachIndexed { index, (min, max, cycleMs) ->
            val fraction by transition.animateFloat(
                initialValue = min,
                targetValue = if (isPlaying) max else min,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = cycleMs, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "aether_eq_bar_$index"
            )
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 18.dp)
                    .graphicsLayer {
                        scaleY = if (isPlaying) fraction else min
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}
