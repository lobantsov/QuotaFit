package com.quotafit.app.ui.viewmodels.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.RestTime
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.ImportWorkoutUseCase
import com.quotafit.app.domain.workoutimport.ExerciseMatch
import com.quotafit.app.domain.workoutimport.ExerciseMatcher
import com.quotafit.app.domain.workoutimport.ImportError
import com.quotafit.app.domain.workoutimport.ImportParseResult
import com.quotafit.app.domain.workoutimport.ImportPlan
import com.quotafit.app.domain.workoutimport.ImportPlanExercise
import com.quotafit.app.domain.workoutimport.ImportReview
import com.quotafit.app.domain.workoutimport.ImportedExercise
import com.quotafit.app.domain.workoutimport.ImportedSet
import com.quotafit.app.domain.workoutimport.NewExercise
import com.quotafit.app.domain.workoutimport.SetIssue
import com.quotafit.app.domain.workoutimport.WorkoutImportLimits
import com.quotafit.app.domain.workoutimport.WorkoutImportParser
import com.quotafit.app.domain.workoutimport.WorkoutRequestTemplate
import com.quotafit.shared.resources.Res
import com.quotafit.shared.resources.storage_error
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource

/** Which exercise an imported one becomes. */
sealed interface ExerciseChoice {
    /** A catalog exercise; [confirmed] is false while it was only picked as similar and not looked at. */
    data class Catalog(val exercise: ExerciseEntity, val confirmed: Boolean) : ExerciseChoice
    /** A new catalog exercise, added together with the workout. */
    data class Create(val exercise: NewExercise) : ExerciseChoice
    data object Unresolved : ExerciseChoice
}

data class ReviewExercise(
    val imported: ImportedExercise,
    val match: ExerciseMatch,
    val choice: ExerciseChoice,
    val sets: List<ImportedSet>,
    /** Rest between sets in seconds for this workout; null when none. */
    val restSeconds: Int? = imported.restSeconds
) {
    val oneSided: Boolean = when (choice) {
        is ExerciseChoice.Catalog -> choice.exercise.isUnilateral
        is ExerciseChoice.Create -> choice.exercise.oneSided
        ExerciseChoice.Unresolved -> imported.oneSided
    }
    /** Muscle group of the chosen exercise (names the sides of a one-sided set). */
    val category: ExerciseCategory = when (choice) {
        is ExerciseChoice.Catalog -> ExerciseCategory.from(choice.exercise.category)
        is ExerciseChoice.Create -> choice.exercise.category
        ExerciseChoice.Unresolved -> imported.group ?: ExerciseCategory.OTHER
    }
    /** Issue of each set, in order; null for a set without one. Worked out once per change. */
    val setIssues: List<SetIssue?> = sets.map(ImportReview::issue)
    val issues: List<SetIssue> = setIssues.filterNotNull()
    val ready: Boolean = choice != ExerciseChoice.Unresolved && WorkoutLimits.isValidSetCount(sets.size) &&
        SetIssue.INVALID !in issues
}

data class ImportReviewState(val name: String, val exercises: List<ReviewExercise>, val fixedDecimalComma: Boolean) {
    val setCount: Int get() = exercises.sumOf { it.sets.size }
}

/**
 * Import of a workout plan from text: the person pastes text, sees everything that was recognized, fixes
 * what is marked and confirms. Nothing is written before [save]; the text is only parsed, never run.
 */
