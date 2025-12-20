package com.android.debugger.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.android.debugger.MainActivity
import com.android.debugger.R

class FloatingButtonService : Service() {

    private val tag = "FloatingButtonService"
    private lateinit var windowManager: WindowManager
    private var floatingView: View? = null
    private var screenshotCallback: (() -> Unit)? = null

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val CHANNEL_ID = "floating_button_channel"
        const val NOTIFICATION_ID = 1001

        var instance: FloatingButtonService? = null
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        Log.d(tag, "FloatingButtonService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(tag, "onStartCommand: action = ${intent?.action}")
        when (intent?.action) {
            ACTION_START -> {
                Log.d(tag, "Starting floating button service")
                createNotificationChannel()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(
                        NOTIFICATION_ID,
                        createNotification(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        createNotification(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, createNotification())
                }
                showFloatingButton()
            }

            ACTION_STOP -> {
                Log.d(tag, "Stopping floating button service")
                stopSelf()
            }
        }
        return START_STICKY
    }

    fun setScreenshotCallback(callback: () -> Unit) {
        screenshotCallback = callback
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showFloatingButton() {
        if (floatingView != null) {
            Log.d(tag, "Floating view already exists, skipping")
            return
        }

        Log.d(tag, "Creating floating button view")
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        // Create the floating button programmatically
        floatingView = createFloatingButton()
        Log.d(tag, "Floating view created successfully")

        // Set up layout parameters
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = 0
        params.y = 100

        // Add view to window
        try {
            windowManager.addView(floatingView, params)
            Log.d(tag, "Floating view added to window successfully at x=${params.x}, y=${params.y}")
        } catch (e: Exception) {
            Log.e(tag, "Error adding floating view to window", e)
            floatingView = null
            return
        }

        // Variables for dragging
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        floatingView?.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY

                    // If moved more than 10 pixels, consider it dragging
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                        isDragging = true
                    }

                    params.x = initialX + dx.toInt()
                    params.y = initialY + dy.toInt()
                    windowManager.updateViewLayout(floatingView, params)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        // It was a click, not a drag
                        handleScreenshotClick()
                    }
                    true
                }

                else -> false
            }
        }

        Log.d(tag, "Floating button shown")
    }

    private fun createFloatingButton(): View {
        // Create ImageView for the button
        val button = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_menu_camera)
            val size = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                56f,
                resources.displayMetrics
            ).toInt()
            layoutParams = WindowManager.LayoutParams(size, size)

            // Create circular background
            val background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FF6200EE"))
            }
            this.background = background

            // Add padding and tint
            val padding = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                12f,
                resources.displayMetrics
            ).toInt()
            setPadding(padding, padding, padding, padding)
            setColorFilter(Color.WHITE)

            // Add elevation/shadow
            elevation = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                8f,
                resources.displayMetrics
            )
        }

        return button
    }

    private fun handleScreenshotClick() {
        Log.d(tag, "Screenshot button clicked")
        screenshotCallback?.invoke() ?: run {
            Toast.makeText(this, "Screenshot callback not set", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Floating Screenshot Button",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows floating screenshot capture button"
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Screenshot Button Active")
            .setContentText("Tap the floating button to capture screen")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun removeFloatingButton() {
        floatingView?.let {
            windowManager.removeView(it)
            floatingView = null
            Log.d(tag, "Floating button removed")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        removeFloatingButton()
        instance = null
        Log.d(tag, "FloatingButtonService destroyed")
    }

    override fun onBind(intent: Intent?): IBinder? = null
}