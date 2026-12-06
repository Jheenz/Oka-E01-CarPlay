package com.coorlay.coolray

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Parcel
import android.os.RemoteException
import android.os.SystemClock
import com.coorlay.media.CarPlayNowPlaying
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** E01 IPK media card, adapted from DiPlay's XingruiInstrumentBridge. */
internal class E01ClusterMedia(
    context: Context,
    private val btAudio: E01BtAudioSetting,
    private val btAudioEnabled: () -> Boolean,
    private val ownsAudio: () -> Boolean,
    private val report: (String) -> Unit,
) : Closeable {
    private val app = context.applicationContext
    private val worker = HandlerThread("e01-cluster-media").apply { start() }
    private val handler = Handler(worker.looper)
    private val closed = AtomicBoolean(false)
    private val ownerEpoch = nextOwner.incrementAndGet()
    private val endpoints = listOf("com.neusoft.shockwave.instrumentserver", "com.neusoft.extraservice")
        .map { Endpoint(ComponentName(it, ACTION_MEDIA_SERVICE)) }
    private var current = CarPlayNowPlaying()
    private var sent: CarPlayNowPlaying? = null
    private var lastSentAt: Long? = null
    private var pending: Runnable? = null
    private var receiverRegistered = false

    private inner class Endpoint(val component: ComponentName) {
        @Volatile var binder: IBinder? = null
        var bound = false
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                if (closed.get()) return
                binder = service
                handler.post { if (!closed.get()) publish(force = true) }
            }
            override fun onServiceDisconnected(name: ComponentName?) {
                binder = null
                report("E01 cluster: media service disconnected: $name")
            }
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.getIntExtra("broadcastAction", -1) == 3)
                handler.post { if (!closed.get()) publish(force = true) }
        }
    }

    init {
        btAudio.acquire()
        for (endpoint in endpoints) {
            try {
                val intent = Intent(ACTION_MEDIA_SERVICE).setComponent(endpoint.component)
                if (app.packageManager.resolveService(intent, 0) != null)
                    endpoint.bound = app.bindService(intent, endpoint.connection, Context.BIND_AUTO_CREATE)
                if (!endpoint.bound) report("E01 cluster: media service unavailable: ${endpoint.component}")
            } catch (error: SecurityException) {
                report("E01 cluster: media service permission denied: ${endpoint.component}: ${error.message}")
            } catch (error: IllegalArgumentException) {
                report("E01 cluster: invalid media service: ${endpoint.component}: ${error.message}")
            } catch (error: IllegalStateException) {
                report("E01 cluster: cannot bind media service: ${endpoint.component}: ${error.message}")
            }
        }
        try {
            app.registerReceiver(receiver, IntentFilter(ACTION_AUDIO_REQUIRE))
            receiverRegistered = true
        } catch (error: SecurityException) {
            report("E01 cluster: media request receiver unavailable: ${error.message}")
        } catch (error: IllegalArgumentException) {
            report("E01 cluster: media request receiver unavailable: ${error.message}")
        }
    }

    fun update(value: CarPlayNowPlaying) {
        if (closed.get()) return
        handler.post {
            if (closed.get()) return@post
            current = value
            publish(force = false)
        }
    }

    fun audioOwnershipChanged() {
        if (!closed.get()) handler.post { if (!closed.get()) publish(force = true) }
    }

    private fun publish(force: Boolean) {
        if (closed.get()) return
        if (!ownsAudio()) {
            sent = null
            pending?.let(handler::removeCallbacks)
            pending = null
            btAudio.restore()
            return
        }
        if (current.title.isNullOrBlank() && current.artist.isNullOrBlank()) return
        val targets = endpoints.mapNotNull { it.binder }
        if (targets.isEmpty()) return
        val value = current
        if (!force && sent?.let { it.title == value.title && it.artist == value.artist &&
                it.album == value.album && it.playing == value.playing } == true) return
        val delay = lastSentAt?.let { (MIN_INTERVAL - (SystemClock.uptimeMillis() - it)).coerceAtLeast(0) } ?: 0L
        if (delay > 0) {
            pending?.let(handler::removeCallbacks)
            pending = Runnable { pending = null; publish(force) }.also { handler.postDelayed(it, delay) }
            return
        }
        if (btAudioEnabled()) btAudio.ensureConnected(btAudioEnabled) else btAudio.restore()
        var delivered = false
        for (binder in targets) {
            if (transact(binder, 5) { writeInt(SOURCE_BLUETOOTH) } &&
                transact(binder, 2) {
                    writeInt(0); writeString(format(value.title)); writeString(format(value.album))
                    writeString(format(value.artist)); writeString("http://carplay"); writeInt(SOURCE_BLUETOOTH)
                } && transact(binder, 3) { writeInt(if (value.playing) 1 else 2); writeInt(SOURCE_BLUETOOTH) }) {
                delivered = true
            }
        }
        if (delivered) {
            sent = value
            lastSentAt = SystemClock.uptimeMillis()
        }
    }

    private fun transact(binder: IBinder, code: Int, write: Parcel.() -> Unit): Boolean {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(DESCRIPTOR)
            data.write()
            if (!binder.transact(code, data, reply, 0)) {
                report("E01 cluster: binder transaction $code was rejected")
                false
            } else {
                reply.readException()
                true
            }
        } catch (error: RemoteException) {
            report("E01 cluster: binder transaction $code failed: ${error.javaClass.simpleName}: ${error.message}")
            false
        } catch (error: RuntimeException) {
            report("E01 cluster: binder transaction $code failed: ${error.javaClass.simpleName}: ${error.message}")
            false
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        val clearCard = ownsAudio()
        if (receiverRegistered) {
            try { app.unregisterReceiver(receiver) }
            catch (error: IllegalArgumentException) { report("E01 cluster: receiver cleanup failed: ${error.message}") }
            receiverRegistered = false
        }
        handler.post {
            pending?.let(handler::removeCallbacks)
            if (sent != null && clearCard && ownerEpoch == nextOwner.get()) {
                for (binder in endpoints.mapNotNull { it.binder }) {
                    transact(binder, 5) { writeInt(SOURCE_BLUETOOTH) }
                    transact(binder, 2) {
                        writeInt(0); writeString(" "); writeString(" "); writeString(" ")
                        writeString(""); writeInt(SOURCE_BLUETOOTH)
                    }
                    transact(binder, 3) { writeInt(2); writeInt(SOURCE_BLUETOOTH) }
                }
            }
            endpoints.forEach { endpoint ->
                if (endpoint.bound) {
                    try { app.unbindService(endpoint.connection) }
                    catch (error: IllegalArgumentException) { report("E01 cluster: unbind failed: ${error.message}") }
                    endpoint.bound = false
                }
                endpoint.binder = null
            }
            btAudio.release()
            worker.quitSafely()
        }
    }

    companion object {
        private const val ACTION_MEDIA_SERVICE = "com.ecarx.xui.adaptapi.diminteraction.MediaService"
        private const val ACTION_AUDIO_REQUIRE = "com.neusoft.optimus.mmi.AudioRequireAction"
        private const val DESCRIPTOR = "com.ecarx.xui.adaptapi.diminteraction.IDimTransListener"
        private const val SOURCE_BLUETOOTH = 2
        private const val MIN_INTERVAL = 2000L
        private val nextOwner = AtomicLong()
        internal fun format(text: String?): String = text?.trim()?.take(31)?.ifEmpty { " " } ?: " "
    }
}
