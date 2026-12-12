package com.radi0dud3.core.network

import com.radi0dud3.core.resolver.ResolverConstants
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class RecordMapperTest {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun pickRecordStream_prefers320() {
        val obj = JsonObject(
            mapOf(
                "stream_320" to JsonPrimitive("http://320"),
                "stream_128" to JsonPrimitive("http://128"),
            ),
        )
        assertEquals("http://320", pickRecordStream(obj))
    }

    @Test
    fun pickRecordStream_fallsBackTo128() {
        val obj = JsonObject(mapOf("stream_128" to JsonPrimitive("http://128")))
        assertEquals("http://128", pickRecordStream(obj))
    }

    @Test
    fun stationPrefixes_count() {
        assertEquals(9, ResolverConstants.STATION_PREFIXES.size)
    }

    @Test
    fun mapRecordStations_keepsPrefixOrderAndNowTrack() {
        val catalogRoot = json.parseToJsonElement(
            """
            {
              "result": {
                "stations": [
                  {
                    "id": 99,
                    "prefix": "other",
                    "title": "Ignored"
                  },
                  {
                    "id": 15016,
                    "prefix": "gop",
                    "title": "Record Gop",
                    "tooltip": "gop",
                    "icon_fill_white": "https://img/white.png",
                    "icon_fill_colored": "https://img/color.png",
                    "stream_320": "https://radiorecord.hostingradio.ru/gop96.aacp",
                    "stream_128": "https://radiorecord.hostingradio.ru/gop64.aacp",
                    "shareUrl": "https://radiorecord.ru/station/gop"
                  },
                  {
                    "id": 1,
                    "prefix": "sd90",
                    "title": "Record 90s",
                    "stream_128": "https://a/128"
                  }
                ]
              }
            }
            """.trimIndent(),
        )
        val nowRoot = json.parseToJsonElement(
            """
            {
              "result": [
                {
                  "id": 15016,
                  "track": {
                    "artist": "KOSHEEN",
                    "song": "Catch",
                    "image200": "https://img/200.jpg",
                    "noShow": false
                  }
                }
              ]
            }
            """.trimIndent(),
        )
        val catalog = filterRecordCatalog(parseStationsArray(catalogRoot))
        val stations = mapRecordStations(catalog, nowRoot)
        assertEquals(listOf("sd90", "gop"), stations.map { it.prefix })
        val gop = stations.first { it.prefix == "gop" }
        assertEquals("15016", gop.id)
        assertEquals("Record Gop", gop.title)
        assertEquals("https://radiorecord.hostingradio.ru/gop96.aacp", gop.stream)
        assertEquals("KOSHEEN", gop.track?.artist)
        assertEquals(false, gop.track?.noShow)
        assertNull(stations.first { it.prefix == "sd90" }.track)
        val cached = catalog.map { jsonObjectToStation(it) }
        assertEquals("sd90", cached[0].prefix)
        assertNull(cached[0].track)
    }

    @Test
    fun findRecordStationByPrefix_matchesAnyChannelNotJustCatalog() {
        val catalogRoot = json.parseToJsonElement(
            """
            {
              "result": {
                "stations": [
                  {
                    "id": 537,
                    "prefix": "rus",
                    "title": "Russian Mix",
                    "icon_fill_white": "https://img/rus.png",
                    "stream_320": "https://radiorecord.hostingradio.ru/rus96.aacp",
                    "shareUrl": "https://radiorecord.ru/station/rus"
                  },
                  {
                    "id": 15016,
                    "prefix": "gop",
                    "title": "Record Gop",
                    "stream_320": "https://radiorecord.hostingradio.ru/gop96.aacp"
                  }
                ]
              }
            }
            """.trimIndent(),
        )
        val stations = parseStationsArray(catalogRoot)
        assertNull(filterRecordCatalog(stations).find { it.str("prefix") == "rus" })
        val rus = findRecordStationByPrefix(stations, "RUS")
        requireNotNull(rus)
        val mapped = jsonObjectToStation(rus)
        assertEquals("537", mapped.id)
        assertEquals("rus", mapped.prefix)
        assertEquals("Russian Mix", mapped.title)
        assertEquals("https://radiorecord.hostingradio.ru/rus96.aacp", mapped.stream)
        assertNull(findRecordStationByPrefix(stations, "missing"))
        assertNull(findRecordStationByPrefix(stations, "  "))
    }

    @Test
    fun parseStationsArray_toleratesUnexpectedResultShape() {
        val root = json.parseToJsonElement("""{"result":[]}""")
        assertEquals(0, parseStationsArray(root).size)
        assertEquals(0, parseNowList(json.parseToJsonElement("""{"result":{"stations":[]}}""")).size)
    }
}
