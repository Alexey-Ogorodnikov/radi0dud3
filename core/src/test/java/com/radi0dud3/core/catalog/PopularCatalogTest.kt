package com.radi0dud3.core.catalog

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PopularCatalogTest {
    @Test
    fun distinctHttpsStations() {
        val stations = PopularCatalog.stations
        assertEquals(18, stations.size)
        assertEquals(
            listOf(
                "popular-cumbia-90s",
                "popular-la-mega",
                "popular-technobase",
                "popular-intense-radio",
                "popular-los40-dance",
                "popular-dance-wave-retro",
                "popular-poptron",
            ),
            stations.take(7).map { it.id },
        )
        val chile = stations.first { it.id == "popular-la-retro-80s-chile" }
        assertEquals("La Retro 80s Chile", chile.title)
        assertEquals("https://s2.radio.co:80/s9ecef4f68/listen", chile.stream)
        assertEquals("Chile", chile.country)
        assertEquals(stations.size, stations.map { it.id }.distinct().size)
        assertTrue(stations.all { it.id.startsWith("popular-") })
        assertTrue(stations.all { it.stream.startsWith("https://") })
        assertTrue(stations.all { it.title.isNotBlank() })
        assertTrue(stations.none { it.custom })
    }
}
