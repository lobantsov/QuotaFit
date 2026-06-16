package com.quotafit.app.ui.screens.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.quotafit.app.R
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaFitDropdown
import com.quotafit.app.ui.components.QuotaFitTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateFoodScreen(
    onNavigateBack: () -> Unit
) {
    var foodName by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var fats by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }

    val mealOptions = listOf(
        stringResource(id = R.string.meal_breakfast),
        stringResource(id = R.string.meal_lunch),
        stringResource(id = R.string.meal_dinner),
        stringResource(id = R.string.meal_snack)
    )
    var selectedMealType by remember { mutableStateOf(mealOptions[0]) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.create_food_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                QuotaFitCard {
                    QuotaFitTextField(
                        value = foodName,
                        onValueChange = { foodName = it },
                        label = stringResource(id = R.string.food_name_hint),
                        keyboardType = KeyboardType.Text
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    QuotaFitDropdown(
                        label = stringResource(id = R.string.meal_type_label),
                        options = mealOptions,
                        selectedOption = selectedMealType,
                        onOptionSelected = { selectedMealType = it }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    QuotaFitTextField(
                        value = calories,
                        onValueChange = { calories = it },
                        label = stringResource(id = R.string.food_calories_hint),
                        keyboardType = KeyboardType.Number
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    QuotaFitTextField(
                        value = protein,
                        onValueChange = { protein = it },
                        label = stringResource(id = R.string.food_protein_hint),
                        keyboardType = KeyboardType.Number
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    QuotaFitTextField(
                        value = fats,
                        onValueChange = { fats = it },
                        label = stringResource(id = R.string.food_fats_hint),
                        keyboardType = KeyboardType.Number
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    QuotaFitTextField(
                        value = carbs,
                        onValueChange = { carbs = it },
                        label = stringResource(id = R.string.food_carbs_hint),
                        keyboardType = KeyboardType.Number
                    )
                }
            }

            Button(
                onClick = {
                    // TODO: Сюди підключимо ViewModel для запису об'єкта в Room DB
                    onNavigateBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.action_save),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}