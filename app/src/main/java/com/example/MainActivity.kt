package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BillReceiptItem
import com.example.ui.components.AddEditBillDialog
import com.example.ui.components.AiScanBottomSheet
import com.example.ui.components.AuthProfileDialog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.BillViewModel
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    HOME("Home"),
    ANALYTICS("Analytics"),
    REMINDERS("Reminders")
}

class MainActivity : ComponentActivity() {

    private val viewModel: BillViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val authState by viewModel.authState.collectAsState()
                val overview by viewModel.monthlyOverview.collectAsState()
                val upcomingReminders by viewModel.upcomingReminders.collectAsState()
                val filteredBills by viewModel.filteredBills.collectAsState()
                val allBills by viewModel.billRepository.bills.collectAsState()
                val selectedFilter by viewModel.selectedFilter.collectAsState()
                val selectedCategory by viewModel.selectedCategory.collectAsState()
                val searchQuery by viewModel.searchQuery.collectAsState()
                val budgetLimit by viewModel.budgetLimit.collectAsState()
                val isAnalyzing by viewModel.isAnalyzing.collectAsState()
                val aiParsedResult by viewModel.aiParsedReceipt.collectAsState()
                val aiInsights by viewModel.aiInsights.collectAsState()
                val isGeneratingInsights by viewModel.isGeneratingInsights.collectAsState()
                val spendingTrends by viewModel.monthlySpendingTrends.collectAsState()
                val selectedTimeRange by viewModel.selectedTimeRange.collectAsState()
                val selectedChartMode by viewModel.selectedChartMode.collectAsState()
                val userMessage by viewModel.userMessage.collectAsState()

                var currentTab by remember { mutableStateOf(MainTab.HOME) }
                var showAiScanSheet by remember { mutableStateOf(false) }
                var showAddEditDialog by remember { mutableStateOf(false) }
                var editingBill by remember { mutableStateOf<BillReceiptItem?>(null) }
                var showAuthProfileDialog by remember { mutableStateOf(false) }

                val snackbarHostState = remember { SnackbarHostState() }
                val aiSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                val coroutineScope = rememberCoroutineScope()

