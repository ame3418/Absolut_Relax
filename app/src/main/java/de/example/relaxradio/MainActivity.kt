package de.example.relaxradio

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

class MainActivity : Activity() {

    private lateinit var future: ListenableFuture<MediaController>
    private var controller: MediaController? = null
    private lateinit var status: TextView
    private lateinit var toggle: Button

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = update()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val title = TextView(this).apply { text = "Absolut Relax"; textSize = 32f }
        status = TextView(this).apply { text = "Verbinde …"; setPadding(0, 32, 0, 64) }
        toggle = Button(this).apply {
            text = "Pause"
            setOnClickListener {
                controller?.let { c ->
                    if (c.playWhenReady && c.playbackState != Player.STATE_IDLE) c.pause() else start(c)
                }
            }
        }
        val quit = Button(this).apply {
            text = "Beenden"
            setOnClickListener {
                controller?.stop()
                stopService(Intent(this@MainActivity, PlaybackService::class.java))
                finishAndRemoveTask()
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            listOf(title, status, toggle, quit).forEach {
                addView(it, LinearLayout.LayoutParams(-2, -2))
            }
        })

        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        future = MediaController.Builder(this, token).buildAsync()
        val autoStart = savedInstanceState == null
        future.addListener({
            if (future.isCancelled) return@addListener
            val c = future.get()
            controller = c
            c.addListener(listener)
            if (autoStart) start(c)
            update()
        }, ContextCompat.getMainExecutor(this))
    }

    private fun start(c: MediaController) {
        c.seekToDefaultPosition()   // Live-Position statt alter Puffer
        c.prepare()
        c.play()
    }

    private fun update() {
        val c = controller ?: return
        val active = c.playWhenReady && c.playbackState != Player.STATE_IDLE
        toggle.text = if (active) "Pause" else "Abspielen"
        status.text = when {
            c.isPlaying -> "Läuft"
            c.playerError != null -> "Keine Verbindung, neuer Versuch …"
            c.playbackState == Player.STATE_BUFFERING -> "Lädt …"
            else -> "Pausiert"
        }
    }

    override fun onDestroy() {
        controller?.removeListener(listener)
        MediaController.releaseFuture(future)
        super.onDestroy()
    }
}
