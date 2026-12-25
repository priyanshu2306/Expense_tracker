package com.example.expensetracker.ui.navigation

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.expensetracker.R
import com.example.expensetracker.data.backup.ExportHelper
import com.example.expensetracker.ui.components.AddEditTransactionSheet
import com.example.expensetracker.ui.screens.AccountDetailScreen
import com.example.expensetracker.ui.screens.AnalyticsScreen
import com.example.expensetracker.ui.screens.BudgetsScreen
import com.example.expensetracker.ui.screens.CategoryManagementScreen
import com.example.expensetracker.ui.screens.DetailsScreen
import com.example.expensetracker.ui.screens.HomeScreen
import com.example.expensetracker.ui.screens.RecurringRulesScreen
import com.example.expensetracker.ui.screens.SettingsScreen
import com.example.expensetracker.ui.screens.TransactionsScreen
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Routes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val ANALYTICS = "analytics"
    const val SETTINGS = "settings"
    const val ACCOUNT = "account/{groupId}"
    const val DETAILS = "details/{accountId}"
    const val CATEGORIES = "categories"
    const val BUDGETS = "budgets"
    const val RECURRING = "recurring"

    fun account(groupId: Int) = "account/$groupId"
    fun details(accountId: Int) = "details/$accountId"
}

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

private data class ExportErrorState(
    val title: String,
    val message: String,
    val fallbackKind: String? = null,
    val fallbackFileName: String? = null
)

