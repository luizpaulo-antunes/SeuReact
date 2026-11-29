package com.seureact.app.data

import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionWord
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
}
