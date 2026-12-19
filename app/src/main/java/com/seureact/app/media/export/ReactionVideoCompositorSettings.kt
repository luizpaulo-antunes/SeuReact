package com.seureact.app.media.export

import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.OverlaySettings
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.effect.StaticOverlaySettings
import com.seureact.app.domain.model.OutputAspect
import com.seureact.app.domain.model.OutputResolution
import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.SourceTransform
import com.seureact.app.domain.timeline.RenderSegment
import kotlin.math.max
import kotlin.math.min

internal data class CameraOverlayScale(val x: Float, val y: Float)

internal data class ReactionOverlayLayout(
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val overlayAnchorX: Float = 0f,
    val overlayAnchorY: Float = 0f,
    val backgroundAnchorX: Float = 0f,
    val backgroundAnchorY: Float = 0f,
    val alpha: Float = 1f,
)

@UnstableApi
internal fun cameraOverlayScale(
    input: Size,
    output: Size,
    transform: com.seureact.app.domain.model.CameraTransform,
    shape: com.seureact.app.domain.model.CameraShape,
): CameraOverlayScale {
    val targetWidth = transform.width * output.width
    val targetHeight = when (shape) {
        com.seureact.app.domain.model.CameraShape.CIRCLE,
        com.seureact.app.domain.model.CameraShape.SQUARE -> targetWidth
        com.seureact.app.domain.model.CameraShape.ROUNDED_RECTANGLE -> targetWidth * 3f / 4f
    }
    return CameraOverlayScale(
        x = targetWidth / input.width * if (transform.mirrored) -1f else 1f,
        y = targetHeight / input.height,
    )
}

@UnstableApi
internal fun sourceOverlayScale(input: Size, output: Size, transform: SourceTransform): Float =
    min(output.width.toFloat() / input.width, output.height.toFloat() / input.height) * transform.scale

@UnstableApi
internal fun fullScreenOverlayScale(input: Size, output: Size, mirrored: Boolean): CameraOverlayScale {
    val scale = max(output.width.toFloat() / input.width, output.height.toFloat() / input.height)
    return CameraOverlayScale(if (mirrored) -scale else scale, scale)
}

