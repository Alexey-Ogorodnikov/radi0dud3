package com.radi0dud3.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Track(
    val artist: String? = null,
    val song: String? = null,
    @SerialName("image200") val image200: String? = null,
    @SerialName("image100") val image100: String? = null,
    val noShow: Boolean? = null,
)

@Serializable
data class Candidate(
    val title: String,
    val stream: String,
    val icon: String = "",
    val page: String = "",
    val hls: Boolean = false,
    val country: String = "",
    val state: String = "",
    val language: String = "",
    val tags: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
)

@Serializable
data class CustomStation(
    val id: String,
    val title: String,
    val stream: String,
    val icon: String = "",
    val page: String = "",
    val hls: Boolean = false,
    val country: String = "",
    val state: String = "",
    val language: String = "",
    val tags: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val catalogFetched: Boolean = false,
    val lastArtist: String = "",
    val lastSong: String = "",
)

@Serializable
data class Station(
    val id: String,
    val prefix: String? = null,
    val title: String,
    val tooltip: String = "",
    val icon: String = "",
    val stream: String,
    val page: String = "",
    val track: Track? = null,
    val custom: Boolean = false,
    val hls: Boolean = false,
    val country: String = "",
    val state: String = "",
    val language: String = "",
    val tags: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
)

@Serializable
data class NowPlaying(
    @SerialName("updated_at") val updatedAt: Long,
    val stations: List<Station>,
)

@Serializable
data class StationsFile(
    val stations: List<CustomStation> = emptyList(),
)

@Serializable
data class SavedStationList(
    val stations: List<CustomStation> = emptyList(),
    val hiddenStationIds: List<String> = emptyList(),
    val catalog: String = "record",
)

enum class CatalogPreset {
    POPULAR,
    RECORD,
}

fun catalogPresetFromString(value: String?): CatalogPreset = when (value) {
    "popular" -> CatalogPreset.POPULAR
    else -> CatalogPreset.RECORD
}

fun catalogPresetToString(preset: CatalogPreset): String = when (preset) {
    CatalogPreset.POPULAR -> "popular"
    CatalogPreset.RECORD -> "record"
}

sealed class ResolveResult {
    data class Added(val station: Station) : ResolveResult()
    data class Candidates(val items: List<Candidate>) : ResolveResult()
}

enum class ThemeId {
    NEW_RETRO,
    NORTON,
    TERMINAL,
}

fun themeIdFromString(value: String?): ThemeId = when (value) {
    "norton" -> ThemeId.NORTON
    "terminal" -> ThemeId.TERMINAL
    else -> ThemeId.NEW_RETRO
}

fun themeIdToString(id: ThemeId): String = when (id) {
    ThemeId.NEW_RETRO -> "newRetro"
    ThemeId.NORTON -> "norton"
    ThemeId.TERMINAL -> "terminal"
}

fun nextThemeId(current: ThemeId): ThemeId {
    val order = listOf(ThemeId.NEW_RETRO, ThemeId.NORTON, ThemeId.TERMINAL)
    val index = order.indexOf(current)
    return order[(index + 1) % order.size]
}

fun themeLabel(id: ThemeId): String = when (id) {
    ThemeId.NEW_RETRO -> "New Retro"
    ThemeId.NORTON -> "Norton Commander"
    ThemeId.TERMINAL -> "Terminal"
}

fun sameId(a: String?, b: String?): Boolean = a != null && b != null && a == b
