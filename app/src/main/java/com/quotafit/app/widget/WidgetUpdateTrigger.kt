package com.quotafit.app.widget

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** When the widget has to be redrawn: today's totals changed, or a new day started. */
object WidgetUpdateTrigger {
    fun nextDayStart(now: Instant, zone: TimeZone): Instant =
        now.toLocalDateTime(zone).date.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone)

    /**
     * Emits the current date, then the next one right after each local midnight.
     * The zone is read on every step, so a time zone change applies from the next day on.
     */
    fun days(
        clock: Clock = Clock.System,
        zone: () -> TimeZone = { TimeZone.currentSystemDefault() }
    ): Flow<LocalDate> = flow {
        while (true) {
            val current = clock.now()
            val currentZone = zone()
            emit(current.toLocalDateTime(currentZone).date)
            delay((nextDayStart(current, currentZone) - current).inWholeMilliseconds.coerceAtLeast(1))
        }
    }.distinctUntilChanged()

    /** The models to draw: today's live totals, switching to the new day at midnight, without repeats. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> refreshes(days: Flow<LocalDate>, modelFor: (LocalDate) -> Flow<T>): Flow<T> =
        days.flatMapLatest(modelFor).distinctUntilChanged()
}
