package dev.tommy.tvlauncher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

const val DEFAULT_WALLPAPER_ID = "dark"
private const val ASSET_ROOT = "wallpapers"
private const val USER_DIRECTORY = "wallpapers"
private const val USER_PREFIX = "file:"
private const val SHARP_FILE = "sharp.jpg"
private const val BLUR_FILE = "blur.jpg"
private const val THUMB_FILE = "thumb.jpg"
private const val LABEL_FILE = "label.txt"
private const val MAX_SHARP_WIDTH = 1920
private const val BLUR_SAMPLE_WIDTH = 48
private const val BLUR_MIDDLE_WIDTH = 240
private const val BLUR_OUTPUT_WIDTH = 960
private const val THUMB_WIDTH = 320
private const val MIN_SAMPLE_SIZE = 1
private const val LUMA_RED = 0.2126f
private const val LUMA_GREEN = 0.7152f
private const val LUMA_BLUE = 0.0722f
private const val MAX_CHANNEL = 255f
private const val MS_PER_MINUTE = 60_000L
private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")

private const val DIM_LUMINANCE_THRESHOLD = 0.3f
private const val DIM_GAIN = 0.9f
private const val DIM_MAX = 0.62f

data class WallpaperOption(val id: String, val label: String)

fun wallpaperDimAlpha(luminance: Float, base: Float = 0f) =
    (base + max(0f, luminance - DIM_LUMINANCE_THRESHOLD) * DIM_GAIN).coerceAtMost(DIM_MAX)

class WallpaperRepository(private val context: Context) {
    fun options(): List<WallpaperOption> = assetOptions() + userOptions()

    fun currentId(customization: Customization): String {
        val ids = options().map { it.id }
        if (!customization.rotationEnabled()) return resolveId(customization.wallpaperId())
        val slot = System.currentTimeMillis() / rotationIntervalMs(customization)
        return ids[(slot % ids.size).toInt()]
    }

    fun millisUntilRotation(customization: Customization): Long {
        val interval = rotationIntervalMs(customization)
        return interval - System.currentTimeMillis() % interval
    }

    fun resolveId(id: String) = if (options().any { it.id == id }) id else DEFAULT_WALLPAPER_ID

    fun loadSharp(id: String): Bitmap? = if (isUser(id)) decodeUser(id) else decodeAsset(id, SHARP_FILE)

    fun loadBlur(id: String): Bitmap? = if (isUser(id)) decodeUser(id)?.let(::blurFrom) else decodeAsset(id, BLUR_FILE)

    fun loadThumb(id: String): Bitmap? =
        if (isUser(id)) decodeUser(id)?.let { scaleToWidth(it, THUMB_WIDTH) } else decodeAsset(id, THUMB_FILE)

    fun averageLuminance(bitmap: Bitmap): Float {
        val pixel = Bitmap.createScaledBitmap(bitmap, 1, 1, true).getPixel(0, 0)
        return (LUMA_RED * Color.red(pixel) + LUMA_GREEN * Color.green(pixel) + LUMA_BLUE * Color.blue(pixel)) / MAX_CHANNEL
    }

    private fun rotationIntervalMs(customization: Customization) = customization.rotationMinutes() * MS_PER_MINUTE

    private fun isUser(id: String) = id.startsWith(USER_PREFIX)

    private fun assetOptions(): List<WallpaperOption> = context.assets.list(ASSET_ROOT).orEmpty()
        .sortedWith(compareBy<String> { it != DEFAULT_WALLPAPER_ID }.thenBy { it })
        .map { WallpaperOption(it, assetLabel(it)) }

    private fun assetLabel(id: String) = runCatching {
        context.assets.open("$ASSET_ROOT/$id/$LABEL_FILE").bufferedReader().use { it.readText().trim() }
    }.getOrDefault(id)

    private fun userOptions() = userFiles().map { WallpaperOption(USER_PREFIX + it.name, it.nameWithoutExtension) }

    private fun userFiles(): List<File> = context.getExternalFilesDir(USER_DIRECTORY)
        ?.listFiles { file -> file.extension.lowercase() in IMAGE_EXTENSIONS }
        .orEmpty()
        .sortedBy { it.name }

    private fun decodeAsset(id: String, fileName: String): Bitmap? = runCatching {
        context.assets.open("$ASSET_ROOT/$id/$fileName").use { BitmapFactory.decodeStream(it) }
    }.getOrNull()

    private fun decodeUser(id: String): Bitmap? {
        val file = userFiles().firstOrNull { it.name == id.removePrefix(USER_PREFIX) } ?: return null
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, boundsOptions)
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = max(MIN_SAMPLE_SIZE, boundsOptions.outWidth / MAX_SHARP_WIDTH)
        }
        return BitmapFactory.decodeFile(file.path, decodeOptions)
    }

    private fun blurFrom(source: Bitmap): Bitmap {
        val small = scaleToWidth(source, BLUR_SAMPLE_WIDTH)
        val middle = scaleToWidth(small, BLUR_MIDDLE_WIDTH)
        return scaleToWidth(middle, BLUR_OUTPUT_WIDTH)
    }

    private fun scaleToWidth(source: Bitmap, width: Int): Bitmap {
        val height = max(1, (width * source.height.toFloat() / source.width).roundToInt())
        return Bitmap.createScaledBitmap(source, width, height, true)
    }
}
