package com.radi0dud3.app.player

import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.model.sameId
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlayerConnection @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var listener: Player.Listener? = null

    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId.asStateFlow()

    private val _playError = MutableStateFlow("")
    val playError: StateFlow<String> = _playError.asStateFlow()

    private val reconnectState = ReconnectState()
    private var currentStation: Station? = null

    fun connect(onReady: (() -> Unit)? = null) {
        if (controller != null) {
            onReady?.invoke()
            return
        }
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, token).buildAsync()
        controllerFuture?.addListener({
            controller = controllerFuture?.get()
            attachListener()
            onReady?.invoke()
        }, MoreExecutors.directExecutor())
    }

    private fun attachListener() {
        val player = controller ?: return
        listener?.let { player.removeListener(it) }
        listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) reconnectState.onPlaying()
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                if (reconnectState.shouldSuppressError()) return
                val station = currentStation ?: return
                if (reconnectState.canReconnect() && station.stream.isNotEmpty()) {
                    reconnectState.bumpReconnect()
                    reconnectState.markSuppress()
                    playInternal(station)
                    return
                }
                _playError.value = "Stream failed to open"
                stopInternal()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && _playingId.value != null) {
                    val station = currentStation
                    if (station != null && reconnectState.canReconnect()) {
                        reconnectState.bumpReconnect()
                        reconnectState.markSuppress()
                        playInternal(station)
                        return
                    }
                    stopInternal()
                }
            }
        }
        player.addListener(listener!!)
    }

    fun togglePlay(station: Station) {
        connect {
            if (station.stream.isEmpty()) return@connect
            if (sameId(_playingId.value, station.id)) {
                stopPlayback()
                return@connect
            }
            reconnectState.resetForNewStation()
            reconnectState.markSuppress()
            _playError.value = ""
            _playingId.value = station.id
            currentStation = station
            playInternal(station)
        }
    }

    fun stopPlayback() {
        reconnectState.markSuppress()
        reconnectState.resetForNewStation()
        stopInternal()
    }

    private fun playInternal(station: Station) {
        val intent = android.content.Intent(context, PlaybackService::class.java).apply {
            action = ACTION_PLAY
            putExtra(EXTRA_STATION_ID, station.id)
            putExtra(EXTRA_STATION_TITLE, station.title)
            putExtra(EXTRA_STATION_STREAM, station.stream)
            putExtra(EXTRA_STATION_ICON, station.icon)
            putExtra(EXTRA_STATION_PAGE, station.page)
            putExtra(EXTRA_STATION_HLS, station.hls)
            putExtra(EXTRA_STATION_CUSTOM, station.custom)
            putExtra(EXTRA_LAST_ARTIST, station.track?.artist.orEmpty())
            putExtra(EXTRA_LAST_SONG, station.track?.song.orEmpty())
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    private fun stopInternal() {
        _playingId.value = null
        currentStation = null
        controller?.stop()
        controller?.clearMediaItems()
        context.startService(
            android.content.Intent(context, PlaybackService::class.java).apply {
                action = ACTION_STOP
            },
        )
    }

    fun release() {
        listener?.let { controller?.removeListener(it) }
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        controllerFuture = null
    }

    companion object {
        const val ACTION_PLAY = "com.radi0dud3.app.PLAY"
        const val ACTION_STOP = "com.radi0dud3.app.STOP"
        const val EXTRA_STATION_ID = "station_id"
        const val EXTRA_STATION_TITLE = "station_title"
        const val EXTRA_STATION_STREAM = "station_stream"
        const val EXTRA_STATION_ICON = "station_icon"
        const val EXTRA_STATION_PAGE = "station_page"
        const val EXTRA_STATION_HLS = "station_hls"
        const val EXTRA_STATION_CUSTOM = "station_custom"
        const val EXTRA_LAST_ARTIST = "last_artist"
        const val EXTRA_LAST_SONG = "last_song"
    }
}
