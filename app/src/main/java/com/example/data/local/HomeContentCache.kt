package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.model.Anime
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Data bundle representing the cached Home Screen content:
 * - Trending Home items
 * - Popular Movies
 * - Dynamic Home Categories (e.g. Popular Webseries, Netflix Hits, Action, Drama, etc.)
 */
@JsonClass(generateAdapter = true)
data class HomeCachedData(
    val trendingHome: List<Anime> = emptyList(),
    val popularMovies: List<Anime> = emptyList(),
    val homeCategories: Map<String, List<Anime>> = emptyMap(),
    val heroItems: List<Anime> = emptyList(),
    val iconicCollections: List<com.example.data.api.CuratedCollection> = emptyList(),
    val cacheVersion: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * High-performance, offline-first persistent disk cache for the Home Screen.
 * Stores GZIP-compressed JSON in internal app filesDir.
 * Survives app kill / OS restarts, allowing 0-millisecond instant load times on reopen.
 */
class HomeContentCache private constructor(private val context: Context) {

    companion object {
        private const val TAG = "HomeContentCache"
        private const val CACHE_FILE_NAME = "home_content_cache_v2.json.gz"
        private const val PREFS_NAME = "home_content_cache_meta"
        private const val KEY_LAST_FETCH_TIME = "last_home_fetch_time"

        // Consider cache fresh for 2 hours before background refresh is recommended
        const val CACHE_FRESHNESS_DURATION_MS = 2 * 60 * 60 * 1000L // 2 Hours

        @Volatile
        private var INSTANCE: HomeContentCache? = null

        fun getInstance(context: Context): HomeContentCache {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: HomeContentCache(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(HomeCachedData::class.java)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val diskMutex = Mutex()

    @Volatile
    private var memoryCache: HomeCachedData? = null

    fun hasMemoryCache(): Boolean {
        val cached = memoryCache
        return cached != null && (cached.trendingHome.isNotEmpty() || cached.homeCategories.isNotEmpty())
    }

    fun getMemoryCache(): HomeCachedData? = memoryCache

    fun hasDiskCache(): Boolean {
        val file = File(context.filesDir, CACHE_FILE_NAME)
        return file.exists() && file.length() > 50
    }

    fun hasAssetSeed(): Boolean {
        return try {
            context.assets.open("seed_home_content.json").close()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun hasCache(): Boolean = hasMemoryCache() || hasDiskCache() || hasAssetSeed()

    fun isCacheStale(): Boolean {
        val lastFetch = prefs.getLong(KEY_LAST_FETCH_TIME, 0L)
        val now = System.currentTimeMillis()
        return (now - lastFetch) > CACHE_FRESHNESS_DURATION_MS
    }

    /**
     * Loads the cached Home Screen content from memory or persistent GZIP disk cache.
     * Guaranteed safe on Dispatchers.IO.
     */
    suspend fun loadFromDisk(): HomeCachedData? = withContext(Dispatchers.IO) {
        diskMutex.withLock {
            memoryCache?.let { return@withLock it }

            val file = File(context.filesDir, CACHE_FILE_NAME)
            if (file.exists() && file.length() > 50) {
                try {
                    val startTime = System.currentTimeMillis()
                    val cachedData: HomeCachedData? = FileInputStream(file).use { fis ->
                        GZIPInputStream(fis).use { gis ->
                            InputStreamReader(gis, Charsets.UTF_8).use { reader ->
                                val jsonString = reader.readText()
                                adapter.fromJson(jsonString)
                            }
                        }
                    }

                    if (cachedData != null && (cachedData.trendingHome.isNotEmpty() || cachedData.homeCategories.isNotEmpty())) {
                        memoryCache = cachedData
                        val elapsed = System.currentTimeMillis() - startTime
                        Log.d(TAG, "Loaded home content cache from disk in ${elapsed}ms (${cachedData.trendingHome.size} trending, ${cachedData.homeCategories.size} categories)")
                        return@withLock cachedData
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed reading home content cache from disk", e)
                }
            }

            // Fallback bundled initial seed from assets is disabled per user request so data strictly comes from Cloudflare Worker
            return@withLock null
        }
    }

    /**
     * Saves home screen data into persistent GZIP disk cache atomically.
     */
    suspend fun saveToDisk(data: HomeCachedData) = withContext(Dispatchers.IO) {
        if (data.trendingHome.isEmpty() && data.homeCategories.isEmpty()) return@withContext

        diskMutex.withLock {
            try {
                val startTime = System.currentTimeMillis()
                memoryCache = data

                val tempFile = File(context.filesDir, "$CACHE_FILE_NAME.tmp")
                val targetFile = File(context.filesDir, CACHE_FILE_NAME)

                val jsonString = adapter.toJson(data)

                FileOutputStream(tempFile).use { fos ->
                    GZIPOutputStream(fos).use { gzos ->
                        OutputStreamWriter(gzos, Charsets.UTF_8).use { writer ->
                            writer.write(jsonString)
                            writer.flush()
                        }
                    }
                }

                // Atomic rename
                if (tempFile.exists()) {
                    if (targetFile.exists()) targetFile.delete()
                    val renamed = tempFile.renameTo(targetFile)
                    if (!renamed) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }
                }

                prefs.edit()
                    .putLong(KEY_LAST_FETCH_TIME, System.currentTimeMillis())
                    .apply()

                val elapsed = System.currentTimeMillis() - startTime
                Log.d(TAG, "Persisted home content cache to disk in ${elapsed}ms (${targetFile.length() / 1024} KB)")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist home content cache", e)
            }
        }
    }

    fun clearCache() {
        memoryCache = null
        try {
            val file = File(context.filesDir, CACHE_FILE_NAME)
            if (file.exists()) file.delete()
            prefs.edit().clear().apply()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear home cache", e)
        }
    }
}
