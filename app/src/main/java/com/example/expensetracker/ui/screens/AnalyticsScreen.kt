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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.expensetracker.ui.components.BudgetProgressCard
import com.example.expensetracker.ui.components.DateFilterChips
import com.example.expensetracker.ui.components.EmptyStateView
import com.example.expensetracker.ui.components.InteractiveDonutChart
import com.example.expensetracker.ui.components.MonthlyBarChartCard
import com.example.expensetracker.ui.components.SummaryCard
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.util.DateFilter
import com.example.expensetracker.ui.viewmodel.FinanceCalculations
import com.example.expensetracker.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    viewModel: MainViewModel,
    onOpenBudgets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val allEntries by viewModel.allEntries.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val allGroups by viewModel.allAccountGroups.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val budgetStatuses by viewModel.currentMonthBudgetStatuses.collectAsStateWithLifecycle()

    var dateFilter by remember { mutableStateOf(DateFilter.THIS_MONTH) }
    var customStart by remember { mutableLongStateOf(0L) }
    var customEnd by remember { mutableLongStateOf(Long.MAX_VALUE) }
    var selectedGroupId by remember { mutableStateOf<Int?>(null) }

    val categoriesById = remember(allCategories) { allCategories.associateBy { it.id } }
    val groupAccountIds = remember(selectedGroupId, allAccounts) {
        selectedGroupId?.let { gid -> allAccounts.filter { it.accountGroupId == gid }.map { it.id }.toSet() }
    }

    val periodEntries = remember(
        allEntries, categoriesById, prefs.currencyCode, dateFilter, customStart, customEnd, groupAccountIds
    ) {
        FinanceCalculations.filterEntries(
            entries = allEntries,
            categoriesById = categoriesById,
            currencyCode = prefs.currencyCode,
            dateFilter = dateFilter,
            customStart = customStart,
            customEnd = customEnd,
            accountIdsInGroup = groupAccountIds
        ).filter { it.transferGroupId == null }
    }

    val income = remember(periodEntries) { periodEntries.filter { it.isIncome }.sumOf { it.amount } }
    val expense = remember(periodEntries) { periodEntries.filter { !it.isIncome }.sumOf { it.amount } }
    val savingsRate = if (income > 0.0) (((income - expense) / income) * 100).roundToInt() else null

    val trendPoints = remember(allEntries, groupAccountIds) {
        val scoped = if (groupAccountIds == null) allEntries else allEntries.filter { it.accountId in groupAccountIds }
        FinanceCalculations.computeMonthlyTrends(scoped, monthCount = 6)
    }

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.title_analytics),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "date_chips") {
                DateFilterChips(
                    selectedFilter = dateFilter,
                    customStart = customStart,
                    customEnd = customEnd,
                    onFilterSelected = { dateFilter = it },
                    onCustomRangeSelected = { s, e ->
                        customStart = s
                        customEnd = e
                        dateFilter = DateFilter.CUSTOM
                    },
                    colors = colors
                )
            }

            if (allGroups.size > 1) {
                item(key = "group_filter") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedGroupId == null,
                                onClick = { selectedGroupId = null },
                                label = { Text("All Accounts") }
                            )
                        }
                        items(allGroups, key = { "ag_${it.id}" }) { group ->
                            FilterChip(
                                selected = selectedGroupId == group.id,
                                onClick = { selectedGroupId = if (selectedGroupId == group.id) null else group.id },
                                label = { Text(group.name) }
                            )
                        }
                    }
                }
            }

            item(key = "summary") {
                SummaryCard(
                    balance = income - expense,
                    income = income,
                    expense = expense,
                    currencyCode = prefs.currencyCode,
                    balanceLabel = "Net Savings",
                    colors = colors
                )
            }

            if (savingsRate != null) {
                item(key = "savings_rate") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.card),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Savings Rate", style = MaterialTheme.typography.titleSmall, color = colors.textSecondary)
                                Text(
                                    "Saved ${CurrencyFormatter.format(income - expense, prefs.currencyCode)} this period",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary
                                )
                            }
                            Text(
                                text = "$savingsRate%",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (savingsRate >= 0) colors.income else colors.expense
                            )
                        }
                    }
                }
            }

            if (allEntries.isEmpty()) {
                item(key = "empty") {
                    EmptyStateView(
                        icon = Icons.Default.BarChart,
                        title = "No analytics yet",
                        subtitle = "Add a few transactions to see charts, category breakdowns, and monthly trends.",
                        colors = colors
                    )
                }
            } else {
                item(key = "donut") {
                    InteractiveDonutChart(
                        entries = periodEntries,
                        categories = allCategories,
                        currencyCode = prefs.currencyCode,
                        colors = colors,
                        showModeToggle = true
                    )
                }

                item(key = "monthly_trends") {
                    MonthlyBarChartCard(
                        points = trendPoints,
                        currencyCode = prefs.currencyCode,
                        colors = colors
                    )
                }
            }

            item(key = "budgets_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Monthly Budgets",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    TextButton(onClick = onOpenBudgets) {
                        Text(if (budgetStatuses.isEmpty()) "Set Up" else "Manage")
                    }
                }
            }

            if (budgetStatuses.isNotEmpty()) {
                items(budgetStatuses, key = { "bud_${it.budget.id}" }) { status ->
                    BudgetProgressCard(
                        status = status,
                        currencyCode = prefs.currencyCode,
                        colors = colors,
                        onClick = onOpenBudgets
                    )
                }
            } else {
                item(key = "no_budgets") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.card)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Track spending limits",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Set an overall or per-category monthly budget to get early warnings at 80%.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
