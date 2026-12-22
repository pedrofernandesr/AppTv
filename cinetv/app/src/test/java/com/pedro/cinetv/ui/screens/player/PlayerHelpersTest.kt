package com.pedro.cinetv.ui.screens.player

import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import com.pedro.cinetv.data.model.StreamSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerHelpersTest {

    @Test
    fun safeSeekHandlesTimeUnsetAndBoundsCorrectly() {
        assertEquals(40_000L, computeSafeSeekPosition(30_000L, C.TIME_UNSET, 10_000L))
        assertEquals(0L, computeSafeSeekPosition(5_000L, C.TIME_UNSET, -10_000L))
        assertEquals(40_000L, computeSafeSeekPosition(30_000L, 0L, 10_000L))
        assertEquals(120_000L, computeSafeSeekPosition(115_000L, 120_000L, 10_000L))
        assertEquals(0L, computeSafeSeekPosition(5_000L, 120_000L, -10_000L))
    }

    @Test
    fun inferMimeTypeAvoidsForcingUnknownStreams() {
        assertEquals(
            MimeTypes.APPLICATION_M3U8,
            inferMimeType(StreamSource(file = "https://cdn.example/master.m3u8", type = ""))
        )
        assertEquals(
            MimeTypes.APPLICATION_MP4,
            inferMimeType(StreamSource(file = "https://cdn.example/video.mp4", type = ""))
        )
        assertEquals(
            MimeTypes.APPLICATION_M3U8,
            inferMimeType(StreamSource(file = "https://cdn.example/stream", type = "hls"))
        )
        assertNull(
            inferMimeType(StreamSource(file = "https://cdn.example/stream?id=123", type = ""))
        )
    }
}
