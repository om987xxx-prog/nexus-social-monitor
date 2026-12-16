package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ParentalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Parental Controls.")

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createUserProfileOnce(
        role: UserRole,
        displayName: String,
        estimatedAge: Int
    ): Result<UserProfile> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val cleanedName = displayName.trim().take(60).ifBlank {
                if (role == UserRole.PARENT) "Parent" else "Child"
            }
            val boundedAge = estimatedAge.coerceIn(1, 120).toLong()
            val docRef = db.collection("users").document(activeUid)

            val payload = mapOf(
                "userId" to activeUid,
                "role" to role.name,
                "displayName" to cleanedName,
                "estimatedAge" to boundedAge,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val saved = docRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(
                    id = activeUid,
                    userId = activeUid,
                    role = role.name,
                    displayName = cleanedName,
                    estimatedAge = boundedAge
                )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun generateAndCreateChildProfile(childName: String): Result<ChildProfile> {
        val cleanedName = childName.trim().take(60)
        if (cleanedName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter the child's name first."))
        }
        val uid = auth.currentUser?.uid
        var docPath = "child_profiles"
        return try {
            val activeUid = requireUserId()

            // Try up to 4 random codes in the rare chance of collision
            var chosenCode = ""
            var chosenInitials = ""
            repeat(4) {
                val (candidate, initials) = ChildIdGenerator.generateUniqueChildCode(cleanedName)
                val existingDoc = try {
                    db.collection("child_profiles").document(candidate).get().await()
                } catch (_: Exception) {
                    null
                }
                if (existingDoc == null || !existingDoc.exists()) {
                    chosenCode = candidate
                    chosenInitials = initials
                    return@repeat
                }
            }
            if (chosenCode.isEmpty()) {
                val (fallbackCode, fallbackInitials) = ChildIdGenerator.generateUniqueChildCode(cleanedName)
                chosenCode = fallbackCode
                chosenInitials = fallbackInitials
            }

            docPath = "child_profiles/$chosenCode"
            val childDocRef = db.collection("child_profiles").document(chosenCode)
            val userDocRef = db.collection("users").document(activeUid)

            val childPayload = mapOf(
                "childCode" to chosenCode,
                "childUid" to activeUid,
                "childName" to cleanedName,
                "initials" to chosenInitials,
                "parentUids" to emptyList<String>(),
                "usageAccessEnabled" to false,
                "contentMonitorEnabled" to false,
                "totalScreenMinutesToday" to 0L,
                "socialMediaMinutesToday" to 0L,
                "videoMinutesToday" to 0L,
                "searchBrowserMinutesToday" to 0L,
                "topAppsSummary" to emptyList<String>(),
                "recentWatchedItems" to emptyList<String>(),
                "recentSearchQueries" to emptyList<String>(),
                "behaviorSummary" to "Profile ready. Turn on Usage Access & Content Monitor to start sending activity reports to Parental Controls.",
                "behaviorRiskLevel" to BehaviorRiskLevel.LOW.name,
                "behaviorSignals" to emptyList<String>(),
                "parentTips" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(childDocRef, childPayload)
                batch.update(
                    userDocRef,
                    mapOf(
                        "displayName" to cleanedName,
                        "childCode" to chosenCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            val created = childDocRef.get().await()
                .toObject(ChildProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: ChildProfile(
                    id = chosenCode,
                    childCode = chosenCode,
                    childUid = activeUid,
                    childName = cleanedName,
                    initials = chosenInitials
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeChildProfile(childCode: String): Flow<ChildProfile?> = flow {
        val normalized = ChildIdGenerator.normalizeCode(childCode)
        if (!ChildIdGenerator.isValidCode(normalized)) {
            emit(null)
            return@flow
        }
        val uid = requireUserId()
        val path = "child_profiles/$normalized"
        emitAll(
            db.collection("child_profiles").document(normalized)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(ChildProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLinkedChildren(parentUid: String): Flow<List<LinkedChildRef>> = flow {
        if (parentUid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$parentUid/linked_children"
        emitAll(
            db.collection("users").document(parentUid).collection("linked_children")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LinkedChildRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.childName.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == parentUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeChildDailyReports(childCode: String, isParentView: Boolean): Flow<List<DailyUsageReport>> = flow {
        val normalized = ChildIdGenerator.normalizeCode(childCode)
        if (!ChildIdGenerator.isValidCode(normalized)) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        val path = "child_profiles/$normalized/reports"
        val baseCollection = db.collection("child_profiles").document(normalized).collection("reports")
        val query = if (isParentView) {
            baseCollection.whereArrayContains("parentUids", uid)
        } else {
            baseCollection.whereEqualTo("childUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyUsageReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.reportDate }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun linkChildByCode(rawCode: String): Result<ChildProfile> {
        val code = ChildIdGenerator.normalizeCode(rawCode)
        if (!ChildIdGenerator.isValidCode(code)) {
            return Result.failure(IllegalArgumentException("Enter a valid Child ID like AB-123456."))
        }
        var path = "child_profiles/$code"
        return try {
            val parentUid = requireUserId()
            val childDocRef = db.collection("child_profiles").document(code)
            val snapshot = childDocRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalArgumentException("No child profile found for ID $code. Check the ID on the child's device."))
            }
            val child = snapshot.toObject(ChildProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Could not read child profile."))

            val linkDocRef = db.collection("users").document(parentUid)
                .collection("linked_children").document(code)

            val updatedParents = if (parentUid in child.parentUids) {
                child.parentUids
            } else {
                (child.parentUids + parentUid).take(20)
            }

            path = "users/$parentUid/linked_children/$code"
            db.runBatch { batch ->
                if (parentUid !in child.parentUids) {
                    batch.update(
                        childDocRef,
                        mapOf(
                            "parentUids" to updatedParents,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.set(
                    linkDocRef,
                    mapOf(
                        "parentUid" to parentUid,
                        "childCode" to code,
                        "childName" to child.childName.take(60),
                        "linkedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(child.copy(parentUids = updatedParents))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlinkChild(childCode: String): Result<Unit> {
        val code = ChildIdGenerator.normalizeCode(childCode)
        if (!ChildIdGenerator.isValidCode(code)) {
            return Result.failure(IllegalArgumentException("Invalid child ID."))
        }
        var path = "users/linked_children/$code"
        return try {
            val parentUid = requireUserId()
            val childDocRef = db.collection("child_profiles").document(code)
            val linkDocRef = db.collection("users").document(parentUid)
                .collection("linked_children").document(code)
            path = linkDocRef.path

            val snapshot = childDocRef.get().await()
            val existing = snapshot.toObject(ChildProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            db.runBatch { batch ->
                batch.delete(linkDocRef)
                if (existing != null && parentUid in existing.parentUids) {
                    batch.update(
                        childDocRef,
                        mapOf(
                            "parentUids" to existing.parentUids.filterNot { it == parentUid },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncChildMonitoringReport(
        childProfile: ChildProfile,
        usageAccessEnabled: Boolean,
        contentMonitorEnabled: Boolean,
        apps: List<MonitoredAppUsage>,
        watchedEvents: List<CapturedContentEvent>,
        searchEvents: List<CapturedContentEvent>,
        insight: BehavioralReportInsight?
    ): Result<Unit> {
        val code = childProfile.childCode
        var path = "child_profiles/$code"
        return try {
            val childUid = requireUserId()
            check(childUid == childProfile.childUid) { "Cannot sync another child's monitoring report." }

            val totalMinutes = apps.sumOf { it.minutesUsed }.coerceIn(0L, 10080L)
            val socialMinutes = apps.filter { it.category == MonitoredAppCategory.SOCIAL_MEDIA }.sumOf { it.minutesUsed }.coerceIn(0L, 10080L)
            val videoMinutes = apps.filter { it.category == MonitoredAppCategory.VIDEO_STREAMING }.sumOf { it.minutesUsed }.coerceIn(0L, 10080L)
            val searchMinutes = apps.filter { it.category == MonitoredAppCategory.SEARCH_BROWSER }.sumOf { it.minutesUsed }.coerceIn(0L, 10080L)

            val topAppLines = apps.take(25).map { ReportCodec.encodeAppUsage(it) }
            val watchedLines = watchedEvents.take(30).map { ReportCodec.encodeContentEvent(it) }
            val searchLines = searchEvents.take(30).map { ReportCodec.encodeContentEvent(it) }

            val summaryText = (insight?.summary ?: childProfile.behaviorSummary).take(1000)
            val riskName = (insight?.riskLevel?.name ?: childProfile.behaviorRiskLevel)
                .takeIf { it in listOf("LOW", "MODERATE", "ELEVATED") } ?: "LOW"
            val signals = (insight?.signals ?: childProfile.behaviorSignals).take(10).map { it.take(240) }
            val tips = (insight?.parentTips ?: childProfile.parentTips).take(10).map { it.take(240) }

            val childDocRef = db.collection("child_profiles").document(code)
            val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val reportDocRef = childDocRef.collection("reports").document(dateKey)
            val existingReport = reportDocRef.get().await()

            val clampedTotal = totalMinutes.coerceIn(0L, 1440L)
            val clampedSocial = socialMinutes.coerceIn(0L, 1440L)
            val clampedVideo = videoMinutes.coerceIn(0L, 1440L)
            val clampedSearch = searchMinutes.coerceIn(0L, 1440L)

            path = childDocRef.path
            db.runBatch { batch ->
                batch.update(
                    childDocRef,
                    mapOf(
                        "usageAccessEnabled" to usageAccessEnabled,
                        "contentMonitorEnabled" to contentMonitorEnabled,
                        "totalScreenMinutesToday" to totalMinutes,
                        "socialMediaMinutesToday" to socialMinutes,
                        "videoMinutesToday" to videoMinutes,
                        "searchBrowserMinutesToday" to searchMinutes,
                        "topAppsSummary" to topAppLines,
                        "recentWatchedItems" to watchedLines,
                        "recentSearchQueries" to searchLines,
                        "behaviorSummary" to summaryText,
                        "behaviorRiskLevel" to riskName,
                        "behaviorSignals" to signals,
                        "parentTips" to tips,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (existingReport.exists()) {
                    batch.update(
                        reportDocRef,
                        mapOf(
                            "parentUids" to childProfile.parentUids.take(20),
                            "totalScreenMinutes" to clampedTotal,
                            "socialMediaMinutes" to clampedSocial,
                            "videoMinutes" to clampedVideo,
                            "searchBrowserMinutes" to clampedSearch,
                            "topAppsSummary" to topAppLines,
                            "watchedItems" to watchedLines,
                            "searchQueries" to searchLines,
                            "behaviorSummary" to summaryText,
                            "behaviorRiskLevel" to riskName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        reportDocRef,
                        mapOf(
                            "childCode" to code,
                            "childUid" to childUid,
                            "parentUids" to childProfile.parentUids.take(20),
                            "reportDate" to dateKey,
                            "totalScreenMinutes" to clampedTotal,
                            "socialMediaMinutes" to clampedSocial,
                            "videoMinutes" to clampedVideo,
                            "searchBrowserMinutes" to clampedSearch,
                            "topAppsSummary" to topAppLines,
                            "watchedItems" to watchedLines,
                            "searchQueries" to searchLines,
                            "behaviorSummary" to summaryText,
                            "behaviorRiskLevel" to riskName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChildBehaviorInsights(
        childCode: String,
        insight: BehavioralReportInsight
    ): Result<Unit> {
        val code = ChildIdGenerator.normalizeCode(childCode)
        val path = "child_profiles/$code"
        return try {
            requireUserId()
            db.collection("child_profiles").document(code)
                .update(
                    mapOf(
                        "behaviorSummary" to insight.summary.take(1000),
                        "behaviorRiskLevel" to insight.riskLevel.name,
                        "behaviorSignals" to insight.signals.take(10).map { it.take(240) },
                        "parentTips" to insight.parentTips.take(10).map { it.take(240) },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
