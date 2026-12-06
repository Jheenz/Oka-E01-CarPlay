package com.coorlay.coolray

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.shilapi.xcertplay.ui.component.QuickHudView
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class E01QuickBarTest {
    @Test fun navigationAndExitUseTheBarCallbacks() {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            var stream = -1
            var exits = 0
            val bar = QuickHudView(RuntimeEnvironment.getApplication(), false, 3,
                {}, { stream = it }, {}, { exits++ }, {})
            bar.open()
            click(bar, "Audio routing · 3")
            click(bar, "14")
            assertEquals(14, stream)
            click(bar, "Close app")
            assertEquals(0, exits)
            click(bar, "Exit?")
            assertEquals(1, exits)
            bar.dismissNow()
            assertEquals(View.GONE, bar.visibility)
        } finally {
            Locale.setDefault(previous)
        }
    }

    private fun click(view: View, text: String): Boolean {
        if (view is TextView && view.text.toString() == text) return view.performClick()
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) if (click(view.getChildAt(i), text)) return true
        }
        return false
    }
}
