package com.quotafit.app.ui.screens.target

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.target.EditTargetViewModel
import com.quotafit.app.utils.NutritionFormat

@Composable
fun EditTargetScreen(onNavigateBack: () -> Unit,
    viewModel: EditTargetViewModel = org.koin.compose.viewmodel.koinViewModel(),
    onNavigateToSettings: (() -> Unit)? = null) {
    val protein = (NutritionFormat.parse(viewModel.protein) ?: 0.0).coerceAtLeast(0.0) * 4
    val fats = (NutritionFormat.parse(viewModel.fats) ?: 0.0).coerceAtLeast(0.0) * 9
    val carbs = (NutritionFormat.parse(viewModel.carbs) ?: 0.0).coerceAtLeast(0.0) * 4
    val energy = protein + fats + carbs
    fun percent(value: Double) = NutritionFormat.percent(value, energy)
    val enabled = viewModel.ready && !viewModel.saving

    Scaffold(topBar = { NutritionTopBar(stringResource(Res.string.edit_target_title), onNavigateBack, onNavigateToSettings) },
        bottomBar = { Surface(color = MaterialTheme.colorScheme.background) {
            NutritionButton(stringResource(Res.string.design_save_goals), { viewModel.save(onNavigateBack) },
                Modifier.navigationBarsPadding().imePadding().padding(16.dp), enabled, Icons.Default.CheckCircleOutline)
        } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NutritionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NutritionIcon(Icons.Default.LocalFireDepartment, NutritionColors.DeepGreen, NutritionColors.Emerald.copy(alpha = 0.08f))
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        Text(stringResource(Res.string.design_calories), fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp)
                        Text(stringResource(Res.string.design_daily_target), fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("1–100 000", fontSize = 10.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TargetStepper(viewModel.calories, { viewModel.calories = it },
                    { viewModel.step("calories", -50) }, { viewModel.step("calories", 50) },
                    stringResource(Res.string.calories_suffix), stringResource(Res.string.design_calories), enabled, large = true,
                    accepts = ::isWholeInput)
            }
            NutritionCard {
                Row {
                    Text(stringResource(Res.string.macronutrients), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("0–10 000 " + stringResource(Res.string.nutrition_grams), fontSize = 10.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                MacroStepper(stringResource(Res.string.protein), viewModel.protein, { viewModel.updateMacro("protein", it) },
                    { viewModel.step("protein", -1) }, { viewModel.step("protein", 1) }, protein, percent(protein), NutritionColors.Protein, enabled)
                MacroStepper(stringResource(Res.string.fats), viewModel.fats, { viewModel.updateMacro("fats", it) },
                    { viewModel.step("fats", -1) }, { viewModel.step("fats", 1) }, fats, percent(fats), NutritionColors.Fat, enabled)
                MacroStepper(stringResource(Res.string.carbs), viewModel.carbs, { viewModel.updateMacro("carbs", it) },
                    { viewModel.step("carbs", -1) }, { viewModel.step("carbs", 1) }, carbs, percent(carbs), NutritionColors.Carbs, enabled)
            }
            NutritionCard {
                Row {
                    Text(stringResource(Res.string.design_energy_ratio), fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
                    Text(kcalText(energy) + " " + stringResource(Res.string.calories_suffix), fontSize = 11.sp, lineHeight = 15.sp)
                }
                Row(Modifier.fillMaxWidth().height(10.dp).background(NutritionColors.Soft, RoundedCornerShape(8.dp))) {
                    if (energy > 0.0) {
                        if (protein > 0.0) Box(Modifier.weight(protein.toFloat()).fillMaxHeight().background(NutritionColors.Protein))
                        if (fats > 0.0) Box(Modifier.weight(fats.toFloat()).fillMaxHeight().background(NutritionColors.Fat))
                        if (carbs > 0.0) Box(Modifier.weight(carbs.toFloat()).fillMaxHeight().background(NutritionColors.Carbs))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("● ${percent(protein)}%", fontSize = 11.sp, lineHeight = 15.sp, color = NutritionColors.Protein)
                    Text("● ${percent(fats)}%", fontSize = 11.sp, lineHeight = 15.sp, color = NutritionColors.Fat)
                    Text("● ${percent(carbs)}%", fontSize = 11.sp, lineHeight = 15.sp, color = NutritionColors.Carbs)
                }
            }
            viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            Text(stringResource(Res.string.targets_hint), fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { viewModel.reset(onNavigateBack) }, enabled = enabled) {
                Text(stringResource(Res.string.targets_reset))
            }
        }
    }
}

@Composable
private fun MacroStepper(label: String, value: String, onChange: (String) -> Unit, minus: () -> Unit, plus: () -> Unit,
    calories: Double, percent: Int, color: Color, enabled: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text("● $label", fontSize = 13.sp, lineHeight = 17.sp, color = color, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(kcalText(calories) + " " + stringResource(Res.string.calories_suffix) + " ($percent%)", fontSize = 11.sp, lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TargetStepper(value, onChange, minus, plus, stringResource(Res.string.nutrition_grams), label, enabled)
    }
}

@Composable
private fun TargetStepper(value: String, onChange: (String) -> Unit, minus: () -> Unit, plus: () -> Unit,
    unit: String, label: String, enabled: Boolean, large: Boolean = false, accepts: (String) -> Boolean = ::isMacroInput) {
    Row(Modifier.fillMaxWidth().background(NutritionColors.Soft, RoundedCornerShape(13.dp)).padding(7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        FilledIconButton(onClick = minus, enabled = enabled, shape = RoundedCornerShape(10.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Icon(Icons.Default.Remove, stringResource(Res.string.design_decrease, label), tint = MaterialTheme.colorScheme.onSurface)
        }
        BasicTextField(value = value, onValueChange = { if (accepts(it)) onChange(it) },
            enabled = enabled, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = if (large) KeyboardType.Number else KeyboardType.Decimal),
            textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = if (large) 30.sp else 24.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp).heightIn(min = 40.dp).semantics { contentDescription = label },
            decorationBox = { inner -> Box(contentAlignment = Alignment.Center) { inner() } })
        Text(unit, fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 6.dp))
        FilledIconButton(onClick = plus, enabled = enabled, shape = RoundedCornerShape(10.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Icon(Icons.Default.Add, stringResource(Res.string.design_increase, label), tint = MaterialTheme.colorScheme.onSurface)
        }
    }
}

private fun isWholeInput(text: String) = text.length <= 6 && text.all(Char::isDigit)

private val macroInput = Regex("""\d{0,5}([.,]\d?)?""")

/** Grams with at most one decimal, written with a comma or a dot. */
private fun isMacroInput(text: String) = macroInput.matches(text)
