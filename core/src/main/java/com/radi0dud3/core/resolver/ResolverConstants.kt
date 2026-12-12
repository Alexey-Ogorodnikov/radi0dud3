package com.radi0dud3.core.resolver

object ResolverConstants {
    val STREAM_EXT = listOf(".mp3", ".aac", ".ogg", ".opus", ".mp4")
    val PLAYLIST_EXT = listOf(".m3u", ".pls", ".xspf")
    val HLS_EXT = listOf(".m3u8")

    val STATION_PREFIXES = listOf(
        "sd90", "nashashlyki", "gop", "1980", "naft",
        "russiangold", "record", "christmas-radio", "ruszima",
    )

    val BLOCKED_HOSTS = listOf(
        "youtube.com", "youtu.be", "music.youtube.com",
        "open.spotify.com", "spotify.com",
        "vk.com", "vk.ru", "vkvideo.ru", "m.vk.com",
    )

    val SKIP_EXT = listOf(
        ".js", ".css", ".png", ".jpg", ".jpeg", ".gif",
        ".svg", ".webp", ".ico", ".woff", ".woff2",
    )

    val UUID_RE = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}", RegexOption.IGNORE_CASE)
    val AUDIO_HREF_RE = Regex("""(?:href|src|content|data-src|data-url)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    val URL_IN_TEXT_RE = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
    val TITLE_RE = Regex("<title[^>]*>([^<]+)", RegexOption.IGNORE_CASE)
    val OG_AUDIO_RE = Regex("""<meta[^>]+(?:property|name)=["']og:audio["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    val OG_AUDIO_RE_REV = Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']og:audio["']""", RegexOption.IGNORE_CASE)
    val AUDIO_SRC_RE = Regex("""<audio[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    val ICY_NAME_RE = Regex("""icy-name:\s*(.+)""", RegexOption.IGNORE_CASE)
}
