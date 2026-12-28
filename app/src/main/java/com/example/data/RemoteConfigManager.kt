package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Data model for Remote Config parameters in MaQi.
 */
data class RemoteConfigData(
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "MaQi is currently undergoing scheduled maintenance. Please check back shortly!",
    val forceUpdate: Boolean = false,
    val minimumAppVersion: String = "1.0",
    val updateUrl: String = "https://maqiii.web.app",
    val announcementEnabled: Boolean = false,
    val announcementTitle: String = "",
    val announcementMessage: String = "",
    val announcementId: String = "",
    val isUpdateRequired: Boolean = false,
    val currentVersionName: String = BuildConfig.VERSION_NAME,
    val isAnnouncementDismissed: Boolean = false,
    val isChecking: Boolean = false,
    // Feature Kill Switches
    val featureDownloaderEnabled: Boolean = true,
    val featureAnimeEnabled: Boolean = true,
    val featureWatchlistSyncEnabled: Boolean = true,
    val featureSupportBannerEnabled: Boolean = false,
    val supportBannerText: String = "",
    val supportBannerUrl: String = ""
)

/**
 * Centralized Firebase Remote Config Manager.
 * Safely fetches, activates, and falls back to defaults without blocking app startup.
 */
object RemoteConfigManager {
    private const val TAG = "RemoteConfigManager"
    private const val PREFS_NAME = "maqi_remote_config_prefs"
    private const val PREF_DISMISSED_ANNOUNCEMENT_PREFIX = "dismissed_announcement_"
    private const val PREF_LAST_FS_GLOBAL_FETCH_MS = "last_fs_global_config_ms"
    private const val PREF_CACHED_FS_GLOBAL_JSON = "cached_fs_global_config_json"
    private const val FS_GLOBAL_FETCH_INTERVAL_MS = 6L * 60 * 60 * 1000L

    // Remote Config Parameter Keys
    const val KEY_MAINTENANCE_MODE = "maintenance_mode"
    const val KEY_MAINTENANCE_MESSAGE = "maintenance_message"
    const val KEY_FORCE_UPDATE = "force_update"
    const val KEY_MINIMUM_APP_VERSION = "minimum_app_version"
    const val KEY_UPDATE_URL = "update_url"
    const val KEY_ANNOUNCEMENT_ENABLED = "announcement_enabled"
    const val KEY_ANNOUNCEMENT_TITLE = "announcement_title"
    const val KEY_ANNOUNCEMENT_MESSAGE = "announcement_message"
    const val KEY_ANNOUNCEMENT_ID = "announcement_id"

    // Feature Kill Switches & Social Links
    const val KEY_FEATURE_DOWNLOADER = "feature_downloader_enabled"
    const val KEY_FEATURE_ANIME = "feature_anime_enabled"
    const val KEY_FEATURE_WATCHLIST_SYNC = "feature_watchlist_sync_enabled"
    const val KEY_FEATURE_SUPPORT_BANNER = "feature_support_banner_enabled"
    const val KEY_SUPPORT_BANNER_TEXT = "support_banner_text"
    const val KEY_SUPPORT_BANNER_URL = "support_banner_url"
    const val KEY_SHARE_MESSAGE = "share_message"
    const val KEY_TELEGRAM_URL = "telegram_url"
    const val KEY_INSTAGRAM_URL = "instagram_url"
    const val KEY_SUPPORT_URL = "support_url"

