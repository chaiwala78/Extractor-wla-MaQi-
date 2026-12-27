package com.example.ui.player

import android.util.Log
import com.example.data.api.ResilientDns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

/**
 * Pure-Kotlin EBML detector/resolver for Matroska (MKV) files using a secondary `SeekHead`.
 *
 * Background:
 * Some large MKV encoders place only `SeekID = SeekHead` in the primary SeekHead (near byte 52),
 * pointing to a secondary SeekHead near the end of the file that holds the real `Cues` offset.
 * Stock Media3 `MatroskaExtractor` validates then discards `SeekID == SeekHead`, publishing
 * `SeekMap.Unseekable` and breaking scrubbing.
 *
 * This utility locates the Segment data start, follows secondary SeekHead chains (up to 3 hops)
 * on either a local [File] or remote HTTP URL via small `Range` reads, and reports the true
 * absolute `Cues` offset so the player can diagnose/handle Layout-B MKV streams gracefully.
 */
object MkvSeekHeadFix {

    private const val TAG = "MkvSeekHeadFix"

    // EBML element IDs (Matroska spec)
    private const val ID_EBML = 0x1A45DFA3L
    private const val ID_SEGMENT = 0x18538067L
    private const val ID_SEEK_HEAD = 0x114D9B74L
    private const val ID_SEEK = 0x4DBBL
    private const val ID_SEEK_ID = 0x53ABL
    private const val ID_SEEK_POSITION = 0x53ACL
    private const val ID_CUES = 0x1C53BB6BL

    data class SeekHeadReport(
        val isMatroska: Boolean,
        val segmentDataStart: Long = -1L,
        val hasPrimaryCues: Boolean = false,
        val secondarySeekHeadOffset: Long? = null,
        val resolvedCuesOffset: Long? = null
    ) {
        val needsSecondarySeekWorkaround: Boolean
            get() = isMatroska && !hasPrimaryCues && secondarySeekHeadOffset != null && resolvedCuesOffset != null
    }

    private val rangeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun inspectLocalFile(file: File): SeekHeadReport {
        if (!file.exists() || !file.isFile || file.length() < 64L) return SeekHeadReport(false)
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val headLen = minOf(raf.length(), 16L * 1024L).toInt()
                val head = ByteArray(headLen)
                raf.readFully(head)
                inspectWithReader(head) { absOffset, length ->
                    if (absOffset < 0 || absOffset >= raf.length()) return@inspectWithReader null
                    val maxLen = minOf(length.toLong(), raf.length() - absOffset).toInt()
                    if (maxLen <= 0) return@inspectWithReader null
                    val buf = ByteArray(maxLen)
                    raf.seek(absOffset)
                    raf.readFully(buf)
                    buf
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Local MKV inspect failed: ${e.message}")
            SeekHeadReport(false)
        }
    }

