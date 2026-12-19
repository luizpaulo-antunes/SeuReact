package com.seureact.app.media.export

import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.OutputAspect
import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.SourceTransform
import com.seureact.app.domain.timeline.RenderSegment
import com.seureact.app.domain.timeline.SourceRenderMode
import kotlin.math.abs

object FlatVideoExportPolicy {
    fun canReuseOriginal(
        project: ReactionProject,
        segments: List<RenderSegment>,
        captions: List<CaptionCue>,
    ): Boolean {
        if (project.cameraVideoPath != null || project.microphoneAudioPath != project.localSourcePath) return false
        if (project.outputAspect != OutputAspect.ORIGINAL) return false
        if (project.artwork.isNotEmpty()) return false
        if (project.captionSettings.enabled && captions.isNotEmpty()) return false
        val segment = segments.singleOrNull() ?: return false
        val durationMs = project.metadata.durationMs
        return segment.sourceMode == SourceRenderMode.PLAYING &&
            segment.finalStartNanos == 0L &&
            closeTo(segment.finalEndNanos / NANOS_PER_MILLISECOND, durationMs) &&
            closeTo(segment.sourceStartMs, 0L) &&
            closeTo(segment.sourceEndMs, durationMs) &&
            !segment.sourceMuted &&
            closeTo(segment.sourceVolume, 1f) &&
            segment.sourceTransform == SourceTransform() &&
            segment.reactionLayout == ReactionLayout.SOURCE_PRIMARY &&
            segment.pointerMarker == null
    }

    private fun closeTo(actual: Long, expected: Long): Boolean = abs(actual - expected) <= TIMING_TOLERANCE_MS

    private fun closeTo(actual: Float, expected: Float): Boolean = abs(actual - expected) <= FLOAT_TOLERANCE

    private const val NANOS_PER_MILLISECOND = 1_000_000L
    private const val TIMING_TOLERANCE_MS = 50L
    private const val FLOAT_TOLERANCE = 0.001f
}
