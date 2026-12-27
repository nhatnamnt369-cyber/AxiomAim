 package ai.axiom.aim

import android.graphics.Bitmap

object Vision {

    data class Hit(val x: Float, val y: Float, val score: Int)

    fun findTarget(bmp: Bitmap, cx: Float, cy: Float, radius: Float, minScore: Int): Hit? {
        val w = bmp.width
        val h = bmp.height
        val step = if (w > 720) 2 else 1
        val sx = w.toFloat() / 720f
        val sy = h.toFloat() / 1280f
        val ccx = cx / sx
        val ccy = cy / sy
        val rr = radius / sx

        val col = IntArray(w)
        var best = 0
        var bx = 0f
        var by = 0f

        var y = (ccy - rr).toInt().coerceAtLeast(0)
        val yEnd = (ccy + rr).toInt().coerceAtMost(h - 1)
        while (y <= yEnd) {
            var run = 0
            var runSum = 0f
            var x = (ccx - rr).toInt().coerceAtLeast(0)
            val xEnd = (ccx + rr).toInt().coerceAtMost(w - 1)
            while (x <= xEnd) {
                val c = bmp.getPixel(x, y)
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                if (r > 140 && g < 85 && b < 85) {
                    run++
                    runSum += x
                } else {
                    if (run in 6..90) {
                        val mid = (runSum / run).toInt()
                        if (mid < w) col[mid]++
                        val sc = run
                        if (sc > best) {
                            best = sc
                            bx = runSum / run
                            by = y.toFloat()
                        }
                    }
                    run = 0
                    runSum = 0f
                }
                x += step
            }
            y += step
        }

        if (best < minScore) return null
        return Hit(bx * sx, by * sy, best)
    }
}
