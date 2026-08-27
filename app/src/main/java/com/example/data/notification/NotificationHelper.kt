package com.example.data.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.PaymentStatus
import com.example.data.receiver.BillReminderReceiver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotificationHelper {

    const val CHANNEL_BILL_REMINDERS = "channel_bill_reminders"
    const val CHANNEL_URGENT_ALERTS = "channel_urgent_alerts"

    const val NOTIFICATION_ID_BASE = 1000
    const val TEST_NOTIFICATION_ID = 9999

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // General Bill Reminders Channel
            val reminderChannel = NotificationChannel(
                CHANNEL_BILL_REMINDERS,
                "Bill Due Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for upcoming and recurring bill deadlines"
                enableLights(true)
                lightColor = AndroidColor.GREEN
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
                setShowBadge(true)
            }

            // Urgent & Overdue Channel
            val urgentChannel = NotificationChannel(
                CHANNEL_URGENT_ALERTS,
                "Urgent & Overdue Bills",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical alerts for overdue bills and bills due today"
                enableLights(true)
                lightColor = AndroidColor.RED
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
                setShowBadge(true)
            }

            notificationManager.createNotificationChannel(reminderChannel)
            notificationManager.createNotificationChannel(urgentChannel)
        }
    }

    fun showBillDueNotification(
        context: Context,
        billId: String,
        title: String,
        merchant: String,
        amount: Double,
        currency: String = "$",
        dueDateMillis: Long?,
        status: PaymentStatus = PaymentStatus.PENDING
    ) {
        createNotificationChannels(context)

        val notificationId = generateNotificationId(billId)
        val isOverdue = status == PaymentStatus.OVERDUE || (dueDateMillis != null && dueDateMillis < System.currentTimeMillis())
        val channelId = if (isOverdue) CHANNEL_URGENT_ALERTS else CHANNEL_BILL_REMINDERS

        // Open App Intent
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAVIGATE_TO", "REMINDERS")
            putExtra("EXTRA_BILL_ID", billId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Mark as Paid Action Intent
        val markPaidIntent = Intent(context, BillReminderReceiver::class.java).apply {
            action = BillReminderReceiver.ACTION_MARK_PAID
            putExtra(BillReminderReceiver.EXTRA_BILL_ID, billId)
            putExtra(BillReminderReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val markPaidPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 1,
            markPaidIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedAmount = String.format(Locale.US, "%s%.2f", currency, amount)
        val displayMerchant = if (merchant.isNotBlank() && merchant != title) " ($merchant)" else ""

        val dueText = if (dueDateMillis != null) {
            val now = System.currentTimeMillis()
            val diffDays = ((dueDateMillis - now) / (1000 * 60 * 60 * 24)).toInt()
            when {
                diffDays < 0 -> "Overdue by ${-diffDays} day(s)!"
                diffDays == 0 -> "Due today!"
                diffDays == 1 -> "Due tomorrow!"
                else -> "Due in $diffDays days (${SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(dueDateMillis))})"
            }
        } else {
            "Payment due soon"
        }

        val notificationTitle = if (isOverdue) {
            "⚠️ Overdue: $title$displayMerchant"
        } else {
            "🔔 Bill Reminder: $title$displayMerchant"
        }

        val notificationBody = "$formattedAmount is $dueText. Tap to view details or mark as settled."

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(notificationTitle)
            .setContentText(notificationBody)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(notificationTitle)
                    .bigText("$formattedAmount for $title$displayMerchant is $dueText.\n\nKeep your budget on track by settling upcoming obligations before deadlines.")
            )
            .setPriority(if (isOverdue) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                android.R.drawable.checkbox_on_background,
                "Mark as Paid",
                markPaidPendingIntent
            )

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (e: SecurityException) {
            // Android 13+ POST_NOTIFICATIONS permission not granted
        }
    }

    fun showTestNotification(context: Context) {
        createNotificationChannels(context)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_BILL_REMINDERS)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("🔔 Bill Tracker Reminders Active")
            .setContentText("Electric & Gas Utility ($145.00) due in 2 days.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Electric & Gas Utility ($145.00) is due in 2 days. Local deadline notifications are fully configured and will alert you before due dates!")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, builder.build())
        } catch (e: SecurityException) {
            // Permission check
        }
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    fun areNotificationsEnabled(context: Context): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun generateNotificationId(billId: String): Int {
        return NOTIFICATION_ID_BASE + Math.abs(billId.hashCode() % 50000)
    }
}
