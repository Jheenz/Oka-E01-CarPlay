package com.coorlay.coolray

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.media.MediaCodecList
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.ViewGroup.LayoutParams
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.coorlay.transport.LegacyUsbNative
import java.io.File
import java.util.Locale
import java.util.UUID

class OkavangoDiagnosticsActivity : Activity() {
    private val usb by lazy { getSystemService(Context.USB_SERVICE) as UsbManager }
    private lateinit var permissionAction: String
    private lateinit var devicesPanel: LinearLayout
    private var pendingDevice: String? = null
    private var usbOpenInProgress = false
    private var lastUsbOpenResult: String? = null

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != permissionAction) return
            @Suppress("DEPRECATION")
            val device = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
            val expected = pendingDevice ?: return
            if (device != null && device.deviceName != expected) return
            pendingDevice = null
            refreshUsb()
        }
    }

    @Suppress("DEPRECATION") // API 22 uses the default display and the pre-API 33 receiver overload.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionAction = "$packageName.USB_DIAGNOSTIC_PERMISSION.${UUID.randomUUID()}"
        val filter = IntentFilter(permissionAction)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(permissionReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(permissionReceiver, filter)

        val screen = DisplayMetrics()
        windowManager.defaultDisplay.getRealMetrics(screen)
        val jni = runCatching {
            LegacyUsbNative.checkInvalidDescriptor()
        }.fold({ if (it == -9) "passed (EBADF)" else "failed (returned $it)" },
            { "failed (${it.javaClass.simpleName})" })
        val codecs = runCatching {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
                .filter { !it.isEncoder && "video/avc" in it.supportedTypes }
                .joinToString { it.name }.ifEmpty { "none" }
        }.getOrElse { "unavailable (${it.javaClass.simpleName})" }
        val summary = "Android API ${Build.VERSION.SDK_INT} · ${Build.MODEL}\n" +
            "Display ${screen.widthPixels} × ${screen.heightPixels}\nUSB JNI self-check: $jni\nAVC decoders: $codecs"
        OkavangoDiagnosticLog.record(summary.replace('\n', ' '))

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = (24 * screen.density).toInt()
            setPadding(padding, padding, padding, padding)
        }
        page.addView(label("CarPlay Dev diagnostics\nCarPlay sessions are disabled in this build.\n\n$summary"))
        val buttons = LinearLayout(this)
        buttons.addView(button("Refresh USB") { refreshUsb() })
        buttons.addView(button("Export log") { chooseLogDestination() })
        buttons.addView(button("Run local AVC test") {
            startActivity(Intent(this, LocalAvcDiagnosticActivity::class.java))
        })
        page.addView(buttons)
        devicesPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(devicesPanel)
        setContentView(ScrollView(this).apply { addView(page) })
        refreshUsb()
    }

    private fun refreshUsb() {
        devicesPanel.removeAllViews()
        val reading = runCatching { usb.deviceList.values.sortedBy { it.deviceId } }
        val devices = reading.getOrElse {
            val detail = "USB enumeration failed (${it.javaClass.simpleName})"
            devicesPanel.addView(label(detail))
            OkavangoDiagnosticLog.record(detail)
            return
        }
        if (pendingDevice != null && devices.none { it.deviceName == pendingDevice }) pendingDevice = null
        val summary = if (devices.isEmpty()) "USB host · no devices detected"
            else "USB host · ${devices.size} device(s) connected · ${devices.count { it.vendorId == 0x05ac }} Apple"
        devicesPanel.addView(label(summary))
        lastUsbOpenResult?.let { devicesPanel.addView(label(it)) }
        OkavangoDiagnosticLog.record(summary)
        for (device in devices) {
            val result = runCatching { usb.hasPermission(device) }
            val permission = result.fold(Boolean::toString, { "unavailable (${it.javaClass.simpleName})" })
            val details = buildString {
                appendLine("${deviceLabel(device)} · connected · hasPermission() = $permission")
                if (device.configurationCount == 0) appendLine("Configurations: none reported")
                for (configIndex in 0 until device.configurationCount) {
                    val config = device.getConfiguration(configIndex)
                    appendLine("Configuration ${config.id} · ${config.interfaceCount} interface descriptor(s)")
                    for (index in 0 until config.interfaceCount) {
                        val iface = config.getInterface(index)
                        appendLine("Interface ${iface.id} alt ${iface.alternateSetting} · " +
                            "class ${hexByte(iface.interfaceClass)} / subclass ${hexByte(iface.interfaceSubclass)} / " +
                            "protocol ${hexByte(iface.interfaceProtocol)} · ${iface.endpointCount} endpoint(s)")
                    }
                }
            }.trimEnd()
            devicesPanel.addView(label(details))
            details.lineSequence().forEach(OkavangoDiagnosticLog::record)
            if (result.getOrNull() == false) {
                devicesPanel.addView(button("Request USB permission for ${deviceLabel(device)}") {
                    requestUsbPermission(device)
                }.apply { isEnabled = pendingDevice == null })
            }
            if (device.vendorId == 0x05ac && result.getOrNull() == true) {
                devicesPanel.addView(button("Test USB open and close for ${deviceLabel(device)}") {
                    testUsbOpen(device)
                }.apply { isEnabled = !usbOpenInProgress })
            }
        }
        if (pendingDevice != null) devicesPanel.addView(label("Waiting for Android’s USB permission result"))
    }

    private fun testUsbOpen(selected: UsbDevice) {
        if (usbOpenInProgress) return
        usbOpenInProgress = true
        val description = deviceLabel(selected)
        lastUsbOpenResult = "$description · checking USB open"
        refreshUsb()
        Thread({
            val outcome = runCatching {
                val connected = checkNotNull(usb.deviceList[selected.deviceName]) { "device disconnected" }
                check(connected.deviceId == selected.deviceId && connected.vendorId == selected.vendorId &&
                    connected.productId == selected.productId) { "device changed; refresh USB" }
                check(usb.hasPermission(connected)) { "USB permission missing" }
                requireNotNull(usb.openDevice(connected)) { "Android returned no USB connection" }.let { connection ->
                    try {
                        check(connection.fileDescriptor >= 0) { "Android returned an invalid USB descriptor" }
                    } finally {
                        connection.close()
                    }
                }
                "$description · USB open and close passed"
            }.getOrElse { "$description · USB open or close failed (${it.javaClass.simpleName}: ${it.message.orEmpty()})" }
            OkavangoDiagnosticLog.record(outcome)
            runOnUiThread {
                if (!isDestroyed) {
                    usbOpenInProgress = false
                    lastUsbOpenResult = outcome
                    refreshUsb()
                }
            }
        }, "okavango-usb-open-test").start()
    }

    private fun requestUsbPermission(selected: UsbDevice) {
        if (pendingDevice != null) return
        val action = runCatching {
            val connected = usb.deviceList[selected.deviceName]
            if (connected == null || usb.hasPermission(connected)) {
                refreshUsb()
                return
            }
            pendingDevice = connected.deviceName
            val flags = PendingIntent.FLAG_ONE_SHOT or
                if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val result = PendingIntent.getBroadcast(this, 0, Intent(permissionAction).setPackage(packageName), flags)
            usb.requestPermission(connected, result)
        }
        action.onSuccess {
            OkavangoDiagnosticLog.record("User requested USB permission for ${deviceLabel(selected)}")
        }.onFailure {
            pendingDevice = null
            OkavangoDiagnosticLog.record("USB permission request failed (${it.javaClass.simpleName})")
            Toast.makeText(this, "USB permission request failed", Toast.LENGTH_LONG).show()
        }
        refreshUsb()
    }

    @Suppress("DEPRECATION") // The platform document picker works on API 22.
    private fun chooseLogDestination() {
        try {
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/plain"
                putExtra(Intent.EXTRA_TITLE, "okavango-diagnostics.txt")
            }, EXPORT_LOG)
        } catch (_: android.content.ActivityNotFoundException) {
            exportLog(null)
        }
    }

    @Deprecated("Uses the platform document picker on API 22")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == EXPORT_LOG && resultCode == RESULT_OK) data?.data?.let(::exportLog)
    }

    private fun exportLog(destination: android.net.Uri?) {
        val snapshot = OkavangoDiagnosticLog.snapshot()
        Thread({
            val outcome = runCatching {
                if (destination != null) {
                    val stream = checkNotNull(contentResolver.openOutputStream(destination, "wt"))
                    stream.bufferedWriter(Charsets.UTF_8).use { it.write(snapshot) }
                    "Diagnostic log exported"
                } else {
                    File(filesDir, "okavango-diagnostics.txt").writeText(snapshot)
                    "Picker unavailable. Log saved in CarPlay Dev’s private files."
                }
            }.getOrElse { "Log export failed (${it.javaClass.simpleName})" }
            OkavangoDiagnosticLog.record(outcome)
            runOnUiThread {
                if (!isDestroyed) Toast.makeText(this, outcome, Toast.LENGTH_LONG).show()
            }
        }, "okavango-log-export").start()
    }

    override fun onDestroy() {
        unregisterReceiver(permissionReceiver)
        super.onDestroy()
    }

    private fun label(content: String) = TextView(this).apply { text = content; textSize = 17f }

    private fun button(title: String, action: () -> Unit) = Button(this).apply {
        text = title
        layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        setOnClickListener { action() }
    }

    private fun deviceLabel(device: UsbDevice) =
        String.format(Locale.ROOT, "%04x:%04x", device.vendorId, device.productId)

    private fun hexByte(value: Int) = String.format(Locale.ROOT, "0x%02x", value)

    private companion object {
        const val EXPORT_LOG = 22
    }
}
