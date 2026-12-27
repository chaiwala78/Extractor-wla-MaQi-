package com.example.data.api

import android.content.Context
import android.content.SharedPreferences

/**
 * Configuration for the Anime Cloudflare Worker backend proxy & API layer.
 * Strictly routes through the user's dedicated Cloudflare Worker.
 */
object AnimeCatalogConfig {

    private const val PREFS_NAME = "anime_catalog_config_prefs_v6"
    private const val KEY_WORKER_URL = "anime_worker_custom_url"

    /**
     * Dedicated Cloudflare Worker endpoints for Anime catalog (Primary + Multi-Account Backup).
     * All anime data strictly routes through these stealth edge nodes.
     */
    val DEFAULT_WORKER_ENDPOINT: String get() = com.example.data.security.AppSecurityUtil.getAnimeWorkerEndpoint()
    val BACKUP_WORKER_ENDPOINT: String get() = com.example.data.security.AppSecurityUtil.getAnimeWorkerBackupEndpoint()
    val WORKER_BASE_URL: String get() = com.example.data.security.AppSecurityUtil.getAnimeWorkerBaseUrl()

    fun getWorkerEndpoint(context: Context): String {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_WORKER_URL, DEFAULT_WORKER_ENDPOINT) ?: DEFAULT_WORKER_ENDPOINT
    }

    fun getWorkerEndpoints(context: Context): List<String> {
        val primary = getWorkerEndpoint(context)
        val backup = BACKUP_WORKER_ENDPOINT
        return listOf(primary, backup).filter { it.isNotBlank() }.distinct()
    }

    fun setWorkerEndpoint(context: Context, url: String) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_WORKER_URL, url.trim()).apply()
    }
}
