package com.quotafit.app.ui.viewmodels.workout

import androidx.lifecycle.SavedStateHandle
import com.quotafit.app.data.local.entity.WeightLogEntity
import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.data.repository.WeightRepository
import com.quotafit.app.domain.model.ExerciseCategory.*
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.stats.ProgressPeriod
import com.quotafit.app.utils.FixedClock
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MuscleProgressViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val day = 24L * 60 * 60 * 1000
    private val now = 400 * day
    private lateinit var workouts: WorkoutRepository
    private lateinit var weights: WeightRepository

    private fun record(daysAgo: Int, exerciseId: Long, category: String, weight: Double, bodyweight: Boolean = false) =
        WorkoutSetRecord(daysAgo.toLong(), "W", now - daysAgo * day, exerciseId * 1000 + daysAgo, exerciseId, "E$exerciseId",
            category, 1, weight, 1, isBodyweight = bodyweight)

    private val records = listOf(
        record(60, 1, "BACK", 100.0), record(7, 1, "BACK", 110.0), record(0, 1, "BACK", 121.0),
        record(20, 2, "CHEST", 50.0), record(10, 2, "CHEST", 55.0),
        record(30, 3, "ARMS", 0.0, bodyweight = true), record(5, 3, "ARMS", 5.0, bodyweight = true)
    )

    @Before
    fun setUp() {
        workouts = mockk(relaxed = true)
        weights = mockk(relaxed = true)
        every { workouts.getFinishedSetRecords() } returns flowOf(records)
        every { workouts.getExerciseMuscles() } returns flowOf(mapOf(
            1L to listOf(MuscleTarget(Muscle.LATS, Involvement.PRIMARY), MuscleTarget(Muscle.BICEPS, Involvement.SECONDARY)),
            2L to listOf(MuscleTarget(Muscle.CHEST, Involvement.PRIMARY), MuscleTarget(Muscle.TRICEPS, Involvement.SECONDARY)),
            3L to listOf(MuscleTarget(Muscle.BICEPS, Involvement.PRIMARY))))
        every { weights.history() } returns flowOf(listOf(WeightLogEntity(1, 100.0, now - 100 * day)))
    }

    private fun vm(category: String? = null) = MuscleProgressViewModel(workouts, weights, FixedClock(now),
        SavedStateHandle(if (category == null) emptyMap() else mapOf("category" to category)), TimeZone.UTC)

    @Test
    fun `opens on the group from navigation for three months`() = runTest {
        val state = vm("CHEST").state.value
        assertEquals(listOf(CHEST), state.selected)
        assertEquals(ProgressPeriod.QUARTER, state.period)
        assertEquals(setOf(CHEST), state.groups.keys)
    }

    @Test
    fun `without a group it opens on the one trained last`() = runTest {
        assertEquals(listOf(BACK), vm().state.value.selected)
        assertEquals(listOf(BACK), vm("CORE").state.value.selected)
    }

    @Test
    fun `groups are added and removed but one always stays`() = runTest {
        val vm = vm("BACK")
        vm.toggle(ARMS)
        vm.toggle(CHEST)
        // Chips keep their order whatever order they were tapped in.
        assertEquals(listOf(CHEST, BACK, ARMS), vm.state.value.selected)
        vm.toggle(BACK)
        vm.toggle(CHEST)
        assertEquals(listOf(ARMS), vm.state.value.selected)
        vm.toggle(ARMS)
        assertEquals(listOf(ARMS), vm.state.value.selected)
    }

    @Test
    fun `showing a group leaves only that group`() = runTest {
        val vm = vm("BACK")
        vm.toggle(ARMS)
        vm.show(CHEST)
        assertEquals(listOf(CHEST), vm.state.value.selected)
        // Groups the chart has no chip for are ignored.
        vm.show(CORE)
        assertEquals(listOf(CHEST), vm.state.value.selected)
    }

    @Test
    fun `changing the period rebases the group`() = runTest {
        val vm = vm("BACK")
        vm.selectPeriod(ProgressPeriod.YEAR)
        val year = vm.state.value.groups.getValue(BACK).change
        vm.selectPeriod(ProgressPeriod.MONTH)
        val month = vm.state.value.groups.getValue(BACK)
        assertEquals(ProgressPeriod.MONTH, vm.state.value.period)
        assertEquals(0.0, month.points.first().value, 1e-12)
        assertTrue(month.change > 0)
        assertTrue(year > month.change)
    }

    @Test
    fun `bodyweight exercises use the logged body weight`() = runTest {
        val arms = vm("ARMS").state.value.groups.getValue(ARMS)
        val pullUp = arms.exercises.single()
        assertEquals(5.0, pullUp.last.weight, 0.0)
        assertEquals(100.0 * 0.95 + 5.0, pullUp.last.e1rm, 1e-9)
        assertTrue(arms.change > 0)
    }

    @Test
    fun `a group without sets has no points`() = runTest {
        assertTrue(vm("LEGS").state.value.groups.getValue(LEGS).points.isEmpty())
    }

    @Test
    fun `muscles open on the main muscle trained last and list only trained ones`() = runTest {
        val vm = vm()
        assertEquals(ProgressScope.GROUPS, vm.state.value.scope)
        vm.selectScope(ProgressScope.MUSCLES)
        val state = vm.state.value
        assertEquals(ProgressScope.MUSCLES, state.scope)
        assertEquals(listOf(Muscle.CHEST, Muscle.LATS, Muscle.BICEPS, Muscle.TRICEPS), state.muscles)
        assertEquals(listOf(Muscle.LATS), state.selectedMuscles)
        assertEquals(setOf(Muscle.LATS), state.muscleProgress.keys)
    }

    @Test
    fun `muscles overlay like groups and one always stays`() = runTest {
        val vm = vm()
        vm.selectScope(ProgressScope.MUSCLES)
        vm.toggleMuscle(Muscle.TRICEPS)
        vm.toggleMuscle(Muscle.BICEPS)
        assertEquals(listOf(Muscle.LATS, Muscle.BICEPS, Muscle.TRICEPS), vm.state.value.selectedMuscles)
        vm.toggleMuscle(Muscle.LATS)
        vm.toggleMuscle(Muscle.BICEPS)
        vm.toggleMuscle(Muscle.TRICEPS)
        assertEquals(listOf(Muscle.TRICEPS), vm.state.value.selectedMuscles)
        // Biceps: the pull-up as the main exercise and the row only as a helper.
        vm.toggleMuscle(Muscle.BICEPS)
        val biceps = vm.state.value.muscleProgress.getValue(Muscle.BICEPS)
        assertEquals(setOf(1L, 3L), biceps.exercises.map { it.exerciseId }.toSet())
    }

    @Test
    fun `showing a group switches back to groups`() = runTest {
        val vm = vm()
        vm.selectScope(ProgressScope.MUSCLES)
        vm.show(CHEST)
        assertEquals(ProgressScope.GROUPS, vm.state.value.scope)
        assertEquals(listOf(CHEST), vm.state.value.selected)
    }
}
