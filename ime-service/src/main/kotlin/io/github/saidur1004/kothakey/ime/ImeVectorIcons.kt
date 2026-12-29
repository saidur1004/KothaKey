package io.github.saidur1004.kothakey.ime

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crisp geometric vector icon catalog for KothaKey IME (pure Android Canvas, zero Compose).
 *
 * Designed strictly for zero per-frame allocations inside `KothaKeyCanvasView.onDraw()`:
 * all `Path`, `Paint`, and `RectF` primitives are owned by [ImeVectorIconPainter] and reused.
 */
enum class ImeVectorIcon {
    SHIFT_OFF,
    SHIFT_ON,
    CAPS_LOCK,
    BACKSPACE,
    ENTER_NEWLINE,
    ENTER_SEARCH,
    ENTER_SEND,
    ENTER_DONE,
    ENTER_NEXT,
    ENTER_GO,
    TOOLS_GRID,
    TOOLS_CHEVRON,
    EMOJI,
    CLIPBOARD,
    SNIPPETS,
    MIC,
    HELP,
    SETTINGS,
    HIDE_KEYBOARD,
    GLOBE,
    BACK_ARROW,
    CLOSE_X,
    SELECT_ALL,
    CUT,
    COPY,
    PASTE,
    UNDO,
    ARROW_LEFT,
    ARROW_RIGHT,
    ARROW_UP,
    ARROW_DOWN,
    MOVE_START,
    MOVE_END,
    SELECT_RANGE,
}

class ImeVectorIconPainter {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val path = Path()
    private val rectF = RectF()

    fun draw(
        canvas: Canvas,
        icon: ImeVectorIcon,
        cx: Float,
        cy: Float,
        sizePx: Float,
        color: Int,
        alpha: Int = 255,
    ) {
        val half = sizePx * 0.5f
        val left = cx - half
        val top = cy - half
        val strokeWidth = (sizePx * 0.095f).coerceAtLeast(1.6f)

        strokePaint.color = color
        strokePaint.alpha = alpha
        strokePaint.strokeWidth = strokeWidth
        fillPaint.color = color
        fillPaint.alpha = alpha
        path.reset()

        when (icon) {
            ImeVectorIcon.SHIFT_OFF -> drawShiftArrow(canvas, left, top, sizePx, filled = false, withCapBar = false)
            ImeVectorIcon.SHIFT_ON -> drawShiftArrow(canvas, left, top, sizePx, filled = true, withCapBar = false)
            ImeVectorIcon.CAPS_LOCK -> drawShiftArrow(canvas, left, top, sizePx, filled = true, withCapBar = true)
            ImeVectorIcon.BACKSPACE -> drawBackspace(canvas, left, top, sizePx)
            ImeVectorIcon.ENTER_NEWLINE -> drawEnterNewline(canvas, left, top, sizePx)
            ImeVectorIcon.ENTER_SEARCH -> drawSearch(canvas, left, top, sizePx)
            ImeVectorIcon.ENTER_SEND -> drawSend(canvas, left, top, sizePx)
            ImeVectorIcon.ENTER_DONE -> drawDone(canvas, left, top, sizePx)
            ImeVectorIcon.ENTER_NEXT -> drawNext(canvas, left, top, sizePx)
            ImeVectorIcon.ENTER_GO -> drawGo(canvas, left, top, sizePx)
            ImeVectorIcon.TOOLS_GRID -> drawToolsGrid(canvas, left, top, sizePx)
            ImeVectorIcon.TOOLS_CHEVRON -> drawChevronRight(canvas, left, top, sizePx)
            ImeVectorIcon.EMOJI -> drawEmoji(canvas, left, top, sizePx)
            ImeVectorIcon.CLIPBOARD -> drawClipboard(canvas, left, top, sizePx)
            ImeVectorIcon.SNIPPETS -> drawSnippets(canvas, left, top, sizePx)
            ImeVectorIcon.MIC -> drawMic(canvas, left, top, sizePx)
            ImeVectorIcon.HELP -> drawHelp(canvas, left, top, sizePx)
            ImeVectorIcon.SETTINGS -> drawSettingsGear(canvas, cx, cy, sizePx)
            ImeVectorIcon.HIDE_KEYBOARD -> drawHideChevron(canvas, left, top, sizePx)
            ImeVectorIcon.GLOBE -> drawGlobe(canvas, cx, cy, sizePx)
            ImeVectorIcon.BACK_ARROW -> drawBackArrow(canvas, left, top, sizePx)
            ImeVectorIcon.CLOSE_X -> drawCloseX(canvas, left, top, sizePx)
            ImeVectorIcon.SELECT_ALL -> drawSelectAll(canvas, left, top, sizePx)
            ImeVectorIcon.CUT -> drawCut(canvas, left, top, sizePx)
            ImeVectorIcon.COPY -> drawCopy(canvas, left, top, sizePx)
            ImeVectorIcon.PASTE -> drawClipboard(canvas, left, top, sizePx)
            ImeVectorIcon.UNDO -> drawUndo(canvas, left, top, sizePx)
            ImeVectorIcon.ARROW_LEFT -> drawArrowLeft(canvas, left, top, sizePx)
            ImeVectorIcon.ARROW_RIGHT -> drawArrowRight(canvas, left, top, sizePx)
            ImeVectorIcon.ARROW_UP -> drawArrowUp(canvas, left, top, sizePx)
            ImeVectorIcon.ARROW_DOWN -> drawArrowDown(canvas, left, top, sizePx)
            ImeVectorIcon.MOVE_START -> drawMoveStart(canvas, left, top, sizePx)
            ImeVectorIcon.MOVE_END -> drawMoveEnd(canvas, left, top, sizePx)
            ImeVectorIcon.SELECT_RANGE -> drawSelectRange(canvas, left, top, sizePx)
        }
    }

