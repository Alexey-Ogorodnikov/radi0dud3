package com.radi0dud3.app.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class LiveMetadata(
    val stationId: String,
    val streamTitle: String = "",
    val genre: String = "",
    val bitrate: Int = 0,
)

@Singleton
class LiveMetadataHub @Inject constructor() {
    private val _latest = MutableStateFlow<LiveMetadata?>(null)
    val latest: StateFlow<LiveMetadata?> = _latest.asStateFlow()

    fun publish(metadata: LiveMetadata) {
        if (_latest.value == metadata) return
        _latest.value = metadata
    }
}
