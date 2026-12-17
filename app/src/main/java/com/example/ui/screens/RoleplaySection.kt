package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.RoleplayMessage
import com.example.ai.RoleplayScenario
import com.example.data.OfflineLearningBank
import com.example.ui.theme.SparkAquaCard
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkLearnDarkTeal
import com.example.ui.theme.SparkLearnLightTeal
import com.example.ui.theme.SparkMintCard
import com.example.ui.theme.SparkMutedInk
import com.example.ui.theme.SparkOutline
import com.example.ui.theme.SparkSuccessSoft
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkWarningSoft
import com.example.ui.theme.SparkYellowCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleplayDojoSection(
    selectedScenario: RoleplayScenario,
    messages: List<RoleplayMessage>,
    input: String,
    suggestedReplies: List<String>,
    totalXp: Int,
    resolved: Boolean,
    isLoading: Boolean,
    error: String?,
    onSelectScenario: (RoleplayScenario) -> Unit,
    onInputChange: (String) -> Unit,
    onSendReply: (String?) -> Unit,
    onResetScenario: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header banner + XP pill
        Surface(
            color = SparkLearnDarkTeal,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AI Upstander Dojo",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Practice standing up calmly in live AI simulations before it happens IRL.",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.9f))
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    color = SparkYellowCard,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Empathy XP",
                            tint = SparkHeaderNavy,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$totalXp XP",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = SparkHeaderNavy,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }
                }
            }
        }

        // Scenario selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OfflineLearningBank.roleplayScenarios.forEach { scenario ->
                val active = scenario.id == selectedScenario.id
                FilterChip(
                    selected = active,
                    onClick = { onSelectScenario(scenario) },
                    label = {
                        Text(
                            text = scenario.title,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SparkTealPrimary,
                        selectedLabelColor = Color.White,
                        containerColor = SparkLearnLightTeal.copy(alpha = 0.65f),
                        labelColor = SparkInk
                    )
                )
            }
        }

        // Scenario info & reset row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = SparkAquaCard,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "${selectedScenario.settingBadge} · ${selectedScenario.characterName}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = SparkHeaderNavy,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            TextButton(
                onClick = onResetScenario,
                modifier = Modifier.testTag("roleplay_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Restart scenario",
                    tint = SparkTealPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Restart", color = SparkTealPrimary, fontWeight = FontWeight.Bold)
            }
        }

        // Simulated messages + AI coach cards
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            messages.forEach { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        color = if (msg.isUser) SparkTealPrimary else Color.White,
                        shape = RoundedCornerShape(18.dp),
                        border = if (msg.isUser) null else BorderStroke(1.dp, SparkOutline),
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = msg.senderName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (msg.isUser) Color.White.copy(alpha = 0.85f) else SparkTealPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (msg.isUser) Color.White else SparkInk
                                )
                            )
                        }
                    }

                    if (!msg.coachFeedback.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = SparkMintCard,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(0.95f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = SparkTealPrimary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .padding(top = 2.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Coach Tip (+${msg.kindnessPointsAwarded} XP)",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = SparkHeaderNavy,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = msg.coachFeedback,
                                        style = MaterialTheme.typography.bodySmall.copy(color = SparkInk)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (resolved) {
            Surface(
                color = SparkSuccessSoft,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nice! You handled this scenario safely and calmly.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = SparkHeaderNavy,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onResetScenario) {
                        Text("Play Again", fontWeight = FontWeight.Bold, color = SparkTealPrimary)
                    }
                }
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

        // One-tap suggested replies so Grades 6-8 users can test quickly or customize
        if (suggestedReplies.isNotEmpty() && !isLoading) {
            Text(
                text = "Try a reply idea (or type your own):",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = SparkMutedInk,
                    fontWeight = FontWeight.Bold
                )
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestedReplies.forEachIndexed { idx, idea ->
                    AssistChip(
                        onClick = { onSendReply(idea) },
                        label = {
                            Text(
                                text = idea,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("roleplay_suggestion_$idx")
                    )
                }
            }
        }

        // Input box + send button
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.2.dp, SparkOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (input.isEmpty()) {
                        Text(
                            text = "Type how you'd respond in this chat...",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = SparkMutedInk.copy(alpha = 0.75f)
                            )
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = onInputChange,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = SparkInk,
                            fontSize = 15.sp
                        ),
                        cursorBrush = SolidColor(SparkTealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("roleplay_input_field")
                    )
                }
                if (isLoading) {
                    CircularProgressIndicator(
                        color = SparkTealPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                } else {
                    IconButton(
                        onClick = { onSendReply(null) },
                        enabled = input.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(50))
                            .testTag("roleplay_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send roleplay reply",
                            tint = if (input.isNotBlank()) SparkTealPrimary else SparkMutedInk
                        )
                    }
                }
            }
        }
    }
}
