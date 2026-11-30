package com.seureact.app.media.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReactionVideoLayerOrderTest {
    @Test
    fun `layer order supports both source and camera as primary`() {
        assertEquals(
            listOf(
                ReactionVideoLayer.CAMERA_FOREGROUND,
                ReactionVideoLayer.SOURCE,
                ReactionVideoLayer.CAMERA_BACKGROUND,
            ),
            ReactionVideoLayerOrder.compositionOrder,
        )
    }

    @Test
    fun `input ids resolve to the configured layers`() {
        assertEquals(ReactionVideoLayer.CAMERA_FOREGROUND, ReactionVideoLayerOrder.layerForInputId(0))
        assertEquals(ReactionVideoLayer.SOURCE, ReactionVideoLayerOrder.layerForInputId(1))
        assertEquals(ReactionVideoLayer.CAMERA_BACKGROUND, ReactionVideoLayerOrder.layerForInputId(2))
        assertNull(ReactionVideoLayerOrder.layerForInputId(3))
    }
}
