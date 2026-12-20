package com.opendash.browser.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SetupGuideDialog(
    onMarkDone: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var dontShowAgain by remember { mutableStateOf(false) }

    fun openAndroidAutoSettings(): Boolean {
        val candidates = listOf(
            Intent("com.google.android.projection.gearhead.SETTINGS"),
            context.packageManager.getLaunchIntentForPackage("com.google.android.projection.gearhead"),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            if (intent != null && runCatching { context.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        return false
    }

    fun finish() {
        if (dontShowAgain) {
            onMarkDone()
        }
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::finish,
        title = {
            Text(
                text = when (step) {
                    0 -> "Step 1 of 3: Open Android Auto"
                    1 -> "Step 2 of 3: Enable Unknown Sources"
                    else -> "Step 3 of 3: Reconnect"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (step) {
                    0 -> {
                        Text(
                            "Tap Next to open Android Auto settings on your phone.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "If Android Auto doesn't open directly, go to Phone Settings → Connected devices → Android Auto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    1 -> {
                        Text(
                            "Inside Android Auto settings:",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "1. Scroll down to 'Version' and tap it 10 times to enable Developer settings.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "2. Tap the top-right ⋮ menu → Developer settings → enable 'Unknown sources'.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(
                            onClick = { openAndroidAutoSettings() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                            Text("  Open Android Auto Settings")
                        }
                    }
                    else -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Reconnect to your infotainment to launch OpenDash Browser.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { dontShowAgain = !dontShowAgain }
                ) {
                    Checkbox(
                        checked = dontShowAgain,
                        onCheckedChange = { dontShowAgain = it }
                    )
                    Text(
                        "Don't show again",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            when (step) {
                0 -> Button(onClick = {
                    openAndroidAutoSettings()
                    step = 1
                }) {
                    Text("Next")
                }
                1 -> Button(onClick = { step = 2 }) {
                    Text("Next")
                }
                else -> Button(onClick = ::finish) {
                    Text("Done")
                }
            }
        },
        dismissButton = {
            if (step > 0) {
                TextButton(onClick = { step -= 1 }) { Text("Back") }
            } else {
                TextButton(onClick = ::finish) { Text("Skip") }
            }
        }
    )
}
