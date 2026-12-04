@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.backhandler.BackHandler
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.RestTime
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.quotafit.app.domain.model.Side
import com.quotafit.app.domain.workoutimport.ImportError
import com.quotafit.app.domain.workoutimport.ImportedSet
import com.quotafit.app.domain.workoutimport.NewExercise
import com.quotafit.app.domain.workoutimport.SetIssue
import com.quotafit.app.domain.workoutimport.WorkoutImportLimits
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.platform.rememberTextCopier
import com.quotafit.app.ui.platform.rememberTextPaster
import com.quotafit.app.ui.viewmodels.workout.ExerciseChoice
import com.quotafit.app.ui.viewmodels.workout.ImportReviewState
import com.quotafit.app.ui.viewmodels.workout.ReviewExercise
import com.quotafit.app.ui.viewmodels.workout.WorkoutImportViewModel
import com.quotafit.app.ui.viewmodels.workout.formatWeight
import com.quotafit.app.ui.viewmodels.workout.labelRes
import com.quotafit.app.ui.viewmodels.workout.sideLabelRes
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Import of a workout plan from text: first the text (with the request template to copy and a paste
 * button), then a review of everything recognized. [onSaved] runs after the new workout is saved.
 */
@Composable
fun WorkoutImportScreen(onBack: () -> Unit, onSaved: (Long) -> Unit, viewModel: WorkoutImportViewModel = koinViewModel()) {
    val review = viewModel.review
    BackHandler(enabled = review != null) { viewModel.backToText() }
    if (review == null) ImportTextStep(viewModel, onBack)
    else ImportReviewStep(viewModel, review, onSaved)
}

