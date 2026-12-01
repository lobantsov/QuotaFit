package com.quotafit.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.*
import com.quotafit.app.R
import com.quotafit.app.utils.InputValues
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

internal fun birthDateDigits(value: String): String = value.filter { it in '0'..'9' }.take(8)

internal fun formatBirthDateDigits(value: String): String = buildString {
    birthDateDigits(value).forEachIndexed { index, digit ->
        if (index == 2 || index == 4) append('.')
        append(digit)
    }
}

internal object BirthDateMask : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val formatted = formatBirthDateDigits(text.text)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                (offset + (if (offset > 2) 1 else 0) + (if (offset > 4) 1 else 0)).coerceAtMost(formatted.length)

            override fun transformedToOriginal(offset: Int): Int =
                formatted.take(offset).count { it != '.' }.coerceAtMost(text.length)
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthDateField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val digits = birthDateDigits(value)
    val today = LocalDate.now()
    val invalid = digits.length == 8 && InputValues.birthDate(formatBirthDateDigits(digits), today) == null

    OutlinedTextField(
        value = digits,
        onValueChange = { onValueChange(formatBirthDateDigits(it)) },
        label = { Text(stringResource(R.string.birth_date_label)) },
        placeholder = { Text(stringResource(R.string.birth_date_mask)) },
        visualTransformation = BirthDateMask,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        singleLine = true,
        isError = invalid,
        supportingText = { if (invalid) Text(stringResource(R.string.birth_date_invalid)) },
        trailingIcon = {
            IconButton(onClick = { keyboard?.hide(); showCalendar = true }) {
                Icon(Icons.Default.DateRange, contentDescription = stringResource(R.string.birth_date_calendar))
            }
        },
        modifier = modifier.fillMaxWidth()
    )

    if (showCalendar) {
        // Material DatePicker represents calendar dates at midnight UTC, independently of the device zone.
        val selected = InputValues.birthDate(value, today)
        val earliest = today.minusYears(130)
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = selected?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            initialDisplayedMonthMillis = (selected ?: today.minusYears(21)).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            yearRange = earliest.year..today.year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val date = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return date >= earliest && date < today
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showCalendar = false },
            confirmButton = {
                TextButton(enabled = picker.selectedDateMillis != null, onClick = {
                    picker.selectedDateMillis?.let {
                        val date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        onValueChange(date.format(InputValues.dateFormat))
                    }
                    showCalendar = false
                }) { Text(stringResource(R.string.done)) }
            },
            dismissButton = {
                TextButton(onClick = { showCalendar = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) {
            DatePicker(state = picker, showModeToggle = false,
                title = { Text(stringResource(R.string.birth_date_calendar)) })
        }
    }
}
