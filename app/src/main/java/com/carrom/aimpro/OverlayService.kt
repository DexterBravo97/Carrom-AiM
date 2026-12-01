package com.carrom.aimpro

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.abs

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var config: AimConfig
    private var canvasView: AimCanvasView? = null
    private var hudContainer: LinearLayout? = null
    private var panelLayout: LinearLayout? = null
    private var bubbleView: TextView? = null

    private val channelId = "carrom_aim_overlay_channel"
    private val notifId = 2001

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundSafe()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        config = AimConfig.load(this)

        addAimCanvasOverlay()
        addFloatingHud()
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun addAimCanvasOverlay() {
        val view = AimCanvasView(this, config)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        windowManager.addView(view, params)
        canvasView = view
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addFloatingHud() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24, 14, 24, 14)
            background = GradientDrawable().apply {
                cornerRadius = 40f
                setColor(Color.parseColor("#DD141824"))
                setStroke(2, Color.parseColor("#00E5FF"))
            }
        }

        val bubble = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(0, 0, 20, 0)
        }
        updateBubbleLabel(bubble)

        val btnTune = TextView(this).apply {
            text = "Tune"
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 12f
            setPadding(16, 4, 4, 4)
        }

        headerRow.addView(bubble)
        headerRow.addView(btnTune)

        val panel = buildCalibrationPanel()
        panel.visibility = View.GONE

        btnTune.setOnClickListener {
            panel.visibility = if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        container.addView(headerRow)
        container.addView(panel)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 220
        }

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        bubble.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    windowManager.updateViewLayout(container, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        config.aimEnabled = !config.aimEnabled
                        config.save(this@OverlayService)
                        updateBubbleLabel(bubble)
                        canvasView?.invalidate()
                    }
                    true
                }
                else -> false
            }
        }

        windowManager.addView(container, params)
        hudContainer = container
        panelLayout = panel
        bubbleView = bubble
    }

    private fun buildCalibrationPanel(): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 20)
            background = GradientDrawable().apply {
                cornerRadius = 24f
                setColor(Color.parseColor("#E610131C"))
                setStroke(2, Color.parseColor("#334155"))
            }
        }

        fun addSlider(label: String, max: Int, initial: Int, onChange: (Int) -> Unit) {
            val tv = TextView(this).apply {
                text = "$label: $initial"
                setTextColor(Color.LTGRAY)
                textSize = 11f
            }
            val sb = SeekBar(this).apply {
                this.max = max
                progress = initial.coerceIn(0, max)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, p: Int, fromUser: Boolean) {
                        tv.text = "$label: $p"
                        onChange(p)
                        config.save(this@OverlayService)
                        canvasView?.invalidate()
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                })
            }
            panel.addView(tv)
            panel.addView(sb)
        }

        addSlider("Angle", 360, ((config.aimAngleDeg + 180f).toInt())) { p ->
            config.aimAngleDeg = (p - 180).toFloat()
        }
        addSlider("Striker X", 100, (config.strikerX * 100).toInt()) { p ->
            config.strikerX = p / 100f
        }
        addSlider("Striker Y", 100, (config.strikerY * 100).toInt()) { p ->
            config.strikerY = p / 100f
        }
        addSlider("Board Top", 50, (config.boardTop * 100).toInt()) { p ->
            config.boardTop = p / 100f
        }
        addSlider("Board Bottom", 100, (config.boardBottom * 100).toInt()) { p ->
            config.boardBottom = (p / 100f).coerceAtLeast(config.boardTop + 0.1f)
        }
        addSlider("Bounces", 5, config.reflections) { p ->
            config.reflections = p
        }

        return panel
    }

    private fun updateBubbleLabel(bubble: TextView) {
        bubble.text = if (config.aimEnabled) "AiM: ON" else "AiM: OFF"
    }

    private fun startForegroundSafe() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Carrom AiM Overlay",
                NotificationManager.IMPORTANCE_LOW
            )
            manager?.createNotificationChannel(channel)
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val notification: Notification = builder
            .setContentTitle("Carrom AiM Pro")
            .setContentText("Overlay HUD running")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(notifId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(notifId, notification)
        }
    }

    override fun onDestroy() {
        canvasView?.let { safeRemoveView(it) }
        hudContainer?.let { safeRemoveView(it) }
        canvasView = null
        hudContainer = null
        panelLayout = null
        bubbleView = null
        super.onDestroy()
    }

    private fun safeRemoveView(view: View) {
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
        }
    }
}
