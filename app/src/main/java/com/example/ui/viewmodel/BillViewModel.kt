package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AuthManager
import com.example.data.auth.UserAuthState
import com.example.data.model.AiParsedReceipt
import com.example.data.model.BillReceiptItem
import com.example.data.model.CategorySummary
import com.example.data.model.ExpenseCategory
import com.example.data.model.MonthlyOverview
import com.example.data.model.PaymentStatus
import com.example.data.model.RecurringFrequency
import com.example.data.notification.BillReminderScheduler
import com.example.data.notification.NotificationHelper
import com.example.data.repository.BillRepository
import com.example.data.service.GeminiReceiptService
import com.example.data.model.ChartDisplayMode
import com.example.data.model.MonthlySpendingBarData
import com.example.data.model.TimeRangeOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class BillFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    PAID("Paid"),
    OVERDUE("Overdue"),
    RECURRING("Subscriptions & Recurring")
}

class BillViewModel(application: Application) : AndroidViewModel(application) {

    val authManager = AuthManager(application.applicationContext)
    val billRepository = BillRepository(viewModelScope)
    private val geminiService = GeminiReceiptService()

    val authState: StateFlow<UserAuthState> = authManager.authState

    val selectedFilter = MutableStateFlow(BillFilter.ALL)
    val selectedCategory = MutableStateFlow<ExpenseCategory?>(null)
    val searchQuery = MutableStateFlow("")
    val budgetLimit = MutableStateFlow(3200.0)
    val selectedTimeRange = MutableStateFlow(TimeRangeOption.LAST_6_MONTHS)
    val selectedChartMode = MutableStateFlow(ChartDisplayMode.TOTAL)

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _aiParsedReceipt = MutableStateFlow<AiParsedReceipt?>(null)
    val aiParsedReceipt: StateFlow<AiParsedReceipt?> = _aiParsedReceipt.asStateFlow()

    private val _aiInsights = MutableStateFlow("Tap 'Generate Insights' to analyze your monthly spending patterns and identify recurring cost savings.")
    val aiInsights: StateFlow<String> = _aiInsights.asStateFlow()

    private val _isGeneratingInsights = MutableStateFlow(false)
    val isGeneratingInsights: StateFlow<Boolean> = _isGeneratingInsights.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    init {
        NotificationHelper.createNotificationChannels(application.applicationContext)

        viewModelScope.launch {
            authManager.authState.collect { auth ->
                billRepository.bindUser(auth.currentUserId)
            }
        }

        viewModelScope.launch {
            billRepository.bills.collect { bills ->
                BillReminderScheduler.syncAllReminders(getApplication<Application>().applicationContext, bills)
            }
        }
    }

