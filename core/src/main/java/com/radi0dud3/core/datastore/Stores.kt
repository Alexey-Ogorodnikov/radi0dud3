package com.radi0dud3.core.datastore

import android.content.Context
import com.radi0dud3.core.model.CustomStation
import com.radi0dud3.core.model.SavedStationList
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.model.Track
import com.radi0dud3.core.model.StationsFile
import com.radi0dud3.core.model.CatalogPreset
import com.radi0dud3.core.model.ThemeId
import com.radi0dud3.core.model.catalogPresetFromString
import com.radi0dud3.core.model.catalogPresetToString
import com.radi0dud3.core.model.themeIdFromString
import com.radi0dud3.core.model.themeIdToString
import com.radi0dud3.core.network.HttpClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

@Singleton
class SettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val themeKey = stringPreferencesKey("themeId")
    private val hiddenStationsKey = stringSetPreferencesKey("hiddenStationIds")
    private val catalogKey = stringPreferencesKey("catalogPreset")

    val themeId: Flow<ThemeId> = context.settingsDataStore.data.map { prefs ->
        themeIdFromString(prefs[themeKey])
    }

    val catalogPreset: Flow<CatalogPreset> = context.settingsDataStore.data.map { prefs ->
        when (prefs[catalogKey]) {
            null, "" -> CatalogPreset.POPULAR
            else -> catalogPresetFromString(prefs[catalogKey])
        }
    }

    val hiddenStationIds: Flow<Set<String>> = context.settingsDataStore.data.map { prefs ->
        prefs[hiddenStationsKey].orEmpty()
    }

    suspend fun saveThemeId(id: ThemeId) {
        context.settingsDataStore.edit { prefs ->
            prefs[themeKey] = themeIdToString(id)
        }
    }

    suspend fun saveCatalogPreset(preset: CatalogPreset) {
        context.settingsDataStore.edit { prefs ->
            prefs[catalogKey] = catalogPresetToString(preset)
        }
    }

    suspend fun hideStation(id: String) {
        if (id.isBlank()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[hiddenStationsKey].orEmpty()
            prefs[hiddenStationsKey] = current + id
        }
    }

    suspend fun replaceHiddenStations(ids: Set<String>) {
        val clean = ids.filter { it.isNotBlank() }.toSet()
        context.settingsDataStore.edit { prefs ->
            if (clean.isEmpty()) prefs.remove(hiddenStationsKey)
            else prefs[hiddenStationsKey] = clean
        }
    }
}

