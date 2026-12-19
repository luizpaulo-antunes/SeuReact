package com.seureact.app.domain.model

import java.util.UUID

enum class ProjectStatus {
    PREPARING, RECORDING, INTERRUPTED, READY_TO_EXPORT, EXPORTING, COMPLETED, FAILED
}

enum class CameraShape { CIRCLE, SQUARE, ROUNDED_RECTANGLE }
enum class CameraFacing { FRONT, BACK }
enum class ReactionLayout(val topCameraFraction: Float? = null) {
    SOURCE_PRIMARY,
    CAMERA_PRIMARY,
    CAMERA_TOP_HALF(0.5f),
    CAMERA_TOP_THIRD(1f / 3f),
}
enum class PointerStyle { FINGER, ARROW, MOUSE }
enum class CaptionStyle { CLEAN, BOXED, KARAOKE, IMPACT, MINIMAL }
enum class OutputAspect { ORIGINAL, PORTRAIT_9_16, LANDSCAPE_16_9, SQUARE }
enum class OutputResolution { HD_720, FULL_HD_1080 }

data class CameraTransform(
    val centerX: Float = 0.78f,
    val centerY: Float = 0.22f,
    val width: Float = 0.28f,
    val height: Float = 0.28f,
    val mirrored: Boolean = true,
)

data class SourceTransform(
    val scale: Float = 1f,
    val focusX: Float = 0.5f,
    val focusY: Float = 0.5f,
)

data class PointerMarker(
    val x: Float,
    val y: Float,
    val style: PointerStyle,
)

data class CaptionSettings(
    val enabled: Boolean = false,
    val style: CaptionStyle = CaptionStyle.CLEAN,
    val textColorArgb: Int = 0xFFFFFFFF.toInt(),
    val accentColorArgb: Int = 0xFFFFD54F.toInt(),
    val backgroundColorArgb: Int = 0xB3000000.toInt(),
    val textScale: Float = 1f,
    val verticalPosition: Float = 0.82f,
)

data class CaptionWord(
    val text: String,
    val startMs: Long,
    val endMs: Long,
)

data class CaptionCue(
    val id: String = UUID.randomUUID().toString(),
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val words: List<CaptionWord> = emptyList(),
)

data class EditClip(
    val id: String = UUID.randomUUID().toString(),
    val startNanos: Long,
    val endNanos: Long,
) {
    val durationNanos: Long get() = endNanos - startNanos
}

data class SourceMetadata(
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val hasAudio: Boolean,
    val mimeType: String,
)

data class ReactionProject(
    val id: String = UUID.randomUUID().toString(),
    val sourceUri: String,
    val localSourcePath: String,
    val metadata: SourceMetadata,
    val status: ProjectStatus = ProjectStatus.PREPARING,
    val outputAspect: OutputAspect = OutputAspect.ORIGINAL,
    val outputResolution: OutputResolution = OutputResolution.FULL_HD_1080,
    val cameraFacing: CameraFacing = CameraFacing.FRONT,
    val cameraShape: CameraShape = CameraShape.CIRCLE,
    val cameraTransform: CameraTransform = CameraTransform(),
    val sourceVolume: Float = 1f,
    val microphoneVolume: Float = 1f,
    val captionSettings: CaptionSettings = CaptionSettings(),
    val cameraVideoPath: String? = null,
    val microphoneAudioPath: String? = null,
    val outputUri: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = createdAtEpochMs,
    val exportProgress: Int = 0,
    val lastError: String? = null,
    val initialLayout: ReactionLayout = ReactionLayout.SOURCE_PRIMARY,
    val artwork: List<ReactionArtwork> = emptyList(),
)

data class ReactionSession(
    val projectId: String,
    val startedElapsedRealtimeNanos: Long,
    val finishedElapsedRealtimeNanos: Long? = null,
)
