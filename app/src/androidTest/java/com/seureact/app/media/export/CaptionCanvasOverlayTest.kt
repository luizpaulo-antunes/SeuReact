package com.seureact.app.media.export

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.media3.common.util.UnstableApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionSettings
import com.seureact.app.domain.model.CaptionStyle
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class CaptionCanvasOverlayTest {
    @Test
    fun frameRenderingReplacesThePreviousCaption() {
        val cues = listOf(
            CaptionCue(startMs = 0L, endMs = 500L, text = "Primeira legenda"),
            CaptionCue(startMs = 500L, endMs = 1_000L, text = "Segunda legenda"),
        )
        val settings = CaptionSettings(enabled = true, style = CaptionStyle.BOXED)
        val accumulated = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val expected = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        try {
            val overlay = CaptionCanvasOverlay(cues, settings)
            overlay.onDraw(Canvas(accumulated), 0L)
            overlay.onDraw(Canvas(accumulated), 600_000L)

            CaptionCanvasOverlay(cues, settings).onDraw(Canvas(expected), 600_000L)

            assertArrayEquals(expected.pixels(), accumulated.pixels())

            overlay.onDraw(Canvas(accumulated), 1_100_000L)
            assertTrue(accumulated.pixels().all { it == 0 })
        } finally {
            accumulated.recycle()
            expected.recycle()
        }
    }

    private fun Bitmap.pixels(): IntArray = IntArray(width * height).also {
        getPixels(it, 0, width, 0, 0, width, height)
    }

    private companion object {
        const val WIDTH = 320
        const val HEIGHT = 180
    }
}
