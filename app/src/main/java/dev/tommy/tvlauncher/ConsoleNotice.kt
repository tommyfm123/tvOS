package dev.tommy.tvlauncher

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView

private const val NOTICE_VISIBLE_MS = 6000L
private const val NOTICE_ANIMATION_MS = 320L
private const val VISIBLE_ALPHA = 1f
private const val HIDDEN_ALPHA = 0f

class ConsoleNotice(private val service: AccessibilityService) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val hideTask = Runnable(::hide)
    private var noticeView: View? = null

    val isVisible get() = noticeView != null

    fun show(title: String, subtitle: String, art: Drawable) {
        remove()
        val view = LayoutInflater.from(service).inflate(R.layout.view_console_notice, null)
        view.findViewById<ImageView>(R.id.notice_art).setImageDrawable(art)
        view.findViewById<TextView>(R.id.notice_title).text = title
        view.findViewById<TextView>(R.id.notice_subtitle).text = subtitle
        val offset = service.resources.getDimension(R.dimen.notice_offset)
        view.alpha = HIDDEN_ALPHA
        view.translationY = -offset
        windowManager.addView(view, layoutParams())
        view.animate().alpha(VISIBLE_ALPHA).translationY(0f).setDuration(NOTICE_ANIMATION_MS).setInterpolator(appleEaseOut).start()
        noticeView = view
        handler.postDelayed(hideTask, NOTICE_VISIBLE_MS)
    }

    fun release() {
        handler.removeCallbacks(hideTask)
        remove()
    }

    fun hide() {
        val view = noticeView ?: return
        val offset = service.resources.getDimension(R.dimen.notice_offset)
        view.animate().alpha(HIDDEN_ALPHA).translationY(-offset).setDuration(NOTICE_ANIMATION_MS).setInterpolator(appleEaseOut)
            .withEndAction(::remove).start()
    }

    private fun remove() {
        handler.removeCallbacks(hideTask)
        noticeView?.let { windowManager.removeViewImmediate(it) }
        noticeView = null
    }

    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.END
        x = service.resources.getDimensionPixelSize(R.dimen.notice_side_margin)
        y = service.resources.getDimensionPixelSize(R.dimen.notice_top_margin)
    }
}
