package com.radi0dud3.core.network

import com.radi0dud3.core.model.Candidate
import com.radi0dud3.core.resolver.hostOf
import com.radi0dud3.core.util.normalizeBitrate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

internal fun radioBrowserToCandidate(item: JsonObject): Candidate {
    fun clean(value: String?): String {
        val text = value?.trim().orEmpty()
        if (text.lowercase() in listOf("null", "none", "undefined")) return ""
        return text
    }
    fun text(key: String): String {
        val prim = item[key] as? JsonPrimitive ?: return ""
        return clean(prim.contentOrNull)
    }
    val stream = text("url_resolved").ifEmpty { text("url") }
    val title = text("name").ifEmpty { hostOf(stream) }.ifEmpty { "Station" }.trim()
    val hlsRaw = text("hls").lowercase()
    return Candidate(
        title = title,
        stream = stream,
        icon = text("favicon"),
        page = text("homepage"),
        hls = hlsRaw.isNotEmpty() && hlsRaw !in listOf("0", "false"),
        country = text("country"),
        state = text("state"),
        language = text("language"),
        tags = text("tags"),
        codec = text("codec"),
        bitrate = normalizeBitrate(text("bitrate").toIntOrNull() ?: 0),
    )
}

@Singleton
class RadioBrowserApi @Inject constructor(
    private val http: HttpClient,
) {
    private val fallback = "https://de1.api.radio-browser.info"
    private val servers = listOf(
        fallback,
        "https://de2.api.radio-browser.info",
        "https://fi1.api.radio-browser.info",
    )
    private var rbBase: String? = null

    fun rbStationToCandidate(item: JsonObject): Candidate = radioBrowserToCandidate(item)

    suspend fun radioBrowserJson(path: String): String {
        val ordered = buildList {
            rbBase?.let { add(it) }
            addAll(servers.filter { it != rbBase })
        }
        var lastError: Exception? = null
        for (base in ordered) {
            try {
                val data = http.fetchJson(base + path, 15_000)
                rbBase = base
                return data
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: HttpError(0, "Radio Browser unavailable")
    }

    suspend fun radioBrowserByUuid(stationUuid: String): Candidate? {
        val data = radioBrowserJson("/json/stations/byuuid/$stationUuid")
        val arr = http.json.parseToJsonElement(data)
        if (arr is JsonArray && arr.isNotEmpty()) {
            val cand = rbStationToCandidate(arr[0].jsonObject)
            return cand.stream.takeIf { it.isNotEmpty() }?.let { cand }
        }
        return null
    }

    suspend fun lookupByUrl(stream: String): Candidate? {
        if (stream.isBlank()) return null
        val data = radioBrowserJson("/json/stations/byurl?url=${java.net.URLEncoder.encode(stream, "UTF-8")}")
        val arr = http.json.parseToJsonElement(data)
        if (arr !is JsonArray || arr.isEmpty()) return null
        val cand = rbStationToCandidate(arr[0].jsonObject)
        return cand.stream.takeIf { it.isNotEmpty() }?.let { cand }
    }

    suspend fun radioBrowserByUrl(stream: String): Candidate? = try {
        lookupByUrl(stream)
    } catch (_: Exception) {
        null
    }

    suspend fun radioBrowserSearch(name: String): List<Candidate> {
        val encoded = java.net.URLEncoder.encode(name, "UTF-8")
        val data = radioBrowserJson(
            "/json/stations/search?name=$encoded&hidebroken=true&limit=100&order=clickcount&reverse=true",
        )
        val arr = http.json.parseToJsonElement(data)
        if (arr !is JsonArray) return emptyList()
        val out = mutableListOf<Candidate>()
        val seen = mutableSetOf<String>()
        for (el in arr) {
            val cand = rbStationToCandidate(el.jsonObject)
            if (cand.stream.isEmpty() || seen.contains(cand.stream)) continue
            seen.add(cand.stream)
            out.add(cand)
        }
        return out
    }
}
