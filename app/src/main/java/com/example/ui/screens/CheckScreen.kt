package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiConfig
import com.example.ai.AssessmentLevel
import com.example.ai.CheckMode
import com.example.ai.CheckResult
import com.example.ai.SafetyGuardrails
import com.example.ai.rememberNexusVoiceSpeaker
import com.example.ui.components.ResultMeter
import com.example.ui.theme.SparkAquaCard
import com.example.ui.theme.SparkDangerSoft
import com.example.ui.theme.SparkDangerText
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkMintCard
import com.example.ui.theme.SparkMutedInk
import com.example.ui.theme.SparkOutline
import com.example.ui.theme.SparkSuccessSoft
import com.example.ui.theme.SparkSurfaceSoft
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkWarningSoft
import com.example.viewmodel.CheckUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheckScreen(
    inputText: String,
    checkMode: CheckMode,
    hasScreenshot: Boolean,
    checkState: CheckUiState,
    onInputChange: (String) -> Unit,
    onModeSelected: (CheckMode) -> Unit,
    onAttachScreenshot: (Uri) -> Unit,
    onClearScreenshot: () -> Unit,
    onClear: () -> Unit,
    onCheckMessage: () -> Unit,
    onSendToRewrite: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val (speakingId, speaker) = rememberNexusVoiceSpeaker()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachScreenshot(uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Mode switcher: Tone & Bullying vs "Is This True?" Misinformation & Scam Check
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CheckMode.entries.forEach { mode ->
                val active = mode == checkMode
                FilterChip(
                    selected = active,
                    onClick = { onModeSelected(mode) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (mode == CheckMode.TONE_SAFETY) Icons.Filled.Shield else Icons.Filled.FactCheck,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = mode.label,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SparkTealPrimary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                        containerColor = SparkAquaCard.copy(alpha = 0.55f),
                        labelColor = SparkHeaderNavy,
                        iconColor = SparkTealPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("check_mode_${mode.name.lowercase()}")
                )
            }
        }

        // Large rounded white input box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 164.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .border(1.2.dp, SparkOutline, RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (checkMode == CheckMode.MISINFORMATION) {
                            "Forward, link, or claim to verify"
                        } else {
                            "Message or screenshot to check"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = SparkMutedInk,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("check_screenshot_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Pick chat screenshot to check",
                                tint = SparkTealPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val pasted = clipboardManager.getText()?.text.orEmpty()
                                if (pasted.isNotEmpty()) {
                                    onInputChange(pasted)
                                }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentPaste,
                                contentDescription = "Paste message from clipboard",
                                tint = SparkTealPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (inputText.isNotEmpty() || hasScreenshot) {
                            IconButton(
                                onClick = onClear,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("check_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Clear message and screenshot",
                                    tint = SparkMutedInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                if (hasScreenshot) {
                    Surface(
                        color = SparkMintCard.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Image,
                                    contentDescription = null,
                                    tint = SparkTealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Chat screenshot attached for analysis",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = SparkHeaderNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            IconButton(
                                onClick = onClearScreenshot,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("check_remove_screenshot_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Remove attached screenshot",
                                    tint = SparkMutedInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = if (checkMode == CheckMode.MISINFORMATION) {
                                "Paste a viral forward, rumor, or scam link (English, Hindi, Marathi, or Hinglish), or tap the photo icon to upload a screenshot."
                            } else {
                                "Paste a chat in English, Hindi, Hinglish, or Marathi—or tap the photo icon to attach a screenshot. Phone numbers & emails are masked automatically."
                            },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = SparkMutedInk.copy(alpha = 0.78f)
                            )
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = SparkInk),
                        cursorBrush = SolidColor(SparkTealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp)
                            .testTag("check_input_field")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${inputText.length}/${AiConfig.MAX_MESSAGE_LENGTH} characters",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = SparkMutedInk.copy(alpha = 0.75f),
                            fontSize = 11.sp
                        )
                    )
                    Text(
                        text = "Phone/email/IDs auto-masked",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = SparkTealPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        // Primary check button
        Button(
            onClick = onCheckMessage,
            enabled = checkState !is CheckUiState.Loading,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = SparkTealPrimary,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("check_submit_button")
        ) {
            if (checkState is CheckUiState.Loading) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (checkMode == CheckMode.MISINFORMATION) "Fact & scam checking..." else "Checking safely...",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp)
                )
            } else {
                Text(
                    text = when {
                        hasScreenshot && checkMode == CheckMode.MISINFORMATION -> "Check Screenshot & Claim"
                        hasScreenshot -> "Check Message & Screenshot"
                        checkMode == CheckMode.MISINFORMATION -> "Is This True? Check Now"
                        else -> "Check message"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp)
                )
            }
        }

        val meterPosition = when (checkState) {
            is CheckUiState.Success -> checkState.result.meterPosition
            else -> 0.14f
        }
        val meterBadge = when (checkState) {
            is CheckUiState.Success -> checkState.result.shortLabel
            is CheckUiState.Loading -> "Checking..."
            else -> "Ready to check"
        }

        ResultMeter(
            position = meterPosition,
            badgeLabel = meterBadge,
            hasResult = checkState is CheckUiState.Success
        )

        // Error state
        if (checkState is CheckUiState.Error) {
            Surface(
                color = SparkWarningSoft,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFFE0B44C)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Notice",
                            tint = Color(0xFF7A5200)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = checkState.message,
                            style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
                        )
                    }
                    OutlinedButton(
                        onClick = onCheckMessage,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Try Again", color = SparkTealPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Structured AI / on-device safety result card
        AnimatedVisibility(visible = checkState is CheckUiState.Success) {
            if (checkState is CheckUiState.Success) {
                val result = checkState.result
                val cardTint = when (result.level) {
                    AssessmentLevel.SAFE -> SparkSuccessSoft
                    AssessmentLevel.UNCLEAR -> SparkWarningSoft
                    AssessmentLevel.CONCERNING -> Color(0xFFFFE5D0)
                    AssessmentLevel.UNSAFE -> SparkDangerSoft
                }

                Surface(
                    color = cardTint,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_result_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = result.level.displayTitle,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = if (result.level == AssessmentLevel.UNSAFE) SparkDangerText else SparkHeaderNavy
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val checkUtteranceId = "check_result_readout"
                                val isSpeaking = speakingId == checkUtteranceId
                                IconButton(
                                    onClick = {
                                        speaker.toggleSpeak(
                                            id = checkUtteranceId,
                                            text = "${result.level.displayTitle}. ${result.explanation}",
                                            currentlySpeakingId = speakingId
                                        )
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("check_listen_button")
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (isSpeaking) "Stop reading result" else "Listen to check result",
                                        tint = SparkTealPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = result.category,
                                        style = MaterialTheme.typography.labelMedium.copy(color = SparkInk),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (!result.factCheckVerdict.isNullOrBlank()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "Fact & Scam Clue: ${result.factCheckVerdict}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = SparkHeaderNavy,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (result.redactedPiiTypes.isNotEmpty()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = SparkTealPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Privacy shield hid ${result.redactedPiiTypes.joinToString(", ")} before checking.",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = SparkTealPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }
                        }

                        Text(
                            text = result.explanation,
                            style = MaterialTheme.typography.bodyLarge.copy(color = SparkInk)
                        )

                        if (result.concerningPhrases.isNotEmpty()) {
                            Text(
                                text = "Words or signals noticed:",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = SparkHeaderNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                result.concerningPhrases.forEach { phrase ->
                                    AssistChip(
                                        onClick = {},
                                        label = { Text(phrase, style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }
                        }

                        if (result.contextSignals.isNotEmpty()) {
                            result.contextSignals.forEach { signal ->
                                Text(
                                    text = "• $signal",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk)
                                )
                            }
                        }

                        if (!result.safetyGuidance.isNullOrBlank() || result.emotionalDistressDetected) {
                            Surface(
                                color = Color.White.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!result.safetyGuidance.isNullOrBlank()) {
                                        Text(
                                            text = result.safetyGuidance,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = SparkDangerText,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                    if (result.emotionalDistressDetected || result.level == AssessmentLevel.UNSAFE) {
                                        Text(
                                            text = "Free Helplines (Tap to Dial):",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = SparkHeaderNavy,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            SafetyGuardrails.emergencyHelplines.forEach { helpline ->
                                                OutlinedButton(
                                                    onClick = {
                                                        val dialIntent = Intent(
                                                            Intent.ACTION_DIAL,
                                                            Uri.parse("tel:${helpline.number}")
                                                        )
                                                        context.startActivity(dialIntent)
                                                    },
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Call,
                                                        contentDescription = null,
                                                        tint = SparkDangerText,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = helpline.number,
                                                        color = SparkDangerText,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Helpful next steps:",
                            style = MaterialTheme.typography.titleMedium.copy(color = SparkHeaderNavy)
                        )
                        result.nextSteps.forEach { step ->
                            Text(
                                text = "✓ $step",
                                style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
                            )
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = SparkMutedInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = result.uncertaintyNote,
                                    style = MaterialTheme.typography.labelMedium.copy(color = SparkMutedInk)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSendToRewrite,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EditNote,
                                    contentDescription = null,
                                    tint = SparkTealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Rewrite", color = SparkTealPrimary, maxLines = 1)
                            }
                            Button(
                                onClick = onOpenSupport,
                                colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FavoriteBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Get Support", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (checkState is CheckUiState.Idle) {
            Surface(
                color = SparkSurfaceSoft,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tip: Switch between 'Tone & Bullying' and 'Is This True?' to inspect chats, Hinglish/Hindi/Marathi messages, viral forwards, or uploaded screenshots. Always talk to a trusted adult or call CHILDLINE 1098 if something feels unsafe.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk),
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}
