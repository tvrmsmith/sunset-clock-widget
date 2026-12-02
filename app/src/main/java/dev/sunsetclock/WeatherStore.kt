package dev.sunsetclock

import android.content.Context

/** Cached weather text plus the last known coordinates, kept in SharedPreferences. */
object WeatherStore {
    private const val PREFS = "sunset_clock"

    data class Weather(val code: Int, val isDay: Boolean, val temp: String)

    fun save(context: Context, code: Int, isDay: Boolean, temp: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("code", code)
            .putBoolean("is_day", isDay)
            .putString("temp", temp)
            .apply()
    }

    fun read(context: Context): Weather? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains("code")) return null
        val temp = prefs.getString("temp", null) ?: return null
        return Weather(prefs.getInt("code", 0), prefs.getBoolean("is_day", true), temp)
    }

    fun saveLocation(context: Context, lat: Double, lon: Double) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("lat", lat.toString())
            .putString("lon", lon.toString())
            .apply()
    }

    fun readLocation(context: Context): Pair<Double, Double>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lat = prefs.getString("lat", null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString("lon", null)?.toDoubleOrNull() ?: return null
        return lat to lon
    }
}
