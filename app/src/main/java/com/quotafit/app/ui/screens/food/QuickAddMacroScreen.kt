package com.quotafit.app.ui.screens.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.R
import com.quotafit.app.ui.components.QuotaFitPrimaryButton
import com.quotafit.app.ui.components.QuotaFitTextField
import com.quotafit.app.ui.components.QuotaFitTimePicker
import com.quotafit.app.ui.viewmodels.food.AddFoodViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddMacroScreen(
    logId: Long?,
    viewModel: AddFoodViewModel,
    onNavigateBack: () -> Unit,
    onSave: (calories: Double, protein: Double, fats: Double, carbs: Double, time: String) -> Unit
) {
    val preferredTime by viewModel.preferredMealTime.collectAsState()
    var timeChanged by remember { mutableStateOf(false) }
    var calories by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var fats by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }

    val currentTime = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    var selectedTime by remember { mutableStateOf(currentTime) }

    LaunchedEffect(preferredTime) {
        if (logId == null && !timeChanged) selectedTime = preferredTime ?: currentTime
    }
    LaunchedEffect(logId) {
        if (logId != null) {
            val log = viewModel.getQuickMacroLog(logId)
            log?.let {
                calories = (it.customCalories ?: 0.0).toString().removeSuffix(".0")
                protein = (it.customProteins ?: 0.0).toString().removeSuffix(".0")
                fats = (it.customFats ?: 0.0).toString().removeSuffix(".0")
                carbs = (it.customCarbohydrates ?: 0.0).toString().removeSuffix(".0")
                selectedTime =
                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it.timestamp))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.quick_add_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 8.dp
            ) {
              Column {
                viewModel.quickMacroError?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 12.dp))
                }
                QuotaFitPrimaryButton(
                    text = stringResource(id = R.string.action_save),
                    onClick = {
                        val cal = (calories.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50000.0)
                        val p = (protein.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 5000.0)
                        val f = (fats.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 5000.0)
                        val c = (carbs.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 5000.0)

                        if (cal > 0 || p > 0 || f > 0 || c > 0) {
                            onSave(cal, p, f, c, selectedTime)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    enabled = (calories.isNotEmpty() && (calories.toDoubleOrNull() ?: 0.0) > 0) || 
                             (protein.isNotEmpty() && (protein.toDoubleOrNull() ?: 0.0) > 0) || 
                             (fats.isNotEmpty() && (fats.toDoubleOrNull() ?: 0.0) > 0) || 
                             (carbs.isNotEmpty() && (carbs.toDoubleOrNull() ?: 0.0) > 0)
                )
              }
            }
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
                timeString = selectedTime,
                onTimeSelected = { newTime -> selectedTime = newTime; timeChanged = true }
            )

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = stringResource(id = R.string.quick_add_subtitle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 15.sp,
                modifier = Modifier
                    .padding(bottom = 24.dp)
                    .align(Alignment.Start)
            )

            QuotaFitTextField(
                value = calories,
                onValueChange = { if (it.length <= 6) calories = it },
                label = stringResource(id = R.string.target_calories_hint),
                keyboardType = KeyboardType.Decimal
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                QuotaFitTextField(
                    value = protein,
                    onValueChange = { if (it.length <= 5) protein = it },
                    label = stringResource(id = R.string.target_protein_hint),
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                QuotaFitTextField(
                    value = fats,
                    onValueChange = { if (it.length <= 5) fats = it },
                    label = stringResource(id = R.string.target_fats_hint),
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            QuotaFitTextField(
                value = carbs,
                onValueChange = { if (it.length <= 5) carbs = it },
                label = stringResource(id = R.string.target_carbs_hint),
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .padding(end = 8.dp)
                    .align(Alignment.Start)
            )
        }
    }
}