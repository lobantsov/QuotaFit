package com.quotafit.app.ui.screens.workout

import org.jetbrains.compose.resources.StringResource

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.ui.components.CompactNumberField
import com.quotafit.app.ui.viewmodels.workout.labelRes
import com.quotafit.app.ui.viewmodels.workout.parseWeight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateExerciseDialog(
    busy: Boolean,
    error: StringResource?,
    initialCategory: ExerciseCategory,
    onDismiss: () -> Unit,
    onCreate: (String, ExerciseCategory, Equipment, Double?) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(initialCategory) }
    var equipment by rememberSaveable { mutableStateOf(Equipment.BARBELL) }
    var workingWeight by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.exercise_create_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                        FilterChip(selected = equipment == it, onClick = { equipment = it }, label = { Text(stringResource(it.labelRes())) })
                    }
                }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name, category, equipment, parseWeight(workingWeight)) },
                enabled = !busy && name.isNotBlank()) {
                Text(stringResource(Res.string.exercise_create_action))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } }
    )
}
