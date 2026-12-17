package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.ChatMessage
import com.example.ai.KindnessCard
import com.example.ai.KindnessCardLanguage
import com.example.ai.KindnessCardVibe
import com.example.ai.SafetyGuardrails
import com.example.data.OfflineLearningBank
import com.example.ui.theme.SparkAquaCard
import com.example.ui.theme.SparkDangerSoft
import com.example.ui.theme.SparkDangerText
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkMintCard
import com.example.ui.theme.SparkMutedInk
import com.example.ui.theme.SparkOutline
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkWarningSoft
import com.example.ui.theme.SparkYellowCard
import com.example.viewmodel.SupportPanel
import kotlinx.coroutines.delay

@Composable
fun SupportScreen(
    panel: SupportPanel,
    encouragementIndex: Int,
    chatMessages: List<ChatMessage>,
    chatInput: String,
    chatLoading: Boolean,
    chatError: String?,
    showCrisisBanner: Boolean,
    kindnessVibe: KindnessCardVibe = KindnessCardVibe.CHEER_UP,
    kindnessLanguage: KindnessCardLanguage = KindnessCardLanguage.ENGLISH,
    kindnessNoteInput: String = "",
    generatedKindnessCard: KindnessCard? = null,
    kindnessCardLoading: Boolean = false,
    kindnessCardError: String? = null,
    onSelectPanel: (SupportPanel) -> Unit,
    onCycleEncouragement: () -> Unit,
    onChatInputChange: (String) -> Unit,
    onSendChat: (String?) -> Unit,
    onRetryChat: () -> Unit,
    onNewConversation: () -> Unit,
    onSelectKindnessVibe: (KindnessCardVibe) -> Unit = {},
    onSelectKindnessLanguage: (KindnessCardLanguage) -> Unit = {},
    onKindnessNoteChange: (String) -> Unit = {},
    onGenerateKindnessCard: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (panel != SupportPanel.HOME) {
        BackHandler { onSelectPanel(SupportPanel.HOME) }
    }

    when (panel) {
        SupportPanel.HOME -> SupportHomeView(
            latestBotText = chatMessages.lastOrNull { !it.isUser }?.text
                ?: OfflineLearningBank.encouragements.first(),
            encouragementText = OfflineLearningBank.encouragements[encouragementIndex % OfflineLearningBank.encouragements.size],
            onOpenChat = { onSelectPanel(SupportPanel.CHAT) },
            onOpenBreathing = { onSelectPanel(SupportPanel.BREATHING) },
            onOpenTrustedAdult = { onSelectPanel(SupportPanel.TRUSTED_ADULT) },
            onOpenKindnessCard = { onSelectPanel(SupportPanel.KINDNESS_CARD) },
            onCycleEncouragement = onCycleEncouragement,
            onQuickChatPrompt = { prompt ->
                onSendChat(prompt)
            },
            modifier = modifier
        )

        SupportPanel.CHAT -> SupportChatView(
            messages = chatMessages,
            input = chatInput,
            isLoading = chatLoading,
            error = chatError,
            showCrisisBanner = showCrisisBanner,
            onBack = { onSelectPanel(SupportPanel.HOME) },
            onInputChange = onChatInputChange,
            onSend = { onSendChat(null) },
            onRetry = onRetryChat,
            onNewChat = onNewConversation,
            onOpenTrustedAdult = { onSelectPanel(SupportPanel.TRUSTED_ADULT) },
            modifier = modifier
        )

        SupportPanel.BREATHING -> BreathingExerciseView(
            onBack = { onSelectPanel(SupportPanel.HOME) },
            modifier = modifier
        )

        SupportPanel.TRUSTED_ADULT -> TrustedAdultView(
            onBack = { onSelectPanel(SupportPanel.HOME) },
            modifier = modifier
        )

        SupportPanel.KINDNESS_CARD -> KindnessCardStudioView(
            selectedVibe = kindnessVibe,
            selectedLanguage = kindnessLanguage,
            noteInput = kindnessNoteInput,
            generatedCard = generatedKindnessCard,
            isLoading = kindnessCardLoading,
            error = kindnessCardError,
            onBack = { onSelectPanel(SupportPanel.HOME) },
            onSelectVibe = onSelectKindnessVibe,
            onSelectLanguage = onSelectKindnessLanguage,
            onNoteChange = onKindnessNoteChange,
            onGenerateCard = onGenerateKindnessCard,
            modifier = modifier
        )
    }
}

