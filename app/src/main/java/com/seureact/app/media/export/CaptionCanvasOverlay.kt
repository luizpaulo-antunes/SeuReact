package com.seureact.app.media.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.CanvasOverlay
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionSettings
import com.seureact.app.domain.model.CaptionStyle
import kotlin.math.roundToInt

@UnstableApi
internal class CaptionCanvasOverlay(
    private val cues: List<CaptionCue>,
    private val settings: CaptionSettings,
) : CanvasOverlay(true) {
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
    }
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        // Media3 reuses the same bitmap for every frame. Clear it before drawing the
        // current cue so a previous caption cannot remain visible or accumulate with
        // the next one when the exported video advances in time.
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        val timeMs = presentationTimeUs / 1_000L
        val cue = cues.firstOrNull { timeMs in it.startMs until it.endMs } ?: return
        val baseTextSize = (minOf(canvas.width, canvas.height) * 0.058f * settings.textScale)
            .coerceIn(32f, 104f)
        val styleScale = if (settings.style == CaptionStyle.MINIMAL) 0.78f else 1f
        textPaint.textSize = baseTextSize * styleScale
        textPaint.typeface = Typeface.create(
            Typeface.DEFAULT,
            if (settings.style == CaptionStyle.MINIMAL) Typeface.NORMAL else Typeface.BOLD,
        )
        textPaint.style = Paint.Style.FILL
        textPaint.color = settings.textColorArgb
        textPaint.clearShadowLayer()
        if (settings.style != CaptionStyle.BOXED) {
            textPaint.setShadowLayer(baseTextSize * 0.12f, 0f, baseTextSize * 0.045f, Color.BLACK)
        }
        val displayText = if (settings.style == CaptionStyle.IMPACT) cue.text.uppercase() else cue.text
        val styledText = styledText(cue, displayText, timeMs)
        val layoutWidth = (canvas.width * 0.86f).roundToInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(styledText, 0, styledText.length, textPaint, layoutWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setLineSpacing(0f, 0.95f)
            .setMaxLines(2)
            .build()
        val left = (canvas.width - layout.width) / 2f
        val centerY = canvas.height * settings.verticalPosition.coerceIn(0.18f, 0.9f)
        val top = centerY - layout.height / 2f
        val entrance = ((timeMs - cue.startMs) / 180f).coerceIn(0f, 1f)
        val impactScale = if (settings.style == CaptionStyle.IMPACT) 0.72f + 0.28f * easeOutBack(entrance) else 1f

        canvas.save()
        try {
            canvas.scale(impactScale, impactScale, canvas.width / 2f, centerY)
            drawBackground(canvas, layout, left, top, baseTextSize)
            canvas.translate(left, top)
            layout.draw(canvas)
        } finally {
            canvas.restore()
        }
    }

    private fun styledText(cue: CaptionCue, displayText: String, timeMs: Long): CharSequence {
        if (settings.style != CaptionStyle.KARAOKE) return displayText
        val activeWord = cue.words.lastOrNull { timeMs >= it.startMs } ?: cue.words.firstOrNull()
        if (activeWord == null) {
            return SpannableString(displayText).apply {
                setSpan(
                    ForegroundColorSpan(settings.accentColorArgb),
                    0,
                    length,
                    SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
        }
        val start = displayText.indexOf(activeWord.text, ignoreCase = true)
        if (start < 0) return displayText
        return SpannableString(displayText).apply {
            setSpan(
                ForegroundColorSpan(settings.accentColorArgb),
                start,
                (start + activeWord.text.length).coerceAtMost(length),
                SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
    }

    private fun drawBackground(
        canvas: Canvas,
        layout: StaticLayout,
        left: Float,
        top: Float,
        textSize: Float,
    ) {
        if (settings.style != CaptionStyle.BOXED && settings.style != CaptionStyle.IMPACT) return
        val contentWidth = (0 until layout.lineCount).maxOfOrNull(layout::getLineWidth) ?: 0f
        val horizontalPadding = textSize * 0.28f
        val verticalPadding = textSize * 0.16f
        val boxLeft = canvas.width / 2f - contentWidth / 2f - horizontalPadding
        val boxRight = canvas.width / 2f + contentWidth / 2f + horizontalPadding
        val box = RectF(
            boxLeft,
            top - verticalPadding,
            boxRight,
            top + layout.height + verticalPadding,
        )
        backgroundPaint.color = if (settings.style == CaptionStyle.IMPACT) {
            settings.accentColorArgb
        } else {
            settings.backgroundColorArgb
        }
        canvas.drawRoundRect(box, textSize * 0.18f, textSize * 0.18f, backgroundPaint)
        if (settings.style == CaptionStyle.IMPACT) textPaint.color = Color.BLACK
    }

    private fun easeOutBack(value: Float): Float {
        val shifted = value - 1f
        return 1f + 2.70158f * shifted * shifted * shifted + 1.70158f * shifted * shifted
    }
}
