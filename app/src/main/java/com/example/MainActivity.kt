package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.ParentalRepository
import com.example.ui.components.AiConsentDialog
import com.example.ui.components.NexusHeader
import com.example.ui.components.NexusPrivacyBanner
import com.example.ui.components.NexusTopNavBar
import com.example.ui.components.PrivacyAndClearSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CheckScreen
import com.example.ui.screens.ChildMonitorSheet
import com.example.ui.screens.ChildNameSetupScreen
import com.example.ui.screens.FaceOnboardingScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.RewriteScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.theme.NexusTheme
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkSurfaceWhite
import com.example.viewmodel.AccountBootstrapState
import com.example.viewmodel.NexusTab
import com.example.viewmodel.NexusViewModel
import com.example.viewmodel.ParentalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before Compose UI or ViewModels.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            NexusTheme {
                NexusRootGate()
            }
        }
    }
}

@Composable
fun NexusRootGate() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val credentialManager = remember(context) { CredentialManager.create(context) }

        key(user.uid) {
            val parentalViewModel: ParentalViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        ParentalViewModel(app, ParentalRepository(db), user.uid)
                    }
                }
            )
            val toolsViewModel: NexusViewModel = viewModel(key = "tools_${user.uid}")

            NexusAuthenticatedShell(
                googleDisplayName = user.displayName.orEmpty(),
                parentalViewModel = parentalViewModel,
                toolsViewModel = toolsViewModel,
                onSignOut = {
                    signOutUser(credentialManager, scope)
                }
            )
        }
    }
}

@Composable
private fun NexusAuthenticatedShell(
    googleDisplayName: String,
    parentalViewModel: ParentalViewModel,
    toolsViewModel: NexusViewModel,
    onSignOut: () -> Unit
) {
    val pState by parentalViewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh permissions & sync child device usage when returning from Android Settings
    DisposableEffect(lifecycleOwner, pState.bootstrapState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                pState.bootstrapState is AccountBootstrapState.ActiveChild
            ) {
                parentalViewModel.refreshLocalMonitoringSnapshot(syncIfChildActive = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when (val boot = pState.bootstrapState) {
        AccountBootstrapState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SparkSurfaceWhite),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NexusHeader(isOnline = pState.isOnline)
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SparkTealPrimary)
                        Spacer(Modifier.height(12.dp))
                        Text("Loading your NEXUS profile...")
                    }
                }
            }
        }

        AccountBootstrapState.NeedsFaceScan -> {
            FaceOnboardingScreen(
                isOnline = pState.isOnline,
                isBusy = pState.faceScanBusy,
                errorMessage = pState.faceScanError,
                onCaptureBitmap = { bmp ->
                    parentalViewModel.submitInitialFaceScan(bmp, googleDisplayName)
                },
                onSignOutClick = onSignOut
            )
        }

        is AccountBootstrapState.NeedsChildName -> {
            ChildNameSetupScreen(
                isOnline = pState.isOnline,
                childNameInput = pState.childNameInput,
                isBusy = pState.childSetupBusy,
                errorMessage = pState.childSetupError,
                onNameChange = parentalViewModel::updateChildNameInput,
                onCreateId = parentalViewModel::submitChildNameForId
            )
        }

        is AccountBootstrapState.ActiveChild -> {
            if (pState.showChildMonitorSheet) {
                ChildMonitorSheet(
                    childName = boot.childProfile?.childName ?: boot.userProfile.displayName,
                    linkedParentCount = boot.childProfile?.parentUids?.size ?: 0,
                    state = pState,
                    onDismiss = parentalViewModel::dismissChildMonitorSheet,
                    onOpenRevealScanner = parentalViewModel::openRevealIdScanner,
                    onDismissRevealScanner = parentalViewModel::dismissRevealIdScanner,
                    onVerifyParentFaceBitmap = parentalViewModel::verifyParentFaceToRevealChildId,
                    onHideRevealedId = parentalViewModel::hideRevealedChildId,
                    onSyncNow = { parentalViewModel.syncChildActivityToCloud(withAiInsight = true) },
                    onRefreshPermissions = { parentalViewModel.refreshLocalMonitoringSnapshot() },
                    onSignOut = {
                        parentalViewModel.dismissChildMonitorSheet()
                        onSignOut()
                    },
                    usageAccessIntent = parentalViewModel::usageAccessSettingsIntent,
                    accessibilityIntent = parentalViewModel::accessibilitySettingsIntent
                )
            }

            NexusApp(
                viewModel = toolsViewModel,
                headerRoleActionLabel = "Child ID & Shield",
                onHeaderRoleActionClick = parentalViewModel::openChildMonitorSheet
            )
        }

        is AccountBootstrapState.ActiveParent -> {
            if (pState.parentShowHelperTools) {
                NexusApp(
                    viewModel = toolsViewModel,
                    headerRoleActionLabel = "Parental Controls",
                    onHeaderRoleActionClick = { parentalViewModel.toggleParentHelperTools(false) }
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SparkSurfaceWhite),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NexusHeader(
                        isOnline = pState.isOnline,
                        roleActionLabel = "Safety Tools",
                        onRoleActionClick = { parentalViewModel.toggleParentHelperTools(true) }
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    ) {
                        ParentDashboardScreen(
                            parentName = boot.userProfile.displayName,
                            state = pState,
                            onLinkCodeChange = parentalViewModel::updateLinkCodeInput,
                            onLinkChildClick = parentalViewModel::linkChildByEnteredId,
                            onSelectChild = parentalViewModel::selectLinkedChild,
                            onUnlinkChild = parentalViewModel::unlinkSelectedChild,
                            onRefreshInsights = parentalViewModel::refreshSelectedChildBehaviorInsight,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }

        is AccountBootstrapState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SparkSurfaceWhite),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NexusHeader(isOnline = pState.isOnline)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = boot.message,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary)
                    ) {
                        Text("Switch Account")
                    }
                }
            }
        }
    }
}

