package com.example.expensetracker.ui.screens

import androidx.biometric.BiometricManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.R
import com.example.expensetracker.data.preferences.ThemeMode
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onOpenCategories: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenRecurring: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onShareJson: () -> Unit,
    onShareCsv: () -> Unit,
    onImportJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    val context = LocalContext.current
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val accounts by viewModel.allAccounts.collectAsStateWithLifecycle()

    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showDefaultWalletDialog by remember { mutableStateOf(false) }

    val biometricAvailable = remember(context) {
        val manager = BiometricManager.from(context)
        val authenticators = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        }
        manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.title_settings),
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
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "appearance") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.card)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Appearance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = {
                                        Text(
                                            when (mode) {
                                                ThemeMode.SYSTEM -> "System"
                                                ThemeMode.LIGHT -> "Light"
                                                ThemeMode.DARK -> "Dark"
                                                ThemeMode.AMOLED -> "AMOLED"
                                            }
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.accent,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        SettingsRow(
                            icon = Icons.Default.AccountBalanceWallet,
                            title = "Currency",
                            subtitle = CurrencyFormatter.optionFor(prefs.currencyCode).label,
                            textColor = colors.textPrimary,
                            subtitleColor = colors.textSecondary,
                            iconTint = colors.accent,
                            onClick = { showCurrencyDialog = true }
                        )
                        if (accounts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val defaultName = accounts.firstOrNull { it.id == prefs.defaultAccountId }?.name ?: "First available"
                            SettingsRow(
                                icon = Icons.Default.AccountBalanceWallet,
                                title = "Default Quick-Add Wallet",
                                subtitle = defaultName,
                                textColor = colors.textPrimary,
                                subtitleColor = colors.textSecondary,
                                iconTint = colors.accent,
                                onClick = { showDefaultWalletDialog = true }
                            )
                        }
                    }
                }
            }

            item(key = "manage") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.card)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Planning & Organization", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        SettingsRow(
                            icon = Icons.Default.Category,
                            title = "Manage Categories",
                            subtitle = "Add, edit, or delete expense & income categories",
                            textColor = colors.textPrimary,
                            subtitleColor = colors.textSecondary,
                            iconTint = colors.accent,
                            onClick = onOpenCategories
                        )
                        SettingsRow(
                            icon = Icons.Default.PieChart,
                            title = "Monthly Budgets",
                            subtitle = "Set overall and per-category spending limits",
                            textColor = colors.textPrimary,
                            subtitleColor = colors.textSecondary,
                            iconTint = colors.accent,
                            onClick = onOpenBudgets
                        )
                        SettingsRow(
                            icon = Icons.Default.Repeat,
                            title = "Recurring Rules",
                            subtitle = "Schedule bills, subscriptions, or salary",
                            textColor = colors.textPrimary,
                            subtitleColor = colors.textSecondary,
                            iconTint = colors.accent,
                            onClick = onOpenRecurring
                        )
                    }
                }
            }

            item(key = "security") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.card)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Fingerprint, null, tint = colors.accent, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("App Lock", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                                Text(
                                    if (biometricAvailable) "Require biometric or device PIN on open"
                                    else "Set a screen lock in device settings to enable",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = prefs.biometricLockEnabled && biometricAvailable,
                            enabled = biometricAvailable,
                            onCheckedChange = { viewModel.setBiometricLockEnabled(it) }
                        )
                    }
                }
            }

            item(key = "data") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.card)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Backup & Data (100% Local)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        SettingsRow(
                            icon = Icons.Default.CloudUpload,
                            title = "Export JSON Backup",
                            subtitle = "Save all accounts, wallets, entries, budgets & rules",
                            textColor = colors.textPrimary,
                            subtitleColor = colors.textSecondary,
                            iconTint = colors.accent,
                            trailingIcon = Icons.Default.Share,
                            trailingContentDescription = "Share JSON Backup",
                            onTrailingClick = onShareJson,
                            onClick = onExportJson
                        )
                        SettingsRow(
                            icon = Icons.Default.CloudDownload,
                            title = "Restore JSON Backup",
                            subtitle = "Validate and replace current data from a backup file",
                            textColor = colors.textPrimary,
                            subtitleColor = colors.textSecondary,
                            iconTint = colors.warning,
                            onClick = onImportJson
                        )
                        SettingsRow(
                            icon = Icons.Default.TableChart,
                            title = "Export Transactions CSV",
                            subtitle = "Open in Excel or Google Sheets",
                            textColor = colors.textPrimary,
                            subtitleColor = colors.textSecondary,
                            iconTint = colors.transfer,
                            trailingIcon = Icons.Default.Share,
                            trailingContentDescription = "Share Transactions CSV",
                            onTrailingClick = onShareCsv,
                            onClick = onExportCsv
                        )
                        SettingsRow(
                            icon = Icons.Default.Sync,
                            title = "Recalculate Wallet Balances",
                            subtitle = "Verify cached totals match all recorded entries",
                            textColor = colors.textPrimary,
                            subtitleColor = colors.textSecondary,
                            iconTint = colors.textSecondary,
                            onClick = { viewModel.reconcileBalances() }
                        )
                    }
                }
            }
        }
    }

    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            containerColor = colors.card,
            title = { Text("Choose Currency", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    CurrencyFormatter.supportedCurrencies.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setCurrencyCode(option.code)
                                    showCurrencyDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.currencyCode == option.code,
                                onClick = {
                                    viewModel.setCurrencyCode(option.code)
                                    showCurrencyDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(option.label, color = colors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCurrencyDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDefaultWalletDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultWalletDialog = false },
            containerColor = colors.card,
            title = { Text("Default Quick-Add Wallet", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    accounts.forEach { account ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setDefaultAccountId(account.id)
                                    showDefaultWalletDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.defaultAccountId == account.id,
                                onClick = {
                                    viewModel.setDefaultAccountId(account.id)
                                    showDefaultWalletDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(account.name, color = colors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDefaultWalletDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    textColor: Color,
    subtitleColor: Color,
    iconTint: Color,
    trailingIcon: ImageVector? = null,
    trailingContentDescription: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = textColor, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subtitleColor)
            }
        }
        if (trailingIcon != null && onTrailingClick != null) {
            IconButton(onClick = onTrailingClick, modifier = Modifier.size(36.dp)) {
                Icon(
                    trailingIcon,
                    contentDescription = trailingContentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = subtitleColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
