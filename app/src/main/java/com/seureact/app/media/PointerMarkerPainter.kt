package com.seureact.app.media

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RadialGradient
import android.graphics.Shader
import com.seureact.app.domain.model.PointerMarkerAnimationFrame
import com.seureact.app.domain.model.PointerStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class PointerMarkerPainter {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val visiblePath = Path()
    private val pathMeasure = PathMeasure()

    fun draw(
        canvas: Canvas,
        style: PointerStyle,
        targetX: Float,
        targetY: Float,
        size: Float,
        frame: PointerMarkerAnimationFrame,
        directionX: Float = 1f,
        directionY: Float = 1f,
    ) {
        if (frame.iconAlpha <= 0f && frame.primaryRingAlpha <= 0f && frame.secondaryRingAlpha <= 0f) return
        when (style) {
            PointerStyle.FINGER -> drawTouch(canvas, targetX, targetY, size, frame, directionY)
            PointerStyle.ARROW -> drawArrow(canvas, targetX, targetY, size, frame, directionX, directionY)
            PointerStyle.MOUSE -> drawClick(canvas, targetX, targetY, size, frame)
        }
    }

    private fun drawTouch(
        canvas: Canvas,
        targetX: Float,
        targetY: Float,
        size: Float,
        frame: PointerMarkerAnimationFrame,
        directionY: Float,
    ) {
        drawGlow(canvas, targetX, targetY, size * 0.34f, frame.primaryRingAlpha * 0.7f)
        drawRing(canvas, targetX, targetY, size, frame.primaryRingRadiusFactor, frame.primaryRingAlpha)
        drawRing(canvas, targetX, targetY, size, frame.secondaryRingRadiusFactor, frame.secondaryRingAlpha * 0.65f)

        val arrival = easeOutCubic(segment(frame.progress, 0f, 0.28f))
        val press = pulse(frame.progress, 0.27f, 0.48f)
        val alpha = frame.iconAlpha
        val offsetY = size * (0.18f * (1f - arrival) + 0.045f * (1f - press)) * directionY
        val scale = frame.iconScale * (0.94f + press * 0.06f)
        canvas.save()
        canvas.translate(targetX, targetY + offsetY)
        canvas.scale(scale, scale * directionY)
        canvas.rotate(-12f)
        path.reset()
        path.moveTo(-size * 0.14f, size * 0.02f)
        path.cubicTo(-size * 0.14f, -size * 0.12f, size * 0.14f, -size * 0.12f, size * 0.14f, size * 0.02f)
        path.lineTo(size * 0.19f, size * 0.53f)
        path.cubicTo(size * 0.20f, size * 0.69f, -size * 0.20f, size * 0.69f, -size * 0.19f, size * 0.53f)
        path.close()
        paint.shader = null
        paint.maskFilter = BlurMaskFilter(size * 0.055f, BlurMaskFilter.Blur.NORMAL)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = size * 0.17f
        paint.color = withAlpha(BLUE, alpha * 0.32f)
        canvas.drawPath(path, paint)
        paint.maskFilter = null
        paint.strokeWidth = size * 0.115f
        paint.color = withAlpha(BLUE, alpha)
        canvas.drawPath(path, paint)
        paint.strokeWidth = size * 0.052f
        paint.color = withAlpha(Color.WHITE, alpha)
        canvas.drawPath(path, paint)
        canvas.restore()

        if (press > 0f) {
            paint.style = Paint.Style.FILL
            paint.color = withAlpha(Color.WHITE, press * alpha * 0.85f)
            canvas.drawOval(
                targetX - size * (0.11f + press * 0.05f),
                targetY - size * 0.045f,
                targetX + size * (0.11f + press * 0.05f),
                targetY + size * 0.045f,
                paint,
            )
        }
    }

    private fun drawArrow(
        canvas: Canvas,
        targetX: Float,
        targetY: Float,
        size: Float,
        frame: PointerMarkerAnimationFrame,
        directionX: Float,
        directionY: Float,
    ) {
        val drawProgress = easeOutCubic(segment(frame.progress, 0.02f, 0.42f))
        val alpha = frame.iconAlpha
        drawGlow(canvas, targetX, targetY, size * 0.28f, frame.primaryRingAlpha * 0.62f)
        drawRing(canvas, targetX, targetY, size, frame.primaryRingRadiusFactor, frame.primaryRingAlpha * 0.72f)
        canvas.save()
        canvas.translate(targetX, targetY)
        canvas.scale(directionX, directionY)
        path.reset()
        path.moveTo(-size * 0.76f, size * 0.64f)
        path.cubicTo(-size * 0.59f, size * 0.45f, -size * 0.34f, size * 0.13f, 0f, 0f)
        pathMeasure.setPath(path, false)
        visiblePath.reset()
        pathMeasure.getSegment(0f, pathMeasure.length * drawProgress, visiblePath, true)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.maskFilter = BlurMaskFilter(size * 0.06f, BlurMaskFilter.Blur.NORMAL)
        paint.strokeWidth = size * 0.18f
        paint.color = withAlpha(BLUE, alpha * 0.38f)
        canvas.drawPath(visiblePath, paint)
        paint.maskFilter = null
        paint.strokeWidth = size * 0.115f
        paint.color = withAlpha(BLUE, alpha)
        canvas.drawPath(visiblePath, paint)
        paint.strokeWidth = size * 0.045f
        paint.color = withAlpha(Color.WHITE, alpha)
        canvas.drawPath(visiblePath, paint)
        if (drawProgress > 0.72f) {
            val headAlpha = alpha * segment(drawProgress, 0.72f, 1f)
            path.reset()
            path.moveTo(-size * 0.28f, -size * 0.015f)
            path.lineTo(0f, 0f)
            path.lineTo(-size * 0.045f, size * 0.275f)
            paint.strokeWidth = size * 0.115f
            paint.color = withAlpha(BLUE, headAlpha)
            canvas.drawPath(path, paint)
            paint.strokeWidth = size * 0.045f
            paint.color = withAlpha(Color.WHITE, headAlpha)
            canvas.drawPath(path, paint)
        }
        canvas.restore()
    }

    private fun drawClick(
        canvas: Canvas,
        targetX: Float,
        targetY: Float,
        size: Float,
        frame: PointerMarkerAnimationFrame,
    ) {
        drawGlow(canvas, targetX, targetY, size * 0.52f, frame.iconAlpha * 0.72f)
        drawRing(canvas, targetX, targetY, size, frame.primaryRingRadiusFactor, frame.primaryRingAlpha)
        drawRing(canvas, targetX, targetY, size, frame.secondaryRingRadiusFactor, frame.secondaryRingAlpha * 0.72f)
        val click = pulse(frame.progress, 0.20f, 0.44f)
        val coreRadius = size * (0.095f + 0.035f * (1f - click)) * frame.iconScale
        paint.shader = null
        paint.maskFilter = BlurMaskFilter(size * 0.045f, BlurMaskFilter.Blur.NORMAL)
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(BLUE, frame.iconAlpha * 0.62f)
        canvas.drawCircle(targetX, targetY, coreRadius * 1.8f, paint)
        paint.maskFilter = null
        paint.color = withAlpha(BLUE, frame.iconAlpha)
        canvas.drawCircle(targetX, targetY, coreRadius, paint)
        paint.color = withAlpha(Color.WHITE, frame.iconAlpha)
        canvas.drawCircle(targetX, targetY, coreRadius * 0.38f, paint)
        if (frame.burstAlpha <= 0f) return
        val rotation = frame.progress * PI.toFloat() * 0.35f
        val innerRadius = size * (frame.burstRadiusFactor + 0.08f)
        val outerRadius = innerRadius + size * 0.12f
        repeat(8) { index ->
            val angle = index * PI.toFloat() / 4f + rotation
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = size * 0.045f
            paint.color = withAlpha(if (index % 2 == 0) Color.WHITE else CYAN, frame.burstAlpha)
            canvas.drawLine(
                targetX + cos(angle) * innerRadius,
                targetY + sin(angle) * innerRadius,
                targetX + cos(angle) * outerRadius,
                targetY + sin(angle) * outerRadius,
                paint,
            )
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
        if (alpha <= 0f || radiusFactor <= 0f) return
        paint.shader = null
        paint.maskFilter = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = size * 0.065f
        paint.color = withAlpha(Color.WHITE, alpha * 0.82f)
        canvas.drawCircle(x, y, size * radiusFactor, paint)
        paint.strokeWidth = size * 0.026f
        paint.color = withAlpha(CYAN, alpha)
        canvas.drawCircle(x, y, size * radiusFactor, paint)
    }

    private fun drawGlow(canvas: Canvas, x: Float, y: Float, radius: Float, alpha: Float) {
        if (alpha <= 0f) return
        paint.maskFilter = null
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            x,
            y,
            radius,
            intArrayOf(withAlpha(BLUE, alpha * 0.52f), withAlpha(BLUE, 0f)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(x, y, radius, paint)
        paint.shader = null
    }

    private fun withAlpha(color: Int, alpha: Float): Int = Color.argb(
        (alpha.coerceIn(0f, 1f) * 255f).roundToInt(),
        Color.red(color),
        Color.green(color),
        Color.blue(color),
    )

    private fun pulse(value: Float, start: Float, end: Float): Float {
        val middle = (start + end) / 2f
        return if (value <= middle) {
            smoothStep(segment(value, start, middle))
        } else {
            1f - smoothStep(segment(value, middle, end))
        }
    }

    private fun segment(value: Float, start: Float, end: Float): Float =
        ((value - start) / (end - start)).coerceIn(0f, 1f)

    private fun smoothStep(value: Float): Float = value * value * (3f - 2f * value)

    private fun easeOutCubic(value: Float): Float = 1f - (1f - value) * (1f - value) * (1f - value)

    private companion object {
        val BLUE: Int = Color.rgb(64, 105, 255)
        val CYAN: Int = Color.rgb(105, 226, 255)
    }
}
