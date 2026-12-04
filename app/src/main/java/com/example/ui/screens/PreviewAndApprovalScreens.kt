package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MusicCatalog
import com.example.model.ReelItem
import com.example.model.ReelStatus
import com.example.model.UiState
import com.example.model.UserSettings
import com.example.ui.components.ReelStatusBadge
import com.example.ui.components.VerticalReelStage
import com.example.ui.components.YouTubeOAuthConnectButton
import com.example.ui.theme.NotoSerifGujaratiFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Screen 5: Video Preview
@Composable
fun VideoPreviewScreen(
    reel: ReelItem?,
    renderProgress: Pair<String, Float>?,
    onRenderMp4: (ReelItem) -> Unit,
    onExportToGallery: (ReelItem) -> Unit,
    onShareVideo: (ReelItem) -> Unit,
    onEditInCreator: (String) -> Unit,
    onOpenApproval: () -> Unit
) {
    if (reel == null) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Select a Reel from Home or Approval Center to preview.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    val mp4Exists = remember(reel.localVideoPath) {
        reel.localVideoPath?.let { File(it).exists() } == true
    }
    val isRendering = renderProgress?.first == reel.id
    val musicTrack = MusicCatalog.byId(reel.musicTrackId)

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
                Text("Video Preview (9:16)", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                ReelStatusBadge(reel.statusEnum())
            }
        }

        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                VerticalReelStage(
                    reel = reel,
                    animatePreview = true,
                    useRenderedMp4IfAvailable = mp4Exists,
                    modifier = Modifier.width(260.dp)
                )
            }
        }

        if (isRendering) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Rendering 9:16 MP4 (${((renderProgress?.second ?: 0f) * 100).toInt()}%)...", style = MaterialTheme.typography.labelLarge)
                    LinearProgressIndicator(progress = { renderProgress?.second ?: 0f }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Mood: ${reel.moodEnum().gujaratiLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        if (reel.festivalTag.isNotBlank()) {
                            Text(
                                reel.festivalTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (reel.hookLine.isNotBlank()) {
                        Text(
                            "Hook: ✨ ${reel.hookLine}",
                            fontFamily = NotoSerifGujaratiFamily,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(reel.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        reel.shayariText,
                        fontFamily = NotoSerifGujaratiFamily,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(reel.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (reel.bestPostingTime.isNotBlank()) {
                        Text(
                            "Recommended Upload Time: ${reel.bestPostingTime}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Text(
                        reel.hashtags.joinToString(" "),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        "Duration: ${reel.durationSec}s • Music: ${musicTrack.title} • MP4: ${if (mp4Exists) "Rendered Ready" else "Live Preview (Not rendered yet)"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onRenderMp4(reel) },
                    enabled = !isRendering,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("preview_render_mp4_button")
                ) {
                    Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (mp4Exists) "Re-Render MP4" else "Render MP4")
                }
                OutlinedButton(
                    onClick = { onEditInCreator(reel.id) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit Studio")
                }
            }

            if (mp4Exists) {
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onExportToGallery(reel) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_gallery_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save to Gallery")
                    }
                    OutlinedButton(
                        onClick = { onShareVideo(reel) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("share_mp4_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share MP4")
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onOpenApproval,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Text("Proceed to Mandatory Approval Center")
            }
        }
    }
}

// Screen 6: Approval Center (Mandatory User Approval Before Upload)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApprovalCenterScreen(
    reels: List<ReelItem>,
    settings: UserSettings,
    youTubeConnectedInSession: Boolean,
    renderProgress: Pair<String, Float>?,
    uploadState: UiState<String>,
    onYouTubeTokenObtained: (String) -> Unit,
    onAuthError: (String) -> Unit,
    onApprove: (ReelItem) -> Unit,
    onReject: (ReelItem) -> Unit,
    onEditSave: (ReelItem) -> Unit,
    onRequeue: (ReelItem) -> Unit,
    onRenderMp4: (ReelItem) -> Unit,
    onPreview: (String) -> Unit,
    onUploadNow: (ReelItem) -> Unit,
    onScheduleUpload: (ReelItem, String) -> Unit,
    onClearUploadState: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Pending, 1: Approved, 2: Rejected
    var editingReel by remember { mutableStateOf<ReelItem?>(null) }
    var schedulingReel by remember { mutableStateOf<ReelItem?>(null) }

    val pendingList = reels.filter { it.statusEnum() in listOf(ReelStatus.PENDING_APPROVAL, ReelStatus.DRAFT) }
    val approvedList = reels.filter { it.statusEnum() == ReelStatus.APPROVED }
    val rejectedList = reels.filter { it.statusEnum() == ReelStatus.REJECTED }

    val activeList = when (selectedTab) {
        0 -> pendingList
        1 -> approvedList
        else -> rejectedList
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Approval Center",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Mandatory review gate: Reels never upload automatically. Approve, Edit, or Reject before publishing to ${settings.channelHandle}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Pending (${pendingList.size})") }
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Approved (${approvedList.size})") }
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("Rejected (${rejectedList.size})") }
                )
            }
        }

        when (uploadState) {
            is UiState.Loading -> item {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Uploading approved Short to YouTube...")
                    }
                }
            }
            is UiState.Success -> item {
                Surface(color = Color(0xFFDCFCE7), shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(uploadState.data, color = Color(0xFF14532D), modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearUploadState) { Text("Dismiss") }
                    }
                }
            }
            is UiState.Error -> item {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(uploadState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearUploadState) { Text("Dismiss") }
                    }
                }
            }
            else -> Unit
        }

        if (activeList.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (selectedTab) {
                            0 -> "All caught up! Generate more Gujarati Shayari Reels from the AI Generator."
                            1 -> "No approved Reels queued for upload yet. Approve a pending Reel first."
                            else -> "No rejected Reels."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(activeList, key = { it.id }) { reel ->
                val isRendering = renderProgress?.first == reel.id
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                reel.categoryEnum().gujaratiTitle,
                                fontFamily = NotoSerifGujaratiFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            ReelStatusBadge(reel.statusEnum())
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            VerticalReelStage(
                                reel = reel,
                                animatePreview = false,
                                useRenderedMp4IfAvailable = false,
                                modifier = Modifier.width(104.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (reel.hookLine.isNotBlank()) {
                                    Text(
                                        "✨ ${reel.hookLine}",
                                        fontFamily = NotoSerifGujaratiFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Text(reel.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    reel.shayariText,
                                    fontFamily = NotoSerifGujaratiFamily,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (reel.bestPostingTime.isNotBlank()) {
                                    Text(
                                        "Best Time: ${reel.bestPostingTime}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                Text(
                                    reel.hashtags.joinToString(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    "Mood: ${reel.moodEnum().gujaratiLabel} • ${reel.durationSec}s • ${MusicCatalog.byId(reel.musicTrackId).title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (isRendering) {
                            LinearProgressIndicator(
                                progress = { renderProgress?.second ?: 0f },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onPreview(reel.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Preview")
                            }
                            OutlinedButton(
                                onClick = { editingReel = reel },
                                modifier = Modifier.weight(1f).testTag("approval_edit_${reel.id}")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                            OutlinedButton(
                                onClick = { onRenderMp4(reel) },
                                enabled = !isRendering,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (reel.localVideoPath != null) "Re-Render" else "Render MP4")
                            }
                        }

                        when (reel.statusEnum()) {
                            ReelStatus.PENDING_APPROVAL, ReelStatus.DRAFT -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { onReject(reel) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("reject_button_${reel.id}")
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Reject")
                                    }
                                    Button(
                                        onClick = { onApprove(reel) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("approve_button_${reel.id}")
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Approve")
                                    }
                                }
                            }
                            ReelStatus.APPROVED -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onUploadNow(reel) },
                                        enabled = uploadState !is UiState.Loading,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("upload_short_button_${reel.id}")
                                    ) {
                                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Upload Short")
                                    }
                                    OutlinedButton(
                                        onClick = { schedulingReel = reel },
                                        enabled = uploadState !is UiState.Loading,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("schedule_short_button_${reel.id}")
                                    ) {
                                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Schedule")
                                    }
                                }
                            }
                            ReelStatus.REJECTED -> {
                                OutlinedButton(
                                    onClick = { onRequeue(reel) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Move Back to Pending Review")
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }

    editingReel?.let { target ->
        var editHook by remember(target.id) { mutableStateOf(target.hookLine) }
        var editTitle by remember(target.id) { mutableStateOf(target.title) }
        var editShayari by remember(target.id) { mutableStateOf(target.shayariText) }
        var editDesc by remember(target.id) { mutableStateOf(target.description) }
        var editTags by remember(target.id) { mutableStateOf(target.hashtags.joinToString(" ")) }

        AlertDialog(
            onDismissRequest = { editingReel = null },
            title = { Text("Edit Reel Metadata & Shayari") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = editHook, onValueChange = { editHook = it }, label = { Text("Hook Line") })
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("Title") })
                    if (target.titleVariations.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            target.titleVariations.forEach { alt ->
                                FilterChip(
                                    selected = editTitle == alt,
                                    onClick = { editTitle = alt },
                                    label = { Text(alt, maxLines = 1) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = editShayari, onValueChange = { editShayari = it }, label = { Text("Gujarati Shayari") }, minLines = 3)
                    OutlinedTextField(value = editDesc, onValueChange = { editDesc = it }, label = { Text("Description") }, minLines = 2)
                    OutlinedTextField(value = editTags, onValueChange = { editTags = it }, label = { Text("Hashtags") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsedTags = editTags.split(Regex("\\s+")).filter { it.isNotBlank() }.map { if (it.startsWith("#")) it else "#$it" }
                    onEditSave(target.copy(hookLine = editHook, title = editTitle, shayariText = editShayari, description = editDesc, hashtags = parsedTags))
                    editingReel = null
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingReel = null }) { Text("Cancel") }
            }
        )
    }

    schedulingReel?.let { target ->
        var hoursAhead by remember { mutableIntStateOf(24) }
        AlertDialog(
            onDismissRequest = { schedulingReel = null },
            title = { Text("Schedule YouTube Short") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose when YouTube should automatically publish this approved Short:")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(6, 12, 24, 48).forEach { hrs ->
                            FilterChip(
                                selected = hoursAhead == hrs,
                                onClick = { hoursAhead = hrs },
                                label = { Text("+${hrs}h") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val futureMs = System.currentTimeMillis() + hoursAhead * 3600_000L
                    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    onScheduleUpload(target, fmt.format(Date(futureMs)))
                    schedulingReel = null
                }) {
                    Text("Schedule Upload")
                }
            },
            dismissButton = {
                TextButton(onClick = { schedulingReel = null }) { Text("Cancel") }
            }
        )
    }
}
