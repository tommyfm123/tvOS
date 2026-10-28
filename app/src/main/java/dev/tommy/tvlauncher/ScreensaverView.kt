package dev.tommy.tvlauncher

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.Executors

private const val KEN_BURNS_MS = 50000L
private const val KEN_BURNS_SCALE = 1.2f
private const val INFO_DRIFT_INTERVAL_MS = 90000L
private const val INFO_FADE_MS = 1200L
private const val WALLPAPER_FADE_MS = 1500L
private const val WEATHER_REFRESH_MS = 30 * 60 * 1000L
private const val DIM_BASE = 0.3f
private const val VISIBLE_ALPHA = 1f
private const val HIDDEN_ALPHA = 0f
private const val INFO_ANCHOR_COUNT = 4

class ScreensaverView(context: Context) : FrameLayout(context) {
    private val customization = Customization(context)
    private val wallpaperRepository = WallpaperRepository(context)
    private val weatherRepository = WeatherRepository(context, customization)
    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private val moveInfoTask = Runnable(::moveInfo)
    private val refreshWeatherTask = Runnable(::loadWeather)
    private val infoAnchors = intArrayOf(
        Gravity.BOTTOM or Gravity.START,
        Gravity.TOP or Gravity.END,
        Gravity.BOTTOM or Gravity.END,
        Gravity.TOP or Gravity.START,
    )
    private var anchorIndex = 0
    private var isRunning = false

    init {
        LayoutInflater.from(context).inflate(R.layout.view_screensaver, this)
    }

    private val wallpaper: ImageView = findViewById(R.id.saver_wallpaper)
    private val dim: View = findViewById(R.id.saver_dim)
    private val info: LinearLayout = findViewById(R.id.saver_info)
    private val weatherRow: View = findViewById(R.id.saver_weather)
    private val weatherIcon: ImageView = findViewById(R.id.saver_weather_icon)
    private val weatherText: TextView = findViewById(R.id.saver_weather_text)

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isRunning = true
        loadWallpaper()
        loadWeather()
        handler.postDelayed(moveInfoTask, INFO_DRIFT_INTERVAL_MS)
    }

    override fun onDetachedFromWindow() {
        isRunning = false
        wallpaper.animate().cancel()
        info.animate().cancel()
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        super.onDetachedFromWindow()
    }

    private fun loadWallpaper() {
        executor.execute {
            val wallpaperId = wallpaperRepository.resolveId(customization.wallpaperId())
            val sharp = wallpaperRepository.loadSharp(wallpaperId) ?: return@execute
            val luminance = wallpaperRepository.averageLuminance(sharp)
            handler.post { showWallpaper(sharp, luminance) }
        }
    }

    private fun showWallpaper(sharp: Bitmap, luminance: Float) {
        if (!isRunning) return
        wallpaper.setImageBitmap(sharp)
        dim.alpha = wallpaperDimAlpha(luminance, DIM_BASE)
        wallpaper.alpha = HIDDEN_ALPHA
        wallpaper.animate().alpha(VISIBLE_ALPHA).setDuration(WALLPAPER_FADE_MS).start()
        driftWallpaper(zoomIn = true)
    }

    private fun driftWallpaper(zoomIn: Boolean) {
        if (!isRunning) return
        val scale = if (zoomIn) KEN_BURNS_SCALE else VISIBLE_ALPHA
        val shift = if (zoomIn) -resources.getDimension(R.dimen.saver_drift) else 0f
        wallpaper.animate().scaleX(scale).scaleY(scale).translationX(shift).translationY(shift / 2f)
            .setDuration(KEN_BURNS_MS).setInterpolator(LinearInterpolator())
            .withEndAction { driftWallpaper(!zoomIn) }.start()
    }

    private fun loadWeather() {
        handler.removeCallbacks(refreshWeatherTask)
        if (!customization.weatherEnabled()) return weatherRow.setVisibility(GONE)
        executor.execute {
            val weather = weatherRepository.load()
            handler.post { showWeather(weather) }
        }
        handler.postDelayed(refreshWeatherTask, WEATHER_REFRESH_MS)
    }

    private fun showWeather(weather: Weather?) {
        if (!isRunning) return
        weatherRow.visibility = if (weather == null) GONE else VISIBLE
        weather ?: return
        weatherIcon.setImageResource(WeatherPresentation.icon(weather.code, weather.isDay))
        val summary = context.getString(R.string.weather_summary, weather.temperature, context.getString(WeatherPresentation.description(weather.code)))
        weatherText.text = if (weather.city.isEmpty()) summary else "$summary · ${weather.city}"
    }

    private fun moveInfo() {
        if (!isRunning) return
        info.animate().alpha(HIDDEN_ALPHA).setDuration(INFO_FADE_MS).withEndAction(::placeInfoAtNextAnchor).start()
    }

    private fun placeInfoAtNextAnchor() {
        anchorIndex = (anchorIndex + 1) % INFO_ANCHOR_COUNT
        val params = info.layoutParams as LayoutParams
        params.gravity = infoAnchors[anchorIndex]
        info.layoutParams = params
        info.animate().alpha(VISIBLE_ALPHA).setDuration(INFO_FADE_MS).start()
        handler.postDelayed(moveInfoTask, INFO_DRIFT_INTERVAL_MS)
    }
}
