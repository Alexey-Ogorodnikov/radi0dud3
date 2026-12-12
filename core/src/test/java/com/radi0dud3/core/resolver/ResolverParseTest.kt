package com.radi0dud3.core.resolver

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ResolverParseTest {
    @Test
    fun `parseM3u extracts urls`() {
        val text = "#EXTM3U\nhttp://a.com/1.mp3\nhttp://a.com/2.mp3"
        val urls = parsePlaylist(text, "https://base.com/x.m3u")
        assertEquals(2, urls.size)
        assertEquals("http://a.com/1.mp3", urls[0])
    }

    @Test
    fun `isHlsText detects manifest`() {
        assertTrue(isHlsText("#EXT-X-STREAM-INF\n", "application/vnd.apple.mpegurl"))
        assertTrue(isHlsText("#EXT-X-TARGETDURATION:10\n", ""))
    }

    @Test
    fun `htmlTitle strips suffix`() {
        val html = "<title>My Station | Radio</title>"
        assertEquals("My Station", htmlTitle(html))
    }

    @Test
    fun `isAudioType detects icy headers`() {
        assertTrue(isAudioType("application/octet-stream", mapOf("icy-name" to "Test")))
        assertFalse(isAudioType("text/html", emptyMap()))
    }
}
