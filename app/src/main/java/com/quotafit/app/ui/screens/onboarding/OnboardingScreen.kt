package com.quotafit.app.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.viewmodels.onboarding.OnboardingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onNavigateToDashboard: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    var currentStep by remember { mutableIntStateOf(1) }

    // Зв'язуємо UI з твоєю існуючою ViewModel
    val name by viewModel.name.collectAsState()
    val height by viewModel.heightCm.collectAsState()
    val weight by viewModel.weightKg.collectAsState()
    val selectedGoal by viewModel.goal.collectAsState()

    BackHandler(enabled = currentStep > 1) {
        currentStep -= 1
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .padding(top = 24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            if (currentStep > 1) {
                IconButton(
                    onClick = { currentStep -= 1 },
                    modifier = Modifier.size(32.dp).padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = stringResource(id = R.string.action_back),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = stringResource(id = R.string.onboarding_step, currentStep, 3),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )
        }

        val titleRes = when (currentStep) {
            1 -> R.string.onboarding_title_1
            2 -> R.string.onboarding_title_2
            else -> R.string.onboarding_title_3
        }
        Text(
            text = stringResource(id = titleRes),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        Box(modifier = Modifier.weight(1f)) {
            when (currentStep) {
                1 -> {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { viewModel.name.value = it },
                        label = { Text(stringResource(id = R.string.onboarding_name_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
                2 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedTextField(
                            value = height,
                            onValueChange = { viewModel.heightCm.value = it },
                            label = { Text(stringResource(id = R.string.onboarding_height_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                focusedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { viewModel.weightKg.value = it },
                            label = { Text(stringResource(id = R.string.onboarding_weight_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                focusedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
                3 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoalButton(
                            text = stringResource(id = R.string.goal_lose),
                            isSelected = selectedGoal == "LoseWeight",
                            onClick = { viewModel.goal.value = "LoseWeight" }
                        )
                        GoalButton(
                            text = stringResource(id = R.string.goal_maintain),
                            isSelected = selectedGoal == "Maintain",
                            onClick = { viewModel.goal.value = "Maintain" }
                        )
                        GoalButton(
                            text = stringResource(id = R.string.goal_gain),
                            isSelected = selectedGoal == "GainMuscle",
                            onClick = { viewModel.goal.value = "GainMuscle" }
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                if (currentStep < 3) {
                    currentStep += 1
                } else {
                    // Викликаємо функцію з твого ViewModel, яка збереже в БД і перекине на Дашборд
                    viewModel.saveProfile(onFinished = onNavigateToDashboard)
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = stringResource(id = if (currentStep < 3) R.string.btn_next else R.string.btn_start),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
fun GoalButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent
        )
    ) {
        Text(
            text = text,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}