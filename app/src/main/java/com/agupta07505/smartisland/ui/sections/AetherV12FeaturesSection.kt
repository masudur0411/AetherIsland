/*
 * Aether Island v1.2 settings: island themes and accent, album-art edge, position presets,
 * charging animation, fixed music/timer slots, and per-app style and time windows.
 */

package com.agupta07505.smartisland.ui.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agupta07505.smartisland.data.AppShortcutProvider
import com.agupta07505.smartisland.data.LaunchableApp
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import com.agupta07505.smartisland.model.AetherAppRules
import com.agupta07505.smartisland.model.AetherChargeStyles
import com.agupta07505.smartisland.model.AetherFixedSlots
import com.agupta07505.smartisland.model.AetherPositionPreset
import com.agupta07505.smartisland.model.AetherPositionPresets
import com.agupta07505.smartisland.model.AetherThemes
import com.agupta07505.smartisland.ui.glass.Switch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AetherV12FeaturesSection(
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Aether Island v1.2", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Island themes, edge colour, position presets, charging animation, fixed music/timer slots and per-app rules.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
        )

        // ---- Themes -------------------------------------------------------
        V12Label("Island theme")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AetherThemes.presets.forEach { theme ->
                FilterChip(
                    selected = settings.aetherThemeId == theme.id,
                    onClick = {
                        scope.launch {
                            repository.setPillColor(theme.pillColor)
                            repository.setExpandedGradientEnabled(theme.gradientColor != null)
                            theme.gradientColor?.let { repository.setExpandedGradientColor(it) }
                            repository.setAetherAccentColor(theme.accent)
                            repository.setAetherThemeId(theme.id)
                        }
                    },
                    label = { Text(theme.label) },
                    leadingIcon = { V12Dot(Color(theme.accent.takeIf { it != 0L }?.toInt() ?: theme.pillColor.toInt()), 14) }
                )
            }
        }
        V12Label("Accent colour (island edge)")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = settings.aetherAccentColor == 0L,
                onClick = { scope.launch { repository.setAetherAccentColor(0L); repository.setAetherThemeId(AetherThemes.CUSTOM) } },
                label = { Text("None") }
            )
            AetherThemes.accents.forEach { (argb, name) ->
                V12Swatch(argb, name, settings.aetherAccentColor == argb) {
                    scope.launch { repository.setAetherAccentColor(argb); repository.setAetherThemeId(AetherThemes.CUSTOM) }
                }
            }
        }
        V12Toggle(
            "Album art edge",
            "While music plays, the island's edge takes the colour of the album cover",
            settings.aetherAlbumEdgeEnabled
        ) { scope.launch { repository.setAetherAlbumEdgeEnabled(it) } }

        // ---- Position presets ----------------------------------------------
        V12Label("Position presets (tap to apply)")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AetherPositionPresets.builtIn.forEach { p ->
                OutlinedButton(onClick = { scope.launch { repository.setPosition(p.width, p.height, p.xOffset, p.yOffset) } }) { Text(p.name) }
            }
        }
        val slots = remember(settings.aetherPositionPresets) { AetherPositionPresets.parse(settings.aetherPositionPresets) }
        slots.forEachIndexed { i, slot ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("My preset ${i + 1}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        slot?.let { "${it.width.toInt()} x ${it.height.toInt()}, x ${it.xOffset.toInt()}, y ${it.yOffset.toInt()}" } ?: "Empty",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (slot != null) {
                    TextButton(onClick = { scope.launch { repository.setPosition(slot.width, slot.height, slot.xOffset, slot.yOffset) } }) { Text("Apply") }
                }
                TextButton(onClick = {
                    val saved = AetherPositionPreset("My preset ${i + 1}", settings.width, settings.height, settings.xOffset, settings.yOffset)
                    scope.launch { repository.setAetherPositionPresets(AetherPositionPresets.withSlot(settings.aetherPositionPresets, i, saved)) }
                }) { Text("Save current") }
            }
        }

        // ---- Charging animation ---------------------------------------------
        V12Label("Charging animation")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AetherChargeStyles.all.forEach { (id, label) ->
                FilterChip(
                    selected = AetherChargeStyles.normalize(settings.aetherChargeAnimStyle) == id,
                    onClick = { scope.launch { repository.setAetherChargeAnimStyle(id) } },
                    label = { Text(label) }
                )
            }
        }

        // ---- Fixed slots ----------------------------------------------------
        V12Label("Dual island slots for music and timer")
        Text(
            "With music and a timer both running, each keeps its own place instead of swapping by arrival. Calls and navigation still come first.",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                AetherFixedSlots.OFF to "Off",
                AetherFixedSlots.MUSIC_MAIN to "Music main, timer second",
                AetherFixedSlots.TIMER_MAIN to "Timer main, music second"
            ).forEach { (mode, label) ->
                FilterChip(
                    selected = settings.aetherFixedSlotMode == mode,
                    onClick = { scope.launch { repository.setAetherFixedSlotMode(mode) } },
                    label = { Text(label) }
                )
            }
        }

        // ---- Per-app style + time windows ----------------------------------
        AppRulesCard(settings, repository)
    }
}

