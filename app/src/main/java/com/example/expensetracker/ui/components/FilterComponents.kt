package com.example.expensetracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.expensetracker.ui.theme.ExpenseTrackerColors
import com.example.expensetracker.ui.util.DateFilter
import com.example.expensetracker.ui.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateFilterChips(
    selectedFilter: DateFilter,
    customStart: Long,
    customEnd: Long,
    onFilterSelected: (DateFilter) -> Unit,
    onCustomRangeSelected: (Long, Long) -> Unit,
    colors: ExpenseTrackerColors,
    modifier: Modifier = Modifier
) {
    var showRangePicker by remember { mutableStateOf(false) }

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(DateFilter.entries) { filter ->
            val label = when (filter) {
                DateFilter.ALL -> "All Time"
                DateFilter.THIS_WEEK -> "This Week"
                DateFilter.THIS_MONTH -> "This Month"
                DateFilter.THIS_YEAR -> "This Year"
                DateFilter.CUSTOM -> {
                    if (selectedFilter == DateFilter.CUSTOM && customStart > 0L && customEnd < Long.MAX_VALUE) {
                        "${DateUtils.formatDateShort(customStart)} – ${DateUtils.formatDateShort(customEnd)}"
                    } else {
                        "Custom"
                    }
                }
            }
            FilterChip(
                selected = selectedFilter == filter,
                onClick = {
                    if (filter == DateFilter.CUSTOM) showRangePicker = true
                    else onFilterSelected(filter)
                },
                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.accent,
                    selectedLabelColor = Color.White,
                    containerColor = colors.card,
                    labelColor = colors.textSecondary
                ),
                shape = RoundedCornerShape(20.dp)
            )
        }
    }

    if (showRangePicker) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStart.takeIf { it > 0L }
                ?.let { DateUtils.localMillisToUtcDatePickerMillis(it) },
            initialSelectedEndDateMillis = customEnd.takeIf { it < Long.MAX_VALUE }
                ?.let { DateUtils.localMillisToUtcDatePickerMillis(it) }
        )
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    enabled = state.selectedStartDateMillis != null && state.selectedEndDateMillis != null,
                    onClick = {
                        val sUtc = state.selectedStartDateMillis ?: return@TextButton
                        val eUtc = state.selectedEndDateMillis ?: return@TextButton
                        val now = System.currentTimeMillis()
                        val localStart = DateUtils.startOfDay(DateUtils.applyUtcDatePickerMillisToLocal(sUtc, now))
                        val localEnd = DateUtils.endOfDay(DateUtils.applyUtcDatePickerMillisToLocal(eUtc, now))
                        onCustomRangeSelected(localStart, localEnd)
                        showRangePicker = false
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(
                state = state,
                showModeToggle = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    colors: ExpenseTrackerColors,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = colors.textTertiary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textTertiary,
                textAlign = TextAlign.Center
            )
        }
    }
}
