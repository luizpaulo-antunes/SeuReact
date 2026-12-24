package com.seureact.app.media

import android.graphics.RectF
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.text.LineBreaker
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.withSave
import com.seureact.app.domain.model.ArtworkFont
import com.seureact.app.domain.model.ArtworkKind
import com.seureact.app.domain.model.ArtworkStyle
import com.seureact.app.domain.model.ReactionArtwork
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class ReactionArtworkPainter {
    private val background = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stickerPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    fun draw(
        canvas: Canvas,
        artwork: List<ReactionArtwork>,
        width: Float = canvas.width.toFloat(),
        height: Float = canvas.height.toFloat(),
        bounds: MutableMap<String, RectF>? = null,
    ) {
        if (artwork.isEmpty() || width <= 0f || height <= 0f) return
        // Lay out on the same grid in the editor and at both export resolutions. Native text
        // measurement in a small preview otherwise rounds differently and changes line breaks.
        val pixelScale = min(width, height) / 720f
        val frameWidth = width / pixelScale
        val frameHeight = height / pixelScale
        canvas.withSave {
            clipRect(0f, 0f, width, height)
            scale(pixelScale, pixelScale)
            for (item in artwork) {
                val size = item.scale.coerceIn(ReactionArtwork.MIN_SCALE, ReactionArtwork.MAX_SCALE)
                val rect = when (item.kind) {
                    ArtworkKind.TITLE -> drawTitle(this, item, frameWidth, frameHeight, size)
                    ArtworkKind.STICKER -> drawSticker(this, item, frameWidth, frameHeight, size)
                }
                if (bounds != null && rect != null) bounds[item.id] = RectF(rect.left * pixelScale, rect.top * pixelScale, rect.right * pixelScale, rect.bottom * pixelScale)
            }
        }
    }

    private fun drawSticker(canvas: Canvas, item: ReactionArtwork, width: Float, height: Float, size: Float): RectF? {
        val glyph = item.sticker.glyph
        stickerPaint.textSize = 112f * size
        val glyphWidth = stickerPaint.measureText(glyph)
        val metrics = stickerPaint.fontMetrics
        val x = frameCenter(item.centerX, width, glyphWidth)
        val y = frameCenter(item.centerY, height, metrics.bottom - metrics.top)
        val halfHeight = (metrics.bottom - metrics.top) / 2f
        canvas.drawText(glyph, x, y - (metrics.bottom + metrics.top) / 2f, stickerPaint)
        return RectF(x - glyphWidth / 2f, y - halfHeight, x + glyphWidth / 2f, y + halfHeight)
    }

    private fun drawTitle(canvas: Canvas, item: ReactionArtwork, width: Float, height: Float, size: Float): RectF? {
        val raw = item.text.trim()
        if (raw.isEmpty()) return null
        val headline = item.style == ArtworkStyle.HEADLINE
        val text = if (item.style == ArtworkStyle.IMPACT) raw.uppercase(Locale.ROOT) else raw
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = typeface(item.font)
            textSize = size * when (item.style) {
                ArtworkStyle.IMPACT -> 66f
                ArtworkStyle.HEADLINE -> 46f
                ArtworkStyle.HIGHLIGHT -> 54f
            }
            strokeJoin = Paint.Join.ROUND
        }
        val paddingX = textPaint.textSize * if (headline) 0.32f else 0.12f
        val paddingY = textPaint.textSize * if (headline) 0.16f else 0.1f
        val accent = if (headline) textPaint.textSize * 0.15f else 0f
        val wrapWidth = (width - 2 * (MARGIN + paddingX) - accent).toInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, wrapWidth)
            .setAlignment(if (headline) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER)
            .setBreakStrategy(LineBreaker.BREAK_STRATEGY_SIMPLE)
            .setIncludePad(false)
            .build()
        val inkLeft = (0 until layout.lineCount).minOf(layout::getLineLeft)
        val inkRight = (0 until layout.lineCount).maxOf(layout::getLineRight)
        val cardWidth = inkRight - inkLeft + 2 * paddingX
        val cardHeight = layout.height + 2 * paddingY
        val outerWidth = cardWidth + accent
        val outerHeight = cardHeight + accent
        val angle = Math.toRadians(item.rotationDegrees.toDouble())
        val cosine = abs(cos(angle)).toFloat()
        val sine = abs(sin(angle)).toFloat()
        val rotatedWidth = outerWidth * cosine + outerHeight * sine
        val rotatedHeight = outerWidth * sine + outerHeight * cosine
        val fit = minOf(1f, (width - 2 * MARGIN) / rotatedWidth, (height - 2 * MARGIN) / rotatedHeight)
        val centerX = frameCenter(item.centerX, width, rotatedWidth * fit)
        val centerY = frameCenter(item.centerY, height, rotatedHeight * fit)
        val left = centerX - outerWidth * fit / 2f
        val top = centerY - outerHeight * fit / 2f

        canvas.withSave {
            rotate(item.rotationDegrees, centerX, centerY)
            translate(left, top)
            scale(fit, fit)
            if (headline) {
                background.color = RED
                drawRect(0f, accent, cardWidth, outerHeight, background)
                background.color = Color.WHITE
                drawRect(accent, 0f, outerWidth, cardHeight, background)
            }
            translate(accent + paddingX - inkLeft, paddingY)
            if (!headline) {
                textPaint.style = Paint.Style.STROKE
                textPaint.strokeWidth = textPaint.textSize * 0.115f
                textPaint.color = INK
                layout.draw(this)
            }
            textPaint.style = Paint.Style.FILL
            textPaint.color = when (item.style) {
                ArtworkStyle.IMPACT -> Color.WHITE
                ArtworkStyle.HEADLINE -> INK
                ArtworkStyle.HIGHLIGHT -> YELLOW
            }
            layout.draw(this)
            if (item.style == ArtworkStyle.IMPACT) drawAccent(this, layout, textPaint, text)
        }
        return RectF(left, top, left + outerWidth * fit, top + outerHeight * fit)
    }

    private fun drawAccent(canvas: Canvas, layout: StaticLayout, paint: TextPaint, text: String) {
        val lastLine = layout.lineCount - 1
        canvas.withSave {
            if (lastLine > 0) {
                clipRect(0f, layout.getLineTop(lastLine).toFloat(), layout.width.toFloat(), layout.height.toFloat())
            } else {
                val lastWord = text.indexOfLast(Char::isWhitespace) + 1
                if (lastWord == 0) return@withSave
                clipPath(Path().also { layout.getSelectionPath(lastWord, text.length, it) })
            }
            paint.color = RED
            layout.draw(this)
        }
    }

    private fun frameCenter(position: Float, dimension: Float, extent: Float): Float {
        val inset = (MARGIN + extent / 2f).coerceAtMost(dimension / 2f)
        return (dimension * position).coerceIn(inset, dimension - inset)
    }

    companion object {
        private const val MARGIN = 22f
        private val RED = 0xFFFF393D.toInt()
        private val YELLOW = 0xFFFFE236.toInt()
        private val INK = 0xFF121215.toInt()
        private val typefaces = mapOf(
            ArtworkFont.CONDENSED to Typeface.create(Typeface.create("sans-serif-condensed", Typeface.NORMAL), 900, false),
            ArtworkFont.SANS to Typeface.create(Typeface.DEFAULT, Typeface.BOLD),
            ArtworkFont.SERIF to Typeface.create(Typeface.SERIF, Typeface.BOLD),
            ArtworkFont.MONO to Typeface.create(Typeface.MONOSPACE, Typeface.BOLD),
        )

        fun typeface(font: ArtworkFont): Typeface = typefaces.getValue(font)
    }
}
