package com.example.expensetracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.R
import com.example.expensetracker.data.local.AccountGroup
import com.example.expensetracker.data.preferences.ThemeMode
import com.example.expensetracker.ui.components.AccountGroupDialog
import com.example.expensetracker.ui.components.BudgetProgressCard
import com.example.expensetracker.ui.components.CumulativeTotalCard
import com.example.expensetracker.ui.components.EmptyStateView
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.theme.ExpenseTrackerColors
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.util.DateFilter
import com.example.expensetracker.ui.util.DateUtils
import com.example.expensetracker.ui.util.IconRegistry
import com.example.expensetracker.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenGroup: (Int) -> Unit,
    onOpenBudgets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val accountGroups by viewModel.allAccountGroups.collectAsStateWithLifecycle()
    val allEntries by viewModel.allEntries.collectAsStateWithLifecycle()
    val totalBalance by viewModel.totalBalance.collectAsStateWithLifecycle()
    val allTimeIncome by viewModel.totalIncome.collectAsStateWithLifecycle()
    val allTimeExpenses by viewModel.totalExpenses.collectAsStateWithLifecycle()
    val budgetStatuses by viewModel.currentMonthBudgetStatuses.collectAsStateWithLifecycle()
    val dueReminders by viewModel.dueReminderRules.collectAsStateWithLifecycle()

    var showMonthOnly by remember { mutableStateOf(true) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }

    val (displayIncome, displayExpenses, periodLabel) = remember(
        showMonthOnly,
        allEntries,
        allTimeIncome,
        allTimeExpenses
    ) {
        if (showMonthOnly) {
            val (start, end) = DateUtils.getDateRange(DateFilter.THIS_MONTH, 0L, Long.MAX_VALUE)
            val monthEntries = allEntries.filter { it.transferGroupId == null && it.date in start..end }
            Triple(
                monthEntries.filter { it.isIncome }.sumOf { it.amount },
                monthEntries.filter { !it.isIncome }.sumOf { it.amount },
                "This Month"
            )
        } else {
            Triple(allTimeIncome, allTimeExpenses, "All Time")
        }
    }

    val overallBudget = budgetStatuses.firstOrNull { it.budget.categoryId == null }

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(listOf(colors.gradient1, colors.gradient2))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.title_my_accounts),
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    val effectiveThemeMode = when (prefs.themeMode) {
                        ThemeMode.SYSTEM -> if (colors.isDark) ThemeMode.DARK else ThemeMode.LIGHT
                        else -> prefs.themeMode
                    }
                    val themeIcon = when (effectiveThemeMode) {
                        ThemeMode.LIGHT -> Icons.Default.LightMode
                        ThemeMode.DARK -> Icons.Default.DarkMode
                        ThemeMode.AMOLED -> Icons.Default.Contrast
                        ThemeMode.SYSTEM -> Icons.Default.LightMode
                    }
                    val themeDescription = when (effectiveThemeMode) {
                        ThemeMode.LIGHT -> "Theme: Light. Tap for Dark"
                        ThemeMode.DARK -> "Theme: Dark. Tap for AMOLED"
                        ThemeMode.AMOLED -> "Theme: AMOLED. Tap for Light"
                        ThemeMode.SYSTEM -> "Cycle Theme"
                    }
                    IconButton(onClick = { viewModel.cycleThemeMode(colors.isDark) }) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (effectiveThemeMode == ThemeMode.AMOLED) {
                                        Color.Black
                                    } else {
                                        colors.accentLight
                                    }
                                )
                                .then(
                                    if (effectiveThemeMode == ThemeMode.AMOLED) {
                                        Modifier.border(1.25.dp, colors.accent, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = themeDescription,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = colors.background)
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "overview") {
                CumulativeTotalCard(
                    totalBalance = totalBalance,
                    income = displayIncome,
                    expenses = displayExpenses,
                    currencyCode = prefs.currencyCode,
                    periodLabel = periodLabel,
                    onPeriodToggle = { showMonthOnly = !showMonthOnly },
                    colors = colors
                )
            }

            if (dueReminders.isNotEmpty()) {
                items(dueReminders, key = { "rem_${it.id}" }) { rule ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.warningLight)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    rule.description.ifBlank { "Scheduled transaction" },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    "Due ${DateUtils.formatDateShort(rule.nextDueDate)} • ${CurrencyFormatter.format(rule.amount, prefs.currencyCode)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            TextButton(onClick = { viewModel.dismissReminderRule(rule.id) }) {
                                Text("Later", color = colors.textSecondary)
                            }
                            TextButton(onClick = { viewModel.postRecurringRuleNow(rule) }) {
                                Text("Post", color = colors.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (overallBudget != null) {
                item(key = "overall_budget") {
                    BudgetProgressCard(
                        status = overallBudget,
                        currencyCode = prefs.currencyCode,
                        colors = colors,
                        onClick = onOpenBudgets
                    )
                }
            }

            item(key = "accounts_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Accounts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    TextButton(onClick = { showCreateGroupDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Account", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (accountGroups.isEmpty()) {
                item(key = "empty_accounts") {
                    EmptyStateView(
                        icon = Icons.Default.Folder,
                        title = "No accounts yet",
                        subtitle = "Tap \"New Account\" to create a folder (e.g. Personal, Business), then add wallets inside it.",
                        colors = colors
                    )
                }
            } else {
                items(accountGroups, key = { it.id }) { group ->
                    AccountGroupCard(
                        group = group,
                        viewModel = viewModel,
                        currencyCode = prefs.currencyCode,
                        colors = colors,
                        onClick = { onOpenGroup(group.id) }
                    )
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        AccountGroupDialog(
            colors = colors,
            onConfirm = { name, icon ->
                viewModel.addAccountGroup(name, icon)
                showCreateGroupDialog = false
            },
            onDismiss = { showCreateGroupDialog = false }
        )
    }
}

@Composable
private fun AccountGroupCard(
    group: AccountGroup,
    viewModel: MainViewModel,
    currencyCode: String,
    colors: ExpenseTrackerColors,
    onClick: () -> Unit
) {
    val balanceFlow = remember(group.id) { viewModel.getGroupTotalBalance(group.id) }
    val incomeFlow = remember(group.id) { viewModel.getGroupTotalIncome(group.id) }
    val expensesFlow = remember(group.id) { viewModel.getGroupTotalExpenses(group.id) }

    val groupBalance by balanceFlow.collectAsStateWithLifecycle(initialValue = 0.0)
    val groupIncome by incomeFlow.collectAsStateWithLifecycle(initialValue = 0.0)
    val groupExpenses by expensesFlow.collectAsStateWithLifecycle(initialValue = 0.0)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(colors.gradient1, colors.gradient2))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            IconRegistry.getCategoryIcon(group.icon),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            group.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            "Tap to view wallets",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CurrencyFormatter.format(groupBalance, currencyCode),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (groupBalance >= 0) colors.income else colors.expense
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SmallMetricDot(
                    text = CurrencyFormatter.format(groupIncome, currencyCode, showSign = groupIncome > 0),
                    dotColor = colors.income
                )
                SmallMetricDot(
                    text = if (groupExpenses > 0) "-${CurrencyFormatter.format(groupExpenses, currencyCode)}"
                    else CurrencyFormatter.format(0.0, currencyCode),
                    dotColor = colors.expense
                )
            }
        }
    }
}

@Composable
private fun SmallMetricDot(text: String, dotColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = dotColor
        )
    }
}
