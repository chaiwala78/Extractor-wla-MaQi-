package com.example.ui.player

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import com.example.data.api.ResilientDns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit
import kotlin.math.sqrt

/**
 * Zero-dependency on-device subtitle auto-sync utility.
 *
 * Parses SRT / WebVTT cues into a 100 ms speech-activity binary envelope, decodes a short window
 * of the media's audio track via Android's built-in `MediaExtractor` + `MediaCodec` using
 * energy + zero-crossing Voice Activity Detection (no extra ONNX runtime APK bloat), and
 * cross-correlates the two signals over ±[maxOffsetMs] to find the optimal subtitle delay.
 */
object SubtitleAutoSync {

    private const val TAG = "SubtitleAutoSync"
    private const val BIN_MS = 100L
    private const val DEFAULT_MAX_OFFSET_MS = 12_000L
    private const val DEFAULT_SCAN_SECONDS = 90L

    data class SubtitleCue(val startMs: Long, val endMs: Long)

    data class SyncResult(
        val offsetMs: Long,
        val confidence: Float,
        val sampledDurationSec: Long
    )

    private val subClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * Computes subtitle delay adjustment (positive = delay subtitles later, negative = pull earlier).
     * Returns null when the media or subtitle cannot be sampled reliably.
     */
    suspend fun computeOffset(
        mediaSource: String,
        subtitleSource: String,
        headers: Map<String, String> = emptyMap(),
        maxOffsetMs: Long = DEFAULT_MAX_OFFSET_MS,
        scanWindowSeconds: Long = DEFAULT_SCAN_SECONDS
    ): SyncResult? = withContext(Dispatchers.IO) {
        try {
            val subtitleText = loadSubtitleText(subtitleSource, headers) ?: return@withContext null
            val cues = parseCues(subtitleText)
            if (cues.size < 5) return@withContext null

            val totalBins = ((scanWindowSeconds * 1000L) / BIN_MS).toInt().coerceAtLeast(100)
            val audioVad = extractAudioVadEnvelope(
                mediaSource = mediaSource,
                headers = headers,
                totalBins = totalBins,
                maxDurationUs = scanWindowSeconds * 1_000_000L
            ) ?: return@withContext null

            val activeBins = audioVad.count { it > 0.5f }
            if (activeBins < 10) return@withContext null

            val subEnvelope = buildSubtitleEnvelope(cues, totalBins)
            val maxLagBins = (maxOffsetMs / BIN_MS).toInt()
            val (bestLag, score) = crossCorrelate(audioVad, subEnvelope, maxLagBins)

            if (score < 0.08f) return@withContext null

            SyncResult(
                offsetMs = bestLag * BIN_MS,
                confidence = score.coerceIn(0f, 1f),
                sampledDurationSec = scanWindowSeconds
            )
        } catch (e: Exception) {
            Log.w(TAG, "Auto-sync failed: ${e.message}")
            null
        }
    }

