package com.quotafit.app.ui.screens.settings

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
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaFitDropdown
import com.quotafit.app.ui.components.QuotaFitTextField
import com.quotafit.app.ui.viewmodels.settings.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val user by viewModel.user.collectAsState()

    val savedWeightGoal by viewModel.weightGoal.collectAsState()
    var weightGoalInput by remember { mutableStateOf("") }
    var weightGoalEdited by remember { mutableStateOf(false) }
    LaunchedEffect(savedWeightGoal) {
        if (!weightGoalEdited) weightGoalInput = savedWeightGoal?.toString().orEmpty()
    }

    val savedTheme by viewModel.currentTheme.collectAsState()
    val savedLanguage by viewModel.currentLanguage.collectAsState()

    var birthDateInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var genderInput by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("") }
    var weightInput by remember { mutableStateOf("") }
    var activityInput by remember { mutableStateOf("") }
    var goalInput by remember { mutableStateOf("") }

    var themeInput by remember { mutableStateOf(savedTheme) }
    var languageInput by remember { mutableStateOf(savedLanguage) }

    LaunchedEffect(savedTheme, savedLanguage) {
        themeInput = savedTheme
        languageInput = savedLanguage
    }

    val genderOptions = listOf(
        stringResource(id = R.string.gender_male) to "Male",
        stringResource(id = R.string.gender_female) to "Female"
    )
    val activityOptions = listOf(
        stringResource(id = R.string.activity_low) to "Low",
        stringResource(id = R.string.activity_medium) to "Medium",
        stringResource(id = R.string.activity_high) to "High"
    )
    val goalOptions = listOf(
        stringResource(id = R.string.goal_lose_weight) to "LoseWeight",
        stringResource(id = R.string.goal_maintain) to "Maintain",
        stringResource(id = R.string.goal_gain_muscle) to "GainMuscle"
    )

    val themeOptions = listOf(
        stringResource(id = R.string.theme_light) to "Light",
        stringResource(id = R.string.theme_dark) to "Dark",
        stringResource(id = R.string.theme_system) to "System"
    )
    val languageOptions = listOf(
        stringResource(id = R.string.lang_uk) to "uk",
        stringResource(id = R.string.lang_en) to "en",
        stringResource(id = R.string.lang_system) to "System"
    )

    LaunchedEffect(user) {
        user?.let {
            birthDateInput = com.quotafit.app.utils.InputValues.local(it.birthDateTimestamp).format(com.quotafit.app.utils.InputValues.dateFormat)
            nameInput = it.name
            genderInput = it.gender
            heightInput = it.heightCm.toString()
            weightInput = it.currentWeightKg.toString()
            activityInput = it.activityLevel
            goalInput = it.goal
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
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
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.settings_basic_info_title),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                QuotaFitCard {
                    com.quotafit.app.ui.components.BirthDateField(
                        value = birthDateInput, onValueChange = { birthDateInput = it })
                    Spacer(modifier = Modifier.height(12.dp))
                    QuotaFitTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = stringResource(id = R.string.settings_name_label),
                        keyboardType = KeyboardType.Text
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    QuotaFitDropdown(
                        label = stringResource(id = R.string.settings_gender_label),
                        options = genderOptions.map { it.first },
                        selectedOption = genderOptions.find { it.second == genderInput }?.first ?: "",
                        onOptionSelected = { selectedUiText ->
                            genderInput = genderOptions.find { it.first == selectedUiText }?.second ?: "Male"
                        }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(id = R.string.settings_physical_params_title),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                QuotaFitCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        QuotaFitTextField(
                            value = heightInput,
                            onValueChange = { heightInput = it },
                            label = stringResource(id = R.string.settings_height_label),
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )

                        QuotaFitTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it },
                            label = stringResource(id = R.string.settings_weight_label),
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    QuotaFitTextField(
                        value = weightGoalInput,
                        onValueChange = { weightGoalInput = it; weightGoalEdited = true },
                        label = stringResource(R.string.settings_weight_goal),
                        keyboardType = KeyboardType.Decimal
                    )
                    Text(stringResource(R.string.weight_goal_hint), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                    Spacer(modifier = Modifier.height(12.dp))

                    QuotaFitDropdown(
                        label = stringResource(id = R.string.settings_activity_level_label),
                        options = activityOptions.map { it.first },
                        selectedOption = activityOptions.find { it.second == activityInput }?.first ?: "",
                        onOptionSelected = { selectedUiText ->
                            activityInput = activityOptions.find { it.first == selectedUiText }?.second ?: "Medium"
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    QuotaFitDropdown(
                        label = stringResource(id = R.string.settings_goal_label),
                        options = goalOptions.map { it.first },
                        selectedOption = goalOptions.find { it.second == goalInput }?.first ?: "",
                        onOptionSelected = { selectedUiText ->
                            goalInput = goalOptions.find { it.first == selectedUiText }?.second ?: "LoseWeight"
                        }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(id = R.string.settings_app_prefs_title),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                QuotaFitCard {
                    QuotaFitDropdown(
                        label = stringResource(id = R.string.settings_theme_label),
                        options = themeOptions.map { it.first },
                        selectedOption = themeOptions.find { it.second == themeInput }?.first ?: "",
                        onOptionSelected = { selectedUiText ->
                            themeInput = themeOptions.find { it.first == selectedUiText }?.second ?: "System"
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    QuotaFitDropdown(
                        label = stringResource(id = R.string.settings_language_label),
                        options = languageOptions.map { it.first },
                        selectedOption = languageOptions.find { it.second == languageInput }?.first ?: "",
                        onOptionSelected = { selectedUiText ->
                            languageInput = languageOptions.find { it.first == selectedUiText }?.second ?: "System"
                        }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                DataBackupSettings()

                Spacer(modifier = Modifier.height(16.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                Button(
                    enabled = user != null && !viewModel.saving,
                    onClick = {
                        viewModel.saveProfile(
                            newName = nameInput,
                            newGender = genderInput,
                            newHeight = heightInput,
                            newWeight = weightInput,
                            newActivityLevel = activityInput,
                            newGoal = goalInput, birthDate = birthDateInput,
                            theme = themeInput, language = languageInput, weightGoalInput = weightGoalInput.takeIf { weightGoalEdited }, onSaved = onNavigateBack
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.action_save),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}