@Composable
fun NexusApp(
    viewModel: NexusViewModel = viewModel(),
    headerRoleActionLabel: String? = null,
    onHeaderRoleActionClick: (() -> Unit)? = null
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
        NexusHeader(
            isOnline = state.isOnline,
            roleActionLabel = headerRoleActionLabel,
            onRoleActionClick = onHeaderRoleActionClick
        )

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
                        checkMode = state.checkMode,
                        hasScreenshot = state.checkScreenshotBase64 != null,
                        checkState = state.checkState,
                        onInputChange = viewModel::updateCheckInput,
                        onModeSelected = viewModel::setCheckMode,
                        onAttachScreenshot = viewModel::attachCheckScreenshot,
                        onClearScreenshot = viewModel::clearCheckScreenshot,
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
                        kindnessVibe = state.kindnessVibe,
                        kindnessLanguage = state.kindnessLanguage,
                        kindnessNoteInput = state.kindnessNoteInput,
                        generatedKindnessCard = state.generatedKindnessCard,
                        kindnessCardLoading = state.kindnessCardLoading,
                        kindnessCardError = state.kindnessCardError,
                        onSelectPanel = viewModel::setSupportPanel,
                        onCycleEncouragement = viewModel::cycleEncouragement,
                        onChatInputChange = viewModel::updateChatInput,
                        onSendChat = viewModel::sendChatMessage,
                        onRetryChat = viewModel::retryLastChatMessage,
                        onNewConversation = viewModel::startNewSupportConversation,
                        onSelectKindnessVibe = viewModel::selectKindnessVibe,
                        onSelectKindnessLanguage = viewModel::selectKindnessLanguage,
                        onKindnessNoteChange = viewModel::updateKindnessNote,
                        onGenerateKindnessCard = viewModel::generateKindnessCard
                    )

                    NexusTab.LEARN -> LearnScreen(
                        learnSection = state.learnSection,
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
                        selectedStory = state.selectedStory,
                        currentStoryNodeId = state.currentStoryNodeId,
                        lastStoryFeedback = state.lastStoryFeedback,
                        storyPoints = state.storyPoints,
                        selectedRoleplayScenario = state.selectedRoleplayScenario,
                        roleplayMessages = state.roleplayMessages,
                        roleplayInput = state.roleplayInput,
                        roleplaySuggestedReplies = state.roleplaySuggestedReplies,
                        roleplayXp = state.roleplayXp,
                        roleplayResolved = state.roleplayResolved,
                        roleplayLoading = state.roleplayLoading,
                        roleplayError = state.roleplayError,
                        onSelectLearnSection = viewModel::setLearnSection,
                        onSelectTopic = viewModel::selectTopic,
                        onSelectAnswer = viewModel::selectQuizAnswer,
                        onNextQuestion = viewModel::nextQuestion,
                        onRestartQuiz = viewModel::restartQuiz,
                        onAskAiExplain = viewModel::askAiToExplainCurrent,
                        onGenerateAiQuestion = viewModel::generateAiPracticeQuestion,
                        onSelectStory = viewModel::selectStory,
                        onChooseStoryOption = viewModel::chooseStoryOption,
                        onRestartStory = viewModel::restartCurrentStory,
                        onSelectRoleplayScenario = viewModel::selectRoleplayScenario,
                        onRoleplayInputChange = viewModel::updateRoleplayInput,
                        onSendRoleplayReply = viewModel::sendRoleplayReply,
                        onResetRoleplay = viewModel::resetRoleplayScenario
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
