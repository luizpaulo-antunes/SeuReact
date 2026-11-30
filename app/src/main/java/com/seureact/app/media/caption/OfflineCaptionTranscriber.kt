package com.seureact.app.media.caption

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionCueBuilder
import com.seureact.app.domain.model.CaptionWord
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OfflineCaptionTranscriber(private val context: Context) {
    suspend fun transcribe(input: File): List<CaptionCue> = withContext(Dispatchers.IO) {
        val decoded = decodeToPcm(input)
        val normalized = File.createTempFile("caption_audio_", ".pcm", context.cacheDir)
        try {
            Pcm16MonoNormalizer.normalize(
                input = decoded.file,
                output = normalized,
                sampleRate = decoded.sampleRate,
                channelCount = decoded.channelCount,
                encoding = decoded.encoding,
            )
            val durationMs = normalized.length() * 1_000L / (TARGET_SAMPLE_RATE * PCM_16_BYTES)
            if (durationMs <= 0L) error("A gravação não contém áudio para gerar legendas.")
            recognize(normalized, durationMs)
        } catch (error: OutOfMemoryError) {
            throw IllegalStateException(
                "Não há memória livre suficiente para gerar as legendas. Feche outros aplicativos e tente novamente.",
                error,
            )
        } finally {
            decoded.file.delete()
            normalized.delete()
        }
    }

    private fun recognize(audio: File, durationMs: Long): List<CaptionCue> {
        val words = mutableListOf<CaptionWord>()
        val recognizer = try {
            OfflineRecognizer(context.assets, recognizerConfig())
        } catch (error: Exception) {
            throw IllegalStateException("Não foi possível abrir o modelo Whisper local em português.", error)
        }
        try {
            Pcm16WhisperChunkReader.forEach(audio, TARGET_SAMPLE_RATE) { chunk ->
                if (!WhisperCaptionAligner.hasAudibleSignal(chunk.samples)) return@forEach
                val stream = recognizer.createStream()
                try {
                    stream.acceptWaveform(chunk.samples, TARGET_SAMPLE_RATE)
                    recognizer.decode(stream)
                    val transcript = recognizer.getResult(stream).text
                    words += WhisperCaptionAligner.align(
                        text = transcript,
                        samples = chunk.samples,
                        sampleRate = TARGET_SAMPLE_RATE,
                        chunkStartMs = chunk.startMs,
                    )
                } finally {
                    stream.release()
                }
            }
        } catch (error: Exception) {
            throw IllegalStateException("O Whisper local não conseguiu processar o áudio.", error)
        } finally {
            recognizer.release()
        }
        return CaptionCueBuilder.build(words, durationMs)
    }

    private fun recognizerConfig(): OfflineRecognizerConfig = OfflineRecognizerConfig(
        featConfig = FeatureConfig(
            sampleRate = TARGET_SAMPLE_RATE,
            featureDim = WHISPER_FEATURE_DIM,
        ),
        modelConfig = OfflineModelConfig(
            whisper = OfflineWhisperModelConfig(
                encoder = "$MODEL_ASSET_PATH/base-encoder.int8.onnx",
                decoder = "$MODEL_ASSET_PATH/base-decoder.int8.onnx",
                language = "pt",
                task = "transcribe",
                tailPaddings = WHISPER_TAIL_PADDINGS,
            ),
            tokens = "$MODEL_ASSET_PATH/base-tokens.txt",
            numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, MAX_WHISPER_THREADS),
            provider = "cpu",
            modelType = "whisper",
        ),
    )

    private fun decodeToPcm(input: File): DecodedPcm {
        val extractor = MediaExtractor()
        extractor.setDataSource(input.absolutePath)
        val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        } ?: run {
            extractor.release()
            error("A gravação não contém áudio para gerar legendas.")
        }
        extractor.selectTrack(trackIndex)
        val inputFormat = extractor.getTrackFormat(trackIndex)
        val mime = checkNotNull(inputFormat.getString(MediaFormat.KEY_MIME))
        val codec = MediaCodec.createDecoderByType(mime)
        val outputFile = File.createTempFile("caption_decoded_", ".pcm", context.cacheDir)
        var sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channelCount = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var encoding = AudioFormat.ENCODING_PCM_16BIT
        try {
            codec.configure(inputFormat, null, null, 0)
            codec.start()
            FileOutputStream(outputFile).use { output ->
                val info = MediaCodec.BufferInfo()
                var inputEnded = false
                var outputEnded = false
                while (!outputEnded) {
                    if (!inputEnded) {
                        val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                        if (inputIndex >= 0) {
                            val inputBuffer = checkNotNull(codec.getInputBuffer(inputIndex))
                            val size = extractor.readSampleData(inputBuffer, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    0,
                                    0,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                inputEnded = true
                            } else {
                                codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                    when (val outputIndex = codec.dequeueOutputBuffer(info, CODEC_TIMEOUT_US)) {
                        MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val format = codec.outputFormat
                            sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                                encoding = format.getInteger(MediaFormat.KEY_PCM_ENCODING)
                            }
                        }
                        MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                        else -> if (outputIndex >= 0) {
                            if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                                val outputBuffer = checkNotNull(codec.getOutputBuffer(outputIndex))
                                outputBuffer.position(info.offset)
                                outputBuffer.limit(info.offset + info.size)
                                val bytes = ByteArray(info.size)
                                outputBuffer.get(bytes)
                                output.write(bytes)
                            }
                            outputEnded = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                            codec.releaseOutputBuffer(outputIndex, false)
                        }
                    }
                }
            }
        } catch (error: Throwable) {
            outputFile.delete()
            throw error
        } finally {
            runCatching { codec.stop() }
            codec.release()
            extractor.release()
        }
        return DecodedPcm(outputFile, sampleRate, channelCount, encoding)
    }

    private data class DecodedPcm(
        val file: File,
        val sampleRate: Int,
        val channelCount: Int,
        val encoding: Int,
    )

    private companion object {
        const val MODEL_ASSET_PATH = "sherpa-onnx-whisper-base"
        const val TARGET_SAMPLE_RATE = 16_000
        const val PCM_16_BYTES = 2L
        const val WHISPER_FEATURE_DIM = 80
        const val WHISPER_TAIL_PADDINGS = 300
        const val MAX_WHISPER_THREADS = 4
        const val CODEC_TIMEOUT_US = 10_000L
    }
}