    fun inspectRemoteUrl(url: String, headers: Map<String, String> = emptyMap()): SeekHeadReport {
        if (!url.startsWith("http")) return SeekHeadReport(false)
        return try {
            val head = fetchRange(url, 0L, 16L * 1024L - 1L, headers) ?: return SeekHeadReport(false)
            inspectWithReader(head) { absOffset, length ->
                if (absOffset < 0L || length <= 0) return@inspectWithReader null
                fetchRange(url, absOffset, absOffset + length - 1L, headers)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Remote MKV inspect failed: ${e.message}")
            SeekHeadReport(false)
        }
    }

    private fun fetchRange(url: String, start: Long, end: Long, headers: Map<String, String>): ByteArray? {
        val builder = Request.Builder()
            .url(url)
            .get()
            .header("Range", "bytes=$start-$end")
        headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) {
                builder.header(k, v)
            }
        }
        return rangeClient.newCall(builder.build()).execute().use { resp ->
            if (resp.code != 206 && !resp.isSuccessful) return null
            resp.body?.bytes()
        }
    }

    private fun inspectWithReader(
        head: ByteArray,
        readSlice: (absOffset: Long, length: Int) -> ByteArray?
    ): SeekHeadReport {
        var pos = 0
        val ebmlId = readVintId(head, pos) ?: return SeekHeadReport(false)
        if (ebmlId.value != ID_EBML) return SeekHeadReport(false)
        pos += ebmlId.length
        val ebmlSize = readVintSize(head, pos) ?: return SeekHeadReport(false)
        pos += ebmlSize.length + ebmlSize.value.toInt()
        if (pos >= head.size) return SeekHeadReport(true)

        val segId = readVintId(head, pos) ?: return SeekHeadReport(true)
        if (segId.value != ID_SEGMENT) return SeekHeadReport(true)
        pos += segId.length
        val segSize = readVintSize(head, pos) ?: return SeekHeadReport(true)
        val segmentDataStart = (pos + segSize.length).toLong()

        // Find primary SeekHead inside the first 16 KB
        var cursor = segmentDataStart.toInt()
        var primaryCuesOffset: Long? = null
        val pendingSecondary = ArrayDeque<Long>()

        while (cursor < head.size - 4) {
            val elId = readVintId(head, cursor) ?: break
            val elSize = readVintSize(head, cursor + elId.length) ?: break
            val payloadStart = cursor + elId.length + elSize.length
            val payloadEnd = minOf(head.size, payloadStart + elSize.value.toInt())
            if (elId.value == ID_SEEK_HEAD) {
                val entries = parseSeekHeadEntries(head, payloadStart, payloadEnd)
                for (entry in entries) {
                    val targetAbs = segmentDataStart + entry.position
                    if (entry.seekId == ID_CUES && primaryCuesOffset == null) {
                        primaryCuesOffset = targetAbs
                    } else if (entry.seekId == ID_SEEK_HEAD) {
                        pendingSecondary.addLast(targetAbs)
                    }
                }
                break
            }
            if (payloadEnd <= cursor) break
            cursor = payloadEnd
        }

        if (primaryCuesOffset != null) {
            return SeekHeadReport(
                isMatroska = true,
                segmentDataStart = segmentDataStart,
                hasPrimaryCues = true,
                resolvedCuesOffset = primaryCuesOffset
            )
        }

        // Follow up to 3 secondary SeekHead hops
        var hops = 0
        var firstSecondary: Long? = null
        val visited = HashSet<Long>()
        while (pendingSecondary.isNotEmpty() && hops < 3) {
            val nextAbs = pendingSecondary.removeFirst()
            if (!visited.add(nextAbs)) continue
            if (firstSecondary == null) firstSecondary = nextAbs
            hops++

            val slice = readSlice(nextAbs, 4096) ?: continue
            val shId = readVintId(slice, 0) ?: continue
            if (shId.value != ID_SEEK_HEAD) continue
            val shSize = readVintSize(slice, shId.length) ?: continue
            val start = shId.length + shSize.length
            val end = minOf(slice.size, start + shSize.value.toInt())
            val entries = parseSeekHeadEntries(slice, start, end)
            for (entry in entries) {
                val targetAbs = segmentDataStart + entry.position
                if (entry.seekId == ID_CUES) {
                    return SeekHeadReport(
                        isMatroska = true,
                        segmentDataStart = segmentDataStart,
                        hasPrimaryCues = false,
                        secondarySeekHeadOffset = firstSecondary,
                        resolvedCuesOffset = targetAbs
                    )
                } else if (entry.seekId == ID_SEEK_HEAD && targetAbs !in visited) {
                    pendingSecondary.addLast(targetAbs)
                }
            }
        }

        return SeekHeadReport(
            isMatroska = true,
            segmentDataStart = segmentDataStart,
            hasPrimaryCues = false,
            secondarySeekHeadOffset = firstSecondary,
            resolvedCuesOffset = null
        )
    }

    private data class SeekEntry(val seekId: Long, val position: Long)
    private data class Vint(val value: Long, val length: Int)

    private fun parseSeekHeadEntries(buf: ByteArray, start: Int, end: Int): List<SeekEntry> {
        val out = mutableListOf<SeekEntry>()
        var cur = start
        while (cur < end - 2) {
            val id = readVintId(buf, cur) ?: break
            val sz = readVintSize(buf, cur + id.length) ?: break
            val pStart = cur + id.length + sz.length
            val pEnd = minOf(end, pStart + sz.value.toInt())
            if (id.value == ID_SEEK) {
                var seekId: Long? = null
                var seekPos: Long? = null
                var sub = pStart
                while (sub < pEnd - 1) {
                    val sid = readVintId(buf, sub) ?: break
                    val ssz = readVintSize(buf, sub + sid.length) ?: break
                    val spStart = sub + sid.length + ssz.length
                    val spEnd = minOf(pEnd, spStart + ssz.value.toInt())
                    val len = spEnd - spStart
                    if (len in 1..8) {
                        val v = readUnsignedBigEndian(buf, spStart, len)
                        when (sid.value) {
                            ID_SEEK_ID -> seekId = v
                            ID_SEEK_POSITION -> seekPos = v
                        }
                    }
                    if (spEnd <= sub) break
                    sub = spEnd
                }
                if (seekId != null && seekPos != null) {
                    out.add(SeekEntry(seekId, seekPos))
                }
            }
            if (pEnd <= cur) break
            cur = pEnd
        }
        return out
    }

    private fun readVintId(buf: ByteArray, offset: Int): Vint? {
        if (offset >= buf.size) return null
        val first = buf[offset].toInt() and 0xFF
        var mask = 0x80
        var length = 1
        while (length <= 4 && (first and mask) == 0) {
            mask = mask shr 1
            length++
        }
        if (length > 4 || offset + length > buf.size) return null
        var value = first.toLong()
        for (i in 1 until length) {
            value = (value shl 8) or (buf[offset + i].toLong() and 0xFFL)
        }
        return Vint(value, length)
    }

    private fun readVintSize(buf: ByteArray, offset: Int): Vint? {
        if (offset >= buf.size) return null
        val first = buf[offset].toInt() and 0xFF
        var mask = 0x80
        var length = 1
        while (length <= 8 && (first and mask) == 0) {
            mask = mask shr 1
            length++
        }
        if (length > 8 || offset + length > buf.size) return null
        var value = (first and (mask - 1)).toLong()
        for (i in 1 until length) {
            value = (value shl 8) or (buf[offset + i].toLong() and 0xFFL)
        }
        return Vint(value, length)
    }

    private fun readUnsignedBigEndian(buf: ByteArray, offset: Int, len: Int): Long {
        var v = 0L
        for (i in 0 until len) {
            v = (v shl 8) or (buf[offset + i].toLong() and 0xFFL)
        }
        return v
    }
}
