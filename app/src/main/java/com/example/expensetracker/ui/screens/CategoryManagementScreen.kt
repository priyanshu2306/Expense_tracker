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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.R
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.CategoryType
import com.example.expensetracker.ui.components.CategoryDialog
import com.example.expensetracker.ui.components.ConfirmDeleteDialog
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.theme.parseColor
import com.example.expensetracker.ui.util.IconRegistry
import com.example.expensetracker.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagementScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Expense, 1 = Income
    var showAddDialog by remember { mutableStateOf(false) }
    var categoryToEdit by remember { mutableStateOf<Category?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }

    val filteredCategories = remember(categories, selectedTab) {
        if (selectedTab == 0) {
            categories.filter { it.type == CategoryType.EXPENSE || it.type == CategoryType.BOTH }
        } else {
            categories.filter { it.type == CategoryType.INCOME || it.type == CategoryType.BOTH }
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.title_manage_categories),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back), tint = colors.textPrimary)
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
                Icon(Icons.Default.Add, contentDescription = "Add Category")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = colors.background,
                contentColor = colors.accent
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Expense") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Income") }
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredCategories, key = { it.id }) { category ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { categoryToEdit = category },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.card),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(parseColor(category.colorHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        IconRegistry.getCategoryIcon(category.icon),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        category.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        when (category.type) {
                                            CategoryType.EXPENSE -> "Expense"
                                            CategoryType.INCOME -> "Income"
                                            else -> "Expense & Income"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTertiary
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { categoryToEdit = category }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = colors.textSecondary)
                                }
                                IconButton(onClick = { categoryToDelete = category }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.expense)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CategoryDialog(
            existingCategories = categories,
            defaultType = if (selectedTab == 0) CategoryType.EXPENSE else CategoryType.INCOME,
            colors = colors,
            onConfirm = { name, icon, colorHex, type ->
                viewModel.addCategory(name, icon, colorHex, type)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    val editing = categoryToEdit
    if (editing != null) {
        CategoryDialog(
            existing = editing,
            existingCategories = categories,
            colors = colors,
            onConfirm = { name, icon, colorHex, type ->
                viewModel.updateCategory(editing.id, name, icon, colorHex, type)
                categoryToEdit = null
            },
            onDismiss = { categoryToEdit = null }
        )
    }

    val deleting = categoryToDelete
    if (deleting != null) {
        ConfirmDeleteDialog(
            title = "Delete Category?",
            message = "Transactions using '${deleting.name}' will be kept and marked as Uncategorized.",
            colors = colors,
            onConfirm = {
                viewModel.deleteCategory(deleting.id)
                categoryToDelete = null
            },
            onDismiss = { categoryToDelete = null }
        )
    }
}
