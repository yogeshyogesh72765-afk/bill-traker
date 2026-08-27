package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.UUID

enum class ExpenseCategory(
    val displayName: String,
    val color: Color,
    val hexColor: Long
) {
    UTILITIES("Utilities", Color(0xFFF59E0B), 0xFFF59E0B),
    GROCERIES("Groceries", Color(0xFF10B981), 0xFF10B981),
    HOUSING("Housing & Rent", Color(0xFF6366F1), 0xFF6366F1),
    DINING("Dining & Food", Color(0xFFF97316), 0xFFF97316),
    SUBSCRIPTIONS("Subscriptions", Color(0xFF8B5CF6), 0xFF8B5CF6),
    TRANSPORTATION("Transportation", Color(0xFF06B6D4), 0xFF06B6D4),
    HEALTHCARE("Healthcare", Color(0xFFEC4899), 0xFFEC4899),
    ENTERTAINMENT("Entertainment", Color(0xFF3B82F6), 0xFF3B82F6),
    SHOPPING("Shopping", Color(0xFF14B8A6), 0xFF14B8A6),
    OTHER("Other", Color(0xFF64748B), 0xFF64748B);

    fun getIcon(): ImageVector = when (this) {
        UTILITIES -> Icons.Default.Bolt
        GROCERIES -> Icons.Default.ShoppingCart
        HOUSING -> Icons.Default.Home
        DINING -> Icons.Default.Restaurant
        SUBSCRIPTIONS -> Icons.Default.Subscriptions
        TRANSPORTATION -> Icons.Default.DirectionsCar
        HEALTHCARE -> Icons.Default.LocalHospital
        ENTERTAINMENT -> Icons.Default.Movie
        SHOPPING -> Icons.Default.Receipt
        OTHER -> Icons.Default.MoreHoriz
    }

    companion object {
        fun fromString(name: String?): ExpenseCategory {
            if (name == null) return OTHER
            val cleaned = name.trim().uppercase()
            return entries.firstOrNull { 
                it.name == cleaned || it.displayName.uppercase().contains(cleaned) || cleaned.contains(it.name)
            } ?: when {
                cleaned.contains("ELECTRIC") || cleaned.contains("WATER") || cleaned.contains("POWER") || cleaned.contains("INTERNET") || cleaned.contains("GAS") -> UTILITIES
                cleaned.contains("FOOD") || cleaned.contains("MARKET") || cleaned.contains("GROCERY") -> GROCERIES
                cleaned.contains("RENT") || cleaned.contains("MORTGAGE") || cleaned.contains("HOME") -> HOUSING
                cleaned.contains("RESTAURANT") || cleaned.contains("CAFE") || cleaned.contains("COFFEE") || cleaned.contains("DINNER") -> DINING
                cleaned.contains("NETFLIX") || cleaned.contains("SPOTIFY") || cleaned.contains("SUBSCRIPTION") || cleaned.contains("YOUTUBE") || cleaned.contains("APPLE") || cleaned.contains("MEMBERSHIP") -> SUBSCRIPTIONS
                cleaned.contains("UBER") || cleaned.contains("FUEL") || cleaned.contains("CAR") || cleaned.contains("GASOLINE") || cleaned.contains("TRANSIT") -> TRANSPORTATION
                cleaned.contains("PHARMACY") || cleaned.contains("DOCTOR") || cleaned.contains("MEDICAL") || cleaned.contains("HEALTH") -> HEALTHCARE
                cleaned.contains("MOVIE") || cleaned.contains("GAME") || cleaned.contains("STREAM") -> ENTERTAINMENT
                else -> OTHER
            }
        }
    }
}

enum class PaymentStatus(val displayName: String, val color: Color) {
    PENDING("Pending", Color(0xFFF59E0B)),
    PAID("Paid", Color(0xFF10B981)),
    OVERDUE("Overdue", Color(0xFFEF4444));

    companion object {
        fun fromString(status: String?): PaymentStatus {
            return entries.firstOrNull { it.name.equals(status, ignoreCase = true) } ?: PENDING
        }
    }
}

enum class RecurringFrequency(val displayName: String) {
    ONE_TIME("One-time"),
    MONTHLY("Monthly"),
    WEEKLY("Weekly"),
    YEARLY("Yearly");

