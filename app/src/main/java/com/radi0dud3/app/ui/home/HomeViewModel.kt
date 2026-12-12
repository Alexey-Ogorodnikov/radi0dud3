package com.radi0dud3.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.radi0dud3.app.player.LiveMetadataHub
import com.radi0dud3.app.player.PlayerConnection
import com.radi0dud3.core.datastore.CustomStationsStore
import com.radi0dud3.core.datastore.SavedListRead
import com.radi0dud3.core.datastore.SettingsStore
import com.radi0dud3.core.model.Candidate
import com.radi0dud3.core.model.CatalogPreset
import com.radi0dud3.core.model.CustomStation
import com.radi0dud3.core.model.NowPlaying
import com.radi0dud3.core.model.ResolveResult
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.model.ThemeId
import com.radi0dud3.core.model.Track
import com.radi0dud3.core.model.nextThemeId
import com.radi0dud3.core.model.sameId
import com.radi0dud3.core.repository.NowPlayingRepository
import com.radi0dud3.core.resolver.ResolveError
import com.radi0dud3.core.resolver.StreamResolver
import com.radi0dud3.core.util.findStationById
import com.radi0dud3.core.util.normalizeBitrate
import com.radi0dud3.core.util.parseStreamTitle
import com.radi0dud3.core.util.resolveUserMessage
import com.radi0dud3.core.util.shouldStopForListChange
import com.radi0dud3.core.util.withoutHiddenStations
import android.util.Log
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddStationUiState(
    val adding: Boolean = false,
    val message: String = "",
    val kind: AddKind = AddKind.NONE,
    val candidates: List<Candidate> = emptyList(),
)

enum class AddKind { NONE, OK, ERROR }

data class ListActionUiState(
    val busy: Boolean = false,
    val message: String = "",
    val error: Boolean = false,
)

