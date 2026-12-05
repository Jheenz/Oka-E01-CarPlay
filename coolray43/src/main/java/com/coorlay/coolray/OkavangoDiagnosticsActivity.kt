package com.coorlay.coolray

import android.app.Activity
import android.content.Context
import android.hardware.usb.UsbManager
import android.media.MediaCodecList
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import android.widget.ScrollView
import android.widget.TextView
import com.coorlay.transport.LegacyUsbNative

class OkavangoDiagnosticsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val screen = DisplayMetrics()
        windowManager.defaultDisplay.getRealMetrics(screen)
        val appleDeviceCount = runCatching {
            val usb = getSystemService(Context.USB_SERVICE) as UsbManager
            usb.deviceList.values.count { it.vendorId == 0x05ac }.toString()
        }.getOrDefault("unavailable")
        val decoderNames = runCatching {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
                .filter { !it.isEncoder && "video/avc" in it.supportedTypes }
                .joinToString { it.name }.ifEmpty { "none" }
        }.getOrDefault("unavailable")
        val usbJni = runCatching {
            // Check JNI and errno handling with an invalid file descriptor.
            LegacyUsbNative.transfer(-1, 0x81, ByteArray(1), 0, 1, 1) == -9
        }.getOrDefault(false)

        val details = TextView(this).apply {
            textSize = 17f
            val padding = (24 * screen.density).toInt()
            setPadding(padding, padding, padding, padding)
            text = buildString {
                appendLine("CarPlay Dev diagnostics")
                appendLine("Wired CarPlay is disabled in this build.")
                appendLine()
                appendLine("Android API ${Build.VERSION.SDK_INT} · ${Build.MODEL}")
                appendLine("Display ${screen.widthPixels} × ${screen.heightPixels}")
                appendLine("Apple USB devices visible to Android: $appleDeviceCount")
                appendLine("USB JNI self-check: ${if (usbJni) "passed" else "failed"}")
                append("AVC decoders: $decoderNames")
            }
        }
        setContentView(ScrollView(this).apply { addView(details) })
    }
}
