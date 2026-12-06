package com.coorlay.coolray

import android.content.Context
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class E01BtAudioSettingTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private var value: String? = "Disconnected"
    private var deny = false
    private val reports = mutableListOf<String>()
    private fun setting() = E01BtAudioSetting(context, { reports.add(it) }, { value }, {
        if (deny) throw SecurityException("denied")
        value = it
        true
    })

    @Before fun reset() {
        context.getSharedPreferences("e01_bt_audio_lease", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test fun restoresOriginalAfterLastOverlappingSession() {
        val setting = setting()
        setting.acquire(); setting.ensureConnected { true }
        assertEquals("Connected", value)
        setting.acquire(); setting.release()
        assertEquals("Connected", value)
        setting.release()
        assertEquals("Disconnected", value)
    }

    @Test fun crashRecoveryRestoresNullAndDoesNotOverwriteExternalChange() {
        value = null
        setting().ensureConnected { true }
        setting().restore()
        assertNull(value)
        value = "Disconnected"
        setting().ensureConnected { true }
        value = "Other"
        setting().restore()
        assertEquals("Other", value)
    }

    @Test fun disabledAndPermissionDeniedNeverChangeFactoryValue() {
        val setting = setting()
        setting.ensureConnected { false }
        assertEquals("Disconnected", value)
        deny = true
        setting.ensureConnected { true }
        assertEquals("Disconnected", value)
        assertTrue(reports.any { "permission denied" in it })
    }

    @Test fun failedRestoreIsRetriedWhenPermissionReturns() {
        val setting = setting()
        setting.ensureConnected { true }
        deny = true
        setting.restore()
        assertEquals("Connected", value)
        deny = false
        setting().restore()
        assertEquals("Disconnected", value)
    }
}
