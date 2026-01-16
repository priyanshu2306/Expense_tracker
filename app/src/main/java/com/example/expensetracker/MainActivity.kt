package com.example.expensetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.expensetracker.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// Category icon mapping - using extended icons
val categoryIconMap = mapOf(
    "fastfood" to Icons.Default.Fastfood,
    "restaurant" to Icons.Default.Restaurant,
    "flight" to Icons.Default.Flight,
    "shopping_bag" to Icons.Default.ShoppingBag,
    "local_mall" to Icons.Default.LocalMall,
    "receipt" to Icons.Default.Receipt,
    "receipt_long" to Icons.Default.ReceiptLong,
    "movie" to Icons.Default.Movie,
    "sports_esports" to Icons.Default.SportsEsports,
    "favorite" to Icons.Default.Favorite,
    "local_hospital" to Icons.Default.LocalHospital,
    "medical_services" to Icons.Default.MedicalServices,
    "directions_car" to Icons.Default.DirectionsCar,
    "commute" to Icons.Default.Commute,
    "train" to Icons.Default.Train,
    "more_horiz" to Icons.Default.MoreHoriz,
    "home" to Icons.Default.Home,
    "work" to Icons.Default.Work,
    "fitness" to Icons.Default.FitnessCenter,
    "gift" to Icons.Default.CardGiftcard,
    "coffee" to Icons.Default.Coffee,
    "local_cafe" to Icons.Default.LocalCafe,
    "school" to Icons.Default.School,
    "pets" to Icons.Default.Pets,
    "child_care" to Icons.Default.ChildCare,
    "savings" to Icons.Default.Savings,
    "payments" to Icons.Default.Payments,
    "electricity" to Icons.Default.ElectricBolt,
    "wifi" to Icons.Default.Wifi,
    "phone" to Icons.Default.Phone,
    "subscriptions" to Icons.Default.Subscriptions
)

fun getCategoryIcon(iconName: String): ImageVector {
    return categoryIconMap[iconName] ?: Icons.Default.MoreVert
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            ExpenseTrackerTheme {
                ExpenseApp()
            }
        }
    }
}

@Composable
fun ExpenseApp() {
    val navController = rememberNavController()
    val viewModel: MainViewModel = viewModel()
    val colors = ExpenseTheme.colors

    // Wrap NavHost in a Box with theme background to prevent white flash during transitions
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.background(colors.background),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { fullWidth -> fullWidth },
                    animationSpec = tween(300)
                ) + fadeIn(animationSpec = tween(300))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { fullWidth -> -fullWidth / 4 },
                    animationSpec = tween(300)
                ) + fadeOut(animationSpec = tween(150))
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { fullWidth -> -fullWidth / 4 },
                    animationSpec = tween(300)
                ) + fadeIn(animationSpec = tween(300))
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { fullWidth -> fullWidth },
                    animationSpec = tween(300)
                ) + fadeOut(animationSpec = tween(150))
            }
        ) {
            composable("home") { HomeScreen(navController, viewModel) }
            composable("details/{accountId}/{accountName}") { backStackEntry ->
                val accountId = backStackEntry.arguments?.getString("accountId")?.toInt() ?: 0
                val accountName = backStackEntry.arguments?.getString("accountName") ?: "Details"
                DetailsScreen(navController, viewModel, accountId, accountName)
            }
            composable("categories") { CategoryManagementScreen(navController, viewModel) }
        }
    }
}

