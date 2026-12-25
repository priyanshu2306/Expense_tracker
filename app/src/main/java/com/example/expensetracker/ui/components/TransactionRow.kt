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
import androidx.compose.material.icons.filled.ArrowCircleUp
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.ExpenseEntry
import com.example.expensetracker.ui.theme.ExpenseTrackerColors
import com.example.expensetracker.ui.theme.parseColor
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.util.DateUtils
import com.example.expensetracker.ui.util.IconRegistry

@Composable
fun TransactionRow(
    entry: ExpenseEntry,
    category: Category?,
    currencyCode: String,
    colors: ExpenseTrackerColors,
    walletName: String? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTransfer = entry.transferGroupId != null
    val iconColor = when {
        isTransfer -> colors.transfer
        category != null -> parseColor(category.colorHex)
        entry.isIncome -> colors.income
        else -> colors.expense
    }
    val amountColor = when {
        isTransfer -> colors.transfer
        entry.isIncome -> colors.income
        else -> colors.expense
    }
    val title = entry.description.ifBlank {
        when {
            isTransfer && entry.isIncome -> "Transfer In"
            isTransfer -> "Transfer Out"
            entry.isIncome -> category?.name ?: "Income"
            else -> category?.name ?: "Expense"
        }
    }
    val amountPrefix = when {
        isTransfer && entry.isIncome -> "+"
        isTransfer -> "-"
        entry.isIncome -> "+"
        else -> "-"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onEdit() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isTransfer -> Icons.Default.SwapHoriz
                            category != null -> IconRegistry.getCategoryIcon(category.icon)
                            entry.isIncome -> Icons.Default.ArrowCircleUp
                            else -> Icons.Default.Receipt
                        },
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(23.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(12.dp)
                        )
                        val subtitle = buildString {
                            append(DateUtils.formatDateTime(entry.date))
                            if (!walletName.isNullOrBlank()) {
                                append(" • ")
                                append(walletName)
                            }
                            if (!isTransfer && category != null && entry.description.isNotBlank()) {
                                append(" • ")
                                append(category.name)
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$amountPrefix${CurrencyFormatter.format(entry.amount, currencyCode)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
