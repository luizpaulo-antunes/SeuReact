package com.seureact.app.ui

import kotlin.math.min

/**
 * Pure monotonic-time scroll engine. It deliberately has no Compose or Android dependency so the
 * visual overlay can render at the display frame rate without tying timing to recomposition.
 */
internal class TeleprompterScrollEngine(speedDpPerSecond: Double) {
    var positionDp: Double = 0.0
        private set

    var phase: TeleprompterPhase = TeleprompterPhase.PAUSED
        private set

    private var speedDpPerSecond = validSpeed(speedDpPerSecond)
    private var lastFrameNanos: Long? = null

    fun start(nowNanos: Long, reset: Boolean = false) {
        if (reset) positionDp = 0.0
        phase = TeleprompterPhase.RUNNING
        lastFrameNanos = nowNanos
    }

    fun pause() {
        phase = TeleprompterPhase.PAUSED
        lastFrameNanos = null
    }

    fun reset() {
        positionDp = 0.0
        phase = TeleprompterPhase.PAUSED
        lastFrameNanos = null
    }

    fun setSpeed(speedDpPerSecond: Double, nowNanos: Long) {
        this.speedDpPerSecond = validSpeed(speedDpPerSecond)
        if (phase == TeleprompterPhase.RUNNING) lastFrameNanos = nowNanos
    }

    fun seek(positionDp: Double, nowNanos: Long? = null) {
        this.positionDp = positionDp.coerceAtLeast(0.0)
        if (phase == TeleprompterPhase.FINISHED) phase = TeleprompterPhase.PAUSED
        lastFrameNanos = if (phase == TeleprompterPhase.RUNNING) nowNanos else null
    }

    fun seek(positionDp: Float, nowNanos: Long? = null) = seek(positionDp.toDouble(), nowNanos)

    fun tick(nowNanos: Long, maxPositionDp: Double, contentMeasured: Boolean): Double {
        if (phase != TeleprompterPhase.RUNNING) return positionDp

        if (!contentMeasured) {
            lastFrameNanos = nowNanos
            return positionDp
        }

        val maximum = maxPositionDp.coerceAtLeast(0.0)
        positionDp = min(positionDp, maximum)
        if (positionDp >= maximum) {
            finish()
            return positionDp
        }

        val previousFrameNanos = lastFrameNanos
        if (previousFrameNanos == null) {
            lastFrameNanos = nowNanos
            return positionDp
        }
        if (nowNanos <= previousFrameNanos) return positionDp

        val elapsedSeconds = (nowNanos - previousFrameNanos).toDouble() / NANOS_PER_SECOND
        positionDp = min(maximum, positionDp + speedDpPerSecond * elapsedSeconds)
        lastFrameNanos = nowNanos
        if (positionDp >= maximum) finish()
        return positionDp
    }

    fun tick(nowNanos: Long, maxPositionDp: Float, contentMeasured: Boolean): Double =
        tick(nowNanos, maxPositionDp.toDouble(), contentMeasured)

    private fun finish() {
        phase = TeleprompterPhase.FINISHED
        lastFrameNanos = null
    }

    private fun validSpeed(value: Double): Double {
        require(value.isFinite() && value > 0.0) { "A velocidade do teleprompter deve ser positiva e finita." }
        return value
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000.0
    }
}