    val filteredBills: StateFlow<List<BillReceiptItem>> = combine(
        billRepository.bills,
        selectedFilter,
        selectedCategory,
        searchQuery
    ) { bills, filter, category, query ->
        bills.filter { bill ->
            val matchesFilter = when (filter) {
                BillFilter.ALL -> true
                BillFilter.PENDING -> bill.status == PaymentStatus.PENDING
                BillFilter.PAID -> bill.status == PaymentStatus.PAID
                BillFilter.OVERDUE -> bill.status == PaymentStatus.OVERDUE
                BillFilter.RECURRING -> bill.isRecurring
            }

            val matchesCategory = category == null || bill.category == category

            val matchesQuery = query.isBlank() ||
                bill.title.contains(query, ignoreCase = true) ||
                bill.merchant.contains(query, ignoreCase = true) ||
                bill.notes.contains(query, ignoreCase = true) ||
                bill.category.displayName.contains(query, ignoreCase = true)

            matchesFilter && matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlyOverview: StateFlow<MonthlyOverview> = combine(
        billRepository.bills,
        budgetLimit
    ) { bills, budget ->
        val cal = Calendar.getInstance()
        val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        val currentMonthName = monthFormat.format(cal.time)
        val currentYear = cal.get(Calendar.YEAR)

        val totalExpenses = bills.sumOf { it.amount }
        val totalPaid = bills.filter { it.status == PaymentStatus.PAID }.sumOf { it.amount }
        val totalPending = bills.filter { it.status == PaymentStatus.PENDING }.sumOf { it.amount }
        val totalOverdue = bills.filter { it.status == PaymentStatus.OVERDUE }.sumOf { it.amount }

        val categoryGroups = bills.groupBy { it.category }
        val categorySummaries = ExpenseCategory.entries.map { cat ->
            val catBills = categoryGroups[cat] ?: emptyList()
            val catAmount = catBills.sumOf { it.amount }
            val pct = if (totalExpenses > 0) (catAmount / totalExpenses).toFloat() else 0f
            CategorySummary(
                category = cat,
                totalAmount = catAmount,
                count = catBills.size,
                percentage = pct
            )
        }.filter { it.totalAmount > 0 }.sortedByDescending { it.totalAmount }

        MonthlyOverview(
            monthName = currentMonthName,
            year = currentYear,
            totalExpenses = totalExpenses,
            totalPaid = totalPaid,
            totalPending = totalPending,
            totalOverdue = totalOverdue,
            categorySummaries = categorySummaries,
            budgetLimit = budget
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        MonthlyOverview(
            monthName = "Current Month",
            year = 2026,
            totalExpenses = 0.0,
            totalPaid = 0.0,
            totalPending = 0.0,
            totalOverdue = 0.0,
            categorySummaries = emptyList()
        )
    )

    val upcomingReminders: StateFlow<List<BillReceiptItem>> = billRepository.bills.combine(
        MutableStateFlow(Unit)
    ) { bills, _ ->
        val now = System.currentTimeMillis()
        bills.filter { bill ->
            bill.reminderEnabled && bill.dueDateMillis != null && bill.status != PaymentStatus.PAID
        }.sortedBy { it.dueDateMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlySpendingTrends: StateFlow<List<MonthlySpendingBarData>> = combine(
        billRepository.bills,
        selectedTimeRange
    ) { bills, timeRange ->
        val cal = Calendar.getInstance()
        val currentMonth = cal.get(Calendar.MONTH)
        val currentYear = cal.get(Calendar.YEAR)

        if (timeRange == TimeRangeOption.LAST_4_WEEKS) {
            // Weekly breakdown for the last 4 weeks
            val result = mutableListOf<MonthlySpendingBarData>()
            for (w in 3 downTo 0) {
                val weekCalStart = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, -w * 7)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val weekCalEnd = Calendar.getInstance().apply {
                    timeInMillis = weekCalStart.timeInMillis
                    add(Calendar.DAY_OF_YEAR, 7)
                }
                val startMs = weekCalStart.timeInMillis
                val endMs = weekCalEnd.timeInMillis

                val weekBills = bills.filter { bill ->
                    val t = bill.dueDateMillis ?: bill.dateMillis
                    t in startMs until endMs
                }

                val total = weekBills.sumOf { it.amount }
                val paid = weekBills.filter { it.status == PaymentStatus.PAID }.sumOf { it.amount }
                val pending = weekBills.filter { it.status == PaymentStatus.PENDING }.sumOf { it.amount }
                val overdue = weekBills.filter { it.status == PaymentStatus.OVERDUE }.sumOf { it.amount }

                val catMap = mutableMapOf<ExpenseCategory, Double>()
                weekBills.forEach {
                    catMap[it.category] = (catMap[it.category] ?: 0.0) + it.amount
                }

                val weekLabel = if (w == 0) "This Wk" else "Wk -${w}"
                val fullLabel = SimpleDateFormat("MMM d", Locale.getDefault()).format(weekCalStart.time) + " - " +
                                SimpleDateFormat("MMM d", Locale.getDefault()).format(weekCalEnd.time)

                result.add(
                    MonthlySpendingBarData(
                        id = "week_$w",
                        label = weekLabel,
                        fullLabel = fullLabel,
                        totalAmount = total,
                        paidAmount = paid,
                        pendingAmount = pending,
                        overdueAmount = overdue,
                        billCount = weekBills.size,
                        categoryBreakdown = catMap,
                        isCurrentPeriod = (w == 0)
                    )
                )
            }
            result
        } else {
            // Monthly breakdown (6 or 12 months)
            val monthCount = timeRange.monthsCount
            val rawList = mutableListOf<MonthlySpendingBarData>()

            for (i in (monthCount - 1) downTo 0) {
                val targetCal = Calendar.getInstance().apply {
                    add(Calendar.MONTH, -i)
                }
                val targetM = targetCal.get(Calendar.MONTH)
                val targetY = targetCal.get(Calendar.YEAR)
                val shortLabel = SimpleDateFormat("MMM", Locale.getDefault()).format(targetCal.time)
                val fullLabel = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(targetCal.time)

                val matchedBills = bills.filter { bill ->
                    val bCal = Calendar.getInstance().apply {
                        timeInMillis = bill.dueDateMillis ?: bill.dateMillis
                    }
                    bCal.get(Calendar.MONTH) == targetM && bCal.get(Calendar.YEAR) == targetY
                }

                val isCurrent = (i == 0)
                val total = matchedBills.sumOf { it.amount }
                val paid = matchedBills.filter { it.status == PaymentStatus.PAID }.sumOf { it.amount }
                val pending = matchedBills.filter { it.status == PaymentStatus.PENDING }.sumOf { it.amount }
                val overdue = matchedBills.filter { it.status == PaymentStatus.OVERDUE }.sumOf { it.amount }

                val catMap = mutableMapOf<ExpenseCategory, Double>()
                matchedBills.forEach {
                    catMap[it.category] = (catMap[it.category] ?: 0.0) + it.amount
                }

                rawList.add(
                    MonthlySpendingBarData(
                        id = "$targetY-$targetM",
                        label = shortLabel,
                        fullLabel = fullLabel,
                        totalAmount = total,
                        paidAmount = paid,
                        pendingAmount = pending,
                        overdueAmount = overdue,
                        billCount = matchedBills.size,
                        categoryBreakdown = catMap,
                        isCurrentPeriod = isCurrent
                    )
                )
            }

            // Calculate change percentage from previous bar
            val enrichedList = rawList.mapIndexed { idx, bar ->
                val prev = if (idx > 0) rawList[idx - 1] else null
                val changePct = if (prev != null && prev.totalAmount > 0) {
                    ((bar.totalAmount - prev.totalAmount) / prev.totalAmount) * 100.0
                } else null

                bar.copy(changePercentFromPrev = changePct)
            }

            enrichedList
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveBill(bill: BillReceiptItem) {
        viewModelScope.launch {
            billRepository.saveBill(bill)
            _userMessage.value = "Saved bill: ${bill.title}"
        }
    }

    fun deleteBill(billId: String) {
        viewModelScope.launch {
            billRepository.deleteBill(billId)
            _userMessage.value = "Bill deleted"
        }
    }

    fun markAsPaid(billId: String) {
        viewModelScope.launch {
            billRepository.markAsPaid(billId)
            _userMessage.value = "Marked bill as Paid! 🎉"
        }
    }

    fun toggleReminder(billId: String) {
        viewModelScope.launch {
            billRepository.toggleReminder(billId)
        }
    }

    fun analyzeReceiptText(rawText: String) {
        if (rawText.isBlank()) return
        viewModelScope.launch {
            _isAnalyzing.value = true
            val result = geminiService.parseReceiptOrBillText(rawText)
            result.onSuccess { parsed ->
                _aiParsedReceipt.value = parsed
                _userMessage.value = "AI parsed: ${parsed.merchant} ($${String.format(Locale.US, "%.2f", parsed.amount)})"
            }.onFailure {
                _userMessage.value = "Could not parse receipt text. Please verify format."
            }
            _isAnalyzing.value = false
        }
    }

    fun clearAiParsedResult() {
        _aiParsedReceipt.value = null
    }

    fun generateSpendingInsights() {
        viewModelScope.launch {
            _isGeneratingInsights.value = true
            val overview = monthlyOverview.value
            val bills = billRepository.bills.value
            val result = geminiService.generateMonthlySpendingInsights(
                monthName = overview.monthName,
                totalExpenses = overview.totalExpenses,
                bills = bills
            )
            _aiInsights.value = result
            _isGeneratingInsights.value = false
        }
    }

    fun signInWithEmail(email: String, pass: String) {
        viewModelScope.launch {
            val result = authManager.signInWithEmail(email, pass)
            result.onSuccess {
                _userMessage.value = "Welcome back, ${authManager.authState.value.effectiveName}!"
            }.onFailure {
                _userMessage.value = authManager.authState.value.errorMessage ?: "Sign in failed"
            }
        }
    }

    fun signUpWithEmail(name: String, email: String, pass: String) {
        viewModelScope.launch {
            val result = authManager.signUpWithEmail(name, email, pass)
            result.onSuccess {
                _userMessage.value = "Account created & synced privately! 🎉"
            }.onFailure {
                _userMessage.value = authManager.authState.value.errorMessage ?: "Sign up failed"
            }
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            val result = authManager.resetPassword(email)
            result.onSuccess {
                _userMessage.value = "Password reset link sent to $email"
            }.onFailure {
                _userMessage.value = authManager.authState.value.errorMessage ?: "Reset failed"
            }
        }
    }

    fun signInWithGoogle(webClientId: String = "") {
        viewModelScope.launch {
            val result = authManager.signInWithGoogle(webClientId)
            result.onSuccess {
                _userMessage.value = "Signed in as ${authManager.authState.value.effectiveName}"
            }
        }
    }

    fun continueAsGuest() {
        authManager.continueAsGuest()
        _userMessage.value = "Switched to local guest mode"
    }

    fun clearAuthMessages() {
        authManager.clearMessages()
    }

    fun sendTestNotification() {
        NotificationHelper.showTestNotification(getApplication<Application>().applicationContext)
        _userMessage.value = "🔔 Test reminder notification triggered!"
    }

    fun triggerBillReminderNow(bill: BillReceiptItem) {
        NotificationHelper.showBillDueNotification(
            context = getApplication<Application>().applicationContext,
            billId = bill.id,
            title = bill.title,
            merchant = bill.merchant,
            amount = bill.amount,
            currency = bill.currency,
            dueDateMillis = bill.dueDateMillis,
            status = bill.status
        )
        _userMessage.value = "🔔 Notification alert sent for ${bill.title}"
    }

    fun signOut() {
        authManager.signOut()
        _userMessage.value = "Signed out"
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }
}
