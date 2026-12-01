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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetUpdateTriggerTest {
    private val kyiv = ZoneId.of("Europe/Kyiv")
    private val targets = NutritionTargets(2000, 150.0, 70.0, 200.0)

    private fun model(kcal: Double) =
        NutritionWidgetMapper.map(NutritionAmounts(calories = kcal), targets, Locale.US)

    @Test
    fun nextDayStartIsLocalMidnight() {
        val now = ZonedDateTime.of(2026, 12, 1, 23, 59, 30, 0, kyiv)

        assertEquals(ZonedDateTime.of(2026, 12, 2, 0, 0, 0, 0, kyiv), WidgetUpdateTrigger.nextDayStart(now))
    }

    @Test
    fun nextDayStartAcrossDst() {
        val now = ZonedDateTime.of(2026, 3, 28, 12, 0, 0, 0, kyiv)
        val next = WidgetUpdateTrigger.nextDayStart(now)

        assertEquals(LocalDate.of(2026, 3, 29), next.toLocalDate())
        assertEquals(0, next.hour)
    }

    @Test
    fun daysEmitTodayThenNextDayAtMidnight() = runTest {
        val start = ZonedDateTime.of(2026, 12, 1, 23, 0, 0, 0, kyiv).toInstant().toEpochMilli()
        val clock = { ZonedDateTime.ofInstant(Instant.ofEpochMilli(start + testScheduler.currentTime), kyiv) }
        val seen = mutableListOf<LocalDate>()
        val job = launch { WidgetUpdateTrigger.days(clock).collect { seen += it } }

        runCurrent()
        assertEquals(listOf(LocalDate.of(2026, 12, 1)), seen)
        advanceTimeBy(60 * 60 * 1000L - 1)
        runCurrent()
        assertEquals(1, seen.size)
        advanceTimeBy(2)
        runCurrent()
        assertEquals(listOf(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2)), seen)
        job.cancel()
    }

    @Test
    fun refreshOnlyWhenShownValuesChange() = runTest {
        // Room re-emits on every write to the table, even when today's totals stay the same.
        val emissions = flowOf(model(100.0), model(100.0), model(350.0), model(350.0))

        val seen = WidgetUpdateTrigger.refreshes(flowOf(LocalDate.of(2026, 12, 1))) { emissions }.toList()

        assertEquals(listOf(model(100.0), model(350.0)), seen)
    }

    @Test
    fun refreshFollowsLiveChanges() = runTest {
        val day = MutableStateFlow(model(100.0))
        val seen = mutableListOf<NutritionWidgetModel>()
        val job = launch {
            WidgetUpdateTrigger.refreshes(flowOf(LocalDate.of(2026, 12, 1))) { day }.collect { seen += it }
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
        val first = LocalDate.of(2026, 12, 1)
        val second = first.plusDays(1)
        val sources: Map<LocalDate, Flow<NutritionWidgetModel>> =
            mapOf(first to flowOf(model(1800.0)), second to flowOf(model(0.0)))

        val seen = WidgetUpdateTrigger.refreshes(flowOf(first, second)) { sources.getValue(it) }
            .take(2).toList()

        assertEquals(listOf(model(1800.0), model(0.0)), seen)
    }
}
