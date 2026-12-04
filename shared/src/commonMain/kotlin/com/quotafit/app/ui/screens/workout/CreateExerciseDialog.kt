package com.quotafit.app.ui.screens.workout

import org.jetbrains.compose.resources.StringResource

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.MuscleTargets
import com.quotafit.app.domain.model.RestTime
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.quotafit.app.domain.model.muscles
import com.quotafit.app.ui.components.ChipFlow
import com.quotafit.app.ui.components.CompactNumberField
import com.quotafit.app.ui.viewmodels.workout.labelRes
import com.quotafit.app.ui.viewmodels.workout.parseWeight
import com.quotafit.app.ui.viewmodels.workout.formatWeight
import com.quotafit.app.data.local.entity.ExerciseEntity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/** What the exercise form produces. */
data class ExerciseDraft(
    val name: String,
    val category: ExerciseCategory,
    val equipment: Equipment,
    val workingWeight: Double?,
    val oneSided: Boolean,
    val role: ExerciseRole,
    val bodyweight: Boolean,
    val muscles: List<MuscleTarget>,
    /** Rest between sets in seconds; null when left empty. */
    val restSeconds: Int? = null
)

/**
 * Form for a catalog exercise: a new one, or [initial] (with its [initialMuscles]) to change. After the
 * group the person picks the muscle it trains; it cannot be saved without one. [usage] is how many
 * workouts use it; [onRestore] is shown for a hidden exercise. A new exercise can start from [initialName]
 * and [initialOneSided].
 */
@Composable
fun CreateExerciseDialog(
    busy: Boolean,
    error: StringResource?,
    initialCategory: ExerciseCategory,
    onDismiss: () -> Unit,
    onCreate: (ExerciseDraft) -> Unit,
    initial: ExerciseEntity? = null,
    usage: Int = 0,
    onRestore: (() -> Unit)? = null,
    initialMuscles: List<MuscleTarget> = emptyList(),
    initialName: String = "",
    initialOneSided: Boolean = false,
    initialRestSeconds: Int? = null
) {
    var name by rememberSaveable { mutableStateOf(initial?.name ?: initialName) }
    var category by rememberSaveable { mutableStateOf(initial?.let { ExerciseCategory.from(it.category) } ?: initialCategory) }
    var equipment by rememberSaveable { mutableStateOf(initial?.let { Equipment.from(it.equipment) } ?: Equipment.BARBELL) }
    var workingWeight by rememberSaveable { mutableStateOf(initial?.workingWeight?.let(::formatWeight).orEmpty()) }
    var rest by rememberSaveable { mutableStateOf((initial?.restSeconds ?: initialRestSeconds)?.let(RestTime::format).orEmpty()) }
    val restValid = rest.isBlank() || RestTime.parse(rest) != null
    var oneSided by rememberSaveable { mutableStateOf(initial?.isUnilateral ?: initialOneSided) }
    var role by rememberSaveable { mutableStateOf(ExerciseRole.from(initial?.role)) }
    var bodyweight by rememberSaveable { mutableStateOf(initial?.isBodyweight ?: false) }
    var muscles by rememberSaveable(stateSaver = MuscleTargetsSaver) { mutableStateOf(initialMuscles) }
    var showHelpers by rememberSaveable { mutableStateOf(initialMuscles.any { it.involvement == Involvement.SECONDARY }) }
    val hasMuscle = MuscleTargets.hasMainMuscle(muscles, category)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) Res.string.exercise_create_title else Res.string.exercise_edit_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (initial != null && usage > 0) Text(stringResource(Res.string.exercise_edit_usage, usage), fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(Res.string.exercise_name_label)) },
                    singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                CompactNumberField(workingWeight, { workingWeight = it },
                    stringResource(Res.string.exercise_working_weight_label), Modifier.fillMaxWidth(),
                    placeholder = stringResource(Res.string.exercise_working_weight_label), decimal = true)
                OutlinedTextField(rest, { rest = it.take(5) }, label = { Text(stringResource(Res.string.exercise_rest_label)) },
                    placeholder = { Text("1:30") }, singleLine = true, isError = !restValid,
                    supportingText = { Text(stringResource(if (restValid) Res.string.exercise_rest_hint else Res.string.workout_error_rest)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                Text(stringResource(Res.string.exercise_category_label), fontSize = 13.sp)
                ChipFlow(ExerciseCategory.entries, { it == category }, { stringResource(it.labelRes()) }, {
                    category = it
                    muscles = MuscleTargets.forGroup(muscles, it)
                })
                MuscleChoice(category, muscles, hasMuscle, showHelpers, onShowHelpers = { showHelpers = true }) { muscle, involvement ->
                    muscles = MuscleTargets.toggle(muscles, muscle, involvement)
                }
                Text(stringResource(Res.string.exercise_equipment_label), fontSize = 13.sp)
                ChipFlow(Equipment.entries, { it == equipment }, { stringResource(it.labelRes()) }, {
                    equipment = it
                    if (it == Equipment.BODYWEIGHT) bodyweight = true
                })
                Text(stringResource(Res.string.exercise_role_label), fontSize = 13.sp)
                ChipFlow(ExerciseRole.entries, { it == role }, { stringResource(it.labelRes()) }, { role = it })
                CheckboxRow(stringResource(Res.string.exercise_one_sided), oneSided) { oneSided = it }
                CheckboxRow(stringResource(Res.string.exercise_bodyweight), bodyweight) { bodyweight = it }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(ExerciseDraft(name, category, equipment, parseWeight(workingWeight), oneSided, role,
                bodyweight, muscles, RestTime.parse(rest))) },
                enabled = !busy && name.isNotBlank() && hasMuscle && restValid) {
                Text(stringResource(if (initial == null) Res.string.exercise_create_action else Res.string.action_save))
            }
        },
        dismissButton = {
            Row {
                if (onRestore != null) TextButton(onClick = onRestore, enabled = !busy) { Text(stringResource(Res.string.exercise_restore)) }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
            }
        }
    )
}