@UnstableApi
class ReactionVideoCompositorSettings(
    private val project: ReactionProject,
    private val segments: List<RenderSegment>,
    private val sourceDisplaySize: Size = Size(project.metadata.width, project.metadata.height),
    private val cameraInputSize: Size,
) : VideoCompositorSettings {
    private val outputSize = calculateOutputSize()
    internal val outputAspectRatio: Float get() = outputSize.width.toFloat() / outputSize.height

    override fun getOutputSize(inputSizes: List<Size>): Size {
        require(inputSizes.size == ReactionVideoLayerOrder.compositionOrder.size) {
            "A composição requer as camadas de câmera e vídeo original"
        }
        return outputSize
    }

    private fun calculateOutputSize(): Size {
        val longEdge = if (project.outputResolution == OutputResolution.FULL_HD_1080) 1920 else 1280
        return when (project.outputAspect) {
            OutputAspect.PORTRAIT_9_16 -> Size(longEdge * 9 / 16, longEdge)
            OutputAspect.LANDSCAPE_16_9 -> Size(longEdge, longEdge * 9 / 16)
            OutputAspect.SQUARE -> Size(if (longEdge == 1920) 1080 else 720, if (longEdge == 1920) 1080 else 720)
            OutputAspect.ORIGINAL -> {
                val scale = longEdge.toFloat() / maxOf(sourceDisplaySize.width, sourceDisplaySize.height)
                Size(even(sourceDisplaySize.width * scale), even(sourceDisplaySize.height * scale))
            }
        }
    }

    override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): OverlaySettings {
        val layout = overlayLayoutAt(inputId, presentationTimeUs)
        return StaticOverlaySettings.Builder()
            .setScale(layout.scaleX, layout.scaleY)
            .setOverlayFrameAnchor(layout.overlayAnchorX, layout.overlayAnchorY)
            .setBackgroundFrameAnchor(layout.backgroundAnchorX, layout.backgroundAnchorY)
            .setAlphaScale(layout.alpha)
            .build()
    }

    internal fun overlayLayoutAt(inputId: Int, presentationTimeUs: Long): ReactionOverlayLayout {
        val timeNanos = presentationTimeUs * 1_000L
        val segment = segments.firstOrNull { timeNanos in it.finalStartNanos until it.finalEndNanos }
        val layout = segment?.reactionLayout ?: ReactionLayout.SOURCE_PRIMARY
        val layer = ReactionVideoLayerOrder.layerForInputId(inputId) ?: return ReactionOverlayLayout()
        if (layout.topCameraFraction != null) {
            val panel = layer.stackedPanel(layout) ?: return ReactionOverlayLayout(alpha = 0f)
            val isCamera = layer == ReactionVideoLayer.CAMERA_FOREGROUND
            val input = if (isCamera) cameraInputSize else sourceDisplaySize
            val mirrored = isCamera && (segment?.cameraTransform ?: project.cameraTransform).mirrored
            return ReactionOverlayLayout(
                scaleX = outputSize.width.toFloat() / input.width * if (mirrored) -1f else 1f,
                scaleY = outputSize.height * panel.heightFraction / input.height,
                backgroundAnchorY = panel.centerY,
            )
        }
        val cameraIsPrimary = layout == ReactionLayout.CAMERA_PRIMARY
        return when (layer) {
            ReactionVideoLayer.CAMERA_FOREGROUND -> {
                val transform = segment?.cameraTransform ?: project.cameraTransform
                val scale = cameraScaleAt(presentationTimeUs)
                ReactionOverlayLayout(
                    scaleX = scale.x,
                    scaleY = scale.y,
                    backgroundAnchorX = transform.centerX * 2f - 1f,
                    backgroundAnchorY = 1f - transform.centerY * 2f,
                    alpha = if (cameraIsPrimary) 0f else 1f,
                )
            }
            ReactionVideoLayer.SOURCE -> {
                if (cameraIsPrimary) {
                    val transform = segment?.cameraTransform ?: project.cameraTransform
                    val shape = segment?.cameraShape ?: project.cameraShape
                    val scale = cameraOverlayScale(
                        sourceDisplaySize,
                        outputSize,
                        transform.copy(mirrored = false),
                        shape,
                    )
                    ReactionOverlayLayout(
                        scaleX = scale.x,
                        scaleY = scale.y,
                        backgroundAnchorX = transform.centerX * 2f - 1f,
                        backgroundAnchorY = 1f - transform.centerY * 2f,
                    )
                } else {
                    val transform = segment?.sourceTransform ?: SourceTransform()
                    val anchorX = transform.focusX * 2f - 1f
                    val anchorY = 1f - transform.focusY * 2f
                    val scale = sourceOverlayScale(sourceDisplaySize, outputSize, transform)
                    ReactionOverlayLayout(
                        scaleX = scale,
                        scaleY = scale,
                        overlayAnchorX = anchorX,
                        overlayAnchorY = anchorY,
                        backgroundAnchorX = anchorX,
                        backgroundAnchorY = anchorY,
                    )
                }
            }
            ReactionVideoLayer.CAMERA_BACKGROUND -> {
                val transform = segment?.cameraTransform ?: project.cameraTransform
                val scale = fullScreenOverlayScale(cameraInputSize, outputSize, transform.mirrored)
                ReactionOverlayLayout(
                    scaleX = scale.x,
                    scaleY = scale.y,
                    alpha = if (cameraIsPrimary) 1f else 0f,
                )
            }
        }
    }

    internal fun cameraScaleAt(presentationTimeUs: Long): CameraOverlayScale {
        val timeNanos = presentationTimeUs * 1_000L
        val segment = segments.firstOrNull { timeNanos in it.finalStartNanos until it.finalEndNanos }
        return cameraOverlayScale(
            cameraInputSize,
            outputSize,
            segment?.cameraTransform ?: project.cameraTransform,
            segment?.cameraShape ?: project.cameraShape,
        )
    }

    private fun even(value: Float): Int = (value.toInt().coerceAtLeast(2) / 2) * 2
}
