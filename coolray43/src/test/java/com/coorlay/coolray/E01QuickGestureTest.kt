package com.coorlay.coolray

import com.shilapi.xcertplay.ui.ThreeFingerSwipeDetector
import com.shilapi.xcertplay.ui.ThreeFingerSwipeDetector.Decision
import com.shilapi.xcertplay.ui.ThreeFingerSwipeDetector.Phase
import org.junit.Assert.assertEquals
import org.junit.Test

class E01QuickGestureTest {
    @Test fun armsCancelsAndDrainsOnlyRapidThreeFingerSwipe() {
        val gesture = ThreeFingerSwipeDetector(72f, 1.15f, 350)
        assertEquals(Decision.PASS, gesture.onTouch(Phase.DOWN, 1, 0, 0f, 0f))
        assertEquals(Decision.PASS, gesture.onTouch(Phase.POINTER_DOWN, 2, 20, 0f, 0f))
        assertEquals(Decision.ARM, gesture.onTouch(Phase.POINTER_DOWN, 3, 40, 0f, 0f))
        assertEquals(Decision.TRIGGER, gesture.onTouch(Phase.MOVE, 3, 80, 0f, 80f))
        assertEquals(Decision.CONSUME, gesture.onTouch(Phase.UP, 1, 100, 0f, 80f))
        assertEquals(Decision.PASS, gesture.onTouch(Phase.DOWN, 1, 200, 0f, 0f))
        assertEquals(Decision.PASS, gesture.onTouch(Phase.POINTER_DOWN, 3, 700, 0f, 0f))
    }
}
