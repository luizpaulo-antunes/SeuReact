package com.seureact.app.media.caption

import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineCaptionTranscriberTest {
    @Test
    fun `parses vosk words with timestamps`() {
        val result = VoskResultParser.parse(
            """
            {
              "result": [
                {"conf": 0.91, "start": 0.42, "end": 0.81, "word": "teste"},
                {"conf": 0.88, "start": 0.82, "end": 1.25, "word": "local"}
              ],
              "text": "teste local"
            }
            """.trimIndent(),
        )

        assertEquals("teste local", result.text)
        assertEquals(2, result.words.size)
        assertEquals(420L, result.words.first().startMs)
        assertEquals(1_250L, result.words.last().endMs)
    }

    @Test
    fun `downsamples using averaged source frames`() {
        val output = mutableListOf<Short>()
        val converter = PcmSampleRateConverter(48_000, 16_000, output::add)

        listOf(300, 600, 900, 1_200, 1_500, 1_800).forEach(converter::accept)
        converter.finish()

        assertEquals(listOf(600.toShort(), 1_500.toShort()), output)
    }
}
