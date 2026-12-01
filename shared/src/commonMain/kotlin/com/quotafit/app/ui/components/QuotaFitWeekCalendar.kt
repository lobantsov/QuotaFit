package com.quotafit.app.ui.components

import com.quotafit.shared.resources.*

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quotafit.app.ui.format.DateFormatting
import com.quotafit.app.utils.DateUtils
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuotaFitWeekCalendar(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialPage = 10000
    val pagerState = rememberPagerState(initialPage = initialPage) { 10001 }

    val today = remember { DateUtils.today() }

    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 0.dp),
        pageSize = PageSize.Fixed(56.dp), // Adjust width to fit approximately 7 days on screen
        beyondViewportPageCount = 10,
        pageSpacing = 8.dp
    ) { page ->
        val dateOffset = page - initialPage
        val dateForDay = today.plus(dateOffset, DateTimeUnit.DAY)
        
        val isSelected = dateForDay == selectedDate
        val isToday = dateForDay == today
        
        val dateString = DateFormatting.dayMonthNumeric(dateForDay)
        val dayLabel = when (dateForDay.dayOfWeek.isoDayNumber) {
            1 -> stringResource(Res.string.day_mon)
            2 -> stringResource(Res.string.day_tue)
            3 -> stringResource(Res.string.day_wed)
            4 -> stringResource(Res.string.day_thu)
            5 -> stringResource(Res.string.day_fri)
            6 -> stringResource(Res.string.day_sat)
            else -> stringResource(Res.string.day_sun)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.width(56.dp)
        ) {
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
                    .clickable { onDateSelected(dateForDay) }
            ) {
                Text(
                    text = dateString,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
