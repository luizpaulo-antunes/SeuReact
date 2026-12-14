package com.seureact.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeleprompterVisibilityTest {
    @Test
    fun savedScriptAloneDoesNotOpenOnRecording() {
        assertFalse(TeleprompterSettings(script = "Meu roteiro").canOpenOnRecording)
        assertFalse(TeleprompterSettings(script = "  ", enabled = true).canOpenOnRecording)
    }

    @Test
    fun hidingAnEnabledScriptKeepsItHiddenOnTheNextRecording() {
        var settings = TeleprompterSettings(script = "Meu roteiro")
        val panel = TeleprompterState { settings = settings.copy(enabled = it) }
        panel.showByUser()
        panel.onRecordingStarted(settings)
        assertTrue(panel.isVisible)
        assertEquals(TeleprompterPhase.RUNNING, panel.phase)

        panel.hideByUser()
        val nextPanel = TeleprompterState { }
        nextPanel.onRecordingStarted(settings)
        assertFalse(nextPanel.isVisible)
        assertEquals(TeleprompterPhase.PAUSED, nextPanel.phase)
        assertEquals("Meu roteiro", settings.script)
    }
}
