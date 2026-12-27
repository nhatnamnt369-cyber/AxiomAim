package ai.axiom.aim

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.*
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.view.Gravity
import android.view.WindowManager

class AssistService : Service() {

    private var proj: MediaProjection? = null
    private var reader: ImageReader? = null
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private var wm: WindowManager? = null
    private var cross: CrossView? = null
    private var sw = 0
    private var sh = 0
    private var busy = false

    var gain = 2.2f
    var deadband = 6f
    var radius = 320f
    var offsetY = 10f
    var minScore = 14

    override fun onBind(i: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val st = SettingsState(this)
        gain = st.gain
        deadband = st.deadband
        radius = st.radius
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val dm = resources.displayMetrics
        sw = dm.widthPixels
        sh = dm.heightPixels

        val res = intent?.getParcelableExtra<Intent>("data")
        if (res == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        startProjection(res)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(7, buildNote(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(7, buildNote())
        }
        showCross()

        thread = HandlerThread("ax").also { it.start() }
        handler = Handler(thread!!.looper)
        handler?.postDelayed(::loop, 400)
        return START_STICKY
    }

    private fun buildNote(): Notification {
        val ch = "ax"
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(ch, "AXIOM", NotificationManager.IMPORTANCE_LOW))
        }
        return Notification.Builder(this, ch)
            .setContentTitle("AXIOM AIM")
            .setContentText("dang chay")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
    }

    private fun startProjection(data: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        proj = mpm.getMediaProjection(Activity.RESULT_OK, data)
        reader = ImageReader.newInstance(sw, sh, PixelFormat.RGBA_8888, 2)
        proj?.createVirtualDisplay("ax", sw, sh, resources.displayMetrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader!!.surface, null, null)
    }

    private fun showCross() {
        val v = CrossView(this)
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP or Gravity.START
        wm?.addView(v, lp)
        cross = v
    }

    private fun loop() {
        if (busy) { handler?.postDelayed(::loop, 20); return }
        val img = reader?.acquireLatestImage()
        if (img == null) { handler?.postDelayed(::loop, 20); return }
        busy = true

        var bmp: Bitmap? = null
        try {
            val plane = img.planes[0]
            plane.buffer.rewind()
            val w = plane.rowStride / plane.pixelStride
            bmp = Bitmap.createBitmap(w, img.height, Bitmap.Config.ARGB_8888)
            bmp.copyPixelsFromBuffer(plane.buffer)

            val cx = sw / 2f
            val cy = sh / 2f
            val hit = Vision.findTarget(bmp, cx, cy, radius, minScore)
            cross?.hit = hit != null
            cross?.redraw()
            if (hit != null) {
                val tx = hit.x
                val ty = hit.y + offsetY
                var dx = (tx - cx) / gain
                var dy = (ty - cy) / gain
                val d = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                if (d > deadband) {
                    val cap = 26f
                    if (d > cap) { dx = dx / d * cap; dy = dy / d * cap }
                    Injector.inst?.nudge(cx, cy, cx + dx, cy + dy, 26)
                }
            }
        } catch (e: Exception) {
            cross?.hit = false
            cross?.redraw()
        } finally {
            bmp?.recycle()
            img.close()
        }

        busy = false
        handler?.postDelayed(::loop, 28)
    }

    override fun onDestroy() {
        handler?.removeCallbacksAndMessages(null)
        thread?.quitSafely()
        cross?.let { runCatching { wm?.removeView(it) } }
        reader?.close()
        proj?.stop()
        super.onDestroy()
    }
}
