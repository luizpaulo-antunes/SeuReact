package com.seureact.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptionCueBuilderTest {
    @Test
    fun `groups words into short readable cues`() {
        val words = (0 until 8).map { index ->
            CaptionWord("palavra$index", index * 400L, index * 400L + 350L)
        }

        val cues = CaptionCueBuilder.build(words, 4_000L)

        assertEquals(2, cues.size)
        assertEquals(6, cues.first().words.size)
        assertEquals(2, cues.last().words.size)
        assertTrue(cues.all { it.endMs > it.startMs })
    }

    @Test
    fun `sentence punctuation closes cue early`() {
        val cues = CaptionCueBuilder.build(
            listOf(
                CaptionWord("Primeira.", 0L, 500L),
                CaptionWord("Segunda", 700L, 1_200L),
            ),
            2_000L,
        )

        assertEquals(2, cues.size)
        assertEquals("Primeira.", cues.first().text)
        assertEquals("Segunda", cues.last().text)
    }

    @Test
    fun `fallback distributes transcript over recording duration`() {
        val cues = CaptionCueBuilder.evenlyTimed("um dois três quatro", 4_000L)

        assertEquals(2, cues.size)
        assertEquals(0L, cues.first().startMs)
        assertEquals(4_000L, cues.last().endMs)
    }
}
