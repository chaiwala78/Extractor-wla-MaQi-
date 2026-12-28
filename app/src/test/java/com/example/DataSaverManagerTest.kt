package com.example

import com.example.data.DataSaverManager
import com.example.data.extractor.DirectStreamResolver
import com.example.data.extractor.ExtractedStreamLink
import com.example.ui.player.PlayerBufferProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataSaverManagerTest {

    private fun link(
        id: String,
        quality: String,
        sizeBytes: Long = 0L,
        url: String = "https://example.com/$id.mp4",
        audio: String = "Hindi Dub"
    ) = ExtractedStreamLink(
        id = id,
        name = "$quality · $audio",
        quality = quality,
        url = url,
        type = "mp4",
        audio = audio,
        sizeBytes = sizeBytes
    )

    @Test
    fun drops4k2160pUhd_whenDataSaverFilteringApplied() {
        val l4k = link("l4k", "4K", 1_500_000_000L)
        val l2160 = link("l2160", "2160p", 1_800_000_000L)
        val lUhd = link("luhd", "UHD HDR", 2_000_000_000L)
        val l1080 = link("l1080", "1080p", 1_200_000_000L)
        val l720 = link("l720", "720p", 600_000_000L)

        val result = DataSaverManager.filterLinksForDataSaver(
            links = listOf(l4k, l2160, lUhd, l1080, l720),
            isMovie = true
        )

        assertEquals(listOf("l1080", "l720"), result.map { it.id })
        assertFalse(DataSaverManager.isLinkAllowed(l4k, isMovie = true))
        assertFalse(DataSaverManager.isLinkAllowed(l2160, isMovie = true))
        assertFalse(DataSaverManager.isLinkAllowed(lUhd, isMovie = true))
        assertTrue(DataSaverManager.isLinkAllowed(l1080, isMovie = true))
        assertTrue(DataSaverManager.isLinkAllowed(l720, isMovie = true))
    }

    @Test
    fun movieSizeCap_dropsOver2_5Gb_keepsAtOrUnder() {
        val over = link("over", "1080p", DataSaverManager.MAX_MOVIE_BYTES + 1L)
        val exact = link("exact", "1080p", DataSaverManager.MAX_MOVIE_BYTES)
        val under = link("under", "720p", 1_200_000_000L)
        val unknown = link("unknown", "1080p", 0L)

        val result = DataSaverManager.filterLinksForDataSaver(
            links = listOf(over, exact, under, unknown),
            isMovie = true
        )

        assertEquals(listOf("exact", "under", "unknown"), result.map { it.id })
        assertFalse(DataSaverManager.isLinkAllowed(over, isMovie = true))
        assertTrue(DataSaverManager.isLinkAllowed(exact, isMovie = true))
        assertTrue(DataSaverManager.isLinkAllowed(under, isMovie = true))
    }

    @Test
    fun episodeSizeCap_dropsOver800Mb_keepsAtOrUnder() {
        val over = link("over", "1080p", DataSaverManager.MAX_EPISODE_BYTES + 1L)
        val exact = link("exact", "1080p", DataSaverManager.MAX_EPISODE_BYTES)
        val under = link("under", "720p", 450_000_000L)

        val result = DataSaverManager.filterLinksForDataSaver(
            links = listOf(over, exact, under),
            isMovie = false
        )

        assertEquals(listOf("exact", "under"), result.map { it.id })
        assertFalse(DataSaverManager.isLinkAllowed(over, isMovie = false))
        assertTrue(DataSaverManager.isLinkAllowed(exact, isMovie = false))
        assertTrue(DataSaverManager.isLinkAllowed(under, isMovie = false))
    }

    @Test
    fun safetyFallback_returnsSmallestNon4kWhenAllExceedCap() {
        val huge4k = link("huge4k", "2160p", 3_000_000_000L)
        val big1080 = link("big1080", "1080p", 4_500_000_000L)
        val smaller1080 = link("smaller1080", "1080p", 3_200_000_000L)

        val result = DataSaverManager.filterLinksForDataSaver(
            links = listOf(huge4k, big1080, smaller1080),
            isMovie = true
        )

        assertEquals(1, result.size)
        assertEquals("smaller1080", result.first().id)
    }

    @Test
    fun safetyFallback_returnsSmallest4kWhenOnly4kAvailable() {
        val big4k = link("big4k", "4K", 12_000_000_000L)
        val small4k = link("small4k", "2160p", 5_500_000_000L)
        val unknown4k = link("unknown4k", "UHD", 0L)

        val result = DataSaverManager.filterLinksForDataSaver(
            links = listOf(big4k, small4k, unknown4k),
            isMovie = true
        )

        assertEquals(1, result.size)
        assertEquals("small4k", result.first().id)
    }

    @Test
    fun safetyFallback_handlesEmptyInputAndUnknownSizes() {
        assertTrue(DataSaverManager.filterLinksForDataSaver(emptyList(), isMovie = true).isEmpty())

        val first4k = link("first4k", "4K", 0L)
        val second4k = link("second4k", "2160p", 0L)
        val fallback = DataSaverManager.filterLinksForDataSaver(listOf(first4k, second4k), isMovie = false)
        assertEquals(1, fallback.size)
        assertEquals("first4k", fallback.first().id)
    }

    @Test
    fun offMode_preserves4kAndFullBuffersAndRanking() {
        val l4k = link("hdhub_api_4k", "2160p", 8_000_000_000L)
        val l1080 = link("hdhub_api_1080", "1080p", 2_000_000_000L)
        val lS31 = link("w2m_s31_720", "720p", 500_000_000L)

        val rankedOff = DirectStreamResolver.rankUnifiedStreams(
            links = listOf(lS31, l4k, l1080),
            isAnime = false,
            preferredAudio = "hi",
            dataSaverEnabled = false
        )
        assertEquals(listOf("hdhub_api_1080", "hdhub_api_4k", "w2m_s31_720"), rankedOff.map { it.id })

        val rankedOn = DirectStreamResolver.rankUnifiedStreams(
            links = listOf(l1080, lS31),
            isAnime = false,
            preferredAudio = "hi",
            dataSaverEnabled = true
        )
        assertEquals(listOf("w2m_s31_720", "hdhub_api_1080"), rankedOn.map { it.id })

        val fullProfile = PlayerBufferProfiles.resolveProfile("https://cdn.example.com/movie.mkv", dataSaver = false)
        val saverProfile = PlayerBufferProfiles.resolveProfile("https://cdn.example.com/movie.mkv", dataSaver = true)
        assertTrue(fullProfile.maxBufferMs >= 45_000)
        assertTrue(saverProfile.maxBufferMs <= 25_000)
        assertTrue(saverProfile.minBufferMs <= 10_000)
    }
}
