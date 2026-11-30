package com.seureact.app.media.caption

import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineCaptionTranscriberTest {
    @Test
    fun `splits whisper chunks at quietest window`() {
        val sampleRate = 1_000
        val samples = FloatArray(24 * sampleRate) { 0.4f }
        for (index in 20_000 until 20_400) samples[index] = 0f

        val split = WhisperChunkPlanner.selectLength(samples, sampleRate, hasMore = true)

        assertEquals(20_100, split)
    }

    @Test
    fun `aligns every recognized word across audible regions`() {
        val sampleRate = 1_000
        val samples = FloatArray(4 * sampleRate)
        for (index in 500 until 1_500) samples[index] = 0.3f
        for (index in 2_500 until 3_500) samples[index] = 0.3f

        val words = WhisperCaptionAligner.align(
            text = "uma frase completa agora",
            samples = samples,
            sampleRate = sampleRate,
            chunkStartMs = 2_000L,
        )

        assertEquals(listOf("uma", "frase", "completa", "agora"), words.map { it.text })
        assertEquals(2_500L, words.first().startMs)
        assertEquals(4_500L, words[2].startMs)
    }

    @Test
    fun `preserves every sample while processing multiple chunks`() {
        val sampleRate = 1_000
        val totalSamples = 50 * sampleRate
        val pcm = ByteArray(totalSamples * 2)
        repeat(totalSamples) { index ->
            val sample = 4_000.toShort().toInt()
            pcm[index * 2] = sample.toByte()
            pcm[index * 2 + 1] = (sample ushr 8).toByte()
        }
        val file = kotlin.io.path.createTempFile(suffix = ".pcm").toFile()
        try {
            file.writeBytes(pcm)
            val chunks = mutableListOf<WhisperAudioChunk>()

            Pcm16WhisperChunkReader.forEach(file, sampleRate, chunks::add)

            assertEquals(totalSamples, chunks.sumOf { it.samples.size })
            var consumedSamples = 0
            chunks.forEach { chunk ->
                assertEquals(consumedSamples.toLong(), chunk.startMs)
                consumedSamples += chunk.samples.size
            }
        } finally {
            file.delete()
        }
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
