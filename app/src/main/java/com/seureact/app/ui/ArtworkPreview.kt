package com.seureact.app.ui

import android.graphics.Matrix
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.roundToIntSize
import androidx.compose.ui.zIndex
import com.seureact.app.domain.model.ArtworkKind
import com.seureact.app.domain.model.ReactionArtwork
import com.seureact.app.media.ReactionArtworkPainter
import kotlin.math.abs

@Composable
internal fun ArtworkPreview(
    artwork: List<ReactionArtwork>,
    frame: DpSize,
    onChange: (List<ReactionArtwork>) -> Unit,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(Modifier.fillMaxWidth().height(frame.height), contentAlignment = Alignment.Center) {
        content()
        if (artwork.isEmpty()) return@Box

        val frameSize = with(LocalDensity.current) { IntSize(frame.width.roundToPx(), frame.height.roundToPx()) }
        val currentFrame by rememberUpdatedState(frameSize)
        val painter = remember { ReactionArtworkPainter() }
        val current by rememberUpdatedState(artwork)
        val save by rememberUpdatedState(onChange)
        val bounds = remember { mutableMapOf<String, RectF>() }
        val view = LocalView.current
        var moving by remember { mutableStateOf<ReactionArtwork?>(null) }

        // Each finger is hit-tested separately. The overlay spans the preview, including video gutters.
        Canvas(Modifier.matchParentSize().zIndex(3f).pointerInput(view) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val videoSize = currentFrame
                val frameOrigin = centeredFrameOrigin(size, videoSize)
                fun artworkAt(position: Offset, titlesOnly: Boolean = false): ReactionArtwork? {
                    val localPosition = position - frameOrigin
                    return current.lastOrNull { item ->
                        (!titlesOnly || item.kind == ArtworkKind.TITLE) &&
                            bounds[item.id]?.containsArtworkTouch(localPosition, item.rotationDegrees) == true
                    }
                }

                var target = artworkAt(down.position)
                if (target != null) down.consume()
                while (target == null) {
                    val event = awaitPointerEvent()
                    if (event.changes.any { it.isConsumed }) return@awaitEachGesture
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) return@awaitEachGesture
                    if (pressed.size == 1) continue

                    val first = pressed[0].position
                    val second = pressed[1].position
                    target = artworkAt((first + second) / 2f, titlesOnly = true)
                        ?: artworkAt(second, titlesOnly = true)
                        ?: return@awaitEachGesture
                    pressed.forEach { it.consume() }
                }

                val item = target
                val rect = bounds.getValue(item.id)
                val startX = rect.centerX()
                val startY = rect.centerY()
                val isTitle = item.kind == ArtworkKind.TITLE
                val touchSlop = viewConfiguration.touchSlop
                var pan = Offset.Zero
                var scale = item.scale
                var rotation = 0f
                try {
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.isConsumed } || currentFrame != videoSize) return@awaitEachGesture
                        pan += event.calculatePan()
                        if (isTitle) {
                            scale = (scale * event.calculateZoom()).coerceIn(ReactionArtwork.MIN_SCALE, ReactionArtwork.MAX_SCALE)
                            rotation += event.calculateRotation()
                        }
                        if (moving == null) {
                            val radius = event.calculateCentroidSize(useCurrent = false)
                            val zoomMotion = abs(1f - scale / item.scale) * radius
                            val rotationMotion = abs(Math.toRadians(rotation.toDouble())) * radius
                            if (pan.getDistance() <= touchSlop && zoomMotion <= touchSlop && rotationMotion <= touchSlop) continue
                        }
                        moving = item.copy(
                            centerX = ((startX + pan.x) / videoSize.width).coerceIn(0f, 1f),
                            centerY = ((startY + pan.y) / videoSize.height).coerceIn(0f, 1f),
                            scale = scale,
                            rotationDegrees = (item.rotationDegrees + rotation) % 360f,
                        )
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })

                    val moved = moving ?: return@awaitEachGesture
                    save(current.map { latest ->
                        if (latest.id == moved.id) {
                            latest.copy(
                                centerX = moved.centerX,
                                centerY = moved.centerY,
                                scale = moved.scale,
                                rotationDegrees = moved.rotationDegrees,
                            )
                        } else {
                            latest
                        }
                    })
                    if (isTitle) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                } finally {
                    moving = null
                }
            }
        }) {
            val moved = moving
            val displayed = if (moved == null) artwork else artwork.map { if (it.id == moved.id) moved else it }
            val origin = centeredFrameOrigin(size.roundToIntSize(), frameSize)
            bounds.clear()
            translate(origin.x, origin.y) {
                painter.draw(drawContext.canvas.nativeCanvas, displayed, frameSize.width.toFloat(), frameSize.height.toFloat(), bounds)
            }
        }
    }
}

private fun centeredFrameOrigin(preview: IntSize, video: IntSize): Offset {
    val origin = Alignment.Center.align(video, preview, LayoutDirection.Ltr)
    return Offset(origin.x.toFloat(), origin.y.toFloat())
}

private fun RectF.containsArtworkTouch(position: Offset, rotationDegrees: Float): Boolean {
    if (rotationDegrees == 0f) return contains(position.x, position.y)
    val point = floatArrayOf(position.x, position.y)
    Matrix().apply { setRotate(-rotationDegrees, centerX(), centerY()) }.mapPoints(point)
    return contains(point[0], point[1])
}
