package com.quotafit.app.ui.screens.target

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
import com.quotafit.app.ui.components.QuotaFitTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTargetScreen(
    onNavigateBack: () -> Unit,
    viewModel: com.quotafit.app.ui.viewmodels.target.EditTargetViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val calories = viewModel.calories
    val protein = viewModel.protein
    val fats = viewModel.fats
    val carbs = viewModel.carbs

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.edit_target_title),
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
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            QuotaFitTextField(
                value = calories,
                onValueChange = { viewModel.calories = it },
                label = stringResource(id = R.string.target_calories_hint),
                keyboardType = KeyboardType.Number
            )
            Spacer(modifier = Modifier.height(16.dp))

            QuotaFitTextField(
                value = protein,
                onValueChange = { viewModel.protein = it },
                label = stringResource(id = R.string.target_protein_hint),
                keyboardType = KeyboardType.Number
            )
            Spacer(modifier = Modifier.height(16.dp))

            QuotaFitTextField(
                value = fats,
                onValueChange = { viewModel.fats = it },
                label = stringResource(id = R.string.target_fats_hint),
                keyboardType = KeyboardType.Number
            )
            Spacer(modifier = Modifier.height(16.dp))

            QuotaFitTextField(
                value = carbs,
                onValueChange = { viewModel.carbs = it },
                label = stringResource(id = R.string.target_carbs_hint),
                keyboardType = KeyboardType.Number
            )

            Spacer(modifier = Modifier.height(16.dp))
            viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            Text(stringResource(R.string.targets_hint))
            TextButton(onClick = { viewModel.reset(onNavigateBack) }, enabled = viewModel.ready && !viewModel.saving) {
                Text(stringResource(R.string.targets_reset))
            }

            Button(
                onClick = { viewModel.save(onNavigateBack) },
                enabled = viewModel.ready && !viewModel.saving,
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