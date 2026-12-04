package com.example.youtube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class YouTubeChannelInfo(
    val channelId: String,
    val title: String,
    val customUrl: String,
    val subscriberCount: Long,
    val viewCount: Long,
    val videoCount: Long
)

data class YouTubeVideoStats(
    val videoId: String,
    val views: Long,
    val likes: Long,
    val comments: Long,
    val watchTimeMinutes: Double,
    val avgRetentionPercent: Double
)

class YouTubeApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val videoMediaType = "video/mp4".toMediaType()

    suspend fun fetchMyChannel(accessToken: String): Result<YouTubeChannelInfo> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&mine=true")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(extractApiError(body, resp.code)))
                }
                val root = JSONObject(body)
                val items = root.optJSONArray("items")
                if (items == null || items.length() == 0) {
                    return@withContext Result.failure(IllegalStateException("No YouTube channel found on this Google account."))
                }
                val ch = items.getJSONObject(0)
                val snippet = ch.getJSONObject("snippet")
                val stats = ch.getJSONObject("statistics")
                Result.success(
                    YouTubeChannelInfo(
                        channelId = ch.getString("id"),
                        title = snippet.optString("title", "@mr_parmar_2007-ch"),
                        customUrl = snippet.optString("customUrl", "@mr_parmar_2007-ch"),
                        subscriberCount = stats.optString("subscriberCount", "0").toLongOrNull() ?: 0L,
                        viewCount = stats.optString("viewCount", "0").toLongOrNull() ?: 0L,
                        videoCount = stats.optString("videoCount", "0").toLongOrNull() ?: 0L
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadShortResumable(
        accessToken: String,
        videoFile: File,
        title: String,
        description: String,
        hashtags: List<String>,
        scheduledPublishAtIso: String?,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            require(videoFile.exists() && videoFile.length() > 0L) {
                "Rendered MP4 file is missing or empty. Please render the video first."
            }

            val cleanTags = hashtags.map { it.removePrefix("#").trim() }.filter { it.isNotBlank() }.distinct()
            val fullDescription = buildString {
                append(description.trim())
                if (hashtags.isNotEmpty()) {
                    append("\n\n")
                    append(hashtags.joinToString(" "))
                }
            }.take(4500)

            val snippetJson = JSONObject().apply {
                put("title", title.take(100))
                put("description", fullDescription)
                put("tags", JSONArray(cleanTags))
                put("categoryId", "22")
            }

            val statusJson = JSONObject().apply {
                if (!scheduledPublishAtIso.isNullOrBlank()) {
                    put("privacyStatus", "private")
                    put("publishAt", scheduledPublishAtIso)
                } else {
                    put("privacyStatus", "public")
                }
                put("selfDeclaredMadeForKids", false)
            }

            val metadataJson = JSONObject().apply {
                put("snippet", snippetJson)
                put("status", statusJson)
            }

            val initReq = Request.Builder()
                .url("https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status")
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("X-Upload-Content-Length", videoFile.length().toString())
                .addHeader("X-Upload-Content-Type", "video/mp4")
                .post(metadataJson.toString().toRequestBody(jsonMediaType))
                .build()

            val uploadUrl = client.newCall(initReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(extractApiError(body, resp.code)))
                }
                resp.header("Location")
                    ?: return@withContext Result.failure(IllegalStateException("YouTube resumable upload did not return a Location URL."))
            }

            val totalBytes = videoFile.length().coerceAtLeast(1L)
            val streamingBody = object : RequestBody() {
                override fun contentType() = videoMediaType
                override fun contentLength() = totalBytes
                override fun writeTo(sink: BufferedSink) {
                    val buffer = ByteArray(16 * 1024)
                    var uploaded = 0L
                    videoFile.inputStream().use { input ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            sink.write(buffer, 0, read)
                            uploaded += read
                            onProgress((uploaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.98f))
                        }
                    }
                }
            }

            val uploadReq = Request.Builder()
                .url(uploadUrl)
                .put(streamingBody)
                .build()

            client.newCall(uploadReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(extractApiError(body, resp.code)))
                }
                val json = JSONObject(body)
                val videoId = json.optString("id")
                if (videoId.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Upload succeeded without returning a YouTube video ID."))
                }
                onProgress(1f)
                Result.success(videoId)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchVideoAnalytics(
        accessToken: String,
        videoIds: List<String>
    ): Result<Map<String, YouTubeVideoStats>> = withContext(Dispatchers.IO) {
        try {
            if (videoIds.isEmpty()) return@withContext Result.success(emptyMap())
            val joinedIds = videoIds.take(40).joinToString(",")
            val statsReq = Request.Builder()
                .url("https://www.googleapis.com/youtube/v3/videos?part=statistics&id=$joinedIds")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val resultMap = mutableMapOf<String, YouTubeVideoStats>()
            client.newCall(statsReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(extractApiError(body, resp.code)))
                }
                val items = JSONObject(body).optJSONArray("items") ?: JSONArray()
                for (i in 0 until items.length()) {
                    val obj = items.getJSONObject(i)
                    val id = obj.getString("id")
                    val st = obj.optJSONObject("statistics") ?: JSONObject()
                    resultMap[id] = YouTubeVideoStats(
                        videoId = id,
                        views = st.optString("viewCount", "0").toLongOrNull() ?: 0L,
                        likes = st.optString("likeCount", "0").toLongOrNull() ?: 0L,
                        comments = st.optString("commentCount", "0").toLongOrNull() ?: 0L,
                        watchTimeMinutes = 0.0,
                        avgRetentionPercent = 0.0
                    )
                }
            }

            // Enrich with YouTube Analytics API v2 (watch time & audience retention)
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val endDate = dateFmt.format(Date())
            val startDate = dateFmt.format(Date(System.currentTimeMillis() - 90L * 24 * 60 * 60 * 1000))
            val analyticsUrl =
                "https://youtubeanalytics.googleapis.com/v2/reports" +
                    "?ids=channel==MINE" +
                    "&startDate=$startDate" +
                    "&endDate=$endDate" +
                    "&metrics=views,estimatedMinutesWatched,averageViewPercentage,likes,comments" +
                    "&dimensions=video" +
                    "&filters=video==$joinedIds"

            val analyticsReq = Request.Builder()
                .url(analyticsUrl)
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            runCatching {
                client.newCall(analyticsReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val rows = JSONObject(resp.body?.string().orEmpty()).optJSONArray("rows") ?: JSONArray()
                        for (i in 0 until rows.length()) {
                            val row = rows.getJSONArray(i)
                            val vid = row.optString(0)
                            val existing = resultMap[vid] ?: continue
                            val views = row.optLong(1, existing.views).coerceAtLeast(existing.views)
                            val watchMin = row.optDouble(2, 0.0)
                            val retentionPct = row.optDouble(3, 0.0)
                            val likes = row.optLong(4, existing.likes).coerceAtLeast(existing.likes)
                            val comments = row.optLong(5, existing.comments).coerceAtLeast(existing.comments)
                            resultMap[vid] = existing.copy(
                                views = views,
                                likes = likes,
                                comments = comments,
                                watchTimeMinutes = watchMin,
                                avgRetentionPercent = retentionPct
                            )
                        }
                    }
                }
            }

            Result.success(resultMap)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractApiError(body: String, httpCode: Int): String {
        return try {
            val err = JSONObject(body).optJSONObject("error")
            val msg = err?.optString("message").orEmpty()
            if (msg.isNotBlank()) "YouTube API ($httpCode): $msg" else "YouTube API failed with HTTP $httpCode"
        } catch (_: Exception) {
            "YouTube API failed with HTTP $httpCode"
        }
    }
}
