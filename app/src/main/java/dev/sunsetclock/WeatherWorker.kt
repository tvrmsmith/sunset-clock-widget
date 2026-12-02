package dev.sunsetclock

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/** Fetches current conditions from Open-Meteo (free, no API key) and refreshes the widget. */
class WeatherWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        return try {
            val (lat, lon) = Locator.current(applicationContext)
            val fahrenheit = Locale.getDefault().country == "US"
            val unit = if (fahrenheit) "fahrenheit" else "celsius"

            val url = URL(
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,weather_code,is_day" +
                    "&temperature_unit=$unit"
            )
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            val body = try {
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }

            val current = JSONObject(body).getJSONObject("current")
            val temp = current.getDouble("temperature_2m").roundToInt()
            val code = current.getInt("weather_code")
            val isDay = current.getInt("is_day") == 1

            val text = "$temp°" + if (fahrenheit) "F" else "C"
            WeatherStore.save(applicationContext, iconFor(code, isDay), text)
            ClockWidgetProvider.updateAll(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_NAME = "weather_refresh"

        private val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun schedule(context: Context) {
            val request = PeriodicWorkRequest.Builder(WeatherWorker::class.java, 30, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun refreshNow(context: Context) {
            val request = OneTimeWorkRequest.Builder(WeatherWorker::class.java)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }

        /** Maps WMO weather codes (used by Open-Meteo) to a colored emoji icon. */
        fun iconFor(code: Int, isDay: Boolean): String = when (code) {
            0 -> if (isDay) "☀️" else "🌙"          // clear
            1 -> if (isDay) "🌤️" else "🌙"    // mostly clear
            2 -> "⛅"                                               // partly cloudy
            3 -> "☁️"                                         // overcast
            45, 48 -> "🌫️"                              // fog
            51, 53, 55, 56, 57 -> "🌦️"                  // drizzle
            61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"      // rain
            71, 73, 75, 77, 85, 86 -> "🌨️"              // snow
            95, 96, 99 -> "⛈️"                                // thunderstorm
            else -> "☁️"
        }
    }
}
