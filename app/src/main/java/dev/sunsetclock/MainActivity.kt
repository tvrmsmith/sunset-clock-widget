package dev.sunsetclock

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.TextView

/**
 * Tiny setup screen: asks for approximate location (for local weather),
 * caches it, and kicks off a weather refresh. The widget itself is added from the launcher.
 */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val message = TextView(this).apply {
            text = "Sunset Clock is installed.\n\n" +
                "Allow approximate location so the widget shows your local weather. " +
                "Then long-press your home screen, open Widgets, and add Sunset Clock."
            textSize = 18f
            setPadding(48, 120, 48, 48)
        }
        setContentView(message)

        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            onLocationReady()
        } else {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 1)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        onLocationReady()
    }

    private fun onLocationReady() {
        Locator.refresh(this)
        WeatherWorker.schedule(this)
        WeatherWorker.refreshNow(this)
    }
}
