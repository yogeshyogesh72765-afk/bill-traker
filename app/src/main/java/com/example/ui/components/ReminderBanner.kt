package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BillReceiptItem
import com.example.data.model.PaymentStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun PaymentRemindersSection(
    reminders: List<BillReceiptItem>,
    onMarkAsPaid: (String) -> Unit,
    onBillClick: (BillReceiptItem) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = reminders.isNotEmpty(),
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .testTag("payment_reminders_section")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFEF3C7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Reminders",
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Payment Reminders",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "${reminders.size} action required",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(reminders, key = { it.id }) { bill ->
                    ReminderItemCard(
                        bill = bill,
                        onMarkAsPaid = { onMarkAsPaid(bill.id) },
                        onClick = { onBillClick(bill) }
                    )
                }
            }
        }
    }
}

@Composable
fun ReminderItemCard(
    bill: BillReceiptItem,
    onMarkAsPaid: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dueStatus = calculateDueStatus(bill.dueDateMillis, bill.status)
    val isOverdue = dueStatus.isOverdue

    val cardBorder = if (isOverdue) Color(0xFFEF4444) else Color(0xFFF59E0B)
    val statusBg = if (isOverdue) Color(0xFFFEE2E2) else Color(0xFFFEF3C7)
    val statusText = if (isOverdue) Color(0xFFB91C1C) else Color(0xFFB45309)

    Card(
        modifier = modifier
            .width(260.dp)
            .clickable { onClick() }
            .testTag("reminder_card_${bill.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Due Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isOverdue) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = statusText,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = dueStatus.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = statusText
                        )
                    }
                }

                // Amount
                Text(
                    text = "$${String.format(Locale.US, "%.2f", bill.amount)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = bill.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = bill.merchant.ifBlank { bill.category.displayName },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Action: Mark as Paid
            Button(
                onClick = onMarkAsPaid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .testTag("mark_paid_btn_${bill.id}"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Mark Paid",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

data class DueStatus(
    val label: String,
    val isOverdue: Boolean,
    val daysDiff: Int
)

fun calculateDueStatus(dueDateMillis: Long?, status: PaymentStatus): DueStatus {
    if (status == PaymentStatus.PAID) {
        return DueStatus("Paid", false, 0)
    }
    if (dueDateMillis == null) {
        return DueStatus("Pending", false, 0)
    }

    val now = Calendar.getInstance()
    val dueCal = Calendar.getInstance().apply { timeInMillis = dueDateMillis }

    // Reset hour/min/sec for day diff comparison
    val nowDays = (now.timeInMillis / (1000 * 60 * 60 * 24)).toInt()
    val dueDays = (dueCal.timeInMillis / (1000 * 60 * 60 * 24)).toInt()
    val diff = dueDays - nowDays

    return when {
        diff < 0 -> DueStatus("Overdue by ${-diff}d", true, diff)
        diff == 0 -> DueStatus("Due Today!", false, 0)
        diff == 1 -> DueStatus("Due Tomorrow", false, 1)
        else -> DueStatus("Due in ${diff}d", false, diff)
    }
}

fun formatFriendlyDate(millis: Long): String {
    val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return sdf.format(millis)
}
