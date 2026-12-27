package com.example.data.extractor

import android.content.Context
import org.json.JSONObject

/**
 * Remembers the last working stream link per title using a query-string-stripped URL key
 * so expiring presigned tokens don't break repeat-watch promotion.
 * TTL: 30 days.
 */
object LastWorkingSourceStore {

    private const val PREFS_NAME = "maqi_last_working_source"
    private const val TTL_MS = 30L * 24L * 60L * 60L * 1000L

    fun urlKeyOf(url: String): String = url.substringBefore("?").trim()

    private fun prefKey(mediaType: String, tmdbId: Int): String = "${mediaType.lowercase()}:$tmdbId"

    fun remember(context: Context, isMovie: Boolean, tmdbId: Int, url: String) {
        if (tmdbId <= 0 || url.isBlank()) return
        val key = urlKeyOf(url)
        if (!key.startsWith("http")) return
        try {
            val payload = JSONObject()
                .put("urlKey", key)
                .put("at", System.currentTimeMillis())
                .toString()
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(prefKey(if (isMovie) "movie" else "tv", tmdbId), payload)
                .apply()
        } catch (_: Exception) {
        }
    }

    fun get(context: Context, isMovie: Boolean, tmdbId: Int): String? {
        if (tmdbId <= 0) return null
        return try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val key = prefKey(if (isMovie) "movie" else "tv", tmdbId)
            val raw = prefs.getString(key, null) ?: return null
            val obj = JSONObject(raw)
            val at = obj.optLong("at", 0L)
            if (System.currentTimeMillis() - at > TTL_MS) {
                prefs.edit().remove(key).apply()
                return null
            }
            obj.optString("urlKey").takeIf { it.startsWith("http") }
        } catch (_: Exception) {
            null
        }
    }
}
