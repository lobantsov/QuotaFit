package com.quotafit.app.widget

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

/** When the widget has to be redrawn: today's totals changed, or a new day started. */
object WidgetUpdateTrigger {
    fun nextDayStart(now: ZonedDateTime): ZonedDateTime =
        now.toLocalDate().plusDays(1).atStartOfDay(now.zone)

    /** Emits the current date, then the next one right after each local midnight. */
    fun days(now: () -> ZonedDateTime): Flow<LocalDate> = flow {
        while (true) {
            val current = now()
            emit(current.toLocalDate())
            delay(Duration.between(current, nextDayStart(current)).toMillis().coerceAtLeast(1))
        }
    }.distinctUntilChanged()

    /** The models to draw: today's live totals, switching to the new day at midnight, without repeats. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> refreshes(days: Flow<LocalDate>, modelFor: (LocalDate) -> Flow<T>): Flow<T> =
        days.flatMapLatest(modelFor).distinctUntilChanged()
}
