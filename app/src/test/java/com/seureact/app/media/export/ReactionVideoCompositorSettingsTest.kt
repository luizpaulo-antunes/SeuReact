package com.seureact.app.media.export

import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import com.seureact.app.domain.model.CameraFacing
import com.seureact.app.domain.model.CameraShape
import com.seureact.app.domain.model.CameraTransform
import com.seureact.app.domain.model.OutputAspect
import com.seureact.app.domain.model.OutputResolution
import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.SourceMetadata
import com.seureact.app.domain.model.SourceTransform
import com.seureact.app.domain.timeline.RenderSegment
import com.seureact.app.domain.timeline.SourceRenderMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@UnstableApi
class ReactionVideoCompositorSettingsTest {
    @Test
    fun `portrait reaction defaults to full HD and respects an explicit HD selection`() {
        val project = ReactionProject(
            sourceUri = "content://source",
            localSourcePath = "/source.mp4",
            metadata = SourceMetadata("vertical.mp4", 1_000, 1080, 1920, true, "video/mp4"),
        )
        val portrait = Size(1080, 1920)
        fun outputSize(reaction: ReactionProject) =
            ReactionVideoCompositorSettings(reaction, emptyList(), cameraInputSize = portrait)
                .getOutputSize(listOf(portrait, portrait, portrait))

        assertEquals(portrait, outputSize(project))
        assertEquals(Size(720, 1280), outputSize(project.copy(outputResolution = OutputResolution.HD_720)))
    }

    @Test
    fun `circular camera receives equal physical dimensions on portrait output`() {
        val project = ReactionProject(
            sourceUri = "content://source",
            localSourcePath = "/source.mp4",
            metadata = SourceMetadata("vertical.mp4", 1_000, 1080, 1920, true, "video/mp4"),
        )
        val scale = cameraOverlayScale(
            input = Size(1080, 1080),
            output = Size(720, 1280),
            transform = project.cameraTransform,
            shape = project.cameraShape,
        )

        assertEquals(kotlin.math.abs(scale.x), scale.y, 0.0001f)
    }

    @Test
    fun `camera overlay is available before media3 requests output size`() {
        val project = ReactionProject(
            sourceUri = "content://source",
            localSourcePath = "/source.mp4",
            metadata = SourceMetadata("vertical.mp4", 1_000, 1080, 1920, true, "video/mp4"),
        )
        val settings = ReactionVideoCompositorSettings(
            project,
            emptyList(),
            sourceDisplaySize = Size(1080, 1920),
            cameraInputSize = Size(1080, 1920),
        )

        val scale = settings.cameraScaleAt(0)

        assertTrue(scale.x.isFinite() && scale.x != 0f)
        assertTrue(scale.y.isFinite() && scale.y > 0f)
    }

    @Test
    fun `source is scaled from native pixels to fill original output`() {
        val scale = sourceOverlayScale(
            input = Size(360, 640),
            output = Size(720, 1280),
            transform = SourceTransform(),
        )

        assertEquals(2f, scale, 0f)
    }

    @Test
    fun `source keeps aspect ratio when output uses another format`() {
        val scale = sourceOverlayScale(
            input = Size(1920, 1080),
            output = Size(720, 1280),
            transform = SourceTransform(scale = 1.5f),
        )

        assertEquals(0.5625f, scale, 0.0001f)
    }

