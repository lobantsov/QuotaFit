package com.quotafit.app.ui.screens.food

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.MealGroupItem
import com.quotafit.app.ui.components.QuotaFitCalendar
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaFitMacroCircle
import com.quotafit.app.ui.viewmodels.food.FoodDetailViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FoodDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEditTarget: () -> Unit,
    onNavigateToAddFood: () -> Unit,
    onAddFoodToMeal: (String, List<Long>) -> Unit,
    onEditMeal: (List<Long>) -> Unit,
    onEditQuickMacro: (Long) -> Unit,
    viewModel: FoodDetailViewModel = hiltViewModel()
) {
    var showMenu by remember { mutableStateOf(false) }

    val selectedDate by viewModel.selectedDate.collectAsState()
    val summary by viewModel.dailyNutritionSummary.collectAsState()
    val mealGroups by viewModel.mealGroupsUiList.collectAsState()

    var selectedGroups by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(selectedDate) {
        selectedGroups = emptySet()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(id = R.string.food_detail_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { /* TODO */ }) { Icon(Icons.Default.BarChart, null) }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                null
                            )
                        }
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

            QuotaFitCalendar(
                selectedDate = selectedDate,
                onDateSelected = { viewModel.setSelectedDate(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            QuotaFitCard {
                val calProgress = if (summary.targetCalories > 0) {
                    (summary.consumedCalories.toFloat() / summary.targetCalories.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${summary.consumedCalories} ${stringResource(id = R.string.calories_suffix)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    LinearProgressIndicator(
                        progress = { calProgress },
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        "${stringResource(id = R.string.target_label)} ${summary.targetCalories}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            QuotaFitCard {
                Text(
                    stringResource(id = R.string.nutrition_info_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QuotaFitMacroCircle(
                        stringResource(id = R.string.carbs),
                        summary.consumedCarbs,
                        summary.targetCarbs,
                        colorResource(id = R.color.qf_macro_carbs)
                    )
                    QuotaFitMacroCircle(
                        stringResource(id = R.string.fats),
                        summary.consumedFats,
                        summary.targetFats,
                        colorResource(id = R.color.qf_macro_fats)
                    )
                    QuotaFitMacroCircle(
                        stringResource(id = R.string.protein),
                        summary.consumedProtein,
                        summary.targetProtein,
                        colorResource(id = R.color.qf_macro_protein)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            QuotaFitCard {
                val calProgress = if (summary.targetCalories > 0) {
                    (summary.consumedCalories.toFloat() / summary.targetCalories.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(id = R.string.log_meal_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (selectedGroups.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val idsToDelete =
                                    mealGroups.filter { selectedGroups.contains(it.groupId) }
                                        .flatMap { it.logIds }
                                viewModel.deleteMealGroups(idsToDelete)
                                selectedGroups = emptySet()
                            },
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    CircleShape
                                )
                                .size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete Selected",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onNavigateToAddFood,
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    CircleShape
                                )
                                .size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Add New Meal",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    if (mealGroups.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stringResource(id = R.string.empty_meal_log),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        mealGroups.forEach { group ->
                            val isSelected = selectedGroups.contains(group.groupId)

                            MealGroupItem(
                                group = group,
                                isSelected = isSelected,
                                isSelectionModeActive = selectedGroups.isNotEmpty(),
                                onLongClick = {
                                    if (!isSelected) selectedGroups =
                                        selectedGroups + group.groupId
                                },
                                onClick = {
                                    if (selectedGroups.isNotEmpty()) {
                                        selectedGroups =
                                            if (isSelected) selectedGroups - group.groupId else selectedGroups + group.groupId
                                    } else {
                                        if (group.isQuickLogGroup) {
                                            onEditQuickMacro(group.logIds.first())
                                        } else {
                                            onEditMeal(group.logIds)
                                        }
                                    }
                                },
                                onAddClick = {
                                    if (selectedGroups.isEmpty()) {
                                        onAddFoodToMeal(group.timeString, emptyList())
                                    }
                                }
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}