    private fun loadSubtitleText(source: String, headers: Map<String, String>): String? {
        return if (source.startsWith("http://") || source.startsWith("https://")) {
            val req = Request.Builder().url(source).get()
            headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) req.header(k, v) }
            subClient.newCall(req.build()).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        } else {
            val f = File(source.removePrefix("file://"))
            if (f.exists() && f.isFile) f.readText(Charsets.UTF_8) else null
        }
    }

    fun parseCues(rawText: String): List<SubtitleCue> {
        val timeRegex = Regex("""(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})""")
        val out = mutableListOf<SubtitleCue>()
        for (line in rawText.lineSequence()) {
            val m = timeRegex.find(line) ?: continue
            val sH = m.groupValues[1].trimEnd(':').toLongOrNull() ?: 0L
            val sM = m.groupValues[2].toLongOrNull() ?: 0L
            val sS = m.groupValues[3].toLongOrNull() ?: 0L
            val sMs = m.groupValues[4].toLongOrNull() ?: 0L

            val eH = m.groupValues[5].trimEnd(':').toLongOrNull() ?: 0L
            val eM = m.groupValues[6].toLongOrNull() ?: 0L
            val eS = m.groupValues[7].toLongOrNull() ?: 0L
            val eMs = m.groupValues[8].toLongOrNull() ?: 0L

            val start = ((sH * 3600L) + (sM * 60L) + sS) * 1000L + sMs
            val end = ((eH * 3600L) + (eM * 60L) + eS) * 1000L + eMs
            if (end > start) out.add(SubtitleCue(start, end))
        }
        return out
    }

    private fun buildSubtitleEnvelope(cues: List<SubtitleCue>, totalBins: Int): FloatArray {
        val env = FloatArray(totalBins)
        for (cue in cues) {
            val startBin = (cue.startMs / BIN_MS).toInt().coerceAtLeast(0)
            val endBin = (cue.endMs / BIN_MS).toInt().coerceAtMost(totalBins - 1)
            if (startBin >= totalBins) break
            for (i in startBin..endBin) env[i] = 1f
        }
        return env
    }

    private fun crossCorrelate(audio: FloatArray, sub: FloatArray, maxLag: Int): Pair<Int, Float> {
        var bestLag = 0
        var bestScore = -1f
        val n = minOf(audio.size, sub.size)

        for (lag in -maxLag..maxLag) {
            var dot = 0f
            var normA = 0f
            var normS = 0f
            for (i in 0 until n) {
                val j = i - lag
                if (j !in 0 until n) continue
                val a = audio[i]
                val s = sub[j]
                dot += a * s
                normA += a * a
                normS += s * s
            }
            val denom = sqrt((normA * normS).toDouble()).toFloat()
            val score = if (denom > 1e-4f) dot / denom else 0f
            if (score > bestScore) {
                bestScore = score
                bestLag = lag
            }
        }
        return Pair(bestLag, bestScore)
    }

    private fun extractAudioVadEnvelope(
        mediaSource: String,
        headers: Map<String, String>,
        totalBins: Int,
        maxDurationUs: Long
    ): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            if (mediaSource.startsWith("http://") || mediaSource.startsWith("https://")) {
                extractor.setDataSource(mediaSource, headers)
            } else {
                extractor.setDataSource(mediaSource.removePrefix("file://"))
            }

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return null

            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return null
            val sampleRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)

            extractor.selectTrack(audioTrackIndex)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            val binEnergy = DoubleArray(totalBins)
            val binZcr = LongArray(totalBins)
            val binSamples = LongArray(totalBins)

            val info = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false
            var decodedUs = 0L

            while (!sawOutputEos && decodedUs < maxDurationUs) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0 || extractor.sampleTime > maxDurationUs) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx >= 0) {
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        sawOutputEos = true
                    }
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        decodedUs = info.presentationTimeUs
                        val binIndex = (decodedUs / (BIN_MS * 1000L)).toInt()
                        if (binIndex in 0 until totalBins) {
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            var prev = 0
                            var idx = 0
                            while (idx < shortBuf.limit()) {
                                val sample = shortBuf.get(idx).toInt()
                                val norm = sample / 32768.0
                                binEnergy[binIndex] += norm * norm
                                if ((sample >= 0) != (prev >= 0)) binZcr[binIndex]++
                                prev = sample
                                binSamples[binIndex]++
                                idx += channels
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                }
            }

            // Compute adaptive speech threshold using median-relative RMS + speech ZCR band
            val rms = DoubleArray(totalBins) { i ->
                if (binSamples[i] > 0) sqrt(binEnergy[i] / binSamples[i]) else 0.0
            }
            val sortedRms = rms.filter { it > 0.001 }.sorted()
            if (sortedRms.isEmpty()) return null
            val threshold = sortedRms[(sortedRms.size * 0.45).toInt()].coerceAtLeast(0.015)

            FloatArray(totalBins) { i ->
                val samples = binSamples[i].coerceAtLeast(1L)
                val zcrRate = (binZcr[i].toDouble() / samples) * sampleRate
                val isSpeech = rms[i] >= threshold && zcrRate in 100.0..4800.0
                if (isSpeech) 1f else 0f
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio VAD extract failed: ${e.message}")
            null
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }
}