@Composable
private fun ImportTextStep(viewModel: WorkoutImportViewModel, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copy = rememberTextCopier()
    val paste = rememberTextPaster()
    Scaffold(
        topBar = { NutritionTopBar(stringResource(Res.string.workout_import_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            BottomActionBar {
                NutritionButton(stringResource(Res.string.workout_import_read), viewModel::read,
                    enabled = viewModel.text.isNotBlank() && !viewModel.busy)
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(Res.string.workout_import_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
            QuotaOutlinedButton(stringResource(Res.string.workout_import_copy_template), {
                scope.launch {
                    copy(viewModel.template())
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(getString(Res.string.workout_import_template_copied))
                }
            }, icon = Icons.Default.ContentCopy)
            OutlinedTextField(
                value = viewModel.text,
                onValueChange = viewModel::updateText,
                label = { Text(stringResource(Res.string.workout_import_text_label)) },
                minLines = 6,
                maxLines = 12,
                textStyle = MaterialTheme.typography.bodySmall,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuotaOutlinedButton(stringResource(Res.string.workout_import_paste), { viewModel.paste(paste()) },
                    Modifier.weight(1f), icon = Icons.Default.ContentPaste)
                QuotaOutlinedButton(stringResource(Res.string.workout_import_clear), { viewModel.updateText("") },
                    Modifier.weight(1f), enabled = viewModel.text.isNotEmpty())
            }
            viewModel.inputError?.let { ErrorText(stringResource(it.messageRes(), *it.messageArgs())) }
        }
    }
}

@Composable
private fun ImportReviewStep(viewModel: WorkoutImportViewModel, review: ImportReviewState, onSaved: (Long) -> Unit) {
    var choosingFor by rememberSaveable { mutableStateOf<Int?>(null) }
    var creatingFor by rememberSaveable { mutableStateOf<Int?>(null) }
    var editing by rememberSaveable { mutableStateOf<Pair<Int, Int>?>(null) }
    var restFor by rememberSaveable { mutableStateOf<Int?>(null) }
    Scaffold(
        topBar = { NutritionTopBar(stringResource(Res.string.workout_import_review_title), onBack = viewModel::backToText) },
        bottomBar = {
            BottomActionBar {
                viewModel.saveError?.let { ErrorText(stringResource(it)) }
                if (!viewModel.canSave) Caption(stringResource(Res.string.workout_import_fix_hint))
                NutritionButton(stringResource(Res.string.workout_import_save), { viewModel.save(onSaved) }, enabled = viewModel.canSave)
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = review.name,
                onValueChange = viewModel::rename,
                label = { Text(stringResource(Res.string.workout_name_label)) },
                isError = review.name.isBlank(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Caption(stringResource(Res.string.workout_import_summary, review.exercises.size, review.setCount))
            if (review.fixedDecimalComma) Text(stringResource(Res.string.workout_import_decimal_fixed),
                color = MaterialTheme.colorScheme.tertiary, fontSize = 13.sp)
            review.exercises.forEachIndexed { index, exercise ->
                ReviewExerciseCard(
                    exercise = exercise,
                    onRemove = { viewModel.removeExercise(index) },
                    onChoose = { choosingFor = index },
                    onCreate = { creatingFor = index },
                    onSuggestion = { viewModel.choose(index, it) },
                    onEditSet = { setIndex -> editing = index to setIndex },
                    onEditRest = { restFor = index }
                )
            }
            TextButton(onClick = viewModel::backToText) { Text(stringResource(Res.string.workout_import_back_to_text)) }
        }
    }
    choosingFor?.let { index ->
        ExercisePickerDialog(
            excludedIds = emptySet(),
            onDismiss = { choosingFor = null },
            onConfirm = { ids ->
                ids.firstOrNull()?.let { id -> viewModel.chooseById(index, id) }
                choosingFor = null
            }
        )
    }
    creatingFor?.let { index ->
        val exercise = review.exercises.getOrNull(index)
        if (exercise == null) { creatingFor = null; return@let }
        val imported = exercise.imported
        val existing = (exercise.choice as? ExerciseChoice.Create)?.exercise
        CreateExerciseDialog(
            busy = false,
            error = null,
            initialCategory = existing?.category ?: imported.group ?: ExerciseCategory.OTHER,
            initialMuscles = existing?.muscles ?: listOfNotNull(imported.muscle?.let { MuscleTarget(it, Involvement.PRIMARY) }),
            initialName = existing?.name ?: imported.name,
            initialOneSided = existing?.oneSided ?: imported.oneSided,
            initialRestSeconds = existing?.restSeconds ?: exercise.restSeconds,
            onDismiss = { creatingFor = null },
            onCreate = { draft ->
                viewModel.createNew(index, NewExercise(draft.name, draft.category,
                    draft.equipment, draft.oneSided, draft.role, draft.bodyweight, draft.muscles, draft.restSeconds))
                creatingFor = null
            }
        )
    }
    restFor?.let { index ->
        val exercise = review.exercises.getOrNull(index)
        if (exercise == null) { restFor = null; return@let }
        RestDialog(exercise.restSeconds, onSave = { text -> if (viewModel.updateRest(index, text)) restFor = null }) { restFor = null }
    }
    editing?.let { (index, setIndex) ->
        val exercise = review.exercises.getOrNull(index)
        val set = exercise?.sets?.getOrNull(setIndex)
        if (exercise == null || set == null) { editing = null; return@let }
        var invalid by remember(index, setIndex) { mutableStateOf(false) }
        EditSetDialog(
            key = "$index-$setIndex",
            title = stringResource(Res.string.workout_import_set_title, setIndex + 1),
            weight = set.weight, reps = set.reps,
            weightRight = if (exercise.oneSided) set.weightRight ?: set.weight else null,
            repsRight = if (exercise.oneSided) set.repsRight ?: set.reps else null,
            error = if (invalid) stringResource(Res.string.workout_import_set_error, InputBounds.MAX_WEIGHT_KG.toInt(), InputBounds.MAX_REPS)
                else null,
            sideLabels = if (exercise.oneSided) stringResource(sideLabelRes(exercise.category, Side.LEFT)) to
                stringResource(sideLabelRes(exercise.category, Side.RIGHT)) else null,
            onSave = { weight, reps, weightRight, repsRight, rest ->
                if (viewModel.updateSet(index, setIndex, weight, reps, weightRight, repsRight, rest)) editing = null else invalid = true
            },
            withRest = true,
            rest = set.restSeconds,
            onDelete = { viewModel.removeSet(index, setIndex); editing = null },
            onDismiss = { editing = null }
        )
    }
}

/** One recognized exercise: what it becomes in the catalog, and its planned sets with marked problems. */
@Composable
private fun ReviewExerciseCard(
    exercise: ReviewExercise,
    onRemove: () -> Unit,
    onChoose: () -> Unit,
    onCreate: () -> Unit,
    onSuggestion: (ExerciseEntity) -> Unit,
    onEditSet: (Int) -> Unit,
    onEditRest: () -> Unit
) {
    ListCard {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(exercise.imported.name, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Close, stringResource(Res.string.workout_import_remove_exercise, exercise.imported.name),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            ChoiceStatus(exercise.choice)
            val choice = exercise.choice
            val unsure = choice == ExerciseChoice.Unresolved || (choice is ExerciseChoice.Catalog && !choice.confirmed)
            if (unsure && exercise.match.suggestions.isNotEmpty()) {
                Caption(stringResource(Res.string.workout_import_maybe))
                ChipFlow(exercise.match.suggestions, { false }, { it.name }, onSuggestion)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onChoose) { Text(stringResource(Res.string.workout_import_choose)) }
                TextButton(onClick = onCreate) {
                    Text(stringResource(if (choice is ExerciseChoice.Create) Res.string.workout_import_change else Res.string.workout_import_create))
                }
            }
        }
        ListDivider()
        Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(exercise.restSeconds?.let { stringResource(Res.string.workout_import_rest, RestTime.format(it)) }
                ?: stringResource(Res.string.workout_import_rest_none), Modifier.weight(1f), fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onEditRest) { Text(stringResource(Res.string.workout_import_change)) }
        }
        if (exercise.sets.isEmpty()) {
            ListDivider()
            ErrorText(stringResource(Res.string.workout_import_no_sets), Modifier.padding(12.dp))
            return@ListCard
        }
        ListDivider()
        Column(Modifier.padding(horizontal = 12.dp)) {
            SetTableHeader()
            exercise.sets.zip(exercise.setIssues).forEachIndexed { setIndex, (set, issue) ->
                ListDivider()
                ReviewSetRow(setIndex + 1, set, issue, exercise.oneSided) { onEditSet(setIndex) }
            }
        }
    }
}

@Composable
private fun ChoiceStatus(choice: ExerciseChoice) {
    when (choice) {
        is ExerciseChoice.Catalog -> {
            val label = stringResource(if (choice.confirmed) Res.string.workout_import_matched else Res.string.workout_import_similar)
            Text(label, fontSize = 12.sp,
                color = if (choice.confirmed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.tertiary)
            Text(choice.exercise.name, color = MaterialTheme.colorScheme.primary)
        }
        is ExerciseChoice.Create -> Text(stringResource(Res.string.workout_import_new_exercise,
            stringResource(choice.exercise.category.labelRes())), color = MaterialTheme.colorScheme.primary)
        ExerciseChoice.Unresolved -> ErrorText(stringResource(Res.string.workout_import_unknown))
    }
}

/** A planned set; an invalid value is red, an unusual one is marked; a tap opens the editor. */
@Composable
private fun ReviewSetRow(number: Int, set: ImportedSet, issue: SetIssue?, oneSided: Boolean, onClick: () -> Unit) {
    val color = when (issue) {
        SetIssue.INVALID -> MaterialTheme.colorScheme.error
        SetIssue.SUSPICIOUS -> MaterialTheme.colorScheme.tertiary
        null -> Color.Unspecified
    }
    fun shown(weight: Double?, reps: Int?) = (weight?.let(::formatWeight) ?: "?") to (reps?.toString() ?: "?")
    val (weight, reps) = shown(set.weight, set.reps)
    val (weightText, repsText) = if (oneSided) {
        val left = stringResource(Res.string.side_left_short)
        val right = stringResource(Res.string.side_right_short)
        val (rightWeight, rightReps) = if (set.rightInvalid) "?" to "?" else shown(set.weightRight ?: set.weight, set.repsRight ?: set.reps)
        "$left $weight\n$right $rightWeight" to "$left $reps\n$right $rightReps"
    } else weight to reps
    val issueText = when (issue) {
        SetIssue.INVALID -> stringResource(Res.string.workout_import_set_invalid)
        SetIssue.SUSPICIOUS -> stringResource(Res.string.workout_import_set_suspicious)
        null -> null
    }
    Column(Modifier.clickable(onClick = onClick).padding(vertical = 6.dp)) {
        SetTableRow(Modifier.heightIn(min = 40.dp),
            number = {
                Column {
                    Text("$number", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (set.warmup) Text(stringResource(Res.string.workout_set_warmup), fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            weight = { Text(weightText, color = color, fontSize = 16.sp) },
            reps = { Text(repsText, color = color, fontSize = 16.sp) },
            action = {
                Icon(Icons.Default.Edit, stringResource(Res.string.workout_set_edit, number),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            })
        set.restSeconds?.let { Caption(stringResource(Res.string.workout_set_rest_after, RestTime.format(it))) }
        issueText?.let { Text(it, color = color, fontSize = 12.sp) }
    }
}

/** Rest between sets of one imported exercise: seconds or minutes:seconds, empty for none. */
@Composable
internal fun RestDialog(restSeconds: Int?, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(restSeconds?.let(RestTime::format).orEmpty()) }
    val valid = text.isBlank() || RestTime.parse(text) != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.exercise_rest_label)) },
        text = {
            OutlinedTextField(text, { text = it.take(5) }, singleLine = true, isError = !valid, placeholder = { Text("1:30") },
                supportingText = { Text(stringResource(if (valid) Res.string.exercise_rest_hint else Res.string.workout_error_rest)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        },
        confirmButton = { TextButton(onClick = { onSave(text) }, enabled = valid) { Text(stringResource(Res.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } }
    )
}

@Composable
private fun ErrorText(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)

private fun ImportError.messageRes() = when (this) {
    ImportError.EMPTY -> Res.string.workout_import_error_empty
    ImportError.TOO_LONG -> Res.string.workout_import_error_too_long
    ImportError.NOT_JSON -> Res.string.workout_import_error_not_json
    ImportError.TOO_DEEP -> Res.string.workout_import_error_too_deep
    ImportError.WRONG_FORMAT -> Res.string.workout_import_error_wrong_format
    ImportError.UNSUPPORTED_VERSION -> Res.string.workout_import_error_version
    ImportError.NO_EXERCISES -> Res.string.workout_import_error_no_exercises
    ImportError.TOO_MANY_EXERCISES -> Res.string.workout_import_error_too_many_exercises
    ImportError.TOO_MANY_SETS -> Res.string.workout_import_error_too_many_sets
}

private fun ImportError.messageArgs(): Array<Any> = when (this) {
    ImportError.TOO_LONG -> arrayOf(WorkoutImportLimits.MAX_TEXT)
    ImportError.TOO_MANY_EXERCISES -> arrayOf(WorkoutImportLimits.MAX_EXERCISES)
    ImportError.TOO_MANY_SETS -> arrayOf(WorkoutImportLimits.MAX_SETS)
    else -> emptyArray()
}
