package com.quotafit.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/** Redraws the widget at local midnight so a new day starts from zero even when the app is closed. */
object DayChangeAlarm {
    const val ACTION_DAY_CHANGED = "com.quotafit.app.widget.DAY_CHANGED"

    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val at = WidgetUpdateTrigger.nextDayStart(Clock.System.now(), TimeZone.currentSystemDefault()).toEpochMilliseconds()
        // Inexact on purpose: no exact-alarm permission, and a few minutes after midnight is fine.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC, at, pendingIntent(context))
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, DayChangeReceiver::class.java).setAction(ACTION_DAY_CHANGED),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/** Midnight alarm and clock or time-zone changes: redraw and plan the next midnight. */
class DayChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                NutritionWidget().updateAll(context)
                WaterWidget().updateAll(context)
                if (anyWidgetPlaced(context)) DayChangeAlarm.schedule(context)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val HANDLED = setOf(DayChangeAlarm.ACTION_DAY_CHANGED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_DATE_CHANGED)
    }
}