    // In-app default values
    private val DEFAULTS = mapOf(
        KEY_MAINTENANCE_MODE to false,
        KEY_MAINTENANCE_MESSAGE to "MaQi is currently undergoing scheduled maintenance. Please check back shortly!",
        KEY_FORCE_UPDATE to false,
        KEY_MINIMUM_APP_VERSION to "1.0",
        KEY_UPDATE_URL to "https://maqiii.web.app",
        KEY_ANNOUNCEMENT_ENABLED to false,
        KEY_ANNOUNCEMENT_TITLE to "",
        KEY_ANNOUNCEMENT_MESSAGE to "",
        KEY_ANNOUNCEMENT_ID to "",
        KEY_FEATURE_DOWNLOADER to true,
        KEY_FEATURE_ANIME to true,
        KEY_FEATURE_WATCHLIST_SYNC to true,
        KEY_FEATURE_SUPPORT_BANNER to false,
        KEY_SUPPORT_BANNER_TEXT to "",
        KEY_SUPPORT_BANNER_URL to ""
    )

    private val _configState = MutableStateFlow(RemoteConfigData())
    val configState: StateFlow<RemoteConfigData> = _configState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var appContext: Context? = null

    /**
     * Initializes Remote Config and syncs Firestore `app_config/global` using a 6-hour cached one-shot read
     * instead of a permanent real-time listener (protects Spark free-tier reads & concurrent connections at 10k+ DAU).
     */
    fun init(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        val currentVersion = getInstalledVersionName(appCtx)
        _configState.value = _configState.value.copy(currentVersionName = currentVersion)
        applyCachedFirestoreGlobalConfig(appCtx)
        fetchAndActivate(appCtx, forceRefresh = false)
        fetchFirestoreGlobalConfigIfStale(appCtx, forceRefresh = false)
    }

