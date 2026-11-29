package com.seureact.app.media.caption

import android.speech.SpeechRecognizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechRecognitionErrorsTest {
    @Test
    fun `network failures are transient and no longer blame device connectivity`() {
        assertTrue(SpeechRecognitionErrors.isTransient(SpeechRecognizer.ERROR_NETWORK))
        assertEquals(
            "O serviço de transcrição não conseguiu usar a conexão do aparelho. Tente novamente.",
            SpeechRecognitionErrors.message(SpeechRecognizer.ERROR_NETWORK),
        )
    }

    @Test
    fun `unsupported language is not retried as a network failure`() {
        assertFalse(SpeechRecognitionErrors.isTransient(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED))
        assertEquals(
            "O serviço de voz deste aparelho não oferece reconhecimento em português.",
            SpeechRecognitionErrors.message(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED),
        )
    }
}
