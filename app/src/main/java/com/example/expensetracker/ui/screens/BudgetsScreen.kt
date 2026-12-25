package com.example.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.R
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.CategoryType
import com.example.expensetracker.ui.components.BudgetEditDialog
import com.example.expensetracker.ui.components.BudgetProgressCard
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val budgets by viewModel.allBudgets.collectAsStateWithLifecycle()
    val budgetStatuses by viewModel.currentMonthBudgetStatuses.collectAsStateWithLifecycle()

    var editingOverall by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }

    val expenseCategories = remember(categories) {
        categories.filter { it.type == CategoryType.EXPENSE || it.type == CategoryType.BOTH }
    }
    val statusByCategoryId = remember(budgetStatuses) {
        budgetStatuses.associateBy { it.budget.categoryId }
    }
    val overallBudget = remember(budgets) { budgets.firstOrNull { it.categoryId == null } }
    val overallStatus = statusByCategoryId[null]

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.title_budgets),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back), tint = colors.textPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "overall_hdr") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Overall Monthly Limit",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Row {
                        if (overallBudget != null) {
                            IconButton(onClick = { viewModel.deleteBudget(overallBudget.id) }) {
                                Icon(Icons.Default.Delete, "Remove", tint = colors.expense)
                            }
                        }
                        TextButton(onClick = { editingOverall = true }) {
                            Icon(if (overallBudget == null) Icons.Default.Add else Icons.Default.Edit, null)
                            Text(if (overallBudget == null) "Set" else "Edit")
                        }
                    }
                }
            }

            if (overallStatus != null) {
                item(key = "overall_card") {
                    BudgetProgressCard(
                        status = overallStatus,
                        currencyCode = prefs.currencyCode,
                        colors = colors,
                        onClick = { editingOverall = true }
                    )
                }
            } else {
                item(key = "overall_empty") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.card)
                    ) {
                        Text(
                            "No overall monthly budget set yet.",
                            color = colors.textSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            item(key = "cat_hdr") {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Category Budgets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            items(expenseCategories, key = { it.id }) { category ->
                val status = statusByCategoryId[category.id]
                val existingBudget = budgets.firstOrNull { it.categoryId == category.id }
                if (status != null && existingBudget != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BudgetProgressCard(
                            status = status,
                            currencyCode = prefs.currencyCode,
                            colors = colors,
                            onClick = { editingCategory = category }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { editingCategory = category }) {
                                Text("Edit")
                            }
                            TextButton(onClick = { viewModel.deleteBudget(existingBudget.id) }) {
                                Text("Remove", color = colors.expense)
                            }
                        }
                    }
                } else {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.card)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                category.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            TextButton(onClick = { editingCategory = category }) {
                                Text("Set Limit")
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingOverall) {
        BudgetEditDialog(
            title = "Overall Monthly Budget",
            initialLimit = overallBudget?.monthlyLimit,
            currencyCode = prefs.currencyCode,
            colors = colors,
            onConfirm = { limit ->
                viewModel.saveBudget(null, limit)
                editingOverall = false
            },
            onDismiss = { editingOverall = false }
        )
    }

    val targetCategory = editingCategory
    if (targetCategory != null) {
        val currentLimit = budgets.firstOrNull { it.categoryId == targetCategory.id }?.monthlyLimit
        BudgetEditDialog(
            title = "${targetCategory.name} Budget",
            initialLimit = currentLimit,
            currencyCode = prefs.currencyCode,
            colors = colors,
            onConfirm = { limit ->
                viewModel.saveBudget(targetCategory.id, limit)
                editingCategory = null
            },
            onDismiss = { editingCategory = null }
        )
    }
}
