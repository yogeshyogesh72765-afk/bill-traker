package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.BillReceiptItem
import com.example.data.model.PaymentStatus
import com.example.data.notification.NotificationHelper
import com.example.ui.components.BillItemCard
import com.example.ui.components.calculateDueStatus
import java.util.Calendar

@Composable
fun RemindersScreen(
    bills: List<BillReceiptItem>,
    onMarkAsPaid: (String) -> Unit,
    onEditBill: (BillReceiptItem) -> Unit,
    onDeleteBill: (String) -> Unit,
    onToggleReminder: (String) -> Unit,
    onSendTestNotification: () -> Unit,
    onTriggerBillAlert: (BillReceiptItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val now = System.currentTimeMillis()

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationHelper.areNotificationsEnabled(context)
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            onSendTestNotification()
        }
    }

    val overdueBills = bills.filter {
        it.status == PaymentStatus.OVERDUE || (it.dueDateMillis != null && it.dueDateMillis < now && it.status != PaymentStatus.PAID)
    }

    val dueThisWeekBills = bills.filter {
        if (it.status == PaymentStatus.PAID || overdueBills.contains(it)) return@filter false
        if (it.dueDateMillis == null) return@filter false
        val diffDays = ((it.dueDateMillis - now) / (1000 * 60 * 60 * 24)).toInt()
        diffDays in 0..7
    }

    val dueLaterBills = bills.filter {
        if (it.status == PaymentStatus.PAID || overdueBills.contains(it) || dueThisWeekBills.contains(it)) return@filter false
        it.dueDateMillis != null && it.dueDateMillis > now
    }

    val paidBills = bills.filter { it.status == PaymentStatus.PAID }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reminders_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Screen Header
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFEF3C7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Payment Reminders",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Local notifications, alerts, and recurring payment schedule",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Notification System Banner & Controls
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notification_status_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (hasNotificationPermission) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hasNotificationPermission) Color(0xFFDCFCE7) else MaterialTheme.colorScheme.errorContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (hasNotificationPermission) Icons.Default.CheckCircle else Icons.Default.NotificationsOff,
                                    contentDescription = null,
                                    tint = if (hasNotificationPermission) Color(0xFF16A34A) else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (hasNotificationPermission) "Local Alerts: Active" else "Notification Permission Needed",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (hasNotificationPermission) "Scheduled on due dates, 1 day, and 3 days before" else "Enable notifications to receive deadline warnings",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("enable_notifications_btn"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Enable Alerts", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = onSendTestNotification,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("test_notification_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Send,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Reminder Alert", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    ReminderStatBox(
                        count = overdueBills.size,
                        label = "Overdue",
                        color = Color(0xFFEF4444)
                    )
                    ReminderStatBox(
                        count = dueThisWeekBills.size,
                        label = "Due 7 Days",
                        color = Color(0xFFF59E0B)
                    )
                    ReminderStatBox(
                        count = dueLaterBills.size,
                        label = "Upcoming",
                        color = MaterialTheme.colorScheme.primary
                    )
                    ReminderStatBox(
                        count = paidBills.size,
                        label = "Paid",
                        color = Color(0xFF10B981)
                    )
                }
            }
        }

        // Overdue Section
        if (overdueBills.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "⚠️ Overdue Bills (${overdueBills.size})",
                    color = Color(0xFFEF4444)
                )
            }
            items(overdueBills, key = { it.id }) { bill ->
                BillItemCard(
                    bill = bill,
                    onClick = { onEditBill(bill) },
                    onMarkAsPaid = { onMarkAsPaid(bill.id) },
                    onEdit = { onEditBill(bill) },
                    onDelete = { onDeleteBill(bill.id) },
                    onToggleReminder = { onToggleReminder(bill.id) },
                    onTriggerAlert = { onTriggerBillAlert(bill) }
                )
            }
        }

        // Due This Week
        if (dueThisWeekBills.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "📅 Due This Week (${dueThisWeekBills.size})",
                    color = Color(0xFFD97706)
                )
            }
            items(dueThisWeekBills, key = { it.id }) { bill ->
                BillItemCard(
                    bill = bill,
                    onClick = { onEditBill(bill) },
                    onMarkAsPaid = { onMarkAsPaid(bill.id) },
                    onEdit = { onEditBill(bill) },
                    onDelete = { onDeleteBill(bill.id) },
                    onToggleReminder = { onToggleReminder(bill.id) },
                    onTriggerAlert = { onTriggerBillAlert(bill) }
                )
            }
        }

        // Upcoming Later This Month
        if (dueLaterBills.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "🗓️ Upcoming Schedule (${dueLaterBills.size})",
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(dueLaterBills, key = { it.id }) { bill ->
                BillItemCard(
                    bill = bill,
                    onClick = { onEditBill(bill) },
                    onMarkAsPaid = { onMarkAsPaid(bill.id) },
                    onEdit = { onEditBill(bill) },
                    onDelete = { onDeleteBill(bill.id) },
                    onToggleReminder = { onToggleReminder(bill.id) },
                    onTriggerAlert = { onTriggerBillAlert(bill) }
                )
            }
        }

        // Recently Paid Bills
        if (paidBills.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "✅ Settled / Paid (${paidBills.size})",
                    color = Color(0xFF10B981)
                )
            }
            items(paidBills.take(5), key = { it.id }) { bill ->
                BillItemCard(
                    bill = bill,
                    onClick = { onEditBill(bill) },
                    onMarkAsPaid = { onMarkAsPaid(bill.id) },
                    onEdit = { onEditBill(bill) },
                    onDelete = { onDeleteBill(bill.id) },
                    onToggleReminder = { onToggleReminder(bill.id) },
                    onTriggerAlert = { onTriggerBillAlert(bill) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
fun ReminderStatBox(
    count: Int,
    label: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    color: Color
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = color,
        modifier = Modifier.padding(top = 4.dp)
    )
}
