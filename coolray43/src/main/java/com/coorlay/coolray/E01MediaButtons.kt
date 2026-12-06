package com.coorlay.coolray

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.util.Log
import android.view.KeyEvent
import com.coorlay.airplay.CarPlayMediaButton

/** E01 Android media keys, based on DiPlay's live-session ownership rule. */
internal object E01WheelKeys {
    fun command(keyCode: Int, action: Int, repeat: Int, live: Boolean): Int? {
        if (!live || action != KeyEvent.ACTION_DOWN || repeat != 0) return null
        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT -> CarPlayMediaButton.NEXT
            KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_MEDIA_REWIND -> CarPlayMediaButton.PREVIOUS
            else -> null
        }
    }

    fun claims(keyCode: Int, live: Boolean): Boolean = live && when (keyCode) {
        KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_MEDIA_REWIND -> true
        else -> false
    }
}

internal class E01HardKeyDecoder {
    private val pressed = mutableSetOf<Int>()
    private var centerHeld = false

    fun centerPressed(): Boolean = CENTER in pressed

    fun holdCenter(): Boolean {
        if (!centerPressed() || centerHeld) return false
        centerHeld = true
        return true
    }

    fun command(keyCode: Int, action: Int): Int? {
        val button = when (keyCode) {
            163 -> CarPlayMediaButton.NEXT
            165 -> CarPlayMediaButton.PREVIOUS
            CENTER -> CarPlayMediaButton.PLAY_PAUSE
            else -> return null
        }
        return when (action) {
            1 -> { pressed.add(keyCode); null }
            0 -> {
                val wasPressed = pressed.remove(keyCode)
                val wasHeld = keyCode == CENTER && centerHeld
                if (keyCode == CENTER) centerHeld = false
                if (wasPressed && !wasHeld) button else null
            }
            else -> { if (keyCode != CENTER) pressed.remove(keyCode); null }
        }
    }

    fun reset() {
        pressed.clear()
        centerHeld = false
    }

    companion object { const val CENTER = 267 }
}

internal class E01HardKeyHandler(
    private val handler: Handler,
    private val onMedia: (Int) -> Unit,
    private val onSiri: () -> Unit,
) {
    private val decoder = E01HardKeyDecoder()
    private var centerHold: Runnable? = null

    fun onKey(key: Int, action: Int) {
        if (key == E01HardKeyDecoder.CENTER && action == 1 && !decoder.centerPressed()) {
            centerHold = Runnable {
                centerHold = null
                if (decoder.holdCenter()) onSiri()
            }.also { handler.postDelayed(it, HOLD_MILLIS) }
        } else if (key == E01HardKeyDecoder.CENTER && action == 0) {
            centerHold?.let(handler::removeCallbacks)
            centerHold = null
        }
        decoder.command(key, action)?.let(onMedia)
    }

    fun reset() {
        centerHold?.let(handler::removeCallbacks)
        centerHold = null
        decoder.reset()
    }

    private companion object { const val HOLD_MILLIS = 750L }
}

internal class E01MediaButtons(
    context: Context,
    private val isLive: () -> Boolean,
    private val send: (Int) -> Boolean,
) {
    private val app = context.applicationContext
    private val component = ComponentName(app, E01MediaButtonReceiver::class.java)
    private val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var session: MediaSession? = null

    fun start(playing: Boolean) {
        if (!isLive()) return
        if (session != null) {
            updatePlayback(playing)
            return
        }
        current = this
        try {
            app.packageManager.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP)
            val receiver = PendingIntent.getBroadcast(app, 0,
                Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(component), PendingIntent.FLAG_UPDATE_CURRENT)
            session = MediaSession(app, "CarPlay").apply {
                setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
                setMediaButtonReceiver(receiver)
                setCallback(object : MediaSession.Callback() {
                    override fun onMediaButtonEvent(intent: Intent): Boolean {
                        val event = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT) ?: return false
                        return receive(app, event, false)
                    }
                    override fun onSkipToNext() { if (isLive()) send(CarPlayMediaButton.NEXT) }
                    override fun onSkipToPrevious() { if (isLive()) send(CarPlayMediaButton.PREVIOUS) }
                })
                setPlaybackState(playbackState(playing))
                isActive = true
            }
            @Suppress("DEPRECATION")
            audio.registerMediaButtonEventReceiver(component)
        } catch (error: RuntimeException) {
            Log.e(TAG, "Cannot register steering-wheel media keys", error)
            stop()
        }
    }

    fun updatePlayback(playing: Boolean) {
        session?.setPlaybackState(playbackState(playing))
    }

    fun dispatch(event: KeyEvent): Boolean {
        val live = isLive()
        if (!E01WheelKeys.claims(event.keyCode, live)) return false
        E01WheelKeys.command(event.keyCode, event.action, event.repeatCount, live)?.let {
            if (!send(it)) {
                Log.w(TAG, "Could not send steering-wheel media key")
                return false
            }
        }
        return true
    }

    fun stop() {
        if (current === this) current = null
        session?.release()
        session = null
        releaseReceiver(app)
    }

    companion object {
        private const val TAG = "E01MediaButtons"
        @Volatile private var current: E01MediaButtons? = null
        private val returned = ArrayDeque<String>()

        internal fun playbackState(playing: Boolean): PlaybackState = PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                PlaybackState.PLAYBACK_POSITION_UNKNOWN, if (playing) 1f else 0f)
            .build()

        @Suppress("DEPRECATION")
        fun releaseReceiver(context: Context) {
            val app = context.applicationContext
            val component = ComponentName(app, E01MediaButtonReceiver::class.java)
            val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            try {
                audio.unregisterMediaButtonEventReceiver(component)
                val receiver = PendingIntent.getBroadcast(app, 0,
                    Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(component), PendingIntent.FLAG_UPDATE_CURRENT)
                audio.unregisterMediaButtonEventReceiver(receiver)
            } catch (error: RuntimeException) {
                Log.e(TAG, "Cannot unregister steering-wheel media receiver", error)
            }
            try {
                app.packageManager.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP)
            } catch (error: RuntimeException) {
                Log.e(TAG, "Cannot disable steering-wheel media receiver", error)
            }
        }

        fun receive(context: Context, event: KeyEvent, ordered: Boolean): Boolean {
            if (current?.dispatch(event) == true) return true
            current?.stop() ?: releaseReceiver(context)
            if (!ordered) {
                val token = "${event.downTime}:${event.keyCode}:${event.action}:${event.repeatCount}"
                synchronized(returned) {
                    if (token in returned) return false
                    returned.addLast(token)
                    if (returned.size > 32) returned.removeFirst()
                }
                try {
                    val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.dispatchMediaKeyEvent(event)
                } catch (error: RuntimeException) {
                    Log.e(TAG, "Cannot return media key to the head unit", error)
                }
            }
            return false
        }
    }
}

class E01MediaButtonReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MEDIA_BUTTON) return
        val event = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT) ?: return
        if (E01MediaButtons.receive(context, event, isOrderedBroadcast) && isOrderedBroadcast) abortBroadcast()
    }
}