internal data class WhisperAudioChunk(
    val startMs: Long,
    val samples: FloatArray,
)

internal object Pcm16WhisperChunkReader {
    fun forEach(input: File, sampleRate: Int, consume: (WhisperAudioChunk) -> Unit) {
        RandomAccessFile(input, "r").use { source ->
            val totalSamples = source.length() / PCM_16_BYTES
            var startSample = 0L
            while (startSample < totalSamples) {
                val remainingSamples = totalSamples - startSample
                val requestedSamples = if (remainingSamples <= (MAX_CHUNK_SECONDS + MINIMUM_FINAL_CHUNK_SECONDS) * sampleRate) {
                    remainingSamples
                } else {
                    min(remainingSamples, MAX_CHUNK_SECONDS * sampleRate.toLong())
                }.toInt()
                val bytes = ByteArray(requestedSamples * PCM_16_BYTES)
                source.seek(startSample * PCM_16_BYTES)
                source.readFully(bytes)
                val samples = FloatArray(requestedSamples) { index ->
                    val offset = index * PCM_16_BYTES
                    val low = bytes[offset].toInt() and 0xff
                    val high = bytes[offset + 1].toInt()
                    (((high shl 8) or low).toShort().toFloat() / PCM_16_SCALE)
                }
                val hasMore = startSample + requestedSamples < totalSamples
                val chunkLength = WhisperChunkPlanner.selectLength(samples, sampleRate, hasMore)
                consume(
                    WhisperAudioChunk(
                        startMs = startSample * 1_000L / sampleRate,
                        samples = if (chunkLength == samples.size) samples else samples.copyOf(chunkLength),
                    ),
                )
                startSample += chunkLength
            }
        }
    }

    private const val PCM_16_BYTES = 2
    private const val PCM_16_SCALE = 32_768f
    private const val MAX_CHUNK_SECONDS = 24
    private const val MINIMUM_FINAL_CHUNK_SECONDS = 3
}

