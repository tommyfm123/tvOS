package dev.tommy.tvlauncher

import android.content.Context
import android.util.AttributeSet
import androidx.recyclerview.widget.RecyclerView

private const val FOCUS_SCROLL_MS = 110

class FastRecyclerView @JvmOverloads constructor(
    context: Context,
    attributes: AttributeSet? = null,
) : RecyclerView(context, attributes) {
    override fun smoothScrollBy(dx: Int, dy: Int) = smoothScrollBy(dx, dy, appleEaseOut, FOCUS_SCROLL_MS)
}
