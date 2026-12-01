package com.quotafit.app.widget

import com.quotafit.app.ui.viewmodels.food.NutritionAmounts
import com.quotafit.app.domain.model.NutritionTargets
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetUpdateTriggerTest {
    private val kyiv = TimeZone.of("Europe/Kyiv")
    private val targets = NutritionTargets(2000, 150.0, 70.0, 200.0)

    private fun model(kcal: Double) =
        NutritionWidgetMapper.map(NutritionAmounts(calories = kcal), targets, Locale.US)

    @Test
    fun nextDayStartIsLocalMidnight() {
        val now = LocalDateTime(2026, 12, 1, 23, 59, 30).toInstant(kyiv)

        assertEquals(LocalDateTime(2026, 12, 2, 0, 0).toInstant(kyiv), WidgetUpdateTrigger.nextDayStart(now, kyiv))
        assertEquals(Instant.parse("2026-12-01T22:00:00Z"), WidgetUpdateTrigger.nextDayStart(now, kyiv))
    }

    @Test
    fun nextDayStartAcrossDst() {
        val now = LocalDateTime(2026, 3, 28, 12, 0).toInstant(kyiv)
        val next = WidgetUpdateTrigger.nextDayStart(now, kyiv).toLocalDateTime(kyiv)

        assertEquals(LocalDate(2026, 3, 29), next.date)
        assertEquals(0, next.hour)
    }

    @Test
    fun daysEmitTodayThenNextDayAtMidnight() = runTest {
        val start = LocalDateTime(2026, 12, 1, 23, 0).toInstant(kyiv).toEpochMilliseconds()
        val clock = object : Clock {
            override fun now() = Instant.fromEpochMilliseconds(start + testScheduler.currentTime)
        }
        val seen = mutableListOf<LocalDate>()
        val job = launch { WidgetUpdateTrigger.days(clock) { kyiv }.collect { seen += it } }

        runCurrent()
        assertEquals(listOf(LocalDate(2026, 12, 1)), seen)
        advanceTimeBy(60 * 60 * 1000L - 1)
        runCurrent()
        assertEquals(1, seen.size)
        advanceTimeBy(2)
        runCurrent()
        assertEquals(listOf(LocalDate(2026, 12, 1), LocalDate(2026, 12, 2)), seen)
        job.cancel()
    }

    @Test
    fun refreshOnlyWhenShownValuesChange() = runTest {
        // Room re-emits on every write to the table, even when today's totals stay the same.
        val emissions = flowOf(model(100.0), model(100.0), model(350.0), model(350.0))

        val seen = WidgetUpdateTrigger.refreshes(flowOf(LocalDate(2026, 12, 1))) { emissions }.toList()

        assertEquals(listOf(model(100.0), model(350.0)), seen)
    }

    @Test
    fun refreshFollowsLiveChanges() = runTest {
        val day = MutableStateFlow(model(100.0))
        val seen = mutableListOf<NutritionWidgetModel>()
        val job = launch {
            WidgetUpdateTrigger.refreshes(flowOf(LocalDate(2026, 12, 1))) { day }.collect { seen += it }
        }

        runCurrent()
        day.value = model(350.0) // entry added
        runCurrent()
        day.value = model(100.0) // entry deleted
        runCurrent()

        assertEquals(listOf(model(100.0), model(350.0), model(100.0)), seen)
        job.cancel()
    }

    @Test
    fun dayChangeSwitchesToNewDayTotals() = runTest {
        val first = LocalDate(2026, 12, 1)
        val second = first.plus(1, DateTimeUnit.DAY)
        val sources: Map<LocalDate, Flow<NutritionWidgetModel>> =
            mapOf(first to flowOf(model(1800.0)), second to flowOf(model(0.0)))

        val seen = WidgetUpdateTrigger.refreshes(flowOf(first, second)) { sources.getValue(it) }
            .take(2).toList()

        assertEquals(listOf(model(1800.0), model(0.0)), seen)
    }
}
