package com.example.expensetracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.example.expensetracker.data.local.AccountGroupIcons
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.CategoryType
import com.example.expensetracker.data.local.RecurringFrequency
import com.example.expensetracker.data.local.RecurringRule
import com.example.expensetracker.data.local.WalletIcons
import com.example.expensetracker.ui.theme.ExpenseTrackerColors
import com.example.expensetracker.ui.theme.parseColor
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.util.DateUtils
import com.example.expensetracker.ui.util.IconRegistry

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    colors: ExpenseTrackerColors,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, color = colors.textPrimary, fontWeight = FontWeight.Bold) },
        text = { Text(message, color = colors.textSecondary) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = colors.expense),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Delete") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun AccountGroupDialog(
    existing: AccountGroup? = null,
    colors: ExpenseTrackerColors,
    onConfirm: (name: String, icon: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var icon by remember { mutableStateOf(existing?.icon ?: "folder") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                if (existing == null) "Create Account" else "Edit Account",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("Account Name") },
                    placeholder = { Text("e.g. Personal, Business") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it, color = colors.expense) } },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        focusedLabelColor = colors.accent,
                        cursorColor = colors.accent,
                        errorBorderColor = colors.expense
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text("Choose Icon", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AccountGroupIcons.list) { iconName ->
                        val selected = icon == iconName
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.accent else colors.background)
                                .clickable { icon = iconName },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                IconRegistry.getCategoryIcon(iconName),
                                contentDescription = iconName,
                                tint = if (selected) Color.White else colors.textSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    when {
                        trimmed.isEmpty() -> error = "Account name cannot be empty"
                        trimmed.length > 30 -> error = "Name too long (max 30 characters)"
                        else -> onConfirm(trimmed, icon)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(12.dp)
            ) { Text(if (existing == null) "Create" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

@Composable
fun WalletDialog(
    existing: Account? = null,
    currencyCode: String,
    colors: ExpenseTrackerColors,
    onConfirm: (name: String, icon: String, openingBalance: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var icon by remember { mutableStateOf(existing?.icon ?: "account_balance_wallet") }
    var openingText by remember {
        mutableStateOf(
            existing?.openingBalance?.takeIf { it != 0.0 }?.let { CurrencyFormatter.formatForInput(it) } ?: ""
        )
    }
    var nameError by remember { mutableStateOf<String?>(null) }
    var balanceError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                if (existing == null) "Create Wallet" else "Edit Wallet",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text("Wallet Name") },
                    placeholder = { Text("e.g. HDFC Bank, Cash") },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it, color = colors.expense) } },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        focusedLabelColor = colors.accent,
                        cursorColor = colors.accent,
                        errorBorderColor = colors.expense
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^-?\\d*\\.?\\d{0,2}$"))) {
                            openingText = input
                            balanceError = null
                        }
                    },
                    label = { Text("Opening Balance (optional)") },
                    placeholder = { Text("0") },
                    leadingIcon = {
                        Text(
                            CurrencyFormatter.symbolFor(currencyCode),
                            color = colors.accent,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    supportingText = balanceError?.let { { Text(it, color = colors.expense) } }
                        ?: { Text("Starting balance won't count as income.", style = MaterialTheme.typography.bodySmall) },
                    isError = balanceError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text("Choose Icon", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WalletIcons.list) { iconName ->
                        val selected = icon == iconName
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.accent else colors.background)
                                .clickable { icon = iconName },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                IconRegistry.getWalletIcon(iconName),
                                contentDescription = iconName,
                                tint = if (selected) Color.White else colors.textSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val opening = if (openingText.isBlank() || openingText == "-") 0.0 else openingText.toDoubleOrNull()
                    when {
                        trimmed.isEmpty() -> nameError = "Wallet name cannot be empty"
                        trimmed.length > 30 -> nameError = "Name too long (max 30 characters)"
                        opening == null || !opening.isFinite() -> balanceError = "Enter a valid number"
                        else -> onConfirm(trimmed, icon, opening)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(12.dp)
            ) { Text(if (existing == null) "Create" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryDialog(
    existing: Category? = null,
    existingCategories: List<Category>,
    defaultType: String = CategoryType.EXPENSE,
    colors: ExpenseTrackerColors,
    onConfirm: (name: String, icon: String, colorHex: String, type: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var colorHex by remember { mutableStateOf(existing?.colorHex ?: IconRegistry.categoryColorOptions.first()) }
    var icon by remember { mutableStateOf(existing?.icon ?: "restaurant") }
    var type by remember { mutableStateOf(existing?.type ?: defaultType) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                if (existing == null) "Add Category" else "Edit Category",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("Category Name") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it, color = colors.expense) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        focusedLabelColor = colors.accent
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Applies To", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        CategoryType.EXPENSE to "Expense",
                        CategoryType.INCOME to "Income",
                        CategoryType.BOTH to "Both"
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = type == value,
                            onClick = { type = value },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accent,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Color", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconRegistry.categoryColorOptions.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parseColor(hex))
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorHex.equals(hex, ignoreCase = true)) {
                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Icon", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconRegistry.categoryIconOptions.forEach { candidate ->
                        val selected = icon == candidate
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (selected) parseColor(colorHex) else colors.background)
                                .clickable { icon = candidate },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                IconRegistry.getCategoryIcon(candidate),
                                contentDescription = candidate,
                                tint = if (selected) Color.White else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val isDuplicate = existingCategories.any {
                        it.id != existing?.id && it.name.equals(trimmed, ignoreCase = true)
                    }
                    when {
                        trimmed.isEmpty() -> error = "Category name cannot be empty"
                        trimmed.length > 24 -> error = "Name too long (max 24 characters)"
                        isDuplicate -> error = "A category with this name already exists"
                        else -> onConfirm(trimmed, icon, colorHex, type)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(12.dp)
            ) { Text(if (existing == null) "Add" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

@Composable
fun BudgetEditDialog(
    title: String,
    initialLimit: Double?,
    currencyCode: String,
    colors: ExpenseTrackerColors,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var limitText by remember { mutableStateOf(initialLimit?.let { CurrencyFormatter.formatForInput(it) } ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, color = colors.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = limitText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        limitText = input
                        error = null
                    }
                },
                label = { Text("Monthly Limit") },
                leadingIcon = {
                    Text(
                        CurrencyFormatter.symbolFor(currencyCode),
                        fontWeight = FontWeight.Bold,
                        color = colors.accent
                    )
                },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { { Text(it, color = colors.expense) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = limitText.toDoubleOrNull()
                    if (value == null || value <= 0.0) {
                        error = "Enter a valid budget limit greater than 0"
                    } else {
                        onConfirm(value)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringRuleDialog(
    existing: RecurringRule? = null,
    accounts: List<Account>,
    categories: List<Category>,
    currencyCode: String,
    colors: ExpenseTrackerColors,
    onConfirm: (RecurringRule) -> Unit,
    onDismiss: () -> Unit
) {
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var amountText by remember { mutableStateOf(existing?.let { CurrencyFormatter.formatForInput(it.amount) } ?: "") }
    var isIncome by remember { mutableStateOf(existing?.isIncome ?: false) }
    var accountId by remember { mutableStateOf(existing?.accountId ?: accounts.firstOrNull()?.id) }
    var categoryId by remember { mutableStateOf(existing?.categoryId) }
    var frequency by remember { mutableStateOf(existing?.frequency ?: RecurringFrequency.MONTHLY) }
    var nextDueDate by remember { mutableLongStateOf(existing?.nextDueDate ?: System.currentTimeMillis()) }
    var autoPost by remember { mutableStateOf(existing?.autoPost ?: true) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val availableCategories = remember(categories, isIncome) {
        if (isIncome) categories.filter { it.type == CategoryType.INCOME || it.type == CategoryType.BOTH }
        else categories.filter { it.type == CategoryType.EXPENSE || it.type == CategoryType.BOTH }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                if (existing == null) "New Recurring Rule" else "Edit Recurring Rule",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isIncome,
                        onClick = {
                            isIncome = false
                            categoryId = null
                        },
                        label = { Text("Expense") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.expense,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = isIncome,
                        onClick = {
                            isIncome = true
                            categoryId = null
                        },
                        label = { Text("Income") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.income,
                            selectedLabelColor = Color.White
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; error = null },
                    label = { Text("Description (e.g. Rent, Salary)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amountText = it
                            error = null
                        }
                    },
                    label = { Text("Amount") },
                    leadingIcon = { Text(CurrencyFormatter.symbolFor(currencyCode), fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text("Wallet", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(accounts, key = { it.id }) { account ->
                        FilterChip(
                            selected = accountId == account.id,
                            onClick = { accountId = account.id },
                            label = { Text(account.name) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Frequency", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecurringFrequency.all) { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                if (availableCategories.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableCategories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = categoryId == cat.id,
                                onClick = { categoryId = if (categoryId == cat.id) null else cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.background)
                        .clickable { showDatePicker = true }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CalendarMonth, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Next due: ${DateUtils.formatDateMedium(nextDueDate)}", color = colors.textPrimary)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-post when due", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text(
                            "Off = show reminder instead",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                    Switch(checked = autoPost, onCheckedChange = { autoPost = it })
                }

                if (error != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(error!!, color = colors.expense, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amountVal = amountText.toDoubleOrNull()
                    val selectedAcc = accountId
                    when {
                        amountVal == null || amountVal <= 0.0 -> error = "Enter a valid amount"
                        selectedAcc == null -> error = "Create a wallet first"
                        else -> onConfirm(
                            RecurringRule(
                                id = existing?.id ?: 0,
                                accountId = selectedAcc,
                                categoryId = categoryId,
                                amount = amountVal,
                                description = description.trim(),
                                isIncome = isIncome,
                                frequency = frequency,
                                nextDueDate = nextDueDate,
                                isActive = existing?.isActive ?: true,
                                autoPost = autoPost,
                                lastPostedDate = existing?.lastPostedDate
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(12.dp)
            ) { Text(if (existing == null) "Create" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localMillisToUtcDatePickerMillis(nextDueDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { utc ->
                        nextDueDate = DateUtils.applyUtcDatePickerMillisToLocal(utc, nextDueDate)
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
