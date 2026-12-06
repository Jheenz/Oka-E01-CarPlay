package com.coorlay.media

import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Test

class LegacyNavigationRoutingTest {
    @Test fun onlyExplicitSelectionChangesGuidanceRoute() {
        assertEquals(AudioManager.STREAM_MUSIC, legacyAudioStream("default", 100, null))
        assertEquals(14, legacyAudioStream("default", 100, 14))
        assertEquals(AudioManager.STREAM_MUSIC, legacyAudioStream("default", 102, 14))
        assertEquals(AudioManager.STREAM_MUSIC, legacyAudioStream("media", 102, 14))
        assertEquals(AudioManager.STREAM_MUSIC, legacyAudioStream("telephony", 100, 14))
    }
}
