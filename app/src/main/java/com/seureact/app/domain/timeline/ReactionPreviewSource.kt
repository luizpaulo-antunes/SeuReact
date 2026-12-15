package com.seureact.app.domain.timeline

import kotlin.math.abs

/** Maps the camera playlist clock to the imported video across recorded pauses, seeks and edits. */
internal class ReactionPreviewSource {
    private var previousMode: SourceRenderMode? = null
    private var previousOffsetMs = 0L

    fun seekTargetMs(
        segment: RenderSegment,
        originalNanos: Long,
        editedPositionMs: Long,
        forceSeek: Boolean,
    ): Long? {
        val playing = segment.sourceMode == SourceRenderMode.PLAYING
        val targetMs = if (playing) {
            segment.sourceStartMs + (originalNanos - segment.finalStartNanos) / 1_000_000L
        } else {
            segment.sourceStartMs
        }
        // While playing, the difference between the two clocks is constant until a cut or seek.
        // While frozen, only a change to the recorded frame needs another seek.
        val offsetMs = if (playing) targetMs - editedPositionMs else targetMs
        val toleranceMs = if (playing) 32L else 0L
        if (!forceSeek && previousMode == segment.sourceMode && abs(offsetMs - previousOffsetMs) <= toleranceMs) {
            return null
        }
        previousMode = segment.sourceMode
        previousOffsetMs = offsetMs
        return targetMs
    }
}
