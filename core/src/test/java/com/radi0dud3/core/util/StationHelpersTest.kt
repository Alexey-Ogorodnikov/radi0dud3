package com.radi0dud3.core.util

import com.radi0dud3.core.model.CatalogPreset
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.model.Track
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class StationHelpersTest {
    @Test
    fun absolutizeMediaUrl_handlesRelative() {
        assertEquals("https://www.radiorecord.ru/local/x.jpg", absolutizeMediaUrl("/local/x.jpg"))
        assertEquals("https://cdn/x.jpg", absolutizeMediaUrl("https://cdn/x.jpg"))
    }

    @Test
    fun trackLabel_noArtist() {
        val label = trackLabel(null)
        assertTrue(label.muted)
        assertEquals("No data", label.rest)
    }

    @Test
    fun trackLabel_withArtist() {
        val label = trackLabel(Track(artist = "A", song = "B"))
        assertEquals("A", label.artist)
        assertEquals(" — B", label.rest)
    }

    @Test
    fun stationDetail_prefersTrackThenPageHostThenStreamHost() {
        val withTrack = Station(
            id = "1",
            title = "Record",
            stream = "https://stream.example/a",
            page = "https://www.radiorecord.ru/station/gop",
            track = Track(artist = "KOSHEEN", song = "Catch"),
        )
        assertEquals("KOSHEEN — Catch", stationDetail(withTrack))

        val withPage = Station(
            id = "custom-1",
            title = "Retro Rádió",
            stream = "https://icast.connectmedia.hu/5001/live.mp3",
            page = "http://www.retroradio.hu/",
            custom = true,
        )
        assertEquals("retroradio.hu", stationDetail(withPage))

        val streamOnly = withPage.copy(page = "")
        assertEquals("icast.connectmedia.hu", stationDetail(streamOnly))
    }

    @Test
    fun homeStatus_playError() {
        val s = homeStatus("Stream failed", false, "")
        assertTrue(s.error)
        assertEquals("Stream failed", s.text)
    }

    @Test
    fun withoutHiddenStations_dropsHiddenCatalogIds() {
        val stations = listOf(
            Station(id = "15016", title = "Гоп FM", stream = "https://gop"),
            Station(id = "1", title = "Супердискотека 90-х", stream = "https://sd90"),
            Station(id = "custom-1", title = "Mine", stream = "https://mine", custom = true),
        )
        val visible = withoutHiddenStations(stations, setOf("15016"))
        assertEquals(listOf("1", "custom-1"), visible.map { it.id })
    }

    @Test
    fun withoutHiddenStations_keepsListWhenNothingHidden() {
        val stations = listOf(Station(id = "1", title = "Record", stream = "https://record"))
        assertEquals(stations, withoutHiddenStations(stations, emptySet()))
    }

    @Test
    fun parseStreamTitle_splitsArtistAndSong() {
        val track = parseStreamTitle("The Tractors - Baby Likes To Rock It")
        assertEquals("The Tractors", track?.artist)
        assertEquals("Baby Likes To Rock It", track?.song)
        assertEquals("БЛЕСТЯЩИЕ", parseStreamTitle("БЛЕСТЯЩИЕ - ЧА ЧА ЧА")?.artist)
        assertEquals(null, parseStreamTitle("   "))
    }

    @Test
    fun stationFacts_joinsPlaceLanguageFormatAndTags() {
        val station = Station(
            id = "custom-1",
            title = "Retro Rádió",
            stream = "https://stream",
            custom = true,
            state = "Budapest",
            country = "Hungary",
            language = "hungarian",
            codec = "MP3",
            bitrate = 128,
            tags = "pop,retro",
        )
        assertEquals(
            "Budapest, Hungary · hungarian · MP3 128 kbps · pop,retro",
            stationFacts(station),
        )
    }

    @Test
    fun shouldStopForListChange_dropsMissingCustomAndHiddenCatalog() {
        val custom = setOf("custom-a")
        val hidden = setOf("record-1")
        assertFalse(shouldStopForListChange(null, custom, hidden))
        assertFalse(shouldStopForListChange("custom-a", custom, hidden))
        assertTrue(shouldStopForListChange("custom-b", custom, hidden))
        assertFalse(shouldStopForListChange("record-2", custom, hidden))
        assertTrue(shouldStopForListChange("record-1", custom, hidden))
        assertTrue(shouldStopForListChange("popular-mango", custom, hidden, CatalogPreset.RECORD))
        assertFalse(shouldStopForListChange("popular-mango", custom, emptySet(), CatalogPreset.POPULAR))
        assertTrue(shouldStopForListChange("15016", custom, emptySet(), CatalogPreset.POPULAR))
    }
}
