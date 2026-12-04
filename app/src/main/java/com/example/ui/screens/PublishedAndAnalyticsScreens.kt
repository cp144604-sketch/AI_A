package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.GeminiShayariRepository
import com.example.model.ReelItem
import com.example.model.ReelStatus
import com.example.model.ShayariCategory
import com.example.model.UiState
import com.example.model.UploadLog
import com.example.model.UserSettings
import com.example.ui.components.ReelStatusBadge
import com.example.ui.components.YouTubeOAuthConnectButton
import com.example.ui.theme.NotoSerifGujaratiFamily
import java.util.Locale

// Screen 7: Published Videos & Upload Logs
@Composable
fun PublishedVideosScreen(
    reels: List<ReelItem>,
    uploadLogs: List<UploadLog>,
    youTubeConnectedInSession: Boolean,
    settings: UserSettings,
    onYouTubeTokenObtained: (String) -> Unit,
    onAuthError: (String) -> Unit,
    onRefreshStats: () -> Unit,
    onOpenPreview: (String) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0 = Published Shorts, 1 = Upload Logs
    val published = reels.filter { it.statusEnum() in listOf(ReelStatus.PUBLISHED, ReelStatus.SCHEDULED) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Published Videos", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("YouTube Shorts & audit logs for ${settings.channelHandle}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(
                    onClick = onRefreshStats,
                    modifier = Modifier.testTag("refresh_youtube_stats_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh YouTube Stats", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync")
                }
            }
        }

        if (!youTubeConnectedInSession) {
            item {
                YouTubeOAuthConnectButton(
                    isConnected = false,
                    channelHandle = settings.channelHandle,
                    onTokenObtained = onYouTubeTokenObtained,
                    onError = onAuthError,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Shorts (${published.size})") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Upload Logs (${uploadLogs.size})") })
            }
        }

        if (tab == 0) {
            if (published.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No Shorts published yet. Approve a Reel in the Approval Center and tap Upload Short.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(published, key = { it.id }) { reel ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(reel.categoryEnum().gujaratiTitle, fontFamily = NotoSerifGujaratiFamily, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                ReelStatusBadge(reel.statusEnum())
                            }
                            Text(reel.title, style = MaterialTheme.typography.titleMedium)
                            Text("YouTube Video ID: ${reel.youtubeVideoId ?: "-"}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                            reel.scheduledPublishAt?.let { sched ->
                                Text("Scheduled UTC: $sched", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text("Views: ${reel.viewsCount}", style = MaterialTheme.typography.bodyMedium)
                                Text("Likes: ${reel.likesCount}", style = MaterialTheme.typography.bodyMedium)
                                Text("Comments: ${reel.commentsCount}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { onOpenPreview(reel.id) }, modifier = Modifier.weight(1f)) {
                                    Text("Preview")
                                }
                                val vid = reel.youtubeVideoId
                                if (!vid.isNullOrBlank()) {
                                    Button(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW, "https://youtube.com/shorts/$vid".toUri())
                                            context.startActivity(intent)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Watch Short")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (uploadLogs.isEmpty()) {
                item {
                    Text("No upload or approval logs recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(uploadLogs, key = { it.id }) { log ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${log.action} • ${log.reelTitle}", style = MaterialTheme.typography.labelLarge)
                                Text(log.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Screen 8: YouTube Analytics & Smart AI Optimization
@Composable
fun YouTubeAnalyticsScreen(
    reels: List<ReelItem>,
    settings: UserSettings,
    aiInsightState: UiState<GeminiShayariRepository.AnalyticsInsightResult>,
    onRefreshYouTubeMetrics: () -> Unit,
    onRunAiOptimizer: () -> Unit,
    onApplyRecommendationToGenerator: (ShayariCategory, Int, String) -> Unit
) {
    val published = reels.filter { it.statusEnum() in listOf(ReelStatus.PUBLISHED, ReelStatus.SCHEDULED) }
    val totalViews = published.sumOf { it.viewsCount }
    val totalLikes = published.sumOf { it.likesCount }
    val totalComments = published.sumOf { it.commentsCount }
    val totalWatchMin = published.sumOf { it.watchTimeMinutes }
    val avgRetention = if (published.isNotEmpty()) published.map { it.avgRetentionPercent }.average() else 0.0
    val avgEngagement = if (totalViews > 0L) ((totalLikes + totalComments).toDouble() / totalViews.toDouble()) * 100.0 else 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("YouTube Analytics AI", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Real metrics & AI optimization for ${settings.channelHandle}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = onRefreshYouTubeMetrics) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync API")
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsStatTile("Total Views", "$totalViews", Modifier.weight(1f))
                    AnalyticsStatTile("Likes", "$totalLikes", Modifier.weight(1f))
                    AnalyticsStatTile("Comments", "$totalComments", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsStatTile("Watch Time", "${String.format(Locale.US, "%.1f", totalWatchMin)} min", Modifier.weight(1f))
                    AnalyticsStatTile("Retention", "${String.format(Locale.US, "%.1f", avgRetention)}%", Modifier.weight(1f))
                    AnalyticsStatTile("Engagement", "${String.format(Locale.US, "%.1f", avgEngagement)}%", Modifier.weight(1f))
                }
            }
        }

        // Custom Canvas Bar Chart by Category Performance
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Category Performance (Views)", style = MaterialTheme.typography.titleMedium)
                    val categoryStats = published.groupBy { it.categoryEnum() }
                        .map { (cat, list) -> cat to list.sumOf { it.viewsCount } }
                        .sortedByDescending { it.second }
                        .take(5)

                    if (categoryStats.isEmpty()) {
                        Text(
                            "Publish approved Shorts and tap 'Sync API' to visualize views, watch time, and retention per Gujarati Shayari category.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val maxViews = categoryStats.maxOf { it.second }.coerceAtLeast(1L).toFloat()
                        val barColor = MaterialTheme.colorScheme.primary
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        categoryStats.forEach { (cat, views) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${cat.gujaratiTitle} (${cat.englishTitle})", style = MaterialTheme.typography.labelLarge)
                                    Text("$views views", style = MaterialTheme.typography.labelLarge, color = barColor)
                                }
                                Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                                    drawRoundRect(
                                        color = trackColor,
                                        size = Size(size.width, size.height),
                                        cornerRadius = CornerRadius(12f, 12f)
                                    )
                                    val ratio = (views.toFloat() / maxViews).coerceIn(0.05f, 1f)
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width * ratio, size.height),
                                        cornerRadius = CornerRadius(12f, 12f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Smart AI Optimizer Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Smart AI Content Optimizer", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        "Analyzes your published Shorts metrics to refine future original Gujarati Shayari categories and pacing (data-driven, no viral guarantees).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = onRunAiOptimizer,
                        enabled = aiInsightState !is UiState.Loading,
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("run_ai_optimizer_button")
                    ) {
                        if (aiInsightState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Analyzing Performance...")
                        } else {
                            Text("Analyze Performance & Optimize Next Reel")
                        }
                    }

                    when (aiInsightState) {
                        is UiState.Error -> Text(aiInsightState.message, color = MaterialTheme.colorScheme.error)
                        is UiState.Success -> {
                            val res = aiInsightState.data
                            val winCat = ShayariCategory.fromId(res.winningCategoryId)
                            Text(res.summary, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Recommended Category: ${winCat.gujaratiTitle} (${winCat.englishTitle}) • ${res.optimalDurationSec}s",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Best Posting Time: ${res.bestPostingWindow}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text("Next Creative Angle: ${res.nextPromptRecommendation}", style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(
                                onClick = {
                                    onApplyRecommendationToGenerator(winCat, res.optimalDurationSec, res.nextPromptRecommendation)
                                }
                            ) {
                                Text("Generate Optimized Reel Now")
                            }
                        }
                        else -> {
                            settings.aiOptimizationSummary?.let { saved ->
                                Text("Last Insight: $saved", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
