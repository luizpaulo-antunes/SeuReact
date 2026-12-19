package com.seureact.app.data

import com.seureact.app.data.local.ProjectEntity
import com.seureact.app.data.local.CaptionCueEntity
import com.seureact.app.data.local.EditClipEntity
import com.seureact.app.data.local.TimelineEventEntity
import com.seureact.app.domain.model.CameraFacing
import com.seureact.app.domain.model.CameraShape
import com.seureact.app.domain.model.CameraTransform
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionSettings
import com.seureact.app.domain.model.CaptionStyle
import com.seureact.app.domain.model.CaptionWord
import com.seureact.app.domain.model.EditClip
import com.seureact.app.domain.model.OutputAspect
import com.seureact.app.domain.model.OutputResolution
import com.seureact.app.domain.model.PointerMarker
import com.seureact.app.domain.model.PointerStyle
import com.seureact.app.domain.model.ProjectStatus
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.SourceMetadata
import com.seureact.app.domain.model.SourceTransform
import com.seureact.app.domain.model.TimelineEvent
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

fun ReactionProject.toEntity() = ProjectEntity(
    id = id,
    sourceUri = sourceUri,
    localSourcePath = localSourcePath,
    sourceName = metadata.displayName,
    sourceDurationMs = metadata.durationMs,
    sourceWidth = metadata.width,
    sourceHeight = metadata.height,
    sourceHasAudio = metadata.hasAudio,
    sourceMimeType = metadata.mimeType,
    status = status.name,
    outputAspect = outputAspect.name,
    outputResolution = outputResolution.name,
    cameraFacing = cameraFacing.name,
    cameraShape = cameraShape.name,
    cameraCenterX = cameraTransform.centerX,
    cameraCenterY = cameraTransform.centerY,
    cameraWidth = cameraTransform.width,
    cameraHeight = cameraTransform.height,
    cameraMirrored = cameraTransform.mirrored,
    sourceVolume = sourceVolume,
    microphoneVolume = microphoneVolume,
    cameraVideoPath = cameraVideoPath,
    microphoneAudioPath = microphoneAudioPath,
    outputUri = outputUri,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    exportProgress = exportProgress,
    lastError = lastError,
    captionsEnabled = captionSettings.enabled,
    captionStyle = captionSettings.style.name,
    captionTextColor = captionSettings.textColorArgb,
    captionAccentColor = captionSettings.accentColorArgb,
    captionBackgroundColor = captionSettings.backgroundColorArgb,
    captionTextScale = captionSettings.textScale,
    captionVerticalPosition = captionSettings.verticalPosition,
    initialLayout = initialLayout.name,
    artworkJson = encodeArtwork(artwork),
)

fun ProjectEntity.toDomain() = ReactionProject(
    id = id,
    sourceUri = sourceUri,
    localSourcePath = localSourcePath,
    metadata = SourceMetadata(sourceName, sourceDurationMs, sourceWidth, sourceHeight, sourceHasAudio, sourceMimeType),
    status = ProjectStatus.valueOf(status),
    initialLayout = ReactionLayout.valueOf(initialLayout),
    artwork = decodeArtwork(artworkJson),
    outputAspect = OutputAspect.valueOf(outputAspect),
    outputResolution = OutputResolution.valueOf(outputResolution),
    cameraFacing = CameraFacing.valueOf(cameraFacing),
    cameraShape = CameraShape.valueOf(cameraShape),
    cameraTransform = CameraTransform(cameraCenterX, cameraCenterY, cameraWidth, cameraHeight, cameraMirrored),
    sourceVolume = sourceVolume,
    microphoneVolume = microphoneVolume,
    captionSettings = CaptionSettings(
        enabled = captionsEnabled,
        style = CaptionStyle.valueOf(captionStyle),
        textColorArgb = captionTextColor,
        accentColorArgb = captionAccentColor,
        backgroundColorArgb = captionBackgroundColor,
        textScale = captionTextScale,
        verticalPosition = captionVerticalPosition,
    ),
    cameraVideoPath = cameraVideoPath,
    microphoneAudioPath = microphoneAudioPath,
    outputUri = outputUri,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    exportProgress = exportProgress,
    lastError = lastError,
)