data class HomeUiState(
    val nowPlaying: NowPlaying? = null,
    val isLoading: Boolean = true,
    val fetchFailed: Boolean = false,
    val addState: AddStationUiState = AddStationUiState(),
    val playingId: String? = null,
    val playError: String = "",
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val nowPlayingRepository: NowPlayingRepository,
    private val streamResolver: StreamResolver,
    private val customStationsStore: CustomStationsStore,
    private val settingsStore: SettingsStore,
    private val playerConnection: PlayerConnection,
    private val liveMetadata: LiveMetadataHub,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _listAction = MutableStateFlow(ListActionUiState())
    val listAction: StateFlow<ListActionUiState> = _listAction.asStateFlow()

    val themeId: StateFlow<ThemeId> = settingsStore.themeId.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ThemeId.NEW_RETRO,
    )

    private var pollJob: Job? = null
    private val pendingHiddenIds = MutableStateFlow<Set<String>>(emptySet())
    private val liveTracks = MutableStateFlow<Map<String, Track>>(emptyMap())

    init {
        playerConnection.connect()
        viewModelScope.launch {
            playerConnection.playingId.collect { id ->
                _uiState.value = _uiState.value.copy(playingId = id)
            }
        }
        viewModelScope.launch {
            playerConnection.playError.collect { err ->
                _uiState.value = _uiState.value.copy(playError = err)
            }
        }
        viewModelScope.launch {
            liveMetadata.latest.collect { meta ->
                if (meta == null) return@collect
                val custom = meta.stationId.startsWith("custom-")
                val popular = meta.stationId.startsWith("popular-")
                if (!custom && !popular) return@collect
                val track = parseStreamTitle(meta.streamTitle)
                if (track != null) {
                    val previous = liveTracks.value[meta.stationId]
                    if (previous?.artist != track.artist || previous?.song != track.song) {
                        liveTracks.value = liveTracks.value + (meta.stationId to track)
                        repaintStations()
                        if (custom) {
                            launch {
                                customStationsStore.updateLastTrack(
                                    meta.stationId,
                                    track.artist.orEmpty(),
                                    track.song.orEmpty(),
                                )
                            }
                        }
                    }
                }
                if (custom && (meta.genre.isNotBlank() || meta.bitrate > 0)) {
                    patchStreamFacts(meta.stationId, meta.genre, normalizeBitrate(meta.bitrate))
                    launch {
                        customStationsStore.mergeStreamFacts(
                            meta.stationId,
                            meta.genre,
                            normalizeBitrate(meta.bitrate),
                        )
                    }
                }
            }
        }
        startPolling()
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                refreshNowPlaying()
                delay(8000)
            }
        }
    }

    suspend fun refreshNowPlaying() {
        try {
            val data = nowPlayingRepository.fetchNowPlaying()
            val visible = data.copy(
                stations = applyLiveTracks(withoutHiddenStations(data.stations, pendingHiddenIds.value)),
            )
            Log.i(TAG, "nowPlaying stations=${visible.stations.size}")
            _uiState.value = _uiState.value.copy(
                nowPlaying = visible,
                isLoading = false,
                fetchFailed = false,
            )
        } catch (err: Exception) {
            Log.e(TAG, "refreshNowPlaying failed", err)
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                fetchFailed = _uiState.value.nowPlaying == null,
            )
        }
    }

    private fun applyLiveTracks(stations: List<Station>): List<Station> {
        val tracks = liveTracks.value
        if (tracks.isEmpty()) return stations
        return stations.map { station ->
            val live = tracks[station.id]
            if (live != null && (station.custom || station.id.startsWith("popular-"))) {
                station.copy(track = live)
            } else {
                station
            }
        }
    }

    private fun repaintStations() {
        val current = _uiState.value.nowPlaying ?: return
        _uiState.value = _uiState.value.copy(
            nowPlaying = current.copy(stations = applyLiveTracks(current.stations)),
        )
    }

    private fun patchStreamFacts(stationId: String, genre: String, bitrate: Int) {
        val current = _uiState.value.nowPlaying ?: return
        val stations = current.stations.map { station ->
            if (!sameId(station.id, stationId) || !station.custom) {
                station
            } else {
                val rate = if (station.bitrate > 0) station.bitrate else bitrate
                station.copy(
                    tags = station.tags.ifBlank { genre.trim() },
                    bitrate = rate,
                    codec = if (station.codec.isBlank() && rate > 0) "MP3" else station.codec,
                )
            }
        }
        _uiState.value = _uiState.value.copy(nowPlaying = current.copy(stations = stations))
    }

    fun togglePlay(station: Station) = playerConnection.togglePlay(station)

    fun stopPlayback() = playerConnection.stopPlayback()

    fun addFromInput(input: String) {
        val value = input.trim()
        if (value.isEmpty()) {
            updateAddState(message = "Enter a URL or name", kind = AddKind.ERROR)
            return
        }
        viewModelScope.launch {
            updateAddState(adding = true, message = "Looking for stream…", kind = AddKind.NONE)
            try {
                when (val result = streamResolver.resolveInput(value)) {
                    is ResolveResult.Candidates -> {
                        updateAddState(
                            adding = false,
                            message = if (result.items.size == 1) "Pick a station" else "Multiple matches — pick one",
                            kind = AddKind.NONE,
                            candidates = result.items,
                        )
                    }
                    is ResolveResult.Added -> {
                        updateAddState(adding = false, message = "Added: ${result.station.title}", kind = AddKind.OK, candidates = emptyList())
                        refreshNowPlaying()
                    }
                }
            } catch (err: ResolveError) {
                updateAddState(adding = false, message = err.message ?: "Could not add", kind = AddKind.ERROR)
            } catch (err: Exception) {
                updateAddState(adding = false, message = resolveUserMessage(err), kind = AddKind.ERROR)
            }
        }
    }

    fun addCandidate(candidate: Candidate) {
        viewModelScope.launch {
            updateAddState(adding = true, message = "Looking for stream…", kind = AddKind.NONE)
            try {
                val added = streamResolver.confirmCandidate(candidate)
                updateAddState(adding = false, message = "Added: ${added.title}", kind = AddKind.OK, candidates = emptyList())
                refreshNowPlaying()
            } catch (err: Exception) {
                updateAddState(adding = false, message = resolveUserMessage(err), kind = AddKind.ERROR)
            }
        }
    }

    fun removeStation(id: String) {
        val station = findStationById(_uiState.value.nowPlaying?.stations.orEmpty(), id)
        if (station == null) {
            updateAddState(message = "Station not found", kind = AddKind.ERROR)
            return
        }
        if (!station.custom) {
            pendingHiddenIds.value = pendingHiddenIds.value + id
        }
        val current = _uiState.value.nowPlaying
        if (current != null) {
            _uiState.value = _uiState.value.copy(
                nowPlaying = current.copy(stations = current.stations.filter { !sameId(it.id, id) }),
            )
        }
        viewModelScope.launch {
            try {
                if (station.custom) {
                    val ok = customStationsStore.deleteCustomStation(id)
                    if (!ok) {
                        updateAddState(message = "Station not found", kind = AddKind.ERROR)
                        refreshNowPlaying()
                        return@launch
                    }
                } else {
                    settingsStore.hideStation(id)
                }
                if (sameId(_uiState.value.playingId, id)) {
                    playerConnection.stopPlayback()
                }
                updateAddState(message = "Station removed", kind = AddKind.OK)
                refreshNowPlaying()
            } catch (err: Exception) {
                if (!station.custom) {
                    pendingHiddenIds.value = pendingHiddenIds.value - id
                }
                updateAddState(message = resolveUserMessage(err, "Could not remove"), kind = AddKind.ERROR)
                refreshNowPlaying()
            }
        }
    }

    fun saveStationList() {
        if (_listAction.value.busy) return
        viewModelScope.launch {
            _listAction.value = ListActionUiState(busy = true)
            try {
                val hidden = settingsStore.hiddenStationIds.first() + pendingHiddenIds.value
                val catalog = settingsStore.catalogPreset.first()
                customStationsStore.saveSnapshot(hidden, catalog)
                _listAction.value = ListActionUiState(message = "List saved")
            } catch (err: Exception) {
                _listAction.value = ListActionUiState(
                    message = resolveUserMessage(err, "Could not save the list"),
                    error = true,
                )
            }
        }
    }

    fun loadSavedStationList() {
        if (_listAction.value.busy) return
        viewModelScope.launch {
            _listAction.value = ListActionUiState(busy = true)
            try {
                when (val read = customStationsStore.readSnapshot()) {
                    SavedListRead.Missing -> {
                        _listAction.value = ListActionUiState(message = "No saved list", error = true)
                    }
                    SavedListRead.Unreadable -> {
                        _listAction.value = ListActionUiState(message = "Could not load the list", error = true)
                    }
                    is SavedListRead.Ready -> applyStationList(
                        read.stations,
                        read.hiddenStationIds,
                        read.catalog,
                        "Saved list loaded",
                    )
                }
            } catch (err: Exception) {
                _listAction.value = ListActionUiState(
                    message = resolveUserMessage(err, "Could not load the list"),
                    error = true,
                )
            }
        }
    }

    fun loadDefaultStationList() {
        if (_listAction.value.busy) return
        viewModelScope.launch {
            _listAction.value = ListActionUiState(busy = true)
            try {
                applyStationList(emptyList(), emptySet(), CatalogPreset.POPULAR, "Default list loaded")
            } catch (err: Exception) {
                _listAction.value = ListActionUiState(
                    message = resolveUserMessage(err, "Could not load the list"),
                    error = true,
                )
            }
        }
    }

    fun loadDefault2StationList() {
        if (_listAction.value.busy) return
        viewModelScope.launch {
            _listAction.value = ListActionUiState(busy = true)
            try {
                applyStationList(emptyList(), emptySet(), CatalogPreset.RECORD, "Default 2 loaded")
            } catch (err: Exception) {
                _listAction.value = ListActionUiState(
                    message = resolveUserMessage(err, "Could not load the list"),
                    error = true,
                )
            }
        }
    }

    private suspend fun applyStationList(
        stations: List<CustomStation>,
        hidden: Set<String>,
        catalog: CatalogPreset,
        message: String,
    ) {
        pendingHiddenIds.value = hidden
        settingsStore.saveCatalogPreset(catalog)
        settingsStore.replaceHiddenStations(hidden)
        customStationsStore.saveCustomStations(stations)
        val customIds = stations.map { it.id }.toSet()
        if (shouldStopForListChange(_uiState.value.playingId, customIds, hidden, catalog)) {
            playerConnection.stopPlayback()
        }
        liveTracks.value = liveTracks.value.filterKeys { id ->
            id in customIds || (catalog == CatalogPreset.POPULAR && id.startsWith("popular-") && id !in hidden)
        }
        refreshNowPlaying()
        _listAction.value = ListActionUiState(message = message)
    }

    fun cycleTheme() {
        viewModelScope.launch {
            val current = settingsStore.themeId.first()
            settingsStore.saveThemeId(nextThemeId(current))
        }
    }

    private fun updateAddState(
        adding: Boolean = _uiState.value.addState.adding,
        message: String = _uiState.value.addState.message,
        kind: AddKind = _uiState.value.addState.kind,
        candidates: List<Candidate> = _uiState.value.addState.candidates,
    ) {
        _uiState.value = _uiState.value.copy(
            addState = AddStationUiState(adding, message, kind, candidates),
        )
    }

    override fun onCleared() {
        pollJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val TAG = "Radi0Dud3.Home"
    }
}
