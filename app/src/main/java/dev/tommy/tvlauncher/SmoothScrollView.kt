package dev.tommy.tvlauncher

import android.animation.ObjectAnimator
import android.content.Context
import android.util.AttributeSet
import android.widget.ScrollView
import kotlin.math.max

private const val SCROLL_ANIMATION_MS = 220L
private const val SCROLL_Y_PROPERTY = "scrollY"

class SmoothScrollView @JvmOverloads constructor(
    context: Context,
    attributes: AttributeSet? = null,
) : ScrollView(context, attributes) {
    private var animator: ObjectAnimator? = null
    private var targetY = 0

    override fun scrollBy(x: Int, y: Int) {
        val maxY = max(0, getChildAt(0).height - height + paddingTop + paddingBottom)
        val base = if (animator?.isRunning == true) targetY else scrollY
        targetY = (base + y).coerceIn(0, maxY)
        animator?.cancel()
        animator = ObjectAnimator.ofInt(this, SCROLL_Y_PROPERTY, scrollY, targetY).apply {
            duration = SCROLL_ANIMATION_MS
            interpolator = appleEaseOut
            start()
        }
    }
}