internal object WhisperChunkPlanner {
    fun selectLength(samples: FloatArray, sampleRate: Int, hasMore: Boolean): Int {
        if (!hasMore || samples.size <= MINIMUM_CHUNK_SECONDS * sampleRate) return samples.size
        val windowSize = (QUIET_WINDOW_MS * sampleRate / 1_000).coerceAtLeast(1)
        val searchStart = MINIMUM_CHUNK_SECONDS * sampleRate
        val searchEnd = samples.size - windowSize
        if (searchStart >= searchEnd) return samples.size
        var quietestStart = searchStart
        var quietestEnergy = Float.MAX_VALUE
        var windowStart = searchStart
        while (windowStart <= searchEnd) {
            var energy = 0f
            for (index in windowStart until windowStart + windowSize) {
                energy += abs(samples[index])
            }
            if (energy < quietestEnergy) {
                quietestEnergy = energy
                quietestStart = windowStart
            }
            windowStart += windowSize
        }
        return (quietestStart + windowSize / 2).coerceIn(searchStart, samples.size)
    }

    private const val MINIMUM_CHUNK_SECONDS = 18
    private const val QUIET_WINDOW_MS = 200
}

internal object WhisperCaptionAligner {
    fun hasAudibleSignal(samples: FloatArray): Boolean = samples.any { abs(it) >= MINIMUM_AUDIBLE_AMPLITUDE }

    fun align(
        text: String,
        samples: FloatArray,
        sampleRate: Int,
        chunkStartMs: Long,
    ): List<CaptionWord> {
        val tokens = text.trim().replace(WHITESPACE, " ").split(' ').filter(String::isNotBlank)
        if (tokens.isEmpty()) return emptyList()
        val frameSamples = (FRAME_MS * sampleRate / 1_000).coerceAtLeast(1)
        val frameCount = (samples.size + frameSamples - 1) / frameSamples
        val energies = FloatArray(frameCount) { frameIndex ->
            val start = frameIndex * frameSamples
            val end = min(start + frameSamples, samples.size)
            var energy = 0f
            for (sampleIndex in start until end) {
                energy += abs(samples[sampleIndex])
            }
            energy / (end - start)
        }
        val peakEnergy = energies.maxOrNull() ?: 0f
        val activeThreshold = maxOf(MINIMUM_ACTIVE_AMPLITUDE, peakEnergy * ACTIVE_PEAK_RATIO)
        val detectedFrames = IntArray(frameCount)
        var activeCount = 0
        energies.forEachIndexed { index, energy ->
            if (energy >= activeThreshold) {
                detectedFrames[activeCount] = index
                activeCount += 1
            }
        }
        val activeFrames = if (activeCount > 0) detectedFrames.copyOf(activeCount) else IntArray(frameCount) { it }
        val chunkEndMs = chunkStartMs + samples.size * 1_000L / sampleRate
        return tokens.mapIndexed { index, token ->
            val position = index * activeFrames.size / tokens.size
            val nextPosition = ((index + 1) * activeFrames.size / tokens.size).coerceAtMost(activeFrames.lastIndex)
            val startMs = chunkStartMs + activeFrames[position] * FRAME_MS
            val nextMs = chunkStartMs + activeFrames[nextPosition] * FRAME_MS
            CaptionWord(
                text = token,
                startMs = startMs.coerceAtMost(chunkEndMs - 1L),
                endMs = maxOf(startMs + MINIMUM_WORD_DURATION_MS, nextMs).coerceAtMost(chunkEndMs),
            )
        }
    }

    private val WHITESPACE = Regex("\\s+")
    private const val FRAME_MS = 20
    private const val MINIMUM_WORD_DURATION_MS = 120L
    private const val MINIMUM_AUDIBLE_AMPLITUDE = 0.0015f
    private const val MINIMUM_ACTIVE_AMPLITUDE = 0.004f
    private const val ACTIVE_PEAK_RATIO = 0.08f
}

