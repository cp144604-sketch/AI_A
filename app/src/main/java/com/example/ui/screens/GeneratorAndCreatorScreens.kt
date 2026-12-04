package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MusicCatalog
import com.example.model.MusicTrack
import com.example.model.ReelBackgroundTheme
import com.example.model.ReelItem
import com.example.model.ShayariCategory
import com.example.model.TextAnimationStyle
import com.example.model.TrendingTopic
import com.example.model.UiState
import com.example.model.UserSettings
import com.example.ui.components.VerticalReelStage
import com.example.ui.theme.NotoSerifGujaratiFamily

// Screen 3: AI Shayari Generator
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiShayariGeneratorScreen(
    initialCategory: ShayariCategory?,
    settings: UserSettings,
    trendingState: UiState<List<TrendingTopic>>,
    generationState: UiState<List<ReelItem>>,
    onDiscoverTrending: () -> Unit,
    onGenerateBatch: (ShayariCategory?, Int, Int, String) -> Unit,
    onOpenInCreator: (String) -> Unit,
    onOpenApproval: () -> Unit
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var batchCount by remember { mutableIntStateOf(settings.dailyReelCount.coerceIn(1, 3)) }
    var durationSec by remember { mutableIntStateOf(settings.defaultDurationSec) }
    var customTopic by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "AI Shayari Generator",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Discover trending Gujarati topics and generate 1–3 original Shayari Reels with titles, descriptions, and hashtags.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Trending Topics Discovery Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.TrendingUp, contentDescription = "Trending", tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("Trending Gujarati Topics", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(
                            onClick = onDiscoverTrending,
                            enabled = trendingState !is UiState.Loading,
                            modifier = Modifier.testTag("discover_trending_button")
                        ) {
                            Text(if (trendingState is UiState.Loading) "Scanning..." else "Discover")
                        }
                    }

                    when (trendingState) {
                        is UiState.Idle -> Text(
                            "Tap Discover to find today's fresh Gujarati Shayari themes tailored to your analytics.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        is UiState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        is UiState.Error -> Text(trendingState.message, color = MaterialTheme.colorScheme.error)
                        is UiState.Success -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(trendingState.data) { topic ->
                                    Surface(
                                        onClick = {
                                            customTopic = "${topic.topicGujarati} (${topic.topicEnglish})"
                                            selectedCategory = ShayariCategory.fromId(topic.categoryId)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.width(230.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                topic.topicGujarati,
                                                fontFamily = NotoSerifGujaratiFamily,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(topic.topicEnglish, style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                topic.creativeAngle,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Selection
        item {
            Text("Category (or Auto-Mix)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("Auto Mix") }
                )
                ShayariCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text("${cat.gujaratiTitle} • ${cat.englishTitle}") }
                    )
                }
            }
        }

        // Batch Count & Duration Controls
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily Reels (1–3)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3).forEach { cnt ->
                            FilterChip(
                                selected = batchCount == cnt,
                                onClick = { batchCount = cnt },
                                label = { Text("$cnt") }
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Duration", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60).forEach { sec ->
                            FilterChip(
                                selected = durationSec == sec,
                                onClick = { durationSec = sec },
                                label = { Text("${sec}s") }
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = customTopic,
                onValueChange = { customTopic = it },
                label = { Text("Optional Theme / Mood Prompt (Gujarati or English)") },
                placeholder = { Text("e.g., Monsoon memories, Krishna's flute at dusk, fearless self-worth") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generator_topic_input")
            )
        }

        item {
            Button(
                onClick = { onGenerateBatch(selectedCategory, batchCount, durationSec, customTopic) },
                enabled = generationState !is UiState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("generate_shayari_batch_button")
            ) {
                if (generationState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Composing Gujarati Shayari...")
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generate $batchCount Original Gujarati Reel(s)")
                }
            }
        }

        when (generationState) {
            is UiState.Error -> item {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(14.dp)) {
                    Text(
                        generationState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is UiState.Success -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Generated & Queued for Approval", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = onOpenApproval) {
                            Text("Go to Approval")
                        }
                    }
                }
                items(generationState.data, key = { it.id }) { reel ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                reel.categoryEnum().gujaratiTitle,
                                fontFamily = NotoSerifGujaratiFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                reel.shayariText,
                                fontFamily = NotoSerifGujaratiFamily,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(reel.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                reel.hashtags.joinToString(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Button(onClick = { onOpenInCreator(reel.id) }) {
                                Text("Customize & Render Video")
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

// Screen 4: Video Creator
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoCreatorScreen(
    reel: ReelItem?,
    defaultWatermark: String,
    renderProgress: Pair<String, Float>?,
    playingTrackId: String?,
    onToggleTrack: (MusicTrack) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSaveReel: (ReelItem, Boolean) -> Unit,
    onRenderMp4: (ReelItem) -> Unit,
    onOpenPreview: (String) -> Unit
) {
    val baseReel = reel ?: remember(defaultWatermark) {
        ReelItem(
            categoryId = ShayariCategory.RADHA_KRISHNA.id,
            shayariText = "રાધાની ભક્તિમાં શ્યામની બાંસુરી ગૂંજે છે,\nપ્રેમના આ સંગમમાં દરેક હૃદય પૂજે છે.",
            title = "રાધા કૃષ્ણ ગુજરાતી શાયરી #Shorts",
            description = "Original Gujarati Shayari Reel for @mr_parmar_2007-ch",
            hashtags = listOf("#GujaratiShayari", "#RadhaKrishna", "#Shorts"),
            durationSec = 30,
            backgroundTheme = ReelBackgroundTheme.RADHA_KRISHNA.key,
            animationStyle = TextAnimationStyle.FADE_STAGGER.key,
            musicTrackId = "music_flute_devotional",
            musicVolume = 0.75,
            watermarkText = defaultWatermark,
            subscribeOutro = true
        )
    }

    var shayariText by remember(baseReel.id) { mutableStateOf(baseReel.shayariText) }
    var title by remember(baseReel.id) { mutableStateOf(baseReel.title) }
    var description by remember(baseReel.id) { mutableStateOf(baseReel.description) }
    var hashtagsRaw by remember(baseReel.id) { mutableStateOf(baseReel.hashtags.joinToString(" ")) }
    var category by remember(baseReel.id) { mutableStateOf(baseReel.categoryEnum()) }
    var theme by remember(baseReel.id) { mutableStateOf(baseReel.themeEnum()) }
    var animStyle by remember(baseReel.id) { mutableStateOf(baseReel.animationEnum()) }
    var durationSec by remember(baseReel.id) { mutableIntStateOf(baseReel.durationSec) }
    var musicTrackId by remember(baseReel.id) { mutableStateOf(baseReel.musicTrackId) }
    var musicVolume by remember(baseReel.id) { mutableFloatStateOf(baseReel.musicVolume.toFloat()) }
    var watermark by remember(baseReel.id) { mutableStateOf(baseReel.watermarkText.ifBlank { defaultWatermark }) }
    var subscribeOutro by remember(baseReel.id) { mutableStateOf(baseReel.subscribeOutro) }

    val draftReel = baseReel.copy(
        categoryId = category.id,
        shayariText = shayariText,
        title = title,
        description = description,
        hashtags = hashtagsRaw.split(Regex("\\s+")).filter { it.isNotBlank() }.map { if (it.startsWith("#")) it else "#$it" }.take(15),
        durationSec = durationSec,
        backgroundTheme = theme.key,
        animationStyle = animStyle.key,
        musicTrackId = musicTrackId,
        musicVolume = musicVolume.toDouble(),
        watermarkText = watermark,
        subscribeOutro = subscribeOutro
    )

    val isRenderingThis = renderProgress != null && renderProgress.first == baseReel.id

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "9:16 Video Creator Studio",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Design Gujarati typography, cream/watercolor art, text animations & instrumental music (no voiceover).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Live 9:16 Vertical Canvas Preview
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                VerticalReelStage(
                    reel = draftReel,
                    animatePreview = true,
                    useRenderedMp4IfAvailable = false,
                    modifier = Modifier.width(230.dp)
                )
            }
        }

        // Shayari Text & Title Editor
        item {
            OutlinedTextField(
                value = shayariText,
                onValueChange = { shayariText = it },
                label = { Text("Gujarati Shayari Text (use Enter for line breaks)") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("creator_shayari_input")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("YouTube Shorts Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("creator_title_input")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = hashtagsRaw,
                onValueChange = { hashtagsRaw = it },
                label = { Text("Hashtags (space separated)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Category & Background Theme
        item {
            Text("Background Theme (9:16 Cream & Watercolor)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReelBackgroundTheme.entries.forEach { bg ->
                    FilterChip(
                        selected = theme == bg,
                        onClick = { theme = bg },
                        label = { Text(bg.displayName) }
                    )
                }
            }
        }

        // Text Animation & Duration
        item {
            Text("Text Animation", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TextAnimationStyle.entries.forEach { anim ->
                    FilterChip(
                        selected = animStyle == anim,
                        onClick = { animStyle = anim },
                        label = { Text(anim.displayName) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Duration", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60).forEach { sec ->
                    FilterChip(
                        selected = durationSec == sec,
                        onClick = { durationSec = sec },
                        label = { Text("${sec} seconds") }
                    )
                }
            }
        }

        // Instrumental Music Selection & Volume (No Voiceover)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Instrumental Background Music (No Voiceover)", style = MaterialTheme.typography.titleMedium)
                    }
                    MusicCatalog.tracks.forEach { track ->
                        val isSelected = musicTrackId == track.id
                        val isPlaying = playingTrackId == track.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { musicTrackId = track.id }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = isSelected,
                                onClick = { musicTrackId = track.id },
                                label = { Text(track.title) },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onToggleTrack(track) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause track" else "Preview track"
                                )
                            }
                        }
                    }
                    Text("Music Volume: ${(musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = musicVolume,
                        onValueChange = {
                            musicVolume = it
                            onVolumeChange(it)
                        },
                        valueRange = 0f..1f
                    )
                }
            }
        }

        // Watermark & Subscribe Outro
        item {
            OutlinedTextField(
                value = watermark,
                onValueChange = { watermark = it },
                label = { Text("Channel Watermark") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Subscribe End Animation", style = MaterialTheme.typography.titleMedium)
                    Text("Displays animated Subscribe badge in final 2.5s", style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = subscribeOutro, onCheckedChange = { subscribeOutro = it })
            }
        }

        // Render Progress & Studio Actions
        if (isRenderingThis) {
            item {
                val pct = ((renderProgress?.second ?: 0f) * 100).toInt()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Rendering 9:16 H.264 + AAC MP4... $pct%", style = MaterialTheme.typography.labelLarge)
                    LinearProgressIndicator(
                        progress = { renderProgress?.second ?: 0f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onSaveReel(draftReel, true) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("creator_save_queue_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save & Queue")
                }

                Button(
                    onClick = {
                        if (draftReel.id.isNotBlank()) {
                            onSaveReel(draftReel, true)
                            onRenderMp4(draftReel)
                        } else {
                            onSaveReel(draftReel, true)
                        }
                    },
                    enabled = !isRenderingThis,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("creator_render_mp4_button")
                ) {
                    Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (draftReel.id.isBlank()) "Save First" else "Render 9:16 MP4")
                }
            }

            if (baseReel.id.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onOpenPreview(baseReel.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Open Full Video Preview")
                }
            }
        }
    }
}
