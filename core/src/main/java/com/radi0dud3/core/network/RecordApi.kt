package com.radi0dud3.core.network

import com.radi0dud3.core.model.Station
import com.radi0dud3.core.model.Track
import com.radi0dud3.core.resolver.ResolverConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import javax.inject.Inject
import javax.inject.Singleton

private const val RECORD_API = "https://www.radiorecord.ru/api"

internal fun JsonObject.str(key: String): String {
    val prim = this[key] as? JsonPrimitive ?: return ""
    return prim.contentOrNull.orEmpty()
}

internal fun jsonIdToString(el: JsonElement): String? {
    val prim = el as? JsonPrimitive ?: return null
    return prim.contentOrNull
}

internal fun parseRecordTrack(el: JsonElement): Track? {
    val obj = el as? JsonObject ?: return null
    return Track(
        artist = obj.str("artist").ifEmpty { null },
        song = obj.str("song").ifEmpty { null },
        image200 = obj.str("image200").ifEmpty { null },
        image100 = obj.str("image100").ifEmpty { null },
        noShow = obj.str("noShow").toBooleanStrictOrNull(),
    )
}

internal fun filterRecordCatalog(stations: JsonArray): List<JsonObject> {
    val byPrefix = stations.mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val prefix = obj.str("prefix")
        if (prefix.isEmpty()) null else prefix to obj
    }.toMap()
    return ResolverConstants.STATION_PREFIXES.mapNotNull { byPrefix[it] }
}

internal fun findRecordStationByPrefix(stations: JsonArray, prefix: String): JsonObject? {
    val want = prefix.trim().lowercase()
    if (want.isEmpty()) return null
    return stations.mapNotNull { it as? JsonObject }.firstOrNull { obj ->
        obj.str("prefix").equals(want, ignoreCase = true)
    }
}

internal fun parseStationsArray(root: JsonElement): JsonArray {
    val obj = root as? JsonObject ?: return JsonArray(emptyList())
    val result = obj["result"] as? JsonObject ?: return JsonArray(emptyList())
    return result["stations"] as? JsonArray ?: JsonArray(emptyList())
}

internal fun parseNowList(root: JsonElement): JsonArray {
    val obj = root as? JsonObject ?: return JsonArray(emptyList())
    return obj["result"] as? JsonArray ?: JsonArray(emptyList())
}

fun pickRecordStream(obj: JsonObject): String {
    return obj.str("stream_320").ifEmpty { obj.str("stream_128").ifEmpty { obj.str("stream_64") } }
}

internal fun jsonObjectToStation(s: JsonObject, track: Track? = null): Station {
    val id = s["id"]?.let { jsonIdToString(it) }.orEmpty()
    return Station(
        id = id,
        prefix = s.str("prefix").ifEmpty { null },
        title = s.str("title"),
        tooltip = s.str("tooltip"),
        icon = s.str("icon_fill_white").ifEmpty { s.str("icon_fill_colored") },
        stream = pickRecordStream(s),
        page = s.str("shareUrl").ifEmpty { s.str("detail_page_url") },
        track = track,
        custom = false,
        hls = false,
    )
}

internal fun mapRecordStations(catalog: List<JsonObject>, nowRoot: JsonElement): List<Station> {
    val tracks = parseNowList(nowRoot).mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val id = obj["id"]?.let { jsonIdToString(it) } ?: return@mapNotNull null
        val track = obj["track"]?.let { parseRecordTrack(it) }
        id to track
    }.toMap()

    return catalog.map { s ->
        val id = s["id"]?.let { jsonIdToString(it) }.orEmpty()
        jsonObjectToStation(s, tracks[id])
    }
}

@Singleton
class RecordApi @Inject constructor(
    private val http: HttpClient,
) {
    private var stationsCache: Pair<Long, List<Station>>? = null

    suspend fun fetchRecordCatalog(): List<Station> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        stationsCache?.let { (at, items) ->
            if (now - at < 600_000) return@withContext items
        }
        val text = http.fetchJson("$RECORD_API/stations/")
        val root = http.json.parseToJsonElement(text)
        val items = filterRecordCatalog(parseStationsArray(root)).map { jsonObjectToStation(it) }
        stationsCache = now to items
        items
    }

    suspend fun fetchRecordStationsPayload(): List<Station> = withContext(Dispatchers.IO) {
        val catalog = fetchRecordCatalog()
        val nowText = http.fetchJson("$RECORD_API/stations/now/")
        val nowRoot = http.json.parseToJsonElement(nowText)
        val tracks = parseNowList(nowRoot).mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val id = obj["id"]?.let { jsonIdToString(it) } ?: return@mapNotNull null
            id to obj["track"]?.let { parseRecordTrack(it) }
        }.toMap()
        catalog.map { station -> station.copy(track = tracks[station.id]) }
    }

    /** Any Record channel by prefix (not limited to the built-in catalog). */
    suspend fun fetchStationByPrefix(prefix: String): Station? = withContext(Dispatchers.IO) {
        val want = prefix.trim()
        if (want.isEmpty()) return@withContext null
        val text = http.fetchJson("$RECORD_API/stations/")
        val root = http.json.parseToJsonElement(text)
        findRecordStationByPrefix(parseStationsArray(root), want)?.let { jsonObjectToStation(it) }
    }
}