    companion object {
        fun fromString(freq: String?): RecurringFrequency {
            return entries.firstOrNull { it.name.equals(freq, ignoreCase = true) } ?: ONE_TIME
        }
    }
}

data class BillReceiptItem(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val title: String = "",
    val merchant: String = "",
    val amount: Double = 0.0,
    val currency: String = "$",
    val category: ExpenseCategory = ExpenseCategory.OTHER,
    val dateMillis: Long = System.currentTimeMillis(),
    val dueDateMillis: Long? = null,
    val status: PaymentStatus = PaymentStatus.PENDING,
    val isRecurring: Boolean = false,
    val frequency: RecurringFrequency = RecurringFrequency.ONE_TIME,
    val reminderEnabled: Boolean = true,
    val notes: String = "",
    val rawReceiptText: String? = null,
    val paymentMethod: String = "Credit Card",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    // Firestore conversion map
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "userId" to userId,
            "title" to title,
            "merchant" to merchant,
            "amount" to amount,
            "currency" to currency,
            "category" to category.name,
            "dateMillis" to dateMillis,
            "dueDateMillis" to dueDateMillis,
            "status" to status.name,
            "isRecurring" to isRecurring,
            "frequency" to frequency.name,
            "reminderEnabled" to reminderEnabled,
            "notes" to notes,
            "rawReceiptText" to rawReceiptText,
            "paymentMethod" to paymentMethod,
            "createdAt" to createdAt,
            "updatedAt" to updatedAt
        )
    }

    companion object {
        fun fromMap(id: String, map: Map<String, Any?>): BillReceiptItem {
            return BillReceiptItem(
                id = (map["id"] as? String) ?: id,
                userId = (map["userId"] as? String) ?: "",
                title = (map["title"] as? String) ?: "",
                merchant = (map["merchant"] as? String) ?: "",
                amount = (map["amount"] as? Number)?.toDouble() ?: 0.0,
                currency = (map["currency"] as? String) ?: "$",
                category = ExpenseCategory.fromString(map["category"] as? String),
                dateMillis = (map["dateMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                dueDateMillis = (map["dueDateMillis"] as? Number)?.toLong(),
                status = PaymentStatus.fromString(map["status"] as? String),
                isRecurring = (map["isRecurring"] as? Boolean) ?: false,
                frequency = RecurringFrequency.fromString(map["frequency"] as? String),
                reminderEnabled = (map["reminderEnabled"] as? Boolean) ?: true,
                notes = (map["notes"] as? String) ?: "",
                rawReceiptText = map["rawReceiptText"] as? String,
                paymentMethod = (map["paymentMethod"] as? String) ?: "Credit Card",
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }
    }
}

data class CategorySummary(
    val category: ExpenseCategory,
    val totalAmount: Double,
    val count: Int,
    val percentage: Float
)

enum class TimeRangeOption(val label: String, val monthsCount: Int) {
    LAST_6_MONTHS("6 Months", 6),
    LAST_12_MONTHS("12 Months", 12),
    LAST_4_WEEKS("4 Weeks", 1)
}

enum class ChartDisplayMode(val label: String) {
    TOTAL("Total"),
    STACKED_CATEGORY("By Category"),
    STATUS("Paid vs Pending")
}

data class MonthlySpendingBarData(
    val id: String,
    val label: String,
    val fullLabel: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val pendingAmount: Double,
    val overdueAmount: Double,
    val billCount: Int,
    val categoryBreakdown: Map<ExpenseCategory, Double> = emptyMap(),
    val isCurrentPeriod: Boolean = false,
    val changePercentFromPrev: Double? = null
)

data class MonthlyOverview(
    val monthName: String,
    val year: Int,
    val totalExpenses: Double,
    val totalPaid: Double,
    val totalPending: Double,
    val totalOverdue: Double,
    val categorySummaries: List<CategorySummary>,
    val budgetLimit: Double = 3500.0
)

data class AiParsedReceipt(
    val title: String,
    val merchant: String,
    val amount: Double,
    val category: ExpenseCategory,
    val dueDateMillis: Long?,
    val isRecurring: Boolean,
    val frequency: RecurringFrequency,
    val extractedItems: List<String>,
    val notes: String,
    val aiConfidence: Float,
    val insight: String
)
