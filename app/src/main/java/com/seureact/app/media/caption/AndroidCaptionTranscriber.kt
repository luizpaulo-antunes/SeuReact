package com.seureact.app.media.caption

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognitionPart
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionCueBuilder
import com.seureact.app.domain.model.CaptionWord
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class AndroidCaptionTranscriber(private val context: Context) {
    suspend fun transcribe(input: File): List<CaptionCue> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            error("Legendas automáticas exigem Android 14 ou mais recente. Você ainda pode adicionar legendas manualmente.")
        }
        require(SpeechRecognizer.isRecognitionAvailable(context)) {
            "O reconhecimento de voz não está disponível neste aparelho."
        }
        val pcm = withContext(Dispatchers.IO) { decodeToPcm(input) }
        return try {
            withTimeout(TRANSCRIPTION_TIMEOUT_MS) { recognizeWithRetry(pcm) }
        } finally {
            pcm.file.delete()
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private suspend fun recognizeWithRetry(audio: PcmAudio): List<CaptionCue> {
        repeat(MAX_RECOGNITION_ATTEMPTS) { attempt ->
            try {
                return recognize(audio)
            } catch (error: SpeechRecognitionFailure) {
                val finalAttempt = attempt == MAX_RECOGNITION_ATTEMPTS - 1
                if (finalAttempt || !SpeechRecognitionErrors.isTransient(error.code)) throw error
                delay(RECOGNITION_RETRY_DELAY_MS)
            }
        }
        error("Não foi possível iniciar a transcrição.")
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private suspend fun recognize(audio: PcmAudio): List<CaptionCue> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            val descriptor = ParcelFileDescriptor.open(audio.file, ParcelFileDescriptor.MODE_READ_ONLY)
            val finished = AtomicBoolean(false)
            val words = mutableListOf<CaptionWord>()
            val transcripts = mutableListOf<String>()

            fun close() {
                descriptor.close()
                recognizer.destroy()
            }

            fun finish(error: Throwable? = null) {
                if (!finished.compareAndSet(false, true)) return
                close()
                if (!continuation.isActive) return
                if (error != null) {
                    continuation.resumeWithException(error)
                } else {
                    val cues = if (words.any { it.startMs > 0L }) {
                        CaptionCueBuilder.build(words.distinctBy { it.startMs to it.text }, audio.durationMs)
                    } else {
                        CaptionCueBuilder.evenlyTimed(transcripts.distinct().joinToString(" "), audio.durationMs)
                    }
                    continuation.resume(cues)
                }
            }

            fun collect(bundle: Bundle) {
                bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.takeIf(String::isNotBlank)
                    ?.let(transcripts::add)
                bundle.getParcelableArrayList(
                    SpeechRecognizer.RECOGNITION_PARTS,
                    RecognitionPart::class.java,
                )?.forEach { part ->
                    val text = part.formattedText?.takeIf(String::isNotBlank) ?: part.rawText
                    words += CaptionWord(
                        text = text,
                        startMs = part.timestampMillis,
                        endMs = part.timestampMillis + DEFAULT_WORD_DURATION_MS,
                    )
                }
            }

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onError(error: Int) = finish(SpeechRecognitionFailure(error))
                override fun onResults(results: Bundle) {
                    collect(results)
                    finish()
                }
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onSegmentResults(segmentResults: Bundle) = collect(segmentResults)
                override fun onEndOfSegmentedSession() = finish()
            })
            continuation.invokeOnCancellation {
                if (finished.compareAndSet(false, true)) close()
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING, RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY)
                putExtra(RecognizerIntent.EXTRA_REQUEST_WORD_TIMING, true)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, descriptor)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, audio.channelCount)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, audio.encoding)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, audio.sampleRate)
                putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE)
            }
            recognizer.startListening(intent)
        }
    }

    private fun decodeToPcm(input: File): PcmAudio {
        val extractor = MediaExtractor()
        extractor.setDataSource(input.absolutePath)
        val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        } ?: error("A gravação não contém áudio para gerar legendas.")
        extractor.selectTrack(trackIndex)
        val inputFormat = extractor.getTrackFormat(trackIndex)
        val mime = checkNotNull(inputFormat.getString(MediaFormat.KEY_MIME))
        val codec = MediaCodec.createDecoderByType(mime)
        val outputFile = File.createTempFile("caption_audio_", ".pcm", context.cacheDir)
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
                                codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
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
        val bytesPerSample = if (encoding == AudioFormat.ENCODING_PCM_FLOAT) 4 else 2
        val durationMs = outputFile.length() * 1_000L /
            (sampleRate.toLong() * channelCount.coerceAtLeast(1) * bytesPerSample).coerceAtLeast(1L)
        return PcmAudio(outputFile, sampleRate, channelCount, encoding, durationMs)
    }

    private data class PcmAudio(
        val file: File,
        val sampleRate: Int,
        val channelCount: Int,
        val encoding: Int,
        val durationMs: Long,
    )

    private companion object {
        const val CODEC_TIMEOUT_US = 10_000L
        const val DEFAULT_WORD_DURATION_MS = 420L
        const val TRANSCRIPTION_TIMEOUT_MS = 5 * 60 * 1_000L
        const val MAX_RECOGNITION_ATTEMPTS = 2
        const val RECOGNITION_RETRY_DELAY_MS = 750L
    }
}

internal class SpeechRecognitionFailure(val code: Int) :
    IllegalStateException(SpeechRecognitionErrors.message(code))

internal object SpeechRecognitionErrors {
    fun isTransient(error: Int): Boolean = error == SpeechRecognizer.ERROR_NETWORK ||
        error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
        error == SpeechRecognizer.ERROR_SERVER ||
        error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED

    fun message(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Não foi possível ler o áudio gravado."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permissão de áudio indisponível."
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ->
            "O serviço de voz deste aparelho não oferece reconhecimento em português."
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
            "O pacote de português do serviço de voz não está disponível neste aparelho."
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "O serviço de transcrição demorou para responder. Tente novamente."
        SpeechRecognizer.ERROR_NETWORK ->
            "O serviço de transcrição não conseguiu usar a conexão do aparelho. Tente novamente."
        SpeechRecognizer.ERROR_SERVER, SpeechRecognizer.ERROR_SERVER_DISCONNECTED ->
            "O serviço de transcrição está temporariamente indisponível. Tente novamente."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
            "O serviço de voz está ocupado. Aguarde alguns segundos e tente novamente."
        SpeechRecognizer.ERROR_TOO_MANY_REQUESTS ->
            "O serviço de voz recebeu muitas tentativas. Aguarde um pouco e tente novamente."
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "Nenhuma fala foi identificada na gravação."
        SpeechRecognizer.ERROR_CLIENT ->
            "O serviço de voz deste aparelho não conseguiu processar o áudio gravado."
        else -> "Não foi possível gerar as legendas automaticamente (erro $error)."
    }
}
