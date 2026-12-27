package ai.axiom.aim

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {

    private val reqProj = 12

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 13)
        }

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        fun label(t: String) = TextView(this).apply {
            text = t; textSize = 15f; setPadding(0, 28, 0, 8)
        }

        fun slider(t: String, max: Int, def: Int, cb: (Int) -> Unit) {
            val tv = label(t)
            box.addView(tv)
            box.addView(SeekBar(this).apply {
                this.max = max; progress = def
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) {
                        cb(p)
                        tv.text = t.substringBefore(" ") + " " + p
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            })
        }

        val st = SettingsState(this)

        slider("do manh", 60, (st.gain * 10).toInt()) { st.gain = it / 10f }
        slider("deadband", 40, st.deadband.toInt()) { st.deadband = it.toFloat() }
        slider("ban kinh", 700, st.radius.toInt()) { st.radius = it.toFloat() }

        box.addView(Button(this).apply {
            text = "1. cap quyen noi tren ung dung"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        })

        box.addView(Button(this).apply {
            text = "2. bat dich vu tro nang"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        box.addView(Button(this).apply {
            text = "3. bat dau"
            setOnClickListener {
                val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                startActivityForResult(mpm.createScreenCaptureIntent(), reqProj)
            }
        })

        box.addView(Button(this).apply {
            text = "dung"
            setOnClickListener { stopService(Intent(this@MainActivity, AssistService::class.java)) }
        })

        setContentView(box)
    }

    override fun onActivityResult(r: Int, c: Int, d: Intent?) {
        super.onActivityResult(r, c, d)
        if (r == reqProj && c == RESULT_OK && d != null) {
            val i = Intent(this, AssistService::class.java)
            i.putExtra("data", d)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
        }
    }
}
