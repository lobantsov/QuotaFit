package com.quotafit.app.ui.screens.workout

import org.jetbrains.compose.resources.StringResource

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    val bodyweight: Boolean
)

/**
 * Form for a catalog exercise: a new one, or [initial] to change. [usage] is how many workouts use it;
 * [onRestore] is shown for a hidden exercise.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateExerciseDialog(
    busy: Boolean,
    error: StringResource?,
    initialCategory: ExerciseCategory,
    onDismiss: () -> Unit,
    onCreate: (ExerciseDraft) -> Unit,
    initial: ExerciseEntity? = null,
    usage: Int = 0,
    onRestore: (() -> Unit)? = null
) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initial?.let { ExerciseCategory.from(it.category) } ?: initialCategory) }
    var equipment by rememberSaveable { mutableStateOf(initial?.let { Equipment.from(it.equipment) } ?: Equipment.BARBELL) }
    var workingWeight by rememberSaveable { mutableStateOf(initial?.workingWeight?.let(::formatWeight).orEmpty()) }
    var oneSided by rememberSaveable { mutableStateOf(initial?.isUnilateral ?: false) }
    var role by rememberSaveable { mutableStateOf(ExerciseRole.from(initial?.role)) }
    var bodyweight by rememberSaveable { mutableStateOf(initial?.isBodyweight ?: false) }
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
                Text(stringResource(Res.string.exercise_category_label), fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExerciseCategory.entries.forEach {
                        FilterChip(selected = category == it, onClick = { category = it }, label = { Text(stringResource(it.labelRes())) })
                    }
                }
                Text(stringResource(Res.string.exercise_equipment_label), fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Equipment.entries.forEach {
                        FilterChip(selected = equipment == it, label = { Text(stringResource(it.labelRes())) }, onClick = {
                            equipment = it
                            if (it == Equipment.BODYWEIGHT) bodyweight = true
                        })
                    }
                }
                Text(stringResource(Res.string.exercise_role_label), fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExerciseRole.entries.forEach {
                        FilterChip(selected = role == it, onClick = { role = it }, label = { Text(stringResource(it.labelRes())) })
                    }
                }
                CheckboxRow(stringResource(Res.string.exercise_one_sided), oneSided) { oneSided = it }
                CheckboxRow(stringResource(Res.string.exercise_bodyweight), bodyweight) { bodyweight = it }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(ExerciseDraft(name, category, equipment, parseWeight(workingWeight), oneSided, role,
                bodyweight)) },
                enabled = !busy && name.isNotBlank()) {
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

@Composable
private fun CheckboxRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(text, fontSize = 14.sp)
    }
}
