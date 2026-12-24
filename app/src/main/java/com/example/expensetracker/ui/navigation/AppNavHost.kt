package com.example.expensetracker.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.expensetracker.R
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
import kotlinx.coroutines.launch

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
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in bottomTabs.map { it.route }
    val showQuickAddFab = currentRoute == Routes.HOME || currentRoute == Routes.TRANSACTIONS

    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val quickSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showQuickAddSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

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
                        onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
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
