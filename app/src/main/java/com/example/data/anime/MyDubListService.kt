package com.example.data.anime

import android.content.Context
import android.util.Log
import com.example.data.api.ResilientDns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Fetches and caches verified Hindi-dubbed MyAnimeList IDs from MyDubList (CC BY 4.0).
 * Primary: https://data.mydublist.com/dubs/confidence/low/dubbed_hindi.json
 * Fallback: https://raw.githubusercontent.com/Joelis57/MyDubList/main/dubs/confidence/low/dubbed_hindi.json
 *
 * Uses SharedPreferences (24h TTL) + in-memory cache + safe offline fallback list.
 * ZERO TMDB calls.
 */
object MyDubListService {
    private const val TAG = "MyDubListService"
    private const val PREFS_NAME = "mydublist_hindi_cache_prefs"
    private const val KEY_IDS_CSV = "hindi_mal_ids_csv"
    private const val KEY_UPDATED_AT = "hindi_mal_ids_updated_at"
    private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L

    private val ENDPOINTS = listOf(
        "https://data.mydublist.com/dubs/confidence/low/dubbed_hindi.json",
        "https://raw.githubusercontent.com/Joelis57/MyDubList/main/dubs/confidence/low/dubbed_hindi.json"
    )

    val FALLBACK_HINDI_MAL_IDS: List<Int> = listOf(
        52299, 40748, 38000, 20, 50265,
        11061, 30276, 32281, 44511, 33486,
        11757, 24833, 5114, 1535, 16498,
        21, 1735, 37430, 39535, 31964
    )

    private val fetchMutex = Mutex()

    @Volatile
    private var memoryIds: List<Int>? = null

    @Volatile
    private var memoryTimestampMs: Long = 0L

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Returns verified Hindi-dubbed MAL IDs using memory cache -> SharedPreferences (24h TTL) -> network -> fallback.
     */
    suspend fun getHindiMalIds(context: Context, forceRefresh: Boolean = false): List<Int> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val mem = memoryIds
        if (!forceRefresh && !mem.isNullOrEmpty() && (now - memoryTimestampMs) < CACHE_TTL_MS) {
            return@withContext mem
        }

        fetchMutex.withLock {
            val freshNow = System.currentTimeMillis()
            val memInside = memoryIds
            if (!forceRefresh && !memInside.isNullOrEmpty() && (freshNow - memoryTimestampMs) < CACHE_TTL_MS) {
                return@withLock memInside
            }

            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cachedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
            val cachedIds = parseCsv(prefs.getString(KEY_IDS_CSV, null))

            if (!forceRefresh && cachedIds.isNotEmpty() && (freshNow - cachedAt) < CACHE_TTL_MS) {
                memoryIds = cachedIds
                memoryTimestampMs = cachedAt
                return@withLock cachedIds
            }

            // Try network endpoints
            val fetched = fetchFromNetwork()
            if (fetched.isNotEmpty()) {
                val ts = System.currentTimeMillis()
                memoryIds = fetched
                memoryTimestampMs = ts
                prefs.edit()
                    .putString(KEY_IDS_CSV, fetched.joinToString(","))
                    .putLong(KEY_UPDATED_AT, ts)
                    .apply()
                Log.i(TAG, "Loaded ${fetched.size} verified Hindi MAL IDs from MyDubList")
                return@withLock fetched
            }

            // Fallback to stale cached IDs if available
            if (cachedIds.isNotEmpty()) {
                memoryIds = cachedIds
                memoryTimestampMs = cachedAt
                Log.w(TAG, "Network failed; reusing ${cachedIds.size} cached Hindi MAL IDs")
                return@withLock cachedIds
            }

            // Safe offline fallback list on cold launch without network
            Log.w(TAG, "Offline cold launch; using ${FALLBACK_HINDI_MAL_IDS.size} fallback Hindi MAL IDs")
            memoryIds = FALLBACK_HINDI_MAL_IDS
            memoryTimestampMs = 0L // Retry on next refresh
            FALLBACK_HINDI_MAL_IDS
        }
    }

    /**
     * Quick synchronous access to currently cached or fallback Hindi MAL IDs without blocking.
     */
    fun peekCachedIds(context: Context? = null): List<Int> {
        memoryIds?.takeIf { it.isNotEmpty() }?.let { return it }
        if (context != null) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val parsed = parseCsv(prefs.getString(KEY_IDS_CSV, null))
            if (parsed.isNotEmpty()) {
                memoryIds = parsed
                memoryTimestampMs = prefs.getLong(KEY_UPDATED_AT, 0L)
                return parsed
            }
        }
        return FALLBACK_HINDI_MAL_IDS
    }

    private fun fetchFromNetwork(): List<Int> {
        for (endpoint in ENDPOINTS) {
            try {
                val req = Request.Builder()
                    .url(endpoint)
                    .get()
                    .header("User-Agent", "MaQi-Android/1.0")
                    .header("Accept", "application/json")
                    .build()

                val body = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        Log.w(TAG, "MyDubList endpoint $endpoint returned HTTP ${resp.code}")
                        return@use null
                    }
                    resp.body?.string()
                } ?: continue

                val parsed = parseDubbedIds(body)
                if (parsed.isNotEmpty()) return parsed
            } catch (e: Exception) {
                Log.w(TAG, "Failed fetching MyDubList from $endpoint: ${e.message}")
            }
        }
        return emptyList()
    }

    internal fun parseDubbedIds(jsonText: String): List<Int> {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) return emptyList()
        return try {
            val arr: JSONArray? = when {
                trimmed.startsWith("{") -> JSONObject(trimmed).optJSONArray("dubbed")
                trimmed.startsWith("[") -> JSONArray(trimmed)
                else -> null
            }
            if (arr == null) return emptyList()
            val out = ArrayList<Int>(arr.length())
            val seen = HashSet<Int>(arr.length())
            for (i in 0 until arr.length()) {
                val id = arr.optInt(i, -1)
                if (id > 0 && seen.add(id)) {
                    out.add(id)
                }
            }
            out
        } catch (e: Exception) {
            Log.w(TAG, "Error parsing MyDubList JSON: ${e.message}")
            emptyList()
        }
    }

    private fun parseCsv(csv: String?): List<Int> {
        if (csv.isNullOrBlank()) return emptyList()
        return csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it > 0 }
            .distinct()
    }
}
