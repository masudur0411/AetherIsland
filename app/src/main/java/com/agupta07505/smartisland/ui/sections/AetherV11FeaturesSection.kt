/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.sections

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import com.agupta07505.smartisland.model.IdleWidgetKind
import com.agupta07505.smartisland.model.IdleWidgets
import com.agupta07505.smartisland.ui.glass.Switch
import kotlinx.coroutines.launch

/**
 * Aether Island v1.1 features, one switch each. Some rows drive brand-new v1.1 code
 * (dual split, charging wattage, screenshot card, equalizer, quick access, call speaker);
 * others are the section's switch for an engine the app already had (invisible idle,
 * gesture actions, per-app control, next alarm) — the subtitle says where the rest of
 * that feature's own settings live.
 */
@Composable
fun AetherV11FeaturesSection(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* The watcher checks the grant itself; nothing to do with the result here. */ }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Aether Island v1.1",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Dual island, charging watts, screenshot card, equalizer, quick access and more.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        AetherToggleRow(
            title = "Dual island split",
            subtitle = "Two notifications at once: the second shows as its own pill beside the main one",
            checked = settings.aetherDualIslandEnabled,
            onCheckedChange = { scope.launch { repository.setAetherDualIslandEnabled(it) } }
        )
        AetherToggleRow(
            title = "Charging wattage",
            subtitle = "While charging, the battery card stays and shows live watts and the time until full (when the phone reports them)",
            checked = settings.aetherChargingWattageEnabled,
            onCheckedChange = { scope.launch { repository.setAetherChargingWattageEnabled(it) } }
        )
        AetherToggleRow(
            title = "Invisible idle",
            subtitle = "Nothing on screen while nothing is happening — the island appears only when an event arrives",
            checked = settings.hideWhenIdle,
            onCheckedChange = { scope.launch { repository.setHideWhenIdle(it) } }
        )
        AetherToggleRow(
            title = "Gesture actions",
            subtitle = "Swipe up, swipe down and long-press on the pill. Choose what each one does in the Gestures settings",
            checked = settings.enablePillSwipeActions,
            onCheckedChange = { scope.launch { repository.setEnablePillSwipeActions(it) } }
        )
        AetherToggleRow(
            title = "Screenshot card",
            subtitle = "A new screenshot appears in the island with Share, Edit and Delete. Needs photo access to read the screenshot",
            checked = settings.aetherScreenshotCardEnabled,
            onCheckedChange = { enabled ->
                scope.launch { repository.setAetherScreenshotCardEnabled(enabled) }
                if (enabled) {
                    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        android.Manifest.permission.READ_MEDIA_IMAGES
                    } else {
                        android.Manifest.permission.READ_EXTERNAL_STORAGE
                    }
                    if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                        mediaPermissionLauncher.launch(permission)
                    }
                }
            }
        )
        AetherToggleRow(
            title = "Equalizer bars",
            subtitle = "Animated bars in the music card while music is playing",
            checked = settings.aetherEqualizerEnabled,
            onCheckedChange = { scope.launch { repository.setAetherEqualizerEnabled(it) } }
        )
        AetherToggleRow(
            title = "Quick access row",
            subtitle = "Torch, screenshot and Do Not Disturb shortcuts under expanded cards",
            checked = settings.aetherQuickAccessEnabled,
            onCheckedChange = { scope.launch { repository.setAetherQuickAccessEnabled(it) } }
        )
        AetherToggleRow(
            title = "Per-app island control",
            subtitle = "Apps switched off in Notifications & privacy never appear in the island. Turning this off keeps the list but stops enforcing it",
            checked = settings.aetherPerAppFilterEnabled,
            onCheckedChange = { scope.launch { repository.setAetherPerAppFilterEnabled(it) } }
        )
        val alarmKinds = IdleWidgets.parse(settings.idleWidgetIds)
        AetherToggleRow(
            title = "Next alarm",
            subtitle = "The idle island shows your next alarm and how long is left until it rings",
            checked = settings.idleWidgetsEnabled && IdleWidgetKind.NextAlarm in alarmKinds,
            onCheckedChange = { enabled ->
                scope.launch {
                    if (enabled) {
                        repository.setIdleWidgetsEnabled(true)
                        if (IdleWidgetKind.NextAlarm !in alarmKinds) {
                            repository.setIdleWidgetIds(
                                IdleWidgets.serialize(alarmKinds + IdleWidgetKind.NextAlarm)
                            )
                        }
                    } else {
                        repository.setIdleWidgetIds(
                            IdleWidgets.serialize(alarmKinds - IdleWidgetKind.NextAlarm)
                        )
                    }
                }
            }
        )
        AetherToggleRow(
            title = "Call speakerphone button",
            subtitle = "Calls whose app has no speaker button of its own (like WhatsApp) get one in the island's call card",
            checked = settings.aetherCallSpeakerEnabled,
            onCheckedChange = { scope.launch { repository.setAetherCallSpeakerEnabled(it) } }
        )
    }
}

@Composable
private fun AetherToggleRow(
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
