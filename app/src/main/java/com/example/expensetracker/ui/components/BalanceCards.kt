package com.example.expensetracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowCircleDown
import androidx.compose.material.icons.filled.ArrowCircleUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.expensetracker.ui.theme.ExpenseTrackerColors
import com.example.expensetracker.ui.theme.parseColor
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.viewmodel.BudgetStatus

@Composable
fun CumulativeTotalCard(
    totalBalance: Double,
    income: Double,
    expenses: Double,
    currencyCode: String,
    periodLabel: String,
    onPeriodToggle: (() -> Unit)? = null,
    colors: ExpenseTrackerColors,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(colors.gradient1, colors.gradient2)
                        )
                    )
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Total Balance",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        if (onPeriodToggle != null) {
                            Text(
                                text = periodLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.2f))
                                    .clickable { onPeriodToggle() }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = CurrencyFormatter.format(totalBalance, currencyCode),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            IncomeExpenseRow(
                income = income,
                expenses = expenses,
                incomeLabel = "Income ($periodLabel)",
                expenseLabel = "Expenses ($periodLabel)",
                currencyCode = currencyCode,
                colors = colors
            )
        }
    }
}

@Composable
fun SummaryCard(
    balance: Double,
    income: Double,
    expense: Double,
    currencyCode: String,
    balanceLabel: String = "Net Balance",
    colors: ExpenseTrackerColors,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(colors.gradient1, colors.gradient2)
                        )
                    )
                    .padding(16.dp)
            ) {
                Column {
                    Text(
                        balanceLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CurrencyFormatter.format(balance, currencyCode),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            IncomeExpenseRow(
                income = income,
                expenses = expense,
                incomeLabel = "Income",
                expenseLabel = "Expenses",
                currencyCode = currencyCode,
                colors = colors
            )
        }
    }
}

@Composable
private fun IncomeExpenseRow(
    income: Double,
    expenses: Double,
    incomeLabel: String,
    expenseLabel: String,
    currencyCode: String,
    colors: ExpenseTrackerColors
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.incomeLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ArrowCircleUp,
                    contentDescription = null,
                    tint = colors.income,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(incomeLabel, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Text(
                text = CurrencyFormatter.format(income, currencyCode, showSign = income > 0),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.income
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(60.dp)
                .background(colors.divider)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.expenseLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ArrowCircleDown,
                    contentDescription = null,
                    tint = colors.expense,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(expenseLabel, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Text(
                text = if (expenses > 0) "-${CurrencyFormatter.format(expenses, currencyCode)}"
                else CurrencyFormatter.format(0.0, currencyCode),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.expense
            )
        }
    }
}

@Composable
fun BudgetProgressCard(
    status: BudgetStatus,
    currencyCode: String,
    colors: ExpenseTrackerColors,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val barColor = when {
        status.ratio >= 1f -> colors.expense
        status.ratio >= 0.8f -> colors.warning
        status.colorHex != null -> parseColor(status.colorHex)
        else -> colors.accent
    }
    val statusText = when {
        status.remaining < 0 -> "Over by ${CurrencyFormatter.format(-status.remaining, currencyCode)}"
        else -> "${CurrencyFormatter.format(status.remaining, currencyCode)} left • ${status.daysRemaining}d left"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = status.categoryName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = "${(status.ratio * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = barColor
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { status.ratio.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = barColor,
                trackColor = colors.divider,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${CurrencyFormatter.format(status.spent, currencyCode)} / ${CurrencyFormatter.format(status.limit, currencyCode)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (status.remaining < 0) colors.expense else colors.textTertiary,
                    fontWeight = if (status.remaining < 0) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}
