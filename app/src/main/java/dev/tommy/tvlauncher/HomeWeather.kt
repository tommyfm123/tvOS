package dev.tommy.tvlauncher

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import java.util.concurrent.Executor

class HomeWeather(
    private val row: View,
    private val icon: ImageView,
    private val text: TextView,
    private val customization: Customization,
    private val repository: WeatherRepository,
    private val executor: Executor,
) {
    fun refresh() {
        if (!customization.weatherEnabled()) return row.setVisibility(View.GONE)
        executor.execute {
            val weather = repository.load()
            row.post { show(weather) }
        }
    }

    private fun show(weather: Weather?) {
        val isReadable = weather != null && customization.weatherEnabled()
        row.visibility = if (isReadable) View.VISIBLE else View.GONE
        weather ?: return
        icon.setImageResource(WeatherPresentation.icon(weather.code, weather.isDay))
        text.text = WeatherPresentation.summary(row.context, weather)
    }
}
