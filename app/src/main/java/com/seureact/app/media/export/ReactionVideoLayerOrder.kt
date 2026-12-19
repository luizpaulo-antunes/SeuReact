package com.seureact.app.media.export

import com.seureact.app.domain.model.ReactionLayout

internal enum class ReactionVideoLayer { CAMERA_FOREGROUND, SOURCE, CAMERA_BACKGROUND }

internal data class StackedPanel(val heightFraction: Float, val centerY: Float)

internal fun ReactionVideoLayer.stackedPanel(layout: ReactionLayout): StackedPanel? {
    val top = layout.topCameraFraction ?: return null
    // Media3 uses normalized coordinates with +1 at the top of the output.
    return when (this) {
        ReactionVideoLayer.CAMERA_FOREGROUND -> StackedPanel(heightFraction = top, centerY = 1f - top)
        ReactionVideoLayer.SOURCE -> StackedPanel(heightFraction = 1f - top, centerY = -top)
        ReactionVideoLayer.CAMERA_BACKGROUND -> null
    }
}

internal object ReactionVideoLayerOrder {
    val compositionOrder = listOf(
        ReactionVideoLayer.CAMERA_FOREGROUND,
        ReactionVideoLayer.SOURCE,
        ReactionVideoLayer.CAMERA_BACKGROUND,
    )

    fun layerForInputId(inputId: Int): ReactionVideoLayer? = compositionOrder.getOrNull(inputId)
}
