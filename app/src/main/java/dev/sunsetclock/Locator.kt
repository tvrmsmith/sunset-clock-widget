package dev.sunsetclock

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager

/**
 * Finds coordinates for the weather lookup.
 * Order: fresh last-known location, then the last location cached while the app was open,
 * then a default (Lenexa, KS) so the widget always shows something.
 */
object Locator {
    private const val DEFAULT_LAT = 39.0386
    private const val DEFAULT_LON = -94.7336

    /** Reads the last known location (if permitted) and caches it. */
    fun refresh(context: Context) {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val lm = context.getSystemService(LocationManager::class.java) ?: return
        val best = lm.getProviders(true)
            .mapNotNull {
                try {
                    lm.getLastKnownLocation(it)
                } catch (e: SecurityException) {
                    null
                }
            }
            .maxByOrNull { it.time }

        if (best != null) WeatherStore.saveLocation(context, best.latitude, best.longitude)
    }

    fun current(context: Context): Pair<Double, Double> {
        refresh(context)
        return WeatherStore.readLocation(context) ?: (DEFAULT_LAT to DEFAULT_LON)
    }
}
