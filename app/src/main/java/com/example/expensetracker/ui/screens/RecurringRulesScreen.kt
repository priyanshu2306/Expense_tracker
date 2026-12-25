package com.example.expensetracker.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.R
import com.example.expensetracker.data.local.RecurringRule
import com.example.expensetracker.ui.components.ConfirmDeleteDialog
import com.example.expensetracker.ui.components.EmptyStateView
import com.example.expensetracker.ui.components.RecurringRuleDialog
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.util.DateUtils
import com.example.expensetracker.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringRulesScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val rules by viewModel.allRecurringRules.collectAsStateWithLifecycle()
    val accounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()

    val accountsById = remember(accounts) { accounts.associateBy { it.id } }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<RecurringRule?>(null) }
    var deletingRule by remember { mutableStateOf<RecurringRule?>(null) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.title_recurring),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back), tint = colors.textPrimary)
                    }
                },
                actions = {
                    if (rules.isNotEmpty()) {
                        TextButton(onClick = { viewModel.processDueRecurringNow() }) {
                            Text("Check Due")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        floatingActionButton = {
            if (accounts.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = colors.accent,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Recurring Rule")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (accounts.isEmpty()) {
                item(key = "no_wallet") {
                    EmptyStateView(
                        icon = Icons.Default.Repeat,
                        title = "Create a wallet first",
                        subtitle = "Recurring rules need a target wallet to post scheduled entries.",
                        colors = colors
                    )
                }
            } else if (rules.isEmpty()) {
                item(key = "empty") {
                    EmptyStateView(
                        icon = Icons.Default.Repeat,
                        title = "No recurring rules yet",
                        subtitle = "Automate rent, subscriptions, or monthly salary with auto-post or reminders.",
                        colors = colors
                    )
                }
            } else {
                items(rules, key = { it.id }) { rule ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingRule = rule },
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        rule.description.ifBlank { if (rule.isIncome) "Recurring Income" else "Recurring Expense" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                    val freqLabel = rule.frequency.lowercase().replaceFirstChar { it.uppercase() }
                                    val walletName = accountsById[rule.accountId]?.name ?: "Wallet"
                                    Text(
                                        "$freqLabel • $walletName • Next: ${DateUtils.formatDateMedium(rule.nextDueDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    Text(
                                        if (rule.autoPost) "Auto-post enabled" else "Reminder mode",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary
                                    )
                                }
                                Text(
                                    text = "${if (rule.isIncome) "+" else "-"}${CurrencyFormatter.format(rule.amount, prefs.currencyCode)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rule.isIncome) colors.income else colors.expense
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = rule.isActive,
                                        onCheckedChange = { viewModel.setRecurringRuleActive(rule.id, it) }
                                    )
                                    Text(
                                        if (rule.isActive) "Active" else "Paused",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                                Row {
                                    IconButton(onClick = { viewModel.postRecurringRuleNow(rule) }) {
                                        Icon(Icons.Default.PlayArrow, "Post now", tint = colors.accent)
                                    }
                                    IconButton(onClick = { deletingRule = rule }) {
                                        Icon(Icons.Default.Delete, "Delete", tint = colors.expense)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        RecurringRuleDialog(
            accounts = accounts,
            categories = categories,
            currencyCode = prefs.currencyCode,
            colors = colors,
            onConfirm = { rule ->
                viewModel.saveRecurringRule(rule)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    val editing = editingRule
    if (editing != null) {
        RecurringRuleDialog(
            existing = editing,
            accounts = accounts,
            categories = categories,
            currencyCode = prefs.currencyCode,
            colors = colors,
            onConfirm = { rule ->
                viewModel.saveRecurringRule(rule)
                editingRule = null
            },
            onDismiss = { editingRule = null }
        )
    }

    val deleting = deletingRule
    if (deleting != null) {
        ConfirmDeleteDialog(
            title = "Delete Recurring Rule?",
            message = "Previously posted transactions will remain in your history.",
            colors = colors,
            onConfirm = {
                viewModel.deleteRecurringRule(deleting.id)
                deletingRule = null
            },
            onDismiss = { deletingRule = null }
        )
    }
}
