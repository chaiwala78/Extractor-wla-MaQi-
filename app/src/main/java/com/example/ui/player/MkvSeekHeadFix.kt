package com.example.ui.player

import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import com.example.data.api.ResilientDns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

/**
 * EBML detector and transparent on-the-fly patcher for Matroska (MKV) files using a secondary `SeekHead`.
 *
 * Background:
 * Some large MKV encoders (including HDHub FSLv2 / R2 / PixelDrain encodes) place only
 * `SeekID = SeekHead` in the primary SeekHead (near byte 52), pointing to a secondary SeekHead
 * near the end of the file that holds the real `Cues` offset. Stock Media3 `MatroskaExtractor`
 * validates then discards `SeekID == SeekHead`, publishing `SeekMap.Unseekable` — so ANY seek
 * snaps playback straight back to `00:00`.
 *
 * This utility locates the Segment data start, follows secondary SeekHead chains (up to 3 hops)
 * via small `Range` reads, and produces a **zero-length-delta** [BytePatch] replacing the primary
 * `SeekHead` entry with `Seek(Cues = realCuesOffset)`. Wrapped via [MkvSeekHeadPatchingDataSourceFactory],
 * Media3's native `MatroskaExtractor` reads the real `Cues` index directly — making scrubbing,
 * `+10s`/`-10s`, resume, dual audio, and subtitles work natively with zero file shift.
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
    private const val ID_VOID = 0xECL

    private const val MAX_PATCH_CACHE_ENTRIES = 64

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

    /**
     * Exact same-length byte replacement inside the MKV header so no file offsets ever shift.
     */
    data class BytePatch(
        val offset: Long,
        val bytes: ByteArray
    ) {
        val endExclusive: Long get() = offset + bytes.size

        fun applyTo(buffer: ByteArray, bufferOffset: Int, readStartPos: Long, bytesRead: Int) {
            if (bytesRead <= 0) return
            val readEnd = readStartPos + bytesRead
            val overlapStart = max(offset, readStartPos)
            val overlapEnd = min(endExclusive, readEnd)
            if (overlapStart >= overlapEnd) return

            val len = (overlapEnd - overlapStart).toInt()
            val srcPos = (overlapStart - offset).toInt()
            val dstPos = bufferOffset + (overlapStart - readStartPos).toInt()
            System.arraycopy(bytes, srcPos, buffer, dstPos, len)
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is BytePatch) return false
            return offset == other.offset && bytes.contentEquals(other.bytes)
        }

        override fun hashCode(): Int = 31 * offset.hashCode() + bytes.contentHashCode()
    }

    private data class CachedPatch(val patch: BytePatch?, val status: String)

    private val patchCache = ConcurrentHashMap<String, CachedPatch>()
    private val statusMap = ConcurrentHashMap<String, String>()

    private val rangeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun putCachedPatch(key: String, patch: BytePatch?, status: String) {
        if (patchCache.size >= MAX_PATCH_CACHE_ENTRIES) {
            patchCache.clear()
        }
        patchCache[key] = CachedPatch(patch, status)
        statusMap[key] = status
    }

    fun getCachedPatch(key: String): BytePatch? = patchCache[key]?.patch

    fun getDiagnosticStatus(key: String): String = statusMap[key] ?: "NONE"

    fun inspectLocalFile(file: File): SeekHeadReport {
        if (!file.exists() || !file.isFile || file.length() < 64L) return SeekHeadReport(false)
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val headLen = minOf(raf.length(), 16L * 1024L).toInt()
                val head = ByteArray(headLen)
                raf.readFully(head)
                inspectWithReader(head) { absOffset, length ->
                    readFileSlice(raf, absOffset, length)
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

    internal fun inspectLocalHeadForTest(head: ByteArray): SeekHeadReport =
        inspectWithReader(head) { _, _ -> null }

    /**
     * Resolves and caches a zero-shift primary SeekHead [BytePatch] for a remote HTTP(S) MKV URL.
     * Only caches definitive outcomes (patched, Layout-A, non-MKV, no Cues). Transient network
     * errors are NOT cached so slow 4G connections can retry on next open/seek.
     */
    fun resolvePatchForRemoteUrl(
        url: String,
        headers: Map<String, String> = emptyMap()
    ): BytePatch? {
        patchCache[url]?.let { return it.patch }
        if (!url.startsWith("http", ignoreCase = true)) return null
        return try {
            val head = fetchRangeWithRetry(url, 0L, 4096L - 1L, headers)
            if (head == null || head.size < 64) {
                statusMap[url] = "NET_HEAD_ERR"
                return null
            }
            if (!startsWithEbmlMagic(head, 0)) {
                putCachedPatch(url, null, "NON_MKV")
                return null
            }
            var hadNetworkErr = false
            val resolution = resolvePatchDetailed(head) { absOffset, length ->
                if (absOffset < 0L || length <= 0) return@resolvePatchDetailed null
                val slice = fetchRangeWithRetry(url, absOffset, absOffset + length - 1L, headers)
                if (slice == null) hadNetworkErr = true
                slice
            }
            when {
                resolution.patch != null -> {
                    putCachedPatch(url, resolution.patch, resolution.status)
                    Log.i(TAG, "Prepared Layout-B MKV SeekHead patch (${resolution.patch.bytes.size}B @ ${resolution.patch.offset}, ${resolution.status})")
                    resolution.patch
                }
                hadNetworkErr -> {
                    // Do NOT permanently cache null when a Range read timed out or failed
                    statusMap[url] = "NET_HOP_ERR"
                    null
                }
                else -> {
                    putCachedPatch(url, null, resolution.status)
                    null
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Remote MKV SeekHead patch failed: ${e.message}")
            statusMap[url] = "ERR:${e.javaClass.simpleName}"
            null
        }
    }

    /**
     * Resolves and caches a zero-shift primary SeekHead [BytePatch] for a local MKV [File].
     */
    fun resolvePatchForLocalFile(file: File): BytePatch? {
        val key = "file://${file.absolutePath}"
        patchCache[key]?.let { return it.patch }
        if (!file.exists() || !file.isFile || file.length() < 64L) return null
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val headLen = minOf(raf.length(), 4096L).toInt()
                val head = ByteArray(headLen)
                raf.readFully(head)
                val resolution = resolvePatchDetailed(head) { absOffset, length ->
                    readFileSlice(raf, absOffset, length)
                }
                putCachedPatch(key, resolution.patch, resolution.status)
                if (resolution.patch != null) {
                    Log.i(TAG, "Prepared local Layout-B MKV SeekHead patch (${resolution.patch.bytes.size}B @ ${resolution.patch.offset})")
                }
                resolution.patch
            }
        } catch (e: Exception) {
            Log.w(TAG, "Local MKV SeekHead patch failed: ${e.message}")
            statusMap[key] = "ERR:${e.javaClass.simpleName}"
            null
        }
    }

    private fun fetchRangeWithRetry(
        url: String,
        start: Long,
        end: Long,
        headers: Map<String, String>
    ): ByteArray? {
        return try {
            fetchRange(url, start, end, headers)
                ?: fetchRange(url, start, end, headers)
        } catch (_: Exception) {
            try {
                fetchRange(url, start, end, headers)
            } catch (e: Exception) {
                Log.w(TAG, "Range fetch failed ($start-$end): ${e.message}")
                null
            }
        }
    }

    private fun readFileSlice(raf: RandomAccessFile, absOffset: Long, length: Int): ByteArray? {
        if (absOffset < 0L || absOffset >= raf.length()) return null
        val maxLen = minOf(length.toLong(), raf.length() - absOffset).toInt()
        if (maxLen <= 0) return null
        val buf = ByteArray(maxLen)
        raf.seek(absOffset)
        raf.readFully(buf)
        return buf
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

    /**
     * Pure EBML patch builder (unit-testable with any in-memory byte slice reader).
     *
     * Strategy:
     * 1. Parse primary `SeekHead`. If it already contains `SeekID = Cues`, return `null`.
     * 2. Follow secondary `SeekHead` hops (up to 3) to locate the real `Cues` offset.
     * 3. **Fast in-place patch (works for 100% of files ≤ 4 GiB, with or without `Void` padding):**
     *    Overwrite the 4-byte `SeekID` (`0x114D9B74` → `0x1C53BB6B`) and the `SeekPosition` value
     *    in-place inside the existing primary `SeekHead`. Zero byte shift!
     * 4. **Overflow fallback (files > 4 GiB where `cuesRelPos` needs 5+ bytes):**
     *    If a `Void (0xEC)` element immediately follows the primary `SeekHead`, rebuild `SeekHead`
     *    with `Seek(Cues = cuesRelPos)` and fill remaining bytes with a valid shrunk `Void` element
     *    (absorbing a 1-byte remainder by left-padding `SeekPosition` with `0x00`).
     */
    internal data class PatchResolution(val patch: BytePatch?, val status: String)

    internal fun resolvePatch(
        head: ByteArray,
        readSlice: (absOffset: Long, length: Int) -> ByteArray?
    ): BytePatch? = resolvePatchDetailed(head, readSlice).patch

    internal fun resolvePatchDetailed(
        head: ByteArray,
        readSlice: (absOffset: Long, length: Int) -> ByteArray?
    ): PatchResolution {
        val header = parseSegmentHeader(head) ?: return PatchResolution(null, "NO_SEG_HDR")
        val segmentDataStart = header.segmentDataStart
        val primary = findPrimarySeekHead(head, segmentDataStart) ?: return PatchResolution(null, "NO_PRIMARY_SH")

        if (primary.entries.any { it.seekId == ID_CUES }) {
            // Already a normal Layout-A MKV
            return PatchResolution(null, "LAYOUT_A")
        }

        val secondaryEntries = primary.entries.filter { it.seekId == ID_SEEK_HEAD }
        if (secondaryEntries.isEmpty()) return PatchResolution(null, "NO_SEC_SH")

        var matchedEntry: DetailedSeekEntry? = null
        var cuesRelPos: Long? = null
        for (secEntry in secondaryEntries) {
            val found = followSecondaryForCues(
                segmentDataStart = segmentDataStart,
                firstAbsOffset = segmentDataStart + secEntry.position,
                readSlice = readSlice
            )
            if (found != null) {
                matchedEntry = secEntry
                cuesRelPos = found
                break
            }
        }
        if (matchedEntry == null || cuesRelPos == null || cuesRelPos < 0L) {
            return PatchResolution(null, "NO_CUES")
        }

        // Case 1: In-place overwrite inside the exact existing Seek entry (handles all files <= 4 GiB)
        if (matchedEntry.idValLen == 4 && fitsInUnsignedBytes(cuesRelPos, matchedEntry.posValLen)) {
            val patchBytes = head.copyOfRange(primary.startOffset, primary.endOffset)
            val relIdOff = matchedEntry.idValOffset - primary.startOffset
            val relPosOff = matchedEntry.posValOffset - primary.startOffset
            writeUnsignedBigEndian(patchBytes, relIdOff, ID_CUES, 4)
            writeUnsignedBigEndian(patchBytes, relPosOff, cuesRelPos, matchedEntry.posValLen)
            return PatchResolution(BytePatch(offset = primary.startOffset.toLong(), bytes = patchBytes), "PATCHED_INPLACE")
        }

        // Case 2: > 4 GiB file (cuesRelPos needs 5+ bytes) -> expand into adjacent Void (0xEC) element
        val nextOffset = primary.endOffset
        if (nextOffset + 2 <= head.size) {
            val nextId = readVintId(head, nextOffset)
            val nextSize = nextId?.let { readVintSize(head, nextOffset + it.length) }
            if (nextId != null && nextSize != null && nextId.value == ID_VOID) {
                val voidEnd = nextOffset + nextId.length + nextSize.length + nextSize.value.toInt()
                if (voidEnd <= head.size && voidEnd > primary.startOffset) {
                    val totalSpace = voidEnd - primary.startOffset
                    val voidPatch = buildSeekHeadWithVoidPatch(
                        startOffset = primary.startOffset.toLong(),
                        totalSpace = totalSpace,
                        cuesRelPos = cuesRelPos
                    )
                    if (voidPatch != null) return PatchResolution(voidPatch, "PATCHED_VOID")
                }
            }
        }

        return PatchResolution(null, "NO_SPACE")
    }

    private fun buildSeekHeadWithVoidPatch(
        startOffset: Long,
        totalSpace: Int,
        cuesRelPos: Long
    ): BytePatch? {
        val minPosLen = minimalUnsignedByteLength(cuesRelPos)
        // Base SeekHead with 1 Seek(Cues) entry:
        // SeekHead ID (4) + Size (1) + Seek ID (2) + Size (1) + SeekID (7) + SeekPos ID (2) + Size (1) + posLen = 18 + posLen
        val baseLen = 18 + minPosLen
        if (baseLen > totalSpace) return null

        var posLen = minPosLen
        var remaining = totalSpace - baseLen
        // A Void element needs at least 2 bytes (ID 0xEC + 1-byte size).
        // If exactly 1 byte would remain, widen SeekPosition by 1 leading zero byte (EBML allows up to 8 bytes).
        if (remaining == 1) {
            if (posLen >= 8) return null
            posLen += 1
            remaining = 0
        }

        val seekPayloadLen = 7 + 2 + 1 + posLen // SeekID (7) + SeekPosition (3 + posLen)
        val seekHeadPayloadLen = 2 + 1 + seekPayloadLen // Seek ID (2) + Seek size (1) + payload

        val out = ByteArray(totalSpace)
        var p = 0
        // SeekHead ID: 0x114D9B74
        out[p++] = 0x11; out[p++] = 0x4D; out[p++] = 0x9B.toByte(); out[p++] = 0x74
        // SeekHead size (1-byte VINT, always <= 126)
        out[p++] = (0x80 or seekHeadPayloadLen).toByte()
        // Seek ID: 0x4DBB
        out[p++] = 0x4D; out[p++] = 0xBB.toByte()
        // Seek size (1-byte VINT)
        out[p++] = (0x80 or seekPayloadLen).toByte()
        // SeekID: 0x53AB + size 4 + 0x1C53BB6B (Cues)
        out[p++] = 0x53; out[p++] = 0xAB.toByte(); out[p++] = 0x84.toByte()
        out[p++] = 0x1C; out[p++] = 0x53; out[p++] = 0xBB.toByte(); out[p++] = 0x6B
        // SeekPosition: 0x53AC + size posLen + big-endian cuesRelPos
        out[p++] = 0x53; out[p++] = 0xAC.toByte(); out[p++] = (0x80 or posLen).toByte()
        writeUnsignedBigEndian(out, p, cuesRelPos, posLen)
        p += posLen

        if (remaining >= 2) {
            out[p++] = 0xEC.toByte()
            val voidPayloadLen = remaining - 2
            if (voidPayloadLen <= 126) {
                out[p++] = (0x80 or voidPayloadLen).toByte()
            } else {
                // Re-encode with 2-byte VINT size if remaining > 128
                if (remaining < 3) return null
                val payload2 = remaining - 3
                out[p++] = (0x40 or ((payload2 ushr 8) and 0x3F)).toByte()
                out[p++] = (payload2 and 0xFF).toByte()
            }
            // Remaining bytes are already zeroed
        }

        return BytePatch(offset = startOffset, bytes = out)
    }

    private fun inspectWithReader(
        head: ByteArray,
        readSlice: (absOffset: Long, length: Int) -> ByteArray?
    ): SeekHeadReport {
        val header = parseSegmentHeader(head)
            ?: return SeekHeadReport(isMatroska = startsWithEbmlMagic(head))
        val segmentDataStart = header.segmentDataStart
        val primary = findPrimarySeekHead(head, segmentDataStart)
            ?: return SeekHeadReport(isMatroska = true, segmentDataStart = segmentDataStart)

        val primaryCues = primary.entries.firstOrNull { it.seekId == ID_CUES }
        if (primaryCues != null) {
            return SeekHeadReport(
                isMatroska = true,
                segmentDataStart = segmentDataStart,
                hasPrimaryCues = true,
                resolvedCuesOffset = segmentDataStart + primaryCues.position
            )
        }

        val secondaryEntries = primary.entries.filter { it.seekId == ID_SEEK_HEAD }
        val firstSecondary = secondaryEntries.firstOrNull()?.let { segmentDataStart + it.position }
        for (secEntry in secondaryEntries) {
            val cuesRel = followSecondaryForCues(
                segmentDataStart = segmentDataStart,
                firstAbsOffset = segmentDataStart + secEntry.position,
                readSlice = readSlice
            )
            if (cuesRel != null) {
                return SeekHeadReport(
                    isMatroska = true,
                    segmentDataStart = segmentDataStart,
                    hasPrimaryCues = false,
                    secondarySeekHeadOffset = firstSecondary,
                    resolvedCuesOffset = segmentDataStart + cuesRel
                )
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

    private fun followSecondaryForCues(
        segmentDataStart: Long,
        firstAbsOffset: Long,
        readSlice: (absOffset: Long, length: Int) -> ByteArray?
    ): Long? {
        val pending = ArrayDeque<Long>()
        val visited = HashSet<Long>()
        pending.addLast(firstAbsOffset)
        var hops = 0
        while (pending.isNotEmpty() && hops < 6) {
            val nextAbs = pending.removeFirst()
            if (!visited.add(nextAbs)) continue
            hops++

            val slice = readSlice(nextAbs, 4096) ?: continue
            val shId = readVintId(slice, 0) ?: continue
            if (shId.value != ID_SEEK_HEAD) continue
            val shSize = readVintSize(slice, shId.length) ?: continue
            val start = shId.length + shSize.length
            val end = minOf(slice.size, start + shSize.value.toInt())
            val entries = parseDetailedSeekHeadEntries(slice, start, end)
            for (entry in entries) {
                if (entry.seekId == ID_CUES) {
                    return entry.position
                } else if (entry.seekId == ID_SEEK_HEAD) {
                    val targetAbs = segmentDataStart + entry.position
                    if (targetAbs !in visited) pending.addLast(targetAbs)
                }
            }
        }
        return null
    }

    private data class SegmentHeader(val segmentDataStart: Long)
    private data class PrimarySeekHead(
        val startOffset: Int,
        val endOffset: Int,
        val entries: List<DetailedSeekEntry>
    )
    private data class DetailedSeekEntry(
        val seekId: Long,
        val position: Long,
        val idValOffset: Int,
        val idValLen: Int,
        val posValOffset: Int,
        val posValLen: Int
    )
    private data class Vint(val value: Long, val length: Int)

    internal fun startsWithEbmlMagic(buf: ByteArray, offset: Int = 0): Boolean {
        if (offset + 4 > buf.size) return false
        return (buf[offset].toInt() and 0xFF) == 0x1A &&
            (buf[offset + 1].toInt() and 0xFF) == 0x45 &&
            (buf[offset + 2].toInt() and 0xFF) == 0xDF &&
            (buf[offset + 3].toInt() and 0xFF) == 0xA3
    }

    private fun parseSegmentHeader(head: ByteArray): SegmentHeader? {
        var pos = 0
        val ebmlId = readVintId(head, pos) ?: return null
        if (ebmlId.value != ID_EBML) return null
        pos += ebmlId.length
        val ebmlSize = readVintSize(head, pos) ?: return null
        pos += ebmlSize.length + ebmlSize.value.toInt()
        if (pos >= head.size) return null

        val segId = readVintId(head, pos) ?: return null
        if (segId.value != ID_SEGMENT) return null
        pos += segId.length
        val segSize = readVintSize(head, pos) ?: return null
        return SegmentHeader(segmentDataStart = (pos + segSize.length).toLong())
    }

    private fun findPrimarySeekHead(head: ByteArray, segmentDataStart: Long): PrimarySeekHead? {
        var cursor = segmentDataStart.toInt()
        while (cursor < head.size - 4) {
            val elId = readVintId(head, cursor) ?: break
            val elSize = readVintSize(head, cursor + elId.length) ?: break
            val payloadStart = cursor + elId.length + elSize.length
            val payloadEnd = minOf(head.size, payloadStart + elSize.value.toInt())
            if (elId.value == ID_SEEK_HEAD) {
                val entries = parseDetailedSeekHeadEntries(head, payloadStart, payloadEnd)
                return PrimarySeekHead(cursor, payloadEnd, entries)
            }
            if (payloadEnd <= cursor) break
            cursor = payloadEnd
        }
        return null
    }

    private fun parseDetailedSeekHeadEntries(buf: ByteArray, start: Int, end: Int): List<DetailedSeekEntry> {
        val out = mutableListOf<DetailedSeekEntry>()
        var cur = start
        while (cur < end - 2) {
            val id = readVintId(buf, cur) ?: break
            val sz = readVintSize(buf, cur + id.length) ?: break
            val pStart = cur + id.length + sz.length
            val pEnd = minOf(end, pStart + sz.value.toInt())
            if (id.value == ID_SEEK) {
                var seekId: Long? = null
                var seekPos: Long? = null
                var idValOff = -1
                var idValLen = 0
                var posValOff = -1
                var posValLen = 0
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
                            ID_SEEK_ID -> {
                                seekId = v
                                idValOff = spStart
                                idValLen = len
                            }
                            ID_SEEK_POSITION -> {
                                seekPos = v
                                posValOff = spStart
                                posValLen = len
                            }
                        }
                    }
                    if (spEnd <= sub) break
                    sub = spEnd
                }
                if (seekId != null && seekPos != null) {
                    out.add(DetailedSeekEntry(seekId, seekPos, idValOff, idValLen, posValOff, posValLen))
                }
            }
            if (pEnd <= cur) break
            cur = pEnd
        }
        return out
    }

    private fun fitsInUnsignedBytes(value: Long, byteLen: Int): Boolean {
        if (value < 0L || byteLen <= 0) return false
        if (byteLen >= 8) return true
        return (value ushr (byteLen * 8)) == 0L
    }

    private fun minimalUnsignedByteLength(value: Long): Int {
        var len = 1
        while (len < 8 && (value ushr (len * 8)) != 0L) len++
        return len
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

    private fun writeUnsignedBigEndian(buf: ByteArray, offset: Int, value: Long, len: Int) {
        for (i in len - 1 downTo 0) {
            val shift = (len - 1 - i) * 8
            buf[offset + i] = ((value ushr shift) and 0xFFL).toByte()
        }
    }
}

/**
 * Transparent Media3 [DataSource.Factory] wrapper that applies [MkvSeekHeadFix.BytePatch]
 * in RAM to Layout-B Matroska (MKV) streams so Media3's native `MatroskaExtractor` finds
 * the real `Cues` index on the very first read — without modifying the disk cache.
 */
@OptIn(UnstableApi::class)
class MkvSeekHeadPatchingDataSourceFactory(
    private val upstreamFactory: DataSource.Factory,
    private val headersProvider: () -> Map<String, String> = { emptyMap() }
) : DataSource.Factory {
    override fun createDataSource(): DataSource =
        MkvSeekHeadPatchingDataSource(upstreamFactory.createDataSource(), headersProvider)
}

@OptIn(UnstableApi::class)
private class MkvSeekHeadPatchingDataSource(
    private val upstream: DataSource,
    private val headersProvider: () -> Map<String, String>
) : DataSource {

    private var currentUri: String = ""
    private var readPosition: Long = 0L
    private var activePatch: MkvSeekHeadFix.BytePatch? = null
    private var candidateForInspect: Boolean = false
    private var magicInspected: Boolean = false
    private val magicBuf = ByteArray(4)
    private var magicFilled: Int = 0

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        currentUri = dataSpec.uri.toString()
        readPosition = dataSpec.position
        activePatch = MkvSeekHeadFix.getCachedPatch(currentUri)
        candidateForInspect = activePatch == null && isCandidateMkvUri(currentUri)
        magicInspected = activePatch != null
        magicFilled = 0
        return upstream.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val bytesRead = upstream.read(buffer, offset, length)
        if (bytesRead <= 0) return bytesRead

        val startPos = readPosition
        readPosition += bytesRead

        if (candidateForInspect && !magicInspected && startPos < 4L) {
            val endPos = min(4L, startPos + bytesRead)
            val copyStart = startPos.toInt()
            val copyLen = (endPos - startPos).toInt()
            if (copyLen > 0) {
                System.arraycopy(buffer, offset, magicBuf, copyStart, copyLen)
                if (copyStart + copyLen > magicFilled) {
                    magicFilled = copyStart + copyLen
                }
            }
            if (magicFilled >= 4) {
                magicInspected = true
                candidateForInspect = false
                if (MkvSeekHeadFix.startsWithEbmlMagic(magicBuf, 0)) {
                    val uriStr = currentUri
                    activePatch = if (uriStr.startsWith("http://", ignoreCase = true) ||
                        uriStr.startsWith("https://", ignoreCase = true)
                    ) {
                        MkvSeekHeadFix.resolvePatchForRemoteUrl(uriStr, headersProvider())
                    } else if (uriStr.startsWith("file://", ignoreCase = true)) {
                        val path = Uri.parse(uriStr).path
                        if (!path.isNullOrBlank()) MkvSeekHeadFix.resolvePatchForLocalFile(File(path)) else null
                    } else {
                        null
                    }
                }
            }
        }

        activePatch?.applyTo(buffer, offset, startPos, bytesRead)
        return bytesRead
    }

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        currentUri = ""
        readPosition = 0L
        activePatch = null
        candidateForInspect = false
        magicInspected = false
        magicFilled = 0
        upstream.close()
    }

    private fun isCandidateMkvUri(uri: String): Boolean {
        if (uri.isBlank()) return false
        val lowerPath = uri.substringBefore('?').substringBefore('#').lowercase()
        val isSupportedScheme = lowerPath.startsWith("http://") ||
            lowerPath.startsWith("https://") ||
            lowerPath.startsWith("file://")
        if (!isSupportedScheme) return false
        if (lowerPath.endsWith(".mkv")) return true
        // Skip clearly non-MKV media/text extensions immediately (zero overhead)
        val nonMkvExts = listOf(
            ".m3u8", ".mpd", ".mp4", ".m4v", ".mov", ".webm",
            ".ts", ".m4s", ".vtt", ".srt", ".ass", ".ssa",
            ".aac", ".mp3", ".jpg", ".jpeg", ".png", ".webp"
        )
        return nonMkvExts.none { lowerPath.endsWith(it) }
    }
}
