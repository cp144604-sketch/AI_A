package com.example.ui.components

import android.app.Activity
import android.graphics.BitmapFactory
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.core.requestYouTubeAuthorization
import com.example.model.ReelItem
import com.example.model.ReelStatus
import com.example.model.TextAnimationStyle
import com.example.ui.theme.NotoSerifGujaratiFamily
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ReelStatusBadge(status: ReelStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        ReelStatus.DRAFT -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        ReelStatus.PENDING_APPROVAL -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ReelStatus.APPROVED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ReelStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        ReelStatus.SCHEDULED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ReelStatus.PUBLISHED -> Color(0xFFDCFCE7) to Color(0xFF14532D)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = status.displayLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun VerticalReelStage(
    reel: ReelItem,
    modifier: Modifier = Modifier,
    animatePreview: Boolean = true,
    useRenderedMp4IfAvailable: Boolean = false
) {
    val mp4File = remember(reel.localVideoPath) {
        reel.localVideoPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
    }

    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(22.dp))
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
    ) {
        if (useRenderedMp4IfAvailable && mp4File != null) {
            RenderedMp4Player(mp4File = mp4File, modifier = Modifier.fillMaxSize())
        } else {
            AnimatedShayariCanvasPreview(
                reel = reel,
                animatePreview = animatePreview,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun RenderedMp4Player(mp4File: File, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val exoPlayer = remember(mp4File.absolutePath) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(mp4File.toUri()))
            repeatMode = Player.REPEAT_MODE_ALL
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
            }
        },
        update = { it.player = exoPlayer },
        modifier = modifier
    )
}

@Composable
fun AnimatedShayariCanvasPreview(
    reel: ReelItem,
    animatePreview: Boolean,
    modifier: Modifier = Modifier
) {
    val theme = reel.themeEnum()
    val category = reel.categoryEnum()
    val animStyle = reel.animationEnum()
    val inkColor = Color(theme.inkHex)
    val accentColor = Color(theme.accentHex)
    val paperColor = Color(theme.paperHex)

    val infiniteTransition = rememberInfiniteTransition(label = "reel_preview")
    val loopProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reel_loop"
    )
    val effectiveProgress = if (animatePreview) loopProgress else 0.72f

    val customBgBitmap = remember(reel.customBackgroundPath) {
        val path = reel.customBackgroundPath?.takeIf { it.isNotBlank() } ?: return@remember null
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) null
        else runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
    }

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(paperColor, Color(0xFFFFF2B8)))
        )
    ) {
        if (customBgBitmap != null) {
            Image(
                bitmap = customBgBitmap,
                contentDescription = "Custom Shayari Mood Background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.12f to Color.Transparent,
                            0.45f to paperColor.copy(alpha = 0.75f),
                            0.78f to Color.Transparent
                        )
                    )
            )
        } else {
            theme.drawableRes?.let { resId ->
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = theme.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Soft warm veil in center for razor-sharp Gujarati legibility
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.12f to Color.Transparent,
                                0.45f to paperColor.copy(alpha = 0.72f),
                                0.78f to Color.Transparent
                            )
                        )
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = Color(0xFFFFFBEB).copy(alpha = 0.9f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, accentColor)
                ) {
                    Text(
                        text = category.gujaratiTitle,
                        fontFamily = NotoSerifGujaratiFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = reel.watermarkText.ifBlank { "@mr_parmar_2007_" },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = inkColor.copy(alpha = 0.7f)
                )
                if (reel.hookLine.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "✨ ${reel.hookLine}",
                        fontFamily = NotoSerifGujaratiFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = accentColor,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Shayari Poetry Center Block
            val lines = remember(reel.shayariText) {
                reel.shayariText.lines().filter { it.isNotBlank() }.ifEmpty { listOf("ગુજરાતી શાયરી") }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                val perLineWindow = 0.6f / lines.size.coerceAtLeast(1)
                lines.forEachIndexed { idx, line ->
                    val start = idx * perLineWindow
                    val localT = ((effectiveProgress - start) / (perLineWindow * 1.3f)).coerceIn(0f, 1f)
                    val shownText = if (animStyle == TextAnimationStyle.TYPEWRITER) {
                        line.take((line.length * localT).toInt().coerceAtLeast(1))
                    } else line
                    val alpha = if (animStyle == TextAnimationStyle.TYPEWRITER) 1f else localT

                    Text(
                        text = shownText,
                        style = TextStyle(
                            fontFamily = NotoSerifGujaratiFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (lines.size <= 3) 18.sp else 15.sp,
                            lineHeight = if (lines.size <= 3) 26.sp else 22.sp,
                            color = inkColor,
                            shadow = if (animStyle == TextAnimationStyle.GOLDEN_GLOW) {
                                Shadow(color = Color(0x88D97706), blurRadius = 10f)
                            } else {
                                Shadow(color = Color.White.copy(alpha = 0.45f), blurRadius = 4f)
                            }
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.alpha(alpha)
                    )
                }
            }

            // Bottom Outro Subscribe Badge
            if (reel.subscribeOutro) {
                val outroVisible = effectiveProgress >= 0.72f || !animatePreview
                val outroScale = if (outroVisible) 1f else 0.85f
                val outroAlpha = if (outroVisible) 1f else 0.25f
                Surface(
                    color = Color(0xFFB91C1C),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .scale(outroScale)
                        .alpha(outroAlpha)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Subscribe",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "SUBSCRIBE • ${reel.watermarkText.ifBlank { "@mr_parmar_2007_" }}",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun YouTubeOAuthConnectButton(
    isConnected: Boolean,
    channelHandle: String,
    onTokenObtained: (String) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isAuthorizing by remember { mutableStateOf(false) }

    val authLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        isAuthorizing = false
        if (activityResult.resultCode == Activity.RESULT_OK) {
            try {
                val result = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(activityResult.data)
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    onTokenObtained(token)
                } else {
                    onError("YouTube OAuth completed without an access token.")
                }
            } catch (e: Exception) {
                Log.e("YouTubeOAuth", "Failed parsing authorization result", e)
                onError(e.localizedMessage ?: "Failed completing YouTube authorization.")
            }
        } else {
            onError("YouTube authorization was cancelled.")
        }
    }

    Button(
        onClick = {
            isAuthorizing = true
            scope.launch {
                try {
                    val result = requestYouTubeAuthorization(context)
                    val pending = result.pendingIntent
                    if (result.hasResolution() && pending != null) {
                        authLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                    } else {
                        isAuthorizing = false
                        val token = result.accessToken
                        if (!token.isNullOrBlank()) {
                            onTokenObtained(token)
                        } else {
                            onError("Unable to obtain YouTube OAuth token.")
                        }
                    }
                } catch (e: Exception) {
                    isAuthorizing = false
                    Log.e("YouTubeOAuth", "Authorization failed", e)
                    onError(e.localizedMessage ?: "Google YouTube OAuth failed.")
                }
            }
        },
        enabled = !isAuthorizing,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isConnected) MaterialTheme.colorScheme.tertiary else Color(0xFFDC2626)
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("youtube_oauth_button")
    ) {
        if (isAuthorizing) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
            Text("Connecting OAuth...")
        } else {
            Icon(
                imageVector = if (isConnected) Icons.Filled.Verified else Icons.Outlined.CloudUpload,
                contentDescription = "YouTube OAuth",
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (isConnected) "YouTube OAuth Active ($channelHandle)" else "Connect YouTube OAuth ($channelHandle)"
            )
        }
    }
}
