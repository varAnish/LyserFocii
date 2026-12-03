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
import android.view.KeyEvent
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
    private var badgeText: TextView? = null
    private var abandonButtonView: Button? = null

    val isShowing: Boolean
        get() = overlayView != null

    fun showOrUpdate(
        appLabel: String,
        remainingFormatted: String,
        strictMode: Boolean = true,
        strictSession: Boolean = false
    ) {
        if (!InstalledAppsHelper.hasOverlayPermission(context)) return
        mainHandler.post {
            val existing = overlayView
            if (existing != null && existing.isAttachedToWindow) {
                countdownText?.text = remainingFormatted
                badgeText?.text = when {
                    strictSession -> "STRICT SESSION LOCKED"
                    strictMode -> "STRICT FOCUS SHIELD"
                    else -> "LYSERFOCII SHIELD"
                }
                blockedAppText?.text = if (strictSession) {
                    "$appLabel is blocked. Strict Deep Work is active and cannot be exited early."
                } else {
                    "$appLabel is locked while your focus session is active. End the session to open it."
                }
                abandonButtonView?.visibility = if (strictSession) View.GONE else View.VISIBLE
                return@post
            }
            if (existing != null) {
                runCatching { windowManager.removeView(existing) }
                overlayView = null
            }

            val dp = context.resources.displayMetrics.density
            fun Int.dpPx(): Int = (this * dp).roundToInt()

            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(28.dpPx(), 48.dpPx(), 28.dpPx(), 48.dpPx())
                setBackgroundColor(Color.parseColor("#F207110C"))
                isClickable = true
                isFocusable = true
                isFocusableInTouchMode = true
                setOnKeyListener { _, keyCode, event ->
                    if (keyCode == KeyEvent.KEYCODE_BACK) {
                        if (event.action == KeyEvent.ACTION_UP) {
                            launchMainActivity()
                        }
                        true
                    } else {
                        false
                    }
                }
            }

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(26.dpPx(), 32.dpPx(), 26.dpPx(), 28.dpPx())
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(
                        Color.parseColor("#E6142C21"),
                        Color.parseColor("#E60C1D15")
                    )
                ).apply {
                    cornerRadius = 28f * dp
                    setStroke((1.5f * dp).roundToInt(), Color.parseColor("#884ADE80"))
                }
            }

            val badge = TextView(context).apply {
                text = when {
                    strictSession -> "STRICT SESSION LOCKED"
                    strictMode -> "STRICT FOCUS SHIELD"
                    else -> "LYSERFOCII SHIELD"
                }
                textSize = 11f
                setTextColor(Color.parseColor("#4ADE80"))
                typeface = Typeface.DEFAULT_BOLD
                letterSpacing = 0.14f
                gravity = Gravity.CENTER
                setPadding(14.dpPx(), 6.dpPx(), 14.dpPx(), 6.dpPx())
                background = GradientDrawable().apply {
                    cornerRadius = 20f * dp
                    setColor(Color.parseColor("#2B4ADE80"))
                }
            }.also { badgeText = it }

            val title = TextView(context).apply {
                text = "Blocked App Intercepted"
                textSize = 23f
                setTextColor(Color.parseColor("#ECFDF5"))
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, 18.dpPx(), 0, 8.dpPx())
            }

            val appMsg = TextView(context).apply {
                text = if (strictSession) {
                    "$appLabel is blocked. Strict Deep Work is active and cannot be exited early."
                } else {
                    "$appLabel is locked while your focus session is active. End the session to open it."
                }
                textSize = 15f
                setTextColor(Color.parseColor("#A7D7BE"))
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 18.dpPx())
            }.also { blockedAppText = it }

            val timerView = TextView(context).apply {
                text = remainingFormatted
                textSize = 44f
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
                    launchMainActivity()
                }
            }

            val abandonBtn = Button(context).apply {
                text = "End Session & Unlock"
                textSize = 13f
                isAllCaps = false
                setTextColor(Color.parseColor("#F87171"))
                setBackgroundColor(Color.TRANSPARENT)
                setPadding(16.dpPx(), 14.dpPx(), 16.dpPx(), 8.dpPx())
                visibility = if (strictSession) View.GONE else View.VISIBLE
                setOnClickListener {
                    dismiss()
                    onAbandonRequested()
                }
            }.also { abandonButtonView = it }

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
                root.requestFocus()
                overlayView = root
            }
        }
    }

    fun launchMainActivity(blockedAppLabel: String? = null, blockedPkg: String? = null) {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            if (blockedAppLabel != null) {
                putExtra(MainActivity.EXTRA_BLOCKED_APP_LABEL, blockedAppLabel)
            }
            if (blockedPkg != null) {
                putExtra(MainActivity.EXTRA_BLOCKED_APP_PKG, blockedPkg)
            }
        }
        runCatching { context.startActivity(launchIntent) }
    }

    fun dismiss() {
        mainHandler.post {
            overlayView?.let { view ->
                runCatching { windowManager.removeView(view) }
            }
            overlayView = null
            countdownText = null
            blockedAppText = null
            badgeText = null
            abandonButtonView = null
        }
    }
}
