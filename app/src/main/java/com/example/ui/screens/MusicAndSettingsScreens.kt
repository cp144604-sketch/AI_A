package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.core.signOut
import com.example.model.MusicCatalog
import com.example.model.MusicTrack
import com.example.model.UserSettings
import com.example.ui.components.YouTubeOAuthConnectButton
import com.example.ui.theme.NotoSerifGujaratiFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Locale

// Screen 9: Music Library (Instrumental Only, No Voiceover)
@Composable
fun MusicLibraryScreen(
    playingTrackId: String?,
    volume: Float,
    onTogglePlay: (MusicTrack) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onUseTrackInCreator: (MusicTrack) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Music Library", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Instrumental background music only (no voiceover or spoken narration). Bundled royalty-free tracks matched to Gujarati Shayari moods.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = "Master volume", tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Preview & Reel Music Volume: ${(volume * 100).toInt()}%", style = MaterialTheme.typography.titleMedium)
                    }
                    Slider(value = volume, onValueChange = onVolumeChange, valueRange = 0f..1f)
                }
            }
        }

        items(MusicCatalog.tracks, key = { it.id }) { track ->
            val isPlaying = playingTrackId == track.id
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = if (isPlaying) 2.dp else 1.dp,
                    color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    Icons.Filled.MusicNote,
                                    contentDescription = track.title,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(10.dp).size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(track.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    track.gujaratiSubtitle,
                                    fontFamily = NotoSerifGujaratiFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = { onTogglePlay(track) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("play_track_${track.id}")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text("Mood: ${track.mood} • ${track.durationLabel}", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "Best for: ${track.recommendedCategories.joinToString { it.englishTitle }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(track.licenseNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)

                    OutlinedButton(
                        onClick = { onUseTrackInCreator(track) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Text("Open Video Creator with Track")
                    }
                }
            }
        }
    }
}

// Screen 10: Settings (YouTube OAuth, Daily Notifications, Defaults, Account)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    youTubeConnectedInSession: Boolean,
    onYouTubeTokenObtained: (String) -> Unit,
    onAuthError: (String) -> Unit,
    onSaveSettings: (String, String, Int, Int, Boolean, Int, Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var channelHandle by remember(settings.channelHandle) { mutableStateOf(settings.channelHandle) }
    var watermarkHandle by remember(settings.watermarkHandle) { mutableStateOf(settings.watermarkHandle) }
    var dailyCount by remember(settings.dailyReelCount) { mutableIntStateOf(settings.dailyReelCount) }
    var defaultDuration by remember(settings.defaultDurationSec) { mutableIntStateOf(settings.defaultDurationSec) }
    var notificationsEnabled by remember(settings.notificationsEnabled) { mutableStateOf(settings.notificationsEnabled) }
    var notifHour by remember(settings.notificationHour) { mutableIntStateOf(settings.notificationHour) }
    var notifMinute by remember(settings.notificationMinute) { mutableIntStateOf(settings.notificationMinute) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            onAuthError("Notification permission denied. Enable notifications in Android Settings for daily Reels reminders.")
        } else {
            notificationsEnabled = true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Studio Settings", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Signed in as ${Firebase.auth.currentUser?.email ?: "Google User"}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // YouTube Channel Connection Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("YouTube Channel Integration", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Connect your official Google OAuth token to upload approved Shorts and sync YouTube Analytics. Passwords are never requested.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!settings.youtubeChannelTitle.isNullOrBlank()) {
                        Text(
                            "Linked Channel: ${settings.youtubeChannelTitle} (${settings.channelHandle})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    YouTubeOAuthConnectButton(
                        isConnected = youTubeConnectedInSession,
                        channelHandle = channelHandle,
                        onTokenObtained = onYouTubeTokenObtained,
                        onError = onAuthError,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Studio Production Defaults
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Daily Reels & Watermark", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = channelHandle,
                        onValueChange = { channelHandle = it },
                        label = { Text("YouTube Channel Handle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = watermarkHandle,
                        onValueChange = { watermarkHandle = it },
                        label = { Text("Video Watermark Text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Daily AI Reels Target (1–3)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3).forEach { cnt ->
                            FilterChip(selected = dailyCount == cnt, onClick = { dailyCount = cnt }, label = { Text("$cnt / day") })
                        }
                    }

                    Text("Default Duration", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60).forEach { sec ->
                            FilterChip(selected = defaultDuration == sec, onClick = { defaultDuration = sec }, label = { Text("${sec}s") })
                        }
                    }
                }
            }
        }

        // Daily Notifications & Preferred Time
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
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Daily Approval Reminder", style = MaterialTheme.typography.titleMedium)
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        return@Switch
                                    }
                                }
                                notificationsEnabled = wantEnable
                            }
                        )
                    }

                    Text(
                        "Preferred Reminder Time: ${String.format(Locale.US, "%02d:%02d", notifHour, notifMinute)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(8 to 0, 9 to 0, 12 to 30, 18 to 0, 20 to 0).forEach { (h, m) ->
                            FilterChip(
                                selected = notifHour == h && notifMinute == m,
                                onClick = {
                                    notifHour = h
                                    notifMinute = m
                                },
                                label = { Text(String.format(Locale.US, "%02d:%02d", h, m)) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestNotification()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Test Approval Notification")
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSaveSettings(
                        channelHandle,
                        watermarkHandle,
                        dailyCount,
                        defaultDuration,
                        notificationsEnabled,
                        notifHour,
                        notifMinute
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).minimumInteractiveComponentSize().testTag("save_settings_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Studio Settings")
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = {
                    signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(50.dp).minimumInteractiveComponentSize().testTag("sign_out_button")
            ) {
                Icon(Icons.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}
