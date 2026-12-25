package com.example.expensetracker.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.ExpenseEntry
import com.example.expensetracker.ui.theme.ChartColors
import com.example.expensetracker.ui.theme.ExpenseTrackerColors
import com.example.expensetracker.ui.theme.parseColor
import com.example.expensetracker.ui.util.CurrencyFormatter
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class ChartSlice(
    val key: String,
    val label: String,
    val categoryId: Int?,
    val amount: Double,
    val color: Color,
    val startAngle: Float = 0f,
    val sweepAngle: Float = 0f
)

@Composable
fun InteractiveDonutChart(
    entries: List<ExpenseEntry>,
    categories: List<Category>,
    currencyCode: String,
    colors: ExpenseTrackerColors,
    showModeToggle: Boolean = true,
    selectedCategoryId: Int? = null,
    onCategorySelected: ((Int?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showIncome by remember { mutableStateOf(false) }

    val filteredEntries = remember(entries, showIncome) {
        entries.filter { it.transferGroupId == null && it.isIncome == showIncome }
    }
    val categoriesById = remember(categories) { categories.associateBy { it.id } }

    val rawGroups = remember(filteredEntries, categoriesById) {
        filteredEntries
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }
    }

    val total = rawGroups.sumOf { it.second }

    // Group anything beyond top 5 into an "Other" rollup slice so percentages cleanly total 100%
    val slices = remember(rawGroups, total, categoriesById) {
        if (total <= 0.0) emptyList()
        else {
            val top = rawGroups.take(5)
            val tail = rawGroups.drop(5)
            val base = top.mapIndexed { index, (catId, amount) ->
                val cat = catId?.let { categoriesById[it] }
                ChartSlice(
                    key = catId?.toString() ?: "uncat",
                    label = cat?.name ?: "Uncategorized",
                    categoryId = catId,
                    amount = amount,
                    color = cat?.let { parseColor(it.colorHex) } ?: ChartColors[index % ChartColors.size]
                )
            } + if (tail.isNotEmpty()) {
                listOf(
                    ChartSlice(
                        key = "other_rollup",
                        label = "Other (${tail.size})",
                        categoryId = null,
                        amount = tail.sumOf { it.second },
                        color = colors.textTertiary
                    )
                )
            } else emptyList()

            val gapAngle = if (base.size > 1) 2f else 0f
            val available = 360f - gapAngle * base.size
            var cursor = -90f
            base.map { slice ->
                val sweep = ((slice.amount / total) * available).toFloat().coerceAtLeast(0.5f)
                val built = slice.copy(startAngle = cursor, sweepAngle = sweep)
                cursor += sweep + gapAngle
                built
            }
        }
    }

    var selectedSliceKey by remember { mutableStateOf<String?>(null) }
    var animationProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(slices) {
        animationProgress = 0f
        animate(0f, 1f, animationSpec = tween(650, easing = FastOutSlowInEasing)) { value, _ ->
            animationProgress = value
        }
    }

    val strokeWidthPx = with(LocalDensity.current) { 20.dp.toPx() }
    val selectedStrokeWidthPx = with(LocalDensity.current) { 26.dp.toPx() }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (showIncome) "Income Breakdown" else "Spending Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                if (showModeToggle) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.background)
                            .padding(2.dp)
                    ) {
                        TogglePill(
                            text = "Expense",
                            selected = !showIncome,
                            selectedColor = colors.expense,
                            unselectedColor = colors.textSecondary,
                            onClick = {
                                showIncome = false
                                selectedSliceKey = null
                            }
                        )
                        TogglePill(
                            text = "Income",
                            selected = showIncome,
                            selectedColor = colors.income,
                            unselectedColor = colors.textSecondary,
                            onClick = {
                                showIncome = true
                                selectedSliceKey = null
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (slices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (showIncome) "No income recorded for this period" else "No expenses recorded for this period",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTertiary
                    )
                }
            } else {
                val activeSlice = slices.firstOrNull {
                    it.key == selectedSliceKey || (selectedCategoryId != null && it.categoryId == selectedCategoryId)
                }

                Box(
                    modifier = Modifier.size(190.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(190.dp)
                            .pointerInput(slices) {
                                detectTapGestures { offset ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = offset.x - cx
                                    val dy = offset.y - cy
                                    val distance = hypot(dx, dy)
                                    val outer = minOf(cx, cy)
                                    val inner = outer - selectedStrokeWidthPx * 1.4f
                                    if (distance in inner..outer) {
                                        val rawAngle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                        val normalized = if (rawAngle < -90f) rawAngle + 360f else rawAngle
                                        val tapped = slices.firstOrNull {
                                            normalized >= it.startAngle && normalized <= (it.startAngle + it.sweepAngle)
                                        }
                                        val newKey = if (tapped?.key == selectedSliceKey) null else tapped?.key
                                        selectedSliceKey = newKey
                                        if (tapped != null && tapped.key != "other_rollup") {
                                            onCategorySelected?.invoke(if (newKey == null) null else tapped.categoryId)
                                        } else {
                                            onCategorySelected?.invoke(null)
                                        }
                                    }
                                }
                            }
                    ) {
                        slices.forEach { slice ->
                            val isActive = activeSlice?.key == slice.key
                            val alpha = if (activeSlice == null || isActive) 1f else 0.35f
                            drawArc(
                                color = slice.color.copy(alpha = alpha),
                                startAngle = slice.startAngle,
                                sweepAngle = slice.sweepAngle * animationProgress,
                                useCenter = false,
                                style = Stroke(
                                    width = if (isActive) selectedStrokeWidthPx else strokeWidthPx,
                                    cap = StrokeCap.Butt
                                )
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = activeSlice?.label ?: "Total",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        Text(
                            text = CurrencyFormatter.format(
                                (activeSlice?.amount ?: total) * animationProgress,
                                currencyCode
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                slices.forEach { slice ->
                    val percentage = ((slice.amount / total) * 100).roundToInt()
                    val isActive = activeSlice?.key == slice.key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isActive) slice.color.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable {
                                val nextKey = if (selectedSliceKey == slice.key) null else slice.key
                                selectedSliceKey = nextKey
                                if (slice.key != "other_rollup") {
                                    onCategorySelected?.invoke(if (nextKey == null) null else slice.categoryId)
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(slice.color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = slice.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isActive) colors.textPrimary else colors.textSecondary,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${CurrencyFormatter.format(slice.amount, currencyCode)} ($percentage%)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TogglePill(
    text: String,
    selected: Boolean,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) selectedColor else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Color.White else unselectedColor
        )
    }
}
