package com.opendash.browser.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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

    fun openAndroidAutoSettings() {
        val candidates = listOf(
            Intent("com.google.android.projection.gearhead.SETTINGS"),
            context.packageManager.getLaunchIntentForPackage("com.google.android.projection.gearhead"),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            if (intent != null && runCatching { context.startActivity(intent) }.isSuccess) {
                return
            }
        }
    }

    val steps = listOf(
        "1. Open Android Auto settings on your phone.",
        "2. Scroll down to 'Version' and tap it 10 times to unlock Developer Mode.",
        "3. Tap the top-right ⋮ menu → Developer settings.",
        "4. Enable 'Unknown sources' so OpenDash Browser appears in your car launcher.",
        "5. Reconnect to your car head unit. If a site asks for a desktop player or shows black video, toggle Desktop Mode or Widevine L3 Compatibility in Settings."
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Android Auto Setup Guide",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                steps.forEach { step ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(step, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = ::openAndroidAutoSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                    Text("  Open Android Auto Settings")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onMarkDone()
                onDismiss()
            }) {
                Text("Got It")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
