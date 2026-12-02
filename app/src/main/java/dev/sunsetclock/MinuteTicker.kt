package dev.sunsetclock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Redraws the gradient clock on the minute. Uses exact alarms (USE_EXACT_ALARM, auto-granted
 * on Android 13+ for a sideloaded app) and falls back to an inexact alarm if exact ones are
 * not allowed. Each tick re-arms the next one, and stops once no widgets are left.
 */
object MinuteTicker {
    const val ACTION = "dev.sunsetclock.action.MINUTE_TICK"

    fun schedule(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        val nextMinute = (now / 60_000L + 1) * 60_000L

        val intent = Intent(context, TickReceiver::class.java).setAction(ACTION)
        val pending = PendingIntent.getBroadcast(
            context, 100, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pending)
        }
    }
}
