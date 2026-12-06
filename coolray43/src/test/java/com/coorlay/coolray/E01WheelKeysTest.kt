package com.coorlay.coolray

import android.view.KeyEvent
import android.content.ComponentName
import android.content.pm.PackageManager
import com.coorlay.airplay.CarPlayMediaButton
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

class E01WheelKeysTest {
    @Test fun onlyMappedKeysAreClaimedDuringLiveSession() {
        assertTrue(E01WheelKeys.claims(KeyEvent.KEYCODE_MEDIA_NEXT, true))
        assertFalse(E01WheelKeys.claims(KeyEvent.KEYCODE_MEDIA_NEXT, false))
        assertFalse(E01WheelKeys.claims(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, true))
    }

    @RunWith(RobolectricTestRunner::class)
    @Config(sdk = [29])
    @ConscryptMode(ConscryptMode.Mode.OFF)
    class E01MediaButtonsTest {
        @Test fun receiverIsOwnedOnlyWhileSessionIsLive() {
            val context = RuntimeEnvironment.getApplication()
            val component = ComponentName(context, E01MediaButtonReceiver::class.java)
            var live = false
            val sent = mutableListOf<Int>()
            val buttons = E01MediaButtons(context, { live }, { sent.add(it) })
            buttons.start()
            assertFalse(buttons.dispatch(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_NEXT)))
            live = true
            buttons.start()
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
