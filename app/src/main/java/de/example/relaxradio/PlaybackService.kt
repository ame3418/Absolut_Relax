package de.example.relaxradio

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

private val STREAM_URLS = listOf(
    "https://absolut-relax.live-sm.absolutradio.de/absolut-relax",
    "https://edge03.live-sm.absolutradio.de/absolut-relax"
)

class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private val handler = Handler(Looper.getMainLooper())
    private var urlIndex = 0

    override fun onCreate() {
        super.onCreate()
        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(attributes, true)   // pausiert z. B. bei Anrufen
            .setHandleAudioBecomingNoisy(true)      // pausiert beim Abziehen der Kopfhörer
            .setWakeMode(C.WAKE_MODE_NETWORK)       // läuft bei ausgeschaltetem Bildschirm
            .build()
        player.setMediaItem(mediaItem())
        player.addListener(object : Player.Listener {
            // Bei Netzproblemen nach 5 Sekunden neu verbinden
            override fun onPlayerError(error: PlaybackException) {
                handler.removeCallbacksAndMessages(null)
                handler.postDelayed({
                    urlIndex = (urlIndex + 1) % STREAM_URLS.size
                    player.setMediaItem(mediaItem())
                    player.prepare()
                }, 5000)
            }
        })

        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        session = MediaSession.Builder(this, player).setSessionActivity(openApp).build()
    }

    private fun mediaItem() = MediaItem.Builder()
        .setUri(STREAM_URLS[urlIndex])
        .setMediaMetadata(MediaMetadata.Builder().setTitle("Absolut Relax").build())
        .build()

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    // App aus der Übersicht gewischt: Wiedergabe beenden
    override fun onTaskRemoved(rootIntent: Intent?) {
        handler.removeCallbacksAndMessages(null)
        session?.player?.stop()
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
