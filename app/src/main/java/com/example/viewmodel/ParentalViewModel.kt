package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FaceScanResult
import com.example.ai.NexusVisionAndReportAi
import com.example.data.BehavioralReportInsight
import com.example.data.CapturedContentEvent
import com.example.data.ChildIdGenerator
import com.example.data.ChildProfile
import com.example.data.DailyUsageReport
import com.example.data.LinkedChildRef
import com.example.data.MonitoredAppUsage
import com.example.data.NetworkMonitor
import com.example.data.ParentalRepository
import com.example.data.ReportCodec
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.monitor.MonitorEventStore
import com.example.monitor.UsageStatsCollector
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ParentalVM"

sealed interface AccountBootstrapState {
    data object Loading : AccountBootstrapState
    data object NeedsFaceScan : AccountBootstrapState
    data class NeedsChildName(val userProfile: UserProfile) : AccountBootstrapState
    data class ActiveChild(val userProfile: UserProfile, val childProfile: ChildProfile?) : AccountBootstrapState
    data class ActiveParent(val userProfile: UserProfile) : AccountBootstrapState
    data class Error(val message: String) : AccountBootstrapState
}

data class ParentalUiState(
    val bootstrapState: AccountBootstrapState = AccountBootstrapState.Loading,
    val isOnline: Boolean = true,

    // Face scan state (initial onboarding or parent reveal gate)
    val faceScanBusy: Boolean = false,
    val faceScanError: String? = null,
    val lastFaceScanResult: FaceScanResult? = null,

    // Child name setup & masked ID reveal gate
    val childNameInput: String = "",
    val childSetupBusy: Boolean = false,
    val childSetupError: String? = null,
    val showChildMonitorSheet: Boolean = false,
    val showRevealIdScanner: Boolean = false,
    val revealedChildId: String? = null,
    val revealScanBusy: Boolean = false,
    val revealScanError: String? = null,

    // Local device monitoring state (Child device)
    val usageAccessEnabled: Boolean = false,
    val contentMonitorEnabled: Boolean = false,
    val localApps: List<MonitoredAppUsage> = emptyList(),
    val localWatchedEvents: List<CapturedContentEvent> = emptyList(),
    val localSearchEvents: List<CapturedContentEvent> = emptyList(),
    val syncBusy: Boolean = false,
    val syncStatusMessage: String? = null,

    // Parent controls state (Parent device)
    val linkCodeInput: String = "",
    val linkingBusy: Boolean = false,
    val linkError: String? = null,
    val linkSuccessMessage: String? = null,
    val linkedChildren: List<LinkedChildRef> = emptyList(),
    val selectedChildCode: String? = null,
    val selectedChildProfile: ChildProfile? = null,
    val selectedChildReports: List<DailyUsageReport> = emptyList(),
    val reportRefreshBusy: Boolean = false,
    val reportRefreshError: String? = null,
    val parentShowHelperTools: Boolean = false
)

