package com.seureact.app.media.capture

import android.os.SystemClock
import com.seureact.app.domain.model.DualCameraPipTransform

/**
 * Limita chamadas caras a [androidx.camera.core.ConcurrentCamera.setCompositionSettings]
 * durante gestos contínuos, mantendo um último transform pendente para flush ao soltar o dedo.
 */
internal class DualCameraPipUpdateThrottler(
    private val minIntervalMs: Long = PIP_UPDATE_MIN_INTERVAL_MS,
    private val clock: () -> Long = { SystemClock.uptimeMillis() },
) {
    private var lastCommitMs = UNCOMMITTED
    private var pending: DualCameraPipTransform? = null

    fun peekPending(): DualCameraPipTransform? = pending

    fun onGestureEnded(): DualCameraPipTransform? {
        val transform = pending
        pending = null
        return transform
    }

    fun shouldApplyNow(urgent: Boolean, constrained: DualCameraPipTransform, committed: DualCameraPipTransform): Boolean {
        if (urgent || constrained == committed) return true
        if (lastCommitMs == UNCOMMITTED) return true
        val now = clock()
        return now - lastCommitMs >= minIntervalMs
    }

    fun defer(constrained: DualCameraPipTransform) {
        pending = constrained
    }

    fun markCommitted() {
        lastCommitMs = clock()
        pending = null
    }

    fun reset() {
        lastCommitMs = UNCOMMITTED
        pending = null
    }

    companion object {
        const val PIP_UPDATE_MIN_INTERVAL_MS = 33L
        private const val UNCOMMITTED = -1L
    }
}