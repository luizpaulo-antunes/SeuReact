package com.seureact.app.media.export

internal enum class ReactionVideoLayer { CAMERA_FOREGROUND, SOURCE, CAMERA_BACKGROUND }

internal object ReactionVideoLayerOrder {
    val compositionOrder = listOf(
        ReactionVideoLayer.CAMERA_FOREGROUND,
        ReactionVideoLayer.SOURCE,
        ReactionVideoLayer.CAMERA_BACKGROUND,
    )

    fun layerForInputId(inputId: Int): ReactionVideoLayer? = compositionOrder.getOrNull(inputId)
}
