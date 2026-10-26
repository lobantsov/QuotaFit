package com.quotafit.app.ui.screens.weight

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.R
import com.quotafit.app.domain.model.BodyMeasure
import com.quotafit.app.ui.viewmodels.weight.WeightViewModel
import com.quotafit.app.utils.InputValues
import java.time.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeightEntrySheet(vm: WeightViewModel, onDelete: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true,
        confirmValueChange = { !vm.saving || it != SheetValue.Hidden })
    ModalBottomSheet(onDismissRequest = vm::cancel, sheetState = sheet,
        modifier = Modifier.fillMaxHeight(0.92f).testTag("weight_entry_sheet"),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        containerColor = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        Column(Modifier.fillMaxWidth().weight(1f).imePadding().navigationBarsPadding()
            .padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
          Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(if (vm.editingId == 0L) R.string.weight_new_title else R.string.weight_edit_title),
                        fontWeight = FontWeight.Bold, fontSize = 21.sp)
                    Text(stringResource(R.string.weight_form_hint), fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledIconButton(onClick = vm::cancel, enabled = !vm.saving,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.background)) {
                    Icon(Icons.Default.Close, stringResource(R.string.action_cancel), modifier = Modifier.size(19.dp))
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            EntryDateTime(vm.date, { vm.date = it }, vm.time, { vm.time = it }, enabled = !vm.saving)
            Surface(shape = RoundedCornerShape(16.dp), color = WeightPurple.copy(alpha = 0.04f),
                border = BorderStroke(1.dp, WeightPurple.copy(alpha = 0.25f))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.weight_required_label), fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text(stringResource(R.string.weight_required), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedTextField(value = vm.weight, onValueChange = { vm.weight = decimalInput(it) }, enabled = !vm.saving,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
                        textStyle = LocalTextStyle.current.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold),
                        suffix = { Text(stringResource(R.string.weight_kg)) }, shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = WeightPurple.copy(alpha = 0.25f),
                            focusedBorderColor = WeightPurple, unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth())
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.measure_optional).uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.measure_units), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BodyMeasure.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { type ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.background, modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(stringResource(type.labelRes()), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    OutlinedTextField(value = vm.measurements[type].orEmpty(),
                                        onValueChange = { vm.measurements[type] = decimalInput(it) },
                                        enabled = !vm.saving, singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        suffix = { Text(stringResource(R.string.measure_cm), fontSize = 11.sp) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                            focusedContainerColor = MaterialTheme.colorScheme.surface),
                                        modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }
            vm.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            Spacer(Modifier.height(4.dp))
          }
            Spacer(Modifier.height(12.dp))
            Button(onClick = vm::save, enabled = !vm.saving, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(54.dp).testTag("weight_entry_save")) {
                if (vm.saving) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
            if (vm.editingId != 0L) TextButton(onClick = onDelete, enabled = !vm.saving, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.weight_delete_entry), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun decimalInput(value: String): String = value.replace(',', '.').filter { it in '0'..'9' || it == '.' }.take(8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryDateTime(date: String, onDate: (String) -> Unit, time: String, onTime: (String) -> Unit, enabled: Boolean) {
    var calendar by remember { mutableStateOf(false) }
    var clock by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1.3f)) {
            Text(stringResource(R.string.weight_date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(5.dp))
            Surface(onClick = { calendar = true }, enabled = enabled, shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(date, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.DateRange, stringResource(R.string.weight_date), modifier = Modifier.size(16.dp))
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.weight_time), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(5.dp))
            Surface(onClick = { clock = true }, enabled = enabled, shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(time, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.Schedule, stringResource(R.string.weight_time), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
    if (calendar) {
        val initial = InputValues.date(date) ?: LocalDate.now()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            yearRange = 1970..LocalDate.now().year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate() <= LocalDate.now()
            })
        DatePickerDialog(onDismissRequest = { calendar = false },
            confirmButton = { TextButton(enabled = state.selectedDateMillis != null, onClick = {
                state.selectedDateMillis?.let { onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().format(InputValues.dateFormat)) }
                calendar = false
            }) { Text(stringResource(R.string.done)) } },
            dismissButton = { TextButton(onClick = { calendar = false }) { Text(stringResource(R.string.action_cancel)) } }) {
            DatePicker(state = state)
        }
    }
    if (clock) {
        val selected = runCatching { LocalTime.parse(time, InputValues.timeFormat) }.getOrDefault(LocalTime.now())
        val state = rememberTimePickerState(initialHour = selected.hour, initialMinute = selected.minute, is24Hour = true)
        AlertDialog(onDismissRequest = { clock = false },
            text = { TimePicker(state) },
            confirmButton = { TextButton(onClick = {
                onTime(String.format(Locale.ROOT, "%02d:%02d", state.hour, state.minute)); clock = false
            }) { Text(stringResource(R.string.done)) } },
            dismissButton = { TextButton(onClick = { clock = false }) { Text(stringResource(R.string.action_cancel)) } })
    }
}
