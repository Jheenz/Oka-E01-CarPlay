package com.coorlay.transport

/** JNI binding for the diagnostic invalid-file-descriptor check. */
internal object LegacyUsbNative {
    init {
        System.loadLibrary("coorlay_legacy_usb")
    }

    fun checkInvalidDescriptor(): Int = transfer(-1, 0x81, ByteArray(1), 0, 1, 1)

    private external fun transfer(fd: Int, endpoint: Int, data: ByteArray, offset: Int, length: Int, timeout: Int): Int
}
