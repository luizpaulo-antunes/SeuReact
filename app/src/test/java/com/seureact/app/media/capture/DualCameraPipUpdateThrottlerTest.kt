package com.seureact.app.media.capture

import com.seureact.app.domain.model.DualCameraPipTransform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DualCameraPipUpdateThrottlerTest {
    private val committed = DualCameraPipTransform()
    private var nowMs = 0L

    private fun throttler() = DualCameraPipUpdateThrottler(minIntervalMs = 33L) { nowMs }

    @Test
    fun `defers frequent updates and flushes pending transform`() {
        val throttler = throttler()
        val first = committed.copy(centerX = 0.7f)

        assertTrue(throttler.shouldApplyNow(urgent = false, first, committed))
        throttler.markCommitted()
        nowMs = 10L

        val second = first.copy(centerX = 0.72f)
        assertFalse(throttler.shouldApplyNow(urgent = false, second, first))
        throttler.defer(second)

        assertEquals(second, throttler.onGestureEnded())
    }

    @Test
    fun `urgent updates bypass the throttle`() {
        val throttler = throttler()
        throttler.markCommitted()
        nowMs = 5L
        val proposed = committed.copy(width = 0.4f)

        assertTrue(throttler.shouldApplyNow(urgent = true, proposed, committed))
    }

    @Test
    fun `reset clears pending state`() {
        val throttler = throttler()
        throttler.defer(committed.copy(centerY = 0.3f))
        throttler.reset()
        assertNull(throttler.onGestureEnded())
    }
}