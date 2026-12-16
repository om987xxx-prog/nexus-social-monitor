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
import com.example.ai.AiConfig
import com.example.ui.theme.SparkDangerText
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkMutedInk
import com.example.ui.theme.SparkTealPrimary

private fun providerPrivacySummary(): String {
    return when {
        !AiConfig.isApiKeyConfigured() ->
            "When you tap Check, Rewrite, Support Chat, or AI Explain, your masked text (or chosen screenshot) is processed securely over encrypted HTTPS using Google Gemini via Firebase AI Logic."
        AiConfig.isOpenRouterKey() ->
            "When you tap Check, Rewrite, Support Chat, or AI Explain, your text (or chosen screenshot) is sent over encrypted HTTPS through OpenRouter, which may route requests to partner or community free AI models."
        else ->
            "When you tap Check, Rewrite, Support Chat, or AI Explain, your text (or chosen screenshot) is sent over encrypted HTTPS to OpenAI's AI service to generate a helpful response."
    }
}

private fun providerPolicyBullet(): String {
    return when {
        !AiConfig.isApiKeyConfigured() ->
            "• When using AI tools, your masked text/screenshot is processed via Firebase AI Logic (Google Gemini), protected by Firebase App Check."
        AiConfig.isOpenRouterKey() ->
            "• When using AI tools, your submitted text/image is routed via OpenRouter to an AI model (including OpenRouter free fallback models if needed). Do not share secrets or real names."
        else ->
            "• When using AI tools, your submitted text/image is processed by OpenAI over HTTPS according to OpenAI API policies."
    }
}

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
                    text = providerPrivacySummary(),
                    style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
                )
                Text(
                    text = "Safety mask: NEXUS automatically hides phone numbers, emails, OTPs, and addresses on your phone before sending text—still avoid sharing full names or school details.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = SparkTealPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = "Offline tools (Crisis Helplines 1098/1930/14416, Breathing, Interactive Stories, Lessons & Quiz) always work without AI.",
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
                text = "• Before sending text to AI, NEXUS masks phone numbers, email addresses, IDs, OTPs, and street addresses directly on your device.",
                style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
            )
            Text(
                text = providerPolicyBullet(),
                style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
            )
            Text(
                text = "• Face verification & Parental Controls use Google Firebase (App Check & Firestore) strictly when parent/child linking is enabled—photos are never saved by NEXUS.",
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
