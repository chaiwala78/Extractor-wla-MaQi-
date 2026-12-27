package com.example.data

import android.content.Context
import android.content.Intent

/**
 * Configuration and helper for native app sharing.
 */
object AppShareConfig {
    /**
     * Easily replaceable configuration value for the MaQi app download link.
     * Replace this URL or set via app_config/global in Firestore.
     */
    var appDownloadLink: String = "https://maqiii.web.app/download"

    /**
     * Pre-filled message for sharing the app via the native Android share sheet.
     */
    fun getShareMessage(): String {
        return "🎬 Movies, Series & More — Free on MaQi!\nFind something great to watch anytime.\nDownload MaQi Now: $appDownloadLink"
    }

    /**
     * Opens the native Android Share Sheet pre-filling the share message.
     * Works seamlessly with WhatsApp, Telegram, Instagram, Messages, Twitter, etc.
     */
    fun shareApp(context: Context) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, getShareMessage())
            type = "text/plain"
        }
        val chooserIntent = Intent.createChooser(sendIntent, "Share MaQi").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooserIntent)
    }
}
