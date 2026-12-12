package com.radi0dud3.core.resolver

fun isAudioType(contentType: String, headers: Map<String, String>): Boolean {
    if (contentType.startsWith("audio/") && !contentType.contains("mpegurl")) return true
    if (contentType in listOf("application/ogg", "application/octet-stream") && "icy-name" in headers) {
        return true
    }
    return "icy-name" in headers || "icy-metaint" in headers || "ice-audio-info" in headers
}

fun isHtmlType(contentType: String, body: ByteArray): Boolean {
    if (contentType.contains("html")) return true
    var start = 0
    while (start < body.size && body[start].toInt() in listOf(32, 9, 10, 13)) start++
    val end = minOf(body.size, start + 200)
    val head = buildString {
        for (i in start until end) append(body[i].toInt().toChar())
    }.lowercase()
    return head.startsWith("<!doctype html") || head.startsWith("<html")
}

fun isHlsText(text: String, contentType: String): Boolean {
    if (contentType.contains("mpegurl") && text.lowercase().contains("#ext-x-")) return true
    val low = text.lowercase()
    return low.contains("#ext-x-stream-inf") ||
        low.contains("#ext-x-media-sequence") ||
        low.contains("#ext-x-targetduration")
}

fun isPlaylistText(text: String, contentType: String, url: String): Boolean {
    if (hasExt(url, ResolverConstants.PLAYLIST_EXT)) return true
    if (listOf("mpegurl", "x-mpegurl", "scpls", "xspf", "pls").any { contentType.contains(it) }) {
        return !isHlsText(text, contentType)
    }
    val stripped = text.trimStart()
    return stripped.startsWith("[playlist]") ||
        (stripped.startsWith("<?xml") && stripped.lowercase().contains("xspf"))
}

private fun parseM3u(text: String, base: String): List<String> {
    val urls = mutableListOf<String>()
    for (raw in text.split(Regex("\r?\n"))) {
        val line = raw.trim()
        if (line.isEmpty() || line.startsWith("#")) continue
        urls.add(urlJoin(base, line))
    }
    return urls
}

private fun parsePls(text: String): List<String> {
    val urls = mutableListOf<String>()
    for (line in text.split(Regex("\r?\n"))) {
        val eq = line.indexOf('=')
        if (eq < 0) continue
        val key = line.substring(0, eq).trim().lowercase()
        val value = line.substring(eq + 1).trim()
        if (key.startsWith("file") && looksLikeUrl(value)) urls.add(value)
    }
    return urls
}

private fun parseXspf(text: String): List<String> =
    Regex("""<location>\s*([^<]+)\s*</location>""", RegexOption.IGNORE_CASE)
        .findAll(text).map { it.groupValues[1] }.toList()

fun parsePlaylist(text: String, url: String): List<String> {
    val stripped = text.trimStart()
    val found = when {
        stripped.startsWith("[playlist]") || hasExt(url, listOf(".pls")) -> parsePls(text)
        stripped.take(200).lowercase().contains("xspf") || hasExt(url, listOf(".xspf")) -> parseXspf(text)
        else -> parseM3u(text, url)
    }
    val unique = mutableListOf<String>()
    val seen = mutableSetOf<String>()
    for (item in found) {
        val trimmed = item.trim()
        if (!seen.contains(trimmed) && looksLikeUrl(trimmed)) {
            seen.add(trimmed)
            unique.add(trimmed)
        }
    }
    return unique
}

fun htmlTitle(html: String): String {
    val match = ResolverConstants.TITLE_RE.find(html) ?: return ""
    var title = match.groupValues[1].replace(Regex("\\s+"), " ").trim()
    title = title.replace(Regex("""\s*[|\-–].*$"""), "").trim()
    return title.take(80)
}

private fun collectMatches(re: Regex, html: String): List<String> =
    re.findAll(html).map { it.groupValues[1] }.toList()

fun extractFromHtml(html: String, pageUrl: String): List<String> {
    val found = mutableListOf<String>()
    found.addAll(collectMatches(ResolverConstants.OG_AUDIO_RE, html))
    found.addAll(collectMatches(ResolverConstants.OG_AUDIO_RE_REV, html))
    found.addAll(collectMatches(ResolverConstants.AUDIO_SRC_RE, html))
    found.addAll(collectMatches(ResolverConstants.AUDIO_HREF_RE, html))
    for (match in ResolverConstants.URL_IN_TEXT_RE.findAll(html)) {
        found.add(match.value.replace(Regex("[).,;]+$"), ""))
    }
    val unique = mutableListOf<String>()
    val seen = mutableSetOf<String>()
    for (item in found) {
        val trimmed = item.trim()
        if (seen.contains(trimmed) || !plausibleStream(trimmed)) continue
        seen.add(trimmed)
        unique.add(trimmed)
        if (unique.size >= 8) break
    }
    return unique
}