@Composable
private fun AppRulesCard(settings: SmartIslandSettings, repository: SmartIslandSettingsRepository) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val styles = remember(settings.aetherAppStyles) { AetherAppRules.parseStyles(settings.aetherAppStyles) }
    val windows = remember(settings.aetherAppSchedules) { AetherAppRules.parseSchedules(settings.aetherAppSchedules) }
    val packages = (styles.keys + windows.keys).toSortedSet()
    val installed by produceState(initialValue = emptyList<LaunchableApp>(), context) {
        value = withContext(Dispatchers.IO) { AppShortcutProvider.installedApps(context) }
    }
    val labels = remember(installed) { installed.associate { it.packageName to it.label } }
    var picking by rememberSaveable { mutableStateOf(false) }

    V12Label("Per-app island style and time window")
    Text(
        "Give an app its own edge colour, or let its notifications show only between two times (outside the window they stay out of the island).",
        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (packages.isEmpty()) Text("No app rules yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    packages.forEach { pkg ->
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(labels[pkg] ?: pkg, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                TextButton(onClick = {
                    scope.launch {
                        repository.setAetherAppStyles(AetherAppRules.serializeStyles(styles - pkg))
                        repository.setAetherAppSchedules(AetherAppRules.serializeSchedules(windows - pkg))
                    }
                }) { Text("Remove") }
            }
            Text("Edge colour", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = styles[pkg] == null,
                    onClick = { scope.launch { repository.setAetherAppStyles(AetherAppRules.serializeStyles(styles - pkg)) } },
                    label = { Text("Default") }
                )
                AetherThemes.accents.forEach { (argb, name) ->
                    V12Swatch(argb, name, styles[pkg] == argb) {
                        scope.launch { repository.setAetherAppStyles(AetherAppRules.serializeStyles(styles + (pkg to argb))) }
                    }
                }
            }
            val window = windows[pkg]
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Show only in a time window", Modifier.weight(1f), fontSize = 12.sp)
                Switch(checked = window != null, onCheckedChange = { on ->
                    val next = if (on) windows + (pkg to AetherAppRules.Window(9 * 60, 21 * 60)) else windows - pkg
                    scope.launch { repository.setAetherAppSchedules(AetherAppRules.serializeSchedules(next)) }
                })
            }
            if (window != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("From", fontSize = 12.sp)
                    TextButton(onClick = { scope.launch { repository.setAetherAppSchedules(AetherAppRules.serializeSchedules(windows + (pkg to window.copy(startMin = (window.startMin + 1410) % 1440)))) } }) { Text("-30m") }
                    Text(AetherAppRules.minuteLabel(window.startMin), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    TextButton(onClick = { scope.launch { repository.setAetherAppSchedules(AetherAppRules.serializeSchedules(windows + (pkg to window.copy(startMin = (window.startMin + 30) % 1440)))) } }) { Text("+30m") }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Until", fontSize = 12.sp)
                    TextButton(onClick = { scope.launch { repository.setAetherAppSchedules(AetherAppRules.serializeSchedules(windows + (pkg to window.copy(endMin = (window.endMin + 1410) % 1440)))) } }) { Text("-30m") }
                    Text(AetherAppRules.minuteLabel(window.endMin), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    TextButton(onClick = { scope.launch { repository.setAetherAppSchedules(AetherAppRules.serializeSchedules(windows + (pkg to window.copy(endMin = (window.endMin + 30) % 1440)))) } }) { Text("+30m") }
                }
            }
        }
    }
    OutlinedButton(onClick = { picking = true }) { Text("Add app rule") }

    if (picking) {
        var query by rememberSaveable { mutableStateOf("") }
        val shown = remember(installed, query) {
            if (query.isBlank()) installed
            else installed.filter { it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text("Choose an app") },
            text = {
                Column {
                    OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true, placeholder = { Text("Search apps") }, modifier = Modifier.fillMaxWidth())
                    LazyColumn(Modifier.heightIn(max = 360.dp).padding(top = 8.dp)) {
                        items(shown, key = { it.packageName }) { app ->
                            Text(
                                app.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    scope.launch {
                                        // A new rule starts with a style slot so the app shows up in the list.
                                        if (app.packageName !in styles && app.packageName !in windows) {
                                            repository.setAetherAppStyles(
                                                AetherAppRules.serializeStyles(styles + (app.packageName to AetherThemes.accents.first().first))
                                            )
                                        }
                                    }
                                    picking = false
                                }.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun V12Label(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun V12Dot(color: Color, sizeDp: Int) {
    Box(Modifier.size(sizeDp.dp).clip(CircleShape).background(color))
}

@Composable
private fun V12Swatch(argb: Long, name: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color(argb.toInt()))
            .border(BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Gray), CircleShape)
            .clickable(onClickLabel = name, onClick = onClick)
    )
}

@Composable
private fun V12Toggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
