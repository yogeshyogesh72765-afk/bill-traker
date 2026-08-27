package com.example.data.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.model.PaymentStatus
import com.example.data.notification.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BillReminderReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.example.billtracker.ACTION_TRIGGER_REMINDER"
        const val ACTION_MARK_PAID = "com.example.billtracker.ACTION_MARK_PAID"

        const val EXTRA_BILL_ID = "extra_bill_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MERCHANT = "extra_merchant"
        const val EXTRA_AMOUNT = "extra_amount"
        const val EXTRA_CURRENCY = "extra_currency"
        const val EXTRA_DUE_DATE = "extra_due_date"
        const val EXTRA_STATUS = "extra_status"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d("BillReminderReceiver", "Received intent action: $action")

        when (action) {
            ACTION_TRIGGER_REMINDER -> {
                val billId = intent.getStringExtra(EXTRA_BILL_ID) ?: return
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Upcoming Bill"
                val merchant = intent.getStringExtra(EXTRA_MERCHANT) ?: ""
                val amount = intent.getDoubleExtra(EXTRA_AMOUNT, 0.0)
                val currency = intent.getStringExtra(EXTRA_CURRENCY) ?: "$"
                val dueDateMillis = if (intent.hasExtra(EXTRA_DUE_DATE)) intent.getLongExtra(EXTRA_DUE_DATE, 0L) else null
                val statusStr = intent.getStringExtra(EXTRA_STATUS)
                val status = PaymentStatus.fromString(statusStr)

                NotificationHelper.showBillDueNotification(
                    context = context,
                    billId = billId,
                    title = title,
                    merchant = merchant,
                    amount = amount,
                    currency = currency,
                    dueDateMillis = dueDateMillis,
                    status = status
                )
            }

            ACTION_MARK_PAID -> {
                val billId = intent.getStringExtra(EXTRA_BILL_ID) ?: return
                val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
                if (notificationId != 0) {
                    NotificationHelper.cancelNotification(context, notificationId)
                }

                // Update Firestore / local state asynchronously
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val auth = FirebaseAuth.getInstance()
                        val userId = auth.currentUser?.uid ?: "guest_default"
                        val firestore = FirebaseFirestore.getInstance()

                        firestore.collection("users")
                            .document(userId)
                            .collection("bills")
                            .document(billId)
                            .update(
                                mapOf(
                                    "status" to PaymentStatus.PAID.name,
                                    "updatedAt" to System.currentTimeMillis()
                                )
                            )
                        Log.i("BillReminderReceiver", "Bill $billId marked as paid via notification action")
                    } catch (e: Exception) {
                        Log.w("BillReminderReceiver", "Could not update bill in Firestore: ${e.message}")
                    }
                }
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON" -> {
                Log.i("BillReminderReceiver", "Device boot completed. Re-verifying notification channels.")
                NotificationHelper.createNotificationChannels(context)
            }
        }
    }
}