/** Keeps the chosen muscles across rotation as muscle and involvement names. */
private val MuscleTargetsSaver = listSaver<List<MuscleTarget>, String>(
    save = { list -> list.flatMap { listOf(it.muscle.name, it.involvement.name) } },
    restore = { names -> names.chunked(2).map { (muscle, involvement) -> MuscleTarget(Muscle.valueOf(muscle), Involvement.valueOf(involvement)) } }
)

/**
 * The muscle of the chosen group the exercise is for (required, several allowed), and optional helping
 * muscles of any group behind a button.
 */
@Composable
private fun MuscleChoice(
    category: ExerciseCategory,
    muscles: List<MuscleTarget>,
    hasMuscle: Boolean,
    showHelpers: Boolean,
    onShowHelpers: () -> Unit,
    onToggle: (Muscle, Involvement) -> Unit
) {
    val own = category.muscles()
    if (own.isEmpty()) return
    fun has(muscle: Muscle, involvement: Involvement) = MuscleTarget(muscle, involvement) in muscles
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.exercise_muscle_label), fontSize = 13.sp)
        ChipFlow(own, { has(it, Involvement.PRIMARY) }, { stringResource(it.labelRes()) }, { onToggle(it, Involvement.PRIMARY) })
        if (!hasMuscle) Text(stringResource(Res.string.exercise_muscle_hint), fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (showHelpers) {
            Text(stringResource(Res.string.exercise_helpers_label), fontSize = 13.sp)
            ChipFlow(Muscle.entries.filterNot { has(it, Involvement.PRIMARY) }, { has(it, Involvement.SECONDARY) },
                { stringResource(it.labelRes()) }, { onToggle(it, Involvement.SECONDARY) })
        } else TextButton(onClick = onShowHelpers, contentPadding = PaddingValues(0.dp)) {
            Text(stringResource(Res.string.exercise_helpers_add))
        }
    }
}

@Composable
private fun CheckboxRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(text, fontSize = 14.sp)
    }
}
