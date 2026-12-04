package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ReelItem
import com.example.model.ReelStatus
import com.example.model.ShayariCategory
import com.example.model.UiState
import com.example.model.UserSettings
import com.example.ui.components.ReelStatusBadge
import com.example.ui.theme.NotoSerifGujaratiFamily

// Screen 1: Home Dashboard
@Composable
fun HomeDashboardScreen(
    settings: UserSettings,
    reelsState: UiState<List<ReelItem>>,
    generationState: UiState<List<ReelItem>>,
    bgImageState: UiState<String>,
    youTubeConnectedInSession: Boolean,
    onGenerateDailyBatch: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenGenerator: () -> Unit,
    onOpenCreator: (String?) -> Unit,
    onOpenPreview: (String) -> Unit,
    onOpenApproval: () -> Unit,
    onOpenPublished: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val reels = (reelsState as? UiState.Success)?.data.orEmpty()
    val pendingReels = reels.filter { it.statusEnum() == ReelStatus.PENDING_APPROVAL || it.statusEnum() == ReelStatus.DRAFT }
    val approvedReels = reels.filter { it.statusEnum() == ReelStatus.APPROVED }
    val publishedReels = reels.filter { it.statusEnum() in listOf(ReelStatus.PUBLISHED, ReelStatus.SCHEDULED) }
    val totalViews = publishedReels.sumOf { it.viewsCount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Studio Header Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    Color(0xFF5D1128)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ગુજરાતી શાયરી સ્ટુડિયો",
                                    fontFamily = NotoSerifGujaratiFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color(0xFFFDE68A)
                                )
                                Text(
                                    text = "Channel: ${settings.channelHandle}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Surface(
                                color = if (youTubeConnectedInSession || settings.youtubeConnected) {
                                    Color(0xFF14532D)
                                } else {
                                    Color.White.copy(alpha = 0.16f)
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "YouTube status",
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (youTubeConnectedInSession) "OAuth Ready" else "Manual Gate",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Generate ${settings.dailyReelCount} original ${settings.defaultDurationSec}s Gujarati Shayari Reels daily with instrumental music & mandatory approval.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onGenerateDailyBatch,
                                enabled = generationState !is UiState.Loading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF59E0B),
                                    contentColor = Color(0xFF24160F)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_generate_daily_batch_button")
                            ) {
                                if (generationState is UiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color(0xFF24160F),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generating...")
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Create Daily ${settings.dailyReelCount} Reels")
                                }
                            }

                            FilledTonalButton(
                                onClick = onOpenApproval,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_open_approval_button")
                            ) {
                                Text("Review (${pendingReels.size})")
                            }
                        }
                    }
                }
            }
        }

        if (bgImageState is UiState.Loading || bgImageState is UiState.Error) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (bgImageState is UiState.Error) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (bgImageState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = "શાયરી પ્રમાણે AI 9:16 બેકગ્રાઉન્ડ બનાવી રહ્યું છે...",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        } else if (bgImageState is UiState.Error) {
                            Text(
                                text = bgImageState.message,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // Key Studio Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardMetricCard(
                    title = "Pending",
                    value = "${pendingReels.size}",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenApproval
                )
                DashboardMetricCard(
                    title = "Approved",
                    value = "${approvedReels.size}",
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenApproval
                )
                DashboardMetricCard(
                    title = "Published",
                    value = "${publishedReels.size}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPublished
                )
                DashboardMetricCard(
                    title = "Views",
                    value = "$totalViews",
                    accent = Color(0xFF0369A1),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAnalytics
                )
            }
        }

        // Studio Modules Quick Access (ensures all 10 screens are 1 tap away)
        item {
            Text(
                text = "Studio Tools",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    StudioToolChip("12 Categories", Icons.Filled.Category, "tool_categories", onOpenCategories)
                }
                item {
                    StudioToolChip("AI Generator", Icons.Filled.AutoAwesome, "tool_generator", onOpenGenerator)
                }
                item {
                    StudioToolChip("Video Creator", Icons.Filled.MovieCreation, "tool_creator") {
                        onOpenCreator(reels.firstOrNull()?.id)
                    }
                }
                item {
                    StudioToolChip("Music Library", Icons.Filled.MusicNote, "tool_music", onOpenMusic)
                }
                item {
                    StudioToolChip("Analytics AI", Icons.Filled.Analytics, "tool_analytics", onOpenAnalytics)
                }
                item {
                    StudioToolChip("Settings", Icons.Filled.Settings, "tool_settings", onOpenSettings)
                }
            }
        }

        // Recent Reels Queue
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Gujarati Reels",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "See Approval Queue",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable { onOpenApproval() }
                        .padding(8.dp)
                )
            }
        }

        if (reelsState is UiState.Loading) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (reelsState is UiState.Error) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = reelsState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else if (reels.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PendingActions,
                            contentDescription = "No reels yet",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "No Gujarati Shayari Reels Yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap 'Create Daily ${settings.dailyReelCount} Reels' above to generate original Gujarati Shayari ready for your review.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(reels.take(6), key = { it.id }) { reel ->
                ReelSummaryCard(
                    reel = reel,
                    onPreview = { onOpenPreview(reel.id) },
                    onEditInCreator = { onOpenCreator(reel.id) }
                )
            }
        }
    }
}

