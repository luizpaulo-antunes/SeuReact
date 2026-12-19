package com.seureact.app.media.export

import android.graphics.Canvas
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.CanvasOverlay
import com.seureact.app.domain.model.CameraOverlayGeometry
import com.seureact.app.domain.model.PointerMarker
import com.seureact.app.domain.model.PointerMarkerAnimation
import com.seureact.app.domain.model.PointerMarkerLayout
import com.seureact.app.media.PointerMarkerPainter

@UnstableApi
internal class PointerCanvasOverlay(
    private val marker: PointerMarker,
    private val initialElapsedUs: Long,
    private val cropAspect: Float? = null,
) : CanvasOverlay(true) {
    private val painter = PointerMarkerPainter()
    private var firstPresentationTimeUs: Long? = null

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        val segmentStartUs = firstPresentationTimeUs ?: presentationTimeUs.also { firstPresentationTimeUs = it }
        val elapsedMs = (initialElapsedUs + presentationTimeUs - segmentStartUs).coerceAtLeast(0L) / 1_000L
        val frame = PointerMarkerAnimation.frame(marker.style, elapsedMs)
        val crop = cropAspect?.let { CameraOverlayGeometry.centerCropScale(canvas.width.toFloat() / canvas.height, it) }
        val x = (0.5f + (marker.x - 0.5f) * (crop?.x ?: 1f)) * canvas.width
        val y = (0.5f + (marker.y - 0.5f) * (crop?.y ?: 1f)) * canvas.height
        val size = (minOf(canvas.width, canvas.height) * 0.13f).coerceIn(64f, 180f)
        val placement = PointerMarkerLayout.place(marker, canvas.width.toFloat(), canvas.height.toFloat(), size)
        painter.draw(
            canvas = canvas,
            style = marker.style,
            targetX = x,
            targetY = y,
            size = size,
            frame = frame,
            directionX = placement.scaleX,
            directionY = if (marker.y > 0.62f) -1f else placement.scaleY,
        )
    }
}
