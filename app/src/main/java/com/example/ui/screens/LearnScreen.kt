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
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.material3.TextButton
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
import com.example.data.LearningTopic
import com.example.data.OfflineLearningBank
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkLearnDarkTeal
import com.example.ui.theme.SparkLearnLightTeal
import com.example.ui.theme.SparkMutedInk
import com.example.ui.theme.SparkSuccessSoft
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkWarningSoft

@Composable
fun LearnScreen(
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
    onSelectTopic: (LearningTopic) -> Unit,
    onSelectAnswer: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onRestartQuiz: () -> Unit,
    onAskAiExplain: () -> Unit,
    onGenerateAiQuestion: () -> Unit,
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

        // Layered double-box question/lesson card matching Figma Learn screen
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

        // Stacked layered A / B / C capsules matching Figma Learn screen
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

            // Immediate encouraging feedback & explanation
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
                                .height(46.dp)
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

        // Offline topic takeaway + OpenAI helper actions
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
                            .height(44.dp)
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
                            .height(44.dp)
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
