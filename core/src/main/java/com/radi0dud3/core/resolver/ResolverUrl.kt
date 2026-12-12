package com.radi0dud3.core.resolver

import java.net.URI

fun hostOf(url: String): String = try {
    URI(url).host?.lowercase().orEmpty()
} catch (_: Exception) {
    ""
}

fun urlPath(url: String): String = try {
    URI(url).path?.lowercase().orEmpty()
} catch (_: Exception) {
    ""
}

fun urlJoin(base: String, relative: String): String = try {
    URI(base).resolve(relative).toString()
} catch (_: Exception) {
    relative
}

fun hasExt(url: String, exts: List<String>): Boolean {
    val path = urlPath(url)
    return exts.any { path.endsWith(it) }
}

fun looksLikeUrl(text: String): Boolean {
    val lower = text.lowercase()
    return lower.startsWith("http://") || lower.startsWith("https://")
}

private val RECORD_STATION_PATH = Regex("^/station/([a-z0-9_-]+)$")

/** Prefix from a Radio Record channel page (`/station/rus`), or null. */
fun recordStationPrefix(url: String): String? {
    val host = hostOf(url)
    if (host != "radiorecord.ru" && host != "www.radiorecord.ru") return null
    val path = urlPath(url).trimEnd('/')
    return RECORD_STATION_PATH.find(path)?.groupValues?.get(1)
}

fun isBlocked(url: String): String? {
    val host = hostOf(url)
    for (blocked in ResolverConstants.BLOCKED_HOSTS) {
        if (host == blocked || host.endsWith(".$blocked")) {
            return when {
                blocked.contains("youtube") || blocked == "youtu.be" ->
                    "YouTube is not a radio stream. Paste a direct audio URL or station name."
                blocked.contains("spotify") ->
                    "Spotify is not a radio stream. Paste a direct audio URL or station name."
                blocked.contains("vk") ->
                    "VK is not a radio stream. Paste a direct audio URL or station name."
                else -> "$blocked is not supported as a station source."
            }
        }
    }
    if (host == "tunein.com" || host.endsWith(".tunein.com")) {
        return "TuneIn usually does not expose a direct stream. Paste an mp3/m3u link or station name."
    }
    return null
}

fun looksLikeStreamUrl(url: String): Boolean {
    val parsed = try {
        URI(url)
    } catch (_: Exception) {
        return false
    }
    val path = parsed.path?.lowercase().orEmpty()
    if (hasExt(url, ResolverConstants.STREAM_EXT + ResolverConstants.HLS_EXT)) return true
    val port = parsed.port.takeIf { it > 0 }
    if (port != null && port in listOf(8000, 8001, 8080, 8443, 9000)) return true
    return Regex("""/(stream|listen|live|radio|icecast|play|status\.xsl)(/|$)""").containsMatchIn(path) ||
        path.endsWith(";stream.nsv") ||
        path.contains("icy")
}

fun plausibleStream(url: String): Boolean {
    if (!looksLikeUrl(url)) return false
    if (url.lowercase().startsWith("javascript:")) return false
    val path = urlPath(url)
    if (ResolverConstants.SKIP_EXT.any { path.endsWith(it) }) return false
    if (hasExt(url, ResolverConstants.STREAM_EXT + ResolverConstants.PLAYLIST_EXT + ResolverConstants.HLS_EXT)) {
        return true
    }
    return looksLikeStreamUrl(url)
}
