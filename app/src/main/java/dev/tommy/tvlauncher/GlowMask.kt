package dev.tommy.tvlauncher

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

object GlowMask {
    private var cached: Bitmap? = null

    fun of(resources: Resources): Bitmap = cached ?: create(resources).also { cached = it }

    private fun create(resources: Resources): Bitmap {
        val margin = -resources.getDimension(R.dimen.tile_glow_margin)
        val tileWidth = resources.getDimension(R.dimen.tile_width)
        val tileHeight = resources.getDimension(R.dimen.tile_height)
        val bitmap = Bitmap.createBitmap((tileWidth + 2 * margin).toInt(), (tileHeight + 2 * margin).toInt(), Bitmap.Config.ALPHA_8)
        val blur = resources.getDimension(R.dimen.tile_glow_blur)
        val offsetY = resources.getDimension(R.dimen.tile_glow_offset_y)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        }
        val corner = resources.getDimension(R.dimen.tile_corner)
        val inset = resources.getDimension(R.dimen.tile_glow_inset)
        val tileBounds = RectF(margin + inset, margin + offsetY, margin + tileWidth - inset, margin + offsetY + tileHeight)
        Canvas(bitmap).drawRoundRect(tileBounds, corner, corner, paint)
        return bitmap
    }
}
