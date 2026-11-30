package com.seureact.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TeleprompterScrollEngineTest {
    @Test
    fun `scroll distance follows elapsed monotonic time`() {
        val engine = TeleprompterScrollEngine(speedDpPerSecond = 24.0)

        engine.start(nowNanos = 0L)
        val position = engine.tick(seconds(1), maxPositionDp = 100.0, contentMeasured = true)

        assertEquals(24.0, position, 0.0001)
        assertEquals(TeleprompterPhase.RUNNING, engine.phase)
    }

    @Test
    fun `scroll distance is independent from frame cadence`() {
        val singleFrame = TeleprompterScrollEngine(20.0).apply { start(0L) }
        val manyFrames = TeleprompterScrollEngine(20.0).apply { start(0L) }

        singleFrame.tick(seconds(1), 100.0, contentMeasured = true)
        repeat(10) { frame ->
            manyFrames.tick((frame + 1L) * 100_000_000L, 100.0, contentMeasured = true)
        }

        assertEquals(singleFrame.positionDp, manyFrames.positionDp, 0.0001)
    }

    @Test
    fun `pause and resume exclude paused time`() {
        val engine = TeleprompterScrollEngine(16.0)
        engine.start(0L)
        engine.tick(seconds(1), 200.0, contentMeasured = true)

        engine.pause()
        engine.start(seconds(11))
        engine.tick(seconds(12), 200.0, contentMeasured = true)

        assertEquals(32.0, engine.positionDp, 0.0001)
    }

    @Test
    fun `reset returns to top and pauses`() {
        val engine = TeleprompterScrollEngine(20.0)
        engine.start(0L)
        engine.tick(seconds(2), 200.0, contentMeasured = true)

        engine.reset()

        assertEquals(0.0, engine.positionDp, 0.0)
        assertEquals(TeleprompterPhase.PAUSED, engine.phase)
    }

    @Test
    fun `unmeasured content does not finish or accumulate hidden time`() {
        val engine = TeleprompterScrollEngine(20.0)
        engine.start(0L)

        engine.tick(seconds(5), maxPositionDp = 0.0, contentMeasured = false)
        engine.tick(seconds(6), maxPositionDp = 100.0, contentMeasured = true)

        assertEquals(20.0, engine.positionDp, 0.0001)
        assertEquals(TeleprompterPhase.RUNNING, engine.phase)
    }

    @Test
    fun `end clamps position and marks playback finished`() {
        val engine = TeleprompterScrollEngine(30.0)
        engine.start(0L)

        engine.tick(seconds(2), maxPositionDp = 45.0, contentMeasured = true)
        engine.tick(seconds(3), maxPositionDp = 45.0, contentMeasured = true)

        assertEquals(45.0, engine.positionDp, 0.0)
        assertEquals(TeleprompterPhase.FINISHED, engine.phase)
    }

    @Test
    fun `changing speed reanchors without applying it retroactively`() {
        val engine = TeleprompterScrollEngine(10.0)
        engine.start(0L)
        engine.tick(seconds(1), 200.0, contentMeasured = true)

        engine.setSpeed(30.0, nowNanos = seconds(5))
        engine.tick(seconds(6), 200.0, contentMeasured = true)

        assertEquals(40.0, engine.positionDp, 0.0001)
    }

    @Test
    fun `seek clamps negative position and reanchors running playback`() {
        val engine = TeleprompterScrollEngine(10.0)
        engine.start(0L)
        engine.seek(35.0, nowNanos = seconds(4))
        engine.tick(seconds(5), 200.0, contentMeasured = true)
        assertEquals(45.0, engine.positionDp, 0.0001)

        engine.pause()
        engine.seek(-8.0)
        assertEquals(0.0, engine.positionDp, 0.0)
    }

    @Test
    fun `invalid speeds are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { TeleprompterScrollEngine(0.0) }
        assertThrows(IllegalArgumentException::class.java) { TeleprompterScrollEngine(Double.NaN) }
    }

    private fun seconds(value: Long) = value * 1_000_000_000L
}
