package com.example.data.downloader

/**
 * Classifies download errors into permanent (fail immediately, never burn retries)
 * vs transient (safe to auto-retry with exponential backoff).
 */
enum class DownloadErrorKind {
    EXPIRED,
    STORAGE,
    HTTP,
    NETWORK,
    INCOMPLETE,
    UNKNOWN
}

data class ClassifiedDownloadError(
    val kind: DownloadErrorKind,
    val permanent: Boolean,
    val userMessage: String
)

object DownloadErrorClassifier {

    private val PERMANENT_HTTP_STATUSES = setOf(403, 404, 410, 451)
    private val HTTP_STATUS_REGEX = Regex("""\b(?:HTTP|status)\s*:?\s*(\d{3})\b""", RegexOption.IGNORE_CASE)

    fun extractHttpStatus(message: String): Int? {
        val match = HTTP_STATUS_REGEX.find(message) ?: return null
        val code = match.groupValues.getOrNull(1)?.toIntOrNull() ?: return null
        return if (code in 400..599) code else null
    }

    fun classify(raw: Throwable?): ClassifiedDownloadError {
        if (raw is StorageFullException) {
            return ClassifiedDownloadError(
                kind = DownloadErrorKind.STORAGE,
                permanent = true,
                userMessage = "Device storage is full. Free up space and retry."
            )
        }
        return classify(raw?.message.orEmpty())
    }

    fun classify(message: String): ClassifiedDownloadError {
        val lower = message.lowercase()

        // 1. Disk full / storage unavailable
        if (
            Regex("""\benospc\b""").containsMatchIn(lower) ||
            lower.contains("no space left") ||
            lower.contains("out of storage") ||
            lower.contains("out of space") ||
            lower.contains("out of disk") ||
            lower.contains("disk full") ||
            lower.contains("disk quota") ||
            lower.contains("insufficient storage") ||
            lower.contains("insufficient free space")
        ) {
            return ClassifiedDownloadError(
                kind = DownloadErrorKind.STORAGE,
                permanent = true,
                userMessage = "Device ran out of storage during download. Free up space and retry."
            )
        }

        // 2. HTML error page returned instead of video bytes
        if (lower.contains("html error")) {
            return ClassifiedDownloadError(
                kind = DownloadErrorKind.EXPIRED,
                permanent = true,
                userMessage = "Stream link returned an error page instead of video. Try another quality or server."
            )
        }

        // 3. HTTP status classification
        val status = extractHttpStatus(message)
        if (status != null) {
            if (status in PERMANENT_HTTP_STATUSES) {
                return ClassifiedDownloadError(
                    kind = DownloadErrorKind.EXPIRED,
                    permanent = true,
                    userMessage = "Stream link expired or blocked (HTTP $status). Try another server."
                )
            }
            if (status == 408 || status == 429 || status in 500..599) {
                return ClassifiedDownloadError(
                    kind = DownloadErrorKind.HTTP,
                    permanent = false,
                    userMessage = "Server temporarily unavailable (HTTP $status). Retrying..."
                )
            }
            return ClassifiedDownloadError(
                kind = DownloadErrorKind.HTTP,
                permanent = status in 400..499,
                userMessage = "Download failed with HTTP $status."
            )
        }

        // 4. Incomplete transfer
        if (lower.contains("incomplete") || lower.contains("cut off") || lower.contains("connection interrupted")) {
            return ClassifiedDownloadError(
                kind = DownloadErrorKind.INCOMPLETE,
                permanent = false,
                userMessage = "Transfer interrupted before finishing. Resume to continue."
            )
        }

        // 5. Network / socket issues
        if (
            lower.contains("timeout") ||
            lower.contains("timed out") ||
            lower.contains("unable to resolve host") ||
            lower.contains("unknownhost") ||
            lower.contains("connection reset") ||
            lower.contains("socket") ||
            lower.contains("eof") ||
            lower.contains("ssl")
        ) {
            return ClassifiedDownloadError(
                kind = DownloadErrorKind.NETWORK,
                permanent = false,
                userMessage = "Network interruption during download. Check connection and resume."
            )
        }

        return ClassifiedDownloadError(
            kind = DownloadErrorKind.UNKNOWN,
            permanent = false,
            userMessage = message.ifBlank { "Download failed. Please retry." }
        )
    }
}
