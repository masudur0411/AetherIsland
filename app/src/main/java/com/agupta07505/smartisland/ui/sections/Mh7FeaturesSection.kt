/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import com.agupta07505.smartisland.ui.glass.Switch
import kotlinx.coroutines.launch

/**
 * MH v7 features (Expressive Cutout-inspired, implemented in MH's own code):
 * each feature has its own switch here. Island size, corner radius and opacity
 * stay in the Position / customisation tabs, as before.
 */
@Composable
fun Mh7FeaturesSection(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository
) {
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Aether Island",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Call & timer tiles, spinning album art, pinned notifications, progress cards and privacy dots.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        Mh7ToggleRow(
            title = "Call tile",
            subtitle = "Incoming and ongoing calls in the island",
            checked = settings.mh7CallTileEnabled,
            onCheckedChange = { scope.launch { repository.setMh7CallTileEnabled(it) } }
        )
        Mh7ToggleRow(
            title = "Timer tile",
            subtitle = "Live timer and countdown cards in the island",
            checked = settings.mh7TimerTileEnabled,
            onCheckedChange = { scope.launch { repository.setMh7TimerTileEnabled(it) } }
        )
        Mh7ToggleRow(
            title = "Rotating album art",
            subtitle = "The music cover slowly spins while playing, rests when paused",
            checked = settings.mh7RotatingAlbumArt,
            onCheckedChange = { scope.launch { repository.setMh7RotatingAlbumArt(it) } }
        )
        Mh7ToggleRow(
            title = "Pin notifications",
            subtitle = "Pin a card from its expanded view; it stays after the shade copy is gone",
            checked = settings.mh7PinNotificationsEnabled,
            onCheckedChange = { scope.launch { repository.setMh7PinNotificationsEnabled(it) } }
        )
        Mh7ToggleRow(
            title = "Progress cards",
            subtitle = "Downloads and uploads in the island with live progress",
            checked = settings.mh7ProgressCardsEnabled,
            onCheckedChange = { scope.launch { repository.setMh7ProgressCardsEnabled(it) } }
        )
        Mh7ToggleRow(
            title = "Privacy dots",
            subtitle = "Green dot for camera use, orange for microphone use by any app. Uses the camera watcher and recording monitor; some phones limit app-op watching for other apps.",
            checked = settings.mh7PrivacyDotsEnabled,
            onCheckedChange = { scope.launch { repository.setMh7PrivacyDotsEnabled(it) } }
        )
    }
}

@Composable
private fun Mh7ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
