package com.seureact.app.media.export

import android.graphics.Canvas
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.CanvasOverlay
import com.seureact.app.domain.model.ReactionArtwork
import com.seureact.app.media.ReactionArtworkPainter

@UnstableApi
internal class ReactionArtworkCanvasOverlay(private val artwork: List<ReactionArtwork>) : CanvasOverlay(true) {
    private val painter = ReactionArtworkPainter()
    private var renderedCanvas: Canvas? = null

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        // Media3 keeps the bitmap until the output size changes. Static artwork can keep
        // the same bitmap generation and GPU texture throughout the export.
        if (canvas === renderedCanvas) return
        painter.draw(canvas, artwork)
        renderedCanvas = canvas
    }
}
