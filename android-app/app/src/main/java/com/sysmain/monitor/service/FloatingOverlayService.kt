package com.sysmain.monitor.service

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.sysmain.monitor.data.TelemetryRepository
import java.util.Locale
import kotlin.math.roundToInt

class FloatingOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var rootView: LinearLayout? = null
    private var titleView: TextView? = null
    private var statsView: TextView? = null
    private lateinit var repository: TelemetryRepository
    private val handler = Handler(Looper.getMainLooper())

    private var showCpu = true
    private var showRam = true
    private var showNet = true
    private var showBattery = true
    private var compactPill = false
    private var snapToEdges = true
    private var opacityPct = 88

    private val ticker = object : Runnable {
        override fun run() {
            val snap = repository.sampleSnapshot()
            val parts = ArrayList<String>(5)
            if (showCpu) parts.add("CPU  ${snap.cpuTotal}%")
            if (showRam) parts.add(String.format(Locale.US, "RAM  %.1f GB", snap.ramUsedGb))
            if (showNet) parts.add("NET  ${snap.netDownKbps} KB/s")
            val temp = snap.batteryTempC ?: snap.cpuTempC
            if (temp != null) parts.add(String.format(Locale.US, "TMP  %.0f°C", temp))
            if (showBattery) {
                parts.add(snap.batteryWatts?.let { String.format(Locale.US, "PWR  %.1fW", it) } ?: "BAT  ${snap.batteryPct}%")
            }

            statsView?.text = if (compactPill) {
                parts.joinToString(" | ").replace("  ", " ")
            } else {
                parts.joinToString("\n")
            }
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = TelemetryRepository(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent != null) {
            showCpu = intent.getBooleanExtra("showCpu", true)
            showRam = intent.getBooleanExtra("showRam", true)
            showNet = intent.getBooleanExtra("showNet", true)
            showBattery = intent.getBooleanExtra("showBattery", true)
            compactPill = intent.getBooleanExtra("compactPill", false)
            snapToEdges = intent.getBooleanExtra("snapToEdges", true)
            opacityPct = intent.getIntExtra("opacity", 88).coerceIn(20, 100)
        }

        if (rootView == null) {
            createOverlay()
        } else {
            applyStyle()
        }

        handler.removeCallbacks(ticker)
        handler.post(ticker)
        return START_STICKY
    }

    private fun createOverlay() {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 16)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "● SYSMAIN"
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setTextColor(Color.parseColor("#B3C5FF"))
        }

        val closeBtn = TextView(this).apply {
            text = "   ✕"
            textSize = 12f
            setTextColor(Color.parseColor("#C8CBD8"))
            setOnClickListener { stopSelf() }
        }

        headerRow.addView(title)
        headerRow.addView(closeBtn)

        val stats = TextView(this).apply {
            text = "Sampling..."
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#E2E2EB"))
        }

        container.addView(headerRow)
        container.addView(stats)

        rootView = container
        titleView = title
        statsView = stats
        applyStyle()

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 180
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).roundToInt()
                    params.y = initialY + (event.rawY - touchY).roundToInt()
                    wm.updateViewLayout(container, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (snapToEdges) {
                        val screenW = resources.displayMetrics.widthPixels
                        val mid = params.x + (container.width / 2)
                        params.x = if (mid > screenW / 2) maxOf(16, screenW - container.width - 16) else 16
                        wm.updateViewLayout(container, params)
                    }
                    true
                }
                else -> false
            }
        }

        wm.addView(container, params)
    }

    private fun applyStyle() {
        val alpha = ((opacityPct / 100f) * 255).roundToInt().coerceIn(51, 255)
        val bg = GradientDrawable().apply {
            cornerRadius = 32f
            setColor(Color.argb(alpha, 24, 27, 36))
            setStroke(2, Color.parseColor("#4F566B"))
        }
        rootView?.background = bg
        titleView?.visibility = if (compactPill) View.GONE else View.VISIBLE
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        rootView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        rootView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
