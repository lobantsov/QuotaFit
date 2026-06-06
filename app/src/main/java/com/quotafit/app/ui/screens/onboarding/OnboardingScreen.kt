package com.quotafit.app.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = hiltViewModel(),
    onNavigateToDashboard: () -> Unit
) {
    val name by viewModel.name.collectAsState()
    val weight by viewModel.weightKg.collectAsState()
    val height by viewModel.heightCm.collectAsState()

    var currentStep by remember { mutableIntStateOf(1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.padding(top = 40.dp)) {
            Text(
                text = stringResource(id = R.string.onboarding_step, currentStep, 3),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = when (currentStep) {
                    1 -> R.string.onboarding_title_1
                    2 -> R.string.onboarding_title_2
                    else -> R.string.onboarding_title_3
                }),
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.headlineMedium
            )
        }

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            when (currentStep) {
                1 -> {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { viewModel.name.value = it },
                        label = { Text(stringResource(R.string.onboarding_name_hint)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedTextColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                2 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        OutlinedTextField(
                            value = height,
                            onValueChange = { viewModel.heightCm.value = it },
                            label = { Text(stringResource(R.string.onboarding_height_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MaterialTheme.colorScheme.onBackground, unfocusedTextColor = MaterialTheme.colorScheme.onBackground)
                        )
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { viewModel.weightKg.value = it },
                            label = { Text(stringResource(R.string.onboarding_weight_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MaterialTheme.colorScheme.onBackground, unfocusedTextColor = MaterialTheme.colorScheme.onBackground)
                        )
                    }
                }
                3 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoalOptionButton(stringResource(R.string.goal_lose), "LoseWeight", viewModel)
                        GoalOptionButton(stringResource(R.string.goal_maintain), "Maintain", viewModel)
                        GoalOptionButton(stringResource(R.string.goal_gain), "GainMuscle", viewModel)
                    }
                }
            }
        }

        Button(
            onClick = {
                if (currentStep < 3) currentStep++
                else viewModel.saveProfile(onFinished = onNavigateToDashboard)
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = stringResource(id = if (currentStep < 3) R.string.btn_next else R.string.btn_start),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun GoalOptionButton(text: String, goalValue: String, viewModel: OnboardingViewModel) {
    val currentGoal by viewModel.goal.collectAsState()
    val isSelected = currentGoal == goalValue

    OutlinedButton(
        onClick = { viewModel.goal.value = goalValue },
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent
        ),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = SolidColor(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
        )
    ) {
        Text(text, color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.titleMedium)
    }
}