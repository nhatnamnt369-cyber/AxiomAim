package ai.axiom.aim

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class Injector : AccessibilityService() {

    companion object {
        @Volatile var inst: Injector? = null
        @Volatile var busy = false
    }

    override fun onServiceConnected() {
        inst = this
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        inst = null
        super.onDestroy()
    }

    fun nudge(fromX: Float, fromY: Float, toX: Float, toY: Float, ms: Long) {
        if (busy) return
        busy = true
        val p = Path()
        p.moveTo(fromX, fromY)
        p.lineTo(toX, toY)
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, ms))
            .build()
        val ok = dispatchGesture(g, object : GestureResultCallback() {
            override fun onCompleted(d: GestureDescription?) { busy = false }
            override fun onCancelled(d: GestureDescription?) { busy = false }
        }, null)
        if (!ok) busy = false
    }
}