@Composable
private fun SupportHomeView(
    latestBotText: String,
    encouragementText: String,
    onOpenChat: () -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenTrustedAdult: () -> Unit,
    onOpenKindnessCard: () -> Unit,
    onCycleEncouragement: () -> Unit,
    onQuickChatPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Robot mascot + Comic Speech Bubble matching Figma screenshot
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NexusRobotMascot(
                modifier = Modifier
                    .size(56.dp)
                    .padding(bottom = 4.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenChat)
                    .testTag("support_open_chat_bubble")
            ) {
                // Soft offset shadow behind speech bubble
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFBCCAD6))
                )
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, SparkOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = latestBotText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = SparkInk,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Text(
                            text = "Tap here to chat with NEXUS AI →",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = SparkTealPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Aqua pill button: Breathing Exercise
        Surface(
            color = SparkAquaCard,
            shape = RoundedCornerShape(50),
            onClick = onOpenBreathing,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("support_breathing_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "Breathing Exercise",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SparkInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                )
            }
        }

        // Mint pill button: Talk To Someone I Trust
        Surface(
            color = SparkMintCard,
            shape = RoundedCornerShape(50),
            onClick = onOpenTrustedAdult,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("support_trusted_adult_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "Talk To Someone I Trust",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SparkInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                )
            }
        }

        // Lavender pill button: AI Kindness Card Studio
        Surface(
            color = Color(0xFFEBE4FF),
            shape = RoundedCornerShape(50),
            onClick = onOpenKindnessCard,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("support_kindness_card_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = SparkHeaderNavy,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "AI Kindness Card Studio",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SparkHeaderNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                )
            }
        }

        // Warm butter-yellow encouragement & quick-support card
        Surface(
            color = SparkYellowCard,
            shape = RoundedCornerShape(26.dp),
            onClick = onCycleEncouragement,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = encouragementText,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = SparkInk,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                TextButton(
                    onClick = { onQuickChatPrompt("I received a confusing or hurtful message and want help thinking through it.") }
                ) {
                    Text(
                        text = "Talk about a tough message",
                        color = SparkTealPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SupportChatView(
    messages: List<ChatMessage>,
    input: String,
    isLoading: Boolean,
    error: String?,
    showCrisisBanner: Boolean,
    onBack: () -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    onNewChat: () -> Unit,
    onOpenTrustedAdult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Support tools",
                    tint = SparkHeaderNavy
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Support Tools", color = SparkHeaderNavy, fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = onNewChat,
                modifier = Modifier.testTag("chat_new_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddComment,
                    contentDescription = null,
                    tint = SparkTealPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Chat", color = SparkTealPrimary, fontWeight = FontWeight.Bold)
            }
        }

        if (showCrisisBanner) {
            Surface(
                color = SparkDangerSoft,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("crisis_help_banner")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = "Safety alert",
                            tint = SparkDangerText
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "You deserve real-life help right away",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = SparkDangerText,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Text(
                        text = "NEXUS is an AI helper, not an adult or emergency service. Tell a trusted adult now, or tap a free helpline below:",
                        style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SafetyGuardrails.emergencyHelplines.forEach { helpline ->
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${helpline.number}"))
                                    )
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = null,
                                    tint = SparkDangerText,
                                    modifier = Modifier.size(15.dp)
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
                    Text(
                        text = "1098 CHILDLINE • 1930 Cybercrime • 14416 Tele-MANAS • 112/911/999 Emergency",
                        style = MaterialTheme.typography.labelMedium.copy(color = SparkDangerText)
                    )
                    TextButton(onClick = onOpenTrustedAdult) {
                        Text("See Full Helpline & Trusted Adult Guide →", color = SparkDangerText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            messages.forEach { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = when {
                            msg.isUser -> SparkTealPrimary
                            msg.isCrisisGuidance -> SparkWarningSoft
                            else -> Color(0xFFEAF5F7)
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = if (msg.isUser) Color.White else SparkInk
                            ),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(4.dp)
                ) {
                    CircularProgressIndicator(
                        color = SparkTealPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "NEXUS is thinking...",
                        style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk)
                    )
                }
            }

            if (!error.isNullOrBlank()) {
                Surface(
                    color = SparkWarningSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetry) {
                            Text("Retry", color = SparkTealPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .border(1.2.dp, SparkOutline, RoundedCornerShape(24.dp))
                .background(Color.White)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (input.isEmpty()) {
                    Text(
                        text = "Share what's on your mind (no private names)...",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = SparkMutedInk.copy(alpha = 0.75f)
                        )
                    )
                }
                BasicTextField(
                    value = input,
                    onValueChange = onInputChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = SparkInk),
                    cursorBrush = SolidColor(SparkTealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_input_field")
                )
            }
            IconButton(
                onClick = onSend,
                enabled = !isLoading && input.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send support message",
                    tint = if (input.isNotBlank()) SparkTealPrimary else SparkMutedInk
                )
            }
        }
    }
}

private enum class BreathPhase(val label: String, val seconds: Int, val targetScale: Float) {
    INHALE("Breathe In Slowly", 4, 1.0f),
    HOLD("Hold Gently", 2, 1.0f),
    EXHALE("Breathe Out Slowly", 6, 0.55f)
}

@Composable
private fun BreathingExerciseView(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalCycles = 4
    var isRunning by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }
    var currentCycle by remember { mutableIntStateOf(1) }
    var phase by remember { mutableStateOf(BreathPhase.INHALE) }
    var secondsLeft by remember { mutableIntStateOf(BreathPhase.INHALE.seconds) }

    LaunchedEffect(isRunning, isCompleted) {
        if (!isRunning || isCompleted) return@LaunchedEffect
        while (isRunning && !isCompleted) {
            delay(1000L)
            if (secondsLeft > 1) {
                secondsLeft -= 1
            } else {
                when (phase) {
                    BreathPhase.INHALE -> {
                        phase = BreathPhase.HOLD
                        secondsLeft = BreathPhase.HOLD.seconds
                    }
                    BreathPhase.HOLD -> {
                        phase = BreathPhase.EXHALE
                        secondsLeft = BreathPhase.EXHALE.seconds
                    }
                    BreathPhase.EXHALE -> {
                        if (currentCycle >= totalCycles) {
                            isRunning = false
                            isCompleted = true
                        } else {
                            currentCycle += 1
                            phase = BreathPhase.INHALE
                            secondsLeft = BreathPhase.INHALE.seconds
                        }
                    }
                }
            }
        }
    }

    val animatedScale by animateFloatAsState(
        targetValue = if (isRunning) phase.targetScale else 0.72f,
        animationSpec = tween(durationMillis = if (isRunning) 900 else 300),
        label = "breathScale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Support",
                    tint = SparkHeaderNavy
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Back", color = SparkHeaderNavy, fontWeight = FontWeight.Bold)
            }
        }

        Text(
            text = "Calm Breathing Break",
            style = MaterialTheme.typography.titleLarge.copy(color = SparkHeaderNavy)
        )
        Text(
            text = "Works anytime, even offline. Follow the expanding circle for 4 gentle breaths.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk)
        )

        Box(
            modifier = Modifier
                .size(210.dp)
                .clip(CircleShape)
                .background(SparkAquaCard.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size((180 * animatedScale).dp)
                    .clip(CircleShape)
                    .background(if (isCompleted) SparkMintCard else SparkAquaCard),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isCompleted) "Great Job!" else phase.label,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = SparkHeaderNavy,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    if (!isCompleted) {
                        Text(
                            text = "${secondsLeft}s",
                            style = MaterialTheme.typography.headlineLarge.copy(color = SparkTealPrimary)
                        )
                    }
                }
            }
        }

        Text(
            text = if (isCompleted) {
                "You finished all $totalCycles breathing cycles. Notice how your body feels right now."
            } else {
                "Cycle $currentCycle of $totalCycles"
            },
            style = MaterialTheme.typography.titleMedium.copy(color = SparkInk)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    if (isCompleted) {
                        currentCycle = 1
                        phase = BreathPhase.INHALE
                        secondsLeft = BreathPhase.INHALE.seconds
                        isCompleted = false
                        isRunning = true
                    } else {
                        isRunning = !isRunning
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("breathing_toggle_button")
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    when {
                        isCompleted -> "Start Again"
                        isRunning -> "Pause"
                        currentCycle > 1 || secondsLeft != BreathPhase.INHALE.seconds -> "Resume"
                        else -> "Start"
                    }
                )
            }

            OutlinedButton(
                onClick = {
                    isRunning = false
                    isCompleted = false
                    currentCycle = 1
                    phase = BreathPhase.INHALE
                    secondsLeft = BreathPhase.INHALE.seconds
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("breathing_restart_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = SparkTealPrimary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restart", color = SparkTealPrimary)
            }
        }
    }
}

