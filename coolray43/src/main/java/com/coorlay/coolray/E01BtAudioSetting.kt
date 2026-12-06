package com.coorlay.coolray

import android.content.Context
import android.provider.Settings

/** Reversible, crash-recoverable lease on the factory setting used by DiPlay's media card. */
internal class E01BtAudioSetting(
    context: Context,
    private val report: (String) -> Unit,
    private val read: () -> String? = { Settings.System.getString(context.contentResolver, KEY) },
    private val write: (String?) -> Boolean = { Settings.System.putString(context.contentResolver, KEY, it) },
) {
    private val app = context.applicationContext
    private val state = app.getSharedPreferences("e01_bt_audio_lease", Context.MODE_PRIVATE)
    private var owners = 0

    @Synchronized fun acquire() { owners++ }

    @Synchronized fun release() {
        if (owners > 0) owners--
        if (owners == 0) restore()
    }

    @Synchronized fun ensureConnected(enabled: () -> Boolean) {
        if (!enabled()) return
        try {
            val current = read()
            if (current == CONNECTED) return
            if (!state.getBoolean(PENDING, false)) {
                if (!state.edit().putBoolean(PENDING, true).putString(ORIGINAL, current).commit()) {
                    report("E01 cluster: cannot save BTAudio restoration state")
                    return
                }
            }
            if (!write(CONNECTED)) {
                report("E01 cluster: BTAudio setting write was rejected")
                restore()
            }
        } catch (error: SecurityException) {
            report("E01 cluster: BTAudio permission denied: ${error.message}")
            restore()
        }
    }

    @Synchronized fun restore() {
        if (!state.getBoolean(PENDING, false)) return
        try {
            val current = read()
            val original = state.getString(ORIGINAL, null)
            if (current != CONNECTED || current == original ||
                write(original)) {
                if (current != CONNECTED && current != original)
                    report("E01 cluster: BTAudio changed externally; leaving it unchanged")
                if (!state.edit().clear().commit()) report("E01 cluster: could not clear BTAudio restoration state")
            } else {
                report("E01 cluster: BTAudio restoration was rejected; will retry")
            }
        } catch (error: SecurityException) {
            report("E01 cluster: BTAudio restoration permission denied: ${error.message}")
        }
    }

    companion object {
        private const val KEY = "BTAudio"
        private const val CONNECTED = "Connected"
        private const val PENDING = "pending"
        private const val ORIGINAL = "original"
    }
}
