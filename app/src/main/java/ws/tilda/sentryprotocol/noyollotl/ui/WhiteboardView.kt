package ws.tilda.sentryprotocol.noyollotl.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class WhiteboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    // Stroke model

    private class Stroke(val path: Path, val paint: Paint)

    private val strokes = mutableListOf<Stroke>()
    private val undone = mutableListOf<Stroke>()
    private var current: Stroke? = null

    private var color = Color.BLACK
    private var strokeWidth = 8f
    private var eraser = false

    var drawingEnabled = true

    private val basePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = true
    }

    init {
        setBackgroundColor(Color.WHITE)
    }

    // Tools

    fun setColor(value: Int) {
        color = value
    }

    fun setStrokeWidth(value: Float) {
        strokeWidth = value
    }

    fun setEraser(value: Boolean) {
        eraser = value
    }

    fun undo() {
        strokes.removeLastOrNull()?.let { undone.add(it) }
        invalidate()
    }

    fun redo() {
        undone.removeLastOrNull()?.let { strokes.add(it) }
        invalidate()
    }

    fun clear() {
        strokes.clear()
        undone.clear()
        current = null
        invalidate()
    }

    // Paint

    private fun strokePaint(): Paint = Paint(basePaint).apply {
        color = if (eraser) Color.WHITE else this@WhiteboardView.color
        strokeWidth = this@WhiteboardView.strokeWidth
    }

    // Touch

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!drawingEnabled) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                current = Stroke(Path().apply { moveTo(event.x, event.y) }, strokePaint())
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                current?.path?.lineTo(event.x, event.y)
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                current?.let { strokes.add(it) }
                current = null
                undone.clear()
                invalidate()
            }
        }
        return true
    }

    // Draw

    override fun onDraw(canvas: Canvas) {
        strokes.forEach { canvas.drawPath(it.path, it.paint) }
        current?.let { canvas.drawPath(it.path, it.paint) }
    }
}
