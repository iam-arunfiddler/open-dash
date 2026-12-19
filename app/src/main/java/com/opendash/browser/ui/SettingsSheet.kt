package com.opendash.browser.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.opendash.browser.data.BrowserSettings
import com.opendash.browser.data.db.SiteOverrideEntity
import com.opendash.browser.model.SearchEngine
import com.opendash.browser.model.ThemeMode
import com.opendash.browser.model.UserAgentProfile
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: BrowserSettings,
    currentHost: String?,
    isCurrentPinnedToHome: Boolean,
    siteOverrides: List<SiteOverrideEntity>,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onSaveSiteOverride: (host: String, desktop: Boolean?, l3: Boolean?) -> Unit,
    onDeleteSiteOverride: (String) -> Unit,
    onTogglePinToHome: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSetupGuide: () -> Unit,
    onClearSiteData: () -> Unit,
    onDismiss: () -> Unit
) {
    var customUaDraft by remember(settings.customUserAgent) { mutableStateOf(settings.customUserAgent) }
    val currentOverride = currentHost?.let { h -> siteOverrides.firstOrNull { it.host == h } }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            // Appearance
            SectionHeader("Theme")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                        label = { Text(mode.label) }
                    )
                }
            }

            if (settings.themeMode == ThemeMode.SYSTEM) {
                Text(
                    text = "Follows your car headlights / Android Auto day-night signal (DHU: day, night, or N).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (settings.themeMode == ThemeMode.AUTO_CLOCK) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Day starts at ${"%02d:00".format(settings.dayStartHour)} • Night starts at ${"%02d:00".format(settings.nightStartHour)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text("Day start hour", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = settings.dayStartHour.toFloat(),
                        onValueChange = { raw ->
                            onUpdateSettings { it.copy(dayStartHour = raw.roundToInt().coerceIn(0, 23)) }
                        },
                        valueRange = 0f..23f,
                        steps = 22
                    )
                    Text("Night start hour", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = settings.nightStartHour.toFloat(),
                        onValueChange = { raw ->
                            onUpdateSettings { it.copy(nightStartHour = raw.roundToInt().coerceIn(0, 23)) }
                        },
                        valueRange = 0f..23f,
                        steps = 22
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Use AMOLED Black at night", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.nightThemeIsAmoled,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(nightThemeIsAmoled = checked) }
                            }
                        )
                    }
                }
            }

            // UI Scale
            SectionHeader("Page Text Scale: ${settings.uiScalePercent}%")
            Slider(
                value = settings.uiScalePercent.toFloat(),
                onValueChange = { raw ->
                    val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(75, 160)
                    onUpdateSettings { it.copy(uiScalePercent = snapped) }
                },
                valueRange = 75f..160f
            )

            HorizontalDivider()

            // Streaming / Playback
            SectionHeader("Playback & Browsing")
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenEqualizer()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                val eqLabel = if (settings.eqSettings.enabled) settings.eqSettings.presetName else "Off"
                Text("Audio Equalizer  •  $eqLabel")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Auto-Fullscreen Videos", fontWeight = FontWeight.Medium)
                    Text(
                        "Automatically opens videos in fullscreen when playback starts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.autoFullscreenVideos,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(autoFullscreenVideos = enabled) }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Default Desktop Mode for New Tabs", fontWeight = FontWeight.Medium)
                    Text(
                        "Useful for streaming web players designed for desktop browsers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.desktopModeDefault,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(desktopModeDefault = enabled) }
                    }
                )
            }

            SectionHeader("Browser User-Agent Profile")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UserAgentProfile.entries.forEach { profile ->
                    FilterChip(
                        selected = settings.userAgentProfile == profile,
                        onClick = { onUpdateSettings { it.copy(userAgentProfile = profile) } },
                        label = { Text(profile.label) }
                    )
                }
            }

            if (settings.userAgentProfile == UserAgentProfile.CUSTOM) {
                OutlinedTextField(
                    value = customUaDraft,
                    onValueChange = { customUaDraft = it },
                    label = { Text("Custom User-Agent") },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = {
                    onUpdateSettings { it.copy(customUserAgent = customUaDraft.trim()) }
                }) {
                    Text("Apply Custom User-Agent")
                }
            }

            if (!currentHost.isNullOrBlank()) {
                HorizontalDivider()
                SectionHeader("Site Actions for $currentHost")
                OutlinedButton(
                    onClick = onTogglePinToHome,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isCurrentPinnedToHome) "Remove from Cockpit Home" else "Add to Cockpit Home")
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = currentOverride?.desktopMode == true,
                        onClick = {
                            val next = if (currentOverride?.desktopMode == true) null else true
                            onSaveSiteOverride(currentHost, next, currentOverride?.forceWidevineL3)
                        },
                        label = { Text("Force Desktop") }
                    )
                    FilterChip(
                        selected = currentOverride?.desktopMode == false,
                        onClick = {
                            val next = if (currentOverride?.desktopMode == false) null else false
                            onSaveSiteOverride(currentHost, next, currentOverride?.forceWidevineL3)
                        },
                        label = { Text("Force Mobile") }
                    )
                    if (currentOverride != null) {
                        TextButton(onClick = { onDeleteSiteOverride(currentHost) }) {
                            Text("Reset")
                        }
                    }
                }
            }

            HorizontalDivider()

            SectionHeader("Search Engine")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchEngine.entries.forEach { engine ->
                    FilterChip(
                        selected = settings.searchEngine == engine,
                        onClick = { onUpdateSettings { it.copy(searchEngine = engine) } },
                        label = { Text(engine.label) }
                    )
                }
            }

            HorizontalDivider()

            SectionHeader("Android Auto & Local Data")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenSetupGuide()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("AA Setup Guide")
                }
                OutlinedButton(
                    onClick = onClearSiteData,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear Site Data")
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "OpenDash Browser is 100% free, local-first, and open source (GPL-3.0). No subscriptions, accounts, or analytics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
}
