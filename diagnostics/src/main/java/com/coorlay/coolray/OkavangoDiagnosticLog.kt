package com.coorlay.coolray

import android.os.SystemClock
import android.util.Log

internal object OkavangoDiagnosticLog {
    private const val TAG = "OkavangoDiagnostics"
    private const val MAX_ENTRIES = 200
    private val entries = ArrayDeque<String>()

    @Synchronized
    fun record(detail: String) {
        if (entries.size >= MAX_ENTRIES) entries.removeFirst()
        entries.addLast("${SystemClock.elapsedRealtime()} ms · $detail")
        Log.i(TAG, detail)
    }

    @Synchronized
    fun snapshot(): String = entries.joinToString(
        separator = "\n",
        prefix = "CarPlay Dev · diagnostic log · timestamps are milliseconds since boot\n",
        postfix = "\n",
    )
}
