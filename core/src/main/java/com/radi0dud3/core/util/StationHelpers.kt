package com.radi0dud3.core.util

import com.radi0dud3.core.model.CatalogPreset
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.model.Track
import com.radi0dud3.core.model.sameId
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val RECORD_ORIGIN = "https://www.radiorecord.ru"

fun absolutizeMediaUrl(url: String): String {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return ""
    if (Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(trimmed)) return trimmed
    if (trimmed.startsWith("//")) return "https:$trimmed"
    if (trimmed.startsWith("/")) return "$RECORD_ORIGIN$trimmed"
    return trimmed
}

fun artworkOf(station: Station): String {
    val raw = station.track?.image200 ?: station.track?.image100 ?: station.icon
    return absolutizeMediaUrl(raw)
}

data class TrackLabel(val artist: String, val rest: String, val muted: Boolean)

fun trackLabel(track: Track?): TrackLabel {
    if (track?.artist.isNullOrBlank()) {
        return TrackLabel(artist = "", rest = "No data", muted = true)
    }
    val song = track?.song.orEmpty()
    val extra = if (track?.noShow == true) " (service)" else ""
    val rest = if (song.isEmpty()) extra else " — $song$extra"
    return TrackLabel(
        artist = track!!.artist!!,
        rest = rest,
        muted = false,
    )
}

fun trackLine(track: Track?): String {
    val label = trackLabel(track)
    if (label.muted) return ""
    return "${label.artist}${label.rest}"
}

fun stationSite(station: Station): String {
    if (!station.custom) return ""
    return displayHost(station.page).ifEmpty { displayHost(station.stream) }
}

fun stationFacts(station: Station): String {
    if (!station.custom) return ""
    val place = listOf(station.state, station.country).filter { it.isNotBlank() }.joinToString(", ")
    val rate = if (station.bitrate > 0) "${station.bitrate} kbps" else ""
    val format = listOf(station.codec.uppercase(), rate).filter { it.isNotBlank() }.joinToString(" ")
    return listOf(place, station.language, format, station.tags)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
}

fun parseStreamTitle(raw: String): Track? {
    val text = raw.trim().trim('"')
    if (text.isEmpty()) return null
    val parts = text.split(" - ", limit = 2)
    val artist = parts[0].trim()
    if (artist.isEmpty()) return null
    val song = parts.getOrNull(1)?.trim().orEmpty()
    return Track(artist = artist, song = song.ifEmpty { null })
}

fun normalizeBitrate(value: Int): Int = when {
    value <= 0 -> 0
    value >= 1000 -> value / 1000
    else -> value
}

fun displayHost(url: String): String {
    val host = try {
        URI(url.trim()).host?.lowercase().orEmpty()
    } catch (_: Exception) {
        ""
    }
    return host.removePrefix("www.")
}

fun stationDetail(station: Station): String {
    val track = trackLabel(station.track)
    if (!track.muted) return "${track.artist}${track.rest}"
    val pageHost = displayHost(station.page)
    if (pageHost.isNotEmpty()) return pageHost
    val streamHost = displayHost(station.stream)
    if (streamHost.isNotEmpty()) return streamHost
    if (station.tooltip.isNotBlank()) return station.tooltip.trim()
    return track.rest
}

fun formatUpdatedAt(updatedAt: Long?): String {
    if (updatedAt == null || updatedAt == 0L) return ""
    val fmt = SimpleDateFormat("hh:mm:ss a", Locale.US)
    return fmt.format(Date(updatedAt * 1000))
}

data class HomeStatus(val text: String, val live: Boolean, val error: Boolean)

fun homeStatus(playError: String, fetchFailed: Boolean, stamp: String): HomeStatus = when {
    playError.isNotEmpty() -> HomeStatus(playError, live = false, error = true)
    fetchFailed -> HomeStatus("Error", live = false, error = true)
    stamp.isNotEmpty() -> HomeStatus(stamp, live = true, error = false)
    else -> HomeStatus("Loading…", live = false, error = false)
}

fun findStationById(stations: List<Station>, id: String?): Station? {
    if (id == null) return null
    return stations.find { sameId(it.id, id) }
}

fun withoutHiddenStations(stations: List<Station>, hiddenIds: Set<String>): List<Station> {
    if (hiddenIds.isEmpty()) return stations
    return stations.filter { it.id.isNotEmpty() && it.id !in hiddenIds }
}

fun shouldStopForListChange(
    playingId: String?,
    customIds: Set<String>,
    hiddenIds: Set<String>,
    catalog: CatalogPreset = CatalogPreset.RECORD,
): Boolean {
    if (playingId.isNullOrBlank()) return false
    if (playingId in hiddenIds) return true
    if (playingId.startsWith("custom-")) return playingId !in customIds
    val popular = playingId.startsWith("popular-")
    return if (catalog == CatalogPreset.POPULAR) !popular else popular
}

fun resolveUserMessage(err: Throwable?, fallback: String = "Could not add"): String {
    val msg = err?.message
    return if (!msg.isNullOrBlank()) msg else fallback
}
