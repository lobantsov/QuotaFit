package com.quotafit.app.ui.components

import com.quotafit.app.ui.viewmodels.workout.formatWeight
import com.quotafit.shared.resources.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Building blocks of the workout screens. They reuse the nutrition design tokens
 * (NutritionColors, card shape and border) so both sections look like one app.
 */

private val ListShape = RoundedCornerShape(20.dp)
private val ControlShape = RoundedCornerShape(12.dp)

/** A card that holds list rows separated by dividers, styled like [NutritionCard]. */
@Composable
fun ListCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = modifier.fillMaxWidth(), shape = ListShape, border = BorderStroke(1.dp, NutritionColors.Border),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)) {
        Column(content = content)
    }
}

@Composable
fun ListDivider() = HorizontalDivider(color = NutritionColors.Border)

/** Title with an optional quiet caption on the right, placed above a list. */
@Composable
fun SectionHeader(title: String, caption: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (caption != null) Text(caption, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Small quiet hint under a heading or above a list. */
@Composable
fun Caption(text: String) = Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Quiet text shown in place of an empty list. */
@Composable
fun EmptyNote(text: String) =
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp))

/** Two-line text block used in list rows. */
@Composable
fun RowTitle(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A tappable list row that leads to another screen. */
@Composable
fun NavigationRow(title: String, subtitle: String?, onClick: () -> Unit, trailing: @Composable RowScope.() -> Unit = {}) =
    NavigationRow(title, subtitle, Modifier.clickable(onClick = onClick), trailing = trailing)

/** Same row with custom click handling, e.g. selection mode; [leading] goes before the title. */
@Composable
fun NavigationRow(title: String, subtitle: String?, clickModifier: Modifier, showArrow: Boolean = true,
    leading: @Composable RowScope.() -> Unit = {}, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).then(clickModifier).padding(start = 16.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        leading()
        RowTitle(title, subtitle, Modifier.weight(1f).padding(vertical = 12.dp))
        trailing()
        if (showArrow) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Secondary action: neutral outlined button. [strong] gives it a dark outline for final actions. */
@Composable
fun QuotaOutlinedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    icon: ImageVector? = null, strong: Boolean = false) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = ControlShape,
        border = BorderStroke(1.dp, if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface)) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, fontSize = 15.sp, fontWeight = if (strong) FontWeight.Bold else FontWeight.Medium)
    }
}

/** Fixed area at the bottom of a screen for its main action. */
@Composable
fun BottomActionBar(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            HorizontalDivider(color = NutritionColors.Border)
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

/** Compact −/+ control for a small whole number such as planned sets. */
@Composable
fun CountStepper(value: Int, onMinus: () -> Unit, onPlus: () -> Unit, minusLabel: String, plusLabel: String,
    canMinus: Boolean = true, canPlus: Boolean = true) {
    Surface(shape = ControlShape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinus, enabled = canMinus, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Default.Remove, minusLabel, Modifier.size(18.dp))
            }
            Text("$value", Modifier.widthIn(min = 22.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
            IconButton(onClick = onPlus, enabled = canPlus, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Default.Add, plusLabel, Modifier.size(18.dp))
            }
        }
    }
}

/** Number field without a floating label, for table cells. Accepts digits and one decimal separator. */
@Composable
fun CompactNumberField(value: String, onValueChange: (String) -> Unit, contentDescription: String,
    modifier: Modifier = Modifier, placeholder: String? = null, decimal: Boolean = false, highlighted: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val allowed = if (decimal) Regex("^\\d{0,4}([.,]\\d{0,2})?$") else Regex("^\\d{0,3}$")
            if (input.matches(allowed)) onValueChange(input)
        },
        modifier = modifier.heightIn(min = 48.dp).semantics { this.contentDescription = contentDescription },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        shape = ControlShape,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface
        )
    )
}

/** Column layout shared by every row of the sets table. */
@Composable
fun SetTableRow(modifier: Modifier = Modifier, number: @Composable () -> Unit, weight: @Composable () -> Unit,
    reps: @Composable () -> Unit, action: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(52.dp)) { number() }
        Box(Modifier.weight(1f)) { weight() }
        Box(Modifier.weight(1f)) { reps() }
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { action() }
    }
}

@Composable
fun SetTableHeader() {
    val style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    SetTableRow(Modifier.padding(vertical = 8.dp),
        number = { Text(stringResource(Res.string.workout_col_set), style = style) },
        weight = { Text(stringResource(Res.string.workout_col_weight), style = style) },
        reps = { Text(stringResource(Res.string.workout_col_reps), style = style) },
        action = {})
}


