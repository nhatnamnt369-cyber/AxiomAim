package ai.axiom.aim

import android.content.Context
import android.graphics.*
import android.view.View

class CrossView(c: Context) : View(c) {

    @Volatile var hit = false

    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        ring.color = if (hit) 0xFF22C55E.toInt() else 0x99FFFFFF.toInt()
        dot.color = ring.color
        canvas.drawCircle(cx, cy, 22f, ring)
        canvas.drawCircle(cx, cy, 3f, dot)
    }

    fun redraw() { postInvalidateOnAnimation() }
}
