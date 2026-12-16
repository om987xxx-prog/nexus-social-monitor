package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiConfig
import com.example.ai.AssessmentLevel
import com.example.ui.components.ResultMeter
import com.example.ui.theme.SparkDangerSoft
import com.example.ui.theme.SparkDangerText
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkMutedInk
import com.example.ui.theme.SparkNavBarBg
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
    checkState: CheckUiState,
    onInputChange: (String) -> Unit,
    onClear: () -> Unit,
    onCheckMessage: () -> Unit,
    onSendToRewrite: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Large rounded white input box matching Figma screenshot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 172.dp)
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
                        text = "Message to check",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = SparkMutedInk,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val pasted = clipboardManager.getText()?.text.orEmpty()
                                if (pasted.isNotEmpty()) {
                                    onInputChange(pasted)
                                }
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentPaste,
                                contentDescription = "Paste message from clipboard",
                                tint = SparkTealPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (inputText.isNotEmpty()) {
                            IconButton(
                                onClick = onClear,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("check_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Clear message",
                                    tint = SparkMutedInk,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 104.dp)
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Paste or type a message you received. NEXUS will help check its tone, spotting kindness, pressure, or hurtful words.",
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
                            .heightIn(min = 104.dp)
                            .testTag("check_input_field")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${inputText.length}/${AiConfig.MAX_MESSAGE_LENGTH} characters",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = SparkMutedInk.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                )
            }
        }

        // Dark teal pill "Check message" button matching Figma screenshot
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
                    text = "Checking message...",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp)
                )
            } else {
                Text(
                    text = "Check message",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp)
                )
            }
        }

        // Visual gradient meter from Figma screenshot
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
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("Try Again", color = SparkTealPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Structured AI analysis card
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
                                )
                            )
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

                        if (!result.safetyGuidance.isNullOrBlank()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = result.safetyGuidance,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = SparkDangerText,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.padding(12.dp)
                                )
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
                    text = "Tip: NEXUS looks at the whole context—like whether something sounds like friendly teasing or unfair pressure. If a message ever upsets you, talking with a trusted adult always helps.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk),
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}
