package com.example.data.extractor

import com.example.data.api.ResilientDns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Community-sourced Intro / Recap / Outro timestamp detection via api.introdb.app.
 * Uses IMDb ID + Season + Episode and enforces confidence >= 0.7.
 */
object IntroDbClient {

    private const val API_BASE = "https://api.introdb.app"
    private const val CONFIDENCE_THRESHOLD = 0.7
    private const val LEAD_IN_MS = 3_000L
    private const val LEAD_OUT_MS = 3_000L

    data class IntroSegment(
        val startMs: Long,
        val endMs: Long,
        val confidence: Double,
        val submissionCount: Int
    ) {
        fun toRangePair(): Pair<Long, Long> = Pair(
            (startMs - LEAD_IN_MS).coerceAtLeast(0L),
            endMs + LEAD_OUT_MS
        )
    }

    data class EpisodeSkipSegments(
        val intro: IntroSegment? = null,
        val recap: IntroSegment? = null,
        val outro: IntroSegment? = null
    )

    private val cache = ConcurrentHashMap<String, EpisodeSkipSegments>()
    private val emptySentinel = EpisodeSkipSegments()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun fetchSegments(
        imdbId: String,
        season: Int,
        episode: Int
    ): EpisodeSkipSegments? = withContext(Dispatchers.IO) {
        val cleanImdb = imdbId.trim()
        if (!cleanImdb.startsWith("tt") || season <= 0 || episode <= 0) return@withContext null

        val key = "${cleanImdb}_s${season}e${episode}"
        cache[key]?.let { cached ->
            return@withContext if (cached === emptySentinel) null else cached
        }

        try {
            val url = "$API_BASE/segments?imdb_id=$cleanImdb&season=$season&episode=$episode"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()

            val bodyStr = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    if (resp.code == 404) cache[key] = emptySentinel
                    return@withContext null
                }
                resp.body?.string().orEmpty()
            }
            if (!bodyStr.trimStart().startsWith("{")) return@withContext null

            val json = JSONObject(bodyStr)
            val parsed = EpisodeSkipSegments(
                intro = parseSegment(json.optJSONObject("intro")),
                recap = parseSegment(json.optJSONObject("recap")),
                outro = parseSegment(json.optJSONObject("outro"))
            )
            if (parsed.intro == null && parsed.recap == null && parsed.outro == null) {
                cache[key] = emptySentinel
                null
            } else {
                cache[key] = parsed
                parsed
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseSegment(obj: JSONObject?): IntroSegment? {
        if (obj == null) return null
        val confidence = obj.optDouble("confidence", 0.0)
        if (confidence < CONFIDENCE_THRESHOLD) return null

        val startMs = obj.optLong("start_ms", -1L).takeIf { it >= 0L }
            ?: (obj.optDouble("start_sec", -1.0) * 1000.0).toLong().takeIf { it >= 0L }
            ?: return null
        val endMs = obj.optLong("end_ms", -1L).takeIf { it > startMs }
            ?: (obj.optDouble("end_sec", -1.0) * 1000.0).toLong().takeIf { it > startMs }
            ?: return null

        return IntroSegment(
            startMs = startMs,
            endMs = endMs,
            confidence = confidence,
            submissionCount = obj.optInt("submission_count", 0)
        )
    }
}
