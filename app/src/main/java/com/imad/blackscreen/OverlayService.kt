package com.imad.blackscreen

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var blackView: View? = null
    private var edgeView: View? = null
    private var startY = 0f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startAsForeground()
        createEdgeStrip()
        showBlack()
    }

    private fun startAsForeground() {
        val channelId = "blackscreen"
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(channelId, "Black screen", NotificationManager.IMPORTANCE_LOW)
        )
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("Black screen is running")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
    }

    private fun overlayParams(height: Int, touchable: Boolean): WindowManager.LayoutParams {
        var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        if (!touchable) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP }
    }

    private fun showBlack() {
        if (blackView != null) return
        val view = View(this)
        view.setBackgroundColor(Color.BLACK)
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> startY = event.rawY
                MotionEvent.ACTION_UP -> {
                    if (startY - event.rawY > 150) hideBlack()
                }
            }
            true
        }
        windowManager.addView(view, overlayParams(WindowManager.LayoutParams.MATCH_PARENT, true))
        blackView = view
    }

    private fun hideBlack() {
        blackView?.let { windowManager.removeView(it) }
        blackView = null
    }

    private fun createEdgeStrip() {
        val strip = View(this)
        strip.setBackgroundColor(Color.TRANSPARENT)
        var downY = 0f
        strip.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> downY = event.rawY
                MotionEvent.ACTION_UP -> {
                    if (event.rawY - downY > 150) showBlack()
                }
            }
            true
        }
        windowManager.addView(strip, overlayParams(60, true))
        edgeView = strip
    }

    override fun onDestroy() {
        hideBlack()
        edgeView?.let { windowManager.removeView(it) }
        edgeView = null
        super.onDestroy()
    }
}
