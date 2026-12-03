package dev.sunsetclock

import android.app.Activity
import android.app.AlarmManager
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout

/**
 * Debug-only screen that inflates the real widget RemoteViews on top of a sunset gradient.
 * Used by CI to take a screenshot, and handy for eyeballing layout changes on a device.
 */
class PreviewActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val density = resources.displayMetrics.density

        val root = FrameLayout(this)
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                0xFF05040F.toInt(),
                0xFF1B1038.toInt(),
                0xFF7A1F4B.toInt(),
                0xFFFF6A1A.toInt(),
            ),
        )

        val holder = FrameLayout(this)
        root.addView(
            holder,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (300 * density).toInt(),
            ).apply { topMargin = (120 * density).toInt() },
        )

        // Sample weather if nothing has been fetched yet.
        if (WeatherStore.read(this) == null) {
            WeatherStore.save(this, 0, true, "54°F")
        }

        val style = intent.getStringExtra("widget") ?: "clock"
        val views = when (style) {
            "stacked" -> WidgetUpdater.buildStacked(this)
            "outfit250" -> WidgetUpdater.buildClock(this, Typefaces.outfit(this, 250))
            "outfit300" -> WidgetUpdater.buildClock(this, Typefaces.outfit(this, 300))
            else -> WidgetUpdater.buildClock(this)
        }
        // Sample alarm line if the device has no alarm set.
        if (getSystemService(AlarmManager::class.java).nextAlarmClock == null) {
            views.setViewVisibility(R.id.alarm_group, View.VISIBLE)
            views.setTextViewText(R.id.alarm, "8:45 AM")
        }
        holder.addView(views.apply(this, holder))

        setContentView(root)
    }
}
