package com.coorlay.coolray

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Parcel
import com.coorlay.media.CarPlayNowPlaying
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
@LooperMode(LooperMode.Mode.PAUSED)
class E01ClusterMediaTest {
    @Test fun publishesAndClearsE01MusicCard() {
        val app = RuntimeEnvironment.getApplication()
        val component = ComponentName("com.neusoft.shockwave.instrumentserver",
            "com.ecarx.xui.adaptapi.diminteraction.MediaService")
        val intent = Intent("com.ecarx.xui.adaptapi.diminteraction.MediaService").setComponent(component)
        shadowOf(app.packageManager).addResolveInfoForIntent(intent, ResolveInfo().apply {
            serviceInfo = ServiceInfo().apply { packageName = component.packageName; name = component.className }
        })
        val sent = mutableListOf<String>()
        val initial = CountDownLatch(3)
        val cleared = CountDownLatch(3)
        val binder = object : Binder() {
            override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                data.enforceInterface("com.ecarx.xui.adaptapi.diminteraction.IDimTransListener")
                val value = when (code) {
                    5 -> "source:${data.readInt()}"
                    2 -> {
                        data.readInt()
                        val title = data.readString(); val album = data.readString(); val artist = data.readString()
                        val path = data.readString(); val source = data.readInt()
                        "media:$title|$album|$artist|$path|$source"
                    }
                    3 -> "state:${data.readInt()}:${data.readInt()}"
                    else -> return false
                }
                synchronized(sent) {
                    sent.add(value)
                    if (sent.size <= 3) initial.countDown() else cleared.countDown()
                }
                reply?.writeNoException()
                return true
            }
        }
        shadowOf(app).setComponentNameAndServiceForBindServiceForIntent(intent, component, binder)
        shadowOf(app).setBindServiceCallsOnServiceConnectedDirectly(true)
        val bt = E01BtAudioSetting(app, {}, { "Disconnected" }, { true })
        val media = E01ClusterMedia(app, bt, { false }, { true }, {})
        media.update(CarPlayNowPlaying(title = "Track", album = "Album", artist = "Artist", playing = true))
        assertTrue(initial.await(5, TimeUnit.SECONDS))
        assertEquals(listOf("source:2", "media:Track|Album|Artist|http://carplay|2", "state:1:2"),
            synchronized(sent) { sent.toList() })
        media.close()
        assertTrue(cleared.await(5, TimeUnit.SECONDS))
        assertEquals(listOf("source:2", "media: | | ||2", "state:2:2"),
            synchronized(sent) { sent.takeLast(3) })
    }

    @Test fun boundsAndNormalizesClusterText() {
        assertEquals(" ", E01ClusterMedia.format(null))
        assertEquals("x".repeat(31), E01ClusterMedia.format("x".repeat(40)))
    }
}
