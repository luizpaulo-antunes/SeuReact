package com.seureact.app.media.caption

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionCueBuilder
import com.seureact.app.domain.model.CaptionWord
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.StorageService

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
        val modelPath = try {
            StorageService.sync(context, MODEL_ASSET_PATH, MODEL_STORAGE_PATH)
        } catch (error: Exception) {
            throw IllegalStateException("Não foi possível preparar o modelo local de legendas.", error)
        }
        val words = mutableListOf<CaptionWord>()
        val transcripts = mutableListOf<String>()
        val model = try {
            Model(modelPath)
        } catch (error: Exception) {
            throw IllegalStateException("Não foi possível abrir o modelo local de português.", error)
        }
        try {
            val recognizer = Recognizer(model, TARGET_SAMPLE_RATE.toFloat())
            try {
                recognizer.setWords(true)
                audio.inputStream().buffered().use { input ->
                    val buffer = ByteArray(RECOGNIZER_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (recognizer.acceptWaveForm(buffer, count)) {
                            collectResult(recognizer.result, words, transcripts)
                        }
                    }
                }
                collectResult(recognizer.finalResult, words, transcripts)
            } finally {
                recognizer.close()
            }
        } catch (error: Exception) {
            throw IllegalStateException("A transcrição local não conseguiu processar o áudio.", error)
        } finally {
            model.close()
        }
        return if (words.isNotEmpty()) {
            CaptionCueBuilder.build(words.distinctBy { it.startMs to it.text }, durationMs)
        } else {
            CaptionCueBuilder.evenlyTimed(transcripts.joinToString(" "), durationMs)
        }
    }

    private fun collectResult(
        json: String,
        words: MutableList<CaptionWord>,
        transcripts: MutableList<String>,
    ) {
        val result = VoskResultParser.parse(json)
        words += result.words
        result.text.takeIf(String::isNotBlank)?.let(transcripts::add)
    }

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
        const val MODEL_ASSET_PATH = "vosk-model-small-pt-0.3"
        const val MODEL_STORAGE_PATH = "caption-models"
        const val TARGET_SAMPLE_RATE = 16_000
        const val PCM_16_BYTES = 2L
        const val RECOGNIZER_BUFFER_SIZE = 8_192
        const val CODEC_TIMEOUT_US = 10_000L
    }
}

internal data class VoskRecognitionResult(
    val text: String,
    val words: List<CaptionWord>,
)

internal object VoskResultParser {
    fun parse(json: String): VoskRecognitionResult {
        val root = JSONObject(json)
        val result = root.optJSONArray("result")
        val words = buildList {
            if (result != null) {
                for (index in 0 until result.length()) {
                    val item = result.optJSONObject(index) ?: continue
                    val text = item.optString("word").trim()
                    if (text.isEmpty()) continue
                    val startMs = (item.optDouble("start", 0.0) * 1_000.0).roundToLong()
                    val endMs = (item.optDouble("end", 0.0) * 1_000.0).roundToLong()
                    add(CaptionWord(text, startMs, endMs.coerceAtLeast(startMs + 1L)))
                }
            }
        }
        return VoskRecognitionResult(root.optString("text"), words)
    }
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
