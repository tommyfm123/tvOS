package dev.tommy.tvlauncher

import android.content.Context

private const val PREFERENCES_NAME = "customization"
private const val HIDDEN_KEYS_PREFERENCE = "hidden_keys"
private const val ORDER_PREFERENCE = "order"
private const val ART_PREFERENCE_PREFIX = "art:"
private const val LABEL_PREFERENCE_PREFIX = "label:"
private const val WALLPAPER_PREFERENCE = "wallpaper"
private const val CONSOLE_NOTICES_PREFERENCE = "console_notices_enabled"
private const val ROTATION_PREFERENCE = "rotation_enabled"
private const val ROTATION_MINUTES_PREFERENCE = "rotation_minutes"
private const val NAVIGATION_SOUNDS_PREFERENCE = "navigation_sounds_enabled"
private const val WEATHER_PREFERENCE = "weather_enabled"
private const val WEATHER_CITY_PREFERENCE = "weather_city"
private const val ORDER_SEPARATOR = "\n"
const val DEFAULT_ROTATION_MINUTES = 30

class Customization(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun hiddenKeys(): Set<String> = preferences.getStringSet(HIDDEN_KEYS_PREFERENCE, emptySet()).orEmpty().toSet()

    fun setHidden(key: String, hidden: Boolean) {
        val updatedKeys = if (hidden) hiddenKeys() + key else hiddenKeys() - key
        preferences.edit().putStringSet(HIDDEN_KEYS_PREFERENCE, updatedKeys).apply()
    }

    fun order(): List<String> = preferences.getString(ORDER_PREFERENCE, "").orEmpty()
        .split(ORDER_SEPARATOR)
        .filter { it.isNotEmpty() }

    fun saveOrder(keys: List<String>) {
        preferences.edit().putString(ORDER_PREFERENCE, keys.joinToString(ORDER_SEPARATOR)).apply()
    }

    fun artFor(key: String): String? = preferences.getString(ART_PREFERENCE_PREFIX + key, null)

    fun setArt(key: String, artId: String?) = setOrRemove(ART_PREFERENCE_PREFIX + key, artId)

    fun labelFor(key: String): String? = preferences.getString(LABEL_PREFERENCE_PREFIX + key, null)

    fun setLabel(key: String, label: String?) = setOrRemove(LABEL_PREFERENCE_PREFIX + key, label?.trim()?.ifEmpty { null })

    fun wallpaperId(): String = preferences.getString(WALLPAPER_PREFERENCE, DEFAULT_WALLPAPER_ID).orEmpty()

    fun setWallpaperId(id: String) = setOrRemove(WALLPAPER_PREFERENCE, id)



    fun rotationEnabled() = preferences.getBoolean(ROTATION_PREFERENCE, false)

    fun setRotationEnabled(enabled: Boolean) = preferences.edit().putBoolean(ROTATION_PREFERENCE, enabled).apply()

    fun rotationMinutes() = preferences.getInt(ROTATION_MINUTES_PREFERENCE, DEFAULT_ROTATION_MINUTES)

    fun setRotationMinutes(minutes: Int) = preferences.edit().putInt(ROTATION_MINUTES_PREFERENCE, minutes).apply()

    fun consoleNoticesEnabled() = preferences.getBoolean(CONSOLE_NOTICES_PREFERENCE, true)

    fun setConsoleNoticesEnabled(enabled: Boolean) = preferences.edit().putBoolean(CONSOLE_NOTICES_PREFERENCE, enabled).apply()

    fun navigationSoundsEnabled() = preferences.getBoolean(NAVIGATION_SOUNDS_PREFERENCE, true)

    fun setNavigationSoundsEnabled(enabled: Boolean) = preferences.edit().putBoolean(NAVIGATION_SOUNDS_PREFERENCE, enabled).apply()

    fun weatherEnabled() = preferences.getBoolean(WEATHER_PREFERENCE, true)

    fun setWeatherEnabled(enabled: Boolean) = preferences.edit().putBoolean(WEATHER_PREFERENCE, enabled).apply()

    fun weatherCity(): String = preferences.getString(WEATHER_CITY_PREFERENCE, "").orEmpty()

    fun setWeatherCity(city: String) = setOrRemove(WEATHER_CITY_PREFERENCE, city.trim().ifEmpty { null })

    private fun setOrRemove(preferenceKey: String, value: String?) {
        val editor = preferences.edit()
        if (value == null) editor.remove(preferenceKey) else editor.putString(preferenceKey, value)
        editor.apply()
    }
}
