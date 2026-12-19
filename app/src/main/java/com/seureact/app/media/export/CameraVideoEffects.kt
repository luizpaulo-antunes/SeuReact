package com.seureact.app.media.export

import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import com.seureact.app.domain.model.CameraOverlayGeometry
import com.seureact.app.domain.model.CameraShape
import com.seureact.app.domain.model.ReactionLayout

internal fun cameraCropAspectRatio(shape: CameraShape): Float = CameraOverlayGeometry.physicalAspectRatio(shape)

@UnstableApi
internal fun layoutVideoEffects(
    layout: ReactionLayout,
    shape: CameraShape,
    layer: ReactionVideoLayer,
    outputAspectRatio: Float,
): List<Effect> {
    layer.stackedPanel(layout)?.let { panel ->
        // Crop within the item's original texture. Keeping texture dimensions stable lets
        // Media3 switch layouts between adjacent items in the same sequence.
        return listOf(CameraMaskEffect(CameraShape.SQUARE, outputAspectRatio / panel.heightFraction))
    }
    val isThumbnail = (layer == ReactionVideoLayer.CAMERA_FOREGROUND && layout == ReactionLayout.SOURCE_PRIMARY) ||
        (layer == ReactionVideoLayer.SOURCE && layout == ReactionLayout.CAMERA_PRIMARY)
    return if (isThumbnail) listOf(CameraMaskEffect(shape)) else emptyList()
}
