package com.quotafit.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Tabs above a pager. Every tab keeps its natural width on one line; when they do not fit, the row
 * scrolls sideways and follows the current page. The soft highlight slides and resizes with the pager.
 */
@Composable
fun QuotaFitSlidingTabs(
    pagerState: PagerState,
    coroutineScope: CoroutineScope,
    titles: List<String>,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scroll = rememberScrollState()
    // Start and width of every tab inside the row, in dp.
    val starts = remember { mutableStateMapOf<Int, Dp>() }
    val widths = remember { mutableStateMapOf<Int, Dp>() }
    val heights = remember { mutableStateMapOf<Int, Dp>() }
    val spacing = 8.dp
    val edge = 16.dp

    val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
    val from = position.toInt().coerceIn(0, titles.lastIndex)
    val to = (from + 1).coerceAtMost(titles.lastIndex)
    val part = (position - from).coerceIn(0f, 1f)
    fun lerp(a: Dp?, b: Dp?): Dp? = if (a == null || b == null) null else a + (b - a) * part
    val indicatorStart = lerp(starts[from], starts[to])
    val indicatorWidth = lerp(widths[from], widths[to])

    // Keep the current tab in view.
    LaunchedEffect(pagerState.currentPage, starts[pagerState.currentPage]) {
        val start = starts[pagerState.currentPage] ?: return@LaunchedEffect
        val width = widths[pagerState.currentPage] ?: return@LaunchedEffect
        with(density) {
            val left = start.roundToPx()
            val right = (start + width + edge * 2).roundToPx()
            if (left < scroll.value) scroll.animateScrollTo(left)
            else if (right > scroll.value + scroll.viewportSize) scroll.animateScrollTo(right - scroll.viewportSize)
        }
    }

    Box(modifier.fillMaxWidth().horizontalScroll(scroll)) {
        Box(Modifier.padding(PaddingValues(horizontal = edge))) {
            if (indicatorStart != null && indicatorWidth != null) {
                Box(
                    Modifier.offset(x = indicatorStart).width(indicatorWidth).height(heights[from] ?: 0.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp))
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                titles.forEachIndexed { index, title ->
                    val selected = pagerState.currentPage == index
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { coroutineScope.launch { pagerState.animateScrollToPage(index) } }
                            .onGloballyPositioned {
                                with(density) {
                                    starts[index] = it.positionInParent().x.toDp()
                                    widths[index] = it.size.width.toDp()
                                    heights[index] = it.size.height.toDp()
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = title,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                    }
                }
            }
        }
    }
}
