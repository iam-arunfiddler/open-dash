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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.opendash.browser.audio.EqConstants
import com.opendash.browser.audio.EqPreset
import com.opendash.browser.audio.EqSettings
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqualizerSheet(
    eqSettings: EqSettings,
    onUpdateEq: (EqSettings) -> Unit,
    onBackToSettings: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val safe = eqSettings.normalized()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onBackToSettings != null) {
                        IconButton(onClick = onBackToSettings) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Settings"
                            )
                        }
                    }
                    Icon(
                        Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Audio Equalizer",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (safe.enabled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = if (safe.enabled) "ON" else "OFF",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (safe.enabled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Switch(
                        checked = safe.enabled,
                        onCheckedChange = { enabled ->
                            onUpdateEq(safe.copy(enabled = enabled))
                        }
                    )
                }
            }

            // Presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.alpha(if (safe.enabled) 1f else 0.45f)
            ) {
                EqPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = safe.presetName == preset.label,
                        onClick = {
                            onUpdateEq(
                                safe.copy(
                                    enabled = true,
                                    presetName = preset.label,
                                    bandsDb = preset.bandsDb,
                                    bassBoostPercent = preset.bassBoostPercent,
                                    preampDb = preset.preampDb
                                )
                            )
                        },
                        label = { Text(preset.label) }
                    )
                }
            }

            HorizontalDivider()

            // 5 frequency bands
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.alpha(if (safe.enabled) 1f else 0.45f)
            ) {
                EqConstants.BAND_LABELS.forEachIndexed { idx, label ->
                    val valueDb = safe.bandsDb[idx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.width(64.dp)
                        )
                        Slider(
                            value = valueDb.toFloat(),
                            onValueChange = { raw ->
                                val nextDb = raw.roundToInt().coerceIn(-12, 12)
                                val updatedBands = safe.bandsDb.toMutableList().apply { this[idx] = nextDb }
                                onUpdateEq(
                                    safe.copy(
                                        enabled = true,
                                        presetName = "Custom",
                                        bandsDb = updatedBands
                                    )
                                )
                            },
                            valueRange = -12f..12f,
                            enabled = safe.enabled,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (valueDb > 0) "+${valueDb} dB" else "$valueDb dB",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(56.dp)
                        )
                    }
                }
            }

            HorizontalDivider()

            // Bass Boost
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (safe.enabled) 1f else 0.45f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bass Boost", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(90.dp))
                Slider(
                    value = safe.bassBoostPercent.toFloat(),
                    onValueChange = { raw ->
                        onUpdateEq(safe.copy(enabled = true, presetName = "Custom", bassBoostPercent = raw.roundToInt()))
                    },
                    valueRange = 0f..100f,
                    enabled = safe.enabled,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${safe.bassBoostPercent}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(48.dp)
                )
            }

            // Preamp / Loudness
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (safe.enabled) 1f else 0.45f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Loudness", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(90.dp))
                Slider(
                    value = safe.preampDb.toFloat(),
                    onValueChange = { raw ->
                        onUpdateEq(safe.copy(enabled = true, presetName = "Custom", preampDb = raw.roundToInt()))
                    },
                    valueRange = 0f..6f,
                    steps = 5,
                    enabled = safe.enabled,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "+${safe.preampDb} dB",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(48.dp)
                )
            }
        }
    }
}
