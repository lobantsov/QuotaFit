package com.quotafit.app.ui.screens.dashboard

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.screens.weight.WeightDashboardCard
import com.quotafit.app.ui.viewmodels.dashboard.DashboardViewModel
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToAddFood: (Long) -> Unit,
    onNavigateToWater: () -> Unit,
    onNavigateToWeight: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
    weightViewModel: com.quotafit.app.ui.viewmodels.weight.WeightViewModel = hiltViewModel(),
    workoutCard: @Composable () -> Unit = {}
) {
    val date by viewModel.selectedDate.collectAsState()
    val calories by viewModel.consumedCalories.collectAsState()
    val target by viewModel.targetCalories.collectAsState()
    val protein by viewModel.consumedProtein.collectAsState()
    val fat by viewModel.consumedFats.collectAsState()
    val carbs by viewModel.consumedCarbs.collectAsState()
    val targetProtein by viewModel.targetProtein.collectAsState()
    val targetFat by viewModel.targetFats.collectAsState()
    val targetCarbs by viewModel.targetCarbs.collectAsState()
    val water by viewModel.consumedWater.collectAsState()
    val waterTarget by viewModel.targetWater.collectAsState()
    val quickWater by viewModel.currentQuickWaterAmount.collectAsState()
    val timestamp = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    Scaffold(topBar = { NutritionTopBar(stringResource(R.string.dashboard_title), onProfile = onNavigateToSettings) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.design_nutrition_plan).uppercase(), fontSize = 11.sp, lineHeight = 15.sp,
                    letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (date == LocalDate.now()) stringResource(R.string.design_today_date,
                        date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault())))
                        else date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())),
                        style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))

                }
            }
            NutritionCard(onClick = { onNavigateToAddFood(timestamp) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.design_day_calories), style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
                Text(stringResource(R.string.design_consumed), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(144.dp), contentAlignment = Alignment.Center) {
                        NutritionRing(if (target > 0) (calories / target).toFloat() else 0f,
                            NutritionColors.Emerald, size = 144.dp, stroke = 9.dp) {}
                        NutritionRing(if (targetProtein > 0) (protein / targetProtein).toFloat() else 0f,
                            NutritionColors.Protein, size = 118.dp, stroke = 9.dp) {}
                        NutritionRing(if (targetFat > 0) (fat / targetFat).toFloat() else 0f,
                            NutritionColors.Fat, size = 92.dp, stroke = 9.dp) {}
                        NutritionRing(if (targetCarbs > 0) (carbs / targetCarbs).toFloat() else 0f,
                            NutritionColors.Carbs, size = 66.dp, stroke = 9.dp) {}
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NutritionLegend(stringResource(R.string.calories_suffix), kcalText(calories), "$target", NutritionColors.Emerald)
                        NutritionLegend(stringResource(R.string.protein), macroText(protein), macroText(targetProtein), NutritionColors.Protein)
                        NutritionLegend(stringResource(R.string.fats), macroText(fat), macroText(targetFat), NutritionColors.Fat)
                        NutritionLegend(stringResource(R.string.carbs), macroText(carbs), macroText(targetCarbs), NutritionColors.Carbs)
                    }
                }
            }
            WeightDashboardCard(onNavigateToWeight, weightViewModel)
            workoutCard()
            NutritionCard(onClick = onNavigateToWater) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NutritionIcon(Icons.Default.WaterDrop, NutritionColors.Protein)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(stringResource(R.string.water_tracking_title), fontWeight = FontWeight.Bold)
                        Text("$water / $waterTarget " + stringResource(R.string.ml_suffix), fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = NutritionColors.Protein.copy(alpha = 0.10f),
                        modifier = Modifier.combinedClickable(onClick = viewModel::quickAddWater, onLongClick = viewModel::cycleWaterAmount)) {
                        Text("+$quickWater", color = NutritionColors.Protein, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun NutritionLegend(label: String, value: String, target: String, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Surface(Modifier.size(6.dp), shape = CircleShape, color = color) {}
            Text(label, fontSize = 11.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
            Text("/ $target", fontSize = 11.sp, lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
