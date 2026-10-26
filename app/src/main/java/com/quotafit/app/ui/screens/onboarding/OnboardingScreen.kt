package com.quotafit.app.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.quotafit.app.ui.components.QuotaFitTextField
import com.quotafit.app.ui.viewmodels.onboarding.OnboardingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onNavigateToDashboard: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    var currentStep by remember { mutableIntStateOf(1) }

    val birthDate by viewModel.birthDate.collectAsState()
    val name by viewModel.name.collectAsState()
    val gender by viewModel.gender.collectAsState()
    val height by viewModel.heightCm.collectAsState()
    val weight by viewModel.weightKg.collectAsState()
    val activityLevel by viewModel.activityLevel.collectAsState()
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
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(id = R.string.action_back),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = stringResource(id = R.string.onboarding_step, currentStep, 5),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )
        }

        val titleRes = when (currentStep) {
            1 -> R.string.onboarding_title_1
            2 -> R.string.settings_gender_label
            3 -> R.string.onboarding_title_2
            4 -> R.string.settings_activity_level_label
            else -> R.string.onboarding_title_3
        }
        Text(
            text = stringResource(id = titleRes),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        Box(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            when (currentStep) {
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    com.quotafit.app.ui.components.BirthDateField(
                        value = birthDate, onValueChange = { viewModel.birthDate.value = it })
                    }
                }
                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoalButton(
                            text = stringResource(id = R.string.gender_male),
                            isSelected = gender == "Male",
                            onClick = { viewModel.gender.value = "Male" }
                        )
                        GoalButton(
                            text = stringResource(id = R.string.gender_female),
                            isSelected = gender == "Female",
                            onClick = { viewModel.gender.value = "Female" }
                        )
                    }
                }
                3 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        QuotaFitTextField(
                            value = height,
                            onValueChange = { viewModel.heightCm.value = it },
                            label = stringResource(id = R.string.onboarding_height_label),
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        QuotaFitTextField(
                            value = weight,
                            onValueChange = { viewModel.weightKg.value = it },
                            label = stringResource(id = R.string.onboarding_weight_label),
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                4 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoalButton(
                            text = stringResource(id = R.string.activity_low),
                            isSelected = activityLevel == "Low",
                            onClick = { viewModel.activityLevel.value = "Low" }
                        )
                        GoalButton(
                            text = stringResource(id = R.string.activity_medium),
                            isSelected = activityLevel == "Medium",
                            onClick = { viewModel.activityLevel.value = "Medium" }
                        )
                        GoalButton(
                            text = stringResource(id = R.string.activity_high),
                            isSelected = activityLevel == "High",
                            onClick = { viewModel.activityLevel.value = "High" }
                        )
                    }
                }
                5 -> {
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

        viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        Button(
            enabled = !viewModel.saving && (currentStep != 1 ||
                (name.isNotBlank() && com.quotafit.app.utils.InputValues.birthDate(birthDate) != null)),
            onClick = {
                if (currentStep < 5) {
                    currentStep += 1
                } else {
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
                text = stringResource(id = if (currentStep < 5) R.string.btn_next else R.string.btn_start),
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