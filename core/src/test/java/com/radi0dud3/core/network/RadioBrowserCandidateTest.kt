package com.radi0dud3.core.network

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RadioBrowserCandidateTest {
    @Test
    fun radioBrowserToCandidate_readsCatalogFields() {
        val item = JsonObject(
            mapOf(
                "name" to JsonPrimitive("Retro Rádió"),
                "url_resolved" to JsonPrimitive("https://icast.connectmedia.hu/5001/live.mp3"),
                "homepage" to JsonPrimitive("http://www.retroradio.hu/"),
                "country" to JsonPrimitive("Hungary"),
                "state" to JsonPrimitive("Budapest"),
                "language" to JsonPrimitive("hungarian"),
                "tags" to JsonPrimitive("pop,retro"),
                "codec" to JsonPrimitive("MP3"),
                "bitrate" to JsonPrimitive(128),
            ),
        )
        val candidate = radioBrowserToCandidate(item)
        assertEquals("Hungary", candidate.country)
        assertEquals("Budapest", candidate.state)
        assertEquals("hungarian", candidate.language)
        assertEquals("pop,retro", candidate.tags)
        assertEquals("MP3", candidate.codec)
        assertEquals(128, candidate.bitrate)
        assertEquals("http://www.retroradio.hu/", candidate.page)
    }
}
