package com.example.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.domain.AspectRatioPreset
import com.example.domain.CaptionStyle

object OverlayBitmapRenderer {

    fun renderOverlayBitmap(
        aspectRatio: AspectRatioPreset,
        hookBanner: String,
        captionText: String,
        captionStyle: CaptionStyle
    ): Bitmap {
        val width = (aspectRatio.widthPx / 2).coerceAtLeast(480)
        val height = (aspectRatio.heightPx / 2).coerceAtLeast(480)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Draw Top Viral Hook Banner if provided
        if (hookBanner.isNotBlank()) {
            drawTopHookBanner(canvas, width, height, hookBanner.trim().uppercase())
        }

        // 2. Draw Lower-Third Stylized Caption if provided
        if (captionText.isNotBlank()) {
            drawStyledCaption(canvas, width, height, captionText.trim(), captionStyle)
        }

        return bitmap
    }

    private fun drawTopHookBanner(canvas: Canvas, w: Int, h: Int, text: String) {
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 255, 77, 61)
            style = Paint.Style.FILL
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (w * 0.048f).coerceIn(22f, 38f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val maxTextWidth = (w * 0.80f).toInt()
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()

        val padX = w * 0.045f
        val padY = h * 0.016f
        val boxW = (layout.width + padX * 2).coerceAtMost(w * 0.9f)
        val boxH = layout.height + padY * 2
        val left = (w - boxW) / 2f
        val top = h * 0.09f

        canvas.drawRoundRect(
            RectF(left, top, left + boxW, top + boxH),
            18f,
            18f,
            boxPaint
        )
        canvas.save()
        canvas.translate((w - maxTextWidth) / 2f, top + padY)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawStyledCaption(
        canvas: Canvas,
        w: Int,
        h: Int,
        text: String,
        style: CaptionStyle
    ) {
        val displayText = when (style) {
            CaptionStyle.HORMOZI_POP, CaptionStyle.MEME_IMPACT -> text.uppercase()
            else -> text
        }
        val fontSize = (w * 0.056f).coerceIn(24f, 44f)
        val maxTextWidth = (w * 0.84f).toInt()

        val fillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (style) {
                CaptionStyle.HORMOZI_POP -> Color.rgb(255, 214, 10)
                CaptionStyle.MEME_IMPACT -> Color.WHITE
                CaptionStyle.CYBER_NEON -> Color.rgb(0, 229, 176)
                CaptionStyle.MINIMAL_CLEAN -> Color.WHITE
            }
            textSize = fontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val strokePaint = TextPaint(fillPaint).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = fontSize * 0.22f
            color = Color.BLACK
        }

        val fillLayout = StaticLayout.Builder
            .obtain(displayText, 0, displayText.length, fillPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(3)
            .build()

        val strokeLayout = StaticLayout.Builder
            .obtain(displayText, 0, displayText.length, strokePaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(3)
            .build()

        val padX = w * 0.04f
        val padY = h * 0.016f
        val boxW = (w * 0.88f)
        val boxH = fillLayout.height + padY * 2
        val top = h * 0.74f - boxH / 2f
        val left = (w - boxW) / 2f

        when (style) {
            CaptionStyle.CYBER_NEON -> {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(215, 11, 14, 22)
                }
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(0, 229, 176)
                    this.style = Paint.Style.STROKE
                    strokeWidth = 3.5f
                }
                val rect = RectF(left, top, left + boxW, top + boxH)
                canvas.drawRoundRect(rect, 22f, 22f, bg)
                canvas.drawRoundRect(rect, 22f, 22f, border)
            }
            CaptionStyle.MINIMAL_CLEAN -> {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(175, 15, 18, 28)
                }
                canvas.drawRoundRect(RectF(left, top, left + boxW, top + boxH), 16f, 16f, bg)
            }
            CaptionStyle.HORMOZI_POP -> {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(150, 0, 0, 0)
                }
                canvas.drawRoundRect(RectF(left, top, left + boxW, top + boxH), 16f, 16f, bg)
            }
            CaptionStyle.MEME_IMPACT -> {
                // Classic thick outline meme typography without heavy box
            }
        }

        canvas.save()
        canvas.translate((w - maxTextWidth) / 2f, top + padY)
        strokeLayout.draw(canvas)
        fillLayout.draw(canvas)
        canvas.restore()
    }
}
