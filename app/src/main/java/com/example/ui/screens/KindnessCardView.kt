package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.KindnessCard
import com.example.ai.KindnessCardLanguage
import com.example.ai.KindnessCardVibe
import com.example.ai.rememberNexusVoiceSpeaker
import com.example.ui.theme.SparkAquaCard
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkMintCard
import com.example.ui.theme.SparkMutedInk
import com.example.ui.theme.SparkOutline
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkWarningSoft
import com.example.ui.theme.SparkYellowCard

@Composable
fun KindnessCardStudioView(
    selectedVibe: KindnessCardVibe,
    selectedLanguage: KindnessCardLanguage,
    noteInput: String,
    generatedCard: KindnessCard?,
    isLoading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSelectVibe: (KindnessCardVibe) -> Unit,
    onSelectLanguage: (KindnessCardLanguage) -> Unit,
    onNoteChange: (String) -> Unit,
    onGenerateCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val (speakingId, speaker) = rememberNexusVoiceSpeaker()
    var copied by remember(generatedCard?.id) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Support Tools",
                    tint = SparkHeaderNavy
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Support Tools", color = SparkHeaderNavy, fontWeight = FontWeight.Bold)
            }
        }

        Text(
            text = "AI Kindness Card Studio",
            style = MaterialTheme.typography.headlineSmall.copy(
                color = SparkHeaderNavy,
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = "Create a warm, supportive digital note for a friend (or yourself) in English, Hinglish, Hindi, or Marathi.",
            style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk)
        )

        Text(
            text = "1. Pick a card purpose",
            style = MaterialTheme.typography.labelLarge.copy(
                color = SparkHeaderNavy,
                fontWeight = FontWeight.Bold
            )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KindnessCardVibe.entries.forEach { vibe ->
                val active = vibe == selectedVibe
                FilterChip(
                    selected = active,
                    onClick = { onSelectVibe(vibe) },
                    label = { Text(vibe.label, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SparkTealPrimary,
                        selectedLabelColor = Color.White,
                        containerColor = SparkAquaCard.copy(alpha = 0.6f),
                        labelColor = SparkInk
                    )
                )
            }
        }

        Text(
            text = "2. Choose language",
            style = MaterialTheme.typography.labelLarge.copy(
                color = SparkHeaderNavy,
                fontWeight = FontWeight.Bold
            )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KindnessCardLanguage.entries.forEach { lang ->
                val active = lang == selectedLanguage
                FilterChip(
                    selected = active,
                    onClick = { onSelectLanguage(lang) },
                    label = { Text(lang.label, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SparkHeaderNavy,
                        selectedLabelColor = Color.White,
                        containerColor = Color.White,
                        labelColor = SparkInk
                    )
                )
            }
        }

        Surface(
            color = Color.White,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.2.dp, SparkOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 66.dp)
                    .padding(12.dp)
            ) {
                if (noteInput.isEmpty()) {
                    Text(
                        text = "Optional situation (e.g., 'Friend got teased in class group after science quiz')...",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = SparkMutedInk.copy(alpha = 0.78f)
                        )
                    )
                }
                BasicTextField(
                    value = noteInput,
                    onValueChange = onNoteChange,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = SparkInk),
                    cursorBrush = SolidColor(SparkTealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 66.dp)
                        .testTag("kindness_card_note_input")
                )
            }
        }

        Button(
            onClick = onGenerateCard,
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("kindness_card_generate_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Crafting Kindness Card...")
            } else {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Kindness Card with AI", fontWeight = FontWeight.Bold)
            }
        }

        if (!error.isNullOrBlank()) {
            Surface(
                color = SparkWarningSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall.copy(color = SparkInk),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (generatedCard != null) {
            val gradientColors = when (generatedCard.paletteKey) {
                "YELLOW" -> listOf(SparkYellowCard, Color(0xFFFFF5CC))
                "AQUA" -> listOf(SparkAquaCard, Color(0xFFDFF4FF))
                "LAVENDER" -> listOf(Color(0xFFEDE7FF), Color(0xFFF6F2FF))
                else -> listOf(SparkMintCard, Color(0xFFE3FBF3))
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, SparkTealPrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generated_kindness_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(gradientColors))
                ) {
                    // Decorative background circles for a crisp poster aesthetic
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f),
                            radius = size.minDimension * 0.28f,
                            center = Offset(size.width * 0.9f, size.height * 0.16f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.25f),
                            radius = size.minDimension * 0.18f,
                            center = Offset(size.width * 0.12f, size.height * 0.88f)
                        )
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${generatedCard.vibeLabel} · ${generatedCard.languageLabel}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = SparkTealPrimary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (generatedCard.isOfflineFallback) {
                                Text(
                                    text = "Offline Template",
                                    style = MaterialTheme.typography.labelSmall.copy(color = SparkMutedInk)
                                )
                            }
                        }

                        Text(
                            text = generatedCard.headline,
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = SparkHeaderNavy,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )

                        Text(
                            text = generatedCard.message,
                            style = MaterialTheme.typography.bodyLarge.copy(color = SparkInk)
                        )

                        Surface(
                            color = Color.White.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "Kind Next Step: ${generatedCard.microAction}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = SparkHeaderNavy,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isSpeaking = speakingId == generatedCard.id
                            OutlinedButton(
                                onClick = {
                                    speaker.toggleSpeak(
                                        id = generatedCard.id,
                                        text = "${generatedCard.headline}. ${generatedCard.message}",
                                        currentlySpeakingId = speakingId
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Listen to kindness card",
                                    tint = SparkTealPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isSpeaking) "Stop" else "Listen", color = SparkTealPrimary, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(
                                        AnnotatedString("${generatedCard.headline}\n\n${generatedCard.message}")
                                    )
                                    copied = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = "Copy kindness card",
                                    tint = SparkTealPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (copied) "Copied" else "Copy", color = SparkTealPrimary, maxLines = 1)
                            }

                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${generatedCard.headline}\n\n${generatedCard.message}\n\n— Sent via NEXUS KindSpace"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Kindness Card"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share kindness card",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
