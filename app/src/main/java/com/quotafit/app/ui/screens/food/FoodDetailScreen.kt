package com.quotafit.app.ui.screens.food

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.food.FoodDetailViewModel
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEditTarget: () -> Unit,
    onNavigateToAddFood: (Long) -> Unit,
    onAddFoodToMeal: (Long, String, List<Long>) -> Unit,
    onEditMeal: (Long, String, List<Long>) -> Unit,
    onEditQuickMacro: (Long) -> Unit,
    viewModel: FoodDetailViewModel = hiltViewModel(),
    onNavigateToSettings: (() -> Unit)? = null,
    initialDateMillis: Long = -1L
) {
    var showMenu by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    val selectedDate by viewModel.selectedDate.collectAsState()
    val summary by viewModel.dailyNutritionSummary.collectAsState()
    val mealGroups by viewModel.mealGroupsUiList.collectAsState()
    LaunchedEffect(initialDateMillis) {
        if (initialDateMillis >= 0) viewModel.setSelectedDate(Instant.ofEpochMilli(initialDateMillis).atZone(ZoneId.systemDefault()).toLocalDate())
    }
    val timestamp = selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    var revealedGroup by remember(selectedDate) { mutableStateOf<String?>(null) }
    Scaffold(topBar = {
        NutritionTopBar(stringResource(R.string.food_detail_title),
            onBack = onNavigateBack, onProfile = onNavigateToSettings)
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(onClick = { showCalendar = true }, shape = RoundedCornerShape(24.dp),
                        color = NutritionColors.Protein.copy(alpha = 0.05f)) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CalendarToday, null, Modifier.size(18.dp), tint = NutritionColors.DeepGreen)
                            Text(selectedDate.format(DateTimeFormatter.ofPattern("d MMMM, EEE", Locale.getDefault())), fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ExpandMore, null, Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Box {
                        IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.action_more)) }
                        DropdownMenu(showMenu, { showMenu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.action_custom_target)) },
                                onClick = { showMenu = false; onNavigateToEditTarget() })
                        }
                    }
                }
            }
            item {
                NutritionWeek(selectedDate, mealGroups.isNotEmpty(), viewModel::setSelectedDate)
            }
            item {
                NutritionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.design_day_calories).uppercase(), fontSize = 11.sp, lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 0.6.sp)
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(kcalText(summary.consumedCalories), fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold)
                                Text(" / ${summary.targetCalories} " + stringResource(R.string.calories_suffix),
                                    fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(bottom = 5.dp))
                            }
                            Text(stringResource(R.string.design_calories_left, com.quotafit.app.utils.NutritionFormat.kcalValue(summary.targetCalories - summary.consumedCalories)),
                                color = NutritionColors.Emerald, fontSize = 13.sp, lineHeight = 17.sp)
                        }
                        val percent = nutritionPercent(summary.consumedCalories, summary.targetCalories.toDouble())
                        NutritionRing(percent / 100f, NutritionColors.Emerald, size = 66.dp) {
                            Text("$percent%", fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    HorizontalDivider(color = NutritionColors.Border)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        DiaryMacro(stringResource(R.string.protein), summary.consumedProtein, summary.targetProtein, NutritionColors.Protein)
                        DiaryMacro(stringResource(R.string.fats), summary.consumedFats, summary.targetFats, NutritionColors.Fat)
                        DiaryMacro(stringResource(R.string.carbs), summary.consumedCarbs, summary.targetCarbs, NutritionColors.Carbs)
                    }
                }
            }
            item { NutritionButton(stringResource(R.string.design_add_meal_record), { onNavigateToAddFood(timestamp) }, icon = Icons.Default.AddCircleOutline) }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.design_day_meals), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.design_meal_count, mealGroups.size), fontSize = 12.sp, lineHeight = 16.sp, color = NutritionColors.DeepGreen)
                }
            }
            if (mealGroups.isEmpty()) item { Text(stringResource(R.string.empty_meal_log),
                modifier = Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            viewModel.deleteError?.let { error -> item { Text(stringResource(error), color = MaterialTheme.colorScheme.error) } }
            items(mealGroups, key = { it.groupId }) { group ->
                ConfirmSwipeDelete(
                    revealed = revealedGroup == group.groupId,
                    onRevealedChange = { revealedGroup = if (it) group.groupId else null },
                    onDelete = { viewModel.deleteMealGroups(group.logIds) }
                ) {
                    MealGroupItem(group, false, false, onLongClick = {},
                        onClick = {
                            if (revealedGroup != null) revealedGroup = null
                            else if (group.isQuickLogGroup) onEditQuickMacro(group.logIds.first())
                            else onEditMeal(timestamp, group.timeString, group.logIds)
                        },
                        onAddClick = { onAddFoodToMeal(timestamp, group.timeString, emptyList()) })
                }
            }
        }
    }
    if (showCalendar) {
        val state = rememberDatePickerState(initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate() <= LocalDate.now()
            })
        DatePickerDialog(onDismissRequest = { showCalendar = false }, confirmButton = {
            TextButton(enabled = state.selectedDateMillis != null, onClick = {
                state.selectedDateMillis?.let { viewModel.setSelectedDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                showCalendar = false
            }) { Text(stringResource(R.string.done)) }
        }, dismissButton = { TextButton(onClick = { showCalendar = false }) { Text(stringResource(R.string.action_cancel)) } }) {
            DatePicker(state)
        }
    }
}

@Composable
private fun DiaryMacro(label: String, value: Double, target: Double, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        val percent = nutritionPercent(value, target)
        NutritionRing(percent / 100f, color, size = 48.dp, stroke = 4.dp) {
            Text("$percent%", color = color, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
        Text("${macroText(value)} / ${macroText(target)} " + stringResource(R.string.nutrition_grams), fontSize = 11.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun NutritionWeek(selected: LocalDate, hasEntries: Boolean, onDate: (LocalDate) -> Unit) {
    val firstMonday = LocalDate.of(1970, 1, 5)
    val lastMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
    val lastPage = java.time.temporal.ChronoUnit.WEEKS.between(firstMonday, lastMonday).toInt()
    val selectedPage = java.time.temporal.ChronoUnit.WEEKS.between(firstMonday,
        selected.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))).toInt().coerceIn(0, lastPage)
    val pager = rememberPagerState(initialPage = selectedPage, pageCount = { lastPage + 1 })
    LaunchedEffect(selected) { if (pager.currentPage != selectedPage) pager.scrollToPage(selectedPage) }
    HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().testTag("nutrition_week"), key = { it }) { page ->
      val monday = firstMonday.plusWeeks(page.toLong())
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(7) { offset ->
            val date = monday.plusDays(offset.toLong())
            val active = date == selected
            val future = date > LocalDate.now()
            Surface(onClick = { onDate(date) }, enabled = !future, shape = RoundedCornerShape(16.dp),
                color = if (active) NutritionColors.DeepGreen else MaterialTheme.colorScheme.surface,
                contentColor = if (active) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = if (future) 0.35f else 1f),
                shadowElevation = if (active) 2.dp else 0.dp, modifier = Modifier.weight(1f)) {
                Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(date.format(DateTimeFormatter.ofPattern("EE", Locale.getDefault())), fontSize = 10.sp, lineHeight = 14.sp, maxLines = 1)
                    Text("${date.dayOfMonth}", fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
                    Text(if (active && hasEntries) "•" else " ", fontSize = 14.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}
}