class ParentalViewModel(
    app: Application,
    private val repository: ParentalRepository,
    private val currentUserId: String
) : ViewModel() {

    private val visionAi = NexusVisionAndReportAi()
    private val usageCollector = UsageStatsCollector(app.applicationContext)
    private val eventStore = MonitorEventStore(app.applicationContext)
    private val networkMonitor = NetworkMonitor(app.applicationContext)

    private val _uiState = MutableStateFlow(
        ParentalUiState(isOnline = networkMonitor.isOnline())
    )
    val uiState: StateFlow<ParentalUiState> = _uiState.asStateFlow()

    private var childProfileJob: Job? = null
    private var linkedChildrenJob: Job? = null
    private var selectedChildJob: Job? = null
    private var selectedReportsJob: Job? = null

    init {
        viewModelScope.launch {
            networkMonitor.onlineStatusFlow.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
        observeSignedInUser()
    }

    private fun observeSignedInUser() {
        viewModelScope.launch {
            repository.observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w(TAG, "Failed observing user profile", root)
                    _uiState.update {
                        it.copy(
                            bootstrapState = AccountBootstrapState.Error(
                                root.localizedMessage ?: "Couldn't load your NEXUS profile."
                            )
                        )
                    }
                }
                .collect { profile ->
                    if (profile == null) {
                        cancelRoleListeners()
                        _uiState.update {
                            it.copy(bootstrapState = AccountBootstrapState.NeedsFaceScan)
                        }
                        viewModelScope.launch { visionAi.warmUpSession() }
                    } else {
                        val role = UserRole.fromWire(profile.role)
                        when (role) {
                            UserRole.CHILD -> {
                                val code = profile.childCode
                                if (code.isNullOrBlank()) {
                                    cancelRoleListeners()
                                    _uiState.update {
                                        it.copy(bootstrapState = AccountBootstrapState.NeedsChildName(profile))
                                    }
                                } else {
                                    ensureChildProfileListener(profile, code)
                                }
                            }
                            UserRole.PARENT -> {
                                ensureParentLinkedChildrenListener(profile)
                            }
                            null -> {
                                _uiState.update {
                                    it.copy(bootstrapState = AccountBootstrapState.NeedsFaceScan)
                                }
                                viewModelScope.launch { visionAi.warmUpSession() }
                            }
                        }
                    }
                }
        }
    }

    private fun cancelRoleListeners() {
        childProfileJob?.cancel()
        childProfileJob = null
        linkedChildrenJob?.cancel()
        linkedChildrenJob = null
        selectedChildJob?.cancel()
        selectedChildJob = null
        selectedReportsJob?.cancel()
        selectedReportsJob = null
    }

    private fun ensureChildProfileListener(userProfile: UserProfile, childCode: String) {
        if (childProfileJob?.isActive == true) {
            val current = _uiState.value.bootstrapState
            if (current is AccountBootstrapState.ActiveChild) {
                _uiState.update { it.copy(bootstrapState = current.copy(userProfile = userProfile)) }
            }
            return
        }
        childProfileJob = viewModelScope.launch {
            refreshLocalMonitoringSnapshot()
            repository.observeChildProfile(childCode)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w(TAG, "Failed observing child profile", root)
                }
                .collect { childProfile ->
                    _uiState.update {
                        it.copy(
                            bootstrapState = AccountBootstrapState.ActiveChild(
                                userProfile = userProfile,
                                childProfile = childProfile
                            )
                        )
                    }
                }
        }
    }

    private fun ensureParentLinkedChildrenListener(userProfile: UserProfile) {
        _uiState.update { it.copy(bootstrapState = AccountBootstrapState.ActiveParent(userProfile)) }
        if (linkedChildrenJob?.isActive == true) return
        linkedChildrenJob = viewModelScope.launch {
            repository.observeLinkedChildren(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w(TAG, "Failed observing linked children", root)
                    _uiState.update {
                        it.copy(linkError = root.localizedMessage ?: "Couldn't load linked children.")
                    }
                }
                .collect { list ->
                    val currentSelection = _uiState.value.selectedChildCode
                    val nextSelected = when {
                        currentSelection != null && list.any { it.childCode == currentSelection } -> currentSelection
                        list.isNotEmpty() -> list.first().childCode
                        else -> null
                    }
                    _uiState.update {
                        it.copy(linkedChildren = list, selectedChildCode = nextSelected)
                    }
                    if (nextSelected != null) {
                        observeSelectedChild(nextSelected)
                    } else {
                        selectedChildJob?.cancel()
                        selectedReportsJob?.cancel()
                        _uiState.update {
                            it.copy(selectedChildProfile = null, selectedChildReports = emptyList())
                        }
                    }
                }
        }
    }

    fun selectLinkedChild(childCode: String) {
        if (_uiState.value.selectedChildCode == childCode) return
        _uiState.update {
            it.copy(
                selectedChildCode = childCode,
                reportRefreshError = null
            )
        }
        observeSelectedChild(childCode)
    }

    private fun observeSelectedChild(childCode: String) {
        selectedChildJob?.cancel()
        selectedReportsJob?.cancel()

        selectedChildJob = viewModelScope.launch {
            repository.observeChildProfile(childCode)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w(TAG, "Error observing selected child $childCode", root)
                    _uiState.update {
                        it.copy(reportRefreshError = root.localizedMessage ?: "Couldn't load child report.")
                    }
                }
                .collect { profile ->
                    _uiState.update { it.copy(selectedChildProfile = profile) }
                }
        }

        selectedReportsJob = viewModelScope.launch {
            repository.observeChildDailyReports(childCode, isParentView = true)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing daily reports for $childCode", error)
                }
                .collect { reports ->
                    _uiState.update { it.copy(selectedChildReports = reports) }
                }
        }
    }

    // --- Initial Face Scan Onboarding (Runs only once per account) ---

    fun submitInitialFaceScan(bitmap: Bitmap, suggestedGoogleName: String) {
        if (_uiState.value.faceScanBusy) return
        if (!networkMonitor.isOnline()) {
            _uiState.update {
                it.copy(faceScanError = "Connect to the internet so NEXUS can complete your one-time face verification.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(faceScanBusy = true, faceScanError = null) }
            visionAi.analyzeFaceForAge(bitmap)
                .onSuccess { scan ->
                    if (!scan.faceDetected) {
                        _uiState.update {
                            it.copy(
                                faceScanBusy = false,
                                faceScanError = scan.summary,
                                lastFaceScanResult = scan
                            )
                        }
                        return@onSuccess
                    }

                    val fallbackName = suggestedGoogleName.trim().ifBlank {
                        if (scan.detectedRole == UserRole.PARENT) "Parent" else "Child"
                    }
                    repository.createUserProfileOnce(
                        role = scan.detectedRole,
                        displayName = fallbackName,
                        estimatedAge = scan.estimatedAge
                    ).onSuccess {
                        _uiState.update {
                            it.copy(
                                faceScanBusy = false,
                                faceScanError = null,
                                lastFaceScanResult = scan
                            )
                        }
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(
                                faceScanBusy = false,
                                faceScanError = err.localizedMessage ?: "Could not save your verified role."
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            faceScanBusy = false,
                            faceScanError = err.message ?: "Face scan failed. Please try again."
                        )
                    }
                }
        }
    }

    fun clearFaceScanError() {
        _uiState.update { it.copy(faceScanError = null) }
    }

    // --- Child Name Setup & Unique ID Generation ---

    fun updateChildNameInput(value: String) {
        _uiState.update {
            it.copy(
                childNameInput = value.take(60),
                childSetupError = null
            )
        }
    }

    fun submitChildNameForId() {
        val name = _uiState.value.childNameInput.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(childSetupError = "Please enter your name so NEXUS can generate your ID.") }
            return
        }
        if (_uiState.value.childSetupBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(childSetupBusy = true, childSetupError = null) }
            repository.generateAndCreateChildProfile(name)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            childSetupBusy = false,
                            childSetupError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            childSetupBusy = false,
                            childSetupError = err.localizedMessage ?: "Couldn't create your profile right now."
                        )
                    }
                }
        }
    }

    // --- Child Monitoring & Parent Face-Scan Reveal Gate ---

    fun openChildMonitorSheet() {
        refreshLocalMonitoringSnapshot()
        _uiState.update {
            it.copy(
                showChildMonitorSheet = true,
                revealedChildId = null,
                revealScanError = null
            )
        }
    }

    fun dismissChildMonitorSheet() {
        _uiState.update {
            it.copy(
                showChildMonitorSheet = false,
                showRevealIdScanner = false,
                revealedChildId = null,
                revealScanError = null
            )
        }
    }

    fun openRevealIdScanner() {
        _uiState.update {
            it.copy(
                showRevealIdScanner = true,
                revealScanError = null
            )
        }
        viewModelScope.launch {
            visionAi.warmUpSession()
        }
    }

    fun dismissRevealIdScanner() {
        _uiState.update {
            it.copy(showRevealIdScanner = false, revealScanError = null)
        }
    }

    fun hideRevealedChildId() {
        _uiState.update { it.copy(revealedChildId = null) }
    }

    fun verifyParentFaceToRevealChildId(bitmap: Bitmap) {
        val active = _uiState.value.bootstrapState as? AccountBootstrapState.ActiveChild ?: return
        val code = active.childProfile?.childCode ?: active.userProfile.childCode ?: return
        if (_uiState.value.revealScanBusy) return

        viewModelScope.launch {
            _uiState.update { it.copy(revealScanBusy = true, revealScanError = null) }
            visionAi.analyzeFaceForAge(bitmap)
                .onSuccess { scan ->
                    if (!scan.faceDetected) {
                        _uiState.update {
                            it.copy(
                                revealScanBusy = false,
                                revealScanError = "No clear face detected. Have a parent look directly at the camera."
                            )
                        }
                    } else if (scan.detectedRole != UserRole.PARENT) {
                        _uiState.update {
                            it.copy(
                                revealScanBusy = false,
                                revealScanError = "Parent verification required (scanned apparent age ~${scan.estimatedAge}, under 16). Child ID remains hidden."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                revealScanBusy = false,
                                showRevealIdScanner = false,
                                revealedChildId = code,
                                revealScanError = null
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            revealScanBusy = false,
                            revealScanError = err.message ?: "Face verification failed. Please retry."
                        )
                    }
                }
        }
    }

    fun refreshLocalMonitoringSnapshot(syncIfChildActive: Boolean = false) {
        viewModelScope.launch {
            val snapshot = usageCollector.collectTodayUsageSnapshot()
            val watched = eventStore.getRecentWatchedEvents()
            val searches = eventStore.getRecentSearchEvents()
            _uiState.update {
                it.copy(
                    usageAccessEnabled = snapshot.usageAccessEnabled,
                    contentMonitorEnabled = snapshot.contentMonitorEnabled,
                    localApps = snapshot.apps,
                    localWatchedEvents = watched,
                    localSearchEvents = searches
                )
            }
            if (syncIfChildActive) {
                syncChildActivityToCloud(withAiInsight = false)
            }
        }
    }

    fun syncChildActivityToCloud(withAiInsight: Boolean = true) {
        val active = _uiState.value.bootstrapState as? AccountBootstrapState.ActiveChild ?: return
        val childProfile = active.childProfile ?: return
        if (_uiState.value.syncBusy) return

        viewModelScope.launch {
            _uiState.update { it.copy(syncBusy = true, syncStatusMessage = null) }
            val snapshot = usageCollector.collectTodayUsageSnapshot()
            val watched = eventStore.getRecentWatchedEvents()
            val searches = eventStore.getRecentSearchEvents()

            _uiState.update {
                it.copy(
                    usageAccessEnabled = snapshot.usageAccessEnabled,
                    contentMonitorEnabled = snapshot.contentMonitorEnabled,
                    localApps = snapshot.apps,
                    localWatchedEvents = watched,
                    localSearchEvents = searches
                )
            }

            val insight: BehavioralReportInsight? = if (withAiInsight && networkMonitor.isOnline()) {
                visionAi.analyzeChildBehavior(
                    childName = childProfile.childName,
                    apps = snapshot.apps,
                    watchedItems = watched,
                    searchQueries = searches
                ).getOrNull()
            } else {
                null
            }

            repository.syncChildMonitoringReport(
                childProfile = childProfile,
                usageAccessEnabled = snapshot.usageAccessEnabled,
                contentMonitorEnabled = snapshot.contentMonitorEnabled,
                apps = snapshot.apps,
                watchedEvents = watched,
                searchEvents = searches,
                insight = insight
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        syncBusy = false,
                        syncStatusMessage = "Report synced to Parental Controls (${snapshot.apps.size} apps tracked)."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        syncBusy = false,
                        syncStatusMessage = err.localizedMessage ?: "Couldn't sync report right now."
                    )
                }
            }
        }
    }

    fun usageAccessSettingsIntent() = usageCollector.usageAccessSettingsIntent()
    fun accessibilitySettingsIntent() = usageCollector.accessibilitySettingsIntent()

    // --- Parent Dashboard Actions ---

    fun updateLinkCodeInput(raw: String) {
        _uiState.update {
            it.copy(
                linkCodeInput = raw.uppercase().take(12),
                linkError = null,
                linkSuccessMessage = null
            )
        }
    }

    fun linkChildByEnteredId() {
        val normalized = ChildIdGenerator.normalizeCode(_uiState.value.linkCodeInput)
        if (!ChildIdGenerator.isValidCode(normalized)) {
            _uiState.update {
                it.copy(linkError = "Enter a valid Child ID (initials + 6 numbers, e.g., AS-482917).")
            }
            return
        }
        if (_uiState.value.linkingBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(linkingBusy = true, linkError = null, linkSuccessMessage = null) }
            repository.linkChildByCode(normalized)
                .onSuccess { linked ->
                    _uiState.update {
                        it.copy(
                            linkingBusy = false,
                            linkCodeInput = "",
                            selectedChildCode = linked.childCode,
                            linkSuccessMessage = "Linked ${linked.childName} (${linked.childCode})."
                        )
                    }
                    observeSelectedChild(linked.childCode)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            linkingBusy = false,
                            linkError = err.message ?: "Could not link child ID."
                        )
                    }
                }
        }
    }

    fun unlinkSelectedChild(childCode: String) {
        viewModelScope.launch {
            repository.unlinkChild(childCode)
                .onFailure { err ->
                    _uiState.update {
                        it.copy(linkError = err.localizedMessage ?: "Failed to unlink child.")
                    }
                }
        }
    }

    fun refreshSelectedChildBehaviorInsight() {
        val child = _uiState.value.selectedChildProfile ?: return
        if (_uiState.value.reportRefreshBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(reportRefreshBusy = true, reportRefreshError = null) }
            val apps = child.topAppsSummary.mapNotNull { ReportCodec.decodeAppUsage(it) }
            val watched = child.recentWatchedItems.mapNotNull { ReportCodec.decodeContentEvent(it, "WATCHED") }
            val searches = child.recentSearchQueries.mapNotNull { ReportCodec.decodeContentEvent(it, "SEARCH") }

            visionAi.analyzeChildBehavior(
                childName = child.childName,
                apps = apps,
                watchedItems = watched,
                searchQueries = searches
            ).onSuccess { insight ->
                repository.updateChildBehaviorInsights(child.childCode, insight)
                    .onSuccess {
                        _uiState.update { it.copy(reportRefreshBusy = false) }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                reportRefreshBusy = false,
                                reportRefreshError = err.localizedMessage ?: "Couldn't save insights."
                            )
                        }
                    }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        reportRefreshBusy = false,
                        reportRefreshError = err.message ?: "AI insight analysis failed."
                    )
                }
            }
        }
    }

    fun toggleParentHelperTools(showTools: Boolean) {
        _uiState.update { it.copy(parentShowHelperTools = showTools) }
    }
}
