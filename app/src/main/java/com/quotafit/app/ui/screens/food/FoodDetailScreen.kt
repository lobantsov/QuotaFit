package com.quotafit.app.ui.screens.food

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaFitMacroCircle
import com.quotafit.app.ui.viewmodels.food.FoodDetailViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FoodDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEditTarget: () -> Unit,
    onNavigateToAddFood: () -> Unit,
    onAddFoodToMeal: (String, List<Long>) -> Unit, // ТЕПЕР ПЕРЕДАЄМО І ЧАС, І ID ЛОГІВ
    viewModel: FoodDetailViewModel = hiltViewModel()
) {
    var showMenu by remember { mutableStateOf(false) }

    val selectedDate by viewModel.selectedDate.collectAsState()
    val summary by viewModel.dailyNutritionSummary.collectAsState()
    val mealGroups by viewModel.mealGroupsUiList.collectAsState()

    var selectedGroups by remember { mutableStateOf(setOf<String>()) }

    val calProgress = if (summary.targetCalories > 0) {
        (summary.consumedCalories.toFloat() / summary.targetCalories.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val initialPage = 5000
    val pagerState = rememberPagerState(initialPage = initialPage) { 10000 }

    val today = remember { LocalDate.now() }
    val currentMonday = remember { today.minusDays((today.dayOfWeek.value - 1).toLong()) }

    LaunchedEffect(selectedDate) {
        selectedGroups = emptySet()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.food_detail_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { /* TODO */ }) { Icon(Icons.Default.BarChart, null) }
                    Box {
                        IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, null) }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.action_custom_target)) },
                                onClick = { showMenu = false; onNavigateToEditTarget() }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // === КАЛЕНДАР ===
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
                val weekOffset = page - initialPage
                val mondayOfWeeks = currentMonday.plusWeeks(weekOffset.toLong())

                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    val daysLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")

                    for (i in 0..6) {
                        val dateForDay = mondayOfWeeks.plusDays(i.toLong())
                        val isSelected = dateForDay == selectedDate
                        val isToday = dateForDay == today
                        val dateString = dateForDay.format(DateTimeFormatter.ofPattern("dd/MM"))

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = daysLabels[i],
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                            )

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                    .clickable { viewModel.setSelectedDate(dateForDay) }
                            ) {
                                Text(
                                    text = dateString,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // === КАЛОРІЇ ТА МАКРОСИ ЗАЛИШАЮТЬСЯ БЕЗ ЗМІН ===
            QuotaFitCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${summary.consumedCalories} ккал", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                    LinearProgressIndicator(
                        progress = { calProgress },
                        modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                    Text("Ціль: ${summary.targetCalories}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            QuotaFitCard {
                Text(stringResource(id = R.string.nutrition_info_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    QuotaFitMacroCircle("Вуглеводи", summary.consumedCarbs, summary.targetCarbs, Color(0xFF29B6F6))
                    QuotaFitMacroCircle("Жири", summary.consumedFats, summary.targetFats, Color(0xFFFFB300))
                    QuotaFitMacroCircle("Білки", summary.consumedProtein, summary.targetProtein, Color(0xFF00E676))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // === СПИСОК ЇЖІ ===
            QuotaFitCard {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(id = R.string.log_meal_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    if (selectedGroups.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val idsToDelete = mealGroups.filter { selectedGroups.contains(it.timeString) }.flatMap { it.logIds }
                                viewModel.deleteMealGroups(idsToDelete)
                                selectedGroups = emptySet()
                            },
                            // 1) ТЕПЕР КНОПКА ВИДАЛЕННЯ СІРА
                            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape).size(40.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Selected", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        IconButton(onClick = onNavigateToAddFood, modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape).size(40.dp)) {
                            Icon(Icons.Default.Add, contentDescription = "Add New Meal", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    if (mealGroups.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(id = R.string.empty_meal_log), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        mealGroups.forEach { group ->
                            val isSelected = selectedGroups.contains(group.timeString)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f) else Color.Transparent)
                                    .combinedClickable(
                                        onLongClick = {
                                            if (!isSelected) selectedGroups = selectedGroups + group.timeString
                                        },
                                        onClick = {
                                            if (selectedGroups.isNotEmpty()) {
                                                selectedGroups = if (isSelected) selectedGroups - group.timeString else selectedGroups + group.timeString
                                            } else {
                                                // 2) РЕДАГУВАННЯ ПО КЛІКУ НА ВСЮ КАРТКУ
                                                onAddFoodToMeal(group.timeString, group.logIds)
                                            }
                                        }
                                    )
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFF2C2C2C)), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${group.totalCalories}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("ккал", color = Color.Gray, fontSize = 10.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = group.timeString, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(text = group.foodsList, color = Color.Gray, fontSize = 13.sp, maxLines = 2, lineHeight = 16.sp, overflow = TextOverflow.Ellipsis)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = "Б: ${group.totalProtein}г • Ж: ${group.totalFats}г • В: ${group.totalCarbs}г", color = Color(0xFFAAAAAA), fontSize = 11.sp)
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(Color(0xFF3C3C3E)))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    // 2) І ПО КЛІКУ НА ПЛЮСИК ТАКОЖ
                                    IconButton(
                                        onClick = { if (selectedGroups.isEmpty()) onAddFoodToMeal(group.timeString, group.logIds) },
                                        enabled = selectedGroups.isEmpty()
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add to this meal", tint = if (selectedGroups.isEmpty()) Color.Gray else Color.DarkGray)
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}