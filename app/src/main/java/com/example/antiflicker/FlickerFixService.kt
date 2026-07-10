package com.example.antiflicker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat

class FlickerFixService : Service() {

    companion object {
        var isRunning = false
    }

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private val handler = Handler(Looper.getMainLooper())
    private var frameCount = 0
    private val updateRunnable = object : Runnable {
        override fun run() {
            frameCount = (frameCount + 1) % 30
            val ratio = if (frameCount < 15) frameCount / 15f else (30 - frameCount) / 15f
            // 0~255 대신 3~5 (약 1%~2% 투명도) 사이로 극단적으로 낮춤
            val alpha = 3 + (ratio * 2).toInt()
            val color = Color.argb(alpha, 0, 0, 0)
            
            if (::overlayView.isInitialized) {
                overlayView.setBackgroundColor(color)
                overlayView.invalidate()
            }
            handler.postDelayed(this, 16)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(1, createNotification())

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        overlayView = View(this)
        overlayView.setBackgroundColor(Color.BLACK)

        val layoutParams = WindowManager.LayoutParams(
            8, 8, // 1픽셀은 너무 작아 안 보이므로, 시계의 콜론(:) 크기에 맞춤
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )

        layoutParams.gravity = Gravity.TOP or Gravity.START
        layoutParams.x = 130 // 좌측에서부터의 거리 (시계 콜론 위치 대략적 맞춤)
        layoutParams.y = 35  // 상단에서부터의 거리

        windowManager.addView(overlayView, layoutParams)

        // 백그라운드에서도 애니메이션이 멈추지 않도록 Handler 기반 갱신 사용
        handler.post(updateRunnable)

        isRunning = true
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(updateRunnable)
        if (::overlayView.isInitialized) {
            windowManager.removeView(overlayView)
        }
        isRunning = false
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY // 서비스가 종료되면 다시 시작되도록
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "FlickerChannel",
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification() = NotificationCompat.Builder(this, "FlickerChannel")
        .setContentTitle(getString(R.string.notification_title))
        .setContentText(getString(R.string.notification_text))
        .setSmallIcon(android.R.drawable.ic_menu_view)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .build()
}
