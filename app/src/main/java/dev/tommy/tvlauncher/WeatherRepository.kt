package dev.tommy.tvlauncher

import android.content.Context
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val CACHE_NAME = "weather_cache"
private const val CACHE_MAX_AGE_MS = 30 * 60 * 1000L
private const val LOCATION_MAX_AGE_MS = 24 * 60 * 60 * 1000L
private const val NETWORK_TIMEOUT_MS = 8000
private const val AUTOMATIC_LOCATION_KEY = "automatic"
private const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search?count=1&language=es&format=json&name="
private const val IP_LOCATION_URL = "https://ipwho.is/?fields=success,city,latitude,longitude"
private const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast?current=temperature_2m,weather_code,is_day&timezone=auto"
private const val TEMPERATURE_PREFERENCE = "temperature"
private const val CODE_PREFERENCE = "code"
private const val DAY_PREFERENCE = "is_day"
private const val CITY_PREFERENCE = "city"
private const val WEATHER_TIME_PREFERENCE = "weather_time"
private const val WEATHER_KEY_PREFERENCE = "weather_key"
private const val LATITUDE_PREFERENCE = "latitude"
private const val LONGITUDE_PREFERENCE = "longitude"
private const val LOCATION_CITY_PREFERENCE = "location_city"
private const val LOCATION_TIME_PREFERENCE = "location_time"
private const val LOCATION_KEY_PREFERENCE = "location_key"

private data class Location(val latitude: Double, val longitude: Double, val city: String)

class WeatherRepository(context: Context, private val customization: Customization) {
    private val cache = context.getSharedPreferences(CACHE_NAME, Context.MODE_PRIVATE)

    fun load(): Weather? {
        val cacheKey = cacheKey()
        cachedWeather(cacheKey)?.let { return it }
        val location = resolveLocation(cacheKey) ?: return null
        return fetchWeather(location)?.also { saveWeather(it, cacheKey) }
    }

    private fun cacheKey() = customization.weatherCity().ifEmpty { AUTOMATIC_LOCATION_KEY }

    private fun cachedWeather(cacheKey: String): Weather? {
        val age = System.currentTimeMillis() - cache.getLong(WEATHER_TIME_PREFERENCE, 0L)
        val isFresh = age < CACHE_MAX_AGE_MS && cache.getString(WEATHER_KEY_PREFERENCE, null) == cacheKey
        if (!isFresh) return null
        val city = cache.getString(CITY_PREFERENCE, null) ?: return null
        return Weather(cache.getInt(TEMPERATURE_PREFERENCE, 0), cache.getInt(CODE_PREFERENCE, 0), cache.getBoolean(DAY_PREFERENCE, true), city)
    }

    private fun saveWeather(weather: Weather, cacheKey: String) {
        cache.edit()
            .putInt(TEMPERATURE_PREFERENCE, weather.temperature)
            .putInt(CODE_PREFERENCE, weather.code)
            .putBoolean(DAY_PREFERENCE, weather.isDay)
            .putString(CITY_PREFERENCE, weather.city)
            .putString(WEATHER_KEY_PREFERENCE, cacheKey)
            .putLong(WEATHER_TIME_PREFERENCE, System.currentTimeMillis())
            .apply()
    }

    private fun resolveLocation(cacheKey: String): Location? {
        cachedLocation(cacheKey)?.let { return it }
        val customCity = customization.weatherCity()
        val location = if (customCity.isEmpty()) locateByIp() else geocode(customCity)
        return location?.also { saveLocation(it, cacheKey) }
    }

    private fun cachedLocation(cacheKey: String): Location? {
        val age = System.currentTimeMillis() - cache.getLong(LOCATION_TIME_PREFERENCE, 0L)
        val isFresh = age < LOCATION_MAX_AGE_MS && cache.getString(LOCATION_KEY_PREFERENCE, null) == cacheKey
        if (!isFresh) return null
        val city = cache.getString(LOCATION_CITY_PREFERENCE, null) ?: return null
        return Location(cache.getFloat(LATITUDE_PREFERENCE, 0f).toDouble(), cache.getFloat(LONGITUDE_PREFERENCE, 0f).toDouble(), city)
    }

    private fun saveLocation(location: Location, cacheKey: String) {
        cache.edit()
            .putFloat(LATITUDE_PREFERENCE, location.latitude.toFloat())
            .putFloat(LONGITUDE_PREFERENCE, location.longitude.toFloat())
            .putString(LOCATION_CITY_PREFERENCE, location.city)
            .putString(LOCATION_KEY_PREFERENCE, cacheKey)
            .putLong(LOCATION_TIME_PREFERENCE, System.currentTimeMillis())
            .apply()
    }

    private fun geocode(city: String): Location? {
        val response = getJson(GEOCODING_URL + URLEncoder.encode(city, Charsets.UTF_8.name())) ?: return null
        val match = response.optJSONArray("results")?.optJSONObject(0) ?: return null
        return Location(match.getDouble("latitude"), match.getDouble("longitude"), match.optString("name", city))
    }

    private fun locateByIp(): Location? {
        val response = getJson(IP_LOCATION_URL) ?: return null
        if (!response.optBoolean("success", false)) return null
        return Location(response.getDouble("latitude"), response.getDouble("longitude"), response.optString("city"))
    }

    private fun fetchWeather(location: Location): Weather? {
        val response = getJson("$FORECAST_URL&latitude=${location.latitude}&longitude=${location.longitude}") ?: return null
        val current = response.optJSONObject("current") ?: return null
        return Weather(
            temperature = Math.round(current.getDouble("temperature_2m")).toInt(),
            code = current.getInt("weather_code"),
            isDay = current.optInt("is_day", 1) == 1,
            city = location.city,
        )
    }

    private fun getJson(address: String): JSONObject? = try {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = NETWORK_TIMEOUT_MS
        connection.readTimeout = NETWORK_TIMEOUT_MS
        connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
    } catch (error: IOException) {
        null
    } catch (error: JSONException) {
        null
    }
}