fun CaptionCue.toEntity(projectId: String) = CaptionCueEntity(
    id = id,
    projectId = projectId,
    startMs = startMs,
    endMs = endMs,
    text = text,
    encodedWords = words.joinToString("|") { word ->
        "${word.startMs}:${word.endMs}:${URLEncoder.encode(word.text, StandardCharsets.UTF_8.name())}"
    },
)

fun CaptionCueEntity.toDomain() = CaptionCue(
    id = id,
    startMs = startMs,
    endMs = endMs,
    text = text,
    words = encodedWords.split('|').mapNotNull { encoded ->
        if (encoded.isBlank()) return@mapNotNull null
        val parts = encoded.split(':', limit = 3)
        if (parts.size != 3) return@mapNotNull null
        CaptionWord(
            text = URLDecoder.decode(parts[2], StandardCharsets.UTF_8.name()),
            startMs = parts[0].toLongOrNull() ?: return@mapNotNull null,
            endMs = parts[1].toLongOrNull() ?: return@mapNotNull null,
        )
    },
)

fun EditClip.toEntity(projectId: String, ordinal: Int) = EditClipEntity(
    id = id,
    projectId = projectId,
    ordinal = ordinal,
    startNanos = startNanos,
    endNanos = endNanos,
)

fun EditClipEntity.toDomain() = EditClip(
    id = id,
    startNanos = startNanos,
    endNanos = endNanos,
)

fun TimelineEvent.toEntity(projectId: String): TimelineEventEntity = when (this) {
    is TimelineEvent.SessionStarted -> TimelineEventEntity(
        projectId = projectId, type = "SESSION_STARTED", finalTimeNanos = finalTimeNanos,
        sourcePositionMs = sourcePositionMs, booleanValue = sourcePlaying,
        floatValue = sourceVolume, secondaryFloatValue = microphoneVolume,
        centerX = cameraTransform.centerX, centerY = cameraTransform.centerY,
        width = cameraTransform.width, height = cameraTransform.height,
        mirrored = cameraTransform.mirrored, cameraShape = cameraShape.name, cameraFacing = cameraFacing.name,
        stringValue = reactionLayout.name,
    )
    is TimelineEvent.SourcePlay -> base(projectId, "SOURCE_PLAY")
    is TimelineEvent.SourcePause -> base(projectId, "SOURCE_PAUSE")
    is TimelineEvent.SourceSeek -> base(projectId, "SOURCE_SEEK")
    is TimelineEvent.SourceVolumeChanged -> base(projectId, "SOURCE_VOLUME", floatValue = volume)
    is TimelineEvent.SourceMuted -> base(projectId, "SOURCE_MUTED", booleanValue = muted)
    is TimelineEvent.MicrophoneVolumeChanged -> base(projectId, "MICROPHONE_VOLUME", floatValue = volume)
    is TimelineEvent.CameraTransformChanged -> base(
        projectId, "CAMERA_TRANSFORM", centerX = transform.centerX, centerY = transform.centerY,
        width = transform.width, height = transform.height, mirrored = transform.mirrored,
    )
    is TimelineEvent.CameraShapeChanged -> base(projectId, "CAMERA_SHAPE", cameraShape = shape.name)
    is TimelineEvent.CameraSwitched -> base(projectId, "CAMERA_SWITCHED", cameraFacing = facing.name)
    is TimelineEvent.ReactionLayoutChanged -> base(
        projectId, "REACTION_LAYOUT_CHANGED", stringValue = layout.name,
    )
    is TimelineEvent.SourceTransformChanged -> base(
        projectId, "SOURCE_TRANSFORM", floatValue = transform.scale,
        centerX = transform.focusX, centerY = transform.focusY,
    )
    is TimelineEvent.PointerPlaced -> base(
        projectId, "POINTER_PLACED", centerX = marker.x, centerY = marker.y,
        stringValue = marker.style.name,
    )
    is TimelineEvent.PointerCleared -> base(projectId, "POINTER_CLEARED")
    is TimelineEvent.SessionFinished -> base(projectId, "SESSION_FINISHED")
}