@Composable
private fun DashboardMetricCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StudioToolChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun ReelSummaryCard(
    reel: ReelItem,
    onPreview: () -> Unit,
    onEditInCreator: () -> Unit
) {
    val category = reel.categoryEnum()
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val thumbRes = reel.themeEnum().drawableRes
            val customBgBitmap = remember(reel.customBackgroundPath) {
                reel.customBackgroundPath?.takeIf { it.isNotBlank() }?.let { path ->
                    runCatching {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
                    }.getOrNull()
                }
            }
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(reel.themeEnum().paperHex)),
                contentAlignment = Alignment.Center
            ) {
                if (customBgBitmap != null) {
                    Image(
                        bitmap = customBgBitmap,
                        contentDescription = category.englishTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (thumbRes != null) {
                    Image(
                        painter = painterResource(id = thumbRes),
                        contentDescription = category.englishTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Icon(
                    imageVector = Icons.Filled.PlayCircle,
                    contentDescription = "Preview reel",
                    tint = Color(reel.themeEnum().inkHex),
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = category.gujaratiTitle,
                        fontFamily = NotoSerifGujaratiFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ReelStatusBadge(reel.statusEnum())
                }
                Text(
                    text = reel.shayariText.replace("\n", " • "),
                    fontFamily = NotoSerifGujaratiFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${reel.durationSec}s • ${reel.animationEnum().displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onPreview,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("preview_reel_${reel.id}")
                    ) {
                        Text("Preview", style = MaterialTheme.typography.labelSmall)
                    }
                    FilledTonalButton(
                        onClick = onEditInCreator,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("edit_creator_${reel.id}")
                    ) {
                        Text("Studio Edit", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

// Screen 2: Shayari Categories (All 12 Gujarati Shayari Categories)
@Composable
fun ShayariCategoriesScreen(
    reels: List<ReelItem>,
    onSelectCategoryForGenerator: (ShayariCategory) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "12 Gujarati Shayari Categories",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Tap any category to generate fresh, original Gujarati Reels matched with background art and instrumental music.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 164.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(ShayariCategory.entries, key = { it.id }) { cat ->
                val count = reels.count { it.categoryId == cat.id }
                val bgRes = cat.defaultTheme.drawableRes
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCategoryForGenerator(cat) }
                        .testTag("category_card_${cat.id}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .background(Color(cat.defaultTheme.paperHex)),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            if (bgRes != null) {
                                Image(
                                    painter = painterResource(id = bgRes),
                                    contentDescription = cat.englishTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                                        )
                                    )
                            )
                            Text(
                                text = cat.gujaratiTitle,
                                fontFamily = NotoSerifGujaratiFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(cat.englishTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                cat.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$count reel(s) created",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
