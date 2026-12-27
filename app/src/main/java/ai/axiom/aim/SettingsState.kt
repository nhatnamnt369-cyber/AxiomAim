 package ai.axiom.aim

import android.content.Context

class SettingsState(c: Context) {
    private val p = c.getSharedPreferences("ax", 0)
    var gain: Float
        get() = p.getFloat("g", 2.2f)
        set(v) { p.edit().putFloat("g", v).apply() }
    var deadband: Float
        get() = p.getFloat("d", 6f)
        set(v) { p.edit().putFloat("d", v).apply() }
    var radius: Float
        get() = p.getFloat("r", 320f)
        set(v) { p.edit().putFloat("r", v).apply() }
}
