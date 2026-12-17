package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.LearnAiExplanation
import com.example.ai.QuizQuestion
import com.example.ai.RoleplayMessage
import com.example.ai.RoleplayScenario
import com.example.data.ChooseYourPathStory
import com.example.data.LearningTopic
import com.example.data.OfflineLearningBank
import com.example.data.StoryChoice
import com.example.ui.theme.SparkAquaCard
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkLearnDarkTeal
import com.example.ui.theme.SparkLearnLightTeal
import com.example.ui.theme.SparkMintCard
import com.example.ui.theme.SparkMutedInk
import com.example.ui.theme.SparkSuccessSoft
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkWarningSoft
import com.example.ui.theme.SparkYellowCard
import com.example.viewmodel.LearnSection

@Composable
fun LearnScreen(
    learnSection: LearnSection,
    selectedTopic: LearningTopic,
    questions: List<QuizQuestion>,
    currentQuestionIndex: Int,
    selectedAnswerIndex: Int?,
    quizScore: Int,
    quizCompleted: Boolean,
    savedTotalCorrect: Int,
    savedTotalAnswered: Int,
    aiLoading: Boolean,
    aiError: String?,
    aiExplanation: LearnAiExplanation?,
    selectedStory: ChooseYourPathStory,
    currentStoryNodeId: String,
    lastStoryFeedback: String?,
    storyPoints: Int,
    selectedRoleplayScenario: RoleplayScenario = OfflineLearningBank.roleplayScenarios.first(),
    roleplayMessages: List<RoleplayMessage> = emptyList(),
    roleplayInput: String = "",
    roleplaySuggestedReplies: List<String> = emptyList(),
    roleplayXp: Int = 0,
    roleplayResolved: Boolean = false,
    roleplayLoading: Boolean = false,
    roleplayError: String? = null,
    onSelectLearnSection: (LearnSection) -> Unit,
    onSelectTopic: (LearningTopic) -> Unit,
    onSelectAnswer: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onRestartQuiz: () -> Unit,
    onAskAiExplain: () -> Unit,
    onGenerateAiQuestion: () -> Unit,
    onSelectStory: (ChooseYourPathStory) -> Unit,
    onChooseStoryOption: (StoryChoice) -> Unit,
    onRestartStory: () -> Unit,
    onSelectRoleplayScenario: (RoleplayScenario) -> Unit = {},
    onRoleplayInputChange: (String) -> Unit = {},
    onSendRoleplayReply: (String?) -> Unit = {},
    onResetRoleplay: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentQuestion = questions.getOrNull(currentQuestionIndex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section toggle: Quiz, Stories, AI Upstander Dojo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LearnSection.entries.forEach { section ->
                val active = section == learnSection
                val iconVector = when (section) {
                    LearnSection.QUIZ -> Icons.Filled.Quiz
                    LearnSection.STORIES -> Icons.Filled.AutoStories
                    LearnSection.ROLEPLAY -> Icons.Filled.Psychology
                }
                FilterChip(
                    selected = active,
                    onClick = { onSelectLearnSection(section) },
                    leadingIcon = {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = section.label,
                            maxLines = 1,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SparkTealPrimary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                        containerColor = SparkAquaCard.copy(alpha = 0.5f),
                        labelColor = SparkHeaderNavy,
                        iconColor = SparkTealPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("learn_section_${section.name.lowercase()}")
                )
            }
        }

        if (learnSection == LearnSection.STORIES) {
            InteractiveStoriesContent(
                selectedStory = selectedStory,
                currentNodeId = currentStoryNodeId,
                lastFeedback = lastStoryFeedback,
                storyPoints = storyPoints,
                onSelectStory = onSelectStory,
                onChooseOption = onChooseStoryOption,
                onRestartStory = onRestartStory
            )
            return
        }

        if (learnSection == LearnSection.ROLEPLAY) {
            RoleplayDojoSection(
                selectedScenario = selectedRoleplayScenario,
                messages = roleplayMessages,
                input = roleplayInput,
                suggestedReplies = roleplaySuggestedReplies,
                totalXp = roleplayXp,
                resolved = roleplayResolved,
                isLoading = roleplayLoading,
                error = roleplayError,
                onSelectScenario = onSelectRoleplayScenario,
                onInputChange = onRoleplayInputChange,
                onSendReply = onSendRoleplayReply,
                onResetScenario = onResetRoleplay
            )
            return
        }

        // Horizontal topic selector (all 10 bundled offline safety topics)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OfflineLearningBank.topics.forEach { topic ->
                val active = topic.id == selectedTopic.id
                FilterChip(
                    selected = active,
                    onClick = { onSelectTopic(topic) },
                    label = {
                        Text(
                            text = topic.title,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SparkLearnDarkTeal,
                        selectedLabelColor = Color.White,
                        containerColor = SparkLearnLightTeal.copy(alpha = 0.65f),
                        labelColor = SparkInk
                    )
                )
            }
        }

        // Layered double-box question/lesson card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SparkLearnLightTeal)
                .padding(end = 10.dp, bottom = 10.dp)
        ) {
            Surface(
                color = SparkLearnDarkTeal,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (quizCompleted) {
                        Text(
                            text = "Practice Complete!",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "You answered $quizScore out of ${questions.size} scenarios thoughtfully. Remember, every mistake is just a chance to practice!",
                            style = MaterialTheme.typography.bodyLarge.copy(color = Color.White)
                        )
                        Text(
                            text = "All-time offline + online practice: $savedTotalCorrect/$savedTotalAnswered",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        )
                    } else if (currentQuestion != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Question ${currentQuestionIndex + 1} of ${questions.size}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (currentQuestion.isAiGenerated) "AI Practice · Score $quizScore" else "Score: $quizScore",
                                    style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = currentQuestion.question,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 23.sp
                            ),
                            modifier = Modifier.testTag("learn_question_text")
                        )
                    }
                }
            }
        }

        // Stacked layered A / B / C capsules
        if (!quizCompleted && currentQuestion != null) {
            val letters = listOf("A", "B", "C")
            currentQuestion.options.take(3).forEachIndexed { index, optionText ->
                val isSelected = selectedAnswerIndex == index
                val isCorrectOption = index == currentQuestion.correctIndex
                val hasAnswered = selectedAnswerIndex != null

                val innerColor = when {
                    hasAnswered && isCorrectOption -> SparkSuccessSoft
                    hasAnswered && isSelected && !isCorrectOption -> SparkWarningSoft
                    else -> SparkLearnLightTeal
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(SparkLearnDarkTeal)
                        .clickable(enabled = !hasAnswered) { onSelectAnswer(index) }
                        .padding(start = 6.dp, top = 5.dp, bottom = 5.dp, end = 18.dp)
                        .testTag("learn_option_${letters[index]}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(innerColor)
                            .then(
                                if (isSelected) Modifier.border(2.dp, SparkHeaderNavy, RoundedCornerShape(50))
                                else Modifier
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SparkLearnDarkTeal),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letters[index],
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = SparkInk,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (selectedAnswerIndex != null) {
                val gotBest = selectedAnswerIndex == currentQuestion.correctIndex
                Surface(
                    color = if (gotBest) SparkSuccessSoft else SparkWarningSoft,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("learn_feedback_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = SparkTealPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (gotBest) "Great choice!" else "Good try — here's why:",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = SparkHeaderNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Text(
                            text = currentQuestion.explanation,
                            style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
                        )
                        Button(
                            onClick = onNextQuestion,
                            colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("learn_next_button")
                        ) {
                            Text(
                                if (currentQuestionIndex + 1 >= questions.size) "Finish Quiz" else "Next Question"
                            )
                        }
                    }
                }
            }
        } else if (quizCompleted) {
            Button(
                onClick = onRestartQuiz,
                colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("learn_restart_button")
            ) {
                Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restart Practice Quiz")
            }
        }

        // Offline topic takeaway + AI helper actions
        Surface(
            color = Color(0xFFF3F9FA),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Topic Note: ${selectedTopic.title}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SparkHeaderNavy,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "${selectedTopic.summary} ${selectedTopic.keyTakeaway}",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onAskAiExplain,
                        enabled = !aiLoading,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("learn_ai_explain_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = SparkTealPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Explain Simpler", color = SparkTealPrimary, maxLines = 1, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = onGenerateAiQuestion,
                        enabled = !aiLoading,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("learn_ai_generate_button")
                    ) {
                        Text("New AI Question", color = SparkTealPrimary, maxLines = 1, fontSize = 12.sp)
                    }
                }

                if (aiLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = SparkTealPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("NEXUS AI is preparing that...", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                if (!aiError.isNullOrBlank()) {
                    Text(
                        text = aiError,
                        style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk)
                    )
                }

                if (aiExplanation != null) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = aiExplanation.simpleExplanation,
                                style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
                            )
                            Text(
                                text = "Example: ${aiExplanation.example}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = SparkTealPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = aiExplanation.encouragement,
                                style = MaterialTheme.typography.labelMedium.copy(color = SparkHeaderNavy)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveStoriesContent(
    selectedStory: ChooseYourPathStory,
    currentNodeId: String,
    lastFeedback: String?,
    storyPoints: Int,
    onSelectStory: (ChooseYourPathStory) -> Unit,
    onChooseOption: (StoryChoice) -> Unit,
    onRestartStory: () -> Unit
) {
    val node = selectedStory.nodes[currentNodeId] ?: selectedStory.nodes[selectedStory.startNodeId]

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Choose-Your-Path Stories (Works Offline)",
            style = MaterialTheme.typography.titleMedium.copy(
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
            OfflineLearningBank.stories.forEach { story ->
                val active = story.id == selectedStory.id
                FilterChip(
                    selected = active,
                    onClick = { onSelectStory(story) },
                    label = {
                        Text(
                            text = story.title,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SparkLearnDarkTeal,
                        selectedLabelColor = Color.White,
                        containerColor = SparkMintCard,
                        labelColor = SparkInk
                    )
                )
            }
        }

        if (!lastFeedback.isNullOrBlank()) {
            Surface(
                color = SparkYellowCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Outcome: $lastFeedback",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = SparkInk,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (node != null) {
            Surface(
                color = SparkLearnDarkTeal,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("story_node_card")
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
                            text = selectedStory.subtitle,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Kindness Pts: $storyPoints",
                                style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (node.isEnding && !node.endingTitle.isNullOrBlank()) {
                        Text(
                            text = node.endingTitle,
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Text(
                        text = node.situation,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = Color.White,
                            lineHeight = 23.sp
                        )
                    )

                    if (node.isEnding && !node.endingTakeaway.isNullOrBlank()) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "Takeaway: ${node.endingTakeaway}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            if (node.isEnding) {
                Button(
                    onClick = onRestartStory,
                    colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("story_replay_button")
                ) {
                    Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Replay This Story")
                }
            } else {
                Text(
                    text = "What would you do?",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SparkHeaderNavy,
                        fontWeight = FontWeight.Bold
                    )
                )
                node.choices.forEachIndexed { idx, choice ->
                    Surface(
                        color = SparkMintCard,
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onChooseOption(choice) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_choice_$idx")
                    ) {
                        Text(
                            text = "${idx + 1}. ${choice.label}",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = SparkInk,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }
    }
}
