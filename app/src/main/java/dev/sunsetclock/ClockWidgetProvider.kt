package dev.sunsetclock

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import java.util.Date

class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = buildViews(context)
        ids.forEach { manager.updateAppWidget(it, views) }
        WeatherWorker.schedule(context)
    }

    override fun onEnabled(context: Context) {
        WeatherWorker.schedule(context)
        WeatherWorker.refreshNow(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED) {
            updateAll(context)
        }
    }

    companion object {

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = buildViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        internal fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_clock)

            val clockTap = activity(context, 1, clockIntent())
            views.setOnClickPendingIntent(R.id.clock, clockTap)
            views.setOnClickPendingIntent(R.id.date_group, activity(context, 2, calendarIntent()))
            views.setOnClickPendingIntent(R.id.weather_group, activity(context, 3, weatherIntent(context)))

            // Weather (cached by WeatherWorker)
            val weather = WeatherStore.read(context)
            views.setImageViewResource(
                R.id.weather_icon,
                if (weather != null) WeatherIcons.forCode(weather.code, weather.isDay) else R.drawable.ic_wx_sun,
            )
            views.setTextViewText(R.id.weather_temp, weather?.temp ?: "--")

            // Next alarm
            val alarmText = nextAlarmText(context)
            if (alarmText == null) {
                views.setViewVisibility(R.id.alarm_group, View.GONE)
            } else {
                views.setViewVisibility(R.id.alarm_group, View.VISIBLE)
                views.setTextViewText(R.id.alarm, alarmText)
                views.setOnClickPendingIntent(R.id.alarm_group, clockTap)
            }
            return views
        }

        private fun nextAlarmText(context: Context): String? {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            val info = alarmManager.nextAlarmClock ?: return null
            return DateFormat.getTimeFormat(context).format(Date(info.triggerTime))
        }

        private fun activity(context: Context, requestCode: Int, intent: Intent): PendingIntent =
            PendingIntent.getActivity(
                context,
                requestCode,
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        // Opens whichever app is your default clock.
        private fun clockIntent(): Intent = Intent(AlarmClock.ACTION_SHOW_ALARMS)

        // Opens whichever app is your default calendar.
        private fun calendarIntent(): Intent =
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)

        // Tries known weather apps first, then falls back to a web weather search.
        private fun weatherIntent(context: Context): Intent {
            val candidates = listOf(
                "com.google.android.apps.weather", // Pixel Weather
                "com.sec.android.daemonapp",       // Samsung Weather
                "com.oneplus.weather",             // OnePlus
                "com.coloros.weather2",            // Oppo / realme
                "com.motorola.weather",            // Motorola
            )
            for (pkg in candidates) {
                context.packageManager.getLaunchIntentForPackage(pkg)?.let { return it }
            }
            return Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=weather"))
        }
    }
}