/** Weight and reps texts of a logged set; a one-sided set shows "L 20" over "R 22.5". */
@Composable
fun loggedSetTexts(weight: Double, reps: Int, weightRight: Double?, repsRight: Int?): Pair<String, String> {
    if (weightRight == null || repsRight == null) return formatWeight(weight) to "$reps"
    val left = stringResource(Res.string.side_left_short)
    val right = stringResource(Res.string.side_right_short)
    return "$left ${formatWeight(weight)}\n$right ${formatWeight(weightRight)}" to "$left $reps\n$right $repsRight"
}

/**
 * A logged set: plain values and a check mark; with [onEdit] the row opens editing and shows a pencil.
 * The texts may hold both sides of a one-sided set on two lines (see [loggedSetTexts]).
 */
@Composable
fun LoggedSetRow(number: Int, weight: String, reps: String, onEdit: (() -> Unit)? = null) {
    SetTableRow(Modifier.heightIn(min = 48.dp).then(if (onEdit != null) Modifier.clickable(onClick = onEdit) else Modifier),
        number = { Text("$number", color = MaterialTheme.colorScheme.onSurfaceVariant) },
        weight = { Text(weight, fontSize = 16.sp) },
        reps = { Text(reps, fontSize = 16.sp) },
        action = {
            if (onEdit != null) IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, stringResource(Res.string.workout_set_edit, number),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            else Icon(Icons.Default.Check, stringResource(Res.string.workout_set_logged), tint = MaterialTheme.colorScheme.primary)
        })
}

/** A planned set that is not done yet, shown greyed out, with the weight and reps to aim for when known. */
@Composable
fun PlannedSetRow(number: Int, weight: String = "—", reps: String = "—", warmup: Boolean = false) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    SetTableRow(Modifier.heightIn(min = 48.dp),
        number = { Text("$number", color = muted) },
        weight = { Text(weight, color = muted) },
        reps = { Text(reps, color = muted) },
        action = {
            Text(stringResource(if (warmup) Res.string.workout_set_warmup else Res.string.workout_set_planned),
                color = muted, fontSize = 12.sp)
        })
}

/** The set being entered now: two fields and a button that logs it. */
@Composable
fun CurrentSetRow(number: Int, weight: String, onWeight: (String) -> Unit, reps: String, onReps: (String) -> Unit,
    repsPlaceholder: String?, canLog: Boolean, onLog: () -> Unit) {
    SetInputRow(Modifier.padding(vertical = 8.dp), { Text("$number", color = MaterialTheme.colorScheme.onSurfaceVariant) },
        null, weight, onWeight, reps, onReps, repsPlaceholder) { LogSetButton(number, canLog, onLog) }
}

/** Weight and reps fields of a set being entered; [side] (if any) prefixes the fields' descriptions. */
@Composable
private fun SetInputRow(modifier: Modifier, number: @Composable () -> Unit, side: String?,
    weight: String, onWeight: (String) -> Unit, reps: String, onReps: (String) -> Unit, repsPlaceholder: String?,
    action: @Composable () -> Unit) {
    val prefix = side?.let { "$it: " }.orEmpty()
    SetTableRow(modifier, number = number,
        weight = { CompactNumberField(weight, onWeight, prefix + stringResource(Res.string.workout_col_weight), decimal = true) },
        reps = { CompactNumberField(reps, onReps, prefix + stringResource(Res.string.workout_col_reps),
            placeholder = repsPlaceholder, highlighted = true) },
        action = action)
}

@Composable
private fun LogSetButton(number: Int, canLog: Boolean, onLog: () -> Unit) {
    FilledIconButton(onClick = onLog, enabled = canLog, modifier = Modifier.size(44.dp), shape = ControlShape,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary)) {
        Icon(Icons.Default.Check, stringResource(Res.string.workout_log_set, number))
    }
}

/**
 * A one-sided set being entered: a row for each side with its own weight and reps; the check on the
 * right side logs both. Side names come from the exercise (left/right leg, arm or side).
 */
@Composable
fun OneSidedCurrentSetRows(number: Int, leftLabel: String, rightLabel: String,
    weight: String, onWeight: (String) -> Unit, reps: String, onReps: (String) -> Unit,
    weightRight: String, onWeightRight: (String) -> Unit, repsRight: String, onRepsRight: (String) -> Unit,
    repsPlaceholder: String?, canLog: Boolean, onLog: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(leftLabel, fontSize = 12.sp, color = muted, modifier = Modifier.padding(start = 60.dp))
        SetInputRow(Modifier.padding(vertical = 2.dp), { Text("$number", color = muted) },
            leftLabel, weight, onWeight, reps, onReps, repsPlaceholder) {}
        Text(rightLabel, fontSize = 12.sp, color = muted, modifier = Modifier.padding(start = 60.dp, top = 4.dp))
        SetInputRow(Modifier.padding(vertical = 2.dp), {},
            rightLabel, weightRight, onWeightRight, repsRight, onRepsRight, repsPlaceholder) { LogSetButton(number, canLog, onLog) }
    }
}

/** Small label and value pair used for summary figures. */
@Composable
fun StatBlock(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}
