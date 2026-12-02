package dev.sunsetclock

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

/** Both widget styles behave the same; the layout is chosen by WidgetUpdater. */
open class BaseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetUpdater.updateAll(context)
        MinuteTicker.schedule(context)
        WeatherWorker.schedule(context)
    }

    override fun onEnabled(context: Context) {
        MinuteTicker.schedule(context)
        WeatherWorker.schedule(context)
        WeatherWorker.refreshNow(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED) {
            WidgetUpdater.updateAll(context)
        }
    }
}

/** Style A: Neon Thin with the sunset gradient. */
class ClockWidgetProvider : BaseWidgetProvider()

/** Style B: Stacked Giant. */
class StackedWidgetProvider : BaseWidgetProvider()
