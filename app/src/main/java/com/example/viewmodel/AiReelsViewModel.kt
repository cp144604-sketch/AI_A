package com.example.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirestoreRepository
import com.example.data.GeminiShayariRepository
import com.example.media.MusicPreviewPlayer
import com.example.media.ReelVideoRenderer
import com.example.model.FestivalTemplate
import com.example.model.MusicTrack
import com.example.model.ReelItem
import com.example.model.ReelStatus
import com.example.model.ShayariCategory
import com.example.model.ShayariMood
import com.example.model.TrendingTopic
import com.example.model.UiState
import com.example.model.UploadLog
import com.example.model.UserSettings
import com.example.notifications.DailyReelsWorker
import com.example.youtube.YouTubeApiClient
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val VM_TAG = "AiReelsVM"
private const val STOP_TIMEOUT_MS = 5000L

class StudioPlatformBridge(context: Context) {
    private val appContext = context.applicationContext
    val musicPlayer = MusicPreviewPlayer(appContext)

    suspend fun renderMp4(reel: ReelItem, onProgress: (Float) -> Unit): File =
        ReelVideoRenderer.renderReelToMp4(appContext, reel, onProgress)

    suspend fun saveBackgroundBitmap(bitmap: Bitmap, reelId: String): File =
        ReelVideoRenderer.saveBackgroundBitmap(appContext, bitmap, reelId)

    suspend fun copyGalleryBackground(uri: Uri, reelId: String): File =
        ReelVideoRenderer.copyUriToBackgroundFile(appContext, uri, reelId)

    suspend fun exportToGallery(file: File, title: String) =
        ReelVideoRenderer.exportVideoToGallery(appContext, file, title)

    fun shareIntent(file: File, title: String): Intent =
        ReelVideoRenderer.buildShareIntent(appContext, file, title)

    fun scheduleDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        DailyReelsWorker.scheduleDailyReminder(appContext, enabled, hour, minute)
    }

    fun sendTestNotification() {
        DailyReelsWorker.showReadyNotification(appContext)
    }
}