// ==================== HOME SCREEN ====================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController, viewModel: MainViewModel) {
    val accounts by viewModel.allAccounts.collectAsState(initial = emptyList())
    var showDialog by remember { mutableStateOf(false) }
    var newAccountName by remember { mutableStateOf("") }
    val colors = ExpenseTheme.colors

    Scaffold(
        containerColor = colors.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(colors.gradient1, colors.gradient2)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "My Wallets",
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    // Theme Toggle Button
                    IconButton(
                        onClick = { ThemeManager.toggleTheme(colors.isDark) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colors.accentLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (colors.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Theme",
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    // Settings Button
                    IconButton(onClick = { navController.navigate("categories") }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Categories",
                            tint = colors.textSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colors.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = colors.accent,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.shadow(12.dp, RoundedCornerShape(16.dp))
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        if (accounts.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(
                        Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                        tint = colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "No wallets yet",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Tap the + button to create your first wallet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTertiary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = padding,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
            ) {
                item { Spacer(modifier = Modifier.height(10.dp)) }
                itemsIndexed(accounts) { index, account ->
                    AnimatedAccountCard(
                        account = account,
                        index = index,
                        colors = colors,
                        onClick = {
                            navController.navigate("details/${account.id}/${account.name}")
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }

        // Create Account Dialog
        if (showDialog) {
            AlertDialog(
                onDismissRequest = { showDialog = false },
                containerColor = colors.card,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text("Create Wallet", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                },
                text = {
                    OutlinedTextField(
                        value = newAccountName,
                        onValueChange = { newAccountName = it },
                        label = { Text("Wallet Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            focusedLabelColor = colors.accent,
                            cursorColor = colors.accent
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (newAccountName.isNotEmpty()) {
                                viewModel.addAccount(newAccountName)
                                showDialog = false
                                newAccountName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Create") }
                },
                dismissButton = {
                    TextButton(onClick = { showDialog = false }) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                }
            )
        }
    }
}

@Composable
fun AnimatedAccountCard(
    account: Account,
    index: Int,
    colors: ExpenseTrackerColors,
    onClick: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.85f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(350, delayMillis = index * 60),
        label = "alpha"
    )

    LaunchedEffect(Unit) { visible = true }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .scale(scale)
            .alpha(alpha)
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Gradient Icon Background
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(colors.gradient1, colors.gradient2)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        account.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (account.totalAmount >= 0) colors.income 
                                    else colors.expense
                                )
                        )
                        Text(
                            "Balance",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                }
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (account.totalAmount >= 0) "₹${String.format("%,d", account.totalAmount.toInt())}"
                    else "-₹${String.format("%,d", kotlin.math.abs(account.totalAmount.toInt()))}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (account.totalAmount >= 0) colors.income else colors.expense
                )
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ==================== DETAILS SCREEN ====================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    navController: NavController,
    viewModel: MainViewModel,
    accountId: Int,
    accountName: String
) {
    val colors = ExpenseTheme.colors
    val entries by viewModel.getFilteredEntries(accountId).collectAsState(initial = emptyList())
    val categories by viewModel.allCategories.collectAsState(initial = emptyList())
    val searchQuery by viewModel.searchQuery.collectAsState()
    val dateFilter by viewModel.dateFilter.collectAsState()

    var showAddSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isSearchVisible by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    // Clear filters when leaving the screen
    DisposableEffect(Unit) {
        onDispose { viewModel.clearFilters() }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchVisible) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text("Search transactions...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge
                        )
                    } else {
                        Text(accountName, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "Back",
                            tint = colors.textPrimary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        isSearchVisible = !isSearchVisible
                        if (!isSearchVisible) viewModel.setSearchQuery("")
                    }) {
                        Icon(
                            if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search",
                            tint = colors.textSecondary
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Account",
                            tint = colors.expense
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = colors.accent,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.shadow(8.dp, RoundedCornerShape(16.dp))
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = padding,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // Date Filter Chips
            item {
                DateFilterChips(
                    selectedFilter = dateFilter,
                    onFilterSelected = { viewModel.setDateFilter(it) },
                    colors = colors
                )
            }

            // Summary Card
            item {
                val totalIncome = entries.filter { it.isIncome }.sumOf { it.amount }
                val totalExpense = entries.filter { !it.isIncome }.sumOf { it.amount }
                SummaryCard(
                    income = totalIncome,
                    expense = totalExpense,
                    colors = colors
                )
            }

            // Pie Chart
            if (entries.isNotEmpty()) {
                item {
                    AnimatedPieChart(
                        entries = entries,
                        categories = categories,
                        colors = colors
                    )
                }
            }

            // Entries List
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (entries.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Receipt,
                                null,
                                modifier = Modifier.size(48.dp),
                                tint = colors.textTertiary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "No transactions yet",
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            itemsIndexed(entries) { index, entry ->
                val category = categories.find { it.id == entry.categoryId }
                AnimatedEntryItem(
                    entry = entry,
                    category = category,
                    index = index,
                    colors = colors,
                    onDelete = { viewModel.deleteEntry(entry) }
                )
            }

            item { Spacer(modifier = Modifier.height(100.dp)) }
        }
    }

    // Add Entry Bottom Sheet
    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = sheetState,
            containerColor = colors.card,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            AddEntrySheet(
                categories = categories,
                colors = colors,
                onAdd = { amount, description, categoryId, isIncome ->
                    viewModel.addEntry(accountId, amount, description, categoryId, isIncome)
                    scope.launch {
                        sheetState.hide()
                        showAddSheet = false
                    }
                },
                onDismiss = {
                    scope.launch {
                        sheetState.hide()
                        showAddSheet = false
                    }
                }
            )
        }
    }

    // Delete Account Dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = colors.card,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete Wallet?", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This will permanently delete this wallet and all its transactions.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAccount(accountId)
                        showDeleteDialog = false
                        navController.popBackStack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.expense),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
fun DateFilterChips(
    selectedFilter: DateFilter,
    onFilterSelected: (DateFilter) -> Unit,
    colors: ExpenseTrackerColors
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(DateFilter.entries.filter { it != DateFilter.CUSTOM }) { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        when (filter) {
                            DateFilter.ALL -> "All Time"
                            DateFilter.THIS_WEEK -> "This Week"
                            DateFilter.THIS_MONTH -> "This Month"
                            DateFilter.CUSTOM -> "Custom"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.accent,
                    selectedLabelColor = Color.White,
                    containerColor = colors.card,
                    labelColor = colors.textSecondary
                ),
                shape = RoundedCornerShape(20.dp)
            )
        }
    }
}

@Composable
fun SummaryCard(income: Double, expense: Double, colors: ExpenseTrackerColors) {
    val balance = income - expense
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Balance Header with Gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(colors.gradient1, colors.gradient2)
                        )
                    )
                    .padding(16.dp)
            ) {
                Column {
                    Text(
                        "Net Balance",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (balance >= 0) "₹${String.format("%,d", balance.toInt())}"
                        else "-₹${String.format("%,d", kotlin.math.abs(balance.toInt()))}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Income
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.incomeLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.ArrowCircleUp,
                            null,
                            tint = colors.income,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Income",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "+₹${String.format("%,d", income.toInt())}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.income
                    )
                }

                // Divider
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(80.dp)
                        .background(colors.divider)
                )

                // Expense
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.expenseLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.ArrowCircleDown,
                            null,
                            tint = colors.expense,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Expense",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "-₹${String.format("%,d", expense.toInt())}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.expense
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedPieChart(
    entries: List<ExpenseEntry>,
    categories: List<Category>,
    colors: ExpenseTrackerColors
) {
    // Only show expenses in pie chart
    val expenseEntries = entries.filter { !it.isIncome }
    if (expenseEntries.isEmpty()) return

    // Group by category
    val groupedData = expenseEntries
        .groupBy { it.categoryId }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
        .toList()
        .sortedByDescending { it.second }

    val total = groupedData.sumOf { it.second }
    if (total <= 0) return

    // Animation
    var animationProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(entries) {
        animationProgress = 0f
        animate(0f, 1f, animationSpec = tween(800, easing = FastOutSlowInEasing)) { value, _ ->
            animationProgress = value
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Spending Breakdown",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Donut Chart
            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(180.dp)) {
                    var startAngle = -90f
                    groupedData.forEachIndexed { index, (categoryId, amount) ->
                        val sweepAngle = ((amount.toFloat() / total.toFloat()) * 360f) * animationProgress
                        val category = categories.find { it.id == categoryId }
                        val color = if (category != null) parseColor(category.colorHex)
                        else ChartColors[index % ChartColors.size]

                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            style = Stroke(width = 40f, cap = StrokeCap.Round)
                        )
                        startAngle += sweepAngle
                    }
                }
                // Center text
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Total",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                    Text(
                        "₹${(total * animationProgress).toInt()}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Legend
            groupedData.take(5).forEachIndexed { index, (categoryId, amount) ->
                val category = categories.find { it.id == categoryId }
                val categoryName = category?.name ?: "Uncategorized"
                val color = if (category != null) parseColor(category.colorHex)
                else ChartColors[index % ChartColors.size]
                val percentage = ((amount / total) * 100).toInt()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            categoryName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Text(
                        "₹${amount.toInt()} ($percentage%)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedEntryItem(
    entry: ExpenseEntry,
    category: Category?,
    index: Int,
    colors: ExpenseTrackerColors,
    onDelete: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val offsetY by animateDpAsState(
        targetValue = if (visible) 0.dp else 16.dp,
        animationSpec = tween(350, delayMillis = index * 40),
        label = "offsetY"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(350, delayMillis = index * 40),
        label = "alpha"
    )

    LaunchedEffect(Unit) { visible = true }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .offset(y = offsetY)
            .alpha(alpha),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Category Icon with enhanced styling
                val categoryColor = if (category != null) parseColor(category.colorHex)
                else if (entry.isIncome) colors.income else colors.expense

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(categoryColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (entry.isIncome) Icons.Default.ArrowCircleUp
                        else if (category != null) getCategoryIcon(category.icon)
                        else Icons.Default.Receipt,
                        null,
                        tint = categoryColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        if (entry.description.isEmpty()) {
                            if (entry.isIncome) "Income" else category?.name ?: "Expense"
                        } else entry.description,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                .format(Date(entry.date)),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (entry.isIncome) "+₹${String.format("%,d", entry.amount.toInt())}" 
                        else "-₹${String.format("%,d", entry.amount.toInt())}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (entry.isIncome) colors.income else colors.expense
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        "Delete",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// ==================== ADD ENTRY BOTTOM SHEET ====================
@Composable
fun AddEntrySheet(
    categories: List<Category>,
    colors: ExpenseTrackerColors,
    onAdd: (Double, String, Int?, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var isIncome by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Add Transaction",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, "Close", tint = colors.textSecondary)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Income/Expense Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.background)
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Expense Button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (!isIncome) colors.expense else Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isIncome = false }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.TrendingDown,
                        null,
                        tint = if (!isIncome) Color.White else colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Expense",
                        color = if (!isIncome) Color.White else colors.textSecondary,
                        fontWeight = if (!isIncome) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            // Income Button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isIncome) colors.income else Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isIncome = true }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.TrendingUp,
                        null,
                        tint = if (isIncome) Color.White else colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Income",
                        color = if (isIncome) Color.White else colors.textSecondary,
                        fontWeight = if (isIncome) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Amount Input
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Amount") },
            leadingIcon = {
                Text(
                    "₹",
                    color = if (isIncome) colors.income else colors.expense,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (isIncome) colors.income else colors.expense,
                focusedLabelColor = if (isIncome) colors.income else colors.expense,
                cursorColor = if (isIncome) colors.income else colors.expense
            ),
            textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Description Input
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                focusedLabelColor = colors.accent,
                cursorColor = colors.accent
            )
        )

        // Category Selection (only for expenses)
        if (!isIncome) {
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                "Category",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    val isSelected = selectedCategoryId == category.id
                    val categoryColor = parseColor(category.colorHex)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) categoryColor.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable { selectedCategoryId = if (isSelected) null else category.id }
                            .padding(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(categoryColor.copy(alpha = if (isSelected) 1f else 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                getCategoryIcon(category.icon),
                                null,
                                tint = if (isSelected) Color.White else categoryColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            category.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) categoryColor else colors.textSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Add Button
        Button(
            onClick = {
                val amountValue = amount.toDoubleOrNull()
                if (amountValue != null && amountValue > 0) {
                    onAdd(amountValue, description, selectedCategoryId, isIncome)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isIncome) colors.income else colors.expense
            ),
            enabled = amount.toDoubleOrNull()?.let { it > 0 } == true
        ) {
            Icon(Icons.Default.Add, null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                if (isIncome) "Add Income" else "Add Expense",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ==================== CATEGORY MANAGEMENT SCREEN ====================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagementScreen(navController: NavController, viewModel: MainViewModel) {
    val categories by viewModel.allCategories.collectAsState(initial = emptyList())
    val colors = ExpenseTheme.colors
    var showAddDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableStateOf("#FF5722") }
    var selectedIcon by remember { mutableStateOf("restaurant") }

    val colorOptions = listOf(
        "#FF5722", "#2196F3", "#9C27B0", "#607D8B",
        "#E91E63", "#4CAF50", "#FF9800", "#795548"
    )

    val iconOptions = listOf(
        "fastfood", "restaurant", "local_cafe", "coffee",
        "flight", "train", "directions_car", "commute",
        "shopping_bag", "local_mall", "receipt_long", "payments",
        "movie", "sports_esports", "subscriptions",
        "medical_services", "fitness", "favorite",
        "home", "work", "school", "pets", "child_care",
        "savings", "electricity", "wifi", "phone", "more_horiz"
    )

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text("Manage Categories", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = colors.textPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = colors.accent,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, "Add Category")
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = padding,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            item {
                Text(
                    "Your expense categories",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }

            itemsIndexed(categories) { index, category ->
                var visible by remember { mutableStateOf(false) }
                val alpha by animateFloatAsState(
                    targetValue = if (visible) 1f else 0f,
                    animationSpec = tween(300, delayMillis = index * 50),
                    label = "alpha"
                )
                LaunchedEffect(Unit) { visible = true }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .alpha(alpha),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.card),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(parseColor(category.colorHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    getCategoryIcon(category.icon),
                                    null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                category.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                        IconButton(onClick = { viewModel.deleteCategory(category.id) }) {
                            Icon(
                                Icons.Default.Delete,
                                "Delete",
                                tint = colors.expense
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(100.dp)) }
        }
    }

    // Add Category Dialog
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = colors.card,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text("Add Category", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        label = { Text("Category Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            focusedLabelColor = colors.accent
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Color", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colorOptions.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(parseColor(hex))
                                    .clickable { selectedColorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedColorHex == hex) {
                                    Icon(
                                        Icons.Default.Check,
                                        null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Icon", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        iconOptions.forEach { icon ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selectedIcon == icon) parseColor(selectedColorHex)
                                        else colors.background
                                    )
                                    .clickable { selectedIcon = icon },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    getCategoryIcon(icon),
                                    null,
                                    tint = if (selectedIcon == icon) Color.White else colors.textSecondary,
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
                        if (newCategoryName.isNotEmpty()) {
                            viewModel.addCategory(newCategoryName, selectedIcon, selectedColorHex)
                            showAddDialog = false
                            newCategoryName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}