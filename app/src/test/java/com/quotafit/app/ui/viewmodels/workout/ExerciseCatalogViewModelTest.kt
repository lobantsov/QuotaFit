package com.quotafit.app.ui.viewmodels.workout

import com.quotafit.shared.resources.*

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.CreateExerciseUseCase
import com.quotafit.app.domain.usecase.UpdateExerciseUseCase
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ExerciseCatalogViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var repository: WorkoutRepository

    private val squat = ExerciseEntity(1, "Squat", "LEGS", "BARBELL")
    private val press = ExerciseEntity(2, "Leg press", "LEGS", "MACHINE")
    private val curl = ExerciseEntity(3, "Curl", "ARMS", "DUMBBELL")
    private val quads = listOf(MuscleTarget(Muscle.QUADS, Involvement.PRIMARY))
    private val old = ExerciseEntity(4, "Old row", "BACK", "BARBELL", isArchived = true)

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        every { repository.getExercises() } returns flowOf(listOf(curl, press, squat))
        every { repository.getArchivedExercises() } returns flowOf(listOf(old))
        every { repository.getExerciseUsage() } returns flowOf(mapOf(1L to 5))
        every { repository.getExerciseMuscles() } returns flowOf(mapOf(1L to quads))
        coEvery { repository.getExerciseById(1) } returns squat
        coEvery { repository.getExerciseById(3) } returns curl
    }

    private fun vm() = ExerciseCatalogViewModel(repository, CreateExerciseUseCase(repository), UpdateExerciseUseCase(repository))

    @Test
    fun `catalog is grouped, searchable, filterable and shows usage`() = runTest {
        val vm = vm()
        assertEquals(listOf(ExerciseCategory.LEGS, ExerciseCategory.ARMS), vm.groups.value.map { it.first })
        assertEquals(5, vm.usage.value[1L])

        vm.query = "press"
        assertEquals(listOf("Leg press"), vm.groups.value.flatMap { it.second }.map { it.name })
        vm.query = ""
        vm.selectCategory(ExerciseCategory.ARMS)
        assertEquals(listOf("Curl"), vm.groups.value.flatMap { it.second }.map { it.name })

        vm.selectCategory(null)
        vm.toggleArchived()
        assertEquals(listOf("Old row"), vm.groups.value.flatMap { it.second }.map { it.name })
    }

    @Test
    fun `deleting keeps used exercises hidden and says so`() = runTest {
        coEvery { repository.deleteExercise(squat) } returns false
        coEvery { repository.deleteExercise(curl) } returns true
        val vm = vm()

        vm.selection.onLongPress(1L)
        vm.selection.onTap(3L)
        vm.deleteSelected()

        coVerify { repository.deleteExercise(squat) }
        coVerify { repository.deleteExercise(curl) }
        assertEquals(Res.string.exercise_hidden_in_use, vm.message)
        assertFalse(vm.selection.active)
    }

    @Test
    fun `an exercise is created, edited and restored`() = runTest {
        coEvery { repository.findExerciseByName(any()) } returns null
        val vm = vm()
        var closed = 0

        vm.save(null, "Lunge", ExerciseCategory.LEGS, Equipment.DUMBBELL, 12.0, oneSided = true, muscles = quads) { closed++ }
        coVerify { repository.addExercise(ExerciseEntity(name = "Lunge", category = "LEGS", equipment = "DUMBBELL",
            workingWeight = 12.0, isUnilateral = true)) }

        vm.save(squat, "Back squat", ExerciseCategory.LEGS, Equipment.BARBELL, null, oneSided = false) { closed++ }
        coVerify { repository.updateExercise(squat.copy(name = "Back squat")) }

        vm.restore(old) { closed++ }
        coVerify { repository.restoreExercise(4) }
        assertEquals(3, closed)
        assertNull(vm.error)
    }

    @Test
    fun `rest between sets is saved with the exercise`() = runTest {
        coEvery { repository.findExerciseByName(any()) } returns null
        val vm = vm()

        vm.save(null, "Lunge", ExerciseCategory.LEGS, Equipment.DUMBBELL, null, oneSided = false, muscles = quads,
            restSeconds = 75) {}
        coVerify { repository.addExercise(ExerciseEntity(name = "Lunge", category = "LEGS", equipment = "DUMBBELL", restSeconds = 75)) }
        vm.save(squat, "Squat", ExerciseCategory.LEGS, Equipment.BARBELL, null, oneSided = false, restSeconds = 180) {}
        coVerify { repository.updateExercise(squat.copy(restSeconds = 180)) }
    }

    @Test
    fun `role and bodyweight are saved with the exercise`() = runTest {
        coEvery { repository.findExerciseByName(any()) } returns null
        val vm = vm()

        vm.save(null, "Dips", ExerciseCategory.CHEST, Equipment.BODYWEIGHT, null, oneSided = false,
            role = ExerciseRole.ACCESSORY, bodyweight = true, muscles = listOf(MuscleTarget(Muscle.CHEST, Involvement.PRIMARY))) {}
        coVerify { repository.addExercise(ExerciseEntity(name = "Dips", category = "CHEST", equipment = "BODYWEIGHT",
            role = "ACCESSORY", isBodyweight = true)) }

        vm.save(squat, "Squat", ExerciseCategory.LEGS, Equipment.BARBELL, null, oneSided = false,
            role = ExerciseRole.ACCESSORY, bodyweight = false) {}
        coVerify { repository.updateExercise(squat.copy(role = "ACCESSORY")) }
    }

    @Test
    fun `muscles are shown per exercise and saved with an edit`() = runTest {
        coEvery { repository.findExerciseByName(any()) } returns null
        val vm = vm()
        assertEquals(quads, vm.muscles.value[1L])
        val legs = quads + MuscleTarget(Muscle.GLUTES, Involvement.SECONDARY)

        vm.save(squat, "Squat", ExerciseCategory.LEGS, Equipment.BARBELL, null, oneSided = false, muscles = legs) { }

        coVerify { repository.setExerciseMuscles(1, legs) }
    }
}