    private fun drawShiftArrow(
        canvas: Canvas,
        l: Float,
        t: Float,
        s: Float,
        filled: Boolean,
        withCapBar: Boolean,
    ) {
        val bottomY = if (withCapBar) t + s * 0.72f else t + s * 0.84f
        path.moveTo(l + s * 0.50f, t + s * 0.14f)
        path.lineTo(l + s * 0.84f, t + s * 0.50f)
        path.lineTo(l + s * 0.65f, t + s * 0.50f)
        path.lineTo(l + s * 0.65f, bottomY)
        path.lineTo(l + s * 0.35f, bottomY)
        path.lineTo(l + s * 0.35f, t + s * 0.50f)
        path.lineTo(l + s * 0.16f, t + s * 0.50f)
        path.close()
        canvas.drawPath(path, if (filled) fillPaint else strokePaint)
        if (withCapBar) {
            canvas.drawLine(l + s * 0.30f, t + s * 0.87f, l + s * 0.70f, t + s * 0.87f, strokePaint)
        }
    }

    private fun drawBackspace(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.34f, t + s * 0.22f)
        path.lineTo(l + s * 0.88f, t + s * 0.22f)
        path.lineTo(l + s * 0.88f, t + s * 0.78f)
        path.lineTo(l + s * 0.34f, t + s * 0.78f)
        path.lineTo(l + s * 0.12f, t + s * 0.50f)
        path.close()
        canvas.drawPath(path, strokePaint)
        canvas.drawLine(l + s * 0.48f, t + s * 0.38f, l + s * 0.72f, t + s * 0.62f, strokePaint)
        canvas.drawLine(l + s * 0.72f, t + s * 0.38f, l + s * 0.48f, t + s * 0.62f, strokePaint)
    }

    private fun drawEnterNewline(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.80f, t + s * 0.24f)
        path.lineTo(l + s * 0.80f, t + s * 0.58f)
        path.lineTo(l + s * 0.24f, t + s * 0.58f)
        canvas.drawPath(path, strokePaint)
        path.reset()
        path.moveTo(l + s * 0.42f, t + s * 0.40f)
        path.lineTo(l + s * 0.22f, t + s * 0.58f)
        path.lineTo(l + s * 0.42f, t + s * 0.76f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawSearch(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawCircle(l + s * 0.44f, t + s * 0.44f, s * 0.27f, strokePaint)
        canvas.drawLine(l + s * 0.64f, t + s * 0.64f, l + s * 0.84f, t + s * 0.84f, strokePaint)
    }

    private fun drawSend(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.16f, t + s * 0.22f)
        path.lineTo(l + s * 0.86f, t + s * 0.50f)
        path.lineTo(l + s * 0.16f, t + s * 0.78f)
        path.lineTo(l + s * 0.30f, t + s * 0.54f)
        path.lineTo(l + s * 0.58f, t + s * 0.50f)
        path.lineTo(l + s * 0.30f, t + s * 0.46f)
        path.close()
        canvas.drawPath(path, fillPaint)
    }

    private fun drawDone(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.18f, t + s * 0.52f)
        path.lineTo(l + s * 0.40f, t + s * 0.74f)
        path.lineTo(l + s * 0.82f, t + s * 0.28f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawNext(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawLine(l + s * 0.18f, t + s * 0.50f, l + s * 0.68f, t + s * 0.50f, strokePaint)
        path.moveTo(l + s * 0.48f, t + s * 0.28f)
        path.lineTo(l + s * 0.70f, t + s * 0.50f)
        path.lineTo(l + s * 0.48f, t + s * 0.72f)
        canvas.drawPath(path, strokePaint)
        canvas.drawLine(l + s * 0.82f, t + s * 0.26f, l + s * 0.82f, t + s * 0.74f, strokePaint)
    }

    private fun drawGo(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawLine(l + s * 0.20f, t + s * 0.50f, l + s * 0.78f, t + s * 0.50f, strokePaint)
        path.moveTo(l + s * 0.54f, t + s * 0.26f)
        path.lineTo(l + s * 0.80f, t + s * 0.50f)
        path.lineTo(l + s * 0.54f, t + s * 0.74f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawToolsGrid(canvas: Canvas, l: Float, t: Float, s: Float) {
        val r = s * 0.08f
        val box = s * 0.30f
        rectF.set(l + s * 0.14f, t + s * 0.14f, l + s * 0.14f + box, t + s * 0.14f + box)
        canvas.drawRoundRect(rectF, r, r, strokePaint)
        rectF.set(l + s * 0.56f, t + s * 0.14f, l + s * 0.56f + box, t + s * 0.14f + box)
        canvas.drawRoundRect(rectF, r, r, strokePaint)
        rectF.set(l + s * 0.14f, t + s * 0.56f, l + s * 0.14f + box, t + s * 0.56f + box)
        canvas.drawRoundRect(rectF, r, r, strokePaint)
        rectF.set(l + s * 0.56f, t + s * 0.56f, l + s * 0.56f + box, t + s * 0.56f + box)
        canvas.drawRoundRect(rectF, r, r, strokePaint)
    }

    private fun drawChevronRight(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.36f, t + s * 0.22f)
        path.lineTo(l + s * 0.68f, t + s * 0.50f)
        path.lineTo(l + s * 0.36f, t + s * 0.78f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawEmoji(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawCircle(l + s * 0.50f, t + s * 0.50f, s * 0.36f, strokePaint)
        canvas.drawCircle(l + s * 0.38f, t + s * 0.42f, s * 0.055f, fillPaint)
        canvas.drawCircle(l + s * 0.62f, t + s * 0.42f, s * 0.055f, fillPaint)
        rectF.set(l + s * 0.32f, t + s * 0.42f, l + s * 0.68f, t + s * 0.70f)
        canvas.drawArc(rectF, 20f, 140f, false, strokePaint)
    }

    private fun drawClipboard(canvas: Canvas, l: Float, t: Float, s: Float) {
        val r = s * 0.10f
        rectF.set(l + s * 0.22f, t + s * 0.22f, l + s * 0.78f, t + s * 0.86f)
        canvas.drawRoundRect(rectF, r, r, strokePaint)
        rectF.set(l + s * 0.36f, t + s * 0.13f, l + s * 0.64f, t + s * 0.28f)
        canvas.drawRoundRect(rectF, r * 0.6f, r * 0.6f, strokePaint)
        canvas.drawLine(l + s * 0.35f, t + s * 0.48f, l + s * 0.65f, t + s * 0.48f, strokePaint)
        canvas.drawLine(l + s * 0.35f, t + s * 0.65f, l + s * 0.58f, t + s * 0.65f, strokePaint)
    }

    private fun drawSnippets(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.56f, t + s * 0.14f)
        path.lineTo(l + s * 0.24f, t + s * 0.54f)
        path.lineTo(l + s * 0.49f, t + s * 0.54f)
        path.lineTo(l + s * 0.42f, t + s * 0.86f)
        path.lineTo(l + s * 0.76f, t + s * 0.46f)
        path.lineTo(l + s * 0.51f, t + s * 0.46f)
        path.close()
        canvas.drawPath(path, strokePaint)
    }

    private fun drawMic(canvas: Canvas, l: Float, t: Float, s: Float) {
        val capsuleR = s * 0.15f
        rectF.set(l + s * 0.36f, t + s * 0.13f, l + s * 0.64f, t + s * 0.56f)
        canvas.drawRoundRect(rectF, capsuleR, capsuleR, strokePaint)
        rectF.set(l + s * 0.23f, t + s * 0.30f, l + s * 0.77f, t + s * 0.70f)
        canvas.drawArc(rectF, 0f, 180f, false, strokePaint)
        canvas.drawLine(l + s * 0.50f, t + s * 0.70f, l + s * 0.50f, t + s * 0.86f, strokePaint)
        canvas.drawLine(l + s * 0.34f, t + s * 0.86f, l + s * 0.66f, t + s * 0.86f, strokePaint)
    }

    private fun drawHelp(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawCircle(l + s * 0.50f, t + s * 0.50f, s * 0.37f, strokePaint)
        rectF.set(l + s * 0.37f, t + s * 0.28f, l + s * 0.63f, t + s * 0.52f)
        canvas.drawArc(rectF, 190f, 225f, false, strokePaint)
        canvas.drawLine(l + s * 0.50f, t + s * 0.52f, l + s * 0.50f, t + s * 0.60f, strokePaint)
        canvas.drawCircle(l + s * 0.50f, t + s * 0.71f, s * 0.045f, fillPaint)
    }

    private fun drawSettingsGear(canvas: Canvas, cx: Float, cy: Float, s: Float) {
        val innerR = s * 0.15f
        val bodyR = s * 0.27f
        val outerR = s * 0.38f
        canvas.drawCircle(cx, cy, innerR, strokePaint)
        canvas.drawCircle(cx, cy, bodyR, strokePaint)
        for (i in 0 until 8) {
            val angle = i * (Math.PI / 4.0)
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            canvas.drawLine(
                cx + bodyR * cosA,
                cy + bodyR * sinA,
                cx + outerR * cosA,
                cy + outerR * sinA,
                strokePaint,
            )
        }
    }

    private fun drawHideChevron(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.22f, t + s * 0.36f)
        path.lineTo(l + s * 0.50f, t + s * 0.66f)
        path.lineTo(l + s * 0.78f, t + s * 0.36f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawGlobe(canvas: Canvas, cx: Float, cy: Float, s: Float) {
        val r = s * 0.36f
        canvas.drawCircle(cx, cy, r, strokePaint)
        rectF.set(cx - r * 0.48f, cy - r, cx + r * 0.48f, cy + r)
        canvas.drawOval(rectF, strokePaint)
        canvas.drawLine(cx - r, cy, cx + r, cy, strokePaint)
    }

    private fun drawBackArrow(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawLine(l + s * 0.24f, t + s * 0.50f, l + s * 0.80f, t + s * 0.50f, strokePaint)
        path.moveTo(l + s * 0.46f, t + s * 0.26f)
        path.lineTo(l + s * 0.22f, t + s * 0.50f)
        path.lineTo(l + s * 0.46f, t + s * 0.74f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawCloseX(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawLine(l + s * 0.24f, t + s * 0.24f, l + s * 0.76f, t + s * 0.76f, strokePaint)
        canvas.drawLine(l + s * 0.76f, t + s * 0.24f, l + s * 0.24f, t + s * 0.76f, strokePaint)
    }

    private fun drawSelectAll(canvas: Canvas, l: Float, t: Float, s: Float) {
        val r = s * 0.08f
        rectF.set(l + s * 0.26f, t + s * 0.26f, l + s * 0.74f, t + s * 0.74f)
        canvas.drawRoundRect(rectF, r, r, strokePaint)
        // Corner selection brackets
        canvas.drawLine(l + s * 0.14f, t + s * 0.14f, l + s * 0.28f, t + s * 0.14f, strokePaint)
        canvas.drawLine(l + s * 0.14f, t + s * 0.14f, l + s * 0.14f, t + s * 0.28f, strokePaint)
        canvas.drawLine(l + s * 0.86f, t + s * 0.86f, l + s * 0.72f, t + s * 0.86f, strokePaint)
        canvas.drawLine(l + s * 0.86f, t + s * 0.86f, l + s * 0.86f, t + s * 0.72f, strokePaint)
    }

    private fun drawCut(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawCircle(l + s * 0.28f, t + s * 0.72f, s * 0.12f, strokePaint)
        canvas.drawCircle(l + s * 0.72f, t + s * 0.72f, s * 0.12f, strokePaint)
        canvas.drawLine(l + s * 0.36f, t + s * 0.62f, l + s * 0.74f, t + s * 0.18f, strokePaint)
        canvas.drawLine(l + s * 0.64f, t + s * 0.62f, l + s * 0.26f, t + s * 0.18f, strokePaint)
    }

    private fun drawCopy(canvas: Canvas, l: Float, t: Float, s: Float) {
        val r = s * 0.09f
        rectF.set(l + s * 0.34f, t + s * 0.32f, l + s * 0.82f, t + s * 0.84f)
        canvas.drawRoundRect(rectF, r, r, strokePaint)
        path.moveTo(l + s * 0.64f, t + s * 0.32f)
        path.lineTo(l + s * 0.64f, t + s * 0.18f)
        path.lineTo(l + s * 0.20f, t + s * 0.18f)
        path.lineTo(l + s * 0.20f, t + s * 0.68f)
        path.lineTo(l + s * 0.34f, t + s * 0.68f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawUndo(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.36f, t + s * 0.24f)
        path.lineTo(l + s * 0.18f, t + s * 0.42f)
        path.lineTo(l + s * 0.36f, t + s * 0.60f)
        canvas.drawPath(path, strokePaint)
        rectF.set(l + s * 0.22f, t + s * 0.42f, l + s * 0.82f, t + s * 0.82f)
        canvas.drawArc(rectF, 270f, 150f, false, strokePaint)
        canvas.drawLine(l + s * 0.22f, t + s * 0.42f, l + s * 0.56f, t + s * 0.42f, strokePaint)
    }

    private fun drawArrowLeft(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.64f, t + s * 0.22f)
        path.lineTo(l + s * 0.32f, t + s * 0.50f)
        path.lineTo(l + s * 0.64f, t + s * 0.78f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawArrowRight(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.36f, t + s * 0.22f)
        path.lineTo(l + s * 0.68f, t + s * 0.50f)
        path.lineTo(l + s * 0.36f, t + s * 0.78f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawArrowUp(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.22f, t + s * 0.64f)
        path.lineTo(l + s * 0.50f, t + s * 0.32f)
        path.lineTo(l + s * 0.78f, t + s * 0.64f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawArrowDown(canvas: Canvas, l: Float, t: Float, s: Float) {
        path.moveTo(l + s * 0.22f, t + s * 0.36f)
        path.lineTo(l + s * 0.50f, t + s * 0.68f)
        path.lineTo(l + s * 0.78f, t + s * 0.36f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawMoveStart(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawLine(l + s * 0.24f, t + s * 0.24f, l + s * 0.24f, t + s * 0.76f, strokePaint)
        path.moveTo(l + s * 0.72f, t + s * 0.24f)
        path.lineTo(l + s * 0.42f, t + s * 0.50f)
        path.lineTo(l + s * 0.72f, t + s * 0.76f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawMoveEnd(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawLine(l + s * 0.76f, t + s * 0.24f, l + s * 0.76f, t + s * 0.76f, strokePaint)
        path.moveTo(l + s * 0.28f, t + s * 0.24f)
        path.lineTo(l + s * 0.58f, t + s * 0.50f)
        path.lineTo(l + s * 0.28f, t + s * 0.76f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawSelectRange(canvas: Canvas, l: Float, t: Float, s: Float) {
        canvas.drawLine(l + s * 0.22f, t + s * 0.20f, l + s * 0.22f, t + s * 0.80f, strokePaint)
        canvas.drawLine(l + s * 0.78f, t + s * 0.20f, l + s * 0.78f, t + s * 0.80f, strokePaint)
        rectF.set(l + s * 0.34f, t + s * 0.34f, l + s * 0.66f, t + s * 0.66f)
        canvas.drawRoundRect(rectF, s * 0.06f, s * 0.06f, strokePaint)
    }
}

/**
 * Lightweight Drawable wrapper for sub-panel headers and `ToolsPanelView` tiles.
 */
class ImeVectorIconDrawable(
    private val icon: ImeVectorIcon,
    private var tintColor: Int,
    private val iconSizePx: Int,
) : Drawable() {

    private val painter = ImeVectorIconPainter()
    private var currentAlpha: Int = 255

    override fun getIntrinsicWidth(): Int = iconSizePx
    override fun getIntrinsicHeight(): Int = iconSizePx

    override fun draw(canvas: Canvas) {
        val b = bounds
        val size = minOf(b.width(), b.height()).toFloat().coerceAtLeast(1f)
        painter.draw(
            canvas = canvas,
            icon = icon,
            cx = b.exactCenterX(),
            cy = b.exactCenterY(),
            sizePx = size,
            color = tintColor,
            alpha = currentAlpha,
        )
    }

    override fun setAlpha(alpha: Int) {
        currentAlpha = alpha.coerceIn(0, 255)
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