class AiReelsViewModel(
    private val firestoreRepository: FirestoreRepository,
    private val geminiRepository: GeminiShayariRepository,
    private val youTubeClient: YouTubeApiClient,
    private val platformBridge: StudioPlatformBridge,
    private val currentUserId: String
) : ViewModel() {

    val settingsState: StateFlow<UserSettings> = firestoreRepository.observeSettings(currentUserId)
        .map { it ?: UserSettings(userId = currentUserId) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(VM_TAG, "Settings stream error", fsErr ?: error)
            emit(UserSettings(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UserSettings(userId = currentUserId)
        )

    val reelsState: StateFlow<UiState<List<ReelItem>>> = firestoreRepository.observeReels(currentUserId)
        .map<List<ReelItem>, UiState<List<ReelItem>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val rootError = fsErr ?: error
            Log.w(VM_TAG, "Reels stream error", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load Reels"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val uploadLogsState: StateFlow<List<UploadLog>> = firestoreRepository.observeUploadLogs(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(VM_TAG, "Upload logs stream error", fsErr ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val _trendingState = MutableStateFlow<UiState<List<TrendingTopic>>>(UiState.Idle)
    val trendingState: StateFlow<UiState<List<TrendingTopic>>> = _trendingState.asStateFlow()

    private val _generationState = MutableStateFlow<UiState<List<ReelItem>>>(UiState.Idle)
    val generationState: StateFlow<UiState<List<ReelItem>>> = _generationState.asStateFlow()

    private val _aiInsightState = MutableStateFlow<UiState<GeminiShayariRepository.AnalyticsInsightResult>>(UiState.Idle)
    val aiInsightState: StateFlow<UiState<GeminiShayariRepository.AnalyticsInsightResult>> = _aiInsightState.asStateFlow()

    private val _bgImageState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val bgImageState: StateFlow<UiState<String>> = _bgImageState.asStateFlow()

    private val _renderProgress = MutableStateFlow<Pair<String, Float>?>(null)
    val renderProgress: StateFlow<Pair<String, Float>?> = _renderProgress.asStateFlow()

    private val _uploadState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val uploadState: StateFlow<UiState<String>> = _uploadState.asStateFlow()

    private val _youTubeAccessToken = MutableStateFlow<String?>(null)
    val youTubeAccessToken: StateFlow<String?> = _youTubeAccessToken.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _selectedReelId = MutableStateFlow<String?>(null)
    val selectedReelId: StateFlow<String?> = _selectedReelId.asStateFlow()

    val playingTrackId: StateFlow<String?> = platformBridge.musicPlayer.playingTrackId
    val musicVolume: StateFlow<Float> = platformBridge.musicPlayer.volume

    init {
        viewModelScope.launch {
            firestoreRepository.ensureDefaultSettings(currentUserId)
        }
    }

    fun selectReel(reelId: String?) {
        _selectedReelId.value = reelId
    }

    fun showMessage(message: String) {
        _statusMessage.value = message
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearUploadState() {
        _uploadState.value = UiState.Idle
    }

    fun toggleMusicTrack(track: MusicTrack) {
        platformBridge.musicPlayer.togglePlay(track)
    }

    fun stopMusic() {
        platformBridge.musicPlayer.stop()
    }

    fun setMusicVolume(vol: Float) {
        platformBridge.musicPlayer.setVolume(vol)
    }

    fun discoverTrendingTopics() {
        viewModelScope.launch {
            _trendingState.value = UiState.Loading
            try {
                val topics = geminiRepository.discoverTrendingTopics(settingsState.value.aiOptimizationSummary)
                _trendingState.value = UiState.Success(topics)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Discover trending topics timed out", e)
                _trendingState.value = UiState.Error("Topic discovery timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Discover trending topics failed", e)
                _trendingState.value = UiState.Error(e.localizedMessage ?: "Failed to discover trending topics.")
            }
        }
    }

    fun clearBgImageState() {
        _bgImageState.value = UiState.Idle
    }

    fun generateDailyBatch(
        category: ShayariCategory? = null,
        mood: ShayariMood? = null,
        festival: FestivalTemplate? = null,
        count: Int = settingsState.value.dailyReelCount,
        durationSec: Int = settingsState.value.defaultDurationSec,
        customTopic: String = "",
        autoGenerateBackground: Boolean = true,
        onCreated: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _generationState.value = UiState.Loading
            try {
                val settings = settingsState.value
                val effectiveCategory = category ?: festival?.category
                val effectiveMood = mood ?: festival?.mood
                val effectiveTopic = buildString {
                    if (festival != null) append(festival.promptHint)
                    if (customTopic.isNotBlank()) {
                        if (isNotEmpty()) append(". ")
                        append(customTopic)
                    }
                }
                val generated = geminiRepository.generateShayariBatch(
                    userId = currentUserId,
                    selectedCategory = effectiveCategory,
                    selectedMood = effectiveMood,
                    festivalTag = festival?.gujaratiTitle.orEmpty(),
                    extraHashtags = festival?.hashtags.orEmpty(),
                    count = count.coerceIn(1, 3),
                    durationSec = durationSec,
                    customTopic = effectiveTopic,
                    watermarkHandle = settings.watermarkHandle,
                    analyticsSummary = settings.aiOptimizationSummary
                )
                val savedPairs = mutableListOf<Pair<ReelItem, String>>()
                var firstId: String? = null
                for (item in generated) {
                    val res = firestoreRepository.createReel(currentUserId, item.reel)
                    res.onSuccess { docId ->
                        if (firstId == null) firstId = docId
                        savedPairs.add(item.reel.copy(id = docId) to item.visualScenePrompt)
                    }.onFailure { err ->
                        throw err
                    }
                }
                val savedReels = savedPairs.map { it.first }.toMutableList()
                _generationState.value = UiState.Success(savedReels.toList())
                if (firstId != null) {
                    _selectedReelId.value = firstId
                    onCreated?.invoke(firstId!!)
                }

                if (autoGenerateBackground && savedPairs.isNotEmpty()) {
                    _bgImageState.value = UiState.Loading
                    var appliedCount = 0
                    var lastBgError: String? = null
                    for (idx in savedPairs.indices) {
                        val (savedReel, scenePrompt) = savedPairs[idx]
                        try {
                            val bmp = geminiRepository.generateMoodBackgroundImage(
                                mood = savedReel.moodEnum(),
                                customDetail = savedReel.trendingTopic,
                                shayariText = savedReel.shayariText,
                                visualScenePrompt = scenePrompt
                            )
                            if (bmp != null) {
                                val bgFile = platformBridge.saveBackgroundBitmap(bmp, savedReel.id)
                                bmp.recycle()
                                firestoreRepository.attachCustomBackground(
                                    currentUserId,
                                    savedReel.id,
                                    bgFile.absolutePath
                                )
                                savedReels[idx] = savedReels[idx].copy(customBackgroundPath = bgFile.absolutePath)
                                _generationState.value = UiState.Success(savedReels.toList())
                                appliedCount++
                            }
                        } catch (e: TimeoutCancellationException) {
                            Log.w(VM_TAG, "Auto background timed out for ${savedReel.id}", e)
                            lastBgError = "AI background generation timed out."
                        } catch (e: QuotaExceededException) {
                            Log.w(VM_TAG, "Auto background quota exceeded for ${savedReel.id}", e)
                            lastBgError = "AI image quota exceeded (check Firebase Blaze plan)."
                            break
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(VM_TAG, "Auto background failed for ${savedReel.id}", e)
                            lastBgError = e.localizedMessage ?: "AI background image generation failed."
                        }
                    }

                    if (appliedCount > 0) {
                        val lastPath = savedReels.lastOrNull { !it.customBackgroundPath.isNullOrBlank() }?.customBackgroundPath.orEmpty()
                        _bgImageState.value = UiState.Success(lastPath)
                        _statusMessage.value = if (lastBgError == null) {
                            "Generated ${savedReels.size} Gujarati Shayari Reel(s) with automatic AI 9:16 backgrounds!"
                        } else {
                            "Generated ${savedReels.size} Reel(s); $appliedCount background(s) created ($lastBgError)"
                        }
                    } else {
                        val errMsg = lastBgError ?: "AI did not return a background image."
                        _bgImageState.value = UiState.Error(errMsg)
                        _statusMessage.value = "Shayari saved (${savedReels.size}); AI background failed: $errMsg"
                    }
                } else {
                    _statusMessage.value = "Generated ${savedReels.size} Gujarati Shayari Reel(s) with Hooks & Titles."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Shayari batch generation timed out", e)
                _generationState.value = UiState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Shayari batch generation failed", e)
                _generationState.value = UiState.Error(e.localizedMessage ?: "Failed to generate Shayari batch.")
            }
        }
    }

    fun generateAiMoodBackground(
        reelId: String,
        mood: ShayariMood,
        customDetail: String = "",
        shayariText: String = "",
        onApplied: (String) -> Unit
    ) {
        viewModelScope.launch {
            _bgImageState.value = UiState.Loading
            try {
                val bitmap = geminiRepository.generateMoodBackgroundImage(
                    mood = mood,
                    customDetail = customDetail,
                    shayariText = shayariText
                )
                if (bitmap == null) {
                    _bgImageState.value = UiState.Error("AI did not return an image for this mood.")
                    return@launch
                }
                val savedFile = platformBridge.saveBackgroundBitmap(bitmap, reelId)
                bitmap.recycle()
                if (reelId.isNotBlank()) {
                    firestoreRepository.attachCustomBackground(currentUserId, reelId, savedFile.absolutePath)
                }
                _bgImageState.value = UiState.Success(savedFile.absolutePath)
                onApplied(savedFile.absolutePath)
                _statusMessage.value = "AI 9:16 mood artwork applied (${mood.gujaratiLabel})."
            } catch (e: TimeoutCancellationException) {
                _bgImageState.value = UiState.Error("AI background generation timed out (60s). Please retry.")
            } catch (e: QuotaExceededException) {
                _bgImageState.value = UiState.Error("AI image quota exceeded. Check Firebase Blaze plan or retry later.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI mood background failed", e)
                _bgImageState.value = UiState.Error(e.localizedMessage ?: "AI background image generation failed.")
            }
        }
    }

    fun applyGalleryBackground(
        reelId: String,
        uri: Uri,
        onApplied: (String) -> Unit
    ) {
        viewModelScope.launch {
            _bgImageState.value = UiState.Loading
            try {
                val file = platformBridge.copyGalleryBackground(uri, reelId)
                if (reelId.isNotBlank()) {
                    firestoreRepository.attachCustomBackground(currentUserId, reelId, file.absolutePath)
                }
                _bgImageState.value = UiState.Success(file.absolutePath)
                onApplied(file.absolutePath)
                _statusMessage.value = "Gallery photo applied as 9:16 Reel background."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Gallery photo load failed", e)
                _bgImageState.value = UiState.Error(e.localizedMessage ?: "Unable to load selected photo.")
            }
        }
    }

    fun clearCustomBackground(reelId: String, onCleared: () -> Unit) {
        viewModelScope.launch {
            if (reelId.isNotBlank()) {
                firestoreRepository.attachCustomBackground(currentUserId, reelId, "")
            }
            _bgImageState.value = UiState.Idle
            onCleared()
            _statusMessage.value = "Restored built-in watercolor theme background."
        }
    }

    fun saveReelEdits(
        reel: ReelItem,
        sendToApproval: Boolean = true,
        onSaved: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            val targetStatus = if (sendToApproval) ReelStatus.PENDING_APPROVAL else ReelStatus.DRAFT
            val res = if (reel.id.isBlank()) {
                firestoreRepository.createReel(currentUserId, reel.copy(status = targetStatus.name))
                    .map { newId -> _selectedReelId.value = newId }
            } else {
                firestoreRepository.updateReelContent(currentUserId, reel, targetStatus)
            }
            res.onSuccess {
                _statusMessage.value = if (sendToApproval) "Saved & queued in Approval Center." else "Saved as draft."
                onSaved?.invoke()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save Reel changes."
            }
        }
    }

    fun renderReelMp4(reel: ReelItem, onRendered: ((File) -> Unit)? = null) {
        if (reel.id.isBlank()) {
            _statusMessage.value = "Save the Reel before rendering MP4."
            return
        }
        viewModelScope.launch {
            try {
                _renderProgress.value = reel.id to 0.02f
                val mp4File = platformBridge.renderMp4(reel) { progress ->
                    _renderProgress.value = reel.id to progress
                }
                firestoreRepository.attachRenderedVideo(
                    userId = currentUserId,
                    reelId = reel.id,
                    localVideoPath = mp4File.absolutePath,
                    reelTitle = reel.title
                )
                _renderProgress.value = null
                _statusMessage.value = "9:16 Video rendered (${mp4File.length() / 1024} KB)."
                onRendered?.invoke(mp4File)
            } catch (e: CancellationException) {
                _renderProgress.value = null
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Video render failed", e)
                _renderProgress.value = null
                _statusMessage.value = "Render error: ${e.localizedMessage ?: "Unsupported codec"}"
            }
        }
    }

    fun exportReelToGallery(reel: ReelItem) {
        val path = reel.localVideoPath
        if (path.isNullOrBlank()) {
            _statusMessage.value = "Render the 9:16 MP4 first before exporting."
            return
        }
        viewModelScope.launch {
            val res = platformBridge.exportToGallery(File(path), reel.title)
            res.onSuccess {
                _statusMessage.value = "Saved MP4 to Movies/AIReels in Gallery."
            }.onFailure { err ->
                _statusMessage.value = "Export failed: ${err.localizedMessage}"
            }
        }
    }

    fun buildShareIntent(reel: ReelItem): Intent? {
        val path = reel.localVideoPath ?: return null
        val file = File(path)
        if (!file.exists()) return null
        return platformBridge.shareIntent(file, reel.title)
    }

    fun approveReel(reel: ReelItem) {
        viewModelScope.launch {
            firestoreRepository.setApprovalStatus(currentUserId, reel, ReelStatus.APPROVED)
                .onSuccess { _statusMessage.value = "Approved! Ready for YouTube Shorts upload." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Approval update failed." }
        }
    }

    fun rejectReel(reel: ReelItem) {
        viewModelScope.launch {
            firestoreRepository.setApprovalStatus(currentUserId, reel, ReelStatus.REJECTED)
                .onSuccess { _statusMessage.value = "Reel rejected and removed from upload queue." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Reject failed." }
        }
    }

    fun requeueForApproval(reel: ReelItem) {
        viewModelScope.launch {
            firestoreRepository.setApprovalStatus(currentUserId, reel, ReelStatus.PENDING_APPROVAL)
                .onSuccess { _statusMessage.value = "Moved back to Pending Approval." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun deleteReel(reel: ReelItem) {
        viewModelScope.launch {
            firestoreRepository.deleteReel(currentUserId, reel.id)
                .onSuccess { _statusMessage.value = "Reel deleted." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun onYouTubeAccessTokenReceived(accessToken: String) {
        _youTubeAccessToken.value = accessToken
        viewModelScope.launch {
            youTubeClient.fetchMyChannel(accessToken)
                .onSuccess { ch ->
                    firestoreRepository.updateYouTubeConnection(
                        userId = currentUserId,
                        connected = true,
                        channelId = ch.channelId,
                        channelTitle = ch.title,
                        channelHandle = ch.customUrl.ifBlank { settingsState.value.channelHandle }
                    )
                    _statusMessage.value = "Connected YouTube channel: ${ch.title} (${ch.customUrl})"
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Connected OAuth token, failed loading channel info."
                }
        }
    }

    fun uploadApprovedReelToYouTube(reel: ReelItem, scheduledPublishAtIso: String? = null) {
        if (reel.statusEnum() != ReelStatus.APPROVED) {
            _uploadState.value = UiState.Error("Mandatory approval required before uploading to YouTube.")
            return
        }
        if (!reel.youtubeVideoId.isNullOrBlank()) {
            _uploadState.value = UiState.Error("Duplicate upload blocked: already uploaded (${reel.youtubeVideoId}).")
            return
        }
        val token = _youTubeAccessToken.value
        if (token.isNullOrBlank()) {
            _uploadState.value = UiState.Error("Connect your YouTube channel via Google OAuth in Settings or below first.")
            return
        }

        viewModelScope.launch {
            _uploadState.value = UiState.Loading
            try {
                // Ensure rendered MP4 exists
                val mp4File = reel.localVideoPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
                    ?: run {
                        _renderProgress.value = reel.id to 0.05f
                        val rendered = platformBridge.renderMp4(reel) { p ->
                            _renderProgress.value = reel.id to p
                        }
                        firestoreRepository.attachRenderedVideo(currentUserId, reel.id, rendered.absolutePath, reel.title)
                        _renderProgress.value = null
                        rendered
                    }

                val uploadResult = youTubeClient.uploadShortResumable(
                    accessToken = token,
                    videoFile = mp4File,
                    title = reel.title,
                    description = reel.description,
                    hashtags = reel.hashtags,
                    scheduledPublishAtIso = scheduledPublishAtIso,
                    onProgress = { /* progress tracked */ }
                )

                uploadResult.onSuccess { videoId ->
                    firestoreRepository.markReelPublishedOrScheduled(
                        userId = currentUserId,
                        reel = reel,
                        youtubeVideoId = videoId,
                        scheduledPublishAt = scheduledPublishAtIso
                    )
                    val msg = if (!scheduledPublishAtIso.isNullOrBlank()) {
                        "Scheduled Short on YouTube! Video ID: $videoId"
                    } else {
                        "Published Short to YouTube! Video ID: $videoId"
                    }
                    _uploadState.value = UiState.Success(msg)
                    _statusMessage.value = msg
                }.onFailure { err ->
                    val errMsg = err.localizedMessage ?: "YouTube upload failed."
                    firestoreRepository.logUploadFailure(currentUserId, reel, errMsg)
                    _uploadState.value = UiState.Error(errMsg)
                }
            } catch (e: CancellationException) {
                _renderProgress.value = null
                throw e
            } catch (e: Exception) {
                _renderProgress.value = null
                val errMsg = e.localizedMessage ?: "YouTube upload failed."
                firestoreRepository.logUploadFailure(currentUserId, reel, errMsg)
                _uploadState.value = UiState.Error(errMsg)
            }
        }
    }

    fun refreshYouTubeAnalytics() {
        val token = _youTubeAccessToken.value
        if (token.isNullOrBlank()) {
            _statusMessage.value = "Connect YouTube OAuth first to sync live analytics."
            return
        }
        val reels = (reelsState.value as? UiState.Success)?.data.orEmpty()
            .filter { !it.youtubeVideoId.isNullOrBlank() }
        if (reels.isEmpty()) {
            _statusMessage.value = "No uploaded YouTube Shorts yet to sync."
            return
        }
        viewModelScope.launch {
            val videoIds = reels.mapNotNull { it.youtubeVideoId }
            youTubeClient.fetchVideoAnalytics(token, videoIds)
                .onSuccess { statsMap ->
                    var updatedCount = 0
                    for (r in reels) {
                        val st = statsMap[r.youtubeVideoId] ?: continue
                        firestoreRepository.updateReelAnalytics(
                            userId = currentUserId,
                            reelId = r.id,
                            viewsCount = st.views,
                            likesCount = st.likes,
                            commentsCount = st.comments,
                            watchTimeMinutes = st.watchTimeMinutes,
                            avgRetentionPercent = st.avgRetentionPercent
                        )
                        updatedCount++
                    }
                    _statusMessage.value = "Synced live YouTube metrics for $updatedCount Short(s)."
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to sync YouTube analytics."
                }
        }
    }

    fun runAiAnalyticsOptimizer() {
        val published = (reelsState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.statusEnum() in listOf(ReelStatus.PUBLISHED, ReelStatus.SCHEDULED) }
        viewModelScope.launch {
            _aiInsightState.value = UiState.Loading
            try {
                val insight = geminiRepository.analyzePerformanceAndRecommend(published)
                _aiInsightState.value = UiState.Success(insight)
                firestoreRepository.updateAiOptimizationSummary(
                    currentUserId,
                    "${insight.summary} | Focus: ${insight.winningCategoryId} (${insight.optimalDurationSec}s)"
                )
            } catch (e: TimeoutCancellationException) {
                _aiInsightState.value = UiState.Error("Analytics insight timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiInsightState.value = UiState.Error(e.localizedMessage ?: "AI Analytics analysis failed.")
            }
        }
    }

    fun saveSettings(
        channelHandle: String,
        watermarkHandle: String,
        dailyReelCount: Int,
        defaultDurationSec: Int,
        notificationsEnabled: Boolean,
        notificationHour: Int,
        notificationMinute: Int
    ) {
        viewModelScope.launch {
            firestoreRepository.updateSettings(
                userId = currentUserId,
                channelHandle = channelHandle,
                watermarkHandle = watermarkHandle,
                dailyReelCount = dailyReelCount,
                defaultDurationSec = defaultDurationSec,
                notificationsEnabled = notificationsEnabled,
                notificationHour = notificationHour,
                notificationMinute = notificationMinute
            ).onSuccess {
                platformBridge.scheduleDailyReminder(notificationsEnabled, notificationHour, notificationMinute)
                _statusMessage.value = "Settings saved & daily reminder updated."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save settings."
            }
        }
    }

    fun sendTestNotification() {
        platformBridge.sendTestNotification()
    }

    override fun onCleared() {
        super.onCleared()
        platformBridge.musicPlayer.stop()
    }
}
