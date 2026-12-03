package com.quotafit.app.ui.screens.food


import androidx.compose.ui.graphics.Color

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import kotlin.math.roundToInt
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
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.ui.components.kcalText
import com.quotafit.app.ui.components.macroText
import com.quotafit.app.ui.components.MacroLegendItem
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaFitPrimaryButton
import com.quotafit.app.ui.components.QuotaFitTextField
import com.quotafit.app.ui.viewmodels.food.SetPortionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetPortionScreen(
    onNavigateBack: () -> Unit,
    onConfirmSelection: (Long, Double) -> Unit,
    viewModel: SetPortionViewModel = koinViewModel()
) {
    val product = viewModel.product ?: return

    val carbsColor = Color(0xFF29B6F6)
    val fatsColor = Color(0xFFFFB300)
    val proteinColor = Color(0xFF00E676)

    val currentCalories = kcalText(product.calories * viewModel.servings)
    val currentCarbs = macroText(product.carbohydrates * viewModel.servings)
    val currentFats = macroText(product.fats * viewModel.servings)
    val currentProtein = macroText(product.proteins * viewModel.servings)
    val grams = stringResource(Res.string.nutrition_grams)
    val focusManager = LocalFocusManager.current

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

                        var fieldFocused by remember { mutableStateOf(false) }
                        QuotaFitTextField(
                            value = viewModel.servingsInputText,
                            onValueChange = { viewModel.onTextChanged(it) },
                            label = stringResource(Res.string.servings_amount),
                            keyboardType = KeyboardType.Decimal,
                            onDone = { focusManager.clearFocus() },
                            modifier = Modifier.onFocusChanged { state ->
                                if (fieldFocused && !state.isFocused) viewModel.onInputFinished()
                                fieldFocused = state.isFocused
                            }
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        RulerPortionPicker(
                            currentValue = viewModel.servings,
                            onValueChange = {
                                focusManager.clearFocus()
                                viewModel.onSliderChanged(it)
                            }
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
                onClick = {
                    viewModel.onInputFinished()
                    onConfirmSelection(product.id, viewModel.servings)
                },
                enabled = viewModel.canSave,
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
    val itemWidth = 15.dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val itemWidthPx = with(density) { itemWidth.roundToPx().toFloat() }

    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val latestValue by rememberUpdatedState(currentValue)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    // Only a scroll the user started may change the value; scrolls that follow the text field must not.
    var userScroll by remember { mutableStateOf(false) }

    suspend fun showValue(value: Double, animate: Boolean) {
        val (index, fraction) = PortionRuler.positionOf(value)
        val offset = (fraction * itemWidthPx).roundToInt()
        if (animate) listState.animateScrollToItem(index, offset) else listState.scrollToItem(index, offset)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp),
        contentAlignment = Alignment.Center
    ) {
        val sidePadding = with(density) {
            PortionRuler.sidePadding(maxWidth.toPx(), itemWidthPx).coerceAtLeast(0f).toDp()
        }

        LaunchedEffect(Unit) { showValue(latestValue, animate = false) }

        fun valueUnderMarker(): Double? {
            val info = listState.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
            return PortionRuler.valueNearest(info.visibleItemsInfo.map { it.index to it.offset + it.size / 2 }, center)
        }

        LaunchedEffect(dragged) { if (dragged) userScroll = true }

        // While the finger (or the fling after it) moves the ruler, the value follows every tick.
        LaunchedEffect(userScroll) {
            if (!userScroll) return@LaunchedEffect
            snapshotFlow { valueUnderMarker() }
                .collect { value -> if (value != null && value != latestValue) latestOnChange(value) }
        }

        LaunchedEffect(listState.isScrollInProgress) {
            if (!listState.isScrollInProgress && userScroll) {
                userScroll = false
                val picked = valueUnderMarker() ?: return@LaunchedEffect
                if (picked != latestValue) latestOnChange(picked) else showValue(picked, animate = true)
            }
        }

        LaunchedEffect(currentValue) {
            if (!userScroll && !listState.isScrollInProgress) showValue(currentValue, animate = true)
        }

        LazyRow(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(horizontal = sidePadding),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(PortionRuler.MAX_INDEX + 1) { index ->
                val isMajor = index % PortionRuler.STEPS_PER_SERVING == 0
                val isHalf = index % (PortionRuler.STEPS_PER_SERVING / 2) == 0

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
                            text = (index / PortionRuler.STEPS_PER_SERVING).toString(),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(unbounded = true)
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
                    Color(0xFF00E676),
                    shape = RoundedCornerShape(1.dp)
                )
        )
    }
}
