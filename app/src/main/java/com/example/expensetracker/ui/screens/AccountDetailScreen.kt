package com.example.expensetracker.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.example.expensetracker.data.local.Account
import com.example.expensetracker.ui.components.AccountGroupDialog
import com.example.expensetracker.ui.components.ConfirmDeleteDialog
import com.example.expensetracker.ui.components.EmptyStateView
import com.example.expensetracker.ui.components.SummaryCard
import com.example.expensetracker.ui.components.WalletDialog
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.theme.ExpenseTrackerColors
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.util.IconRegistry
import com.example.expensetracker.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    groupId: Int,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenWallet: (Int) -> Unit
) {
    val colors = ExpenseTheme.colors
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()

    val groupFlow = remember(groupId) { viewModel.getAccountGroupById(groupId) }
    val accountsFlow = remember(groupId) { viewModel.getAccountsForGroup(groupId) }
    val balanceFlow = remember(groupId) { viewModel.getGroupTotalBalance(groupId) }
    val incomeFlow = remember(groupId) { viewModel.getGroupTotalIncome(groupId) }
    val expensesFlow = remember(groupId) { viewModel.getGroupTotalExpenses(groupId) }

    val group by groupFlow.collectAsStateWithLifecycle(initialValue = null)
    val accounts by accountsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val groupBalance by balanceFlow.collectAsStateWithLifecycle(initialValue = 0.0)
    val groupIncome by incomeFlow.collectAsStateWithLifecycle(initialValue = 0.0)
    val groupExpenses by expensesFlow.collectAsStateWithLifecycle(initialValue = 0.0)

    var showCreateWalletDialog by remember { mutableStateOf(false) }
    var showEditGroupDialog by remember { mutableStateOf(false) }
    var showDeleteGroupDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        group?.name ?: "Account",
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
                    if (group != null) {
                        IconButton(onClick = { showEditGroupDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Account", tint = colors.textSecondary)
                        }
                    }
                    IconButton(onClick = { showDeleteGroupDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Account", tint = colors.expense)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateWalletDialog = true },
                containerColor = colors.accent,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Wallet")
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "group_summary") {
                SummaryCard(
                    balance = groupBalance,
                    income = groupIncome,
                    expense = groupExpenses,
                    currencyCode = prefs.currencyCode,
                    balanceLabel = "Total Wallet Balance",
                    colors = colors
                )
            }

            item(key = "wallets_header") {
                Text(
                    "Wallets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (accounts.isEmpty()) {
                item(key = "wallets_empty") {
                    EmptyStateView(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = "No wallets yet",
                        subtitle = "Tap + to add a wallet (Bank, Cash, Card) to this account.",
                        colors = colors
                    )
                }
            } else {
                items(accounts, key = { it.id }) { account ->
                    WalletCard(
                        account = account,
                        currencyCode = prefs.currencyCode,
                        colors = colors,
                        onClick = { onOpenWallet(account.id) }
                    )
                }
            }
        }
    }

    if (showCreateWalletDialog) {
        WalletDialog(
            currencyCode = prefs.currencyCode,
            colors = colors,
            onConfirm = { name, icon, openingBalance ->
                viewModel.addAccount(name, groupId, icon, openingBalance)
                showCreateWalletDialog = false
            },
            onDismiss = { showCreateWalletDialog = false }
        )
    }

    val currentGroup = group
    if (showEditGroupDialog && currentGroup != null) {
        AccountGroupDialog(
            existing = currentGroup,
            colors = colors,
            onConfirm = { name, icon ->
                viewModel.updateAccountGroup(currentGroup.id, name, icon)
                showEditGroupDialog = false
            },
            onDismiss = { showEditGroupDialog = false }
        )
    }

    if (showDeleteGroupDialog) {
        ConfirmDeleteDialog(
            title = "Delete Account?",
            message = "This will permanently delete this account and all of its wallets and transactions. Surviving partner transfers in other accounts will be kept.",
            colors = colors,
            onConfirm = {
                viewModel.deleteAccountGroup(groupId)
                showDeleteGroupDialog = false
                onBack()
            },
            onDismiss = { showDeleteGroupDialog = false }
        )
    }
}

@Composable
private fun WalletCard(
    account: Account,
    currencyCode: String,
    colors: ExpenseTrackerColors,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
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
                        IconRegistry.getWalletIcon(account.icon),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        account.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (account.totalAmount >= 0) colors.income else colors.expense)
                        )
                        Text(
                            if (account.openingBalance != 0.0) {
                                "Opening ${CurrencyFormatter.format(account.openingBalance, currencyCode)}"
                            } else {
                                "Balance"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyFormatter.format(account.totalAmount, currencyCode),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (account.totalAmount >= 0) colors.income else colors.expense
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
