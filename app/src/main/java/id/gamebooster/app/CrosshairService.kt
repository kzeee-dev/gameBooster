package id.gamebooster.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager

/**
 * Menampilkan crosshair sebagai overlay di tengah layar.
 * Jendela overlay tidak bisa disentuh (FLAG_NOT_TOUCHABLE), jadi sentuhan tetap sampai ke game.
 */
class CrosshairService : Service() {

    companion object {
        @Volatile
        var running = false
        const val ACTION_STOP = "id.gamebooster.app.STOP_CROSSHAIR"
        private const val CHANNEL = "crosshair"
        private const val NOTIF_ID = 42
    }

    private var wm: WindowManager? = null
    private var view: CrosshairView? = null
    private var lp: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        goForeground()
        if (!Settings.canDrawOverlays(this) || !showOrUpdate()) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        running = true
        return START_NOT_STICKY
    }

    private fun goForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Crosshair", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0,
            Intent(this, CrosshairService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Crosshair aktif")
            .setContentText("Ketuk Matikan untuk menghapus titik bidik")
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_launcher_foreground),
                    "Matikan",
                    stop
                ).build()
            )
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun buildParams(cfg: CrosshairConfig, d: Float): WindowManager.LayoutParams {
        val size = (96 * d).toInt()
        return WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            y = (cfg.offsetYdp * d).toInt()
            // Android 12+ memblokir sentuhan yang menembus overlay dengan opasitas di atas 0.8.
            alpha = 0.8f
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }

    private fun showOrUpdate(): Boolean = try {
        val cfg = CrosshairConfig.load(this)
        val d = resources.displayMetrics.density
        val manager = wm ?: (getSystemService(WINDOW_SERVICE) as WindowManager).also { wm = it }
        val v = view
        if (v == null) {
            val nv = CrosshairView(this)
            nv.setConfig(cfg)
            val params = buildParams(cfg, d)
            manager.addView(nv, params)
            view = nv
            lp = params
        } else {
            v.setConfig(cfg)
            lp?.let {
                it.y = (cfg.offsetYdp * d).toInt()
                manager.updateViewLayout(v, it)
            }
        }
        true
    } catch (_: Throwable) {
        false
    }

    override fun onDestroy() {
        running = false
        try {
            view?.let { wm?.removeView(it) }
        } catch (_: Throwable) {
        }
        view = null
        super.onDestroy()
    }
}
