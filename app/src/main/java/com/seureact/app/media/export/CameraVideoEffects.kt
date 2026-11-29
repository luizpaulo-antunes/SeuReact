package com.seureact.app.media.export

import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import com.seureact.app.domain.model.CameraOverlayGeometry
import com.seureact.app.domain.model.CameraShape

internal fun cameraCropAspectRatio(shape: CameraShape): Float = CameraOverlayGeometry.physicalAspectRatio(shape)

@UnstableApi
internal fun cameraVideoEffects(shape: CameraShape): List<Effect> = listOf(CameraMaskEffect(shape))
