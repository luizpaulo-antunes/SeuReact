package com.seureact.app.domain.timeline

import com.seureact.app.domain.model.CameraFacing
import com.seureact.app.domain.model.CameraShape
import com.seureact.app.domain.model.CameraTransform
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionWord
import com.seureact.app.domain.model.EditClip
import com.seureact.app.domain.model.SourceTransform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineEditorTest {
    @Test
    fun `split preserves total duration and creates two clips`() {
        val original = listOf(EditClip(id = "all", startNanos = 0, endNanos = ms(10_000)))

        val result = TimelineEditor.split(original, ms(4_000))

        assertEquals(2, result.size)
        assertEquals(ms(4_000), result[0].endNanos)
        assertEquals(ms(4_000), result[1].startNanos)
        assertEquals(ms(10_000), TimelineEditor.totalDurationNanos(result))
    }

    @Test
    fun `delete compacts retained segments`() {
        val source = listOf(segment(0, 10_000))
        val clips = listOf(
            EditClip(id = "first", startNanos = 0, endNanos = ms(4_000)),
            EditClip(id = "last", startNanos = ms(7_000), endNanos = ms(10_000)),
        )

        val result = TimelineEditor.apply(source, clips)

        assertEquals(2, result.size)
        assertEquals(0, result[0].finalStartNanos)
        assertEquals(ms(4_000), result[0].finalEndNanos)
        assertEquals(ms(4_000), result[1].finalStartNanos)
        assertEquals(ms(7_000), result[1].finalEndNanos)
        assertEquals(7_000, result[1].sourceStartMs)
        assertEquals(ms(7_000), result[1].cameraStartNanos)
    }

    @Test
    fun `caption and words follow edited timeline`() {
        val cue = CaptionCue(
            id = "cue",
            startMs = 7_000,
            endMs = 9_000,
            text = "fala final",
            words = listOf(
                CaptionWord("fala", 7_000, 7_800),
                CaptionWord("final", 8_000, 9_000),
            ),
        )
        val clips = listOf(
            EditClip(id = "first", startNanos = 0, endNanos = ms(4_000)),
            EditClip(id = "last", startNanos = ms(7_000), endNanos = ms(10_000)),
        )

        val result = TimelineEditor.applyCaptions(listOf(cue), clips).single()

        assertEquals(4_000, result.startMs)
        assertEquals(6_000, result.endMs)
        assertEquals(listOf(4_000L, 5_000L), result.words.map(CaptionWord::startMs))
        assertEquals("fala final", result.text)
    }

    @Test
    fun `split ignores positions too close to edge`() {
        val original = listOf(EditClip(id = "all", startNanos = 0, endNanos = ms(2_000)))

        assertTrue(TimelineEditor.split(original, ms(100)) === original)
    }

    @Test
    fun `playlist position follows compacted edited timeline`() {
        val clips = listOf(
            EditClip(id = "first", startNanos = 0, endNanos = ms(4_000)),
            EditClip(id = "last", startNanos = ms(7_000), endNanos = ms(10_000)),
        )

        val result = TimelineEditor.editedPositionNanos(clips, clipIndex = 1, positionInClipNanos = ms(1_000))

        assertEquals(ms(5_000), result)
    }

    @Test
    fun `playlist position rejects an unavailable clip`() {
        val clips = listOf(EditClip(id = "all", startNanos = 0, endNanos = ms(2_000)))

        assertEquals(null, TimelineEditor.editedPositionNanos(clips, clipIndex = 2, positionInClipNanos = 0L))
    }

    private fun segment(startMs: Long, endMs: Long) = RenderSegment(
        finalStartNanos = ms(startMs),
        finalEndNanos = ms(endMs),
        sourceStartMs = startMs,
        sourceEndMs = endMs,
        sourceMode = SourceRenderMode.PLAYING,
        cameraStartNanos = ms(startMs),
        cameraEndNanos = ms(endMs),
        cameraTransform = CameraTransform(),
        cameraShape = CameraShape.CIRCLE,
        cameraFacing = CameraFacing.FRONT,
        sourceMuted = false,
        sourceVolume = 1f,
        microphoneVolume = 1f,
        sourceTransform = SourceTransform(),
        pointerMarker = null,
        pointerMarkerStartedNanos = null,
    )

    private fun ms(value: Long) = value * 1_000_000L
}
