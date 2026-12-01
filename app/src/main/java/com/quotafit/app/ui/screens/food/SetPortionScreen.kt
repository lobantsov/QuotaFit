package com.quotafit.app.ui.screens.food

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.kcalText
import com.quotafit.app.ui.components.macroText
import com.quotafit.app.ui.components.MacroLegendItem
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaFitPrimaryButton
import com.quotafit.app.ui.components.QuotaFitTextField
import com.quotafit.app.ui.viewmodels.food.SetPortionViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetPortionScreen(
    onNavigateBack: () -> Unit,
    onConfirmSelection: (Long, Double) -> Unit,
    viewModel: SetPortionViewModel = koinViewModel()
) {
    val product = viewModel.product ?: return

    val carbsColor = colorResource(id = R.color.qf_macro_carbs)
    val fatsColor = colorResource(id = R.color.qf_macro_fats)
    val proteinColor = colorResource(id = R.color.qf_macro_protein)

    val currentCalories = kcalText(product.calories * viewModel.servings)
    val currentCarbs = macroText(product.carbohydrates * viewModel.servings)
    val currentFats = macroText(product.fats * viewModel.servings)
    val currentProtein = macroText(product.proteins * viewModel.servings)
    val grams = stringResource(Res.string.nutrition_grams)

    val totalMacros = product.carbohydrates + product.fats + product.proteins
    val carbsWeight = if (totalMacros > 0) (product.carbohydrates / totalMacros).toFloat() else 0f
    val fatsWeight = if (totalMacros > 0) (product.fats / totalMacros).toFloat() else 0f
    val proteinWeight = if (totalMacros > 0) (product.proteins / totalMacros).toFloat() else 0f

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(Res.string.set_portion_title),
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
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                QuotaFitCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$currentCalories " + stringResource(Res.string.calories_suffix),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        QuotaFitTextField(
                            value = viewModel.servingsInputText,
                            onValueChange = { viewModel.onTextChanged(it) },
                            label = stringResource(Res.string.servings_amount),
                            keyboardType = KeyboardType.Decimal
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        RulerPortionPicker(
                            currentValue = viewModel.servings,
                            onValueChange = { viewModel.onSliderChanged(it.toFloat()) }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                QuotaFitCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(Res.string.macronutrients),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            MacroLegendItem(
                                color = carbsColor,
                                label = "${stringResource(Res.string.carbs)}: $currentCarbs$grams"
                            )
                            MacroLegendItem(
                                color = fatsColor,
                                label = "${stringResource(Res.string.fats)}: $currentFats$grams"
                            )
                            MacroLegendItem(
                                color = proteinColor,
                                label = "${stringResource(Res.string.protein)}: $currentProtein$grams"
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            if (totalMacros > 0) {
                                if (carbsWeight > 0) Box(
                                    modifier = Modifier
                                        .weight(carbsWeight)
                                        .fillMaxHeight()
                                        .background(carbsColor)
                                )
                                if (fatsWeight > 0) Box(
                                    modifier = Modifier
                                        .weight(fatsWeight)
                                        .fillMaxHeight()
                                        .background(fatsColor)
                                )
                                if (proteinWeight > 0) Box(
                                    modifier = Modifier
                                        .weight(proteinWeight)
                                        .fillMaxHeight()
                                        .background(proteinColor)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                            }
                        }
                    }
                }
            }

            QuotaFitPrimaryButton(
                text = stringResource(Res.string.save_portion),
                onClick = { onConfirmSelection(product.id, viewModel.servings) },
                enabled = viewModel.servingsInputText.replace(',', '.').toDoubleOrNull()?.let { it.isFinite() && it > 0 } == true,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        }
    }
}

@Composable
fun RulerPortionPicker(
    currentValue: Double,
    onValueChange: (Double) -> Unit
) {
    val maxStep = 200
    val itemWidth = 15.dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val itemWidthPx = with(density) { itemWidth.toPx() }

    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp),
        contentAlignment = Alignment.Center
    ) {
        val centerPadding = maxWidth / 2

        LaunchedEffect(Unit) {
            val initialIndex = (currentValue * 10).toInt().coerceIn(0, maxStep)
            listState.scrollToItem(initialIndex)
        }

        LaunchedEffect(listState.isScrollInProgress) {
            if (!listState.isScrollInProgress) {
                val firstVisible = listState.firstVisibleItemIndex
                val offset = listState.firstVisibleItemScrollOffset
                val virtualIndex = firstVisible + (offset / itemWidthPx)
                val roundedIndex = Math.round(virtualIndex).toInt().coerceIn(0, maxStep)
                
                val calculatedValue = roundedIndex / 10.0
                val rounded = String.format(Locale.US, "%.1f", calculatedValue).toDouble()
                if (rounded != currentValue) {
                    onValueChange(rounded)
                }
                listState.animateScrollToItem(roundedIndex)
            }
        }

        LaunchedEffect(currentValue) {
            if (!listState.isScrollInProgress) {
                val targetIndex = (currentValue * 10).toInt().coerceIn(0, maxStep)
                if (listState.firstVisibleItemIndex != targetIndex || listState.firstVisibleItemScrollOffset != 0) {
                    listState.animateScrollToItem(targetIndex)
                }
            }
        }

        LazyRow(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(horizontal = centerPadding),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(maxStep + 1) { index ->
                val isMajor = index % 10 == 0
                val isHalf = index % 5 == 0

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(itemWidth)
                ) {
                    Box(
                        modifier = Modifier
                            .width(if (isMajor) 2.dp else 1.dp)
                            .height(if (isMajor) 24.dp else if (isHalf) 16.dp else 10.dp)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isMajor) 0.8f else 0.3f))
                    )
                    if (isMajor) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = (index / 10).toString(),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f))
                .align(Alignment.TopCenter)
        )

        Box(
            modifier = Modifier
                .width(3.dp)
                .height(32.dp)
                .align(Alignment.TopCenter)
                .background(
                    colorResource(id = R.color.qf_green_primary),
                    shape = RoundedCornerShape(1.dp)
                )
        )
    }
}