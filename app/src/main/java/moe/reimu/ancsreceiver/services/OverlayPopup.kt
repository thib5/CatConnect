package moe.reimu.ancsreceiver.services

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Popup maison pour Horizon OS : les heads-up des apps 2D sideloadées
 * sont supprimés par le shell Quest (badge seulement), donc on dessine
 * notre propre toast en overlay SYSTEM_ALERT_WINDOW, ~6 s, sans focus.
 */
object OverlayPopup {
    private const val TAG = "OverlayPopup"
    private var currentView: LinearLayout? = null
    private val handler = Handler(Looper.getMainLooper())
    private var removeRunnable: Runnable? = null

    fun show(context: Context, title: String, body: String?) {
        if (!Settings.canDrawOverlays(context)) {
            Log.w(TAG, "Overlay permission not granted, skipping popup")
            return
        }
        handler.post {
            try {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                removeCurrent(wm)

                val density = context.resources.displayMetrics.density
                fun dp(v: Int) = (v * density).toInt()

                val layout = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(18), dp(14), dp(18), dp(14))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(16).toFloat()
                        setColor(Color.argb(235, 24, 18, 38))
                        setStroke(dp(2), Color.rgb(45, 226, 230))
                    }
                }
                layout.addView(TextView(context).apply {
                    text = title
                    setTextColor(Color.WHITE)
                    textSize = 17f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                })
                if (!body.isNullOrBlank()) {
                    layout.addView(TextView(context).apply {
                        text = body
                        setTextColor(Color.rgb(220, 220, 235))
                        textSize = 15f
                        maxLines = 4
                    })
                }

                val params = WindowManager.LayoutParams(
                    dp(520),
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    y = dp(48)
                }

                wm.addView(layout, params)
                currentView = layout
                Log.i(TAG, "Popup shown: $title")

                val r = Runnable { removeCurrent(wm) }
                removeRunnable = r
                handler.postDelayed(r, 6000)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to show overlay popup", e)
            }
        }
    }

    private fun removeCurrent(wm: WindowManager) {
        removeRunnable?.let { handler.removeCallbacks(it) }
        removeRunnable = null
        currentView?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {
            }
        }
        currentView = null
    }
}
