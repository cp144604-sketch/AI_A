package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.ReelItem
import com.example.model.ReelStatus
import com.example.model.UploadLog
import com.example.model.UserSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val REPO_TAG = "FirestoreRepository"

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && expectedUserId != uid) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    fun observeSettings(userId: String): Flow<UserSettings?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultSettings(userId: String): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "channelHandle" to "@mr_parmar_2007-ch",
                    "watermarkHandle" to "@mr_parmar_2007_",
                    "youtubeConnected" to false,
                    "dailyReelCount" to 2,
                    "defaultDurationSec" to 30,
                    "notificationsEnabled" to true,
                    "notificationHour" to 9,
                    "notificationMinute" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        userId: String,
        channelHandle: String,
        watermarkHandle: String,
        dailyReelCount: Int,
        defaultDurationSec: Int,
        notificationsEnabled: Boolean,
        notificationHour: Int,
        notificationMinute: Int
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeDuration = if (defaultDurationSec in listOf(15, 30, 60)) defaultDurationSec else 30
            docRef.update(
                mapOf(
                    "channelHandle" to channelHandle.ifBlank { "@mr_parmar_2007-ch" }.take(80),
                    "watermarkHandle" to watermarkHandle.ifBlank { "@mr_parmar_2007_" }.take(80),
                    "dailyReelCount" to dailyReelCount.coerceIn(1, 3),
                    "defaultDurationSec" to safeDuration,
                    "notificationsEnabled" to notificationsEnabled,
                    "notificationHour" to notificationHour.coerceIn(0, 23),
                    "notificationMinute" to notificationMinute.coerceIn(0, 59),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateYouTubeConnection(
        userId: String,
        connected: Boolean,
        channelId: String?,
        channelTitle: String?,
        channelHandle: String?
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "youtubeConnected" to connected,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!channelId.isNullOrBlank()) updates["youtubeChannelId"] = channelId.take(128)
            if (!channelTitle.isNullOrBlank()) updates["youtubeChannelTitle"] = channelTitle.take(120)
            if (!channelHandle.isNullOrBlank()) updates["channelHandle"] = channelHandle.take(80)
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAiOptimizationSummary(userId: String, summary: String): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "aiOptimizationSummary" to summary.take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeReels(userId: String): Flow<List<ReelItem>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("users").document(uid).collection("reels")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ReelItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun createReel(userId: String, reel: ReelItem): Result<String> {
        var docPath = "users/$userId/reels"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("reels").document()
            docPath = docRef.path
            docRef.set(reel.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReelContent(userId: String, reel: ReelItem, targetStatus: ReelStatus): Result<Unit> {
        var docPath = "users/$userId/reels/${reel.id}"
        return try {
            val uid = requireUserId(userId)
            require(reel.id.isNotBlank()) { "Reel ID is required" }
            val safeStatus = if (targetStatus == ReelStatus.DRAFT) ReelStatus.DRAFT.name else ReelStatus.PENDING_APPROVAL.name
            val docRef = db.collection("users").document(uid).collection("reels").document(reel.id)
            docPath = docRef.path
            val raw = mutableMapOf<String, Any>(
                "categoryId" to reel.categoryId.take(50),
                "shayariText" to reel.shayariText.take(1500),
                "title" to reel.title.ifBlank { "Gujarati Shayari #Shorts" }.take(150),
                "description" to reel.description.take(3000),
                "hashtags" to reel.hashtags.take(15),
                "trendingTopic" to reel.trendingTopic.take(200),
                "durationSec" to if (reel.durationSec in listOf(15, 30, 60)) reel.durationSec else 30,
                "backgroundTheme" to reel.backgroundTheme.take(50),
                "animationStyle" to reel.animationStyle.take(50),
                "musicTrackId" to reel.musicTrackId.take(80),
                "musicVolume" to reel.musicVolume.coerceIn(0.0, 1.0),
                "watermarkText" to reel.watermarkText.ifBlank { "@mr_parmar_2007_" }.take(80),
                "subscribeOutro" to reel.subscribeOutro,
                "moodId" to reel.moodId.ifBlank { reel.moodEnum().id }.take(50),
                "hookLine" to reel.hookLine.take(160),
                "titleVariations" to reel.titleVariations.take(5),
                "bestPostingTime" to reel.bestPostingTime.take(120),
                "festivalTag" to reel.festivalTag.take(80),
                "customBackgroundPath" to (reel.customBackgroundPath ?: "").take(500),
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!reel.localVideoPath.isNullOrBlank()) {
                raw["localVideoPath"] = reel.localVideoPath.take(500)
            }
            docRef.update(raw).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun attachRenderedVideo(userId: String, reelId: String, localVideoPath: String, reelTitle: String): Result<Unit> {
        var docPath = "users/$userId/reels/$reelId"
        return try {
            val uid = requireUserId(userId)
            require(reelId.isNotBlank()) { "Reel ID is required" }
            val docRef = db.collection("users").document(uid).collection("reels").document(reelId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "localVideoPath" to localVideoPath.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addUploadLogInternal(uid, reelId, reelTitle, "RENDER_SUCCESS", null, "Rendered 9:16 vertical MP4 video.")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun attachCustomBackground(userId: String, reelId: String, backgroundPath: String): Result<Unit> {
        var docPath = "users/$userId/reels/$reelId"
        return try {
            val uid = requireUserId(userId)
            require(reelId.isNotBlank()) { "Reel ID is required" }
            val docRef = db.collection("users").document(uid).collection("reels").document(reelId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "customBackgroundPath" to backgroundPath.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setApprovalStatus(userId: String, reel: ReelItem, newStatus: ReelStatus): Result<Unit> {
        var docPath = "users/$userId/reels/${reel.id}"
        return try {
            val uid = requireUserId(userId)
            require(reel.id.isNotBlank()) { "Reel ID is required" }
            require(newStatus in listOf(ReelStatus.PENDING_APPROVAL, ReelStatus.APPROVED, ReelStatus.REJECTED)) {
                "Invalid approval transition: $newStatus"
            }
            val docRef = db.collection("users").document(uid).collection("reels").document(reel.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (newStatus == ReelStatus.APPROVED || newStatus == ReelStatus.REJECTED) {
                addUploadLogInternal(
                    uid,
                    reel.id,
                    reel.title,
                    newStatus.name,
                    null,
                    if (newStatus == ReelStatus.APPROVED) "User approved Reel for YouTube upload."
                    else "User rejected Reel."
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markReelPublishedOrScheduled(
        userId: String,
        reel: ReelItem,
        youtubeVideoId: String,
        scheduledPublishAt: String?
    ): Result<Unit> {
        var docPath = "users/$userId/reels/${reel.id}"
        return try {
            val uid = requireUserId(userId)
            require(reel.statusEnum() == ReelStatus.APPROVED) {
                "Mandatory approval check failed: Reel must be APPROVED before publishing."
            }
            require(reel.youtubeVideoId.isNullOrBlank()) {
                "Duplicate upload blocked: Reel already has YouTube Video ID ${reel.youtubeVideoId}."
            }
            val docRef = db.collection("users").document(uid).collection("reels").document(reel.id)
            docPath = docRef.path
            val isScheduled = !scheduledPublishAt.isNullOrBlank()
            val targetStatus = if (isScheduled) ReelStatus.SCHEDULED.name else ReelStatus.PUBLISHED.name
            val updates = mutableMapOf<String, Any>(
                "status" to targetStatus,
                "youtubeVideoId" to youtubeVideoId.take(64),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!scheduledPublishAt.isNullOrBlank()) {
                updates["scheduledPublishAt"] = scheduledPublishAt.take(64)
            }
            docRef.update(updates).await()
            addUploadLogInternal(
                uid,
                reel.id,
                reel.title,
                if (isScheduled) "UPLOAD_SCHEDULED" else "UPLOAD_SUCCESS",
                youtubeVideoId,
                if (isScheduled) "Scheduled YouTube Short for $scheduledPublishAt"
                else "Uploaded YouTube Short successfully (ID: $youtubeVideoId)"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logUploadFailure(userId: String, reel: ReelItem, errorMessage: String): Result<Unit> {
        return try {
            val uid = requireUserId(userId)
            addUploadLogInternal(uid, reel.id, reel.title, "UPLOAD_FAILED", null, errorMessage.take(500))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(REPO_TAG, "Failed to record upload failure log", e)
            Result.failure(e)
        }
    }

    suspend fun updateReelAnalytics(
        userId: String,
        reelId: String,
        viewsCount: Long,
        likesCount: Long,
        commentsCount: Long,
        watchTimeMinutes: Double,
        avgRetentionPercent: Double,
        newStatus: ReelStatus? = null
    ): Result<Unit> {
        var docPath = "users/$userId/reels/$reelId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("reels").document(reelId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "viewsCount" to viewsCount.coerceAtLeast(0L),
                "likesCount" to likesCount.coerceAtLeast(0L),
                "commentsCount" to commentsCount.coerceAtLeast(0L),
                "watchTimeMinutes" to watchTimeMinutes.coerceAtLeast(0.0),
                "avgRetentionPercent" to avgRetentionPercent.coerceIn(0.0, 100.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newStatus != null) {
                updates["status"] = newStatus.name
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReel(userId: String, reelId: String): Result<Unit> {
        var docPath = "users/$userId/reels/$reelId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("reels").document(reelId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeUploadLogs(userId: String): Flow<List<UploadLog>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("users").document(uid).collection("uploadLogs")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UploadLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    private suspend fun addUploadLogInternal(
        uid: String,
        reelId: String,
        reelTitle: String,
        action: String,
        youtubeVideoId: String?,
        message: String
    ) {
        val logRef = db.collection("users").document(uid).collection("uploadLogs").document()
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "reelId" to reelId.take(128),
            "reelTitle" to reelTitle.ifBlank { "Untitled Reel" }.take(150),
            "action" to action,
            "message" to message.take(500),
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (!youtubeVideoId.isNullOrBlank()) {
            payload["youtubeVideoId"] = youtubeVideoId.take(64)
        }
        logRef.set(payload).await()
    }
}
