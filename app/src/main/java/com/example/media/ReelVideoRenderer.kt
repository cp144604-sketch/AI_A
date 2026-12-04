package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.MusicCatalog
import com.example.model.ReelItem
import com.example.model.TextAnimationStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.min

object ReelVideoRenderer {
    private const val WIDTH = 720
    private const val HEIGHT = 1280
    private const val FPS = 12
    private const val VIDEO_BIT_RATE = 2_200_000
    private const val AUDIO_SAMPLE_RATE = 22050
    private const val AUDIO_BIT_RATE = 64_000

    suspend fun renderReelToMp4(
        context: Context,
        reel: ReelItem,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.Default) {
        val outDir = File(context.filesDir, "reels").apply { mkdirs() }
        val safeId = reel.id.ifBlank { "draft_${System.currentTimeMillis()}" }
        val outFile = File(outDir, "ai_reel_${safeId}.mp4")
        if (outFile.exists()) outFile.delete()

        val durationSec = if (reel.durationSec in listOf(15, 30, 60)) reel.durationSec else 30
        val totalFrames = durationSec * FPS

        val backgroundBitmap = loadScaledBackground(context, reel)
        val gujaratiSerif = ResourcesCompat.getFont(context, R.font.noto_serif_gujarati) ?: Typeface.SERIF
        val uiSans = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val pcmSamples = loadWavPcm16Mono(context, MusicCatalog.byId(reel.musicTrackId).rawResId)

        val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, WIDTH, HEIGHT).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }

        val audioFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, AUDIO_SAMPLE_RATE, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, AUDIO_BIT_RATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }

        val videoEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

        val frameBitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frameBitmap)
        val argbPixels = IntArray(WIDTH * HEIGHT)

        try {
            videoEncoder.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            audioEncoder.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            videoEncoder.start()
            audioEncoder.start()

            var videoTrackIndex = -1
            var audioTrackIndex = -1
            var muxerStarted = false

            val videoBufferInfo = MediaCodec.BufferInfo()
            val audioBufferInfo = MediaCodec.BufferInfo()
            var videoInputDone = false
            var videoOutputDone = false
            var audioInputDone = false
            var audioOutputDone = false

            var frameIndex = 0
            var audioSampleCursor = 0L
            val totalAudioSamples = durationSec.toLong() * AUDIO_SAMPLE_RATE
            val volume = reel.musicVolume.toFloat().coerceIn(0f, 1f)

            fun tryStartMuxer() {
                if (!muxerStarted && videoTrackIndex >= 0 && audioTrackIndex >= 0) {
                    muxer.start()
                    muxerStarted = true
                }
            }

            while (!videoOutputDone || !audioOutputDone) {
                // 1. Feed Video Frame
                if (!videoInputDone) {
                    val inIdx = videoEncoder.dequeueInputBuffer(5_000)
                    if (inIdx >= 0) {
                        if (frameIndex >= totalFrames) {
                            videoEncoder.queueInputBuffer(
                                inIdx, 0, 0,
                                (frameIndex.toLong() * 1_000_000L) / FPS,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            videoInputDone = true
                        } else {
                            val progress = frameIndex.toFloat() / totalFrames.toFloat()
                            val elapsedSec = frameIndex.toFloat() / FPS.toFloat()
                            drawReelFrame(
                                canvas = canvas,
                                bg = backgroundBitmap,
                                reel = reel,
                                gujaratiTypeface = gujaratiSerif,
                                sansTypeface = uiSans,
                                progress = progress,
                                elapsedSec = elapsedSec,
                                totalSec = durationSec.toFloat()
                            )
                            frameBitmap.getPixels(argbPixels, 0, WIDTH, 0, 0, WIDTH, HEIGHT)
                            val image = videoEncoder.getInputImage(inIdx)
                            if (image != null) {
                                writeArgbToYuv420Image(argbPixels, WIDTH, HEIGHT, image)
                                image.close()
                                videoEncoder.queueInputBuffer(
                                    inIdx, 0, WIDTH * HEIGHT * 3 / 2,
                                    (frameIndex.toLong() * 1_000_000L) / FPS,
                                    0
                                )
                            } else {
                                val buf = videoEncoder.getInputBuffer(inIdx)!!
                                writeArgbToNv12OrPlanar(argbPixels, WIDTH, HEIGHT, buf)
                                videoEncoder.queueInputBuffer(
                                    inIdx, 0, WIDTH * HEIGHT * 3 / 2,
                                    (frameIndex.toLong() * 1_000_000L) / FPS,
                                    0
                                )
                            }
                            frameIndex++
                            onProgress((frameIndex.toFloat() / totalFrames.toFloat()).coerceIn(0f, 0.95f))
                        }
                    }
                }

                // 2. Drain Video Output
                if (!videoOutputDone) {
                    val outIdx = videoEncoder.dequeueOutputBuffer(videoBufferInfo, 5_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            videoTrackIndex = muxer.addTrack(videoEncoder.outputFormat)
                            tryStartMuxer()
                        }
                        outIdx >= 0 -> {
                            val outBuf = videoEncoder.getOutputBuffer(outIdx)
                            if (outBuf != null && (videoBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && videoBufferInfo.size > 0 && muxerStarted) {
                                outBuf.position(videoBufferInfo.offset)
                                outBuf.limit(videoBufferInfo.offset + videoBufferInfo.size)
                                muxer.writeSampleData(videoTrackIndex, outBuf, videoBufferInfo)
                            }
                            videoEncoder.releaseOutputBuffer(outIdx, false)
                            if ((videoBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                videoOutputDone = true
                            }
                        }
                    }
                }

                // 3. Feed Audio Frame
                if (!audioInputDone && (muxerStarted || videoTrackIndex >= 0)) {
                    val inIdx = audioEncoder.dequeueInputBuffer(5_000)
                    if (inIdx >= 0) {
                        val buf = audioEncoder.getInputBuffer(inIdx)!!
                        buf.clear()
                        if (audioSampleCursor >= totalAudioSamples) {
                            val ptsUs = (audioSampleCursor * 1_000_000L) / AUDIO_SAMPLE_RATE
                            audioEncoder.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            audioInputDone = true
                        } else {
                            val maxSamplesThisChunk = min(1024, (totalAudioSamples - audioSampleCursor).toInt())
                            val byteCount = maxSamplesThisChunk * 2
                            val ptsUs = (audioSampleCursor * 1_000_000L) / AUDIO_SAMPLE_RATE
                            val fadeOutSamples = (AUDIO_SAMPLE_RATE * 1.5f).toInt()
                            for (i in 0 until maxSamplesThisChunk) {
                                val globalIdx = audioSampleCursor + i
                                val srcSample = if (pcmSamples.isNotEmpty()) {
                                    pcmSamples[(globalIdx % pcmSamples.size).toInt()]
                                } else 0
                                val remaining = totalAudioSamples - globalIdx
                                val fadeFactor = if (remaining < fadeOutSamples) {
                                    remaining.toFloat() / fadeOutSamples.toFloat()
                                } else 1f
                                val scaled = (srcSample * volume * fadeFactor).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                buf.put((scaled.toInt() and 0xFF).toByte())
                                buf.put(((scaled.toInt() ushr 8) and 0xFF).toByte())
                            }
                            audioEncoder.queueInputBuffer(inIdx, 0, byteCount, ptsUs, 0)
                            audioSampleCursor += maxSamplesThisChunk
                        }
                    }
                }

                // 4. Drain Audio Output
                if (!audioOutputDone) {
                    val outIdx = audioEncoder.dequeueOutputBuffer(audioBufferInfo, 5_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            audioTrackIndex = muxer.addTrack(audioEncoder.outputFormat)
                            tryStartMuxer()
                        }
                        outIdx >= 0 -> {
                            val outBuf = audioEncoder.getOutputBuffer(outIdx)
                            if (outBuf != null && (audioBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && audioBufferInfo.size > 0 && muxerStarted) {
                                outBuf.position(audioBufferInfo.offset)
                                outBuf.limit(audioBufferInfo.offset + audioBufferInfo.size)
                                muxer.writeSampleData(audioTrackIndex, outBuf, audioBufferInfo)
                            }
                            audioEncoder.releaseOutputBuffer(outIdx, false)
                            if ((audioBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                audioOutputDone = true
                            }
                        }
                    }
                }
            }

            if (muxerStarted) {
                muxer.stop()
            }
            onProgress(1f)
            outFile
        } finally {
            runCatching { videoEncoder.stop() }
            runCatching { videoEncoder.release() }
            runCatching { audioEncoder.stop() }
            runCatching { audioEncoder.release() }
            runCatching { muxer.release() }
            backgroundBitmap?.recycle()
            frameBitmap.recycle()
        }
    }

    private fun loadScaledBackground(context: Context, reel: ReelItem): Bitmap? {
        val customPath = reel.customBackgroundPath?.takeIf { it.isNotBlank() }
        val decoded: Bitmap? = if (customPath != null) {
            val file = File(customPath)
            if (file.exists() && file.length() > 0L) BitmapFactory.decodeFile(file.absolutePath) else null
        } else null

        val source = decoded ?: run {
            val resId = reel.themeEnum().drawableRes ?: return null
            BitmapFactory.decodeResource(context.resources, resId) ?: return null
        }

        // Center-crop scale to fill 720x1280 cleanly without distortion
        val scale = maxOf(WIDTH.toFloat() / source.width, HEIGHT.toFloat() / source.height)
        val scaledW = (source.width * scale).toInt().coerceAtLeast(WIDTH)
        val scaledH = (source.height * scale).toInt().coerceAtLeast(HEIGHT)
        val scaled = Bitmap.createScaledBitmap(source, scaledW, scaledH, true)
        if (scaled != source) source.recycle()
        val cropX = ((scaledW - WIDTH) / 2).coerceAtLeast(0)
        val cropY = ((scaledH - HEIGHT) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(scaled, cropX, cropY, WIDTH, HEIGHT)
        if (cropped != scaled) scaled.recycle()
        return cropped
    }

    suspend fun saveBackgroundBitmap(context: Context, bitmap: Bitmap, reelId: String): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "backgrounds").apply { mkdirs() }
            val safeId = reelId.ifBlank { "draft" }
            val outFile = File(dir, "mood_${safeId}_${System.currentTimeMillis()}.jpg")
            outFile.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            outFile
        }

    suspend fun copyUriToBackgroundFile(context: Context, uri: Uri, reelId: String): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "backgrounds").apply { mkdirs() }
            val safeId = reelId.ifBlank { "draft" }
            val outFile = File(dir, "gallery_${safeId}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bmp = BitmapFactory.decodeStream(input)
                    ?: error("Unable to decode selected image.")
                outFile.outputStream().use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                bmp.recycle()
            } ?: error("Unable to read selected gallery photo.")
            outFile
        }

    private fun drawReelFrame(
        canvas: Canvas,
        bg: Bitmap?,
        reel: ReelItem,
        gujaratiTypeface: Typeface,
        sansTypeface: Typeface,
        progress: Float,
        elapsedSec: Float,
        totalSec: Float
    ) {
        val theme = reel.themeEnum()
        if (bg != null) {
            canvas.drawBitmap(bg, 0f, 0f, null)
            // Soft warm veil in center so Gujarati text remains razor-sharp
            val veilPaint = Paint().apply {
                shader = LinearGradient(
                    0f, HEIGHT * 0.16f, 0f, HEIGHT * 0.78f,
                    intArrayOf(
                        Color.argb(35, 255, 248, 231),
                        Color.argb(145, 255, 248, 231),
                        Color.argb(35, 255, 248, 231)
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, HEIGHT * 0.16f, WIDTH.toFloat(), HEIGHT * 0.78f, veilPaint)
        } else {
            val paperPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, HEIGHT.toFloat(),
                    theme.paperHex.toInt(),
                    0xFFFFF2B8.toInt(),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), paperPaint)
        }

        val inkColor = theme.inkHex.toInt()
        val accentColor = theme.accentHex.toInt()

        // Top Decorative Category Pill
        val cat = reel.categoryEnum()
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 255, 251, 235)
            style = Paint.Style.FILL
        }
        val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val pillRect = RectF(170f, 76f, WIDTH - 170f, 134f)
        canvas.drawRoundRect(pillRect, 30f, 30f, pillPaint)
        canvas.drawRoundRect(pillRect, 30f, 30f, pillBorderPaint)

        val catTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(cat.gujaratiTitle, WIDTH / 2f, 114f, catTextPaint)

        // Permanent Channel Watermark: @mr_parmar_2007_
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, Color.red(inkColor), Color.green(inkColor), Color.blue(inkColor))
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        val wmText = reel.watermarkText.ifBlank { "@mr_parmar_2007_" }
        canvas.drawText(wmText, WIDTH / 2f, 182f, watermarkPaint)

        // Optional AI Hook Line right below watermark
        var textStartY = 290f
        if (reel.hookLine.isNotBlank()) {
            val hookTxt = "✨ ${reel.hookLine}"
            val hookPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
                textSize = 26f
            }
            val hookLayout = StaticLayout.Builder.obtain(hookTxt, 0, hookTxt.length, hookPaint, WIDTH - 140)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .build()
            canvas.save()
            canvas.translate(70f, 214f)
            hookLayout.draw(canvas)
            canvas.restore()
            textStartY = 214f + hookLayout.height + 34f
        }

        // Animated Gujarati Shayari Text
        val lines = reel.shayariText.lines().filter { it.isNotBlank() }.ifEmpty { listOf("ગુજરાતી શાયરી") }
        val animStyle = reel.animationEnum()
        val lineAreaWidth = WIDTH - 116
        val perLineWindow = 0.58f / lines.size.coerceAtLeast(1)

        var currentY = textStartY
        lines.forEachIndexed { index, line ->
            val lineStart = index * perLineWindow
            val localT = ((progress - lineStart) / (perLineWindow * 1.4f)).coerceIn(0f, 1f)

            val displayLine = when (animStyle) {
                TextAnimationStyle.TYPEWRITER -> {
                    val count = (line.length * localT).toInt().coerceIn(0, line.length)
                    line.substring(0, count)
                }
                else -> line
            }

            val alpha = when (animStyle) {
                TextAnimationStyle.TYPEWRITER -> if (localT > 0f) 255 else 0
                else -> (localT * 255).toInt().coerceIn(0, 255)
            }
            val yOffset = when (animStyle) {
                TextAnimationStyle.SLIDE_UP -> (1f - localT) * 34f
                else -> 0f
            }

            if (alpha > 0 && displayLine.isNotEmpty()) {
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(alpha, Color.red(inkColor), Color.green(inkColor), Color.blue(inkColor))
                    typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
                    textSize = if (lines.size <= 3) 44f else 36f
                    if (animStyle == TextAnimationStyle.GOLDEN_GLOW) {
                        setShadowLayer(12f, 0f, 2f, Color.argb((alpha * 0.45f).toInt(), 217, 119, 6))
                    } else {
                        setShadowLayer(4f, 0f, 2f, Color.argb((alpha * 0.25f).toInt(), 255, 255, 255))
                    }
                }
                val layout = StaticLayout.Builder.obtain(displayLine, 0, displayLine.length, tp, lineAreaWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(6f, 1.15f)
                    .build()

                canvas.save()
                canvas.translate(58f, currentY + yOffset)
                layout.draw(canvas)
                canvas.restore()
                currentY += layout.height + 26f
            } else {
                currentY += 76f
            }
        }

        // Bottom Accent Divider + Watermark Footer
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            strokeWidth = 3f
        }
        canvas.drawLine(WIDTH * 0.32f, HEIGHT - 230f, WIDTH * 0.68f, HEIGHT - 230f, dividerPaint)

        // Subscribe Animation in final 2.5 seconds
        val outroStartSec = (totalSec - 2.6f).coerceAtLeast(1f)
        if (reel.subscribeOutro && elapsedSec >= outroStartSec) {
            val outroT = ((elapsedSec - outroStartSec) / 0.8f).coerceIn(0f, 1f)
            val scale = 0.85f + 0.15f * outroT
            val outroAlpha = (outroT * 255).toInt()
            canvas.save()
            canvas.translate(WIDTH / 2f, HEIGHT - 150f)
            canvas.scale(scale, scale)
            val subBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(outroAlpha, 185, 28, 28)
            }
            val subRect = RectF(-210f, -38f, 210f, 38f)
            canvas.drawRoundRect(subRect, 38f, 38f, subBg)

            val subTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(outroAlpha, 255, 255, 255)
                typeface = Typeface.create(sansTypeface, Typeface.BOLD)
                textSize = 26f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("SUBSCRIBE • $wmText", 0f, 9f, subTxt)
            canvas.restore()
        }
    }

    private fun writeArgbToYuv420Image(argb: IntArray, width: Int, height: Int, image: android.media.Image) {
        val planes = image.planes
        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixelStride = yPlane.pixelStride
        val uRowStride = uPlane.rowStride
        val uPixelStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixelStride = vPlane.pixelStride

        for (j in 0 until height) {
            val rowOffset = j * width
            val yRowPos = j * yRowStride
            for (i in 0 until width) {
                val c = argb[rowOffset + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yBuf.put(yRowPos + i * yPixelStride, y.coerceIn(0, 255).toByte())

                if ((j and 1) == 0 && (i and 1) == 0) {
                    val uvRow = j shr 1
                    val uvCol = i shr 1
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    uBuf.put(uvRow * uRowStride + uvCol * uPixelStride, u.coerceIn(0, 255).toByte())
                    vBuf.put(uvRow * vRowStride + uvCol * vPixelStride, v.coerceIn(0, 255).toByte())
                }
            }
        }
    }

    private fun writeArgbToNv12OrPlanar(argb: IntArray, width: Int, height: Int, buffer: ByteBuffer) {
        buffer.clear()
        val frameSize = width * height
        var yIndex = 0
        var uvIndex = frameSize
        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                buffer.put(yIndex++, y.coerceIn(0, 255).toByte())
                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    buffer.put(uvIndex++, u.coerceIn(0, 255).toByte())
                    buffer.put(uvIndex++, v.coerceIn(0, 255).toByte())
                }
            }
        }
    }

    private fun loadWavPcm16Mono(context: Context, rawResId: Int): ShortArray {
        val bytes = context.resources.openRawResource(rawResId).use { it.readBytes() }
        if (bytes.size < 44) return ShortArray(0)
        // Find "data" chunk header safely
        var offset = 12
        var dataOffset = 44
        var dataSize = bytes.size - 44
        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = (bytes[offset + 4].toInt() and 0xFF) or
                ((bytes[offset + 5].toInt() and 0xFF) shl 8) or
                ((bytes[offset + 6].toInt() and 0xFF) shl 16) or
                ((bytes[offset + 7].toInt() and 0xFF) shl 24)
            if (chunkId == "data") {
                dataOffset = offset + 8
                dataSize = min(chunkSize, bytes.size - dataOffset)
                break
            }
            offset += 8 + chunkSize
        }
        val sampleCount = dataSize / 2
        return ShortArray(sampleCount) { idx ->
            val pos = dataOffset + idx * 2
            val lo = bytes[pos].toInt() and 0xFF
            val hi = bytes[pos + 1].toInt()
            ((hi shl 8) or lo).toShort()
        }
    }

    suspend fun exportVideoToGallery(context: Context, sourceMp4: File, title: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                require(sourceMp4.exists()) { "Rendered video file not found." }
                val safeName = title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "ai_reel" }
                val fileName = "${safeName}_${System.currentTimeMillis()}.mp4"
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/AIReels")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Unable to create MediaStore video entry.")
                resolver.openOutputStream(uri)?.use { out ->
                    sourceMp4.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Unable to open MediaStore output stream.")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                Result.success(uri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun buildShareIntent(context: Context, mp4File: File, title: String): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", mp4File)
        return Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
