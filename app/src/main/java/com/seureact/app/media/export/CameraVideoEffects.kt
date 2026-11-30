package com.seureact.app.media.export

import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import com.seureact.app.domain.model.CameraOverlayGeometry
import com.seureact.app.domain.model.CameraShape
import com.seureact.app.domain.model.ReactionLayout

internal fun cameraCropAspectRatio(shape: CameraShape): Float = CameraOverlayGeometry.physicalAspectRatio(shape)

@UnstableApi
internal fun cameraVideoEffects(shape: CameraShape): List<Effect> = listOf(CameraMaskEffect(shape))

@UnstableApi
internal fun sourceLayoutVideoEffects(layout: ReactionLayout, shape: CameraShape): List<Effect> =
    if (layout == ReactionLayout.CAMERA_PRIMARY) listOf(CameraMaskEffect(shape)) else emptyList()