@Singleton
class CustomStationsStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val http: HttpClient,
) {
    private val fileMutex = Mutex()

    private fun stationsFile(): File = File(context.filesDir, "stations.json")

    private fun savedListFile(): File = File(context.filesDir, "saved-list.json")

    private fun readFile(): List<CustomStation> {
        val file = stationsFile()
        if (!file.exists()) return emptyList()
        return try {
            val text = file.readText()
            val data = http.json.decodeFromString<StationsFile>(text)
            data.stations
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeFile(items: List<CustomStation>) {
        val file = stationsFile()
        file.writeText(http.json.encodeToString(StationsFile(items)) + "\n")
    }

    suspend fun loadCustomStations(): List<CustomStation> = withContext(Dispatchers.IO) {
        fileMutex.withLock { readFile() }
    }

    suspend fun saveCustomStations(items: List<CustomStation>) = withContext(Dispatchers.IO) {
        fileMutex.withLock { writeFile(items) }
    }

    suspend fun saveSnapshot(hiddenStationIds: Set<String>, catalog: CatalogPreset) = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val snapshot = SavedStationList(
                stations = readFile(),
                hiddenStationIds = hiddenStationIds.filter { it.isNotBlank() }.distinct().sorted(),
                catalog = catalogPresetToString(catalog),
            )
            savedListFile().writeText(http.json.encodeToString(snapshot) + "\n")
        }
    }

    suspend fun readSnapshot(): SavedListRead = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val file = savedListFile()
            if (!file.exists()) return@withLock SavedListRead.Missing
            try {
                val data = http.json.decodeFromString<SavedStationList>(file.readText())
                SavedListRead.Ready(
                    stations = data.stations,
                    hiddenStationIds = data.hiddenStationIds.filter { it.isNotBlank() }.toSet(),
                    catalog = catalogPresetFromString(data.catalog),
                )
            } catch (_: Exception) {
                SavedListRead.Unreadable
            }
        }
    }

    fun publicCustom(station: CustomStation): Station = Station(
        id = station.id,
        prefix = null,
        title = station.title,
        tooltip = "",
        icon = station.icon,
        stream = station.stream,
        page = station.page,
        track = if (station.lastArtist.isNotBlank()) {
            Track(artist = station.lastArtist, song = station.lastSong.ifBlank { null })
        } else {
            null
        },
        custom = true,
        hls = station.hls,
        country = station.country,
        state = station.state,
        language = station.language,
        tags = station.tags,
        codec = station.codec,
        bitrate = station.bitrate,
    )

    suspend fun addCustomStation(cand: CandidateInput): Station = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val items = readFile().toMutableList()
            val existing = items.find { it.stream == cand.stream }
            if (existing != null) return@withLock publicCustom(existing)
            val station = CustomStation(
                id = "custom-${UUID.randomUUID().toString().replace("-", "")}",
                title = cand.title,
                stream = cand.stream,
                icon = cand.icon,
                page = cand.page,
                hls = cand.hls,
                country = cand.country,
                state = cand.state,
                language = cand.language,
                tags = cand.tags,
                codec = cand.codec,
                bitrate = cand.bitrate,
                catalogFetched = cand.catalogFetched,
            )
            items.add(station)
            writeFile(items)
            publicCustom(station)
        }
    }

    suspend fun deleteCustomStation(stationId: String): Boolean {
        if (!stationId.startsWith("custom-")) {
            throw IllegalArgumentException("Only custom stations can be removed")
        }
        return withContext(Dispatchers.IO) {
            fileMutex.withLock {
                val items = readFile()
                val kept = items.filter { it.id != stationId }
                if (kept.size == items.size) return@withLock false
                writeFile(kept)
                true
            }
        }
    }

    suspend fun updateLastTrack(stationId: String, artist: String, song: String) = withContext(Dispatchers.IO) {
        if (artist.isBlank()) return@withContext
        fileMutex.withLock {
            val items = readFile().toMutableList()
            val index = items.indexOfFirst { it.id == stationId }
            if (index < 0) return@withLock
            val current = items[index]
            if (current.lastArtist == artist && current.lastSong == song) return@withLock
            items[index] = current.copy(lastArtist = artist, lastSong = song)
            writeFile(items)
        }
    }

    suspend fun mergeStreamFacts(stationId: String, genre: String, bitrate: Int) = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val items = readFile().toMutableList()
            val index = items.indexOfFirst { it.id == stationId }
            if (index < 0) return@withLock
            val current = items[index]
            val tags = current.tags.ifBlank { genre.trim() }
            val rate = if (current.bitrate > 0) current.bitrate else bitrate.coerceAtLeast(0)
            val codec = if (current.codec.isBlank() && rate > 0) "MP3" else current.codec
            if (tags == current.tags && rate == current.bitrate && codec == current.codec) return@withLock
            items[index] = current.copy(tags = tags, bitrate = rate, codec = codec)
            writeFile(items)
        }
    }

    suspend fun applyCatalogLookup(results: List<CatalogLookup>) = withContext(Dispatchers.IO) {
        if (results.isEmpty()) return@withContext
        fileMutex.withLock {
            val items = readFile().toMutableList()
            var changed = false
            for (result in results) {
                val index = items.indexOfFirst { it.id == result.stationId && !it.catalogFetched }
                if (index < 0) continue
                val current = items[index]
                val updated = when (result) {
                    is CatalogLookup.Failed -> null
                    is CatalogLookup.Missing -> current.copy(catalogFetched = true)
                    is CatalogLookup.Found -> current.copy(
                        catalogFetched = true,
                        country = result.country.ifBlank { current.country },
                        state = result.state.ifBlank { current.state },
                        language = result.language.ifBlank { current.language },
                        tags = result.tags.ifBlank { current.tags },
                        codec = result.codec.ifBlank { current.codec },
                        bitrate = if (current.bitrate > 0) current.bitrate else result.bitrate,
                        icon = current.icon.ifBlank { result.icon },
                        page = current.page.ifBlank { result.page },
                        hls = current.hls || result.hls,
                    )
                } ?: continue
                items[index] = updated
                changed = true
            }
            if (changed) writeFile(items)
        }
    }

    data class CandidateInput(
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
    )
}

sealed class CatalogLookup {
    abstract val stationId: String

    data class Found(
        override val stationId: String,
        val country: String = "",
        val state: String = "",
        val language: String = "",
        val tags: String = "",
        val codec: String = "",
        val bitrate: Int = 0,
        val icon: String = "",
        val page: String = "",
        val hls: Boolean = false,
    ) : CatalogLookup()

    data class Missing(override val stationId: String) : CatalogLookup()
    data class Failed(override val stationId: String) : CatalogLookup()
}

sealed class SavedListRead {
    data class Ready(
        val stations: List<CustomStation>,
        val hiddenStationIds: Set<String>,
        val catalog: CatalogPreset,
    ) : SavedListRead()

    data object Missing : SavedListRead()
    data object Unreadable : SavedListRead()
}
