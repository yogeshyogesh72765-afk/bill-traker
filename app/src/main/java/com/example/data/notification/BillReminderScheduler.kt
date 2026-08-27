package com.example.data.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.model.BillReceiptItem
import com.example.data.model.PaymentStatus
import com.example.data.receiver.BillReminderReceiver
import java.util.Calendar

object BillReminderScheduler {

    private const val TAG = "BillReminderScheduler"

    fun scheduleRemindersForBill(context: Context, bill: BillReceiptItem) {
        if (!bill.reminderEnabled || bill.status == PaymentStatus.PAID || bill.dueDateMillis == null) {
            cancelRemindersForBill(context, bill.id)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val dueDateMillis = bill.dueDateMillis

        // 1. Due Date Reminder (Morning at 9:00 AM on due day)
        val dueDayMorning = getMorningTrigger(dueDateMillis)
        if (dueDayMorning > now) {
            setAlarm(context, alarmManager, bill, dueDayMorning, requestCode = getRequestCode(bill.id, 0))
        } else if (dueDateMillis > now) {
            // Due today in the afternoon/evening -> trigger in 5 minutes
            setAlarm(context, alarmManager, bill, now + 5 * 60 * 1000L, requestCode = getRequestCode(bill.id, 0))
        }

        // 2. 1-Day Advance Reminder (Morning at 9:00 AM 1 day prior)
        val oneDayBefore = dueDateMillis - (24 * 60 * 60 * 1000L)
        val oneDayMorning = getMorningTrigger(oneDayBefore)
        if (oneDayMorning > now) {
            setAlarm(context, alarmManager, bill, oneDayMorning, requestCode = getRequestCode(bill.id, 1))
        }

        // 3. 3-Day Advance Reminder (Morning at 9:00 AM 3 days prior)
        val threeDaysBefore = dueDateMillis - (3 * 24 * 60 * 60 * 1000L)
        val threeDaysMorning = getMorningTrigger(threeDaysBefore)
        if (threeDaysMorning > now) {
            setAlarm(context, alarmManager, bill, threeDaysMorning, requestCode = getRequestCode(bill.id, 2))
        }

        Log.d(TAG, "Scheduled reminders for bill: ${bill.title} (${bill.id})")
    }

    fun cancelRemindersForBill(context: Context, billId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        for (offset in 0..2) {
            val intent = Intent(context, BillReminderReceiver::class.java).apply {
                action = BillReminderReceiver.ACTION_TRIGGER_REMINDER
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCode(billId, offset),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
        Log.d(TAG, "Cancelled reminders for bill: $billId")
    }

    fun syncAllReminders(context: Context, bills: List<BillReceiptItem>) {
        bills.forEach { bill ->
            if (bill.reminderEnabled && bill.status != PaymentStatus.PAID && bill.dueDateMillis != null) {
                scheduleRemindersForBill(context, bill)
            } else {
                cancelRemindersForBill(context, bill.id)
            }
        }
    }

    private fun setAlarm(
        context: Context,
        alarmManager: AlarmManager,
        bill: BillReceiptItem,
        triggerAtMillis: Long,
        requestCode: Int
    ) {
        val intent = Intent(context, BillReminderReceiver::class.java).apply {
            action = BillReminderReceiver.ACTION_TRIGGER_REMINDER
            putExtra(BillReminderReceiver.EXTRA_BILL_ID, bill.id)
            putExtra(BillReminderReceiver.EXTRA_TITLE, bill.title)
            putExtra(BillReminderReceiver.EXTRA_MERCHANT, bill.merchant)
            putExtra(BillReminderReceiver.EXTRA_AMOUNT, bill.amount)
            putExtra(BillReminderReceiver.EXTRA_CURRENCY, bill.currency)
            putExtra(BillReminderReceiver.EXTRA_DUE_DATE, bill.dueDateMillis ?: 0L)
            putExtra(BillReminderReceiver.EXTRA_STATUS, bill.status.name)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                    } else {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to schedule alarm for ${bill.title}: ${e.message}")
        }
    }

    private fun getMorningTrigger(targetMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = targetMillis
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun getRequestCode(billId: String, offset: Int): Int {
        return (Math.abs(billId.hashCode()) % 100000) * 10 + offset
    }
}
