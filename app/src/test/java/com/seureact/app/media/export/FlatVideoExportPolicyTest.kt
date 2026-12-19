package com.seureact.app.media.export

import com.seureact.app.domain.model.CameraFacing
import com.seureact.app.domain.model.CameraShape
import com.seureact.app.domain.model.CameraTransform
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionSettings
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.ArtworkKind
import com.seureact.app.domain.model.ReactionArtwork
import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.SourceMetadata
import com.seureact.app.domain.model.SourceTransform
import com.seureact.app.domain.timeline.RenderSegment
import com.seureact.app.domain.timeline.SourceRenderMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlatVideoExportPolicyTest {
    @Test
    fun `stickers alone require rendering even when captions are off`() {
        val project = project().copy(artwork = listOf(ReactionArtwork(kind = ArtworkKind.STICKER)))

        assertFalse(FlatVideoExportPolicy.canReuseOriginal(project, listOf(segment()), emptyList()))
    }

    @Test
    fun `untouched dual camera project reuses camera mp4`() {
        assertTrue(FlatVideoExportPolicy.canReuseOriginal(project(), listOf(segment()), emptyList()))
    }

    @Test
    fun `cut dual camera project requires export`() {
        assertFalse(
            FlatVideoExportPolicy.canReuseOriginal(
                project(),
                listOf(segment().copy(finalEndNanos = ms(8_000), sourceEndMs = 8_000)),
                emptyList(),
            ),
        )
    }

    @Test
    fun `enabled captions require export`() {
        val project = project().copy(captionSettings = CaptionSettings(enabled = true))

        assertFalse(
            FlatVideoExportPolicy.canReuseOriginal(
                project,
                listOf(segment()),
                listOf(CaptionCue(startMs = 0, endMs = 1_000, text = "Olá")),
            ),
        )
    }

    @Test
    fun `regular reaction never reuses source video`() {
        assertFalse(
            FlatVideoExportPolicy.canReuseOriginal(
                project().copy(cameraVideoPath = "/camera.mp4", microphoneAudioPath = "/microphone.m4a"),
                listOf(segment()),
                emptyList(),
            ),
        )
    }

    @Test
    fun `camera primary layout requires composition`() {
        assertFalse(
            FlatVideoExportPolicy.canReuseOriginal(
                project(),
                listOf(segment().copy(reactionLayout = ReactionLayout.CAMERA_PRIMARY)),
                emptyList(),
            ),
        )
    }

    private fun project() = ReactionProject(
        id = "dual",
        sourceUri = "content://media/video/dual",
        localSourcePath = "/projects/dual/source.mp4",
        microphoneAudioPath = "/projects/dual/source.mp4",
        metadata = SourceMetadata(
            displayName = "dual.mp4",
            durationMs = 10_000,
            width = 720,
            height = 1280,
            hasAudio = true,
            mimeType = "video/mp4",
        ),
    )

    private fun segment() = RenderSegment(
        finalStartNanos = 0,
        finalEndNanos = ms(10_000),
        sourceStartMs = 0,
        sourceEndMs = 10_000,
        sourceMode = SourceRenderMode.PLAYING,
        cameraStartNanos = 0,
        cameraEndNanos = ms(10_000),
        cameraTransform = CameraTransform(),
        cameraShape = CameraShape.CIRCLE,
        cameraFacing = CameraFacing.FRONT,
        sourceMuted = false,
        sourceVolume = 1f,
        microphoneVolume = 1f,
        sourceTransform = SourceTransform(),
        pointerMarker = null,
        pointerMarkerStartedNanos = null,
    )

    private fun ms(value: Long) = value * 1_000_000L
}