                // Show Snackbar when messages arrive
                LaunchedEffect(userMessage) {
                    userMessage?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearUserMessage()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize().testTag("main_scaffold"),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ReceiptLong,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Bill Tracker",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showAuthProfileDialog = true },
                                    modifier = Modifier.testTag("top_bar_profile_btn")
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        Icon(
                                            imageVector = Icons.Default.AccountCircle,
                                            contentDescription = "Profile & Sync",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF10B981))
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.testTag("bottom_nav_bar")
                        ) {
                            NavigationBarItem(
                                selected = currentTab == MainTab.HOME,
                                onClick = { currentTab = MainTab.HOME },
                                icon = {
                                    Icon(Icons.Default.Home, contentDescription = "Home")
                                },
                                label = { Text(MainTab.HOME.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_home")
                            )

                            NavigationBarItem(
                                selected = currentTab == MainTab.ANALYTICS,
                                onClick = { currentTab = MainTab.ANALYTICS },
                                icon = {
                                    Icon(Icons.Default.Analytics, contentDescription = "Analytics")
                                },
                                label = { Text(MainTab.ANALYTICS.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_analytics")
                            )

                            NavigationBarItem(
                                selected = currentTab == MainTab.REMINDERS,
                                onClick = { currentTab = MainTab.REMINDERS },
                                icon = {
                                    if (upcomingReminders.isNotEmpty()) {
                                        BadgedBox(
                                            badge = {
                                                Badge {
                                                    Text("${upcomingReminders.size}", fontSize = 9.sp)
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.Notifications, contentDescription = "Reminders")
                                        }
                                    } else {
                                        Icon(Icons.Default.Notifications, contentDescription = "Reminders")
                                    }
                                },
                                label = { Text(MainTab.REMINDERS.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_reminders")
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            MainTab.HOME -> {
                                HomeScreen(
                                    overview = overview,
                                    reminders = upcomingReminders,
                                    filteredBills = filteredBills,
                                    selectedFilter = selectedFilter,
                                    selectedCategory = selectedCategory,
                                    searchQuery = searchQuery,
                                    onFilterSelect = { viewModel.selectedFilter.value = it },
                                    onCategorySelect = { viewModel.selectedCategory.value = it },
                                    onSearchChange = { viewModel.searchQuery.value = it },
                                    onMarkAsPaid = { viewModel.markAsPaid(it) },
                                    onToggleReminder = { viewModel.toggleReminder(it) },
                                    onEditBill = {
                                        editingBill = it
                                        showAddEditDialog = true
                                    },
                                    onDeleteBill = { viewModel.deleteBill(it) },
                                    onOpenAiScan = { showAiScanSheet = true },
                                    onOpenAddBill = {
                                        editingBill = null
                                        showAddEditDialog = true
                                    },
                                    onNavigateToAnalytics = { currentTab = MainTab.ANALYTICS }
                                )
                            }

                            MainTab.ANALYTICS -> {
                                AnalyticsScreen(
                                    overview = overview,
                                    allBills = allBills,
                                    spendingTrends = spendingTrends,
                                    selectedTimeRange = selectedTimeRange,
                                    onTimeRangeSelected = { viewModel.selectedTimeRange.value = it },
                                    selectedChartMode = selectedChartMode,
                                    onChartModeSelected = { viewModel.selectedChartMode.value = it },
                                    aiInsights = aiInsights,
                                    isGeneratingInsights = isGeneratingInsights,
                                    onGenerateInsights = { viewModel.generateSpendingInsights() },
                                    onBillClick = {
                                        editingBill = it
                                        showAddEditDialog = true
                                    },
                                    onMarkAsPaid = { viewModel.markAsPaid(it) },
                                    onEditBill = {
                                        editingBill = it
                                        showAddEditDialog = true
                                    },
                                    onDeleteBill = { viewModel.deleteBill(it) },
                                    onToggleReminder = { viewModel.toggleReminder(it) },
                                    onTriggerAlert = { viewModel.triggerBillReminderNow(it) }
                                )
                            }

                            MainTab.REMINDERS -> {
                                RemindersScreen(
                                    bills = allBills,
                                    onMarkAsPaid = { viewModel.markAsPaid(it) },
                                    onEditBill = {
                                        editingBill = it
                                        showAddEditDialog = true
                                    },
                                    onDeleteBill = { viewModel.deleteBill(it) },
                                    onToggleReminder = { viewModel.toggleReminder(it) },
                                    onSendTestNotification = { viewModel.sendTestNotification() },
                                    onTriggerBillAlert = { viewModel.triggerBillReminderNow(it) }
                                )
                            }
                        }
                    }
                }

                // AI Scan Bottom Sheet
                if (showAiScanSheet) {
                    AiScanBottomSheet(
                        sheetState = aiSheetState,
                        isAnalyzing = isAnalyzing,
                        aiParsedResult = aiParsedResult,
                        onDismiss = {
                            showAiScanSheet = false
                            viewModel.clearAiParsedResult()
                        },
                        onAnalyzeText = { viewModel.analyzeReceiptText(it) },
                        onConfirmSave = { bill ->
                            viewModel.saveBill(bill)
                            viewModel.clearAiParsedResult()
                        },
                        onClearResult = { viewModel.clearAiParsedResult() }
                    )
                }

                // Add / Edit Bill Dialog
                if (showAddEditDialog) {
                    AddEditBillDialog(
                        initialBill = editingBill,
                        onDismiss = {
                            showAddEditDialog = false
                            editingBill = null
                        },
                        onSave = { bill ->
                            viewModel.saveBill(bill)
                            showAddEditDialog = false
                            editingBill = null
                        }
                    )
                }

                // Auth & Sync Settings Dialog
                if (showAuthProfileDialog) {
                    AuthProfileDialog(
                        authState = authState,
                        currentBudget = budgetLimit,
                        onBudgetChange = { viewModel.budgetLimit.value = it },
                        onSignInWithEmail = { email, pass ->
                            viewModel.signInWithEmail(email, pass)
                        },
                        onSignUpWithEmail = { name, email, pass ->
                            viewModel.signUpWithEmail(name, email, pass)
                        },
                        onResetPassword = { email ->
                            viewModel.resetPassword(email)
                        },
                        onSignInWithGoogle = {
                            viewModel.signInWithGoogle()
                        },
                        onContinueAsGuest = {
                            viewModel.continueAsGuest()
                        },
                        onSignOut = {
                            viewModel.signOut()
                        },
                        onDismiss = {
                            viewModel.clearAuthMessages()
                            showAuthProfileDialog = false
                        }
                    )
                }
            }
        }
    }
}
