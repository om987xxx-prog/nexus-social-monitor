package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.RewriteStyle
import com.example.ai.rememberNexusVoiceSpeaker
import com.example.ui.theme.SparkAquaCard
import com.example.ui.theme.SparkDangerSoft
import com.example.ui.theme.SparkDangerText
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkMintCard
import com.example.ui.theme.SparkMutedInk
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkWarningSoft
import com.example.viewmodel.RewriteUiState

@Composable
fun RewriteScreen(
    inputText: String,
    selectedStyle: RewriteStyle,
    selectedOptionIndex: Int?,
    rewriteState: RewriteUiState,
    onInputChange: (String) -> Unit,
    onStyleSelected: (RewriteStyle) -> Unit,
    onSelectOption: (Int) -> Unit,
    onSubmitRewrite: () -> Unit,
    onClearResult: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    var copiedIndex by remember { mutableStateOf<Int?>(null) }
    val (speakingId, speaker) = rememberNexusVoiceSpeaker()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        // Large soft aqua container matching Figma Rewrite screen
        Surface(
            color = SparkAquaCard,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top input header inside aqua card
                Text(
                    text = "Say it your way — clearly and kindly",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SparkHeaderNavy,
                        fontWeight = FontWeight.Bold
                    )
                )

                Surface(
                    color = Color.White.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 76.dp)
                            .padding(12.dp)
                    ) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = "Type what you want to say (e.g., \"Stop copying me, it's annoying!\")...",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = SparkMutedInk.copy(alpha = 0.8f)
                                )
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = {
                                copiedIndex = null
                                onInputChange(it)
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = SparkInk),
                            cursorBrush = SolidColor(SparkTealPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 76.dp)
                                .testTag("rewrite_input_field")
                        )
                    }
                }

                // Style chips row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RewriteStyle.entries.forEach { style ->
                        val active = style == selectedStyle
                        FilterChip(
                            selected = active,
                            onClick = { onStyleSelected(style) },
                            label = {
                                Text(
                                    text = style.label,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SparkTealPrimary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White.copy(alpha = 0.85f),
                                labelColor = SparkInk
                            )
                        )
                    }
                }

                Button(
                    onClick = {
                        copiedIndex = null
                        onSubmitRewrite()
                    },
                    enabled = rewriteState !is RewriteUiState.Loading,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SparkTealPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("rewrite_submit_button")
                ) {
                    if (rewriteState is RewriteUiState.Loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Creating 3 calm options...")
                    } else {
                        Text("Rewrite (${selectedStyle.label})")
                    }
                }

                // Error card
                if (rewriteState is RewriteUiState.Error) {
                    Surface(
                        color = SparkWarningSoft,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = rewriteState.message,
                            style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk),
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Three stacked mint cards matching Figma layout
                when (rewriteState) {
                    is RewriteUiState.Success -> {
                        val result = rewriteState.result
                        if (result.safetyBlocked) {
                            Surface(
                                color = SparkDangerSoft,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = SparkDangerText
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Safety First",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = SparkDangerText,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Text(
                                        text = result.safetyMessage
                                            ?: "NEXUS cannot rewrite threats or harmful messages. If you're upset or unsafe, please talk with a trusted adult or open Support.",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
                                    )
                                    Button(
                                        onClick = onOpenSupport,
                                        colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Text("Go to Support")
                                    }
                                }
                            }
                        } else {
                            result.alternatives.forEachIndexed { index, option ->
                                val isSelected = selectedOptionIndex == index
                                val isCopied = copiedIndex == index
                                Surface(
                                    color = SparkMintCard,
                                    shape = RoundedCornerShape(18.dp),
                                    border = if (isSelected) BorderStroke(2.dp, SparkTealPrimary) else null,
                                    onClick = { onSelectOption(index) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("rewrite_option_$index")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(Color.White.copy(alpha = 0.75f))
                                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = option.styleLabel,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        color = SparkTealPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                val optionUtteranceId = "rewrite_option_$index"
                                                val isSpeaking = speakingId == optionUtteranceId
                                                IconButton(
                                                    onClick = {
                                                        speaker.toggleSpeak(
                                                            id = optionUtteranceId,
                                                            text = option.rewrittenText,
                                                            currentlySpeakingId = speakingId
                                                        )
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("rewrite_listen_$index")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = "Listen to ${option.styleLabel} rewrite",
                                                        tint = SparkTealPrimary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        clipboardManager.setText(AnnotatedString(option.rewrittenText))
                                                        copiedIndex = index
                                                        onSelectOption(index)
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("rewrite_copy_$index")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isCopied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                                        contentDescription = "Copy ${option.styleLabel} rewrite",
                                                        tint = SparkTealPrimary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = option.rewrittenText,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                color = SparkInk,
                                                fontWeight = FontWeight.Medium
                                            )
                                        )
                                        if (isCopied) {
                                            Text(
                                                text = "Copied to clipboard!",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = SparkTealPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom tip + Try another version / Return to original
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = result.tip,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = SparkHeaderNavy,
                                    fontSize = 12.sp
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onSubmitRewrite) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = SparkTealPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Try another", color = SparkTealPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                        TextButton(
                            onClick = onClearResult,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Keep editing my original text", color = SparkHeaderNavy)
                        }
                    }

                    else -> {
                        val starterTips = listOf(
                            "1. Pick a tone above like Kinder, Clearer, or Confident.",
                            "2. Tap Rewrite to get 3 natural ways to say what you mean.",
                            "3. Tap Copy on your favourite option whenever you're ready."
                        )
                        starterTips.forEach { tip ->
                            Surface(
                                color = SparkMintCard,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = tip,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = SparkInk,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "NEXUS keeps your meaning safe without sounding fake.",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = SparkHeaderNavy,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }
    }
}
