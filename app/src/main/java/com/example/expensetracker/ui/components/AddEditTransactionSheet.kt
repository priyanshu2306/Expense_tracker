package com.example.expensetracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.expensetracker.data.local.Account
import com.example.expensetracker.data.local.AccountGroup
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.CategoryType
import com.example.expensetracker.data.local.ExpenseEntry
import com.example.expensetracker.ui.theme.ExpenseTrackerColors
import com.example.expensetracker.ui.theme.parseColor
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.util.DateUtils
import com.example.expensetracker.ui.util.IconRegistry
import java.util.Calendar

private enum class EntryMode {
    EXPENSE, INCOME, TRANSFER
}

object WalletSelectionHelper {
    /**
     * Scopes wallets for Expense/Income entries to the given account group when available,
     * falling back safely to [accounts] if the group has no matching wallets loaded.
     */
    fun scopedEntryAccounts(accounts: List<Account>, scopedGroupId: Int?): List<Account> {
        if (scopedGroupId == null) return accounts
        val inGroup = accounts.filter { it.accountGroupId == scopedGroupId }
        return inGroup.ifEmpty { accounts }
    }

    /**
     * Formats a wallet chip label, appending the parent account group name when needed
     * to distinguish wallets across multiple account groups or duplicate wallet names.
     */
    fun formatWalletChipLabel(
        account: Account,
        accountsInList: List<Account>,
        groupsById: Map<Int, AccountGroup>,
        alwaysShowGroupWhenMultiple: Boolean = false
    ): String {
        val groupName = groupsById[account.accountGroupId]?.name?.takeIf { it.isNotBlank() }
            ?: return account.name
        val distinctGroupCount = accountsInList.map { it.accountGroupId }.distinct().size
        val hasDuplicateName = accountsInList.count { it.name.equals(account.name, ignoreCase = true) } > 1
        return if (hasDuplicateName || (alwaysShowGroupWhenMultiple && distinctGroupCount > 1)) {
            "${account.name} ($groupName)"
        } else {
            account.name
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    accounts: List<Account>,
    categories: List<Category>,
    currencyCode: String,
    colors: ExpenseTrackerColors,
    accountGroups: List<AccountGroup> = emptyList(),
    entryScopedGroupId: Int? = null,
    initialAccountId: Int? = null,
    existingEntry: ExpenseEntry? = null,
    onAddEntry: (accountId: Int, amount: Double, description: String, categoryId: Int?, isIncome: Boolean, date: Long) -> Unit,
    onAddTransfer: (fromAccountId: Int, toAccountId: Int, amount: Double, description: String, date: Long) -> Unit,
    onUpdateEntry: (entry: ExpenseEntry, accountId: Int, amount: Double, description: String, categoryId: Int?, isIncome: Boolean, date: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditMode = existingEntry != null
    val isEditingTransfer = existingEntry?.transferGroupId != null

    var mode by remember {
        mutableStateOf(
            when {
                isEditingTransfer -> EntryMode.TRANSFER
                existingEntry?.isIncome == true -> EntryMode.INCOME
                else -> EntryMode.EXPENSE
            }
        )
    }

    val groupsById = remember(accountGroups) { accountGroups.associateBy { it.id } }
    val entryAccounts = remember(accounts, entryScopedGroupId) {
        WalletSelectionHelper.scopedEntryAccounts(accounts, entryScopedGroupId)
    }

    val defaultFromId = remember(accounts, entryAccounts, initialAccountId, existingEntry) {
        val preferred = existingEntry?.accountId ?: initialAccountId
        preferred?.takeIf { id -> entryAccounts.any { it.id == id } }
            ?: entryAccounts.firstOrNull()?.id
            ?: accounts.firstOrNull()?.id
    }
    var selectedAccountId by remember { mutableStateOf(defaultFromId) }
    var targetAccountId by remember {
        mutableStateOf(accounts.firstOrNull { it.id != defaultFromId }?.id)
    }

    val displayedFromAccounts = if (mode == EntryMode.TRANSFER) accounts else entryAccounts
    val effectiveFromAccountId = if (mode == EntryMode.TRANSFER) {
        selectedAccountId?.takeIf { id -> accounts.any { it.id == id } } ?: defaultFromId
    } else {
        selectedAccountId?.takeIf { id -> entryAccounts.any { it.id == id } } ?: defaultFromId
    }

    var amount by remember { mutableStateOf(existingEntry?.let { CurrencyFormatter.formatForInput(it.amount) } ?: "") }
    var description by remember { mutableStateOf(existingEntry?.description ?: "") }
    var selectedCategoryId by remember { mutableStateOf(existingEntry?.categoryId) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var walletError by remember { mutableStateOf<String?>(null) }

    var selectedDate by remember { mutableLongStateOf(existingEntry?.date ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val availableCategories = remember(categories, mode) {
        when (mode) {
            EntryMode.EXPENSE -> categories.filter { it.type == CategoryType.EXPENSE || it.type == CategoryType.BOTH }
            EntryMode.INCOME -> categories.filter { it.type == CategoryType.INCOME || it.type == CategoryType.BOTH }
            EntryMode.TRANSFER -> emptyList()
        }
    }

    val currencySymbol = CurrencyFormatter.symbolFor(currencyCode)
    val accentForMode = when (mode) {
        EntryMode.EXPENSE -> colors.expense
        EntryMode.INCOME -> colors.income
        EntryMode.TRANSFER -> colors.transfer
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .imePadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    isEditingTransfer -> "Edit Transfer"
                    isEditMode -> "Edit Transaction"
                    else -> "Add Transaction"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, "Close", tint = colors.textSecondary)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!isEditingTransfer) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.background)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ModeToggleButton(
                    label = "Expense",
                    icon = Icons.Default.TrendingDown,
                    selected = mode == EntryMode.EXPENSE,
                    activeColor = colors.expense,
                    inactiveColor = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        mode = EntryMode.EXPENSE
                        if (entryAccounts.none { it.id == selectedAccountId }) {
                            selectedAccountId = defaultFromId
                        }
                        selectedCategoryId = null
                        walletError = null
                    }
                )
                ModeToggleButton(
                    label = "Income",
                    icon = Icons.Default.TrendingUp,
                    selected = mode == EntryMode.INCOME,
                    activeColor = colors.income,
                    inactiveColor = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        mode = EntryMode.INCOME
                        if (entryAccounts.none { it.id == selectedAccountId }) {
                            selectedAccountId = defaultFromId
                        }
                        selectedCategoryId = null
                        walletError = null
                    }
                )
                if (!isEditMode && accounts.size >= 2) {
                    ModeToggleButton(
                        label = "Transfer",
                        icon = Icons.Default.SwapHoriz,
                        selected = mode == EntryMode.TRANSFER,
                        activeColor = colors.transfer,
                        inactiveColor = colors.textSecondary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            mode = EntryMode.TRANSFER
                            selectedCategoryId = null
                            if (targetAccountId == null || targetAccountId == effectiveFromAccountId) {
                                targetAccountId = accounts.firstOrNull { it.id != effectiveFromAccountId }?.id
                            }
                            walletError = null
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Wallet Picker(s)
        if (!isEditingTransfer && displayedFromAccounts.isNotEmpty()) {
            val scopedGroupLabel = if (mode != EntryMode.TRANSFER && entryScopedGroupId != null) {
                groupsById[entryScopedGroupId]?.name?.takeIf { it.isNotBlank() }
            } else {
                null
            }
            Text(
                text = when {
                    mode == EntryMode.TRANSFER -> "From Wallet"
                    scopedGroupLabel != null -> "Wallet ($scopedGroupLabel)"
                    else -> "Wallet"
                },
                style = MaterialTheme.typography.titleSmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(displayedFromAccounts, key = { it.id }) { account ->
                    val selected = effectiveFromAccountId == account.id
                    val chipLabel = WalletSelectionHelper.formatWalletChipLabel(
                        account = account,
                        accountsInList = displayedFromAccounts,
                        groupsById = groupsById,
                        alwaysShowGroupWhenMultiple = mode == EntryMode.TRANSFER
                    )
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedAccountId = account.id
                            if (mode == EntryMode.TRANSFER && targetAccountId == account.id) {
                                targetAccountId = accounts.firstOrNull { it.id != account.id }?.id
                            }
                            walletError = null
                        },
                        leadingIcon = {
                            Icon(
                                IconRegistry.getWalletIcon(account.icon),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(chipLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentForMode,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = colors.background,
                            labelColor = colors.textSecondary
                        )
                    )
                }
            }

            if (mode == EntryMode.TRANSFER) {
                val targetAccounts = accounts.filter { it.id != effectiveFromAccountId }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "To Wallet",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(targetAccounts, key = { "to_${it.id}" }) { account ->
                        val selected = targetAccountId == account.id
                        val chipLabel = WalletSelectionHelper.formatWalletChipLabel(
                            account = account,
                            accountsInList = accounts,
                            groupsById = groupsById,
                            alwaysShowGroupWhenMultiple = true
                        )
                        FilterChip(
                            selected = selected,
                            onClick = {
                                targetAccountId = account.id
                                walletError = null
                            },
                            leadingIcon = {
                                Icon(
                                    IconRegistry.getWalletIcon(account.icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(chipLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.transfer,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = colors.background,
                                labelColor = colors.textSecondary
                            )
                        )
                    }
                }
            }

            if (walletError != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(walletError!!, color = colors.expense, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Amount Input
        OutlinedTextField(
            value = amount,
            onValueChange = { newValue ->
                if (newValue.isEmpty() || newValue.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                    amount = newValue
                    amountError = null
                }
            },
            label = { Text("Amount") },
            placeholder = { Text("0.00") },
            leadingIcon = {
                Text(
                    currencySymbol,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentForMode
                )
            },
            singleLine = true,
            isError = amountError != null,
            supportingText = amountError?.let { { Text(it, color = colors.expense) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentForMode,
                focusedLabelColor = accentForMode,
                cursorColor = accentForMode,
                errorBorderColor = colors.expense
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = description,
            onValueChange = { if (it.length <= 120) description = it },
            label = { Text(if (mode == EntryMode.TRANSFER) "Note (optional)" else "Description (optional)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                focusedLabelColor = colors.accent,
                cursorColor = colors.accent
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text("Date & Time", style = MaterialTheme.typography.titleSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.background)
                .clickable { showDatePicker = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarMonth, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(DateUtils.formatDateMedium(selectedDate), color = colors.textPrimary)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showTimePicker = true }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.Schedule, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(DateUtils.formatTime(selectedDate), color = colors.textPrimary)
            }
        }

        if (mode != EntryMode.TRANSFER && availableCategories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (mode == EntryMode.INCOME) "Income Category" else "Category",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableCategories, key = { it.id }) { category ->
                    val isSelected = selectedCategoryId == category.id
                    val categoryColor = parseColor(category.colorHex)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) categoryColor.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable { selectedCategoryId = if (isSelected) null else category.id }
                            .padding(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(categoryColor.copy(alpha = if (isSelected) 1f else 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                IconRegistry.getCategoryIcon(category.icon),
                                contentDescription = null,
                                tint = if (isSelected) Color.White else categoryColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) categoryColor else colors.textSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                val amountValue = amount.toDoubleOrNull()
                val fromId = effectiveFromAccountId
                when {
                    amountValue == null || amountValue <= 0.0 -> {
                        amountError = "Please enter a valid amount greater than 0"
                    }
                    amountValue > 100_000_000.0 -> {
                        amountError = "Amount cannot exceed ${CurrencyFormatter.format(100_000_000.0, currencyCode)}"
                    }
                    fromId == null -> {
                        walletError = "Create a wallet first before adding transactions"
                    }
                    mode == EntryMode.TRANSFER && !isEditingTransfer && (targetAccountId == null || targetAccountId == fromId) -> {
                        walletError = "Please choose a different destination wallet"
                    }
                    isEditMode && existingEntry != null -> {
                        onUpdateEntry(
                            existingEntry,
                            fromId,
                            amountValue,
                            description,
                            if (isEditingTransfer) null else selectedCategoryId,
                            if (isEditingTransfer) existingEntry.isIncome else mode == EntryMode.INCOME,
                            selectedDate
                        )
                    }
                    mode == EntryMode.TRANSFER -> {
                        onAddTransfer(fromId, targetAccountId!!, amountValue, description, selectedDate)
                    }
                    else -> {
                        onAddEntry(
                            fromId,
                            amountValue,
                            description,
                            selectedCategoryId,
                            mode == EntryMode.INCOME,
                            selectedDate
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accentForMode)
        ) {
            Icon(if (isEditMode) Icons.Default.Check else Icons.Default.Add, null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    isEditingTransfer -> "Update Transfer"
                    isEditMode && mode == EntryMode.INCOME -> "Update Income"
                    isEditMode -> "Update Expense"
                    mode == EntryMode.TRANSFER -> "Save Transfer"
                    mode == EntryMode.INCOME -> "Add Income"
                    else -> "Add Expense"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localMillisToUtcDatePickerMillis(selectedDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { utcMillis ->
                        selectedDate = DateUtils.applyUtcDatePickerMillisToLocal(utcMillis, selectedDate)
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val initialCal = remember(selectedDate) {
            Calendar.getInstance().apply { timeInMillis = selectedDate }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initialCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = initialCal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = colors.card,
            title = { Text("Select Time", color = colors.textPrimary) },
            text = { TimePicker(state = timePickerState, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(onClick = {
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = selectedDate
                        set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        set(Calendar.MINUTE, timePickerState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    selectedDate = cal.timeInMillis
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ModeToggleButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) activeColor else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else inactiveColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else inactiveColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}
