package dev.tommy.tvlauncher

import android.content.Context

data class Weather(val temperature: Int, val code: Int, val isDay: Boolean, val city: String)

object WeatherPresentation {
    fun summary(context: Context, weather: Weather): String {
        val summary = context.getString(R.string.weather_summary, weather.temperature, context.getString(description(weather.code)))
        return if (weather.city.isEmpty()) summary else "$summary · ${weather.city}"
    }

    fun description(code: Int) = when (code) {
        0 -> R.string.weather_clear
        1, 2 -> R.string.weather_partly
        in 45..48 -> R.string.weather_fog
        in 51..57 -> R.string.weather_drizzle
        in 61..67 -> R.string.weather_rain
        in 71..77, 85, 86 -> R.string.weather_snow
        in 80..82 -> R.string.weather_showers
        in 95..99 -> R.string.weather_storm
        else -> R.string.weather_cloudy
    }

    fun icon(code: Int, isDay: Boolean) = when (code) {
        0 -> if (isDay) R.drawable.ic_weather_clear_day else R.drawable.ic_weather_clear_night
        1, 2 -> if (isDay) R.drawable.ic_weather_partly_day else R.drawable.ic_weather_partly_night
        in 45..48 -> R.drawable.ic_weather_fog
        in 51..57 -> R.drawable.ic_weather_drizzle
        in 61..67, in 80..82 -> R.drawable.ic_weather_rain
        in 71..77, 85, 86 -> R.drawable.ic_weather_snow
        in 95..99 -> R.drawable.ic_weather_storm
        else -> R.drawable.ic_weather_cloudy
    }
}
