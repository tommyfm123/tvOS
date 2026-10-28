package dev.tommy.tvlauncher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable

private const val SAMPLE_SIZE = 16
private const val MIN_VISIBLE_ALPHA = 128
private const val BASE_WEIGHT = 0.02f
private const val HSV_SIZE = 3
private const val SATURATION_INDEX = 1
private const val VALUE_INDEX = 2

fun glowColorOf(drawable: Drawable): Int {
    val bitmap = Bitmap.createBitmap(SAMPLE_SIZE, SAMPLE_SIZE, Bitmap.Config.ARGB_8888)
    val sample = drawable.constantState?.newDrawable()?.mutate() ?: drawable
    sample.setBounds(0, 0, SAMPLE_SIZE, SAMPLE_SIZE)
    sample.draw(Canvas(bitmap))
    val pixels = IntArray(SAMPLE_SIZE * SAMPLE_SIZE)
    bitmap.getPixels(pixels, 0, SAMPLE_SIZE, 0, 0, SAMPLE_SIZE, SAMPLE_SIZE)
    bitmap.recycle()
    val hsv = FloatArray(HSV_SIZE)
    var totalWeight = 0f
    var red = 0f
    var green = 0f
    var blue = 0f
    pixels.filter { Color.alpha(it) >= MIN_VISIBLE_ALPHA }.forEach { pixel ->
        Color.colorToHSV(pixel, hsv)
        val weight = hsv[SATURATION_INDEX] * hsv[VALUE_INDEX] + BASE_WEIGHT
        totalWeight += weight
        red += Color.red(pixel) * weight
        green += Color.green(pixel) * weight
        blue += Color.blue(pixel) * weight
    }
    if (totalWeight == 0f) return Color.BLACK
    return Color.rgb((red / totalWeight).toInt(), (green / totalWeight).toInt(), (blue / totalWeight).toInt())
}
