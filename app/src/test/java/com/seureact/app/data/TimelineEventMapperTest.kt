package com.seureact.app.data

import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.TimelineEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineEventMapperTest {
    @Test
    fun `reaction layout event survives database mapping`() {
        val event = TimelineEvent.ReactionLayoutChanged(
            finalTimeNanos = 1_250_000_000L,
            sourcePositionMs = 8_400L,
            layout = ReactionLayout.CAMERA_PRIMARY,
        )

        val restored = event.toEntity("project-1").toDomain()

        assertEquals(event, restored)
    }
}