    private fun applyCachedFirestoreGlobalConfig(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cachedJson = prefs.getString(PREF_CACHED_FS_GLOBAL_JSON, null) ?: return
            val obj = org.json.JSONObject(cachedJson)
            applyGlobalConfigFields(
                context = context,
                maint = if (obj.has(KEY_MAINTENANCE_MODE)) obj.optBoolean(KEY_MAINTENANCE_MODE) else null,
                maintMsg = obj.optString(KEY_MAINTENANCE_MESSAGE).takeIf { it.isNotBlank() },
                forceUp = if (obj.has(KEY_FORCE_UPDATE)) obj.optBoolean(KEY_FORCE_UPDATE) else null,
                minVer = obj.optString(KEY_MINIMUM_APP_VERSION).takeIf { it.isNotBlank() },
                upUrl = obj.optString(KEY_UPDATE_URL).takeIf { it.isNotBlank() },
                shareUrl = obj.optString("share_url").takeIf { it.isNotBlank() },
                annEnabled = if (obj.has(KEY_ANNOUNCEMENT_ENABLED)) obj.optBoolean(KEY_ANNOUNCEMENT_ENABLED) else null,
                annTitle = obj.optString(KEY_ANNOUNCEMENT_TITLE).takeIf { it.isNotBlank() },
                annMsg = obj.optString(KEY_ANNOUNCEMENT_MESSAGE).takeIf { it.isNotBlank() },
                annId = obj.optString(KEY_ANNOUNCEMENT_ID).takeIf { it.isNotBlank() },
                featureDownloader = if (obj.has(KEY_FEATURE_DOWNLOADER)) obj.optBoolean(KEY_FEATURE_DOWNLOADER) else null,
                featureAnime = if (obj.has(KEY_FEATURE_ANIME)) obj.optBoolean(KEY_FEATURE_ANIME) else null,
                featureWatchlistSync = if (obj.has(KEY_FEATURE_WATCHLIST_SYNC)) obj.optBoolean(KEY_FEATURE_WATCHLIST_SYNC) else null,
                featureSupportBanner = if (obj.has(KEY_FEATURE_SUPPORT_BANNER)) obj.optBoolean(KEY_FEATURE_SUPPORT_BANNER) else null,
                supportBannerText = obj.optString(KEY_SUPPORT_BANNER_TEXT).takeIf { it.isNotBlank() },
                supportBannerUrl = obj.optString(KEY_SUPPORT_BANNER_URL).takeIf { it.isNotBlank() },
                shareMessage = obj.optString(KEY_SHARE_MESSAGE).takeIf { it.isNotBlank() },
                telegramUrl = obj.optString(KEY_TELEGRAM_URL).takeIf { it.isNotBlank() },
                instagramUrl = obj.optString(KEY_INSTAGRAM_URL).takeIf { it.isNotBlank() },
                supportUrl = obj.optString(KEY_SUPPORT_URL).takeIf { it.isNotBlank() }
            )
        } catch (_: Exception) {}
    }

    private fun fetchFirestoreGlobalConfigIfStale(context: Context, forceRefresh: Boolean = false) {
        scope.launch {
            try {
                if (FirebaseApp.getApps(context).isEmpty()) return@launch
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                val lastFetch = prefs.getLong(PREF_LAST_FS_GLOBAL_FETCH_MS, 0L)
                if (!forceRefresh && (now - lastFetch) < FS_GLOBAL_FETCH_INTERVAL_MS) return@launch

                val snap = FirebaseFirestore.getInstance()
                    .collection("app_config")
                    .document("global")
                    .get()
                    .await()

                prefs.edit().putLong(PREF_LAST_FS_GLOBAL_FETCH_MS, now).apply()
                if (snap == null || !snap.exists()) return@launch

                val maint = snap.getBoolean(KEY_MAINTENANCE_MODE)
                    ?: snap.getString(KEY_MAINTENANCE_MODE)?.toBooleanStrictOrNull()
                val maintMsg = snap.getString(KEY_MAINTENANCE_MESSAGE)
                val forceUp = snap.getBoolean(KEY_FORCE_UPDATE)
                    ?: snap.getString(KEY_FORCE_UPDATE)?.toBooleanStrictOrNull()
                val minVer = snap.getString(KEY_MINIMUM_APP_VERSION)
                val upUrl = snap.getString(KEY_UPDATE_URL)
                val shareUrl = snap.getString("share_url") ?: snap.getString("shareUrl")
                val annEnabled = snap.getBoolean(KEY_ANNOUNCEMENT_ENABLED)
                    ?: snap.getString(KEY_ANNOUNCEMENT_ENABLED)?.toBooleanStrictOrNull()
                val annTitle = snap.getString(KEY_ANNOUNCEMENT_TITLE)
                val annMsg = snap.getString(KEY_ANNOUNCEMENT_MESSAGE)
                val annId = snap.getString(KEY_ANNOUNCEMENT_ID)
                val featureDownloader = snap.getBoolean(KEY_FEATURE_DOWNLOADER)
                    ?: snap.getString(KEY_FEATURE_DOWNLOADER)?.toBooleanStrictOrNull()
                val featureAnime = snap.getBoolean(KEY_FEATURE_ANIME)
                    ?: snap.getString(KEY_FEATURE_ANIME)?.toBooleanStrictOrNull()
                val featureWatchlistSync = snap.getBoolean(KEY_FEATURE_WATCHLIST_SYNC)
                    ?: snap.getString(KEY_FEATURE_WATCHLIST_SYNC)?.toBooleanStrictOrNull()
                val featureSupportBanner = snap.getBoolean(KEY_FEATURE_SUPPORT_BANNER)
                    ?: snap.getString(KEY_FEATURE_SUPPORT_BANNER)?.toBooleanStrictOrNull()
                val supportBannerText = snap.getString(KEY_SUPPORT_BANNER_TEXT)
                val supportBannerUrl = snap.getString(KEY_SUPPORT_BANNER_URL)
                val shareMessage = snap.getString(KEY_SHARE_MESSAGE)
                val telegramUrl = snap.getString(KEY_TELEGRAM_URL)
                val instagramUrl = snap.getString(KEY_INSTAGRAM_URL)
                val supportUrl = snap.getString(KEY_SUPPORT_URL)

                // Persist locally for instant cold-start hydration without hitting Firestore again
                val cacheObj = org.json.JSONObject().apply {
                    maint?.let { put(KEY_MAINTENANCE_MODE, it) }
                    if (!maintMsg.isNullOrBlank()) put(KEY_MAINTENANCE_MESSAGE, maintMsg)
                    forceUp?.let { put(KEY_FORCE_UPDATE, it) }
                    if (!minVer.isNullOrBlank()) put(KEY_MINIMUM_APP_VERSION, minVer)
                    if (!upUrl.isNullOrBlank()) put(KEY_UPDATE_URL, upUrl)
                    if (!shareUrl.isNullOrBlank()) put("share_url", shareUrl)
                    annEnabled?.let { put(KEY_ANNOUNCEMENT_ENABLED, it) }
                    if (!annTitle.isNullOrBlank()) put(KEY_ANNOUNCEMENT_TITLE, annTitle)
                    if (!annMsg.isNullOrBlank()) put(KEY_ANNOUNCEMENT_MESSAGE, annMsg)
                    if (!annId.isNullOrBlank()) put(KEY_ANNOUNCEMENT_ID, annId)
                    featureDownloader?.let { put(KEY_FEATURE_DOWNLOADER, it) }
                    featureAnime?.let { put(KEY_FEATURE_ANIME, it) }
                    featureWatchlistSync?.let { put(KEY_FEATURE_WATCHLIST_SYNC, it) }
                    featureSupportBanner?.let { put(KEY_FEATURE_SUPPORT_BANNER, it) }
                    if (!supportBannerText.isNullOrBlank()) put(KEY_SUPPORT_BANNER_TEXT, supportBannerText)
                    if (!supportBannerUrl.isNullOrBlank()) put(KEY_SUPPORT_BANNER_URL, supportBannerUrl)
                    if (!shareMessage.isNullOrBlank()) put(KEY_SHARE_MESSAGE, shareMessage)
                    if (!telegramUrl.isNullOrBlank()) put(KEY_TELEGRAM_URL, telegramUrl)
                    if (!instagramUrl.isNullOrBlank()) put(KEY_INSTAGRAM_URL, instagramUrl)
                    if (!supportUrl.isNullOrBlank()) put(KEY_SUPPORT_URL, supportUrl)
                }
                prefs.edit().putString(PREF_CACHED_FS_GLOBAL_JSON, cacheObj.toString()).apply()

                applyGlobalConfigFields(
                    context = context,
                    maint = maint,
                    maintMsg = maintMsg,
                    forceUp = forceUp,
                    minVer = minVer,
                    upUrl = upUrl,
                    shareUrl = shareUrl,
                    annEnabled = annEnabled,
                    annTitle = annTitle,
                    annMsg = annMsg,
                    annId = annId,
                    featureDownloader = featureDownloader,
                    featureAnime = featureAnime,
                    featureWatchlistSync = featureWatchlistSync,
                    featureSupportBanner = featureSupportBanner,
                    supportBannerText = supportBannerText,
                    supportBannerUrl = supportBannerUrl,
                    shareMessage = shareMessage,
                    telegramUrl = telegramUrl,
                    instagramUrl = instagramUrl,
                    supportUrl = supportUrl
                )
            } catch (e: Exception) {
                Log.w(TAG, "Firestore app_config/global fetch skipped: ${e.message}")
            }
        }
    }

    private fun applyGlobalConfigFields(
        context: Context,
        maint: Boolean?,
        maintMsg: String?,
        forceUp: Boolean?,
        minVer: String?,
        upUrl: String?,
        shareUrl: String?,
        annEnabled: Boolean?,
        annTitle: String?,
        annMsg: String?,
        annId: String?,
        featureDownloader: Boolean? = null,
        featureAnime: Boolean? = null,
        featureWatchlistSync: Boolean? = null,
        featureSupportBanner: Boolean? = null,
        supportBannerText: String? = null,
        supportBannerUrl: String? = null,
        shareMessage: String? = null,
        telegramUrl: String? = null,
        instagramUrl: String? = null,
        supportUrl: String? = null
    ) {
        var current = _configState.value
        if (maint != null) {
            current = current.copy(
                maintenanceMode = maint,
                maintenanceMessage = if (!maintMsg.isNullOrBlank()) maintMsg else current.maintenanceMessage
            )
        }
        if (forceUp != null || !minVer.isNullOrBlank()) {
            val effectiveMinVer = if (!minVer.isNullOrBlank()) minVer else current.minimumAppVersion
            val effectiveForce = forceUp ?: current.forceUpdate
            val isLower = isVersionLower(current.currentVersionName, effectiveMinVer)
            current = current.copy(
                forceUpdate = effectiveForce,
                minimumAppVersion = effectiveMinVer,
                updateUrl = if (!upUrl.isNullOrBlank()) upUrl else current.updateUrl,
                isUpdateRequired = isLower
            )
        }
        if (!shareUrl.isNullOrBlank()) {
            AppShareConfig.appDownloadLink = shareUrl
        } else if (!upUrl.isNullOrBlank()) {
            AppShareConfig.appDownloadLink = upUrl
        }
        if (!shareMessage.isNullOrBlank()) AppShareConfig.shareMessageTemplate = shareMessage
        if (!telegramUrl.isNullOrBlank()) AppShareConfig.telegramUrl = telegramUrl
        if (!instagramUrl.isNullOrBlank()) AppShareConfig.instagramUrl = instagramUrl
        if (!supportUrl.isNullOrBlank()) AppShareConfig.supportUrl = supportUrl
        if (annEnabled != null) {
            val resolvedId = if (!annId.isNullOrBlank()) annId else "${annTitle}_${annMsg}".hashCode().toString()
            current = current.copy(
                announcementEnabled = annEnabled,
                announcementTitle = annTitle ?: current.announcementTitle,
                announcementMessage = annMsg ?: current.announcementMessage,
                announcementId = resolvedId,
                isAnnouncementDismissed = isAnnouncementDismissed(context, resolvedId)
            )
        }
        current = current.copy(
            featureDownloaderEnabled = featureDownloader ?: current.featureDownloaderEnabled,
            featureAnimeEnabled = featureAnime ?: current.featureAnimeEnabled,
            featureWatchlistSyncEnabled = featureWatchlistSync ?: current.featureWatchlistSyncEnabled,
            featureSupportBannerEnabled = featureSupportBanner ?: current.featureSupportBannerEnabled,
            supportBannerText = if (!supportBannerText.isNullOrBlank()) supportBannerText else current.supportBannerText,
            supportBannerUrl = if (!supportBannerUrl.isNullOrBlank()) supportBannerUrl else current.supportBannerUrl
        )
        _configState.value = current
    }

    /**
     * Fetches and activates Remote Config safely in the background.
     */
    fun fetchAndActivate(context: Context, forceRefresh: Boolean = false) {
        if (forceRefresh) {
            fetchFirestoreGlobalConfigIfStale(context.applicationContext, forceRefresh = true)
        }
        scope.launch {
            _configState.value = _configState.value.copy(isChecking = true)
            try {
                if (FirebaseApp.getApps(context).isNotEmpty()) {
                    val remoteConfig = FirebaseRemoteConfig.getInstance()
                    
                    // Set fetch intervals: 0 seconds in debug or on force refresh, 3600 seconds in release
                    val minFetchInterval = if (forceRefresh || BuildConfig.DEBUG) 0L else 3600L
                    val configSettings = FirebaseRemoteConfigSettings.Builder()
                        .setMinimumFetchIntervalInSeconds(minFetchInterval)
                        .setFetchTimeoutInSeconds(10L)
                        .build()

                    remoteConfig.setConfigSettingsAsync(configSettings).await()
                    remoteConfig.setDefaultsAsync(DEFAULTS).await()

                    // Asynchronously fetch and activate
                    remoteConfig.fetchAndActivate().await()
                    Log.d(TAG, "Remote Config fetched and activated successfully.")

                    applyConfigValues(context, remoteConfig)
                } else {
                    Log.w(TAG, "FirebaseApp not initialized yet. Using local defaults.")
                    _configState.value = _configState.value.copy(isChecking = false)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Remote Config fetch failed (using cached/default values): ${e.message}")
                try {
                    // Even if fetch failed, read any existing activated/cached values
                    if (FirebaseApp.getApps(context).isNotEmpty()) {
                        val remoteConfig = FirebaseRemoteConfig.getInstance()
                        applyConfigValues(context, remoteConfig)
                    } else {
                        _configState.value = _configState.value.copy(isChecking = false)
                    }
                } catch (e2: Exception) {
                    _configState.value = _configState.value.copy(isChecking = false)
                }
            }
        }
    }

    private fun applyConfigValues(context: Context, remoteConfig: FirebaseRemoteConfig) {
        val maintenanceMode = remoteConfig.getBoolean(KEY_MAINTENANCE_MODE)
        val maintenanceMessage = remoteConfig.getString(KEY_MAINTENANCE_MESSAGE).ifBlank {
            "MaQi is currently undergoing scheduled maintenance. Please check back shortly!"
        }
        val forceUpdate = remoteConfig.getBoolean(KEY_FORCE_UPDATE)
        val minimumAppVersion = remoteConfig.getString(KEY_MINIMUM_APP_VERSION).ifBlank { "1.0" }
        val updateUrl = remoteConfig.getString(KEY_UPDATE_URL).ifBlank { "https://maqiii.web.app" }
        val announcementEnabled = remoteConfig.getBoolean(KEY_ANNOUNCEMENT_ENABLED)
        val announcementTitle = remoteConfig.getString(KEY_ANNOUNCEMENT_TITLE)
        val announcementMessage = remoteConfig.getString(KEY_ANNOUNCEMENT_MESSAGE)
        val announcementId = remoteConfig.getString(KEY_ANNOUNCEMENT_ID).ifBlank {
            "${announcementTitle}_${announcementMessage}".hashCode().toString()
        }

        val currentVersion = getInstalledVersionName(context)
        val isLower = isVersionLower(currentVersion, minimumAppVersion)
        val isUpdateRequired = isLower

        // Check if this specific announcement has been dismissed by the user
        val isDismissed = isAnnouncementDismissed(context, announcementId)

        // Sync download URL with share config if valid
        if (updateUrl.isNotBlank()) {
            AppShareConfig.appDownloadLink = updateUrl
        }

        _configState.value = RemoteConfigData(
            maintenanceMode = maintenanceMode,
            maintenanceMessage = maintenanceMessage,
            forceUpdate = forceUpdate,
            minimumAppVersion = minimumAppVersion,
            updateUrl = updateUrl,
            announcementEnabled = announcementEnabled,
            announcementTitle = announcementTitle,
            announcementMessage = announcementMessage,
            announcementId = announcementId,
            isUpdateRequired = isUpdateRequired,
            currentVersionName = currentVersion,
            isAnnouncementDismissed = isDismissed,
            isChecking = false
        )

        Log.d(TAG, "Config state updated: maintenance=$maintenanceMode, updateRequired=$isUpdateRequired, announcement=$announcementEnabled")
    }

    /**
     * Checks if a specific announcement ID was previously dismissed.
     */
    fun isAnnouncementDismissed(context: Context, announcementId: String): Boolean {
        if (announcementId.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(PREF_DISMISSED_ANNOUNCEMENT_PREFIX + announcementId, false)
    }

    /**
     * Marks an announcement as dismissed so it will not appear repeatedly.
     */
    fun dismissAnnouncement(context: Context, announcementId: String) {
        val finalId = announcementId.ifBlank {
            "${_configState.value.announcementTitle}_${_configState.value.announcementMessage}".hashCode().toString()
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(PREF_DISMISSED_ANNOUNCEMENT_PREFIX + finalId, true).apply()
        _configState.value = _configState.value.copy(isAnnouncementDismissed = true)
        Log.d(TAG, "Announcement '$finalId' marked as dismissed.")
    }

    /**
     * Accurately compares two semantic versions (e.g., 1.9.10 > 1.9.2, 2.0.0 > 1.9.9).
     * Returns true if currentVersion is strictly LOWER than minimumVersion.
     */
    fun isVersionLower(currentVersion: String, minimumVersion: String): Boolean {
        if (minimumVersion.isBlank() || minimumVersion == "0") return false
        try {
            val cleanCurrent = currentVersion.trim().removePrefix("v").removePrefix("V")
            val cleanMin = minimumVersion.trim().removePrefix("v").removePrefix("V")

            if (cleanCurrent == cleanMin) return false

            val currentParts = cleanCurrent.split(".", "-").mapNotNull { it.toIntOrNull() }
            val minParts = cleanMin.split(".", "-").mapNotNull { it.toIntOrNull() }

            if (currentParts.isEmpty() || minParts.isEmpty()) return false

            val maxLength = maxOf(currentParts.size, minParts.size)
            for (i in 0 until maxLength) {
                val curr = currentParts.getOrElse(i) { 0 }
                val min = minParts.getOrElse(i) { 0 }
                if (curr < min) return true
                if (curr > min) return false
            }
            return false
        } catch (e: Exception) {
            Log.w(TAG, "Version comparison error between '$currentVersion' and '$minimumVersion': ${e.message}")
            return false
        }
    }

    fun getInstalledVersionName(context: Context): String {
        return try {
            val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            pInfo.versionName ?: BuildConfig.VERSION_NAME
        } catch (e: Exception) {
            BuildConfig.VERSION_NAME
        }
    }

    /**
     * Applies instantaneous edge config overrides from Cloudflare Worker KV / Web Admin Panel.
     */
    fun applyWorkerOverrides(
        appConfig: Map<String, String>?,
        appNotice: com.example.data.api.RemoteAppNotice?
    ) {
        var current = _configState.value
        if (appConfig != null) {
            val maintenance = appConfig["maintenance_mode"]?.toBooleanStrictOrNull()
            val maintenanceMsg = appConfig["maintenance_message"]
            val forceUp = appConfig["force_update"]?.toBooleanStrictOrNull()
            val minVer = appConfig["minimum_app_version"]
            val upUrl = appConfig["update_url"]

            if (maintenance != null) {
                current = current.copy(
                    maintenanceMode = maintenance,
                    maintenanceMessage = if (!maintenanceMsg.isNullOrBlank()) maintenanceMsg else current.maintenanceMessage
                )
            }
            if (forceUp != null || !minVer.isNullOrBlank()) {
                val effectiveMinVer = if (!minVer.isNullOrBlank()) minVer else current.minimumAppVersion
                val isLower = isVersionLower(current.currentVersionName, effectiveMinVer)
                current = current.copy(
                    forceUpdate = forceUp ?: current.forceUpdate,
                    minimumAppVersion = effectiveMinVer,
                    updateUrl = upUrl ?: current.updateUrl,
                    isUpdateRequired = isLower
                )
            }
        }
        if (appNotice != null) {
            if (appNotice.enabled) {
                val resolvedId = appNotice.id?.takeIf { it.isNotBlank() } ?: "notice_${appNotice.title.hashCode()}"
                val dismissed = appContext?.let { isAnnouncementDismissed(it, resolvedId) } ?: false
                current = current.copy(
                    announcementEnabled = true,
                    announcementTitle = appNotice.title ?: "",
                    announcementMessage = appNotice.message ?: "",
                    announcementId = resolvedId,
                    isAnnouncementDismissed = dismissed
                )
            } else {
                current = current.copy(announcementEnabled = false)
            }
        }
        _configState.value = current
    }
}
