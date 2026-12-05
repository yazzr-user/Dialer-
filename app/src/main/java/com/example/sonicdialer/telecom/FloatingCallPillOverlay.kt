package com.example.sonicdialer.telecom

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.R
import com.example.sonicdialer.sonicdialer.ui.call.InCallActivity
import com.example.sonicdialer.util.PhoneNumberUtils
import kotlin.math.abs

/**
 * Ultra-lightweight native WindowManager floating Dynamic Island-style call pill (<1 MB RAM).
 * Strictly optional and active only when Settings.canDrawOverlays(context) is true, the user has
 * enabled Floating Call Pill, a call is active/outgoing/holding, and InCallActivity is backgrounded.
 */
class FloatingCallPillOverlay(
  private val context: Context,
  private val onEndCall: () -> Unit
) {
  private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
  private var containerView: LinearLayout? = null
  private var titleView: TextView? = null
  private var timerView: TextView? = null
  private var layoutParams: WindowManager.LayoutParams? = null

  fun update(
    shouldShow: Boolean,
    callerLabel: String,
    statusOrDuration: String,
    isMuted: Boolean
  ) {
    if (!shouldShow || !Settings.canDrawOverlays(context) || windowManager == null) {
      dismiss()
      return
    }

    if (containerView == null) {
      attachOverlay()
    }

    titleView?.text = if (isMuted) "$callerLabel • Muted" else callerLabel
    timerView?.text = statusOrDuration
  }

  fun dismiss() {
    val view = containerView ?: return
    containerView = null
    titleView = null
    timerView = null
    layoutParams = null
    runCatching { windowManager?.removeViewImmediate(view) }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun attachOverlay() {
    val wm = windowManager ?: return
    val density = context.resources.displayMetrics.density
    fun dp(v: Int): Int = (v * density).toInt()

    val root = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setPadding(dp(12), dp(8), dp(8), dp(8))
      elevation = dp(10).toFloat()
      background = GradientDrawable().apply {
        setColor(Color.parseColor("#F2090B0D"))
        cornerRadius = dp(28).toFloat()
        setStroke(dp(1), Color.parseColor("#3800C853"))
      }
    }

    // Green active dot indicator
    val greenDot = View(context).apply {
      layoutParams = LinearLayout.LayoutParams(dp(9), dp(9)).apply {
        marginEnd = dp(8)
      }
      background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.parseColor("#00E676"))
      }
    }
    root.addView(greenDot)

    // Phone icon
    val phoneIcon = ImageView(context).apply {
      layoutParams = LinearLayout.LayoutParams(dp(16), dp(16)).apply {
        marginEnd = dp(8)
      }
      setImageResource(R.drawable.ic_call_handset)
      setColorFilter(Color.parseColor("#00E676"))
      contentDescription = "Active call"
    }
    root.addView(phoneIcon)

    // Caller Name + Live Duration
    val textCol = LinearLayout(context).apply {
      orientation = LinearLayout.VERTICAL
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    val nameTv = TextView(context).apply {
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      typeface = Typeface.DEFAULT_BOLD
      maxLines = 1
      ellipsize = TextUtils.TruncateAt.END
    }
    val timeTv = TextView(context).apply {
      setTextColor(Color.parseColor("#00E676"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
      typeface = Typeface.MONOSPACE
      maxLines = 1
    }
    textCol.addView(nameTv)
    textCol.addView(timeTv)
    root.addView(textCol)

    // Quick End Call button
    val endBtn = TextView(context).apply {
      text = "End"
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
      typeface = Typeface.DEFAULT_BOLD
      gravity = Gravity.CENTER
      setPadding(dp(12), dp(7), dp(12), dp(7))
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
      ).apply {
        marginStart = dp(10)
      }
      background = GradientDrawable().apply {
        setColor(Color.parseColor("#D32F2F"))
        cornerRadius = dp(18).toFloat()
      }
      contentDescription = "End Call"
      setOnClickListener { onEndCall() }
    }
    root.addView(endBtn)

    val params = WindowManager.LayoutParams(
      dp(276),
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
      y = dp(42)
    }

    var startX = 0
    var startY = 0
    var touchX = 0f
    var touchY = 0f
    var dragged = false

    root.setOnTouchListener { _, event ->
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          startX = params.x
          startY = params.y
          touchX = event.rawX
          touchY = event.rawY
          dragged = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (event.rawX - touchX).toInt()
          val dy = (event.rawY - touchY).toInt()
          if (abs(dx) > dp(6) || abs(dy) > dp(6)) {
            dragged = true
            params.x = startX + dx
            params.y = (startY + dy).coerceAtLeast(dp(16))
            runCatching { wm.updateViewLayout(root, params) }
          }
          true
        }
        MotionEvent.ACTION_UP -> {
          if (!dragged) {
            openInCallActivity()
          }
          true
        }
        else -> false
      }
    }

    runCatching {
      wm.addView(root, params)
      containerView = root
      titleView = nameTv
      timerView = timeTv
      layoutParams = params
    }
  }

  private fun openInCallActivity() {
    val intent = Intent(context, InCallActivity::class.java).apply {
      addFlags(
        Intent.FLAG_ACTIVITY_NEW_TASK or
          Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
          Intent.FLAG_ACTIVITY_SINGLE_TOP
      )
    }
    runCatching { context.startActivity(intent) }
  }

  companion object {
    fun formatStatusText(state: Int, durationSeconds: Long): String {
      return when (state) {
        android.telecom.Call.STATE_DIALING,
        android.telecom.Call.STATE_CONNECTING,
        android.telecom.Call.STATE_NEW -> "Calling..."
        android.telecom.Call.STATE_HOLDING -> "On hold"
        android.telecom.Call.STATE_DISCONNECTING -> "Ending..."
        android.telecom.Call.STATE_ACTIVE -> PhoneNumberUtils.formatCallTimer(durationSeconds)
        else -> "Active"
      }
    }
  }
}
