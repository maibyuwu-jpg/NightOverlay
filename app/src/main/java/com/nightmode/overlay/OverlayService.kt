package com.nightmode.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.View
import android.view.WindowManager

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var prefs: SharedPreferences
    private var overlay: View? = null
    private var params: WindowManager.LayoutParams? = null

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        applySettings()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
        startForeground(1, buildNotification())
        addOverlay()
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    private fun addOverlay() {
        val view = View(this)
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        overlay = view
        params = lp
        applySettings()
        wm.addView(view, lp)
    }

    private fun applySettings() {
        val view = overlay ?: return
        val lp = params ?: return
        val color = prefs.getInt(MainActivity.KEY_COLOR, Color.parseColor("#0A1A5C"))
        val strength = prefs.getInt(MainActivity.KEY_STRENGTH, 45)
        view.setBackgroundColor(color)
        lp.alpha = (strength.coerceIn(5, 80)) / 100f
        if (view.isAttachedToWindow) {
            wm.updateViewLayout(view, lp)
        }
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Night Overlay", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Ночной режим включён")
            .setContentText("Нажми, чтобы настроить")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        overlay?.let { if (it.isAttachedToWindow) wm.removeView(it) }
        overlay = null
        prefs.edit().putBoolean(MainActivity.KEY_ENABLED, false).apply()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "night_overlay"
    }
}
