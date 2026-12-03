package dev.sunsetclock

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews

/** Builds and pushes the RemoteViews for both widget styles. */
object WidgetUpdater {

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)

        val clockIds = manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
        if (clockIds.isNotEmpty()) {
            val views = buildClock(context)
            clockIds.forEach { manager.updateAppWidget(it, views) }
        }

        val stackedIds = manager.getAppWidgetIds(ComponentName(context, StackedWidgetProvider::class.java))
        if (stackedIds.isNotEmpty()) {
            val views = buildStacked(context)
            stackedIds.forEach { manager.updateAppWidget(it, views) }
        }
    }

    fun hasWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java)).isNotEmpty() ||
            manager.getAppWidgetIds(ComponentName(context, StackedWidgetProvider::class.java)).isNotEmpty()
    }

    /** Style A: hand-drawn neon outline digits (gradient edge, translucent fill) with a pink glow. */
    fun buildClock(context: Context, strokeEm: Float = 0.17f): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_clock)
        val text = ClockRenderer.timeLines(context, stacked = false)[0]
        views.setImageViewBitmap(R.id.clock_image, OutlineClock.render(context, text, strokeEm = strokeEm))
        WidgetCommon.bind(context, views)
        return views
    }

    /** Previous style A: gradient text in a font (kept for comparison previews). */
    fun buildClockText(context: Context, typeface: android.graphics.Typeface): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_clock)
        val bitmap = ClockRenderer.render(
            context,
            ClockRenderer.timeLines(context, stacked = false),
            typeface,
            sizeDp = 120f,
            lineHeight = 1f,
            letterSpacingEm = 0f,
            glowDp = 14f,
            gapEm = 0.27f,
        )
        views.setImageViewBitmap(R.id.clock_image, bitmap)
        WidgetCommon.bind(context, views)
        return views
    }

    /** Style B: hour stacked over minute in huge extra-light gradient digits. */
    fun buildStacked(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_stacked)
        val bitmap = ClockRenderer.render(
            context,
            ClockRenderer.timeLines(context, stacked = true),
            Typefaces.outfit(context, 200),
            sizeDp = 164f,
            lineHeight = 0.86f,
            letterSpacingEm = -0.04f,
            glowDp = 0f,
        )
        views.setImageViewBitmap(R.id.clock_image, bitmap)
        WidgetCommon.bind(context, views)
        return views
    }
}
