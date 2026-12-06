package com.coorlay.coolray

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import java.io.IOException

internal fun Context.carPlayReturnIcon(): ByteArray {
    val custom = try {
        assets.open("ic_carplay_return.png").use { it.readBytes() }
    } catch (error: IOException) {
        Log.w("CarPlay", "Local vehicle icon unavailable; using the default icon", error)
        return resources.openRawResource(R.raw.ic_carplay_return).use { it.readBytes() }
    }
    if (validCarPlayReturnIcon(custom)) return custom
    Log.w("CarPlay", "Local vehicle icon must be a 256x256 PNG; using the default icon")
    return resources.openRawResource(R.raw.ic_carplay_return).use { it.readBytes() }
}

internal fun validCarPlayReturnIcon(data: ByteArray): Boolean {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
    return bounds.outWidth == 256 && bounds.outHeight == 256 && bounds.outMimeType == "image/png"
}
