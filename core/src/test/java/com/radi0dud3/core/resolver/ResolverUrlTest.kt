package com.radi0dud3.core.resolver

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ResolverUrlTest {
    @Test
    fun `parses host and joins urls`() {
        assertEquals("radio.example.com", hostOf("https://Radio.Example.com/path"))
        assertEquals("", hostOf("not-a-url"))
        assertEquals("https://a.com/stream.mp3", urlJoin("https://a.com/x/", "/stream.mp3"))
        assertTrue(hasExt("https://a.com/live.m3u8", listOf(".m3u8")))
        assertTrue(hasExt("https://a.com/live.m3u8?tok=1", listOf(".m3u8")))
        assertFalse(hasExt("https://a.com/page", listOf(".m3u8")))
    }

    @Test
    fun `looksLikeUrl requires http scheme`() {
        assertTrue(looksLikeUrl("https://a.com"))
        assertTrue(looksLikeUrl("http://a.com"))
        assertFalse(looksLikeUrl("ftp://a.com"))
        assertFalse(looksLikeUrl("Europa Plus"))
    }

    @Test
    fun `isBlocked blocks youtube spotify vk with hints`() {
        assertTrue(isBlocked("https://www.youtube.com/watch?v=1")!!.contains("YouTube"))
        assertTrue(isBlocked("https://open.spotify.com/track/1")!!.contains("Spotify"))
        assertTrue(isBlocked("https://vk.com/audio")!!.contains("VK"))
        assertTrue(isBlocked("https://tunein.com/radio/x")!!.contains("TuneIn"))
        assertNull(isBlocked("https://example.com/stream.mp3"))
    }

    @Test
    fun `detects stream-like paths and ports`() {
        assertTrue(looksLikeStreamUrl("https://x.com:8000/"))
        assertTrue(looksLikeStreamUrl("https://x.com/stream"))
        assertTrue(looksLikeStreamUrl("https://x.com/audio.mp3"))
        assertFalse(looksLikeStreamUrl("https://x.com/about"))
    }

    @Test
    fun `parses Radio Record station page prefix`() {
        assertEquals("rus", recordStationPrefix("https://radiorecord.ru/station/rus"))
        assertEquals("rus", recordStationPrefix("https://www.radiorecord.ru/station/rus/"))
        assertEquals("rus", recordStationPrefix("https://radiorecord.ru/station/rus?utm=1"))
        assertEquals("christmas-radio", recordStationPrefix("https://radiorecord.ru/station/christmas-radio"))
        assertNull(recordStationPrefix("https://radiorecord.ru/station/rus/extra"))
        assertNull(recordStationPrefix("https://example.com/station/rus"))
        assertNull(recordStationPrefix("https://radiorecord.ru/channels/rus"))
    }

    @Test
    fun `filters non-stream assets`() {
        assertFalse(plausibleStream("https://x.com/a.js"))
        assertFalse(plausibleStream("javascript:alert(1)"))
        assertTrue(plausibleStream("https://x.com/live.m3u"))
    }
}
