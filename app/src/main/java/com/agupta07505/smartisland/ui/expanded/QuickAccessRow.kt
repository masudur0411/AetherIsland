/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.expanded

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material3.Icon
import com.agupta07505.smartisland.ui.IslandText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agupta07505.smartisland.model.UtilityType
import com.agupta07505.smartisland.ui.bounceClick
import com.agupta07505.smartisland.util.UtilityActions

/**
 * Aether v1.1: the quick access row under an expanded card — flashlight, screenshot and
 * Do Not Disturb, wired to the real actions:
 *  - Flashlight and Screenshot run the app's own utilities (torch via the camera service;
 *    screenshot via the app's accessibility-service action, like its Screenshot utility).
 *  - DND flips the system interruption filter; without DND policy access it opens the
 *    system's "Do Not Disturb access" settings instead of pretending to toggle.
 */
@Composable
fun QuickAccessRow(bottomPadding: Dp = 12.dp) {
    val context = LocalContext.current
    var torchOn by remember { mutableStateOf(UtilityActions.torchOn) }
    var dndOn by remember { mutableStateOf(isDndOn(context)) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 2.dp, end = 16.dp, bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickAccessChip(
            icon = Icons.Rounded.FlashlightOn,
            label = "Torch",
            active = torchOn,
            modifier = Modifier.weight(1f)
        ) {
            UtilityActions.run(context, UtilityType.Flashlight)
            torchOn = !torchOn
        }
        QuickAccessChip(
            icon = Icons.Rounded.Screenshot,
            label = "Screenshot",
            active = false,
            modifier = Modifier.weight(1f)
        ) {
            UtilityActions.run(context, UtilityType.Screenshot)
        }
        QuickAccessChip(
            icon = Icons.Rounded.DoNotDisturbOn,
            label = "DND",
            active = dndOn,
            modifier = Modifier.weight(1f)
        ) {
            dndOn = toggleDnd(context)
        }
    }
}

@Composable
private fun QuickAccessChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalIslandPalette.current
    val background = if (active) palette.inverseFill else palette.tint(0.18f)
    val tint: Color = if (active) palette.onInverse else palette.text
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(background)
            .bounceClick(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(start = 5.dp)
        )
    }
}

private fun isDndOn(context: Context): Boolean {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return false
    return manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
}

/** Toggles DND (priority mode) and returns the state actually in effect afterwards. */
private fun toggleDnd(context: Context): Boolean {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return false
    if (!manager.isNotificationPolicyAccessGranted) {
        Toast.makeText(context, "Allow Do Not Disturb access for Aether Island", Toast.LENGTH_LONG).show()
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        return isDndOn(context)
    }
    val target = if (isDndOn(context)) {
        NotificationManager.INTERRUPTION_FILTER_ALL
    } else {
        NotificationManager.INTERRUPTION_FILTER_PRIORITY
    }
    runCatching { manager.setInterruptionFilter(target) }
    return isDndOn(context)
}
