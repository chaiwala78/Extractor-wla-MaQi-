package com.example.data.downloader

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.net.URLEncoder

/**
 * Zero-copy ContentProvider bridge so ExoPlayer can play a MediaStore `content://` download
 * without copying it back to app-private disk.
 *
 * URI format: `content://<applicationId>.offline/?u=<url-encoded MediaStore uri>`
 */
class OfflineFileProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val mediaUriStr = uri.getQueryParameter("u")
        if (mediaUriStr.isNullOrBlank()) {
            Log.e(TAG, "openFile mode=$mode failed: missing ?u= query parameter on $uri")
            return null
        }
        return try {
            val targetUri = Uri.parse(mediaUriStr)
            if (targetUri.scheme != "content") {
                Log.w(TAG, "openFile rejected non-content URI scheme: $targetUri")
                return null
            }
            context?.contentResolver?.openFileDescriptor(targetUri, "r")
        } catch (e: Exception) {
            Log.e(TAG, "openFile failed for $mediaUriStr: ${e.message}", e)
            throw e
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String = "video/*"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?
    ): Int = 0

    companion object {
        private const val TAG = "OfflineFileProvider"

        /**
         * Builds the zero-copy bridge URI pointing at a MediaStore `content://` entry.
         */
        fun buildBridgeUri(context: Context, mediaStoreUri: String): String {
            val authority = "${context.packageName}.offline"
            val encoded = URLEncoder.encode(mediaStoreUri, "UTF-8")
            return "content://$authority/?u=$encoded"
        }

        /**
         * Publishes a completed local video file into the public `Downloads/MaQi` collection
         * on Android 10+ (API 29+) using `IS_PENDING` — zero storage permissions required.
         * Returns the published MediaStore `content://` URI string, or null on older APIs / failure.
         */
        fun publishToPublicDownloads(
            context: Context,
            sourceFile: File,
            displayName: String = sourceFile.name
        ): String? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
            if (!sourceFile.exists() || !sourceFile.isFile || sourceFile.length() == 0L) return null

            val resolver = context.contentResolver
            val safeName = displayName.replace(Regex("""[\\/:*?"<>|]"""), "_").take(140)
            val mimeType = mimeTypeForName(safeName)

            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MaQi")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val insertedUri = try {
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            } catch (e: Exception) {
                Log.e(TAG, "MediaStore insert failed for $safeName: ${e.message}")
                return null
            } ?: return null

            return try {
                resolver.openOutputStream(insertedUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 256 * 1024)
                    }
                } ?: throw IllegalStateException("openOutputStream returned null for $insertedUri")

                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(insertedUri, doneValues, null, null)
                insertedUri.toString()
            } catch (e: Exception) {
                Log.e(TAG, "publishToPublicDownloads failed for $safeName: ${e.message}")
                try { resolver.delete(insertedUri, null, null) } catch (_: Exception) {}
                null
            }
        }

        private fun mimeTypeForName(name: String): String {
            return when (name.substringAfterLast('.', "").lowercase()) {
                "mp4", "m4v" -> "video/mp4"
                "mkv" -> "video/x-matroska"
                "webm" -> "video/webm"
                "mov" -> "video/quicktime"
                "ts", "m2ts" -> "video/mp2t"
                else -> "video/*"
            }
        }
    }
}
