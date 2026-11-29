package com.seureact.app.media.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.CanvasOverlay
import com.seureact.app.domain.model.PointerMarker
import com.seureact.app.domain.model.PointerMarkerAnimation
import com.seureact.app.domain.model.PointerMarkerAnimationFrame
import com.seureact.app.domain.model.PointerMarkerLayout
import com.seureact.app.media.PointerMarkerVisuals
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@UnstableApi
internal class PointerCanvasOverlay(
    context: Context,
    private val marker: PointerMarker,
    private val initialElapsedUs: Long,
) : CanvasOverlay(true) {
    private val drawable = checkNotNull(ContextCompat.getDrawable(context, PointerMarkerVisuals.drawable(marker.style))).mutate()
    private val bluePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(37, 99, 235)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val whitePaint = Paint(bluePaint).apply { color = Color.WHITE }
    private var firstPresentationTimeUs: Long? = null

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        val segmentStartUs = firstPresentationTimeUs ?: presentationTimeUs.also { firstPresentationTimeUs = it }
        val elapsedMs = (initialElapsedUs + presentationTimeUs - segmentStartUs).coerceAtLeast(0L) / 1_000L
        val frame = PointerMarkerAnimation.frame(marker.style, elapsedMs)
        val x = marker.x * canvas.width
        val y = marker.y * canvas.height
        val size = (minOf(canvas.width, canvas.height) * 0.13f).coerceIn(64f, 180f)
        drawEmphasis(canvas, x, y, size, frame)
        val placement = PointerMarkerLayout.place(marker, canvas.width.toFloat(), canvas.height.toFloat(), size)
        val offsetX = size * frame.iconOffsetXFactor * placement.scaleX
        val offsetY = size * frame.iconOffsetYFactor * placement.scaleY
        val animatedX = x + offsetX
        val animatedY = y + offsetY
        drawable.bounds = Rect(
            (placement.left + offsetX).roundToInt(),
            (placement.top + offsetY).roundToInt(),
            (placement.right + offsetX).roundToInt(),
            (placement.bottom + offsetY).roundToInt(),
        )
        drawable.alpha = (frame.iconAlpha * 255f).roundToInt().coerceIn(0, 255)
        canvas.save()
        try {
            canvas.rotate(
                frame.iconRotationDegrees * placement.scaleX * placement.scaleY,
                animatedX,
                animatedY,
            )
            canvas.scale(
                placement.scaleX * frame.iconScale,
                placement.scaleY * frame.iconScale,
                animatedX,
                animatedY,
            )
            drawable.draw(canvas)
        } finally {
            canvas.restore()
        }
    }

    private fun drawEmphasis(
        canvas: Canvas,
        x: Float,
        y: Float,
        size: Float,
        frame: PointerMarkerAnimationFrame,
    ) {
        drawRing(canvas, x, y, size, frame.primaryRingRadiusFactor, frame.primaryRingAlpha)
        drawRing(canvas, x, y, size, frame.secondaryRingRadiusFactor, frame.secondaryRingAlpha)
        if (frame.burstAlpha <= 0f) return
        val innerRadius = size * (frame.burstRadiusFactor + 0.03f)
        val outerRadius = innerRadius + size * 0.11f
        repeat(8) { index ->
            val angle = index * PI.toFloat() / 4f
            val startX = x + cos(angle) * innerRadius
            val startY = y + sin(angle) * innerRadius
            val endX = x + cos(angle) * outerRadius
            val endY = y + sin(angle) * outerRadius
            whitePaint.strokeWidth = size * 0.065f
            whitePaint.alpha = (frame.burstAlpha * 230f).roundToInt().coerceIn(0, 255)
            canvas.drawLine(startX, startY, endX, endY, whitePaint)
            bluePaint.strokeWidth = size * 0.032f
            bluePaint.alpha = (frame.burstAlpha * 255f).roundToInt().coerceIn(0, 255)
            canvas.drawLine(startX, startY, endX, endY, bluePaint)
        }
    }

    private fun drawRing(
        canvas: Canvas,
        x: Float,
        y: Float,
        size: Float,
        radiusFactor: Float,
        alpha: Float,
    ) {
        if (alpha <= 0f) return
        val radius = size * radiusFactor
        whitePaint.strokeWidth = size * 0.07f
        whitePaint.alpha = (alpha * 217f).roundToInt().coerceIn(0, 255)
        canvas.drawCircle(x, y, radius, whitePaint)
        bluePaint.strokeWidth = size * 0.035f
        bluePaint.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
        canvas.drawCircle(x, y, radius, bluePaint)
    }
}
