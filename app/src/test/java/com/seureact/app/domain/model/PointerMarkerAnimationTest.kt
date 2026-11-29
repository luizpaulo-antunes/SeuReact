package com.seureact.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PointerMarkerAnimationTest {
    @Test
    fun `marker fades in and out within its timeline duration`() {
        val start = PointerMarkerAnimation.frame(PointerStyle.FINGER, 0L)
        val visible = PointerMarkerAnimation.frame(PointerStyle.FINGER, 240L)
        val end = PointerMarkerAnimation.frame(PointerStyle.FINGER, PointerMarkerAnimation.DURATION_MS)

        assertEquals(0f, start.iconAlpha, 0.001f)
        assertTrue(visible.iconAlpha > 0.95f)
        assertEquals(0f, end.iconAlpha, 0.001f)
        assertEquals(0f, end.primaryRingAlpha, 0.001f)
    }

    @Test
    fun `finger presses while arrow travels toward target`() {
        val fingerPressed = PointerMarkerAnimation.frame(PointerStyle.FINGER, 456L)
        val arrowStart = PointerMarkerAnimation.frame(PointerStyle.ARROW, 0L)
        val arrowSettled = PointerMarkerAnimation.frame(PointerStyle.ARROW, 480L)

        assertTrue(fingerPressed.iconScale < 1f)
        assertTrue(fingerPressed.iconOffsetYFactor > 0f)
        assertTrue(arrowStart.iconOffsetXFactor < 0f)
        assertTrue(arrowStart.iconOffsetYFactor > 0f)
        assertEquals(0f, arrowSettled.iconOffsetXFactor, 0.001f)
        assertEquals(0f, arrowSettled.iconOffsetYFactor, 0.001f)
    }

    @Test
    fun `click marker emits radial burst`() {
        val click = PointerMarkerAnimation.frame(PointerStyle.MOUSE, 300L)
        val finger = PointerMarkerAnimation.frame(PointerStyle.FINGER, 300L)

        assertTrue(click.burstAlpha > 0f)
        assertTrue(click.burstRadiusFactor > 0f)
        assertEquals(0f, finger.burstAlpha, 0.001f)
    }
}
