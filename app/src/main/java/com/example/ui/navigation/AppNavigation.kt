package com.example.ui.navigation

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PublishedWithChanges
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.data.FirestoreRepository
import com.example.data.GeminiShayariRepository
import com.example.model.ReelStatus
import com.example.model.ShayariCategory
import com.example.model.UiState
import com.example.ui.screens.AiShayariGeneratorScreen
import com.example.ui.screens.ApprovalCenterScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MusicLibraryScreen
import com.example.ui.screens.PublishedVideosScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShayariCategoriesScreen
import com.example.ui.screens.VideoCreatorScreen
import com.example.ui.screens.VideoPreviewScreen
import com.example.ui.screens.YouTubeAnalyticsScreen
import com.example.viewmodel.AiReelsViewModel
import com.example.viewmodel.StudioPlatformBridge
import com.example.youtube.YouTubeApiClient
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object CategoriesRoute
@Serializable data class GeneratorRoute(
    val categoryId: String? = null,
    val durationSec: Int? = null,
    val prompt: String? = null
)
@Serializable data class CreatorRoute(val reelId: String? = null, val musicTrackId: String? = null)
@Serializable data class PreviewRoute(val reelId: String)
@Serializable object ApprovalRoute
@Serializable object PublishedRoute
@Serializable object AnalyticsRoute
@Serializable object MusicRoute
@Serializable object SettingsRoute