private fun TimelineEvent.base(
    projectId: String,
    type: String,
    booleanValue: Boolean? = null,
    floatValue: Float? = null,
    centerX: Float? = null,
    centerY: Float? = null,
    width: Float? = null,
    height: Float? = null,
    mirrored: Boolean? = null,
    cameraShape: String? = null,
    cameraFacing: String? = null,
    stringValue: String? = null,
) = TimelineEventEntity(
    projectId = projectId, type = type, finalTimeNanos = finalTimeNanos,
    sourcePositionMs = sourcePositionMs, booleanValue = booleanValue, floatValue = floatValue,
    centerX = centerX, centerY = centerY, width = width, height = height, mirrored = mirrored,
    cameraShape = cameraShape, cameraFacing = cameraFacing, stringValue = stringValue,
)

fun TimelineEventEntity.toDomain(): TimelineEvent = when (type) {
    "SESSION_STARTED" -> TimelineEvent.SessionStarted(
        finalTimeNanos, sourcePositionMs, booleanValue ?: true, floatValue ?: 1f,
        secondaryFloatValue ?: 1f, transform(), CameraShape.valueOf(cameraShape!!),
        CameraFacing.valueOf(cameraFacing!!),
        reactionLayout = ReactionLayout.valueOf(stringValue ?: ReactionLayout.SOURCE_PRIMARY.name),
    )
    "SOURCE_PLAY" -> TimelineEvent.SourcePlay(finalTimeNanos, sourcePositionMs)
    "SOURCE_PAUSE" -> TimelineEvent.SourcePause(finalTimeNanos, sourcePositionMs)
    "SOURCE_SEEK" -> TimelineEvent.SourceSeek(finalTimeNanos, sourcePositionMs)
    "SOURCE_VOLUME" -> TimelineEvent.SourceVolumeChanged(finalTimeNanos, sourcePositionMs, floatValue!!)
    "SOURCE_MUTED" -> TimelineEvent.SourceMuted(finalTimeNanos, sourcePositionMs, booleanValue!!)
    "MICROPHONE_VOLUME" -> TimelineEvent.MicrophoneVolumeChanged(finalTimeNanos, sourcePositionMs, floatValue!!)
    "CAMERA_TRANSFORM" -> TimelineEvent.CameraTransformChanged(finalTimeNanos, sourcePositionMs, transform())
    "CAMERA_SHAPE" -> TimelineEvent.CameraShapeChanged(finalTimeNanos, sourcePositionMs, CameraShape.valueOf(cameraShape!!))
    "CAMERA_SWITCHED" -> TimelineEvent.CameraSwitched(finalTimeNanos, sourcePositionMs, CameraFacing.valueOf(cameraFacing!!))
    "REACTION_LAYOUT_CHANGED" -> TimelineEvent.ReactionLayoutChanged(
        finalTimeNanos,
        sourcePositionMs,
        ReactionLayout.valueOf(stringValue ?: ReactionLayout.SOURCE_PRIMARY.name),
    )
    "SOURCE_TRANSFORM" -> TimelineEvent.SourceTransformChanged(
        finalTimeNanos, sourcePositionMs, SourceTransform(floatValue ?: 1f, centerX ?: 0.5f, centerY ?: 0.5f),
    )
    "POINTER_PLACED" -> TimelineEvent.PointerPlaced(
        finalTimeNanos, sourcePositionMs,
        PointerMarker(centerX ?: 0.5f, centerY ?: 0.5f, PointerStyle.valueOf(stringValue ?: PointerStyle.FINGER.name)),
    )
    "POINTER_CLEARED" -> TimelineEvent.PointerCleared(finalTimeNanos, sourcePositionMs)
    "SESSION_FINISHED" -> TimelineEvent.SessionFinished(finalTimeNanos, sourcePositionMs)
    else -> error("Tipo de evento desconhecido: $type")
}

private fun TimelineEventEntity.transform() = CameraTransform(
    centerX ?: 0.78f, centerY ?: 0.22f, width ?: 0.28f, height ?: 0.28f, mirrored ?: true,
)
