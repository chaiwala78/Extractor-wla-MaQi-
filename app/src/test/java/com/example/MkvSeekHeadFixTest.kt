package com.example

import com.example.ui.player.MkvSeekHeadFix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class MkvSeekHeadFixTest {

    private fun buildLayoutBMkvHead(
        secondarySeekHeadRelPos: Long,
        voidPayloadBytes: Int? = null,
        posByteLen: Int = 4
    ): Pair<ByteArray, Long> {
        val baos = ByteArrayOutputStream()
        // EBML header (minimal): 1A 45 DF A3, size 0x81, 0x00 (total 6 bytes)
        baos.write(byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte(), 0x81.toByte(), 0x00))
        // Segment header: 18 53 80 67, unknown size 0x01 FF FF FF FF FF FF FF (12 bytes)
        baos.write(
            byteArrayOf(
                0x18, 0x53, 0x80.toByte(), 0x67,
                0x01, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
                0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte()
            )
        )
        val segDataStart = baos.size().toLong()

        // Seek entry pointing to secondary SeekHead (0x114D9B74)
        val seekPayload = ByteArrayOutputStream().apply {
            // SeekID: 53 AB 84 11 4D 9B 74
            write(byteArrayOf(0x53, 0xAB.toByte(), 0x84.toByte(), 0x11, 0x4D, 0x9B.toByte(), 0x74))
            // SeekPosition: 53 AC (0x80|posByteLen) <value>
            write(byteArrayOf(0x53, 0xAC.toByte(), (0x80 or posByteLen).toByte()))
            for (i in posByteLen - 1 downTo 0) {
                write(((secondarySeekHeadRelPos ushr (i * 8)) and 0xFFL).toInt())
            }
        }.toByteArray()

        val seekElem = ByteArrayOutputStream().apply {
            write(byteArrayOf(0x4D, 0xBB.toByte(), (0x80 or seekPayload.size).toByte()))
            write(seekPayload)
        }.toByteArray()

        // Primary SeekHead
        baos.write(byteArrayOf(0x11, 0x4D, 0x9B.toByte(), 0x74, (0x80 or seekElem.size).toByte()))
        baos.write(seekElem)

        // Optional Void padding element immediately after SeekHead
        if (voidPayloadBytes != null) {
            baos.write(byteArrayOf(0xEC.toByte(), (0x80 or voidPayloadBytes).toByte()))
            baos.write(ByteArray(voidPayloadBytes))
        }

        // Info element placeholder (0x1549A966)
        baos.write(byteArrayOf(0x15, 0x49, 0xA9.toByte(), 0x66, 0x84.toByte(), 0x01, 0x02, 0x03, 0x04))
        return baos.toByteArray() to segDataStart
    }

    private fun buildSecondarySeekHeadWithCues(cuesRelPos: Long, posByteLen: Int = 5): ByteArray {
        val seekPayload = ByteArrayOutputStream().apply {
            // SeekID: Cues (0x1C53BB6B)
            write(byteArrayOf(0x53, 0xAB.toByte(), 0x84.toByte(), 0x1C, 0x53, 0xBB.toByte(), 0x6B))
            write(byteArrayOf(0x53, 0xAC.toByte(), (0x80 or posByteLen).toByte()))
            for (i in posByteLen - 1 downTo 0) {
                write(((cuesRelPos ushr (i * 8)) and 0xFFL).toInt())
            }
        }.toByteArray()
        val seekElem = ByteArrayOutputStream().apply {
            write(byteArrayOf(0x4D, 0xBB.toByte(), (0x80 or seekPayload.size).toByte()))
            write(seekPayload)
        }.toByteArray()
        return ByteArrayOutputStream().apply {
            write(byteArrayOf(0x11, 0x4D, 0x9B.toByte(), 0x74, (0x80 or seekElem.size).toByte()))
            write(seekElem)
        }.toByteArray()
    }

    private fun applyAndVerify(head: ByteArray, secondaryAbs: Long, secondarySlice: ByteArray, expectedCuesRel: Long): ByteArray {
        val patch = MkvSeekHeadFix.resolvePatch(head) { absOff, _ ->
            if (absOff == secondaryAbs) secondarySlice else null
        }
        assertNotNull("Expected a BytePatch for Layout-B MKV", patch)
        val patched = head.copyOf()
        patch!!.applyTo(patched, 0, 0L, patched.size)
        assertEquals("Patched buffer must keep exact length", head.size, patched.size)

        // Verify patched header is now detected as a normal Layout-A MKV with primary Cues!
        val report = MkvSeekHeadFix.inspectLocalHeadForTest(patched)
        assertTrue("Patched MKV must have primary Cues", report.hasPrimaryCues)
        assertFalse("Patched MKV must no longer need workaround", report.needsSecondarySeekWorkaround)
        assertEquals(report.segmentDataStart + expectedCuesRel, report.resolvedCuesOffset)
        return patched
    }

    @Test
    fun inPlacePatch_under4GbWithoutVoidPadding() {
        val secRel = 0x677D52E0L // ~1.73 GB
        val cuesRel = 0x677A2000L
        val (head, segStart) = buildLayoutBMkvHead(secRel, voidPayloadBytes = null, posByteLen = 4)
        val secSlice = buildSecondarySeekHeadWithCues(cuesRel, posByteLen = 4)
        val patched = applyAndVerify(head, segStart + secRel, secSlice, cuesRel)
        // Info element after SeekHead must remain untouched byte-for-byte
        val infoStart = head.size - 9
        assertTrue(head.copyOfRange(infoStart, head.size).contentEquals(patched.copyOfRange(infoStart, patched.size)))
    }

    @Test
    fun inPlacePatch_under4GbWithVoidPadding() {
        val secRel = 0xDC834589L // ~3.4 GB
        val cuesRel = 0xDC801234L
        val (head, segStart) = buildLayoutBMkvHead(secRel, voidPayloadBytes = 46, posByteLen = 4)
        val secSlice = buildSecondarySeekHeadWithCues(cuesRel, posByteLen = 4)
        applyAndVerify(head, segStart + secRel, secSlice, cuesRel)
    }

    @Test
    fun voidExpansionPatch_over4GbFile() {
        val secRel = 0xF0000000L // fits in 4B
        val cuesRel = 0x1_0B80_0000L // ~4.18 GB -> requires 5 bytes!
        val (head, segStart) = buildLayoutBMkvHead(secRel, voidPayloadBytes = 51, posByteLen = 4)
        val secSlice = buildSecondarySeekHeadWithCues(cuesRel, posByteLen = 5)
        val patched = applyAndVerify(head, segStart + secRel, secSlice, cuesRel)
        // Info element right after Void must stay untouched
        val infoStart = head.size - 9
        assertTrue(head.copyOfRange(infoStart, head.size).contentEquals(patched.copyOfRange(infoStart, patched.size)))
    }

    @Test
    fun layoutAMkv_returnsNullPatch() {
        val cuesRel = 0x677A2000L
        val (layoutB, segStart) = buildLayoutBMkvHead(0x677D52E0L, voidPayloadBytes = 20, posByteLen = 4)
        val secSlice = buildSecondarySeekHeadWithCues(cuesRel, posByteLen = 4)
        val layoutA = applyAndVerify(layoutB, segStart + 0x677D52E0L, secSlice, cuesRel)
        val secondPass = MkvSeekHeadFix.resolvePatch(layoutA) { _, _ -> null }
        assertNull("Already-seekable Layout-A MKV should not be patched", secondPass)
    }
}
