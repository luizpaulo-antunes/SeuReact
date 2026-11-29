package com.seureact.app.domain.timeline

import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionWord
import com.seureact.app.domain.model.EditClip
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

data class LocatedEditPosition(
    val clipIndex: Int,
    val clip: EditClip,
    val originalPositionNanos: Long,
)

object TimelineEditor {
    fun initialClip(segments: List<RenderSegment>): EditClip? = segments.lastOrNull()?.let {
        EditClip(startNanos = 0L, endNanos = it.finalEndNanos)
    }

    fun totalDurationNanos(clips: List<EditClip>): Long = clips.sumOf(EditClip::durationNanos)

    fun editedPositionNanos(
        clips: List<EditClip>,
        clipIndex: Int,
        positionInClipNanos: Long,
    ): Long? {
        val clip = clips.getOrNull(clipIndex) ?: return null
        var precedingDuration = 0L
        repeat(clipIndex) { index -> precedingDuration += clips[index].durationNanos }
        return precedingDuration + positionInClipNanos.coerceIn(0L, clip.durationNanos)
    }

    fun locate(clips: List<EditClip>, editedPositionNanos: Long): LocatedEditPosition? {
        if (clips.isEmpty()) return null
        val total = totalDurationNanos(clips)
        val target = editedPositionNanos.coerceIn(0L, total.coerceAtLeast(1L) - 1L)
        var cursor = 0L
        clips.forEachIndexed { index, clip ->
            val next = cursor + clip.durationNanos
            if (target < next || index == clips.lastIndex) {
                return LocatedEditPosition(index, clip, clip.startNanos + (target - cursor).coerceAtLeast(0L))
            }
            cursor = next
        }
        return null
    }

    fun split(clips: List<EditClip>, editedPositionNanos: Long): List<EditClip> {
        val located = locate(clips, editedPositionNanos) ?: return clips
        val splitAt = located.originalPositionNanos
        if (splitAt - located.clip.startNanos < MIN_CLIP_DURATION_NANOS ||
            located.clip.endNanos - splitAt < MIN_CLIP_DURATION_NANOS
        ) return clips
        val left = located.clip.copy(id = UUID.randomUUID().toString(), endNanos = splitAt)
        val right = located.clip.copy(id = UUID.randomUUID().toString(), startNanos = splitAt)
        return clips.toMutableList().apply {
            removeAt(located.clipIndex)
            add(located.clipIndex, right)
            add(located.clipIndex, left)
        }
    }

    fun delete(clips: List<EditClip>, clipId: String): List<EditClip> =
        if (clips.size <= 1) clips else clips.filterNot { it.id == clipId }

    fun apply(segments: List<RenderSegment>, clips: List<EditClip>): List<RenderSegment> {
        if (clips.isEmpty()) return segments
        val result = mutableListOf<RenderSegment>()
        var outputCursor = 0L
        clips.forEach { clip ->
            segments.forEach { segment ->
                val overlapStart = max(clip.startNanos, segment.finalStartNanos)
                val overlapEnd = min(clip.endNanos, segment.finalEndNanos)
                if (overlapEnd <= overlapStart) return@forEach
                val startOffsetNanos = overlapStart - segment.finalStartNanos
                val durationNanos = overlapEnd - overlapStart
                val sourceStart = if (segment.sourceMode == SourceRenderMode.PLAYING) {
                    segment.sourceStartMs + startOffsetNanos / NANOS_PER_MILLISECOND
                } else {
                    segment.sourceStartMs
                }
                val sourceEnd = if (segment.sourceMode == SourceRenderMode.PLAYING) {
                    sourceStart + durationNanos / NANOS_PER_MILLISECOND
                } else {
                    sourceStart
                }
                val adjustedMarkerStart = segment.pointerMarkerStartedNanos?.let { originalStart ->
                    outputCursor - (overlapStart - originalStart)
                }
                result += segment.copy(
                    finalStartNanos = outputCursor,
                    finalEndNanos = outputCursor + durationNanos,
                    sourceStartMs = sourceStart,
                    sourceEndMs = sourceEnd,
                    cameraStartNanos = segment.cameraStartNanos + startOffsetNanos,
                    cameraEndNanos = segment.cameraStartNanos + startOffsetNanos + durationNanos,
                    pointerMarkerStartedNanos = adjustedMarkerStart,
                )
                outputCursor += durationNanos
            }
        }
        return result
    }

    fun applyCaptions(cues: List<CaptionCue>, clips: List<EditClip>): List<CaptionCue> {
        if (clips.isEmpty()) return cues
        val result = mutableListOf<CaptionCue>()
        var outputCursorMs = 0L
        clips.forEach { clip ->
            val clipStartMs = clip.startNanos / NANOS_PER_MILLISECOND
            val clipEndMs = clip.endNanos / NANOS_PER_MILLISECOND
            cues.forEach { cue ->
                val overlapStart = max(cue.startMs, clipStartMs)
                val overlapEnd = min(cue.endMs, clipEndMs)
                if (overlapEnd <= overlapStart) return@forEach
                val shiftedWords = cue.words.mapNotNull { word ->
                    val wordStart = max(word.startMs, clipStartMs)
                    val wordEnd = min(word.endMs, clipEndMs)
                    if (wordEnd <= wordStart) null else CaptionWord(
                        text = word.text,
                        startMs = outputCursorMs + wordStart - clipStartMs,
                        endMs = outputCursorMs + wordEnd - clipStartMs,
                    )
                }
                val text = shiftedWords.joinToString(" ") { it.text }.ifBlank { cue.text }
                result += cue.copy(
                    id = "${cue.id}_${clip.id}",
                    startMs = outputCursorMs + overlapStart - clipStartMs,
                    endMs = outputCursorMs + overlapEnd - clipStartMs,
                    text = text,
                    words = shiftedWords,
                )
            }
            outputCursorMs += clip.durationNanos / NANOS_PER_MILLISECOND
        }
        return result.sortedBy(CaptionCue::startMs)
    }

    private const val NANOS_PER_MILLISECOND = 1_000_000L
    private const val MIN_CLIP_DURATION_NANOS = 250_000_000L
}
