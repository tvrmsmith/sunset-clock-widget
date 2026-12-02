package dev.sunsetclock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Handles the minute tick plus time, time zone, boot and app-update changes. */
class TickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!WidgetUpdater.hasWidgets(context)) return
        WidgetUpdater.updateAll(context)
        MinuteTicker.schedule(context)
    }
}
