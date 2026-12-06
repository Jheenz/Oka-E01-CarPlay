package com.coorlay.coolray

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.Switch
import android.widget.TextView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.ByteArrayOutputStream
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], qualifiers = "w1280dp-h426dp-hdpi")
@ConscryptMode(ConscryptMode.Mode.OFF)
class CoorlayHomeViewTest {
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun vehicleIconRequiresA256PixelPng() {
        fun image(width: Int, format: Bitmap.CompressFormat): ByteArray {
            val bitmap = Bitmap.createBitmap(width, 256, Bitmap.Config.ARGB_8888)
            return ByteArrayOutputStream().use { output ->
                assertTrue(bitmap.compress(format, 100, output))
                bitmap.recycle()
                output.toByteArray()
            }
        }
        assertTrue(validCarPlayReturnIcon(image(256, Bitmap.CompressFormat.PNG)))
        assertFalse(validCarPlayReturnIcon(image(128, Bitmap.CompressFormat.PNG)))
        assertFalse(validCarPlayReturnIcon(image(256, Bitmap.CompressFormat.JPEG)))
        assertFalse(validCarPlayReturnIcon(byteArrayOf(1, 2, 3)))
    }

    @Test fun sidebarIconsKeepAccessibleNamesAndActions() {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            val calls = mutableListOf<Int>()
            val home = CoorlayHomeView(RuntimeEnvironment.getApplication(),
                (0..3).map { index -> { calls.add(index); Unit } })
            val settings = views(home).single { it.isClickable && it.contentDescription == "Settings" } as ViewGroup
            val exit = views(home).single { it.isClickable && it.contentDescription == "Exit" } as ViewGroup
            assertTrue(views(settings).any { it is ImageView })
            assertTrue(views(exit).any { it is ImageView })
            assertTrue(views(settings).filterIsInstance<TextView>().isEmpty())
            assertTrue(views(exit).filterIsInstance<TextView>().isEmpty())
            settings.performClick()
            exit.performClick()
            assertEquals(listOf(2, 3), calls)
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test fun wiredActionAndReturnToSessionRemainUsableAtE01Viewport() {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            val calls = mutableListOf<Int>()
            val home = CoorlayHomeView(RuntimeEnvironment.getApplication(),
                (0..3).map { index -> { calls.add(index); Unit } })
            home.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(640, View.MeasureSpec.EXACTLY))
            home.layout(0, 0, 1920, 640)
            val connect = buttons(home).single { it.text == "Connect via USB" }
            assertTrue(connect.height > 0)
            val rect = android.graphics.Rect()
            connect.getDrawingRect(rect)
            home.offsetDescendantRectToMyCoords(connect, rect)
            assertTrue(rect.bottom <= 640)
            connect.performClick()
            home.carPlayRunning(false)
            assertEquals("Back to CarPlay", connect.text.toString())
            connect.performClick()
            assertEquals(listOf(1, 1), calls)
            val wireless = buttons(home).singleOrNull { it.text == "Wireless connection" }
            if (BuildConfig.WIRELESS_ENABLED) {
                assertNotNull(wireless)
                wireless!!.performClick()
                home.carPlayRunning(true)
                connect.performClick()
                assertEquals(listOf(1, 1, 0, 0), calls)
            } else assertNull(wireless)
            home.carPlayRunning(null)
            assertEquals("Connect via USB", connect.text.toString())
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test fun settingsTabsSwitchInPlaceAndKeepVehicleSettings() {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val prefs = activity.getSharedPreferences("settings-test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val journal = ConnectionJournal(activity.cacheDir)
        val host = object : SettingsScreens.Host {
            override val prefs = prefs
            override val destroyed = false
            override val videoActive = false
            override var bluetoothSnapshot: BluetoothSnapshot? = null
            override fun log(message: String, display: Boolean) {}
            override fun cancelPreflight() {}
            override fun stopSession() {}
            override fun probeBluetooth(done: (BluetoothSnapshot) -> Unit) {}
            override fun cancelBluetoothProbe() {}
            override fun probeBluetoothForDiagnostics(done: (BluetoothSnapshot) -> Unit) {}
            override fun displaySelection() = CarPlayResolution.select(1920, 640)
            override fun recordUsbDiagnostics() {}
            override fun wallpaperChanged() {}
            override fun vehicleSettingsChanged() {}
        }
        val settings = SettingsScreens(activity, host, journal)
        try {
            settings.settingsMenu()
            val dialog = ShadowDialog.getLatestDialog()
            val root = dialog.window!!.decorView
            val vehicleCard = views(root).filterIsInstance<ViewGroup>()
                .single { it.contentDescription?.startsWith("Vehicle.") == true }
            val icon = views(vehicleCard).filterIsInstance<ImageView>().single()
            assertEquals(0xff35d566.toInt(), icon.imageTintList?.defaultColor)
            fun tap(label: String) = buttons(root).single { it.text == label }.performClick()
            tap("Vehicle")
            assertSame(dialog, ShadowDialog.getLatestDialog())
            assertTrue(dialog.isShowing)
            val wheel = views(root).filterIsInstance<Switch>().single { it.contentDescription == "Steering-wheel media keys" }
            wheel.performClick()
            assertFalse(prefs.getBoolean("e01WheelKeys", true))
            tap("Connection")
            assertSame(dialog, ShadowDialog.getLatestDialog())
            assertTrue(buttons(root).single { it.text == "Connection" }.isSelected)
            assertFalse(views(root).filterIsInstance<TextView>().any { it.text.contains("1 A") || it.text.contains("Wi-Fi Direct") })
            tap("Vehicle")
            assertFalse(views(root).filterIsInstance<Switch>().single { it.contentDescription == "Steering-wheel media keys" }.isChecked)
            dialog.onBackPressed()
            assertTrue(dialog.isShowing)
            assertTrue(buttons(root).single { it.text == "Overview" }.isSelected)
            dialog.onBackPressed()
            assertFalse(dialog.isShowing)
        } finally {
            settings.close()
            journal.close()
            activity.finish()
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun carPlayCornersAreBlackButCenterAndEdgesRemainTransparent() {
        val mask = CarPlayCornerMask(RuntimeEnvironment.getApplication())
        mask.layout(0, 0, 300, 160)
        val image = Bitmap.createBitmap(300, 160, Bitmap.Config.ARGB_8888)
        mask.draw(Canvas(image))
        assertEquals(Color.BLACK, image.getPixel(0, 0))
        assertEquals(Color.BLACK, image.getPixel(299, 0))
        assertEquals(Color.BLACK, image.getPixel(0, 159))
        assertEquals(Color.BLACK, image.getPixel(299, 159))
        assertEquals(Color.BLACK, image.getPixel(10, 10))
        assertEquals(Color.TRANSPARENT, image.getPixel(20, 20))
        assertEquals(Color.TRANSPARENT, image.getPixel(150, 80))
        assertEquals(Color.TRANSPARENT, image.getPixel(0, 80))
        assertFalse(mask.isClickable)
    }

    @Test fun connectionScreenKeepsProgressErrorsAndCancelAction() {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            val screen = ConnectionProgressView(RuntimeEnvironment.getApplication())
            var cancelled = false
            screen.start("Connecting to iPhone", listOf("USB", "CarPlay", "Video"), { cancelled = true })
            screen.step(1, "Preparing connection")
            screen.step(0, "Still preparing")
            assertTrue(screen.showing)
            assertTrue(views(screen).filterIsInstance<TextView>().any { it.text == "Step 2 of 3" })
            val labels = views(screen).filterIsInstance<TextView>()
            assertTrue(labels.any { it.contentDescription == "USB, completed" && !it.isClickable })
            assertTrue(labels.any { it.contentDescription == "CarPlay, in progress" && !it.isClickable })
            assertTrue(labels.any { it.contentDescription == "Video, upcoming" && !it.isClickable })
            screen.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(640, View.MeasureSpec.EXACTLY))
            screen.layout(0, 0, 1920, 640)
            val cancel = buttons(screen).single { it.text == "Cancel" }
            val rect = android.graphics.Rect()
            cancel.getDrawingRect(rect)
            screen.offsetDescendantRectToMyCoords(cancel, rect)
            assertTrue(rect.bottom <= 640)
            screen.back()
            assertTrue(cancelled)
            var retried = false
            screen.failed("Check the cable", "Close" to {}, "Try again" to { retried = true })
            assertTrue(views(screen).filterIsInstance<TextView>().any { it.text == "Check the cable" })
            assertTrue(views(screen).filterIsInstance<TextView>().any { it.contentDescription == "CarPlay, failed" })
            buttons(screen).single { it.text == "Try again" }.performClick()
            assertTrue(retried)
            screen.hide()
            assertFalse(screen.showing)
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    private fun views(view: View): List<View> = listOf(view) +
        if (view is ViewGroup) (0 until view.childCount).flatMap { views(view.getChildAt(it)) } else emptyList()

    private fun buttons(view: View): List<Button> = when (view) {
        is Button -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { buttons(view.getChildAt(it)) }
        else -> emptyList()
    }
}
