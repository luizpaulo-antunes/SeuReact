package com.seureact.app.domain.timeline

import com.seureact.app.domain.model.CameraShape
import com.seureact.app.domain.model.CameraFacing
import com.seureact.app.domain.model.CameraTransform
import com.seureact.app.domain.model.PointerMarker
import com.seureact.app.domain.model.PointerStyle
import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.SourceTransform
import com.seureact.app.domain.model.TimelineEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineCompilerTest {
    private val compiler = TimelineCompiler()

    @Test
    fun `playing event becomes source interval`() {
        val segments = compiler.compile(listOf(start(), finish(3_000, 3_000)))
        assertEquals(1, segments.size)
        assertEquals(0, segments.single().sourceStartMs)
        assertEquals(3_000, segments.single().sourceEndMs)
        assertEquals(SourceRenderMode.PLAYING, segments.single().sourceMode)
    }

    @Test
    fun `pause freezes source while final timeline advances`() {
        val segments = compiler.compile(listOf(
            start(),
            TimelineEvent.SourcePause(ms(2_000), 2_000),
            TimelineEvent.SourcePlay(ms(7_000), 2_000),
            finish(9_000, 4_000),
        ))
        assertEquals(listOf(SourceRenderMode.PLAYING, SourceRenderMode.FROZEN, SourceRenderMode.PLAYING), segments.map { it.sourceMode })
        assertEquals(5_000, segments[1].durationNanos / 1_000_000)
        assertEquals(2_000, segments[1].sourceStartMs)
        assertEquals(2_000, segments[1].sourceEndMs)
        assertEquals(9_000, segments.sumOf { it.durationNanos } / 1_000_000)
    }

    @Test
    fun `forward seek starts next segment at target`() {
        val segments = compiler.compile(listOf(start(), TimelineEvent.SourceSeek(ms(2_000), 10_000), finish(4_000, 12_000)))
        assertEquals(2_000, segments[0].sourceEndMs)
        assertEquals(10_000, segments[1].sourceStartMs)
        assertEquals(12_000, segments[1].sourceEndMs)
    }

    @Test
    fun `backward seek preserves repeated content`() {
        val segments = compiler.compile(listOf(start(), TimelineEvent.SourceSeek(ms(5_000), 2_000), finish(8_000, 5_000)))
        assertEquals(5_000, segments[0].sourceEndMs)
        assertEquals(2_000, segments[1].sourceStartMs)
        assertEquals(5_000, segments[1].sourceEndMs)
        assertEquals(8_000, segments.sumOf { it.durationNanos } / 1_000_000)
    }

    @Test
    fun `mute and volume changes apply only after event`() {
        val segments = compiler.compile(listOf(
            start(),
            TimelineEvent.SourceVolumeChanged(ms(1_000), 1_000, 0.4f),
            TimelineEvent.SourceMuted(ms(2_000), 2_000, true),
            finish(3_000, 3_000),
        ))
        assertEquals(1f, segments[0].sourceVolume)
        assertEquals(0.4f, segments[1].sourceVolume)
        assertFalse(segments[1].sourceMuted)
        assertTrue(segments[2].sourceMuted)
    }

    @Test
    fun `camera transform and shape are retained by segment`() {
        val transform = CameraTransform(0.2f, 0.7f, 0.4f, 0.3f, false)
        val segments = compiler.compile(listOf(
            start(),
            TimelineEvent.CameraTransformChanged(ms(1_000), 1_000, transform),
            TimelineEvent.CameraShapeChanged(ms(2_000), 2_000, CameraShape.ROUNDED_RECTANGLE),
            finish(3_000, 3_000),
        ))
        assertEquals(transform, segments[1].cameraTransform)
        assertEquals(CameraShape.ROUNDED_RECTANGLE, segments[2].cameraShape)
    }

    @Test
    fun `camera switch updates facing and mirror without interrupting timeline`() {
        val segments = compiler.compile(listOf(
            start(),
            TimelineEvent.CameraSwitched(ms(1_000), 1_000, CameraFacing.BACK),
            TimelineEvent.CameraSwitched(ms(2_000), 2_000, CameraFacing.FRONT),
            finish(3_000, 3_000),
        ))

        assertEquals(CameraFacing.FRONT, segments[0].cameraFacing)
        assertTrue(segments[0].cameraTransform.mirrored)
        assertEquals(CameraFacing.BACK, segments[1].cameraFacing)
        assertFalse(segments[1].cameraTransform.mirrored)
        assertEquals(CameraFacing.FRONT, segments[2].cameraFacing)
        assertTrue(segments[2].cameraTransform.mirrored)
        assertEquals(3_000, segments.sumOf { it.durationNanos } / 1_000_000)
    }

    @Test
    fun `source zoom remains active until changed`() {
        val transform = SourceTransform(scale = 2.5f, focusX = 0.25f, focusY = 0.7f)
        val segments = compiler.compile(listOf(
            start(),
            TimelineEvent.SourceTransformChanged(ms(1_000), 1_000, transform),
            finish(3_000, 3_000),
        ))

        assertEquals(SourceTransform(), segments[0].sourceTransform)
        assertEquals(transform, segments[1].sourceTransform)
    }

    @Test
    fun `reaction layout swaps without changing source playback position`() {
        val segments = compiler.compile(listOf(
            start(),
            TimelineEvent.ReactionLayoutChanged(ms(1_000), 1_000, ReactionLayout.CAMERA_PRIMARY),
            TimelineEvent.ReactionLayoutChanged(ms(2_000), 2_000, ReactionLayout.SOURCE_PRIMARY),
            finish(3_000, 3_000),
        ))

        assertEquals(
            listOf(
                ReactionLayout.SOURCE_PRIMARY,
                ReactionLayout.CAMERA_PRIMARY,
                ReactionLayout.SOURCE_PRIMARY,
            ),
            segments.map { it.reactionLayout },
        )
        assertEquals(listOf(0L, 1_000L, 2_000L), segments.map { it.sourceStartMs })
        assertEquals(listOf(1_000L, 2_000L, 3_000L), segments.map { it.sourceEndMs })
    }

    @Test
    fun `stacked layout from preparation survives a pause and changes at the recorded boundary`() {
        val segments = compiler.compile(listOf(
            start().copy(reactionLayout = ReactionLayout.CAMERA_TOP_THIRD),
            TimelineEvent.SourcePause(ms(1_000), 1_000),
            TimelineEvent.ReactionLayoutChanged(ms(2_000), 1_000, ReactionLayout.CAMERA_TOP_HALF),
            finish(3_000, 1_000),
        ))
        assertEquals(
            listOf(ReactionLayout.CAMERA_TOP_THIRD, ReactionLayout.CAMERA_TOP_THIRD, ReactionLayout.CAMERA_TOP_HALF),
            segments.map { it.reactionLayout },
        )
        assertEquals(SourceRenderMode.FROZEN, segments.last().sourceMode)
        assertEquals(1_000L, segments.last().sourceStartMs)
    }

    @Test
    fun `reaction layout swap keeps paused source frame`() {
        val segments = compiler.compile(listOf(
            start(),
            TimelineEvent.SourcePause(ms(1_000), 1_000),
            TimelineEvent.ReactionLayoutChanged(ms(2_000), 1_000, ReactionLayout.CAMERA_PRIMARY),
            TimelineEvent.ReactionLayoutChanged(ms(3_000), 1_000, ReactionLayout.SOURCE_PRIMARY),
            TimelineEvent.SourcePlay(ms(4_000), 1_000),
            finish(5_000, 2_000),
        ))

        val paused = segments.subList(1, 4)
        assertEquals(
            listOf(ReactionLayout.SOURCE_PRIMARY, ReactionLayout.CAMERA_PRIMARY, ReactionLayout.SOURCE_PRIMARY),
            paused.map { it.reactionLayout },
        )
        assertTrue(paused.all { it.sourceMode == SourceRenderMode.FROZEN })
        assertTrue(paused.all { it.sourceStartMs == 1_000L && it.sourceEndMs == 1_000L })
        assertTrue(segments.all { it.cameraFacing == CameraFacing.FRONT })
        assertEquals(ms(5_000), segments.sumOf { it.cameraEndNanos - it.cameraStartNanos })
        assertEquals(SourceRenderMode.PLAYING, segments.last().sourceMode)
        assertEquals(1_000, segments.last().sourceStartMs)
        assertEquals(2_000, segments.last().sourceEndMs)
    }

    @Test
    fun `pointer appears and clears on final timeline`() {
        val marker = PointerMarker(0.3f, 0.6f, PointerStyle.ARROW)
        val segments = compiler.compile(listOf(
            start(),
            TimelineEvent.PointerPlaced(ms(1_000), 1_000, marker),
            TimelineEvent.PointerCleared(ms(1_900), 1_900),
            finish(3_000, 3_000),
        ))

        assertEquals(null, segments[0].pointerMarker)
        assertEquals(marker, segments[1].pointerMarker)
        assertEquals(900, segments[1].durationNanos / 1_000_000)
        assertEquals(null, segments[2].pointerMarker)
    }

    @Test
    fun `pointer animation start survives timeline segment splits`() {
        val marker = PointerMarker(0.4f, 0.5f, PointerStyle.FINGER)
        val segments = compiler.compile(listOf(
            start(),
            TimelineEvent.PointerPlaced(ms(1_000), 1_000, marker),
            TimelineEvent.SourcePause(ms(1_300), 1_300),
            TimelineEvent.PointerCleared(ms(1_900), 1_300),
            finish(2_500, 1_900),
        ))

        assertEquals(ms(1_000), segments[1].pointerMarkerStartedNanos)
        assertEquals(ms(1_000), segments[2].pointerMarkerStartedNanos)
        assertEquals(null, segments[3].pointerMarkerStartedNanos)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `session without finish is rejected`() {
        compiler.compile(listOf(start(), TimelineEvent.SourcePause(ms(1_000), 1_000)))
    }

    private fun start() = TimelineEvent.SessionStarted()
    private fun finish(finalMs: Long, sourceMs: Long) = TimelineEvent.SessionFinished(ms(finalMs), sourceMs)
    private fun ms(value: Long) = value * 1_000_000L
}