internal object Pcm16MonoNormalizer {
    fun normalize(
        input: File,
        output: File,
        sampleRate: Int,
        channelCount: Int,
        encoding: Int,
    ) {
        require(sampleRate > 0) { "Taxa de amostragem inválida: $sampleRate." }
        require(channelCount > 0) { "Quantidade de canais inválida: $channelCount." }
        val bytesPerSample = when (encoding) {
            AudioFormat.ENCODING_PCM_8BIT -> 1
            AudioFormat.ENCODING_PCM_16BIT -> 2
            AudioFormat.ENCODING_PCM_FLOAT -> 4
            else -> error("Formato de áudio PCM não suportado: $encoding.")
        }
        val frameSize = bytesPerSample * channelCount
        input.inputStream().buffered().use { source ->
            Pcm16Writer(output).use { writer ->
                val resampler = PcmSampleRateConverter(sampleRate, TARGET_SAMPLE_RATE, writer::write)
                val buffer = ByteArray(NORMALIZER_BUFFER_SIZE + frameSize)
                var remaining = 0
                while (true) {
                    val count = source.read(buffer, remaining, NORMALIZER_BUFFER_SIZE)
                    if (count < 0) break
                    val available = remaining + count
                    val completeBytes = available - available % frameSize
                    var offset = 0
                    while (offset < completeBytes) {
                        var mixed = 0L
                        repeat(channelCount) { channel ->
                            mixed += readSample(buffer, offset + channel * bytesPerSample, encoding)
                        }
                        resampler.accept((mixed / channelCount).toInt())
                        offset += frameSize
                    }
                    remaining = available - completeBytes
                    if (remaining > 0) {
                        buffer.copyInto(buffer, 0, completeBytes, available)
                    }
                }
                resampler.finish()
            }
        }
    }

    private fun readSample(buffer: ByteArray, offset: Int, encoding: Int): Int = when (encoding) {
        AudioFormat.ENCODING_PCM_8BIT -> ((buffer[offset].toInt() and 0xff) - 128) shl 8
        AudioFormat.ENCODING_PCM_16BIT -> {
            val low = buffer[offset].toInt() and 0xff
            val high = buffer[offset + 1].toInt()
            (high shl 8) or low
        }
        AudioFormat.ENCODING_PCM_FLOAT -> {
            val bits = (buffer[offset].toInt() and 0xff) or
                ((buffer[offset + 1].toInt() and 0xff) shl 8) or
                ((buffer[offset + 2].toInt() and 0xff) shl 16) or
                (buffer[offset + 3].toInt() shl 24)
            (Float.fromBits(bits).coerceIn(-1f, 1f) * Short.MAX_VALUE).roundToInt()
        }
        else -> error("Formato de áudio PCM não suportado: $encoding.")
    }

    private const val TARGET_SAMPLE_RATE = 16_000
    private const val NORMALIZER_BUFFER_SIZE = 64 * 1_024
}

internal class PcmSampleRateConverter(
    private val sourceRate: Int,
    private val targetRate: Int,
    private val output: (Short) -> Unit,
) {
    private var phase = 0L
    private var sampleSum = 0L
    private var sampleCount = 0

    fun accept(sample: Int) {
        sampleSum += sample
        sampleCount += 1
        phase += targetRate
        if (phase < sourceRate) return
        val averaged = (sampleSum / sampleCount).coerceIn(Short.MIN_VALUE.toLong(), Short.MAX_VALUE.toLong()).toShort()
        while (phase >= sourceRate) {
            output(averaged)
            phase -= sourceRate
        }
        sampleSum = 0L
        sampleCount = 0
    }

    fun finish() {
        if (sampleCount == 0) return
        val averaged = (sampleSum / sampleCount).coerceIn(Short.MIN_VALUE.toLong(), Short.MAX_VALUE.toLong()).toShort()
        output(averaged)
        sampleSum = 0L
        sampleCount = 0
    }
}

private class Pcm16Writer(output: File) : AutoCloseable {
    private val stream = BufferedOutputStream(output.outputStream())

    fun write(sample: Short) {
        stream.write(sample.toInt() and 0xff)
        stream.write(sample.toInt() ushr 8 and 0xff)
    }

    override fun close() = stream.close()
}
