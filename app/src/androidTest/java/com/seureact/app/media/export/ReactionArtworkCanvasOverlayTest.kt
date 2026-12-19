package com.seureact.app.media.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.media3.common.util.UnstableApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.seureact.app.domain.model.ArtworkKind
import com.seureact.app.domain.model.ArtworkStyle
import com.seureact.app.domain.model.ReactionArtwork
import com.seureact.app.media.ReactionArtworkPainter
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class ReactionArtworkCanvasOverlayTest {
    @Test
    fun previewAndExportRenderIdenticalLayersWithinTheRequestedFrame() {
        val artwork = listOf(
            ReactionArtwork(text = "Repare no detalhe", style = ArtworkStyle.HEADLINE, centerY = 0f),
            ReactionArtwork(text = "OLHA\nISSO", style = ArtworkStyle.IMPACT),
            ReactionArtwork(kind = ArtworkKind.STICKER, centerX = 1f, centerY = 1f, scale = 2f),
        )
        val preview = Bitmap.createBitmap(WIDTH + 20, HEIGHT + 20, Bitmap.Config.ARGB_8888)
        val export = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        try {
            // Compose may lend the painter a canvas larger than its local drawing area.
            ReactionArtworkPainter().draw(Canvas(preview), artwork, WIDTH.toFloat(), HEIGHT.toFloat())
            val overlay = ReactionArtworkCanvasOverlay(artwork)
            val canvas = Canvas(export)
            overlay.onDraw(canvas, 0L)
            val generation = export.generationId
            overlay.onDraw(canvas, 900_000L)
            assertEquals(generation, export.generationId)
            assertArrayEquals(preview.framePixels(), export.framePixels())
            for (row in 0 until 3) {
                val pixels = IntArray(WIDTH * (HEIGHT / 3))
                export.getPixels(pixels, 0, WIDTH, 0, row * HEIGHT / 3, WIDTH, HEIGHT / 3)
                assertTrue(pixels.any { Color.alpha(it) > 0 })
            }
            assertEquals(Color.TRANSPARENT, preview.getPixel(WIDTH - 1, HEIGHT - 1))
        } finally {
            preview.recycle()
            export.recycle()
        }
    }

    private fun Bitmap.framePixels() = IntArray(WIDTH * HEIGHT).apply {
        getPixels(this, 0, WIDTH, 0, 0, WIDTH, HEIGHT)
    }

    private companion object {
        const val WIDTH = 216
        const val HEIGHT = 384
    }
}
