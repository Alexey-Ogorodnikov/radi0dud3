package com.radi0dud3.core.repository

import com.radi0dud3.core.catalog.PopularCatalog
import com.radi0dud3.core.datastore.CatalogLookup
import com.radi0dud3.core.datastore.CustomStationsStore
import com.radi0dud3.core.datastore.SettingsStore
import com.radi0dud3.core.model.CatalogPreset
import com.radi0dud3.core.model.NowPlaying
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.network.RadioBrowserApi
import com.radi0dud3.core.network.RecordApi
import com.radi0dud3.core.util.withoutHiddenStations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NowPlayingRepository @Inject constructor(
    private val recordApi: RecordApi,
    private val customStationsStore: CustomStationsStore,
    private val settingsStore: SettingsStore,
    private val radioBrowser: RadioBrowserApi,
) {
    private var lastRecord: List<Station> = emptyList()

    suspend fun fetchNowPlaying(): NowPlaying = withContext(Dispatchers.IO) {
        val custom = loadCustomStations()
        val catalog = when (settingsStore.catalogPreset.first()) {
            CatalogPreset.POPULAR -> PopularCatalog.stations
            CatalogPreset.RECORD -> loadRecordStations()
        }
        val hidden = settingsStore.hiddenStationIds.first()
        NowPlaying(
            updatedAt = System.currentTimeMillis() / 1000,
            stations = withoutHiddenStations(custom + catalog, hidden),
        )
    }

    private suspend fun loadRecordStations(): List<Station> {
        var record = lastRecord
        try {
            record = recordApi.fetchRecordStationsPayload()
            lastRecord = record
        } catch (_: Exception) {
            // keep the previous Record list when the now-playing request fails
        }
        return record
    }

    private suspend fun loadCustomStations(): List<Station> {
        val stored = customStationsStore.loadCustomStations()
        val pending = stored.filter { !it.catalogFetched }
        if (pending.isNotEmpty()) {
            val lookups = coroutineScope {
                pending.map { station ->
                    async {
                        try {
                            val found = radioBrowser.lookupByUrl(station.stream)
                            if (found == null) {
                                CatalogLookup.Missing(station.id)
                            } else {
                                CatalogLookup.Found(
                                    stationId = station.id,
                                    country = found.country,
                                    state = found.state,
                                    language = found.language,
                                    tags = found.tags,
                                    codec = found.codec,
                                    bitrate = found.bitrate,
                                    icon = found.icon,
                                    page = found.page,
                                    hls = found.hls,
                                )
                            }
                        } catch (_: Exception) {
                            CatalogLookup.Failed(station.id)
                        }
                    }
                }.awaitAll()
            }
            customStationsStore.applyCatalogLookup(lookups)
        }
        return customStationsStore.loadCustomStations().map { customStationsStore.publicCustom(it) }
    }
}
