package com.coorlay.coolray

import android.view.KeyEvent
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.media.session.PlaybackState
import android.os.Binder
import android.os.Handler
import android.os.Looper
import android.os.Parcel
import com.coorlay.airplay.CarPlayMediaButton
import com.coorlay.media.CarPlayCallState.Phase
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.LooperMode
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class E01WheelKeysTest {
    @Test fun e01FactoryKeysForwardOneCommandPerPressAndIgnoreOtherControls() {
        val keys = E01HardKeyDecoder()
        assertNull(keys.command(163, 1))
        assertNull(keys.command(163, 1))
        assertEquals(CarPlayMediaButton.NEXT, keys.command(163, 0))
        assertNull(keys.command(163, 0))
        assertNull(keys.command(165, 1))
        assertEquals(CarPlayMediaButton.PREVIOUS, keys.command(165, 0))
        assertNull(keys.command(115, 1))
        assertNull(keys.command(115, 0))
        assertNull(keys.command(163, 1))
        assertNull(keys.command(163, 2))
        assertNull(keys.command(163, 0))
        keys.command(163, 1)
        keys.reset()
        assertNull(keys.command(163, 0))
    }

    @Test fun centerShortPressTogglesPlaybackAndHoldSuppressesRelease() {
        val keys = E01HardKeyDecoder()
        assertNull(keys.command(267, 0))
        assertNull(keys.command(267, 1))
        assertEquals(CarPlayMediaButton.PLAY_PAUSE, keys.command(267, 0))
        assertNull(keys.command(267, 1))
        assertNull(keys.command(267, 1))
        assertNull(keys.command(267, 2))
        assertTrue(keys.holdCenter())
        assertFalse(keys.holdCenter())
        assertNull(keys.command(267, 0))
        keys.command(267, 1)
        keys.reset()
        assertFalse(keys.holdCenter())
        assertNull(keys.command(267, 0))
    }

    @Test fun onlyMappedKeysAreClaimedDuringLiveSession() {
        assertTrue(E01WheelKeys.claims(KeyEvent.KEYCODE_MEDIA_NEXT, true))
        assertFalse(E01WheelKeys.claims(KeyEvent.KEYCODE_MEDIA_NEXT, false))
        assertFalse(E01WheelKeys.claims(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, true))
    }

    @RunWith(RobolectricTestRunner::class)
    @Config(sdk = [29])
    @ConscryptMode(ConscryptMode.Mode.OFF)
    @LooperMode(LooperMode.Mode.PAUSED)
    class E01MediaButtonsTest {
        @Test fun phoneHoldDeclinesAt750msBeforeReleaseWithoutAnswering() {
            var phase: Phase? = Phase.RINGING
            val commands = mutableListOf<E01CallKeyHandler.Command>()
            val key = E01CallKeyHandler(Handler(Looper.getMainLooper()), { phase }, { commands.add(it) })
            val looper = shadowOf(Looper.getMainLooper())
            key.onKey(1)
            key.onKey(1)
            looper.idleFor(749, TimeUnit.MILLISECONDS)
            assertTrue(commands.isEmpty())
            looper.idleFor(1, TimeUnit.MILLISECONDS)
            assertEquals(listOf(E01CallKeyHandler.Command.END), commands)
            looper.idleFor(2, TimeUnit.SECONDS)
            key.onKey(0)
            assertEquals(listOf(E01CallKeyHandler.Command.END), commands)

            key.onKey(1)
            looper.idleFor(749, TimeUnit.MILLISECONDS)
            key.onKey(0)
            looper.idleFor(1, TimeUnit.MILLISECONDS)
            assertEquals(listOf(E01CallKeyHandler.Command.END, E01CallKeyHandler.Command.ANSWER), commands)
            phase = Phase.ACTIVE
            key.onKey(1)
            key.onKey(0)
            assertEquals(E01CallKeyHandler.Command.END, commands.last())
        }

        @Test fun phoneHoldCancelsOnCallChangeOrDisconnect() {
            var phase: Phase? = Phase.RINGING
            val commands = mutableListOf<E01CallKeyHandler.Command>()
            val key = E01CallKeyHandler(Handler(Looper.getMainLooper()), { phase }, { commands.add(it) })
            val looper = shadowOf(Looper.getMainLooper())
            key.onKey(1)
            phase = Phase.ACTIVE
            looper.idleFor(750, TimeUnit.MILLISECONDS)
            key.onKey(0)
            assertTrue(commands.isEmpty())
            phase = Phase.RINGING
            key.onKey(1)
            key.reset()
            looper.idleFor(750, TimeUnit.MILLISECONDS)
            key.onKey(0)
            assertTrue(commands.isEmpty())
            phase = null
            key.onKey(1)
            phase = Phase.RINGING
            key.onKey(0)
            assertTrue(commands.isEmpty())
        }

        @Test fun centerHoldRequestsSiriAtThreeQuartersOfASecondAndDisconnectCancelsIt() {
            val media = mutableListOf<Int>()
            var siri = 0
            val wheel = E01HardKeyHandler(Handler(Looper.getMainLooper()), { media.add(it) }, { siri++ })
            val looper = shadowOf(Looper.getMainLooper())
            wheel.onKey(267, 1)
            looper.idleFor(749, TimeUnit.MILLISECONDS)
            assertEquals(0, siri)
            wheel.onKey(267, 0)
            assertEquals(listOf(CarPlayMediaButton.PLAY_PAUSE), media)
            looper.idleFor(1, TimeUnit.MILLISECONDS)
            assertEquals(0, siri)

            wheel.onKey(267, 1)
            wheel.onKey(267, 2)
            looper.idleFor(750, TimeUnit.MILLISECONDS)
            assertEquals(1, siri)
            wheel.onKey(267, 0)
            assertEquals(listOf(CarPlayMediaButton.PLAY_PAUSE), media)

            wheel.onKey(267, 1)
            wheel.reset()
            looper.idleFor(750, TimeUnit.MILLISECONDS)
            wheel.onKey(267, 0)
            assertEquals(1, siri)
            assertEquals(listOf(CarPlayMediaButton.PLAY_PAUSE), media)
        }

        @Test fun factoryListenerBindsExplicitlyAndUnregistersOnClose() {
            val component = ComponentName("factory.package", "factory.package.KeyService")
            val transactions = mutableListOf<Int>()
            val completed = CountDownLatch(1)
            val binder = object : Binder() {
                override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                    data.enforceInterface(OemHardKeys.REQUEST_DESCRIPTOR)
                    assertNotNull(data.readStrongBinder())
                    synchronized(transactions) { transactions.add(code) }
                    reply?.writeNoException()
                    return true
                }
            }
            val context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
                lateinit var connection: ServiceConnection
                var unbound = false
                override fun getApplicationContext(): Context = this
                override fun bindService(intent: Intent, service: ServiceConnection, flags: Int): Boolean {
                    assertEquals(component, intent.component)
                    connection = service
                    service.onServiceConnected(component, binder)
                    return true
                }
                override fun unbindService(service: ServiceConnection) {
                    assertSame(connection, service)
                    unbound = true
                }
            }
            val keys = OemHardKeys(context, { if (it == "HARDKEY unregister ok") completed.countDown() }, component) { _, _ -> }
            assertTrue(keys.start())
            keys.close()
            keys.close()
            context.connection.onServiceConnected(component, binder)
            assertTrue(completed.await(5, TimeUnit.SECONDS))
            assertEquals(listOf(OemHardKeys.TRANSACTION_REQUEST, OemHardKeys.TRANSACTION_UNREQUEST),
                synchronized(transactions) { transactions.toList() })
            assertTrue(context.unbound)
        }

        @Test fun receiverIsOwnedOnlyWhileSessionIsLive() {
            val context = RuntimeEnvironment.getApplication()
            val component = ComponentName(context, E01MediaButtonReceiver::class.java)
            var live = false
            val sent = mutableListOf<Int>()
            val buttons = E01MediaButtons(context, { live }, { sent.add(it) })
            buttons.start(false)
            assertFalse(buttons.dispatch(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_NEXT)))
            live = true
            buttons.start(true)
            assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                context.packageManager.getComponentEnabledSetting(component))
            assertTrue(buttons.dispatch(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_NEXT)))
            assertEquals(listOf(CarPlayMediaButton.NEXT), sent)
            live = false
            assertFalse(buttons.dispatch(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_NEXT)))
            buttons.stop()
            assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                context.packageManager.getComponentEnabledSetting(component))
        }

        @Test fun activeMediaSessionReflectsPlaybackForMediaButtonPriority() {
            val buttons = E01MediaButtons(RuntimeEnvironment.getApplication(), { true }, { true })
            buttons.start(true)
            assertEquals(PlaybackState.STATE_PLAYING, E01MediaButtons.playbackState(true).state)
            buttons.updatePlayback(false)
            val paused = E01MediaButtons.playbackState(false)
            assertEquals(PlaybackState.STATE_PAUSED, paused.state)
            assertEquals(PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS,
                paused.actions)
            buttons.stop()
        }

        @Test fun failedSendDoesNotClaimTheKey() {
            val buttons = E01MediaButtons(RuntimeEnvironment.getApplication(), { true }, { false })
            assertFalse(buttons.dispatch(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_NEXT)))
        }
    }

    @Test fun commandsAreSentOnlyForInitialPress() {
        assertEquals(CarPlayMediaButton.NEXT,
            E01WheelKeys.command(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN, 0, true))
        assertEquals(CarPlayMediaButton.PREVIOUS,
            E01WheelKeys.command(KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.ACTION_DOWN, 0, true))
        assertNull(E01WheelKeys.command(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_UP, 0, true))
        assertNull(E01WheelKeys.command(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN, 1, true))
        assertNull(E01WheelKeys.command(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN, 0, false))
    }
}
