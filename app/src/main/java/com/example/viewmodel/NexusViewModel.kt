package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiConfig
import com.example.ai.AssessmentLevel
import com.example.ai.ChatMessage
import com.example.ai.CheckMode
import com.example.ai.CheckResult
import com.example.ai.ImageEncodingHelper
import com.example.ai.KindnessCard
import com.example.ai.KindnessCardLanguage
import com.example.ai.KindnessCardVibe
import com.example.ai.LearnAiExplanation
import com.example.ai.NexusAiService
import com.example.ai.QuizQuestion
import com.example.ai.RewriteResult
import com.example.ai.RewriteStyle
import com.example.ai.RoleplayMessage
import com.example.ai.RoleplayScenario
import com.example.ai.SafetyGuardrails
import com.example.data.AppPreferences
import com.example.data.ChooseYourPathStory
import com.example.data.LearningTopic
import com.example.data.NetworkMonitor
import com.example.data.OfflineLearningBank
import com.example.data.StoryChoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class NexusTab(val label: String) {
    CHECK("Check"),
    REWRITE("Rewrite"),
    SUPPORT("Support"),
    LEARN("Learn")
}

enum class SupportPanel {
    HOME,
    CHAT,
    BREATHING,
    TRUSTED_ADULT,
    KINDNESS_CARD
}

enum class LearnSection(val label: String) {
    QUIZ("Quiz"),
    STORIES("Stories"),
    ROLEPLAY("AI Dojo")
}

sealed interface CheckUiState {
    data object Idle : CheckUiState
    data object Loading : CheckUiState
    data class Success(val result: CheckResult) : CheckUiState
    data class Error(val message: String, val isOffline: Boolean = false) : CheckUiState
}

sealed interface RewriteUiState {
    data object Idle : RewriteUiState
    data object Loading : RewriteUiState
    data class Success(val result: RewriteResult) : RewriteUiState
    data class Error(val message: String, val isOffline: Boolean = false) : RewriteUiState
}

data class NexusUiState(
    val currentTab: NexusTab = NexusTab.CHECK,
    val isOnline: Boolean = true,
    val aiConsentGranted: Boolean = false,
    val showConsentDialog: Boolean = false,
    val showPrivacySheet: Boolean = false,

    // Check screen state
    val checkInput: String = "",
    val checkMode: CheckMode = CheckMode.TONE_SAFETY,
    val checkScreenshotUri: String? = null,
    val checkScreenshotBase64: String? = null,
    val checkState: CheckUiState = CheckUiState.Idle,

    // Rewrite screen state
    val rewriteInput: String = "",
    val selectedRewriteStyle: RewriteStyle = RewriteStyle.KINDER,
    val selectedOptionIndex: Int? = null,
    val rewriteState: RewriteUiState = RewriteUiState.Idle,

    // Support screen state
    val supportPanel: SupportPanel = SupportPanel.HOME,
    val encouragementIndex: Int = 0,
    val chatMessages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "welcome",
            isUser = false,
            text = "Hi! I'm NEXUS (Nurturing Empathy, eXpression, Understanding & Support). You deserve to feel heard. Tell me what's going on, or try a calm breathing break or trusted-adult guide below."
        )
    ),
    val chatInput: String = "",
    val chatLoading: Boolean = false,
    val chatError: String? = null,
    val lastFailedChatMessage: String? = null,
    val showCrisisBanner: Boolean = false,

    // Learn screen state
    val learnSection: LearnSection = LearnSection.QUIZ,
    val selectedTopic: LearningTopic = OfflineLearningBank.topics.first(),
    val questions: List<QuizQuestion> = OfflineLearningBank.offlineQuestions,
    val currentQuestionIndex: Int = 0,
    val selectedAnswerIndex: Int? = null,
    val answeredQuestionIds: Set<String> = emptySet(),
    val quizScore: Int = 0,
    val quizAnsweredInRun: Int = 0,
    val quizCompleted: Boolean = false,
    val savedTotalCorrect: Int = 0,
    val savedTotalAnswered: Int = 0,
    val learnAiLoading: Boolean = false,
    val learnAiError: String? = null,
    val learnAiExplanation: LearnAiExplanation? = null,

    // Interactive Choose-Your-Path Story state
    val selectedStory: ChooseYourPathStory = OfflineLearningBank.stories.first(),
    val currentStoryNodeId: String = OfflineLearningBank.stories.first().startNodeId,
    val lastStoryFeedback: String? = null,
    val storyPoints: Int = 0,

    // AI Upstander Roleplay Dojo state
    val selectedRoleplayScenario: RoleplayScenario = OfflineLearningBank.roleplayScenarios.first(),
    val roleplayMessages: List<RoleplayMessage> = listOf(
        RoleplayMessage(
            id = "rp_intro_${OfflineLearningBank.roleplayScenarios.first().id}",
            isUser = false,
            senderName = OfflineLearningBank.roleplayScenarios.first().characterName,
            text = OfflineLearningBank.roleplayScenarios.first().introPrompt
        )
    ),
    val roleplayInput: String = "",
    val roleplaySuggestedReplies: List<String> = OfflineLearningBank.roleplayScenarios.first().starterReplies,
    val roleplayXp: Int = 0,
    val roleplayResolved: Boolean = false,
    val roleplayLoading: Boolean = false,
    val roleplayError: String? = null,

    // AI Kindness Card Studio state
    val kindnessVibe: KindnessCardVibe = KindnessCardVibe.CHEER_UP,
    val kindnessLanguage: KindnessCardLanguage = KindnessCardLanguage.ENGLISH,
    val kindnessNoteInput: String = "",
    val generatedKindnessCard: KindnessCard? = null,
    val kindnessCardLoading: Boolean = false,
    val kindnessCardError: String? = null
)

class NexusViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService = NexusAiService()
    private val preferences = AppPreferences(application.applicationContext)
    private val networkMonitor = NetworkMonitor(application.applicationContext)

    private var pendingConsentAction: (() -> Unit)? = null

    private val _uiState = MutableStateFlow(
        NexusUiState(isOnline = networkMonitor.isOnline())
    )
    val uiState: StateFlow<NexusUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            networkMonitor.onlineStatusFlow.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
        viewModelScope.launch {
            combine(preferences.aiConsentGranted, preferences.quizProgress) { consent, progress ->
                consent to progress
            }.collect { (consent, progress) ->
                _uiState.update {
                    it.copy(
                        aiConsentGranted = consent,
                        savedTotalCorrect = progress.first,
                        savedTotalAnswered = progress.second
                    )
                }
            }
        }
    }

    // --- Navigation & Privacy ---

    fun selectTab(tab: NexusTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun openPrivacySheet() {
        _uiState.update { it.copy(showPrivacySheet = true) }
    }

    fun dismissPrivacySheet() {
        _uiState.update { it.copy(showPrivacySheet = false) }
    }

    fun acceptAiConsent() {
        viewModelScope.launch {
            preferences.setAiConsentGranted(true)
            val action = pendingConsentAction
            pendingConsentAction = null
            _uiState.update { it.copy(aiConsentGranted = true, showConsentDialog = false) }
            action?.invoke()
        }
    }

    fun declineAiConsent() {
        pendingConsentAction = null
        _uiState.update { it.copy(showConsentDialog = false) }
    }

    private fun requireConsentAndOnline(
        onOffline: () -> Unit,
        action: () -> Unit
    ) {
        if (!networkMonitor.isOnline()) {
            onOffline()
            return
        }
        if (!_uiState.value.aiConsentGranted) {
            pendingConsentAction = {
                if (networkMonitor.isOnline()) {
                    action()
                } else {
                    onOffline()
                }
            }
            _uiState.update { it.copy(showConsentDialog = true) }
            return
        }
        action()
    }

    fun clearSessionAndLocalHistory() {
        viewModelScope.launch {
            preferences.clearAllLocalData()
            val firstStory = OfflineLearningBank.stories.first()
            val firstScenario = OfflineLearningBank.roleplayScenarios.first()
            _uiState.update {
                it.copy(
                    aiConsentGranted = false,
                    showPrivacySheet = false,
                    checkInput = "",
                    checkMode = CheckMode.TONE_SAFETY,
                    checkScreenshotUri = null,
                    checkScreenshotBase64 = null,
                    checkState = CheckUiState.Idle,
                    rewriteInput = "",
                    selectedOptionIndex = null,
                    rewriteState = RewriteUiState.Idle,
                    chatMessages = listOf(
                        ChatMessage(
                            id = "welcome_${UUID.randomUUID()}",
                            isUser = false,
                            text = "Session cleared. Hi! I'm NEXUS. You deserve to feel heard — whenever you're ready, we can start fresh."
                        )
                    ),
                    chatInput = "",
                    chatError = null,
                    lastFailedChatMessage = null,
                    showCrisisBanner = false,
                    currentQuestionIndex = 0,
                    selectedAnswerIndex = null,
                    answeredQuestionIds = emptySet(),
                    quizScore = 0,
                    quizAnsweredInRun = 0,
                    quizCompleted = false,
                    savedTotalCorrect = 0,
                    savedTotalAnswered = 0,
                    learnAiExplanation = null,
                    learnAiError = null,
                    selectedStory = firstStory,
                    currentStoryNodeId = firstStory.startNodeId,
                    lastStoryFeedback = null,
                    storyPoints = 0,
                    selectedRoleplayScenario = firstScenario,
                    roleplayMessages = listOf(
                        RoleplayMessage(
                            id = "rp_intro_${firstScenario.id}",
                            isUser = false,
                            senderName = firstScenario.characterName,
                            text = firstScenario.introPrompt
                        )
                    ),
                    roleplayInput = "",
                    roleplaySuggestedReplies = firstScenario.starterReplies,
                    roleplayXp = 0,
                    roleplayResolved = false,
                    roleplayLoading = false,
                    roleplayError = null,
                    kindnessVibe = KindnessCardVibe.CHEER_UP,
                    kindnessLanguage = KindnessCardLanguage.ENGLISH,
                    kindnessNoteInput = "",
                    generatedKindnessCard = null,
                    kindnessCardLoading = false,
                    kindnessCardError = null
                )
            }
        }
    }

    // --- Check Screen ---

    fun updateCheckInput(text: String) {
        _uiState.update {
            it.copy(
                checkInput = text.take(AiConfig.MAX_MESSAGE_LENGTH),
                checkState = if (it.checkState is CheckUiState.Error) CheckUiState.Idle else it.checkState
            )
        }
    }

    fun setCheckMode(mode: CheckMode) {
        _uiState.update {
            it.copy(
                checkMode = mode,
                checkState = CheckUiState.Idle
            )
        }
    }

    fun attachCheckScreenshot(uri: Uri) {
        val context = getApplication<Application>().applicationContext
        viewModelScope.launch {
            ImageEncodingHelper.encodeUriToDataUrl(context, uri)
                .onSuccess { dataUrl ->
                    _uiState.update {
                        it.copy(
                            checkScreenshotUri = uri.toString(),
                            checkScreenshotBase64 = dataUrl,
                            checkState = if (it.checkState is CheckUiState.Error) CheckUiState.Idle else it.checkState
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            checkState = CheckUiState.Error("Couldn't read that screenshot image. Try picking another image or pasting the text.")
                        )
                    }
                }
        }
    }

    fun clearCheckScreenshot() {
        _uiState.update {
            it.copy(
                checkScreenshotUri = null,
                checkScreenshotBase64 = null
            )
        }
    }

    fun clearCheck() {
        _uiState.update {
            it.copy(
                checkInput = "",
                checkScreenshotUri = null,
                checkScreenshotBase64 = null,
                checkState = CheckUiState.Idle
            )
        }
    }

    fun submitCheckMessage() {
        val state = _uiState.value
        val input = state.checkInput.trim()
        val screenshotData = state.checkScreenshotBase64
        val mode = state.checkMode

        if (input.isEmpty() && screenshotData.isNullOrBlank()) {
            _uiState.update {
                it.copy(checkState = CheckUiState.Error("Type/paste a message or attach a screenshot first so NEXUS can check it."))
            }
            return
        }

        // On-device crisis safeguard runs immediately, even offline or without AI key.
        val localCrisis = SafetyGuardrails.detectLocalCrisis(input)
        val redaction = SafetyGuardrails.redactSensitiveInfo(input)

        requireConsentAndOnline(
            onOffline = {
                if (localCrisis.shouldShowHelpBanner) {
                    _uiState.update {
                        it.copy(
                            checkState = CheckUiState.Success(
                                buildOfflineCrisisResult(localCrisis, mode, redaction.redactedCategories)
                            )
                        )
                    }
                } else {
                    val msg = if (!networkMonitor.isOnline()) {
                        "You're offline right now. Your text is safe here—tap Check again once internet returns, or explore offline Stories, Lessons, and Helplines."
                    } else {
                        SafetyGuardrails.sanitizeAiError(httpCode = 0, isMissingKey = true)
                    }
                    _uiState.update {
                        it.copy(checkState = CheckUiState.Error(msg, isOffline = !networkMonitor.isOnline()))
                    }
                }
            },
            action = {
                viewModelScope.launch {
                    _uiState.update { it.copy(checkState = CheckUiState.Loading) }
                    aiService.checkMessage(
                        message = input,
                        mode = mode,
                        imageBase64DataUrl = screenshotData
                    )
                        .onSuccess { result ->
                            _uiState.update { it.copy(checkState = CheckUiState.Success(result)) }
                        }
                        .onFailure { err ->
                            if (localCrisis.shouldShowHelpBanner) {
                                _uiState.update {
                                    it.copy(
                                        checkState = CheckUiState.Success(
                                            buildOfflineCrisisResult(localCrisis, mode, redaction.redactedCategories)
                                        )
                                    )
                                }
                            } else {
                                _uiState.update {
                                    it.copy(
                                        checkState = CheckUiState.Error(
                                            err.message ?: "NEXUS couldn't check that right now."
                                        )
                                    )
                                }
                            }
                        }
                }
            }
        )
    }

    private fun buildOfflineCrisisResult(
        crisis: SafetyGuardrails.CrisisDetectionResult,
        mode: CheckMode,
        redactedCategories: List<String>
    ): CheckResult {
        return CheckResult(
            level = if (crisis.isCrisis) AssessmentLevel.UNSAFE else AssessmentLevel.CONCERNING,
            meterPosition = if (crisis.isCrisis) 0.92f else 0.76f,
            shortLabel = if (crisis.isCrisis) "Urgent Support" else "Check With Adult",
            category = crisis.category,
            concerningPhrases = listOfNotNull(crisis.matchedSignal),
            contextSignals = listOf("Detected on your device right away (works even without internet)."),
            explanation = "NEXUS noticed words that suggest serious stress, threats, or hurt. You don't have to deal with this alone.",
            uncertaintyNote = "This alert came from NEXUS's built-in on-device checker so safety help is never delayed.",
            nextSteps = listOf(
                "Tell a parent, guardian, teacher, or school counsellor right away.",
                "India Helplines: 1098 (CHILDLINE), 14416 (Tele-MANAS), 1930 (Cybercrime).",
                "Emergency anywhere: 112 / 911 / 999."
            ),
            safetyGuidance = crisis.guidance,
            mode = mode,
            emotionalDistressDetected = true,
            redactedPiiTypes = redactedCategories
        )
    }

    fun sendCheckedMessageToRewrite() {
        val text = _uiState.value.checkInput.trim()
        _uiState.update {
            it.copy(
                rewriteInput = text,
                rewriteState = RewriteUiState.Idle,
                selectedOptionIndex = null,
                currentTab = NexusTab.REWRITE
            )
        }
    }

    fun openSupportFromCheck() {
        val checkText = _uiState.value.checkInput.trim()
        val localCrisis = SafetyGuardrails.detectLocalCrisis(checkText)
        _uiState.update { state ->
            val prefill = if (checkText.isNotEmpty()) {
                "I received this message and wasn't sure how to handle it: \"$checkText\""
            } else {
                state.chatInput
            }
            state.copy(
                currentTab = NexusTab.SUPPORT,
                supportPanel = SupportPanel.CHAT,
                chatInput = prefill,
                showCrisisBanner = state.showCrisisBanner || localCrisis.shouldShowHelpBanner
            )
        }
    }

    // --- Rewrite Screen ---

    fun updateRewriteInput(text: String) {
        _uiState.update {
            it.copy(
                rewriteInput = text.take(AiConfig.MAX_MESSAGE_LENGTH),
                rewriteState = if (it.rewriteState is RewriteUiState.Error) RewriteUiState.Idle else it.rewriteState
            )
        }
    }

    fun selectRewriteStyle(style: RewriteStyle) {
        _uiState.update { it.copy(selectedRewriteStyle = style) }
    }

    fun selectRewriteOption(index: Int) {
        _uiState.update { it.copy(selectedOptionIndex = index) }
    }

    fun clearRewriteResultOnly() {
        _uiState.update { it.copy(rewriteState = RewriteUiState.Idle, selectedOptionIndex = null) }
    }

    fun submitRewrite() {
        val input = _uiState.value.rewriteInput.trim()
        val style = _uiState.value.selectedRewriteStyle
        if (input.isEmpty()) {
            _uiState.update {
                it.copy(rewriteState = RewriteUiState.Error("Write what you'd like to say first, then pick a style."))
            }
            return
        }

        // On-device crisis check blocks unsafe drafts even when offline.
        val localCrisis = SafetyGuardrails.detectLocalCrisis(input)
        if (localCrisis.isCrisis) {
            _uiState.update {
                it.copy(
                    rewriteState = RewriteUiState.Success(
                        RewriteResult(
                            safetyBlocked = true,
                            safetyMessage = localCrisis.guidance,
                            alternatives = emptyList(),
                            tip = "You deserve support right away. Open Support or talk to a trusted adult."
                        )
                    )
                )
            }
            return
        }

        requireConsentAndOnline(
            onOffline = {
                val msg = if (!networkMonitor.isOnline()) {
                    "You're offline right now. Your draft is saved here—try again once your internet is back."
                } else {
                    SafetyGuardrails.sanitizeAiError(httpCode = 0, isMissingKey = true)
                }
                _uiState.update {
                    it.copy(rewriteState = RewriteUiState.Error(msg, isOffline = !networkMonitor.isOnline()))
                }
            },
            action = {
                viewModelScope.launch {
                    _uiState.update { it.copy(rewriteState = RewriteUiState.Loading, selectedOptionIndex = null) }
                    aiService.rewriteMessage(input, style)
                        .onSuccess { result ->
                            _uiState.update {
                                it.copy(
                                    rewriteState = RewriteUiState.Success(result),
                                    selectedOptionIndex = if (result.alternatives.isNotEmpty()) 0 else null
                                )
                            }
                        }
                        .onFailure { err ->
                            _uiState.update {
                                it.copy(
                                    rewriteState = RewriteUiState.Error(
                                        err.message ?: "Could not rewrite right now. Please try again."
                                    )
                                )
                            }
                        }
                }
            }
        )
    }

    // --- Support Screen ---

    fun setSupportPanel(panel: SupportPanel) {
        _uiState.update { it.copy(supportPanel = panel) }
    }

    fun cycleEncouragement() {
        _uiState.update { state ->
            val next = (state.encouragementIndex + 1) % OfflineLearningBank.encouragements.size
            state.copy(encouragementIndex = next)
        }
    }

    fun updateChatInput(text: String) {
        _uiState.update {
            it.copy(
                chatInput = text.take(AiConfig.MAX_MESSAGE_LENGTH),
                chatError = null
            )
        }
    }

    fun startNewSupportConversation() {
        _uiState.update {
            it.copy(
                chatMessages = listOf(
                    ChatMessage(
                        id = "welcome_${UUID.randomUUID()}",
                        isUser = false,
                        text = "Started a fresh chat! Remember, you deserve to feel heard. What would you like to talk through?"
                    )
                ),
                chatInput = "",
                chatError = null,
                lastFailedChatMessage = null,
                showCrisisBanner = false
            )
        }
    }

    fun sendChatMessage(overrideMessage: String? = null) {
        val text = (overrideMessage ?: _uiState.value.chatInput).trim()
        if (text.isEmpty() || _uiState.value.chatLoading) return

        // Always detect crisis signals locally first so help & helplines NEVER wait on internet or AI.
        val localCrisis = SafetyGuardrails.detectLocalCrisis(text)
        if (localCrisis.shouldShowHelpBanner) {
            _uiState.update { it.copy(showCrisisBanner = true) }
        }

        requireConsentAndOnline(
            onOffline = {
                if (localCrisis.shouldShowHelpBanner) {
                    val userMsg = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = true,
                        text = text
                    )
                    val crisisReply = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = localCrisis.guidance,
                        isCrisisGuidance = true
                    )
                    _uiState.update {
                        it.copy(
                            supportPanel = SupportPanel.CHAT,
                            chatMessages = it.chatMessages + userMsg + crisisReply,
                            chatInput = if (overrideMessage == null) "" else it.chatInput,
                            chatError = null,
                            showCrisisBanner = true
                        )
                    }
                } else {
                    val msg = if (!networkMonitor.isOnline()) {
                        "AI chat needs an internet connection, so your message wasn't sent. You can still use the Breathing Exercise, Helplines (1098/1930/14416), and Trusted Adult guide offline!"
                    } else {
                        SafetyGuardrails.sanitizeAiError(httpCode = 0, isMissingKey = true)
                    }
                    _uiState.update {
                        it.copy(
                            supportPanel = SupportPanel.CHAT,
                            chatError = msg,
                            lastFailedChatMessage = text
                        )
                    }
                }
            },
            action = {
                val priorHistory = _uiState.value.chatMessages
                val userMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = true,
                    text = text
                )
                _uiState.update {
                    it.copy(
                        supportPanel = SupportPanel.CHAT,
                        chatMessages = it.chatMessages + userMsg,
                        chatInput = if (overrideMessage == null) "" else it.chatInput,
                        chatLoading = true,
                        chatError = null,
                        lastFailedChatMessage = null,
                        showCrisisBanner = it.showCrisisBanner || localCrisis.shouldShowHelpBanner
                    )
                }

                viewModelScope.launch {
                    aiService.sendSupportChat(priorHistory, text)
                        .onSuccess { reply ->
                            val botMsg = ChatMessage(
                                id = UUID.randomUUID().toString(),
                                isUser = false,
                                text = reply.reply,
                                isCrisisGuidance = reply.crisisDetected || reply.suggestTrustedAdult || localCrisis.shouldShowHelpBanner
                            )
                            _uiState.update {
                                it.copy(
                                    chatMessages = it.chatMessages + botMsg,
                                    chatLoading = false,
                                    showCrisisBanner = it.showCrisisBanner || reply.crisisDetected || localCrisis.shouldShowHelpBanner
                                )
                            }
                        }
                        .onFailure { err ->
                            if (localCrisis.shouldShowHelpBanner) {
                                val fallbackReply = ChatMessage(
                                    id = UUID.randomUUID().toString(),
                                    isUser = false,
                                    text = localCrisis.guidance,
                                    isCrisisGuidance = true
                                )
                                _uiState.update {
                                    it.copy(
                                        chatMessages = it.chatMessages + fallbackReply,
                                        chatLoading = false,
                                        chatError = null,
                                        showCrisisBanner = true
                                    )
                                }
                            } else {
                                _uiState.update {
                                    it.copy(
                                        chatLoading = false,
                                        chatError = err.message ?: "Could not reach NEXUS AI right now.",
                                        lastFailedChatMessage = text
                                    )
                                }
                            }
                        }
                }
            }
        )
    }

    fun retryLastChatMessage() {
        val failed = _uiState.value.lastFailedChatMessage ?: return
        _uiState.update { state ->
            val trimmedList = if (state.chatMessages.lastOrNull()?.let { it.isUser && it.text == failed } == true) {
                state.chatMessages.dropLast(1)
            } else {
                state.chatMessages
            }
            state.copy(chatMessages = trimmedList, chatError = null)
        }
        sendChatMessage(overrideMessage = failed)
    }

    // --- Learn Screen (Quiz + Interactive Stories) ---

    fun setLearnSection(section: LearnSection) {
        _uiState.update { it.copy(learnSection = section) }
    }

    fun selectStory(story: ChooseYourPathStory) {
        _uiState.update {
            it.copy(
                selectedStory = story,
                currentStoryNodeId = story.startNodeId,
                lastStoryFeedback = null,
                storyPoints = 0
            )
        }
    }

    fun chooseStoryOption(choice: StoryChoice) {
        _uiState.update { state ->
            state.copy(
                currentStoryNodeId = choice.nextNodeId,
                lastStoryFeedback = choice.feedback,
                storyPoints = state.storyPoints + choice.points
            )
        }
    }

    fun restartCurrentStory() {
        _uiState.update { state ->
            itCopyRestartStory(state)
        }
    }

    private fun itCopyRestartStory(state: NexusUiState): NexusUiState =
        state.copy(
            currentStoryNodeId = state.selectedStory.startNodeId,
            lastStoryFeedback = null,
            storyPoints = 0
        )

    fun selectTopic(topic: LearningTopic) {
        val topicQuestions = OfflineLearningBank.offlineQuestions.filter { it.topicId == topic.id }
        val orderedQuestions = if (topicQuestions.isNotEmpty()) {
            topicQuestions + OfflineLearningBank.offlineQuestions.filter { it.topicId != topic.id }
        } else {
            OfflineLearningBank.offlineQuestions
        }
        _uiState.update {
            it.copy(
                learnSection = LearnSection.QUIZ,
                selectedTopic = topic,
                questions = orderedQuestions,
                currentQuestionIndex = 0,
                selectedAnswerIndex = null,
                answeredQuestionIds = emptySet(),
                quizScore = 0,
                quizAnsweredInRun = 0,
                quizCompleted = false,
                learnAiExplanation = null,
                learnAiError = null
            )
        }
    }

    fun selectQuizAnswer(optionIndex: Int) {
        val state = _uiState.value
        if (state.selectedAnswerIndex != null || state.quizCompleted) return
        val currentQ = state.questions.getOrNull(state.currentQuestionIndex) ?: return
        if (currentQ.id in state.answeredQuestionIds) return

        val isCorrect = optionIndex == currentQ.correctIndex
        val newScore = state.quizScore + if (isCorrect) 1 else 0
        val newAnswered = state.quizAnsweredInRun + 1
        val newTotalCorrect = state.savedTotalCorrect + if (isCorrect) 1 else 0
        val newTotalAnswered = state.savedTotalAnswered + 1

        _uiState.update {
            it.copy(
                selectedAnswerIndex = optionIndex,
                answeredQuestionIds = it.answeredQuestionIds + currentQ.id,
                quizScore = newScore,
                quizAnsweredInRun = newAnswered
            )
        }

        viewModelScope.launch {
            preferences.saveQuizProgress(newTotalCorrect, newTotalAnswered)
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        val nextIdx = state.currentQuestionIndex + 1
        if (nextIdx >= state.questions.size) {
            _uiState.update {
                it.copy(
                    quizCompleted = true,
                    selectedAnswerIndex = null,
                    learnAiExplanation = null,
                    learnAiError = null
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    currentQuestionIndex = nextIdx,
                    selectedAnswerIndex = null,
                    learnAiExplanation = null,
                    learnAiError = null
                )
            }
        }
    }

    fun restartQuiz() {
        _uiState.update {
            it.copy(
                questions = OfflineLearningBank.offlineQuestions,
                currentQuestionIndex = 0,
                selectedAnswerIndex = null,
                answeredQuestionIds = emptySet(),
                quizScore = 0,
                quizAnsweredInRun = 0,
                quizCompleted = false,
                learnAiExplanation = null,
                learnAiError = null
            )
        }
    }

    fun askAiToExplainCurrent() {
        val state = _uiState.value
        val currentQ = state.questions.getOrNull(state.currentQuestionIndex)
        val topicTitle = currentQ?.topicTitle ?: state.selectedTopic.title
        val correctText = currentQ?.options?.getOrNull(currentQ.correctIndex)

        requireConsentAndOnline(
            onOffline = {
                val msg = if (!networkMonitor.isOnline()) {
                    "You're offline right now, so AI explanations are paused. Built-in lesson summaries, stories, and quiz explanations still work!"
                } else {
                    SafetyGuardrails.sanitizeAiError(httpCode = 0, isMissingKey = true)
                }
                _uiState.update { it.copy(learnAiError = msg) }
            },
            action = {
                viewModelScope.launch {
                    _uiState.update { it.copy(learnAiLoading = true, learnAiError = null) }
                    aiService.explainConcept(
                        topicTitle = topicTitle,
                        questionText = currentQ?.question,
                        correctOption = correctText
                    ).onSuccess { explanation ->
                        _uiState.update {
                            it.copy(learnAiLoading = false, learnAiExplanation = explanation)
                        }
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(
                                learnAiLoading = false,
                                learnAiError = err.message ?: "Couldn't load AI explanation right now."
                            )
                        }
                    }
                }
            }
        )
    }

    fun generateAiPracticeQuestion() {
        val topic = _uiState.value.selectedTopic
        requireConsentAndOnline(
            onOffline = {
                val msg = if (!networkMonitor.isOnline()) {
                    "You're offline right now. Enjoy our built-in quiz questions and stories, and try AI questions when you're back online!"
                } else {
                    SafetyGuardrails.sanitizeAiError(httpCode = 0, isMissingKey = true)
                }
                _uiState.update { it.copy(learnAiError = msg) }
            },
            action = {
                viewModelScope.launch {
                    _uiState.update { it.copy(learnAiLoading = true, learnAiError = null) }
                    aiService.generatePracticeQuestion(topic.id, topic.title)
                        .onSuccess { newQuestion ->
                            _uiState.update { state ->
                                applyGeneratedQuestion(state, newQuestion)
                            }
                        }
                        .onFailure { err ->
                            _uiState.update {
                                it.copy(
                                    learnAiLoading = false,
                                    learnAiError = err.message ?: "Couldn't create a new question right now."
                                )
                            }
                        }
                }
            }
        )
    }

    // --- AI Upstander Roleplay Dojo ---

    fun selectRoleplayScenario(scenario: RoleplayScenario) {
        _uiState.update {
            it.copy(
                selectedRoleplayScenario = scenario,
                roleplayMessages = listOf(
                    RoleplayMessage(
                        id = "rp_intro_${scenario.id}_${UUID.randomUUID().toString().take(6)}",
                        isUser = false,
                        senderName = scenario.characterName,
                        text = scenario.introPrompt
                    )
                ),
                roleplayInput = "",
                roleplaySuggestedReplies = scenario.starterReplies,
                roleplayResolved = false,
                roleplayLoading = false,
                roleplayError = null
            )
        }
    }

    fun updateRoleplayInput(text: String) {
        _uiState.update {
            it.copy(
                roleplayInput = text.take(AiConfig.MAX_MESSAGE_LENGTH),
                roleplayError = null
            )
        }
    }

    fun resetRoleplayScenario() {
        selectRoleplayScenario(_uiState.value.selectedRoleplayScenario)
    }

    fun sendRoleplayReply(overrideReply: String? = null) {
        val state = _uiState.value
        val replyText = (overrideReply ?: state.roleplayInput).trim()
        if (replyText.isEmpty() || state.roleplayLoading) return

        val localCrisis = SafetyGuardrails.detectLocalCrisis(replyText)
        if (localCrisis.shouldShowHelpBanner) {
            val userMsg = RoleplayMessage(
                id = UUID.randomUUID().toString(),
                isUser = true,
                senderName = "You",
                text = replyText
            )
            val botMsg = RoleplayMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                senderName = state.selectedRoleplayScenario.characterName,
                text = "Let's pause this practice chat right here.",
                coachFeedback = localCrisis.guidance,
                kindnessPointsAwarded = 0
            )
            _uiState.update {
                it.copy(
                    roleplayMessages = it.roleplayMessages + userMsg + botMsg,
                    roleplayInput = if (overrideReply == null) "" else it.roleplayInput,
                    roleplayResolved = true,
                    roleplayError = null
                )
            }
            return
        }

        requireConsentAndOnline(
            onOffline = {
                val msg = if (!networkMonitor.isOnline()) {
                    "You're offline right now, so live AI roleplay is paused. Try the offline Choose-Your-Path Stories right next to AI Dojo!"
                } else {
                    SafetyGuardrails.sanitizeAiError(httpCode = 0, isMissingKey = true)
                }
                _uiState.update { it.copy(roleplayError = msg) }
            },
            action = {
                val currentScenario = _uiState.value.selectedRoleplayScenario
                val priorHistory = _uiState.value.roleplayMessages
                val userMsg = RoleplayMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = true,
                    senderName = "You",
                    text = replyText
                )
                _uiState.update {
                    it.copy(
                        roleplayMessages = it.roleplayMessages + userMsg,
                        roleplayInput = if (overrideReply == null) "" else it.roleplayInput,
                        roleplayLoading = true,
                        roleplayError = null
                    )
                }
                viewModelScope.launch {
                    aiService.runRoleplayTurn(currentScenario, priorHistory, replyText)
                        .onSuccess { turn ->
                            val botMsg = RoleplayMessage(
                                id = UUID.randomUUID().toString(),
                                isUser = false,
                                senderName = currentScenario.characterName,
                                text = turn.characterReply,
                                coachFeedback = turn.coachFeedback,
                                kindnessPointsAwarded = turn.kindnessPoints
                            )
                            _uiState.update {
                                it.copy(
                                    roleplayMessages = it.roleplayMessages + botMsg,
                                    roleplaySuggestedReplies = turn.suggestedReplies,
                                    roleplayXp = it.roleplayXp + turn.kindnessPoints,
                                    roleplayResolved = it.roleplayResolved || turn.scenarioResolved,
                                    roleplayLoading = false
                                )
                            }
                        }
                        .onFailure { err ->
                            _uiState.update {
                                it.copy(
                                    roleplayLoading = false,
                                    roleplayError = err.message ?: "Couldn't reach AI Dojo right now. Please try again."
                                )
                            }
                        }
                }
            }
        )
    }

    // --- AI Kindness Card Studio ---

    fun selectKindnessVibe(vibe: KindnessCardVibe) {
        _uiState.update { it.copy(kindnessVibe = vibe, kindnessCardError = null) }
    }

    fun selectKindnessLanguage(language: KindnessCardLanguage) {
        _uiState.update { it.copy(kindnessLanguage = language, kindnessCardError = null) }
    }

    fun updateKindnessNote(text: String) {
        _uiState.update {
            it.copy(
                kindnessNoteInput = text.take(240),
                kindnessCardError = null
            )
        }
    }

    fun generateKindnessCard() {
        val state = _uiState.value
        val vibe = state.kindnessVibe
        val language = state.kindnessLanguage
        val note = state.kindnessNoteInput.trim()

        requireConsentAndOnline(
            onOffline = {
                val fallback = OfflineLearningBank.fallbackKindnessCard(vibe, language)
                val info = if (!networkMonitor.isOnline()) {
                    "You're offline right now, so NEXUS created a built-in kindness template card you can listen to, copy, or share!"
                } else {
                    SafetyGuardrails.sanitizeAiError(httpCode = 0, isMissingKey = true)
                }
                _uiState.update {
                    it.copy(
                        generatedKindnessCard = fallback,
                        kindnessCardLoading = false,
                        kindnessCardError = info
                    )
                }
            },
            action = {
                viewModelScope.launch {
                    _uiState.update { it.copy(kindnessCardLoading = true, kindnessCardError = null) }
                    aiService.generateKindnessCard(vibe, language, note)
                        .onSuccess { card ->
                            _uiState.update {
                                it.copy(
                                    generatedKindnessCard = card,
                                    kindnessCardLoading = false,
                                    kindnessCardError = null
                                )
                            }
                        }
                        .onFailure { err ->
                            val fallback = OfflineLearningBank.fallbackKindnessCard(vibe, language)
                            _uiState.update {
                                it.copy(
                                    generatedKindnessCard = fallback,
                                    kindnessCardLoading = false,
                                    kindnessCardError = (err.message ?: "AI was busy") + " Showing a built-in card template meanwhile."
                                )
                            }
                        }
                }
            }
        )
    }

    companion object {
        /**
         * Inserts a newly generated AI question without bringing back an already-answered
         * question right after it (prevents double-scoring bug).
         */
        fun applyGeneratedQuestion(state: NexusUiState, newQuestion: QuizQuestion): NexusUiState {
            val currentQ = state.questions.getOrNull(state.currentQuestionIndex)
            val alreadyAnsweredCurrent = state.selectedAnswerIndex != null ||
                (currentQ != null && currentQ.id in state.answeredQuestionIds)

            val (updatedQuestions, nextIndex) = when {
                state.quizCompleted -> {
                    (state.questions + newQuestion) to state.questions.size
                }
                alreadyAnsweredCurrent -> {
                    val insertIdx = (state.currentQuestionIndex + 1).coerceAtMost(state.questions.size)
                    val list = state.questions.toMutableList().apply { add(insertIdx, newQuestion) }
                    list to insertIdx
                }
                else -> {
                    val insertIdx = state.currentQuestionIndex.coerceIn(0, state.questions.size)
                    val list = state.questions.toMutableList().apply { add(insertIdx, newQuestion) }
                    list to insertIdx
                }
            }

            return state.copy(
                questions = updatedQuestions,
                currentQuestionIndex = nextIndex,
                selectedAnswerIndex = null,
                quizCompleted = false,
                learnAiLoading = false,
                learnAiExplanation = null
            )
        }
    }
}
