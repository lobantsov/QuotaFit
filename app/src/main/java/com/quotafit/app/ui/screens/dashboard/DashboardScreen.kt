package com.quotafit.app.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaFitMacroCircle
import com.quotafit.app.ui.viewmodels.dashboard.DashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToAddFood: () -> Unit,
    onNavigateToWater: () -> Unit,
    onNavigateToWeight: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val targetCalories by viewModel.targetCalories.collectAsState()
    val targetProtein by viewModel.targetProtein.collectAsState()
    val targetFats by viewModel.targetFats.collectAsState()
    val targetCarbs by viewModel.targetCarbs.collectAsState()

    val consumedCalories by viewModel.consumedCalories.collectAsState()
    val consumedProtein by viewModel.consumedProtein.collectAsState()
    val consumedFats by viewModel.consumedFats.collectAsState()
    val consumedCarbs by viewModel.consumedCarbs.collectAsState()
    val consumedWater by viewModel.consumedWater.collectAsState()
    val targetWater by viewModel.targetWater.collectAsState()
    val quickWaterAmount by viewModel.currentQuickWaterAmount.collectAsState()

    val caloriesLeft = (targetCalories - consumedCalories).coerceAtLeast(0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.dashboard_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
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

            QuotaFitCard(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.large)
                    .clickable { onNavigateToAddFood() }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(id = R.string.calories_consumed),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "$consumedCalories",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(id = R.string.left_format, caloriesLeft),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(id = R.string.target_format, targetCalories),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        QuotaFitMacroCircle(
                            title = stringResource(id = R.string.carbs),
                            value = consumedCarbs,
                            target = targetCarbs,
                            color = Color(0xFF29B6F6),
                            size = 64.dp,
                            strokeWidth = 6.dp
                        )
                        QuotaFitMacroCircle(
                            title = stringResource(id = R.string.fats),
                            value = consumedFats,
                            target = targetFats,
                            color = Color(0xFFFFB300),
                            size = 64.dp,
                            strokeWidth = 6.dp
                        )
                        QuotaFitMacroCircle(
                            title = stringResource(id = R.string.protein),
                            value = consumedProtein,
                            target = targetProtein,
                            color = Color(0xFF00E676),
                            size = 64.dp,
                            strokeWidth = 6.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            com.quotafit.app.ui.screens.weight.WeightDashboardCard(onClick = onNavigateToWeight)
            Spacer(modifier = Modifier.height(24.dp))

            QuotaFitCard(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.large)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToWater() }
                    ) {
                        Text(
                            text = stringResource(id = R.string.water_tracking_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(id = R.string.log_water_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .combinedClickable(
                                        onClick = { viewModel.quickAddWater() },
                                        onLongClick = { viewModel.cycleWaterAmount() }
                                    )
                                    .padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "+$quickWaterAmount",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(64.dp)
                                .clickable { onNavigateToWater() }
                        ) {
                            val waterProgress = if (targetWater > 0) {
                                (consumedWater.toFloat() / targetWater.toFloat()).coerceIn(0f, 1f)
                            } else 0f

                            CircularProgressIndicator(
                                progress = { 1f },
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                strokeWidth = 6.dp,
                                strokeCap = StrokeCap.Round
                            )

                            CircularProgressIndicator(
                                progress = { waterProgress },
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 6.dp,
                                strokeCap = StrokeCap.Round
                            )

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$consumedWater",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(id = R.string.ml_suffix),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}