@Composable
private fun TrustedAdultView(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var copiedRole by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to Support",
                tint = SparkHeaderNavy
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Back", color = SparkHeaderNavy, fontWeight = FontWeight.Bold)
        }

        Surface(
            color = SparkDangerSoft,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("helplines_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Free Child & Emergency Helplines",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SparkDangerText,
                        fontWeight = FontWeight.Bold
                    )
                )
                SafetyGuardrails.emergencyHelplines.forEach { helpline ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = helpline.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = SparkInk,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = helpline.description,
                                style = MaterialTheme.typography.bodySmall.copy(color = SparkMutedInk)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${helpline.number}"))
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Dial ${helpline.title}",
                                tint = SparkDangerText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(helpline.number, color = SparkDangerText, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Text(
            text = "Talk To Someone You Trust",
            style = MaterialTheme.typography.titleLarge.copy(color = SparkHeaderNavy)
        )
        Text(
            text = "NEXUS doesn't send messages for you—these conversation starters help you reach out to a real trusted adult.",
            style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk)
        )

        OfflineLearningBank.trustedAdults.forEach { role ->
            val copied = copiedRole == role.title
            Surface(
                color = SparkMintCard.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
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
                        Text(
                            text = role.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = SparkHeaderNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(role.starterLine))
                                copiedRole = role.title
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = "Copy conversation starter for ${role.title}",
                                tint = SparkTealPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = role.description,
                        style = MaterialTheme.typography.bodyMedium.copy(color = SparkMutedInk)
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "\"${role.starterLine}\"",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = SparkInk,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Offline Safety Guide",
            style = MaterialTheme.typography.titleLarge.copy(color = SparkHeaderNavy)
        )
        OfflineLearningBank.safetyGuides.forEach { guide ->
            Surface(
                color = SparkYellowCard.copy(alpha = 0.7f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = SparkInk,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    guide.steps.forEach { step ->
                        Text(
                            text = "• $step",
                            style = MaterialTheme.typography.bodyMedium.copy(color = SparkInk)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NexusRobotMascot(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier.semantics {
            contentDescription = "NEXUS friendly robot mascot"
        }
    ) {
        val w = size.width
        val h = size.height
        val navy = Color(0xFF174587)

        // Antenna stem & ball
        drawLine(
            color = navy,
            start = Offset(w * 0.5f, h * 0.22f),
            end = Offset(w * 0.5f, h * 0.09f),
            strokeWidth = w * 0.06f
        )
        drawCircle(
            color = navy,
            radius = w * 0.08f,
            center = Offset(w * 0.5f, h * 0.09f)
        )

        // Side ears
        drawRoundRect(
            color = navy,
            topLeft = Offset(w * 0.04f, h * 0.42f),
            size = Size(w * 0.10f, h * 0.24f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = navy,
            topLeft = Offset(w * 0.86f, h * 0.42f),
            size = Size(w * 0.10f, h * 0.24f),
            cornerRadius = CornerRadius(8f, 8f)
        )

        // Head outline
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.72f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )
        drawRoundRect(
            color = navy,
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.72f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
            style = Stroke(width = w * 0.07f)
        )

        // Visor face
        drawRoundRect(
            color = navy,
            topLeft = Offset(w * 0.24f, h * 0.36f),
            size = Size(w * 0.52f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )

        // Friendly eyes
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.32f, h * 0.43f),
            size = Size(w * 0.11f, h * 0.14f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.57f, h * 0.43f),
            size = Size(w * 0.11f, h * 0.14f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // Smile arc
        val smile = Path().apply {
            moveTo(w * 0.38f, h * 0.71f)
            quadraticTo(w * 0.50f, h * 0.79f, w * 0.62f, h * 0.71f)
        }
        drawPath(
            path = smile,
            color = navy,
            style = Stroke(width = w * 0.055f)
        )
    }
}
