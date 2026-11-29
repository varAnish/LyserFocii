package com.example.blocker

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
import kotlin.math.roundToInt

class FocusOverlayManager(
    private val context: Context,
    private val onAbandonRequested: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null
    private var countdownText: TextView? = null
    private var blockedAppText: TextView? = null

    val isShowing: Boolean
        get() = overlayView != null

    fun showOrUpdate(appLabel: String, remainingFormatted: String) {
        if (!InstalledAppsHelper.hasOverlayPermission(context)) return
        mainHandler.post {
            if (overlayView != null) {
                countdownText?.text = remainingFormatted
                blockedAppText?.text = "$appLabel is shielded during your focus session."
                return@post
            }

            val dp = context.resources.displayMetrics.density
            fun Int.dpPx(): Int = (this * dp).roundToInt()

            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(28.dpPx(), 48.dpPx(), 28.dpPx(), 48.dpPx())
                setBackgroundColor(Color.parseColor("#E608120D"))
            }

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(26.dpPx(), 32.dpPx(), 26.dpPx(), 28.dpPx())
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(
                        Color.parseColor("#CC142C21"),
                        Color.parseColor("#CC0D1F17")
                    )
                ).apply {
                    cornerRadius = 28f * dp
                    setStroke((1.5f * dp).roundToInt(), Color.parseColor("#664ADE80"))
                }
            }

            val badge = TextView(context).apply {
                text = "LYSERFOCII SHIELD"
                textSize = 11f
                setTextColor(Color.parseColor("#4ADE80"))
                typeface = Typeface.DEFAULT_BOLD
                letterSpacing = 0.14f
                gravity = Gravity.CENTER
                setPadding(14.dpPx(), 6.dpPx(), 14.dpPx(), 6.dpPx())
                background = GradientDrawable().apply {
                    cornerRadius = 20f * dp
                    setColor(Color.parseColor("#264ADE80"))
                }
            }

            val title = TextView(context).apply {
                text = "Stay Rooted in Focus"
                textSize = 24f
                setTextColor(Color.parseColor("#ECFDF5"))
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, 18.dpPx(), 0, 8.dpPx())
            }

            val appMsg = TextView(context).apply {
                text = "$appLabel is shielded during your focus session."
                textSize = 15f
                setTextColor(Color.parseColor("#9AC2AE"))
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 20.dpPx())
            }.also { blockedAppText = it }

            val timerView = TextView(context).apply {
                text = remainingFormatted
                textSize = 42f
                setTextColor(Color.parseColor("#FFFFFF"))
                typeface = Typeface.MONOSPACE
                gravity = Gravity.CENTER
                setPadding(0, 4.dpPx(), 0, 26.dpPx())
            }.also { countdownText = it }

            val returnBtn = Button(context).apply {
                text = "Return to LyserFocii"
                textSize = 15f
                isAllCaps = false
                setTextColor(Color.parseColor("#062014"))
                typeface = Typeface.DEFAULT_BOLD
                setPadding(24.dpPx(), 14.dpPx(), 24.dpPx(), 14.dpPx())
                background = GradientDrawable().apply {
                    cornerRadius = 18f * dp
                    setColor(Color.parseColor("#4ADE80"))
                }
                setOnClickListener {
                    dismiss()
                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    context.startActivity(launchIntent)
                }
            }

            val abandonBtn = Button(context).apply {
                text = "Abandon & Wither Plant"
                textSize = 13f
                isAllCaps = false
                setTextColor(Color.parseColor("#F87171"))
                setBackgroundColor(Color.TRANSPARENT)
                setPadding(16.dpPx(), 14.dpPx(), 16.dpPx(), 8.dpPx())
                setOnClickListener {
                    dismiss()
                    onAbandonRequested()
                }
            }

            val buttonParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 10.dpPx()
            }

            card.addView(badge)
            card.addView(title)
            card.addView(appMsg)
            card.addView(timerView)
            card.addView(returnBtn, buttonParams)
            card.addView(abandonBtn, buttonParams)

            val cardParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            root.addView(card, cardParams)

            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
            }

            runCatching {
                windowManager.addView(root, params)
                overlayView = root
            }
        }
    }

    fun dismiss() {
        mainHandler.post {
            overlayView?.let { view ->
                runCatching { windowManager.removeView(view) }
            }
            overlayView = null
            countdownText = null
            blockedAppText = null
        }
    }
}
