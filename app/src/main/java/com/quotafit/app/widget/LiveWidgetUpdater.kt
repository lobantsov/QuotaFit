package com.quotafit.app.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Keeps one kind of widget in step with the app while the process lives: any change to today's
 * data in Room or DataStore redraws it, and a new day starts a fresh query at midnight.
 * Day changes while the app is closed are handled by [DayChangeAlarm].
 */
abstract class LiveWidgetUpdater<T>(private val context: Context, private val tag: String) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO +
        CoroutineExceptionHandler { _, error -> Log.w(tag, "Widget refresh stopped", error) })

    private var job: Job? = null

    protected abstract fun widget(): GlanceAppWidget
    protected abstract fun modelFor(date: LocalDate): Flow<T>

    /** Safe to call often: from app start and whenever the widget host reports a widget. */
    @Synchronized
    fun start() {
        if (job?.isActive == true) return
        job = scope.launch {
            if (GlanceAppWidgetManager(context).getGlanceIds(widget().javaClass).isEmpty()) return@launch
            DayChangeAlarm.schedule(context)
            WidgetUpdateTrigger.refreshes(WidgetUpdateTrigger.days { ZonedDateTime.now() }, ::modelFor)
                // The database is closed while a backup is restored; the app restarts right after.
                .catch { Log.w(tag, "Widget refresh stopped", it) }
                .collect { widget().updateAll(context) }
        }
    }
}
