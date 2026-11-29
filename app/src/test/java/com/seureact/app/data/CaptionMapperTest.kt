package com.seureact.app.data

import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionWord
import com.seureact.app.domain.model.EditClip
import org.junit.Assert.assertEquals
import org.junit.Test

class CaptionMapperTest {
    @Test
    fun `caption words survive database encoding`() {
        val cue = CaptionCue(
            id = "cue-1",
            startMs = 120L,
            endMs = 1_800L,
            text = "Olá: mundo | certo?",
            words = listOf(
                CaptionWord("Olá:", 120L, 500L),
                CaptionWord("mundo | certo?", 550L, 1_700L),
            ),
        )

        val restored = cue.toEntity("project-1").toDomain()

        assertEquals(cue, restored)
    }

    @Test
    fun `edit clip survives database mapping`() {
        val clip = EditClip(id = "clip-1", startNanos = 1_000L, endNanos = 8_000L)

        val restored = clip.toEntity("project-1", 3).toDomain()

        assertEquals(clip, restored)
    }
}
