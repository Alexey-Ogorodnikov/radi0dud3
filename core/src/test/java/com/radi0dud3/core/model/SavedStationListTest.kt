package com.radi0dud3.core.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SavedStationListTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun roundTripKeepsStationsAndHiddenIds() {
        val list = SavedStationList(
            stations = listOf(
                CustomStation(
                    id = "custom-1",
                    title = "Retro",
                    stream = "https://stream.example/a",
                    lastArtist = "Artist",
                    lastSong = "Song",
                ),
            ),
            hiddenStationIds = listOf("record-9"),
        )
        val back = json.decodeFromString<SavedStationList>(json.encodeToString(list))
        assertEquals(list, back)
        assertEquals("record", back.catalog)
    }

    @Test
    fun oldSnapshotWithoutCatalogStaysOnRecord() {
        val back = json.decodeFromString<SavedStationList>(
            """{"stations":[],"hiddenStationIds":["15016"]}""",
        )
        assertEquals("record", back.catalog)
        assertEquals(listOf("15016"), back.hiddenStationIds)
    }

    @Test
    fun popularCatalogRoundTrips() {
        val list = SavedStationList(catalog = "popular")
        val back = json.decodeFromString<SavedStationList>(json.encodeToString(list))
        assertEquals(CatalogPreset.POPULAR, catalogPresetFromString(back.catalog))
    }
}