private val bottomTabs = listOf(
    BottomNavTab(Routes.HOME, R.string.nav_home, Icons.Default.Home),
    BottomNavTab(Routes.TRANSACTIONS, R.string.nav_transactions, Icons.Default.ReceiptLong),
    BottomNavTab(Routes.ANALYTICS, R.string.nav_analytics, Icons.Default.BarChart),
    BottomNavTab(Routes.SETTINGS, R.string.nav_settings, Icons.Default.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavHost(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val colors = ExpenseTheme.colors
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in bottomTabs.map { it.route }
    val showQuickAddFab = currentRoute == Routes.HOME || currentRoute == Routes.TRANSACTIONS

    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val allAccountGroups by viewModel.allAccountGroups.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val quickSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<ExportErrorState?>(null) }

    // Keep export metadata saved above NavHost so tab/process state never loses the pending export
    var pendingExportKind by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExportFileName by rememberSaveable { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    suspend fun generateExportContent(kind: String): Pair<String, String> = withContext(Dispatchers.IO) {
        if (kind == "JSON") {
            "application/json" to viewModel.buildBackupJson()
        } else {
            "text/csv" to viewModel.buildTransactionsCsv()
        }
    }

    fun fallbackSaveToDownloads(kind: String, fileName: String) {
        scope.launch {
            runCatching {
                val (mime, content) = generateExportContent(kind)
                withContext(Dispatchers.IO) {
                    ExportHelper.saveToDownloads(context, fileName, mime, content).getOrThrow()
                }
            }.onSuccess { savedPath ->
                snackbarHostState.showSnackbar("Saved to $savedPath")
            }.onFailure { err ->
                // Last resort: try Android Share sheet via FileProvider
                val shareAttempt = runCatching {
                    val (mime, content) = generateExportContent(kind)
                    ExportHelper.shareTextAsFile(context, fileName, mime, content).getOrThrow()
                }
                if (shareAttempt.isFailure) {
                    exportError = ExportErrorState(
                        title = "Export Failed",
                        message = "${err.javaClass.simpleName}: ${err.message ?: "Unable to save export file."}"
                    )
                }
            }
        }
    }

    fun shareExport(kind: String) {
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val fileName = if (kind == "JSON") {
            "expense-tracker-backup-$dateStamp.json"
        } else {
            "expense-tracker-transactions-$dateStamp.csv"
        }
        scope.launch {
            runCatching {
                val (mime, content) = generateExportContent(kind)
                ExportHelper.shareTextAsFile(context, fileName, mime, content).getOrThrow()
            }.onFailure { err ->
                exportError = ExportErrorState(
                    title = "Share Failed",
                    message = "${err.javaClass.simpleName}: ${err.message ?: "Could not open share sheet."}",
                    fallbackKind = kind,
                    fallbackFileName = fileName
                )
            }
        }
    }

    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val kind = pendingExportKind
        val fileName = pendingExportFileName
        pendingExportKind = null
        pendingExportFileName = null

        if (result.resultCode != Activity.RESULT_OK || kind == null || fileName == null) {
            return@rememberLauncherForActivityResult
        }
        val uri = result.data?.data
        if (uri == null) {
            fallbackSaveToDownloads(kind, fileName)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            runCatching {
                val (_, content) = generateExportContent(kind)
                withContext(Dispatchers.IO) {
                    ExportHelper.writeTextToUri(context, uri, content).getOrThrow()
                }
            }.onSuccess {
                snackbarHostState.showSnackbar(
                    if (kind == "JSON") "Backup exported successfully" else "CSV exported successfully"
                )
            }.onFailure { err ->
                exportError = ExportErrorState(
                    title = "Export Failed",
                    message = "${err.javaClass.simpleName}: ${err.message ?: "Failed to write file."}",
                    fallbackKind = kind,
                    fallbackFileName = fileName
                )
            }
        }
    }

    val importDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    ExportHelper.readTextFromUri(context, uri).getOrThrow()
                }
            }.onSuccess { content ->
                viewModel.importBackupJson(content)
            }.onFailure { err ->
                exportError = ExportErrorState(
                    title = "Import Failed",
                    message = "${err.javaClass.simpleName}: ${err.message ?: "Could not read backup file."}"
                )
            }
        }
    }

    fun launchSafeExport(kind: String) {
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val (mimeType, fileName) = if (kind == "JSON") {
            "application/json" to "expense-tracker-backup-$dateStamp.json"
        } else {
            "text/csv" to "expense-tracker-transactions-$dateStamp.csv"
        }
        pendingExportKind = kind
        pendingExportFileName = fileName

        val exactAttempt = runCatching {
            exportDocLauncher.launch(ExportHelper.buildCreateDocumentIntent(mimeType, fileName))
        }
        if (exactAttempt.isSuccess) return

        val wildcardAttempt = runCatching {
            exportDocLauncher.launch(ExportHelper.buildCreateDocumentIntent("*/*", fileName))
        }
        if (wildcardAttempt.isSuccess) return

        // Device has no usable SAF CREATE_DOCUMENT picker: save straight to Downloads automatically
        pendingExportKind = null
        pendingExportFileName = null
        fallbackSaveToDownloads(kind, fileName)
    }

    fun launchSafeImport() {
        val openDocAttempt = runCatching {
            importDocLauncher.launch(
                ExportHelper.buildOpenDocumentIntent(arrayOf("application/json", "text/plain", "*/*"))
            )
        }
        if (openDocAttempt.isSuccess) return

        val getContentAttempt = runCatching {
            importDocLauncher.launch(ExportHelper.buildGetContentFallbackIntent())
        }
        if (getContentAttempt.isFailure) {
            val err = getContentAttempt.exceptionOrNull()
            exportError = ExportErrorState(
                title = "Import Unavailable",
                message = "${err?.javaClass?.simpleName ?: "Error"}: ${err?.message ?: "No file picker found on this device."}"
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    NavigationBar(containerColor = colors.surface) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(Routes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.accent,
                                    selectedTextColor = colors.accent,
                                    indicatorColor = colors.accentLight,
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary
                                )
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (showQuickAddFab && allAccounts.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showQuickAddSheet = true },
                    containerColor = colors.accent,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Quick Add Transaction")
                }
            }
        }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(bottom = if (showBottomBar) outerPadding.calculateBottomPadding() else 0.dp)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.background(colors.background),
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { it / 4 }, animationSpec = tween(220)) + fadeIn(tween(220))
                },
                exitTransition = {
                    fadeOut(tween(150))
                },
                popEnterTransition = {
                    fadeIn(tween(220))
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(220)) + fadeOut(tween(150))
                }
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenGroup = { groupId -> navController.navigate(Routes.account(groupId)) },
                        onOpenBudgets = { navController.navigate(Routes.BUDGETS) }
                    )
                }
                composable(Routes.TRANSACTIONS) {
                    TransactionsScreen(viewModel = viewModel)
                }
                composable(Routes.ANALYTICS) {
                    AnalyticsScreen(
                        viewModel = viewModel,
                        onOpenBudgets = { navController.navigate(Routes.BUDGETS) }
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        viewModel = viewModel,
                        onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                        onOpenBudgets = { navController.navigate(Routes.BUDGETS) },
                        onOpenRecurring = { navController.navigate(Routes.RECURRING) },
                        onExportJson = { launchSafeExport("JSON") },
                        onExportCsv = { launchSafeExport("CSV") },
                        onShareJson = { shareExport("JSON") },
                        onShareCsv = { shareExport("CSV") },
                        onImportJson = { launchSafeImport() }
                    )
                }
                composable(
                    route = Routes.ACCOUNT,
                    arguments = listOf(navArgument("groupId") { type = NavType.IntType })
                ) { entry ->
                    val groupId = entry.arguments?.getInt("groupId") ?: 0
                    AccountDetailScreen(
                        groupId = groupId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenWallet = { accountId -> navController.navigate(Routes.details(accountId)) }
                    )
                }
                composable(
                    route = Routes.DETAILS,
                    arguments = listOf(navArgument("accountId") { type = NavType.IntType })
                ) { entry ->
                    val accountId = entry.arguments?.getInt("accountId") ?: 0
                    DetailsScreen(
                        accountId = accountId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.CATEGORIES) {
                    CategoryManagementScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.BUDGETS) {
                    BudgetsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.RECURRING) {
                    RecurringRulesScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    val currentError = exportError
    if (currentError != null) {
        AlertDialog(
            onDismissRequest = { exportError = null },
            containerColor = colors.card,
            title = { Text(currentError.title, color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    currentError.message,
                    color = colors.textSecondary,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                if (currentError.fallbackKind != null && currentError.fallbackFileName != null) {
                    TextButton(onClick = {
                        val k = currentError.fallbackKind
                        val f = currentError.fallbackFileName
                        exportError = null
                        fallbackSaveToDownloads(k, f)
                    }) {
                        Text("Save to Downloads")
                    }
                } else {
                    TextButton(onClick = { exportError = null }) { Text("OK") }
                }
            },
            dismissButton = {
                if (currentError.fallbackKind != null) {
                    TextButton(onClick = { exportError = null }) { Text("Close") }
                }
            }
        )
    }

    if (showQuickAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickAddSheet = false },
            sheetState = quickSheetState,
            containerColor = colors.card,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            AddEditTransactionSheet(
                accounts = allAccounts,
                categories = allCategories,
                currencyCode = prefs.currencyCode,
                colors = colors,
                accountGroups = allAccountGroups,
                initialAccountId = prefs.defaultAccountId,
                onAddEntry = { accId, amount, desc, catId, isIncome, date ->
                    viewModel.addEntry(accId, amount, desc, catId, isIncome, date)
                    scope.launch {
                        quickSheetState.hide()
                        showQuickAddSheet = false
                    }
                },
                onAddTransfer = { fromId, toId, amount, desc, date ->
                    viewModel.addTransfer(fromId, toId, amount, desc, date)
                    scope.launch {
                        quickSheetState.hide()
                        showQuickAddSheet = false
                    }
                },
                onUpdateEntry = { _, _, _, _, _, _, _ -> },
                onDismiss = {
                    scope.launch {
                        quickSheetState.hide()
                        showQuickAddSheet = false
                    }
                }
            )
        }
    }
}
