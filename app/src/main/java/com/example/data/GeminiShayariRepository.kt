package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.MusicCatalog
import com.example.model.ReelItem
import com.example.model.ReelStatus
import com.example.model.ShayariCategory
import com.example.model.ShayariMood
import com.example.model.TextAnimationStyle
import com.example.model.TrendingTopic
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "GeminiShayariRepo"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiShayariRepository {

    private val systemPrompt = content {
        text(
            """
            You are an acclaimed Gujarati poet, Shayari composer, and YouTube Shorts strategist for channel @mr_parmar_2007-ch.
            Rules:
            1. Write 100% original, deeply resonant Gujarati Shayari in authentic Gujarati script (ગુજરાતી લિપિ). Never copy or plagiarize existing creators' scripts.
            2. Keep Shayari concise, rhythmic, emotionally evocative, and clear to read on a 9:16 vertical short video (typically 2 to 6 lines).
            3. Optimize titles, descriptions, and hashtags for Gujarati Shorts discovery while staying strictly within YouTube Community Guidelines and never promising guaranteed viral results.
            4. No voiceover cues — the video uses only background music and visual text animations.
            """.trimIndent()
        )
    }

    private val trendingSchema = Schema.obj(
        properties = mapOf(
            "topics" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "topicGujarati" to Schema.string(description = "Trending topic title in Gujarati"),
                        "topicEnglish" to Schema.string(description = "Short English translation or summary"),
                        "categoryId" to Schema.enumeration(
                            values = ShayariCategory.entries.map { it.id },
                            description = "Matching Shayari category id"
                        ),
                        "creativeAngle" to Schema.string(description = "Why this theme resonates with Gujarati Shorts viewers")
                    )
                ),
                description = "List of 6 fresh trending Gujarati Shayari topics"
            )
        )
    )

    private val batchSchema = Schema.obj(
        properties = mapOf(
            "reels" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "categoryId" to Schema.enumeration(
                            values = ShayariCategory.entries.map { it.id },
                            description = "Shayari category ID"
                        ),
                        "moodId" to Schema.enumeration(
                            values = ShayariMood.entries.map { it.id },
                            description = "Matching Shayari mood ID"
                        ),
                        "visualScenePrompt" to Schema.string(description = "Poetic English 9:16 watercolor background art prompt matching the exact imagery/metaphors of this Shayari (e.g. peacock feather & flute, rainy window, glowing diya, moonlit roses), cream/pastel readable center, no text"),
                        "hookLine" to Schema.string(description = "Crisp 3-6 word Gujarati opening hook line for the top of the video"),
                        "shayariText" to Schema.string(description = "Original Gujarati Shayari text formatted across 2-6 poetic lines using \\n"),
                        "title" to Schema.string(description = "Primary YouTube Shorts title under 90 chars including Gujarati hook and #Shorts"),
                        "titleVariations" to Schema.array(
                            items = Schema.string(),
                            description = "3 distinct A/B YouTube Shorts title alternatives in Gujarati + #Shorts"
                        ),
                        "bestPostingTime" to Schema.string(description = "Recommended IST upload time window e.g. '07:30 PM – 09:00 PM IST'"),
                        "description" to Schema.string(description = "YouTube Shorts description in Gujarati and English mentioning @mr_parmar_2007-ch"),
                        "hashtags" to Schema.array(
                            items = Schema.string(),
                            description = "6 to 10 relevant hashtags starting with #"
                        ),
                        "trendingTopic" to Schema.string(description = "Trending theme or mood behind this reel"),
                        "suggestedAnimation" to Schema.enumeration(
                            values = TextAnimationStyle.entries.map { it.key },
                            description = "Recommended text animation style"
                        )
                    )
                ),
                description = "Generated original Gujarati Shayari reels"
            )
        )
    )

    private val analyticsInsightSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Concise performance diagnosis based on actual views, likes, comments, watch time, and retention"),
            "winningCategoryId" to Schema.enumeration(
                values = ShayariCategory.entries.map { it.id },
                description = "Best performing or highest potential Shayari category"
            ),
            "nextPromptRecommendation" to Schema.string(description = "Specific Gujarati creative prompt for the next high-retention Shayari reel"),
            "optimalDurationSec" to Schema.integer(description = "Recommended duration: 15, 30, or 60"),
            "bestPostingWindow" to Schema.string(description = "Best IST daily upload time window based on channel performance and audience habits")
        )
    )

    private fun createStructuredModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTrendingModel by lazy {
        createStructuredModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, trendingSchema, 4096)
    }
    private val fallbackTrendingModel by lazy {
        createStructuredModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, trendingSchema, 4096)
    }

    private val primaryBatchModel by lazy {
        createStructuredModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, batchSchema, 6144)
    }
    private val fallbackBatchModel by lazy {
        createStructuredModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, batchSchema, 6144)
    }

    private val primaryInsightModel by lazy {
        createStructuredModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, analyticsInsightSchema, 4096)
    }
    private val fallbackInsightModel by lazy {
        createStructuredModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, analyticsInsightSchema, 4096)
    }

    private val moodImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.PORTRAIT_9x16)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val text = chunk.text
            if (!text.isNullOrEmpty()) {
                buffer.append(text)
            }
        }
        buffer.toString()
    }

    suspend fun discoverTrendingTopics(analyticsSummary: String?): List<TrendingTopic> {
        val contextHint = if (!analyticsSummary.isNullOrBlank()) {
            "Incorporate insights from recent channel performance: $analyticsSummary"
        } else {
            "Focus on culturally resonant Gujarati themes across Radha Krishna, Love, Attitude, Life, Sad, and Motivational Shayari."
        }
        val prompt = """
            Discover 6 fresh, original trending Gujarati Shayari Reels topics for YouTube Shorts today.
            $contextHint
            Return 6 distinct topics spanning diverse categories from the allowed categoryId enum.
        """.trimIndent()

        val jsonStr = streamJson(primaryTrendingModel, fallbackTrendingModel, prompt)
        require(jsonStr.isNotBlank()) { "AI returned an empty response while discovering topics." }
        val root = JSONObject(jsonStr)
        val arr = root.getJSONArray("topics")
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            TrendingTopic(
                topicGujarati = obj.getString("topicGujarati"),
                topicEnglish = obj.getString("topicEnglish"),
                categoryId = obj.getString("categoryId"),
                creativeAngle = obj.getString("creativeAngle")
            )
        }
    }

    data class GeneratedReelOutput(
        val reel: ReelItem,
        val visualScenePrompt: String
    )

    suspend fun generateShayariBatch(
        userId: String,
        selectedCategory: ShayariCategory?,
        selectedMood: ShayariMood? = null,
        festivalTag: String = "",
        extraHashtags: List<String> = emptyList(),
        count: Int,
        durationSec: Int,
        customTopic: String,
        watermarkHandle: String,
        analyticsSummary: String?
    ): List<GeneratedReelOutput> {
        val safeCount = count.coerceIn(1, 3)
        val safeDuration = if (durationSec in listOf(15, 30, 60)) durationSec else 30
        val categoryInstruction = if (selectedCategory != null) {
            "All $safeCount reels MUST belong to categoryId '${selectedCategory.id}' (${selectedCategory.englishTitle} / ${selectedCategory.gujaratiTitle})."
        } else {
            "Pick $safeCount distinct high-appeal categories across the 12 Gujarati Shayari categories."
        }
        val moodInstruction = if (selectedMood != null) {
            "Emphasize moodId '${selectedMood.id}' (${selectedMood.gujaratiLabel} / ${selectedMood.englishLabel})."
        } else {
            "Pick the best matching moodId from the enum for each reel."
        }
        val festivalInstruction = if (festivalTag.isNotBlank()) {
            "Festival / Occasion pack: $festivalTag. Weave authentic Gujarati cultural warmth for this occasion."
        } else ""
        val topicInstruction = if (customTopic.isNotBlank()) {
            "Focus on this theme/topic: $customTopic."
        } else {
            "Choose fresh trending Gujarati daily topics."
        }
        val perfInstruction = if (!analyticsSummary.isNullOrBlank()) {
            "Optimize style using these analytics findings: $analyticsSummary."
        } else ""

        val prompt = """
            Create $safeCount original Gujarati Shayari Reels for YouTube Shorts (target duration: $safeDuration seconds).
            $categoryInstruction
            $moodInstruction
            $festivalInstruction
            $topicInstruction
            $perfInstruction
            For each reel, provide:
            - visualScenePrompt: a vivid, poetic English vertical 9:16 watercolor background art prompt matching the exact symbols/metaphors in that Shayari (soft light cream/pastel center for readable dark ink Gujarati typography, zero text/letters).
            - hookLine: a gripping 3-6 word Gujarati opening hook that stops viewers scrolling.
            - titleVariations: 3 distinct A/B test YouTube Shorts titles (each under 85 chars with #Shorts).
            - bestPostingTime: best IST upload window (e.g., "07:30 PM – 09:00 PM IST") tailored to this mood/category.
            For a $safeDuration-second reel:
            - If 15s: write 2 crisp impactful Gujarati lines.
            - If 30s: write 4 deeply poetic Gujarati lines.
            - If 60s: write 6 rich rhythmic Gujarati lines with an unforgettable closing couplet.
            Always keep Shayari completely original and in clear Gujarati script.
        """.trimIndent()

        val jsonStr = streamJson(primaryBatchModel, fallbackBatchModel, prompt)
        require(jsonStr.isNotBlank()) { "AI returned an empty Shayari batch." }
        val root = JSONObject(jsonStr)
        val arr = root.getJSONArray("reels")

        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            val catId = obj.optString("categoryId", selectedCategory?.id ?: ShayariCategory.LOVE.id)
            val cat = ShayariCategory.fromId(catId)
            val resolvedMood = selectedMood ?: ShayariMood.fromId(obj.optString("moodId", ShayariMood.defaultFor(cat).id))
            val tagsArray = obj.optJSONArray("hashtags")
            val tags = buildList {
                extraHashtags.forEach { ext ->
                    val clean = ext.trim()
                    if (clean.isNotBlank()) add(if (clean.startsWith("#")) clean else "#$clean")
                }
                if (tagsArray != null) {
                    for (t in 0 until tagsArray.length()) {
                        val tag = tagsArray.optString(t).trim()
                        if (tag.isNotBlank()) add(if (tag.startsWith("#")) tag else "#$tag")
                    }
                }
                if (none { it.equals("#Shorts", ignoreCase = true) }) add("#Shorts")
                if (none { it.equals("#GujaratiShayari", ignoreCase = true) }) add("#GujaratiShayari")
            }.distinctBy { it.lowercase() }.take(12)

            val variationsArr = obj.optJSONArray("titleVariations")
            val titleVariations = buildList {
                if (variationsArr != null) {
                    for (v in 0 until variationsArr.length()) {
                        val tv = variationsArr.optString(v).trim()
                        if (tv.isNotBlank()) add(tv.take(120))
                    }
                }
            }.distinct().take(4)

            val primaryTitle = obj.getString("title").take(120)
            val finalVariations = if (titleVariations.isEmpty()) listOf(primaryTitle) else titleVariations
            val animKey = obj.optString("suggestedAnimation", TextAnimationStyle.FADE_STAGGER.key)
            val recommendedMusic = if (selectedMood != null) {
                MusicCatalog.byId(selectedMood.defaultMusicId)
            } else {
                MusicCatalog.recommendedFor(cat)
            }

            val reel = ReelItem(
                userId = userId,
                categoryId = cat.id,
                shayariText = obj.getString("shayariText").replace("\\n", "\n").trim(),
                title = primaryTitle,
                description = obj.getString("description").take(2500),
                hashtags = tags,
                trendingTopic = obj.optString("trendingTopic", cat.englishTitle).take(180),
                durationSec = safeDuration,
                backgroundTheme = if (selectedMood != null) selectedMood.defaultTheme.key else cat.defaultTheme.key,
                animationStyle = TextAnimationStyle.fromKey(animKey).key,
                musicTrackId = recommendedMusic.id,
                musicVolume = 0.75,
                watermarkText = watermarkHandle.ifBlank { "@mr_parmar_2007_" },
                subscribeOutro = true,
                moodId = resolvedMood.id,
                hookLine = obj.optString("hookLine", "").take(140),
                titleVariations = finalVariations,
                bestPostingTime = obj.optString("bestPostingTime", resolvedMood.recommendedBestTime).take(110),
                festivalTag = festivalTag.take(80),
                status = ReelStatus.PENDING_APPROVAL.name
            )
            val scenePrompt = obj.optString("visualScenePrompt", "").ifBlank { resolvedMood.artPrompt }
            GeneratedReelOutput(reel = reel, visualScenePrompt = scenePrompt)
        }
    }

    suspend fun generateMoodBackgroundImage(
        mood: ShayariMood,
        customDetail: String = "",
        shayariText: String = "",
        visualScenePrompt: String = ""
    ): Bitmap? {
        val baseArt = visualScenePrompt.ifBlank { mood.artPrompt }
        val shayariHint = if (shayariText.isNotBlank()) {
            "Inspired by the poetic feeling and imagery of this Gujarati Shayari: \"$shayariText\"."
        } else ""
        val detailLine = if (customDetail.isNotBlank()) "Theme detail: $customDetail." else ""
        val prompt = "$baseArt. $detailLine $shayariHint Ensure vertical 9:16 portrait framing, soft light cream/pastel open center so dark ink Gujarati typography remains razor-sharp and readable, zero text, zero letters, zero watermarks."
        return withTimeout(60_000L) {
            val response = moodImageModel.generateContent(prompt)
            response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
        }
    }

    data class AnalyticsInsightResult(
        val summary: String,
        val winningCategoryId: String,
        val nextPromptRecommendation: String,
        val optimalDurationSec: Int,
        val bestPostingWindow: String
    )

    suspend fun analyzePerformanceAndRecommend(publishedReels: List<ReelItem>): AnalyticsInsightResult {
        val metricsSummary = if (publishedReels.isEmpty()) {
            "No published YouTube Shorts yet. Provide a starter content strategy and best IST posting window for Gujarati Shayari Shorts on @mr_parmar_2007-ch."
        } else {
            publishedReels.take(15).joinToString("\n") { r ->
                "- Category: ${r.categoryId}, Mood: ${r.moodId}, Duration: ${r.durationSec}s, Views: ${r.viewsCount}, Likes: ${r.likesCount}, Comments: ${r.commentsCount}, WatchTimeMin: ${r.watchTimeMinutes}, Retention%: ${r.avgRetentionPercent}, Topic: ${r.trendingTopic}"
            }
        }
        val prompt = """
            Analyze the performance data below for Gujarati Shayari YouTube Shorts on @mr_parmar_2007-ch.
            Identify which categories, emotional moods, durations, and IST posting time windows drive stronger watch time, retention, and engagement.
            Never promise guaranteed viral results; give honest data-grounded creative optimization advice.
            Data:
            $metricsSummary
        """.trimIndent()

        val jsonStr = streamJson(primaryInsightModel, fallbackInsightModel, prompt)
        require(jsonStr.isNotBlank()) { "AI returned an empty analytics summary." }
        val root = JSONObject(jsonStr)
        val dur = root.optInt("optimalDurationSec", 30)
        return AnalyticsInsightResult(
            summary = root.getString("summary"),
            winningCategoryId = root.getString("winningCategoryId"),
            nextPromptRecommendation = root.getString("nextPromptRecommendation"),
            optimalDurationSec = if (dur in listOf(15, 30, 60)) dur else 30,
            bestPostingWindow = root.optString("bestPostingWindow", "07:30 PM – 09:00 PM IST")
        )
    }
}
