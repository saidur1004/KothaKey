package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.SparseArray
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes

/**
 * Lightweight hardware-accelerated Custom Canvas View for the KothaKey keyboard.
 *
 * Intentionally avoids Jetpack Compose inside InputMethodService to guarantee
 * low RAM footprint, instant cold start, and deterministic frame latency.
 *
 * Multi-touch tracking is keyed strictly by pointerId (never array index)
 * to eliminate ghost/stuck keys during rapid two-thumb typing.
 */
class KothaKeyCanvasView(context: Context) : View(context) {

    private var palette: KothaKeyColorPalette = KothaKeyThemes.Dark
    private var statusLabel: String = "KothaKey • Vertical Slice Ready"

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
    }

    private data class ActivePointer(val x: Float, val y: Float)

    private val activePointers = SparseArray<ActivePointer>()

    init {
        isClickable = true
        isFocusable = false
        applyPalette(palette)
    }

    fun applyPalette(newPalette: KothaKeyColorPalette) {
        palette = newPalette
        backgroundPaint.color = newPalette.keyboardBackground.toInt()
        hairlinePaint.color = newPalette.keyBorder.toInt()
        hairlinePaint.strokeWidth = resources.displayMetrics.density.coerceAtLeast(1f)
        labelPaint.color = newPalette.secondaryText.toInt()
        labelPaint.textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            14f,
            resources.displayMetrics,
        )
        invalidate()
    }

    fun setStatusLabel(label: String) {
        statusLabel = label
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val density = resources.displayMetrics.density
        val defaultHeightPx = (240f * density).toInt() + paddingTop + paddingBottom
        setMeasuredDimension(width, defaultHeightPx)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawRect(0f, 0f, w, h, backgroundPaint)
        canvas.drawLine(0f, 0.5f, w, 0.5f, hairlinePaint)

        val contentHeight = h - paddingTop - paddingBottom
        val centerY = paddingTop + (contentHeight / 2f) - ((labelPaint.descent() + labelPaint.ascent()) / 2f)
        canvas.drawText(statusLabel, w / 2f, centerY, labelPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val actionMasked = event.actionMasked
        val actionIndex = event.actionIndex

        when (actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN -> {
                val pointerId = event.getPointerId(actionIndex)
                activePointers.put(
                    pointerId,
                    ActivePointer(event.getX(actionIndex), event.getY(actionIndex))
                )
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val pointerId = event.getPointerId(i)
                    activePointers.put(pointerId, ActivePointer(event.getX(i), event.getY(i)))
                }
                return true
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_POINTER_UP -> {
                val pointerId = event.getPointerId(actionIndex)
                activePointers.remove(pointerId)
                if (actionMasked == MotionEvent.ACTION_UP) {
                    performClick()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                activePointers.clear()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