private data class TopNavTab<T : Any>(
    val route: T,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(authOverride: FirebaseAuth? = null) {
    val context = LocalContext.current
    val auth = remember(authOverride, context) {
        authOverride ?: run {
            if (FirebaseApp.getApps(context).isEmpty()) {
                runCatching { FirebaseApp.initializeApp(context) }
            }
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                runCatching { Firebase.auth }.getOrNull()
            } else {
                null
            }
        }
    }

    if (auth == null) {
        AuthScreen(
            firebaseConfigured = false,
            onAuthSuccess = {}
        )
        return
    }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            firebaseConfigured = true,
            onAuthSuccess = { /* AuthStateListener drives transition */ }
        )
    } else {
        key(user.uid) {
            AuthenticatedStudioShell(currentUserId = user.uid)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedStudioShell(currentUserId: String) {
    val viewModel: AiReelsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as Application
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                AiReelsViewModel(
                    firestoreRepository = FirestoreRepository(db),
                    geminiRepository = GeminiShayariRepository(),
                    youTubeClient = YouTubeApiClient(),
                    platformBridge = StudioPlatformBridge(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val uploadLogs by viewModel.uploadLogsState.collectAsStateWithLifecycle()
    val trendingState by viewModel.trendingState.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val aiInsightState by viewModel.aiInsightState.collectAsStateWithLifecycle()
    val bgImageState by viewModel.bgImageState.collectAsStateWithLifecycle()
    val renderProgress by viewModel.renderProgress.collectAsStateWithLifecycle()
    val uploadState by viewModel.uploadState.collectAsStateWithLifecycle()
    val youTubeToken by viewModel.youTubeAccessToken.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val selectedReelId by viewModel.selectedReelId.collectAsStateWithLifecycle()
    val playingTrackId by viewModel.playingTrackId.collectAsStateWithLifecycle()
    val musicVolume by viewModel.musicVolume.collectAsStateWithLifecycle()

    val reels = (reelsState as? UiState.Success)?.data.orEmpty()
    val pendingCount = reels.count { it.statusEnum() in listOf(ReelStatus.PENDING_APPROVAL, ReelStatus.DRAFT) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val topTabs = remember {
        listOf(
            TopNavTab(HomeRoute, "Home", Icons.Filled.Home, "nav_home"),
            TopNavTab(GeneratorRoute(), "Generate", Icons.Filled.AutoAwesome, "nav_generate"),
            TopNavTab(ApprovalRoute, "Approve", Icons.Filled.Approval, "nav_approve"),
            TopNavTab(PublishedRoute, "Published", Icons.Filled.PublishedWithChanges, "nav_published"),
            TopNavTab(AnalyticsRoute, "Analytics", Icons.Filled.Analytics, "nav_analytics")
        )
    }

    val isTopLevel = destination?.hasRoute<HomeRoute>() == true ||
        destination?.hasRoute<GeneratorRoute>() == true ||
        destination?.hasRoute<ApprovalRoute>() == true ||
        destination?.hasRoute<PublishedRoute>() == true ||
        destination?.hasRoute<AnalyticsRoute>() == true

    fun navigateTop(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when {
                                destination?.hasRoute<CategoriesRoute>() == true -> "Shayari Categories"
                                destination?.hasRoute<CreatorRoute>() == true -> "Video Creator"
                                destination?.hasRoute<PreviewRoute>() == true -> "Video Preview"
                                destination?.hasRoute<MusicRoute>() == true -> "Music Library"
                                destination?.hasRoute<SettingsRoute>() == true -> "Settings"
                                else -> "AI Reels"
                            }
                        )
                    },
                    navigationIcon = {
                        if (!isTopLevel) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { navController.navigate(CategoriesRoute) },
                            modifier = Modifier.testTag("topbar_categories")
                        ) {
                            Icon(Icons.Filled.Category, contentDescription = "12 Shayari Categories")
                        }
                        IconButton(
                            onClick = { navController.navigate(MusicRoute) },
                            modifier = Modifier.testTag("topbar_music")
                        ) {
                            Icon(Icons.Filled.MusicNote, contentDescription = "Music Library")
                        }
                        IconButton(
                            onClick = { navController.navigate(SettingsRoute) },
                            modifier = Modifier.testTag("topbar_settings")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        topTabs.forEach { tab ->
                            val selected = when (tab.route) {
                                is HomeRoute -> destination?.hasRoute<HomeRoute>() == true
                                is GeneratorRoute -> destination?.hasRoute<GeneratorRoute>() == true
                                is ApprovalRoute -> destination?.hasRoute<ApprovalRoute>() == true
                                is PublishedRoute -> destination?.hasRoute<PublishedRoute>() == true
                                is AnalyticsRoute -> destination?.hasRoute<AnalyticsRoute>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(tab.route) },
                                icon = {
                                    if (tab.route is ApprovalRoute && pendingCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$pendingCount") } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        topTabs.forEach { tab ->
                            val selected = when (tab.route) {
                                is HomeRoute -> destination?.hasRoute<HomeRoute>() == true
                                is GeneratorRoute -> destination?.hasRoute<GeneratorRoute>() == true
                                is ApprovalRoute -> destination?.hasRoute<ApprovalRoute>() == true
                                is PublishedRoute -> destination?.hasRoute<PublishedRoute>() == true
                                is AnalyticsRoute -> destination?.hasRoute<AnalyticsRoute>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(tab.route) },
                                icon = {
                                    if (tab.route is ApprovalRoute && pendingCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$pendingCount") } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 860.dp).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = HomeRoute
                        ) {
                            composable<HomeRoute> {
                                HomeDashboardScreen(
                                    settings = settings,
                                    reelsState = reelsState,
                                    generationState = generationState,
                                    bgImageState = bgImageState,
                                    youTubeConnectedInSession = !youTubeToken.isNullOrBlank(),
                                    onGenerateDailyBatch = { viewModel.generateDailyBatch() },
                                    onOpenCategories = { navController.navigate(CategoriesRoute) },
                                    onOpenGenerator = { navigateTop(GeneratorRoute()) },
                                    onOpenCreator = { reelId -> navController.navigate(CreatorRoute(reelId = reelId)) },
                                    onOpenPreview = { reelId -> navController.navigate(PreviewRoute(reelId = reelId)) },
                                    onOpenApproval = { navigateTop(ApprovalRoute) },
                                    onOpenPublished = { navigateTop(PublishedRoute) },
                                    onOpenAnalytics = { navigateTop(AnalyticsRoute) },
                                    onOpenMusic = { navController.navigate(MusicRoute) },
                                    onOpenSettings = { navController.navigate(SettingsRoute) }
                                )
                            }

                            composable<CategoriesRoute> {
                                ShayariCategoriesScreen(
                                    reels = reels,
                                    onSelectCategoryForGenerator = { cat ->
                                        navController.navigate(GeneratorRoute(categoryId = cat.id))
                                    }
                                )
                            }

                            composable<GeneratorRoute> { entry ->
                                val args = entry.toRoute<GeneratorRoute>()
                                val initCat = args.categoryId?.let { ShayariCategory.fromId(it) }
                                AiShayariGeneratorScreen(
                                    initialCategory = initCat,
                                    settings = settings.copy(
                                        defaultDurationSec = args.durationSec ?: settings.defaultDurationSec
                                    ),
                                    trendingState = trendingState,
                                    generationState = generationState,
                                    bgImageState = bgImageState,
                                    onDiscoverTrending = { viewModel.discoverTrendingTopics() },
                                    onGenerateBatch = { cat, mood, festival, cnt, dur, topic, autoBg ->
                                        viewModel.generateDailyBatch(
                                            category = cat,
                                            mood = mood,
                                            festival = festival,
                                            count = cnt,
                                            durationSec = dur,
                                            customTopic = topic.ifBlank { args.prompt.orEmpty() },
                                            autoGenerateBackground = autoBg
                                        )
                                    },
                                    onOpenInCreator = { reelId ->
                                        navController.navigate(CreatorRoute(reelId = reelId))
                                    },
                                    onOpenApproval = { navigateTop(ApprovalRoute) }
                                )
                            }

                            composable<CreatorRoute> { entry ->
                                val args = entry.toRoute<CreatorRoute>()
                                val effectiveId = args.reelId ?: selectedReelId
                                val targetReel = reels.firstOrNull { it.id == effectiveId }
                                    ?.let { r ->
                                        if (!args.musicTrackId.isNullOrBlank()) r.copy(musicTrackId = args.musicTrackId) else r
                                    }
                                    ?: args.musicTrackId?.let { trackId ->
                                        reels.firstOrNull()?.copy(musicTrackId = trackId)
                                    }
                                VideoCreatorScreen(
                                    reel = targetReel,
                                    defaultWatermark = settings.watermarkHandle,
                                    renderProgress = renderProgress,
                                    bgImageState = bgImageState,
                                    playingTrackId = playingTrackId,
                                    onToggleTrack = { viewModel.toggleMusicTrack(it) },
                                    onVolumeChange = { viewModel.setMusicVolume(it) },
                                    onGenerateMoodBackground = { reelId, mood, detail, shayariText, onApplied ->
                                        viewModel.generateAiMoodBackground(reelId, mood, detail, shayariText, onApplied)
                                    },
                                    onPickGalleryBackground = { reelId, uri, onApplied ->
                                        viewModel.applyGalleryBackground(reelId, uri, onApplied)
                                    },
                                    onClearCustomBackground = { reelId, onCleared ->
                                        viewModel.clearCustomBackground(reelId, onCleared)
                                    },
                                    onSaveReel = { edited, sendToApproval ->
                                        viewModel.saveReelEdits(edited, sendToApproval)
                                    },
                                    onRenderMp4 = { edited ->
                                        viewModel.renderReelMp4(edited)
                                    },
                                    onOpenPreview = { reelId ->
                                        navController.navigate(PreviewRoute(reelId = reelId))
                                    }
                                )
                            }

                            composable<PreviewRoute> { entry ->
                                val args = entry.toRoute<PreviewRoute>()
                                val targetReel = reels.firstOrNull { it.id == args.reelId }
                                VideoPreviewScreen(
                                    reel = targetReel,
                                    renderProgress = renderProgress,
                                    onRenderMp4 = { viewModel.renderReelMp4(it) },
                                    onExportToGallery = { viewModel.exportReelToGallery(it) },
                                    onShareVideo = { r ->
                                        viewModel.buildShareIntent(r)?.let { intent ->
                                            context.startActivity(android.content.Intent.createChooser(intent, "Share Gujarati Shayari Reel"))
                                        }
                                    },
                                    onEditInCreator = { reelId ->
                                        navController.navigate(CreatorRoute(reelId = reelId))
                                    },
                                    onOpenApproval = { navigateTop(ApprovalRoute) }
                                )
                            }

                            composable<ApprovalRoute> {
                                ApprovalCenterScreen(
                                    reels = reels,
                                    settings = settings,
                                    youTubeConnectedInSession = !youTubeToken.isNullOrBlank(),
                                    renderProgress = renderProgress,
                                    uploadState = uploadState,
                                    onYouTubeTokenObtained = { viewModel.onYouTubeAccessTokenReceived(it) },
                                    onAuthError = { viewModel.showMessage(it) },
                                    onApprove = { viewModel.approveReel(it) },
                                    onReject = { viewModel.rejectReel(it) },
                                    onEditSave = { viewModel.saveReelEdits(it, sendToApproval = true) },
                                    onRequeue = { viewModel.requeueForApproval(it) },
                                    onRenderMp4 = { viewModel.renderReelMp4(it) },
                                    onPreview = { reelId -> navController.navigate(PreviewRoute(reelId = reelId)) },
                                    onUploadNow = { viewModel.uploadApprovedReelToYouTube(it, null) },
                                    onScheduleUpload = { r, iso -> viewModel.uploadApprovedReelToYouTube(r, iso) },
                                    onClearUploadState = { viewModel.clearUploadState() }
                                )
                            }

                            composable<PublishedRoute> {
                                PublishedVideosScreen(
                                    reels = reels,
                                    uploadLogs = uploadLogs,
                                    youTubeConnectedInSession = !youTubeToken.isNullOrBlank(),
                                    settings = settings,
                                    onYouTubeTokenObtained = { viewModel.onYouTubeAccessTokenReceived(it) },
                                    onAuthError = { viewModel.showMessage(it) },
                                    onRefreshStats = { viewModel.refreshYouTubeAnalytics() },
                                    onOpenPreview = { reelId -> navController.navigate(PreviewRoute(reelId = reelId)) }
                                )
                            }

                            composable<AnalyticsRoute> {
                                YouTubeAnalyticsScreen(
                                    reels = reels,
                                    settings = settings,
                                    aiInsightState = aiInsightState,
                                    onRefreshYouTubeMetrics = { viewModel.refreshYouTubeAnalytics() },
                                    onRunAiOptimizer = { viewModel.runAiAnalyticsOptimizer() },
                                    onApplyRecommendationToGenerator = { cat, dur, prompt ->
                                        navController.navigate(
                                            GeneratorRoute(
                                                categoryId = cat.id,
                                                durationSec = dur,
                                                prompt = prompt
                                            )
                                        )
                                    }
                                )
                            }

                            composable<MusicRoute> {
                                MusicLibraryScreen(
                                    playingTrackId = playingTrackId,
                                    volume = musicVolume,
                                    onTogglePlay = { viewModel.toggleMusicTrack(it) },
                                    onVolumeChange = { viewModel.setMusicVolume(it) },
                                    onUseTrackInCreator = { track ->
                                        navController.navigate(
                                            CreatorRoute(
                                                reelId = reels.firstOrNull()?.id,
                                                musicTrackId = track.id
                                            )
                                        )
                                    }
                                )
                            }

                            composable<SettingsRoute> {
                                SettingsScreen(
                                    settings = settings,
                                    youTubeConnectedInSession = !youTubeToken.isNullOrBlank(),
                                    onYouTubeTokenObtained = { viewModel.onYouTubeAccessTokenReceived(it) },
                                    onAuthError = { viewModel.showMessage(it) },
                                    onSaveSettings = { ch, wm, cnt, dur, notif, hr, min ->
                                        viewModel.saveSettings(ch, wm, cnt, dur, notif, hr, min)
                                    },
                                    onSendTestNotification = { viewModel.sendTestNotification() },
                                    onSignedOut = { /* AuthStateListener returns to AuthScreen */ }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
