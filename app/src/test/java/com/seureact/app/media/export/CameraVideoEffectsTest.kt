package com.seureact.app.media.export

import androidx.media3.common.util.UnstableApi
import com.seureact.app.domain.model.CameraShape
import com.seureact.app.domain.model.ReactionLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@UnstableApi
class CameraVideoEffectsTest {
    @Test
    fun `camera crop aspect follows selected shape`() {
        assertEquals(1f, cameraCropAspectRatio(CameraShape.CIRCLE), 0f)
        assertEquals(1f, cameraCropAspectRatio(CameraShape.SQUARE), 0f)
        assertEquals(4f / 3f, cameraCropAspectRatio(CameraShape.ROUNDED_RECTANGLE), 0f)
    }

    @Test
    fun `camera pipeline keeps a single dimension preserving effect`() {
        CameraShape.entries.forEach { shape ->
            val effects = cameraVideoEffects(shape)
            assertEquals(1, effects.size)
            assertEquals(CameraMaskEffect::class, effects.single()::class)
        }
    }

    @Test
    fun `only source thumbnail receives the selected shape mask`() {
        assertTrue(
            sourceLayoutVideoEffects(ReactionLayout.SOURCE_PRIMARY, CameraShape.CIRCLE).isEmpty(),
        )

        val effects = sourceLayoutVideoEffects(ReactionLayout.CAMERA_PRIMARY, CameraShape.CIRCLE)
        assertEquals(1, effects.size)
        assertEquals(CameraMaskEffect::class, effects.single()::class)
    }
}