class WorkoutImportViewModel(
    private val repository: WorkoutRepository,
    private val importWorkout: ImportWorkoutUseCase,
    private val worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    var text by mutableStateOf("")
        private set
    var inputError by mutableStateOf<ImportError?>(null)
        private set
    /** Null while the text is being entered. */
    var review by mutableStateOf<ImportReviewState?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var saveError by mutableStateOf<StringResource?>(null)
        private set

    fun updateText(value: String) {
        if (value.length > WorkoutImportLimits.MAX_TEXT) { inputError = ImportError.TOO_LONG; return }
        text = value
        inputError = null
    }

    /** Text taken from the clipboard after the person tapped "Paste"; null when it held no text. */
    fun paste(value: String?) {
        if (value.isNullOrBlank()) { inputError = ImportError.EMPTY; return }
        updateText(value)
    }

    /** The request template with the names of the catalog exercises, and nothing else from the person's data. */
    suspend fun template(): String = WorkoutRequestTemplate.build(repository.getExercises().first().map { it.name })

    fun read() {
        if (busy) return
        busy = true
        val input = text
        viewModelScope.launch {
            try {
                when (val result = withContext(worker) { WorkoutImportParser.parse(input) }) {
                    is ImportParseResult.Failure -> inputError = result.error
                    is ImportParseResult.Success -> {
                        val catalog = repository.getExercises().first()
                        val exercises = withContext(worker) {
                            val matcher = ExerciseMatcher.matcher(catalog)
                            result.workout.exercises.map { imported ->
                                val match = matcher(imported.name)
                                val choice = match.best?.let { ExerciseChoice.Catalog(it, confirmed = match.exact != null) }
                                    ?: ExerciseChoice.Unresolved
                                ReviewExercise(imported, match, choice, imported.sets)
                            }
                        }
                        review = ImportReviewState(result.workout.name, exercises, result.fixedDecimalComma)
                        saveError = null
                    }
                }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { inputError = ImportError.NOT_JSON
            } finally { busy = false }
        }
    }

    fun backToText() {
        review = null
        saveError = null
    }

    fun rename(name: String) = updateReview { it.copy(name = name.take(InputBounds.MAX_NAME_LENGTH)) }

    fun choose(index: Int, exercise: ExerciseEntity) = updateExercise(index) { it.copy(choice = ExerciseChoice.Catalog(exercise, true)) }

    /** Picks a catalog exercise by id, as the catalog picker returns it. */
    fun chooseById(index: Int, exerciseId: Long) {
        viewModelScope.launch {
            try {
                repository.getExerciseById(exerciseId)?.let { choose(index, it) }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { saveError = Res.string.storage_error }
        }
    }

    fun createNew(index: Int, exercise: NewExercise) = updateExercise(index) { it.copy(choice = ExerciseChoice.Create(exercise)) }

    fun removeExercise(index: Int) = updateReview { state ->
        state.copy(exercises = state.exercises.filterIndexed { i, _ -> i != index })
    }

    fun removeSet(index: Int, setIndex: Int) = updateExercise(index) { exercise ->
        exercise.copy(sets = exercise.sets.filterIndexed { i, _ -> i != setIndex })
    }

    /** Replaces a set's values typed by the person; false (and nothing changes) when one is not valid. */
    fun updateSet(index: Int, setIndex: Int, weight: String, reps: String, weightRight: String?, repsRight: String?,
        rest: String? = null): Boolean {
        fun weightOf(text: String) = parseWeight(text)?.takeIf(InputBounds::isValidWeight)
        fun repsOf(text: String) = text.trim().toIntOrNull()?.takeIf(InputBounds::isValidReps)
        val left = weightOf(weight) ?: return false
        val leftReps = repsOf(reps) ?: return false
        val right = weightRight?.let { weightOf(it) ?: return false }
        val rightReps = repsRight?.let { repsOf(it) ?: return false }
        val restSeconds = if (rest.isNullOrBlank()) null else RestTime.parse(rest) ?: return false
        updateExercise(index) { exercise ->
            exercise.copy(sets = exercise.sets.mapIndexed { i, set ->
                if (i == setIndex) set.copy(weight = left, reps = leftReps, weightRight = right, repsRight = rightReps, rightInvalid = false,
                    restSeconds = restSeconds)
                else set
            })
        }
        return true
    }

    /** Sets the rest typed by the person ("90" or "1:30", empty for none); false when it is not a valid time. */
    fun updateRest(index: Int, text: String): Boolean {
        val rest = if (text.isBlank()) null else RestTime.parse(text) ?: return false
        updateExercise(index) { it.copy(restSeconds = rest) }
        return true
    }

    val canSave: Boolean get() {
        val state = review ?: return false
        return !busy && InputBounds.isValidName(state.name.trim()) && state.exercises.isNotEmpty() && state.exercises.all { it.ready }
    }

    /** Saves the reviewed plan as one new workout; [onSaved] gets its id. */
    fun save(onSaved: (Long) -> Unit) {
        if (!canSave) return
        val state = review ?: return
        val plan = ImportPlan(state.name, state.exercises.map { exercise ->
            val sets = exercise.sets.mapNotNull(ImportReview::plannedSet)
            when (val choice = exercise.choice) {
                is ExerciseChoice.Catalog -> ImportPlanExercise(existingId = choice.exercise.id, sets = sets,
                    restSeconds = exercise.restSeconds)
                is ExerciseChoice.Create -> ImportPlanExercise(newExercise = choice.exercise, sets = sets,
                    restSeconds = exercise.restSeconds)
                ExerciseChoice.Unresolved -> return
            }
        })
        busy = true
        saveError = null
        viewModelScope.launch {
            try {
                importWorkout(plan)
                    .onSuccess { id -> text = ""; onSaved(id) }
                    .onFailure { saveError = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { saveError = Res.string.storage_error
            } finally { busy = false }
        }
    }

    private fun updateReview(change: (ImportReviewState) -> ImportReviewState) {
        review = review?.let(change)
        saveError = null
    }

    private fun updateExercise(index: Int, change: (ReviewExercise) -> ReviewExercise) = updateReview { state ->
        state.copy(exercises = state.exercises.mapIndexed { i, exercise -> if (i == index) change(exercise) else exercise })
    }
}
