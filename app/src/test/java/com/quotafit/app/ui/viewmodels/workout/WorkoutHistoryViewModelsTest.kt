package com.quotafit.app.ui.viewmodels.workout

import androidx.lifecycle.SavedStateHandle
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.stats.ProgressPeriod
import com.quotafit.app.domain.stats.StatsPeriod
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class WorkoutHistoryViewModelsTest {
    @get:Rule val main = MainDispatcherRule()
    private val day = 24L * 60 * 60 * 1000
    private val now = 100 * day
    private val clock = object : Clock { override fun now() = Instant.fromEpochMilliseconds(now) }
    private lateinit var repository: WorkoutRepository

    private val old = WorkoutSessionEntity(1, "Legs", startTime = 20 * day, endTime = 20 * day + 3_600_000)
    private val recent = WorkoutSessionEntity(2, "Push", startTime = 95 * day, endTime = 95 * day + 1_800_000)
    private fun record(session: WorkoutSessionEntity, logId: Long, exerciseId: Long, name: String, category: String,
        number: Int, weight: Double, reps: Int) =
        WorkoutSetRecord(session.id, session.name, session.startTime!!, logId, exerciseId, name, category, number, weight, reps)

    private val records = MutableStateFlow(listOf(
        record(recent, 20, 2, "Bench", "CHEST", 1, 60.0, 10),
        record(recent, 21, 1, "Squat", "LEGS", 1, 90.0, 5),
        record(old, 10, 1, "Squat", "LEGS", 1, 80.0, 8),
        record(old, 10, 1, "Squat", "LEGS", 2, 85.0, 6)
    ))

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        every { repository.getFinishedSessions() } returns flowOf(listOf(recent, old))
        every { repository.getFinishedSetRecords() } returns records
    }

    @Test
    fun `history lists finished workouts and statistics follow the chosen period`() = runTest {
        val vm = WorkoutHistoryViewModel(repository, clock)

        assertEquals(listOf(2L, 1L), vm.history.value.map { it.sessionId })
        assertEquals(StatsPeriod.ALL, vm.period.value)
        assertEquals(listOf("Bench", "Squat"), vm.exercises.value.map { it.name })
        assertEquals(3, vm.muscleGroups.value.first { it.category == ExerciseCategory.LEGS }.setCount)

        vm.selectPeriod(StatsPeriod.MONTH)

        assertEquals(1, vm.muscleGroups.value.first { it.category == ExerciseCategory.LEGS }.setCount)
        assertEquals(1, vm.exercises.value.first { it.name == "Squat" }.sessionCount)
        assertEquals(2, vm.history.value.size)
    }

    @Test
    fun `session details show the workout and its exercises with sets`() = runTest {
        every { repository.getFinishedSessions() } returns flowOf(listOf(recent, old))
        val vm = WorkoutSessionHistoryViewModel(repository, SavedStateHandle(mapOf("sessionId" to 1L)))

        val state = vm.state.value!!
        assertEquals("Legs", state.workout.name)
        assertEquals(60, state.workout.durationMinutes)
        assertEquals(listOf("Squat"), state.exercises.map { it.exerciseName })
        assertEquals(2, state.exercises.single().sets.size)
    }

    @Test
    fun `exercise progress shows every workout of that exercise and switches the chart metric`() = runTest {
        val vm = ExerciseProgressViewModel(repository, SavedStateHandle(mapOf("exerciseId" to 1L)), clock, TimeZone.UTC)

        val stats = vm.stats.value!!
        assertEquals("Squat", stats.name)
        assertEquals(ProgressPeriod.QUARTER, vm.period.value)
        assertEquals(listOf(85.0, 90.0), vm.chartPoints.value.map { it.value })
        assertEquals(listOf(LocalDate(1970, 1, 21), LocalDate(1970, 4, 6)), vm.chartPoints.value.map { it.date })
        // 75 days between the two workouts: the line is dashed there.
        assertTrue(vm.chartPoints.value.last().gapBefore)
        vm.selectMetric(ProgressMetric.VOLUME)
        assertEquals(listOf(80.0 * 8 + 85.0 * 6, 450.0), vm.chartPoints.value.map { it.value })
        vm.selectMetric(ProgressMetric.REPS)
        assertEquals(listOf(14.0, 5.0), vm.chartPoints.value.map { it.value })
        // The last month holds only the recent workout.
        vm.selectPeriod(ProgressPeriod.MONTH)
        assertEquals(listOf(5.0), vm.chartPoints.value.map { it.value })
    }

    @Test
    fun `history gives the exercises of a workout for copying`() = runTest {
        val vm = WorkoutHistoryViewModel(repository, clock)

        val exercises = vm.exercisesOf(1L)

        assertEquals(listOf("Squat"), exercises.map { it.exerciseName })
        assertEquals(listOf(80.0, 85.0), exercises.single().sets.map { it.weight })
        assertTrue(vm.exercisesOf(99L).isEmpty())
    }

    @Test
    fun `selected finished workouts are deleted and selection ends`() = runTest {
        val running = WorkoutSessionEntity(3, "Now", startTime = 99 * day)
        coEvery { repository.getSessionById(1) } returns old
        coEvery { repository.getSessionById(2) } returns recent
        coEvery { repository.getSessionById(3) } returns running
        val vm = WorkoutHistoryViewModel(repository, clock)

        vm.selection.onLongPress(1L)
        vm.selection.onTap(3L)
        vm.deleteSelected()

        coVerify { repository.deleteSession(old) }
        coVerify(exactly = 0) { repository.deleteSession(running) }
        coVerify(exactly = 0) { repository.deleteSession(recent) }
        assertFalse(vm.selection.active)
    }

    @Test
    fun `session details delete the workout and report back`() = runTest {
        coEvery { repository.getSessionById(1) } returns old
        val vm = WorkoutSessionHistoryViewModel(repository, SavedStateHandle(mapOf("sessionId" to 1L)))
        var deleted = false

        vm.delete { deleted = true }

        coVerify { repository.deleteSession(old) }
        assertTrue(deleted)
    }

    @Test
    fun `unknown exercise has no progress`() = runTest {
        val vm = ExerciseProgressViewModel(repository, SavedStateHandle(mapOf("exerciseId" to 99L)), clock, TimeZone.UTC)
        assertNull(vm.stats.value)
        assertTrue(vm.chartPoints.value.isEmpty())
    }
}
