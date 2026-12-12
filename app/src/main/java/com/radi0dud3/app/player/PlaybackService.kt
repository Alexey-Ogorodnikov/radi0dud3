package com.radi0dud3.app.player

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.metadata.icy.IcyHeaders
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.radi0dud3.app.MainActivity
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.model.Track
import com.radi0dud3.core.util.artworkOf
import com.radi0dud3.core.util.normalizeBitrate
import com.radi0dud3.core.util.stationDetail
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class PlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var currentStation: Station? = null
    val reconnectState = ReconnectState()

    @Inject lateinit var liveMetadata: LiveMetadataHub

    override fun onCreate() {
        super.onCreate()
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        exo.repeatMode = Player.REPEAT_MODE_OFF
        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) reconnectState.onPlaying()
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // Reconnect handled by PlayerConnection observer
            }

            override fun onMetadata(metadata: Metadata) {
                val station = currentStation ?: return
                if (!station.custom && !station.id.startsWith("popular-")) return
                var title = ""
                var genre = ""
                var bitrate = 0
                for (index in 0 until metadata.length()) {
                    when (val entry = metadata[index]) {
                        is IcyInfo -> title = entry.title?.trim().orEmpty()
                        is IcyHeaders -> {
                            genre = entry.genre?.trim().orEmpty()
                            bitrate = normalizeBitrate(entry.bitrate)
                        }
                    }
                }
                if (title.isBlank() && genre.isBlank() && bitrate <= 0) return
                liveMetadata.publish(
                    LiveMetadata(
                        stationId = station.id,
                        streamTitle = title,
                        genre = genre,
                        bitrate = bitrate,
                    ),
                )
                if (title.isNotBlank()) {
                    showSong(station, title)
                }
            }
        })
        player = exo
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        mediaSession = MediaSession.Builder(this, exo)
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            PlayerConnection.ACTION_STOP -> stopPlayback()
            PlayerConnection.ACTION_PLAY -> {
                val station = Station(
                    id = intent.getStringExtra(PlayerConnection.EXTRA_STATION_ID).orEmpty(),
                    title = intent.getStringExtra(PlayerConnection.EXTRA_STATION_TITLE).orEmpty(),
                    stream = intent.getStringExtra(PlayerConnection.EXTRA_STATION_STREAM).orEmpty(),
                    icon = intent.getStringExtra(PlayerConnection.EXTRA_STATION_ICON).orEmpty(),
                    page = intent.getStringExtra(PlayerConnection.EXTRA_STATION_PAGE).orEmpty(),
                    hls = intent.getBooleanExtra(PlayerConnection.EXTRA_STATION_HLS, false),
                    custom = intent.getBooleanExtra(PlayerConnection.EXTRA_STATION_CUSTOM, false),
                    track = intent.getStringExtra(PlayerConnection.EXTRA_LAST_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist ->
                        Track(artist = artist, song = intent.getStringExtra(PlayerConnection.EXTRA_LAST_SONG))
                    },
                )
                reconnectState.resetForNewStation()
                reconnectState.markSuppress()
                playStation(station)
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    fun playStation(station: Station) {
        val player = player ?: return
        currentStation = station
        val artist = stationDetail(station)
        val art = artworkOf(station)
        val metadata = MediaMetadata.Builder()
            .setTitle(station.title)
            .setArtist(artist)
            .setAlbumTitle("Radi0Dud3")
            .apply {
                if (art.isNotEmpty()) setArtworkUri(Uri.parse(art))
            }
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()
        val item = MediaItem.Builder()
            .setUri(station.stream)
            .setMediaId(station.id)
            .setMediaMetadata(metadata)
            .setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setTargetOffsetMs(C.TIME_UNSET)
                    .build(),
            )
            .build()
        player.setMediaItem(item)
        player.prepare()
        player.play()
    }

    private fun showSong(station: Station, song: String) {
        val player = player ?: return
        val index = player.currentMediaItemIndex
        val item = player.currentMediaItem ?: return
        if (item.mediaId != station.id || index < 0) return
        if (item.mediaMetadata.artist?.toString() == song) return
        val updated = item.buildUpon()
            .setMediaMetadata(
                item.mediaMetadata.buildUpon()
                    .setTitle(station.title)
                    .setArtist(song)
                    .build(),
            )
            .build()
        player.replaceMediaItem(index, updated)
    }

    fun stopPlayback() {
        reconnectState.markSuppress()
        reconnectState.resetForNewStation()
        currentStation = null
        player?.run {
            stop()
            clearMediaItems()
        }
    }

    fun getExoPlayer(): ExoPlayer? = player
}
