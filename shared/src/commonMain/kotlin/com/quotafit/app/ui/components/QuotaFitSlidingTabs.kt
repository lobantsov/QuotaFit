package com.quotafit.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun QuotaFitSlidingTabs(
    pagerState: PagerState,
    coroutineScope: CoroutineScope,
    titles: List<String>,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var tab0Width by remember { mutableStateOf(0.dp) }
    var tab1Width by remember { mutableStateOf(0.dp) }
    var tabHeight by remember { mutableStateOf(0.dp) }
    val spacing = 8.dp

    val page = pagerState.currentPage
    val fraction by remember {
        derivedStateOf { pagerState.currentPageOffsetFraction }
    }
    val targetPage = if (fraction > 0) (page + 1).coerceAtMost(titles.lastIndex) else (page - 1).coerceAtLeast(0)

    val currentWidth = if (page == 0) tab0Width else tab1Width
    val targetWidth = if (targetPage == 0) tab0Width else tab1Width
    val indicatorWidth = currentWidth + (targetWidth - currentWidth) * abs(fraction)

    val currentOffset = if (page == 0) 0.dp else (tab0Width + spacing)
    val targetOffset = if (targetPage == 0) 0.dp else (tab0Width + spacing)
    val indicatorOffset = currentOffset + (targetOffset - currentOffset) * abs(fraction)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        if (tab0Width > 0.dp && tab1Width > 0.dp) {
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(indicatorWidth)
                    .height(tabHeight)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp))
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
            titles.forEachIndexed { index, title ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { coroutineScope.launch { pagerState.animateScrollToPage(index) } }
                        .onGloballyPositioned {
                            val width = with(density) { it.size.width.toDp() }
                            val height = with(density) { it.size.height.toDp() }
                            if (index == 0 && tab0Width != width) tab0Width = width
                            if (index == 1 && tab1Width != width) tab1Width = width
                            if (tabHeight != height) tabHeight = height
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = title,
                        color = if (pagerState.currentPage == index) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (pagerState.currentPage == index) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}