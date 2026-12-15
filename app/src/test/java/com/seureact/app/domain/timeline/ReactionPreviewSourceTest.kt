package com.seureact.app.domain.timeline

import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.TimelineEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReactionPreviewSourceTest {
    private val preview = ReactionPreviewSource()

    @Test
    fun `waiting for the decoder and swapping layout do not restart playback`() {
        val segments = compile(TimelineEvent.ReactionLayoutChanged(ms(1_000), 1_000, ReactionLayout.CAMERA_PRIMARY))
        assertEquals(0L, target(segments.first(), 0))
        repeat(10) { assertNull(target(segments.first(), 0)) }
        assertNull(target(segments.first(), 800))
        assertNull(target(segments.last(), 1_100))
    }

    @Test
    fun `pause freezes the source once across layout swaps and resumes at the recorded frame`() {
        val segments = compile(
            TimelineEvent.SourcePause(ms(1_000), 1_000),
            TimelineEvent.ReactionLayoutChanged(ms(2_000), 1_000, ReactionLayout.CAMERA_PRIMARY),
            TimelineEvent.SourcePlay(ms(3_000), 1_000),
        )
        assertEquals(0L, target(segments[0], 0))
        assertEquals(1_000L, target(segments[1], 1_090))
        assertNull(target(segments[1], 1_900))
        assertNull(target(segments[2], 2_500))
        assertEquals(1_080L, target(segments[3], 3_080))
        assertNull(target(segments[3], 3_600))
    }

    @Test
    fun `cuts recorded seeks and scrubbing realign the source even inside a single segment`() {
        val segments = compile(TimelineEvent.SourceSeek(ms(3_000), 200))
        assertEquals(0L, target(segments[0], 0))
        // The editor removed the second second of the recording.
        assertEquals(2_050L, target(segments[0], originalMs = 2_050, editedMs = 1_050))
        assertNull(target(segments[0], originalMs = 2_400, editedMs = 1_400))
        assertEquals(260L, target(segments[1], originalMs = 3_060, editedMs = 2_060))
        assertEquals(340L, target(segments[1], originalMs = 3_140, editedMs = 2_140, force = true))
    }

    private fun compile(vararg events: TimelineEvent) = TimelineCompiler().compile(
        listOf(TimelineEvent.SessionStarted(), *events, TimelineEvent.SessionFinished(ms(5_000), 5_000)),
    )

    private fun target(segment: RenderSegment, originalMs: Long, editedMs: Long = originalMs, force: Boolean = false) =
        preview.seekTargetMs(segment, ms(originalMs), editedMs, force)

    private fun ms(value: Long) = value * 1_000_000L
}
