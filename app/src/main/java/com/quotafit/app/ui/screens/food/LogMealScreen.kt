package com.quotafit.app.ui.screens.food

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.R
import com.quotafit.app.ui.components.kcalText
import com.quotafit.app.ui.components.macroText
import com.quotafit.app.ui.components.QuotaFitPrimaryButton
import com.quotafit.app.ui.components.QuotaFitTimePicker
import com.quotafit.app.ui.viewmodels.food.AddFoodViewModel
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogMealScreen(
    onNavigateBack: () -> Unit,
    onAddMoreFood: () -> Unit,
    onDone: () -> Unit,
    viewModel: AddFoodViewModel,
    initialTime: String? = null,
    dateMillis: Long = -1L
) {
    val preferredTime by viewModel.preferredMealTime.collectAsState()
    var timeChanged by remember { mutableStateOf(false) }
    val selectedProducts by viewModel.selectedProducts.collectAsState()
    val allProducts by viewModel.allProducts.collectAsState()

    var mealTime by remember {
        mutableStateOf(
            initialTime ?: run {
                val now = Calendar.getInstance()
                String.format(
                    Locale.US,
                    "%02d:%02d",
                    now.get(Calendar.HOUR_OF_DAY),
                    now.get(Calendar.MINUTE)
                )
            }
        )
    }

    LaunchedEffect(preferredTime) {
        if (initialTime == null && !timeChanged && preferredTime != null) mealTime = preferredTime!!
    }

    var totalCalories = 0.0
    var totalCarbs = 0.0
    var totalFats = 0.0
    var totalProtein = 0.0

    selectedProducts.forEach { (id, servings) ->
        val prod = allProducts.find { it.id == id }
        if (prod != null) {
            val nutrition = viewModel.nutritionForSelection(prod, servings)
            totalCalories += nutrition.customCalories ?: 0.0
            totalCarbs += nutrition.customCarbohydrates ?: 0.0
            totalFats += nutrition.customFats ?: 0.0
            totalProtein += nutrition.customProteins ?: 0.0
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(id = R.string.log_meal),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            QuotaFitTimePicker(
                timeString = mealTime,
                onTimeSelected = { newTime -> mealTime = newTime; timeChanged = true }
            )

            Spacer(modifier = Modifier.height(28.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "${stringResource(id = R.string.total_calories)}: ${kcalText(totalCalories)} ${
                            stringResource(id = R.string.calories_suffix)
                        }",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            id = R.string.meal_summary_macros,
                            macroText(totalCarbs),
                            macroText(totalFats),
                            macroText(totalProtein)
                        ),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(id = R.string.foods),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 8.dp),
                    fontWeight = FontWeight.Medium
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        selectedProducts.forEach { (id, servings) ->
                            val prod = allProducts.find { it.id == id }
                            if (prod != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prod.name,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(
                                                id = R.string.food_item_summary,
                                                kcalText(viewModel.nutritionForSelection(prod, servings).customCalories ?: 0.0),
                                                stringResource(id = R.string.calories_suffix),
                                                servings,
                                                stringResource(id = R.string.serving_suffix)
                                            ),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        FilledIconButton(
                                            onClick = {
                                                if (servings > 0.1) viewModel.selectProduct(id, servings - 0.1)
                                                else viewModel.deselectProduct(id)
                                            },
                                            modifier = Modifier.size(32.dp),
                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        ) {
                                            Icon(
                                                Icons.Default.Remove,
                                                contentDescription = "Decrease",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        FilledIconButton(
                                            onClick = { viewModel.selectProduct(id, servings + 0.1) },
                                            modifier = Modifier.size(32.dp),
                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "Increase",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAddMoreFood() }
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(id = R.string.add_food),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Add",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                viewModel.mealError?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                QuotaFitPrimaryButton(
                    text = stringResource(id = R.string.done),
                    enabled = !viewModel.savingMeal,
                    onClick = {
                        viewModel.saveLoggedMeal(mealTime, dateMillis, onSaved = onDone)
                    },
                    modifier = Modifier.padding(bottom = 24.dp)
                )
            }
        }
    }
}