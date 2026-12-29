package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.PopupWindow
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.core.design.ThemeContrastHelper

/**
 * Lightweight, non-focusable floating key-press preview bubble rendered via PopupWindow.
 *
 * Clamps safely within the host keyboard width so edge keys ('q', 'p', '1', '0')
 * never clip awkwardly, and always reflects the locked key under FlorisBoard #3361 guard.
 */
class KeyPopupPreviewController(context: Context) {

    private val popupView = PopupBubbleView(context)
    private val popupWindow = PopupWindow(popupView, 0, 0, false).apply {
        isTouchable = false
        isFocusable = false
        isClippingEnabled = false
        animationStyle = 0
    }

    private val density = context.resources.displayMetrics.density
    private val anchorLocation = IntArray(2)

    fun applyPalette(palette: KothaKeyColorPalette) {
        popupView.applyPalette(palette)
    }

    fun show(anchor: View, key: ComputedKey, label: String) {
        if (!anchor.isAttachedToWindow ||
            !anchor.isShown ||
            anchor.windowVisibility != View.VISIBLE ||
            anchor.windowToken == null ||
            label.isEmpty()
        ) {
            dismiss()
            return
        }

        val keyWidth = (key.visualRight - key.visualLeft)
        val popupWidth = (keyWidth * 1.38f).coerceAtLeast(44f * density).toInt()
        val popupHeight = (56f * density).toInt()

        popupView.setLabel(label)
        popupWindow.width = popupWidth
        popupWindow.height = popupHeight

        anchor.getLocationInWindow(anchorLocation)
        val marginPx = (4f * density).toInt()
        val rawX = anchorLocation[0] + (key.centerX - popupWidth * 0.5f).toInt()
        val minX = anchorLocation[0] + marginPx
        val maxX = (anchorLocation[0] + anchor.width - popupWidth - marginPx).coerceAtLeast(minX)
        val clampedX = rawX.coerceIn(minX, maxX)

        val yOffset = (8f * density).toInt()
        val targetY = anchorLocation[1] + key.visualTop.toInt() - popupHeight - yOffset

        runCatching {
            if (popupWindow.isShowing) {
                popupWindow.update(clampedX, targetY, popupWidth, popupHeight)
            } else {
                popupWindow.showAtLocation(anchor, Gravity.NO_GRAVITY, clampedX, targetY)
            }
        }.onFailure {
            // Safely absorb WindowManager.BadTokenException / detached window races
            dismiss()
        }
    }

    fun dismiss() {
        runCatching {
            if (popupWindow.isShowing) {
                popupWindow.dismiss()
            }
        }
    }

    private class PopupBubbleView(context: Context) : View(context) {
        private var palette: KothaKeyColorPalette = KothaKeyThemes.Dark
        private var text: String = ""

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            isSubpixelText = true
            isFakeBoldText = true
        }
        private val bubbleRect = RectF()

        init {
            val dm = context.resources.displayMetrics
            borderPaint.strokeWidth = (1.25f * dm.density).coerceAtLeast(1f)
            textPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 24f, dm)
            applyPalette(palette)
        }

        fun applyPalette(newPalette: KothaKeyColorPalette) {
            palette = newPalette
            fillPaint.color = newPalette.surfaceElevated.toInt()
            borderPaint.color = newPalette.accent.toInt()
            textPaint.color = ThemeContrastHelper.ensureReadableTextColor(
                newPalette.primaryText,
                newPalette.surfaceElevated,
            ).toInt()
            invalidate()
        }

        fun setLabel(newLabel: String) {
            if (text != newLabel) {
                text = newLabel
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val inset = borderPaint.strokeWidth
            val radius = 12f * resources.displayMetrics.density
            bubbleRect.set(inset, inset, width - inset, height - inset)
            canvas.drawRoundRect(bubbleRect, radius, radius, fillPaint)
            canvas.drawRoundRect(bubbleRect, radius, radius, borderPaint)

            val baseline = (height * 0.5f) - ((textPaint.descent() + textPaint.ascent()) * 0.5f)
            canvas.drawText(text, width * 0.5f, baseline, textPaint)
        }
    }
}
