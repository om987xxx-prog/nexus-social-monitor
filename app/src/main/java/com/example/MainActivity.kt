package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AiConsentDialog
import com.example.ui.components.NexusHeader
import com.example.ui.components.NexusPrivacyBanner
import com.example.ui.components.NexusTopNavBar
import com.example.ui.components.PrivacyAndClearSheet
import com.example.ui.screens.CheckScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.RewriteScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.theme.NexusTheme
import com.example.ui.theme.SparkSurfaceWhite
import com.example.viewmodel.NexusTab
import com.example.viewmodel.NexusViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NexusTheme {
                NexusApp()
            }
        }
    }
}

@Composable
fun NexusApp(
    viewModel: NexusViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.showConsentDialog) {
        AiConsentDialog(
            onAccept = viewModel::acceptAiConsent,
            onDecline = viewModel::declineAiConsent
        )
    }

    if (state.showPrivacySheet) {
        PrivacyAndClearSheet(
            aiConsentGranted = state.aiConsentGranted,
            onDismiss = viewModel::dismissPrivacySheet,
            onClearAll = viewModel::clearSessionAndLocalHistory
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SparkSurfaceWhite),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NexusHeader(isOnline = state.isOnline)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NexusTopNavBar(
                currentTab = state.currentTab,
                onTabSelected = viewModel::selectTab
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (state.currentTab) {
                    NexusTab.CHECK -> CheckScreen(
                        inputText = state.checkInput,
                        checkState = state.checkState,
                        onInputChange = viewModel::updateCheckInput,
                        onClear = viewModel::clearCheck,
                        onCheckMessage = viewModel::submitCheckMessage,
                        onSendToRewrite = viewModel::sendCheckedMessageToRewrite,
                        onOpenSupport = viewModel::openSupportFromCheck
                    )

                    NexusTab.REWRITE -> RewriteScreen(
                        inputText = state.rewriteInput,
                        selectedStyle = state.selectedRewriteStyle,
                        selectedOptionIndex = state.selectedOptionIndex,
                        rewriteState = state.rewriteState,
                        onInputChange = viewModel::updateRewriteInput,
                        onStyleSelected = viewModel::selectRewriteStyle,
                        onSelectOption = viewModel::selectRewriteOption,
                        onSubmitRewrite = viewModel::submitRewrite,
                        onClearResult = viewModel::clearRewriteResultOnly,
                        onOpenSupport = { viewModel.selectTab(NexusTab.SUPPORT) }
                    )

                    NexusTab.SUPPORT -> SupportScreen(
                        panel = state.supportPanel,
                        encouragementIndex = state.encouragementIndex,
                        chatMessages = state.chatMessages,
                        chatInput = state.chatInput,
                        chatLoading = state.chatLoading,
                        chatError = state.chatError,
                        showCrisisBanner = state.showCrisisBanner,
                        onSelectPanel = viewModel::setSupportPanel,
                        onCycleEncouragement = viewModel::cycleEncouragement,
                        onChatInputChange = viewModel::updateChatInput,
                        onSendChat = viewModel::sendChatMessage,
                        onRetryChat = viewModel::retryLastChatMessage,
                        onNewConversation = viewModel::startNewSupportConversation
                    )

                    NexusTab.LEARN -> LearnScreen(
                        selectedTopic = state.selectedTopic,
                        questions = state.questions,
                        currentQuestionIndex = state.currentQuestionIndex,
                        selectedAnswerIndex = state.selectedAnswerIndex,
                        quizScore = state.quizScore,
                        quizCompleted = state.quizCompleted,
                        savedTotalCorrect = state.savedTotalCorrect,
                        savedTotalAnswered = state.savedTotalAnswered,
                        aiLoading = state.learnAiLoading,
                        aiError = state.learnAiError,
                        aiExplanation = state.learnAiExplanation,
                        onSelectTopic = viewModel::selectTopic,
                        onSelectAnswer = viewModel::selectQuizAnswer,
                        onNextQuestion = viewModel::nextQuestion,
                        onRestartQuiz = viewModel::restartQuiz,
                        onAskAiExplain = viewModel::askAiToExplainCurrent,
                        onGenerateAiQuestion = viewModel::generateAiPracticeQuestion
                    )
                }
            }

            NexusPrivacyBanner(
                currentTab = state.currentTab,
                onClick = viewModel::openPrivacySheet
            )
        }
    }
}
