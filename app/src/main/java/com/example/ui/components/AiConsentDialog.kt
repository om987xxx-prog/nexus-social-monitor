package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SparkDangerText
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkMutedInk
import com.example.ui.theme.SparkTealPrimary

@Composable
fun AiConsentDialog(
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDecline,
        icon = {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = "AI Privacy Notice",
                tint = SparkTealPrimary
            )
        },
        title = {
            Text(
                text = "Before Using NEXUS AI",
                style = MaterialTheme.typography.titleLarge.copy(color = SparkHeaderNavy)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "When you tap Check, Rewrite, Support Chat, or AI Explain, the text you typed is sent securely over the internet to OpenAI's AI service so it can write a helpful response.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
                )
                Text(
                    text = "Please don't share full names, school names, home addresses, phone numbers, or passwords.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = SparkTealPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = "NEXUS does not save your messages on this device. Offline tools (Breathing, Trusted Adults, Lessons & Quiz) work without AI.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                modifier = Modifier.testTag("consent_accept_button")
            ) {
                Text("Allow AI Helper")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDecline,
                modifier = Modifier.testTag("consent_decline_button")
            ) {
                Text("Not Now", color = SparkMutedInk)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyAndClearSheet(
    aiConsentGranted: Boolean,
    onDismiss: () -> Unit,
    onClearAll: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Privacy & Your Data",
                style = MaterialTheme.typography.titleLarge.copy(color = SparkHeaderNavy)
            )
            Text(
                text = "• Messages you check, rewrite, or send in Support Chat are kept only during your open session and are never saved permanently on your phone.",
                style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
            )
            Text(
                text = "• When you use AI features, the text you submit is processed by OpenAI over HTTPS according to OpenAI API data policies.",
                style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
            )
            Text(
                text = "NEXUS — Nurturing Empathy, eXpression, Understanding & Support",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = SparkTealPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "• NEXUS does not collect your name, contacts, location, or ads.",
                style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
            )
            Text(
                text = "AI permission status: ${if (aiConsentGranted) "Allowed (you can reset below)" else "Not granted yet"}",
                style = MaterialTheme.typography.labelMedium.copy(color = SparkMutedInk)
            )

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = onClearAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("clear_all_data_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        tint = SparkDangerText
                    )
                    Text(
                        text = "  Clear Session & Reset Local Data",
                        color = SparkDangerText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Done")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
