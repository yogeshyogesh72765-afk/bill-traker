package com.example.data.repository

import android.util.Log
import com.example.data.model.BillReceiptItem
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentStatus
import com.example.data.model.RecurringFrequency
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.UUID

class BillRepository(
    private val coroutineScope: CoroutineScope
) {
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    
    private val _bills = MutableStateFlow<List<BillReceiptItem>>(emptyList())
    val bills: StateFlow<List<BillReceiptItem>> = _bills.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private var activeListener: ListenerRegistration? = null
    private var currentUserId: String = "guest_default"

    init {
        // Initialize with default sample data so user immediately sees categorized expenses and reminders
        _bills.value = generateSampleBills(currentUserId)
    }

    fun bindUser(userId: String) {
        if (currentUserId == userId && activeListener != null) {
            return
        }

        val previousBills = _bills.value
        val isFirstInit = activeListener == null && currentUserId == "guest_default"
        currentUserId = userId
        activeListener?.remove()

        try {
            _syncing.value = true
            val billsCollection = firestore.collection("users").document(userId).collection("bills")
            
            activeListener = billsCollection.addSnapshotListener { snapshot, error ->
                _syncing.value = false
                if (error != null) {
                    Log.w("BillRepository", "Firestore listen failed: ${error.message}. Using local cache.")
                    return@addSnapshotListener
                }

                if (snapshot != null && !snapshot.isEmpty) {
                    val remoteBills = snapshot.documents.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        BillReceiptItem.fromMap(doc.id, data)
                    }
                    _bills.value = remoteBills.sortedByDescending { it.dateMillis }
                } else if (snapshot != null && snapshot.isEmpty) {
                    // If user has previous local bills, migrate them to their private cloud
                    if (previousBills.isNotEmpty() && !isFirstInit) {
                        coroutineScope.launch(Dispatchers.IO) {
                            migrateBillsToUser(userId, previousBills)
                        }
                    } else if (_bills.value.isEmpty()) {
                        // Seed initial demo data for new user
                        coroutineScope.launch(Dispatchers.IO) {
                            seedInitialDataForUser(userId)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("BillRepository", "Firestore binding error: ${e.message}")
            _syncing.value = false
        }
    }

    private suspend fun migrateBillsToUser(userId: String, itemsToMigrate: List<BillReceiptItem>) {
        val updated = itemsToMigrate.map { it.copy(userId = userId) }
        _bills.value = updated
        try {
            val batch = firestore.batch()
            updated.forEach { item ->
                val doc = firestore.collection("users").document(userId).collection("bills").document(item.id)
                batch.set(doc, item.toMap())
            }
            batch.commit().await()
            Log.i("BillRepository", "Successfully migrated ${updated.size} bills to user $userId")
        } catch (e: Exception) {
            Log.w("BillRepository", "Error migrating bills to cloud: ${e.message}")
        }
    }

    suspend fun saveBill(bill: BillReceiptItem) = withContext(Dispatchers.IO) {
        val updatedBill = bill.copy(
            userId = currentUserId,
            updatedAt = System.currentTimeMillis()
        )
        
        // Update local state immediately for snappy UI
        val currentList = _bills.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == updatedBill.id }
        if (index >= 0) {
            currentList[index] = updatedBill
        } else {
            currentList.add(0, updatedBill)
        }
        _bills.value = currentList.sortedByDescending { it.dateMillis }

        // Sync to Firestore
        try {
            firestore.collection("users")
                .document(currentUserId)
                .collection("bills")
                .document(updatedBill.id)
                .set(updatedBill.toMap())
                .await()
        } catch (e: Exception) {
            Log.w("BillRepository", "Failed to sync bill to Firestore: ${e.message}")
        }
    }

    suspend fun deleteBill(billId: String) = withContext(Dispatchers.IO) {
        // Update local state
        _bills.value = _bills.value.filter { it.id != billId }

        // Sync to Firestore
        try {
            firestore.collection("users")
                .document(currentUserId)
                .collection("bills")
                .document(billId)
                .delete()
                .await()
        } catch (e: Exception) {
            Log.w("BillRepository", "Failed to delete bill from Firestore: ${e.message}")
        }
    }

    suspend fun markAsPaid(billId: String) = withContext(Dispatchers.IO) {
        val target = _bills.value.find { it.id == billId } ?: return@withContext
        val updated = target.copy(
            status = PaymentStatus.PAID,
            updatedAt = System.currentTimeMillis()
        )
        saveBill(updated)
    }

    suspend fun toggleReminder(billId: String) = withContext(Dispatchers.IO) {
        val target = _bills.value.find { it.id == billId } ?: return@withContext
        val updated = target.copy(
            reminderEnabled = !target.reminderEnabled,
            updatedAt = System.currentTimeMillis()
        )
        saveBill(updated)
    }

    private suspend fun seedInitialDataForUser(userId: String) {
        val sampleList = generateSampleBills(userId)
        _bills.value = sampleList
        try {
            val batch = firestore.batch()
            sampleList.forEach { item ->
                val doc = firestore.collection("users").document(userId).collection("bills").document(item.id)
                batch.set(doc, item.toMap())
            }
            batch.commit().await()
        } catch (e: Exception) {
            Log.w("BillRepository", "Error seeding Firestore batch: ${e.message}")
        }
    }

    companion object {
        fun generateSampleBills(userId: String): List<BillReceiptItem> {
            val now = Calendar.getInstance()

            val dueIn2Days = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 2) }.timeInMillis
            val dueIn5Days = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 5) }.timeInMillis
            val dueTomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
            val overdue2Days = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -2) }.timeInMillis
            val paidLastWeek = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -7) }.timeInMillis
            val paidYesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.timeInMillis
            val paid2WeeksAgo = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -14) }.timeInMillis

            return listOf(
                BillReceiptItem(
                    id = "bill_1",
                    userId = userId,
                    title = "Electric & Energy Bill",
                    merchant = "Pacific Gas & Electric",
                    amount = 148.50,
                    category = ExpenseCategory.UTILITIES,
                    dateMillis = paidYesterday,
                    dueDateMillis = dueTomorrow,
                    status = PaymentStatus.PENDING,
                    isRecurring = true,
                    frequency = RecurringFrequency.MONTHLY,
                    reminderEnabled = true,
                    notes = "Monthly residential power bill. Tier 2 usage.",
                    paymentMethod = "Auto-pay (Bank)"
                ),
                BillReceiptItem(
                    id = "bill_2",
                    userId = userId,
                    title = "High-Speed Fiber Internet",
                    merchant = "AT&T Fiber",
                    amount = 75.00,
                    category = ExpenseCategory.UTILITIES,
                    dateMillis = paidYesterday,
                    dueDateMillis = dueIn2Days,
                    status = PaymentStatus.PENDING,
                    isRecurring = true,
                    frequency = RecurringFrequency.MONTHLY,
                    reminderEnabled = true,
                    notes = "1000 Mbps Fiber connection",
                    paymentMethod = "Credit Card"
                ),
                BillReceiptItem(
                    id = "bill_3",
                    userId = userId,
                    title = "Cloud Media Streaming",
                    merchant = "Netflix 4K UHD",
                    amount = 22.99,
                    category = ExpenseCategory.SUBSCRIPTIONS,
                    dateMillis = paidYesterday,
                    dueDateMillis = dueIn5Days,
                    status = PaymentStatus.PENDING,
                    isRecurring = true,
                    frequency = RecurringFrequency.MONTHLY,
                    reminderEnabled = true,
                    notes = "Family 4-screen plan",
                    paymentMethod = "Credit Card"
                ),
                BillReceiptItem(
                    id = "bill_4",
                    userId = userId,
                    title = "Water & Trash Service",
                    merchant = "Municipal Water Utility",
                    amount = 89.20,
                    category = ExpenseCategory.UTILITIES,
                    dateMillis = overdue2Days,
                    dueDateMillis = overdue2Days,
                    status = PaymentStatus.OVERDUE,
                    isRecurring = true,
                    frequency = RecurringFrequency.MONTHLY,
                    reminderEnabled = true,
                    notes = "Past due date! Please pay promptly to avoid penalty.",
                    paymentMethod = "Bank Debit"
                ),
                BillReceiptItem(
                    id = "bill_5",
                    userId = userId,
                    title = "Weekly Grocery Restock",
                    merchant = "Trader Joe's",
                    amount = 134.82,
                    category = ExpenseCategory.GROCERIES,
                    dateMillis = paidLastWeek,
                    dueDateMillis = null,
                    status = PaymentStatus.PAID,
                    isRecurring = false,
                    frequency = RecurringFrequency.ONE_TIME,
                    reminderEnabled = false,
                    notes = "Organic produce, pantry staples, coffee beans",
                    paymentMethod = "Apple Pay"
                ),
                BillReceiptItem(
                    id = "bill_6",
                    userId = userId,
                    title = "Apartment Rent",
                    merchant = "Oakridge Residences",
                    amount = 1850.00,
                    category = ExpenseCategory.HOUSING,
                    dateMillis = paid2WeeksAgo,
                    dueDateMillis = paid2WeeksAgo,
                    status = PaymentStatus.PAID,
                    isRecurring = true,
                    frequency = RecurringFrequency.MONTHLY,
                    reminderEnabled = true,
                    notes = "Unit #402 rent payment",
                    paymentMethod = "ACH Transfer"
                ),
                BillReceiptItem(
                    id = "bill_7",
                    userId = userId,
                    title = "Dinner & Drinks",
                    merchant = "Bella Italia Bistro",
                    amount = 68.40,
                    category = ExpenseCategory.DINING,
                    dateMillis = paidLastWeek,
                    dueDateMillis = null,
                    status = PaymentStatus.PAID,
                    isRecurring = false,
                    frequency = RecurringFrequency.ONE_TIME,
                    reminderEnabled = false,
                    notes = "Dinner with friends - 2 pastas & dessert",
                    paymentMethod = "Credit Card"
                ),
                BillReceiptItem(
                    id = "bill_8",
                    userId = userId,
                    title = "Health Insurance Premium",
                    merchant = "BlueCross BlueShield",
                    amount = 320.00,
                    category = ExpenseCategory.HEALTHCARE,
                    dateMillis = paid2WeeksAgo,
                    dueDateMillis = paid2WeeksAgo,
                    status = PaymentStatus.PAID,
                    isRecurring = true,
                    frequency = RecurringFrequency.MONTHLY,
                    reminderEnabled = true,
                    notes = "Monthly health & dental insurance",
                    paymentMethod = "Auto-pay"
                )
            )
        }
    }
}
