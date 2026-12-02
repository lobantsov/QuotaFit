package com.quotafit.app.ui.screens.dashboard

import com.quotafit.shared.resources.*

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.screens.weight.WeightDashboardCard
import com.quotafit.app.ui.viewmodels.dashboard.DashboardViewModel
import com.quotafit.app.ui.format.DateFormatting
import com.quotafit.app.utils.DateUtils
import com.quotafit.app.ui.navigation.LocalMainBarPadding

@Composable
fun DashboardScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToAddFood: (Long) -> Unit,
    onNavigateToWater: () -> Unit,
    onNavigateToWeight: () -> Unit,
    viewModel: DashboardViewModel = koinViewModel(),
    weightViewModel: com.quotafit.app.ui.viewmodels.weight.WeightViewModel = koinViewModel(),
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
    val timestamp = DateUtils.getStartOfDay(date)

    Scaffold(topBar = { NutritionTopBar(stringResource(Res.string.dashboard_title), onProfile = onNavigateToSettings) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + LocalMainBarPadding.current),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.design_nutrition_plan).uppercase(), fontSize = 11.sp, lineHeight = 15.sp,
                    letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (date == DateUtils.today()) stringResource(Res.string.design_today_date,
                        DateFormatting.dayMonth(date))
                        else DateFormatting.dayMonthYear(date),
                        style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))

                }
            }
            NutritionCard(onClick = { onNavigateToAddFood(timestamp) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.design_day_calories), style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
                Text(stringResource(Res.string.design_consumed), style = MaterialTheme.typography.bodySmall,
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
                        NutritionLegend(stringResource(Res.string.calories_suffix), kcalText(calories), "$target", NutritionColors.Emerald)
                        NutritionLegend(stringResource(Res.string.protein), macroText(protein), macroText(targetProtein), NutritionColors.Protein)
                        NutritionLegend(stringResource(Res.string.fats), macroText(fat), macroText(targetFat), NutritionColors.Fat)
                        NutritionLegend(stringResource(Res.string.carbs), macroText(carbs), macroText(targetCarbs), NutritionColors.Carbs)
                    }
                }
            }
            WeightDashboardCard(onNavigateToWeight, weightViewModel)
            workoutCard()
            NutritionCard(onClick = onNavigateToWater) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NutritionIcon(Icons.Default.WaterDrop, NutritionColors.Protein)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(stringResource(Res.string.water_tracking_title), fontWeight = FontWeight.Bold)
                        Text("$water / $waterTarget " + stringResource(Res.string.ml_suffix), fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    WaterQuickAddButton(
                        amount = quickWater,
                        onAdd = viewModel::quickAddWater,
                        onCycle = { step -> viewModel.cycleWaterAmount(step) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * Quick-add water button. Tap adds the shown volume, a vertical swipe moves through the
 * configured volumes one step per swipe (up = larger, down = smaller, wrapping around),
 * long press steps forward.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WaterQuickAddButton(amount: Int, onAdd: () -> Unit, onCycle: (Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val stepDistance = with(LocalDensity.current) { WaterSwipeStep.toPx() }
    val currentOnCycle by rememberUpdatedState(onCycle)
    val description = stringResource(Res.string.water_quick_add_description, amount)
    val larger = stringResource(Res.string.water_volume_larger)
    val smaller = stringResource(Res.string.water_volume_smaller)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NutritionColors.Protein.copy(alpha = 0.10f),
        modifier = Modifier
            .pointerInput(stepDistance) {
                // One swipe switches the volume once; the finger has to be lifted for the next switch.
                var travelled = 0f
                var switched = false
                detectVerticalDragGestures(
                    onDragStart = { travelled = 0f; switched = false }
                ) { change, dragAmount ->
                    change.consume()
                    if (switched) return@detectVerticalDragGestures
                    travelled += dragAmount
                    if (kotlin.math.abs(travelled) >= stepDistance) {
                        // Finger moving up gives a negative delta and picks a larger volume.
                        switched = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnCycle(if (travelled < 0) 1 else -1)
                    }
                }
            }
            .combinedClickable(onClick = onAdd, onLongClick = { onCycle(1) })
            .semantics {
                contentDescription = description
                customActions = listOf(
                    CustomAccessibilityAction(larger) { onCycle(1); true },
                    CustomAccessibilityAction(smaller) { onCycle(-1); true }
                )
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 14.dp, bottom = 14.dp)
        ) {
            AnimatedContent(
                targetState = amount,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (slideInVertically(tween(WaterSwipeAnimMs)) { it * direction / 2 } + fadeIn(tween(WaterSwipeAnimMs)))
                        .togetherWith(slideOutVertically(tween(WaterSwipeAnimMs)) { -it * direction / 2 } + fadeOut(tween(WaterSwipeAnimMs)))
                        .using(SizeTransform(clip = true))
                },
                label = "waterQuickAmount"
            ) { value ->
                Text("+$value", color = NutritionColors.Protein, fontWeight = FontWeight.Bold)
            }
            Icon(
                Icons.Default.UnfoldMore,
                contentDescription = null,
                tint = NutritionColors.Protein.copy(alpha = 0.45f),
                modifier = Modifier.padding(start = 2.dp).size(16.dp)
            )
        }
    }
}

private val WaterSwipeStep = 28.dp
private const val WaterSwipeAnimMs = 180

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