    @Test
    fun `layout swap keeps source pip above full screen camera`() {
        val project = ReactionProject(
            sourceUri = "content://source",
            localSourcePath = "/source.mp4",
            metadata = SourceMetadata("landscape.mp4", 3_000, 1920, 1080, true, "video/mp4"),
            outputAspect = OutputAspect.LANDSCAPE_16_9,
        )
        val segments = listOf(
            segment(0, 1_000, ReactionLayout.SOURCE_PRIMARY),
            segment(1_000, 2_000, ReactionLayout.CAMERA_PRIMARY),
        )
        val sourceSize = Size(1920, 1080)
        val cameraSize = Size(1920, 1080)
        val settings = ReactionVideoCompositorSettings(project, segments, sourceSize, cameraSize)
        val output = settings.getOutputSize(listOf(cameraSize, sourceSize, cameraSize))

        val foregroundBefore = settings.overlayLayoutAt(0, 500_000)
        val sourceBefore = settings.overlayLayoutAt(1, 500_000)
        val backgroundBefore = settings.overlayLayoutAt(2, 500_000)
        assertEquals(1f, foregroundBefore.alpha, 0f)
        assertEquals(0f, backgroundBefore.alpha, 0f)
        assertEquals(sourceOverlayScale(sourceSize, output, SourceTransform()), sourceBefore.scaleX, 0.0001f)

        val foregroundAfter = settings.overlayLayoutAt(0, 1_500_000)
        val sourceAfter = settings.overlayLayoutAt(1, 1_500_000)
        val backgroundAfter = settings.overlayLayoutAt(2, 1_500_000)
        val transform = segments.last().cameraTransform
        val expectedPipScale = cameraOverlayScale(
            sourceSize,
            output,
            transform.copy(mirrored = false),
            segments.last().cameraShape,
        )
        val expectedBackgroundScale = fullScreenOverlayScale(cameraSize, output, mirrored = true)

        assertEquals(0f, foregroundAfter.alpha, 0f)
        assertEquals(1f, backgroundAfter.alpha, 0f)
        assertEquals(expectedPipScale.x, sourceAfter.scaleX, 0.0001f)
        assertEquals(expectedPipScale.y, sourceAfter.scaleY, 0.0001f)
        assertEquals(transform.centerX * 2f - 1f, sourceAfter.backgroundAnchorX, 0.0001f)
        assertEquals(1f - transform.centerY * 2f, sourceAfter.backgroundAnchorY, 0.0001f)
        assertEquals(expectedBackgroundScale.x, backgroundAfter.scaleX, 0.0001f)
        assertEquals(expectedBackgroundScale.y, backgroundAfter.scaleY, 0.0001f)
    }

    @Test
    fun `stacked layout switches keep panels flush and mirror only the front camera`() {
        val project = ReactionProject(
            sourceUri = "content://source",
            localSourcePath = "/source.mp4",
            metadata = SourceMetadata("landscape.mp4", 2_000, 1920, 1080, true, "video/mp4"),
            outputAspect = OutputAspect.PORTRAIT_9_16,
        )
        val segments = listOf(
            segment(0, 1_000, ReactionLayout.CAMERA_TOP_HALF),
            segment(1_000, 2_000, ReactionLayout.CAMERA_TOP_THIRD)
                .copy(cameraFacing = CameraFacing.BACK, cameraTransform = CameraTransform(mirrored = false)),
        )
        val cameraSize = Size(720, 1280)
        val sourceSize = Size(1920, 1080)
        val settings = ReactionVideoCompositorSettings(project, segments, sourceSize, cameraSize)

        for ((timeUs, splitY) in listOf(0L to 960f, 1_000_000L to 640f)) {
            val camera = settings.overlayLayoutAt(0, timeUs)
            val source = settings.overlayLayoutAt(1, timeUs)
            val background = settings.overlayLayoutAt(2, timeUs)
            assertEquals(0f, background.alpha, 0f)
            assertEquals(1f, camera.alpha, 0f)
            assertEquals(1f, source.alpha, 0f)
            assertEquals(if (timeUs == 0L) -1080f else 1080f, camera.scaleX * cameraSize.width, 0.001f)
            assertEquals(1080f, source.scaleX * sourceSize.width, 0.001f)
            assertEquals(splitY, camera.scaleY * cameraSize.height, 0.001f)
            assertEquals(1920f - splitY, source.scaleY * sourceSize.height, 0.001f)
            assertEquals(splitY / 2f, (1f - camera.backgroundAnchorY) * 960f, 0.001f)
            assertEquals((1920f + splitY) / 2f, (1f - source.backgroundAnchorY) * 960f, 0.001f)
        }
    }

    private fun segment(startMs: Long, endMs: Long, layout: ReactionLayout) = RenderSegment(
        finalStartNanos = startMs * 1_000_000L,
        finalEndNanos = endMs * 1_000_000L,
        sourceStartMs = startMs,
        sourceEndMs = endMs,
        sourceMode = SourceRenderMode.PLAYING,
        cameraStartNanos = startMs * 1_000_000L,
        cameraEndNanos = endMs * 1_000_000L,
        cameraTransform = CameraTransform(),
        cameraShape = CameraShape.CIRCLE,
        cameraFacing = CameraFacing.FRONT,
        sourceMuted = false,
        sourceVolume = 1f,
        microphoneVolume = 1f,
        sourceTransform = SourceTransform(),
        pointerMarker = null,
        pointerMarkerStartedNanos = null,
        reactionLayout = layout,
    )
}
