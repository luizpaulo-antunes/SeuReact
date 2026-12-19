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
            val effects = layoutVideoEffects(ReactionLayout.SOURCE_PRIMARY, shape, ReactionVideoLayer.CAMERA_FOREGROUND, 1f)
            assertEquals(1, effects.size)
            assertEquals(CameraMaskEffect::class, effects.single()::class)
        }
    }

    @Test
    fun `only source thumbnail receives the selected shape mask`() {
        assertTrue(
            layoutVideoEffects(ReactionLayout.SOURCE_PRIMARY, CameraShape.CIRCLE, ReactionVideoLayer.SOURCE, 1f).isEmpty(),
        )

        val effects = layoutVideoEffects(ReactionLayout.CAMERA_PRIMARY, CameraShape.CIRCLE, ReactionVideoLayer.SOURCE, 1f)
        assertEquals(1, effects.size)
        assertEquals(CameraMaskEffect::class, effects.single()::class)
    }

    @Test
    fun `stacked panels sample undistorted rectangles from portrait and landscape inputs`() {
        val layout = ReactionLayout.CAMERA_TOP_THIRD
        val aspect = 9f / 16f
        val camera = layoutVideoEffects(layout, CameraShape.CIRCLE, ReactionVideoLayer.CAMERA_FOREGROUND, aspect)
            .single() as CameraMaskEffect
        val source = layoutVideoEffects(layout, CameraShape.CIRCLE, ReactionVideoLayer.SOURCE, aspect)
            .single() as CameraMaskEffect
        val cameraCrop = camera.cropScale(1080, 1920)
        val sourceCrop = source.cropScale(1920, 1080)

        assertEquals(CameraMaskEffect(CameraShape.SQUARE).shapeUniform, camera.shapeUniform)
        assertEquals(camera.shapeUniform, source.shapeUniform)
        assertEquals(1f, cameraCrop[0], 0f)
        assertEquals(1f, sourceCrop[1], 0f)
        assertEquals(1080f / 640f, 1080f * cameraCrop[0] / (1920f * cameraCrop[1]), 0.0001f)
        assertEquals(1080f / 1280f, 1920f * sourceCrop[0] / (1080f * sourceCrop[1]), 0.0001f)
    }
}
