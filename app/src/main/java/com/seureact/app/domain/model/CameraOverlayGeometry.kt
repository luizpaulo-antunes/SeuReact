package com.seureact.app.domain.model

data class NormalizedOverlaySize(val width: Float, val height: Float)
data class NormalizedCropScale(val x: Float, val y: Float)

object CameraOverlayGeometry {
    fun normalizedSize(
        transform: CameraTransform,
        shape: CameraShape,
        outputAspectRatio: Float,
    ): NormalizedOverlaySize {
        val physicalAspectRatio = physicalAspectRatio(shape)
        return NormalizedOverlaySize(
            width = transform.width,
            height = transform.width * outputAspectRatio / physicalAspectRatio,
        )
    }

    fun physicalAspectRatio(shape: CameraShape): Float = when (shape) {
        CameraShape.CIRCLE, CameraShape.SQUARE -> 1f
        CameraShape.ROUNDED_RECTANGLE -> 4f / 3f
    }

    fun centerCropScale(
        inputAspectRatio: Float,
        shape: CameraShape,
    ): NormalizedCropScale = centerCropScale(inputAspectRatio, physicalAspectRatio(shape))

    fun centerCropScale(inputAspectRatio: Float, targetAspectRatio: Float): NormalizedCropScale {
        val safeInputAspectRatio = inputAspectRatio.coerceAtLeast(0.0001f)
        return if (safeInputAspectRatio > targetAspectRatio) {
            NormalizedCropScale(targetAspectRatio / safeInputAspectRatio, 1f)
        } else {
            NormalizedCropScale(1f, safeInputAspectRatio / targetAspectRatio)
        }
    }

    fun constrain(
        transform: CameraTransform,
        shape: CameraShape,
        outputAspectRatio: Float,
    ): CameraTransform {
        val width = transform.width.coerceIn(0.18f, 0.6f)
        val size = normalizedSize(transform.copy(width = width), shape, outputAspectRatio)
        val maximumHeight = size.height.coerceAtMost(0.92f)
        val adjustedWidth = if (size.height > maximumHeight) width * maximumHeight / size.height else width
        val adjustedSize = normalizedSize(transform.copy(width = adjustedWidth), shape, outputAspectRatio)
        return transform.copy(
            centerX = transform.centerX.coerceIn(adjustedWidth / 2f, 1f - adjustedWidth / 2f),
            centerY = transform.centerY.coerceIn(adjustedSize.height / 2f, 1f - adjustedSize.height / 2f),
            width = adjustedWidth,
            height = adjustedSize.height,
        )
    }

    fun outputAspectRatio(project: ReactionProject): Float = when (project.outputAspect) {
        OutputAspect.ORIGINAL -> project.metadata.width.toFloat() / project.metadata.height.coerceAtLeast(1)
        OutputAspect.PORTRAIT_9_16 -> 9f / 16f
        OutputAspect.LANDSCAPE_16_9 -> 16f / 9f
        OutputAspect.SQUARE -> 1f
    }

    fun usesLandscapeCanvas(project: ReactionProject): Boolean = outputAspectRatio(project) > 1f
}
