package com.seureact.app.domain.model

data class PointerMarkerAnimationFrame(
    val progress: Float,
    val iconAlpha: Float,
    val iconScale: Float,
    val iconOffsetXFactor: Float,
    val iconOffsetYFactor: Float,
    val iconRotationDegrees: Float,
    val primaryRingRadiusFactor: Float,
    val primaryRingAlpha: Float,
    val secondaryRingRadiusFactor: Float,
    val secondaryRingAlpha: Float,
    val burstRadiusFactor: Float,
    val burstAlpha: Float,
)

object PointerMarkerAnimation {
    const val DURATION_MS = 1_200L

    fun frame(style: PointerStyle, elapsedMs: Long): PointerMarkerAnimationFrame {
        val progress = (elapsedMs.toFloat() / DURATION_MS).coerceIn(0f, 1f)
        val iconAlpha = smoothStep(segment(progress, 0f, 0.08f)) *
            (1f - smoothStep(segment(progress, 0.72f, 1f)))
        val entranceScale = popScale(progress, when (style) {
            PointerStyle.FINGER -> 0.68f
            PointerStyle.ARROW -> 0.82f
            PointerStyle.MOUSE -> 0.58f
        })
        val primaryRing = ring(progress, if (style == PointerStyle.ARROW) 0.12f else 0.03f, 0.56f)
        val secondaryRing = when (style) {
            PointerStyle.ARROW -> RingFrame(0f, 0f)
            PointerStyle.FINGER, PointerStyle.MOUSE -> ring(progress, 0.15f, 0.72f)
        }

        return when (style) {
            PointerStyle.FINGER -> {
                val pressScale = keyframed(
                    progress,
                    0.25f to 1f,
                    0.38f to 0.90f,
                    0.54f to 1.05f,
                    0.68f to 1f,
                )
                val pressOffset = keyframed(
                    progress,
                    0.25f to 0f,
                    0.38f to 0.045f,
                    0.58f to 0f,
                )
                PointerMarkerAnimationFrame(
                    progress = progress,
                    iconAlpha = iconAlpha,
                    iconScale = entranceScale * pressScale,
                    iconOffsetXFactor = 0f,
                    iconOffsetYFactor = pressOffset,
                    iconRotationDegrees = 0f,
                    primaryRingRadiusFactor = primaryRing.radius,
                    primaryRingAlpha = primaryRing.alpha,
                    secondaryRingRadiusFactor = secondaryRing.radius,
                    secondaryRingAlpha = secondaryRing.alpha,
                    burstRadiusFactor = 0f,
                    burstAlpha = 0f,
                )
            }
            PointerStyle.ARROW -> {
                val arrival = easeOutBack(segment(progress, 0f, 0.32f))
                PointerMarkerAnimationFrame(
                    progress = progress,
                    iconAlpha = iconAlpha,
                    iconScale = entranceScale,
                    iconOffsetXFactor = -0.22f * (1f - arrival),
                    iconOffsetYFactor = 0.22f * (1f - arrival),
                    iconRotationDegrees = -9f * (1f - easeOutCubic(segment(progress, 0f, 0.3f))),
                    primaryRingRadiusFactor = primaryRing.radius,
                    primaryRingAlpha = primaryRing.alpha,
                    secondaryRingRadiusFactor = 0f,
                    secondaryRingAlpha = 0f,
                    burstRadiusFactor = 0f,
                    burstAlpha = 0f,
                )
            }
            PointerStyle.MOUSE -> {
                val clickScale = keyframed(
                    progress,
                    0.24f to 1f,
                    0.34f to 0.88f,
                    0.48f to 1.08f,
                    0.62f to 1f,
                )
                val burst = ring(progress, 0.08f, 0.5f)
                PointerMarkerAnimationFrame(
                    progress = progress,
                    iconAlpha = iconAlpha,
                    iconScale = entranceScale * clickScale,
                    iconOffsetXFactor = 0f,
                    iconOffsetYFactor = 0f,
                    iconRotationDegrees = 0f,
                    primaryRingRadiusFactor = primaryRing.radius,
                    primaryRingAlpha = primaryRing.alpha,
                    secondaryRingRadiusFactor = secondaryRing.radius,
                    secondaryRingAlpha = secondaryRing.alpha,
                    burstRadiusFactor = burst.radius,
                    burstAlpha = burst.alpha,
                )
            }
        }
    }

    private fun popScale(progress: Float, initialScale: Float): Float = when {
        progress < 0.14f -> lerp(initialScale, 1.16f, easeOutCubic(segment(progress, 0f, 0.14f)))
        progress < 0.3f -> lerp(1.16f, 1f, easeOutCubic(segment(progress, 0.14f, 0.3f)))
        else -> 1f
    }

    private fun ring(progress: Float, start: Float, end: Float): RingFrame {
        val ringProgress = segment(progress, start, end)
        val fadeIn = smoothStep(segment(progress, start, start + 0.05f))
        return RingFrame(
            radius = lerp(0.12f, 0.68f, easeOutCubic(ringProgress)),
            alpha = fadeIn * (1f - smoothStep(ringProgress)),
        )
    }

    private fun keyframed(progress: Float, vararg frames: Pair<Float, Float>): Float {
        if (progress <= frames.first().first) return frames.first().second
        for (index in 0 until frames.lastIndex) {
            val start = frames[index]
            val end = frames[index + 1]
            if (progress <= end.first) {
                return lerp(start.second, end.second, smoothStep(segment(progress, start.first, end.first)))
            }
        }
        return frames.last().second
    }

    private fun segment(value: Float, start: Float, end: Float): Float =
        ((value - start) / (end - start)).coerceIn(0f, 1f)

    private fun smoothStep(value: Float): Float = value * value * (3f - 2f * value)

    private fun easeOutCubic(value: Float): Float = 1f - (1f - value) * (1f - value) * (1f - value)

    private fun easeOutBack(value: Float): Float {
        val shifted = value - 1f
        return 1f + BACK_BASE * shifted * shifted * shifted + BACK_OVERSHOOT * shifted * shifted
    }

    private fun lerp(start: Float, end: Float, progress: Float): Float = start + (end - start) * progress

    private data class RingFrame(val radius: Float, val alpha: Float)

    private const val BACK_BASE = 2.70158f
    private const val BACK_OVERSHOOT = 1.70158f
}
