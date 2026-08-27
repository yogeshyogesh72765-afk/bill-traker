package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChartDisplayMode
import com.example.data.model.ExpenseCategory
import com.example.data.model.MonthlySpendingBarData
import com.example.data.model.TimeRangeOption
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyExpenseBarChart(
    trends: List<MonthlySpendingBarData>,
    selectedTimeRange: TimeRangeOption,
    onTimeRangeSelected: (TimeRangeOption) -> Unit,
    selectedDisplayMode: ChartDisplayMode,
    onDisplayModeSelected: (ChartDisplayMode) -> Unit,
    budgetLimit: Double = 3200.0,
    modifier: Modifier = Modifier,
    onBarSelected: ((MonthlySpendingBarData?) -> Unit)? = null
) {
    var selectedBarId by remember { mutableStateOf<String?>(null) }
    val activeBar = trends.firstOrNull { it.id == selectedBarId } ?: trends.lastOrNull()

    val totalSpendingSum = trends.sumOf { it.totalAmount }
    val avgMonthlySpend = if (trends.isNotEmpty()) totalSpendingSum / trends.size else 0.0
    val maxSpendBar = trends.maxByOrNull { it.totalAmount }
    val maxChartValue = max(budgetLimit * 1.1, (trends.maxOfOrNull { it.totalAmount } ?: 1000.0) * 1.2)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_expense_barchart_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header: Title & Time Filter Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "Chart",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Spending Habits & Trends",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Interactive time-series expense comparison",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Time Range Tabs
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .testTag("chart_timerange_segmented")
            ) {
                TimeRangeOption.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = selectedTimeRange == option,
                        onClick = {
                            selectedBarId = null
                            onTimeRangeSelected(option)
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = TimeRangeOption.entries.size
                        ),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primary,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary,
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(option.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Display Mode Switcher (Total, Category Stacked, Paid vs Pending)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartDisplayMode.entries.forEach { mode ->
                    val isSelected = selectedDisplayMode == mode
                    FilterChip(
                        selected = isSelected,
                        onClick = { onDisplayModeSelected(mode) },
                        label = {
                            Text(
                                text = mode.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        leadingIcon = {
                            val icon = when (mode) {
                                ChartDisplayMode.TOTAL -> Icons.Default.BarChart
                                ChartDisplayMode.STACKED_CATEGORY -> Icons.Default.PieChart
                                ChartDisplayMode.STATUS -> Icons.Default.CheckCircle
                            }
                            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        modifier = Modifier.height(30.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Recharts-Style Bar Chart Canvas & Bars
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                // Background Grid Lines & Budget Reference Line
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height - 24.dp.toPx() // bottom label clearance

                    val gridSteps = 4
                    val stepAmount = maxChartValue / gridSteps

                    val gridColor = Color.Gray.copy(alpha = 0.2f)
                    val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

                    // Horizontal Grid Lines
                    for (step in 1..gridSteps) {
                        val y = height - (step * (height / gridSteps))
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashedEffect
                        )
                    }

                    // Budget Limit Reference Line
                    if (budgetLimit > 0 && budgetLimit <= maxChartValue) {
                        val budgetY = height - ((budgetLimit.toFloat() / maxChartValue.toFloat()) * height)
                        drawLine(
                            color = Color(0xFFEF4444).copy(alpha = 0.6f),
                            start = Offset(0f, budgetY),
                            end = Offset(width, budgetY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = dashedEffect
                        )
                    }

                    // Average Spend Reference Line
                    if (avgMonthlySpend > 0 && avgMonthlySpend <= maxChartValue) {
                        val avgY = height - ((avgMonthlySpend.toFloat() / maxChartValue.toFloat()) * height)
                        drawLine(
                            color = Color(0xFF3B82F6).copy(alpha = 0.5f),
                            start = Offset(0f, avgY),
                            end = Offset(width, avgY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dashedEffect
                        )
                    }
                }

                // Foreground Bar Columns
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    trends.forEach { bar ->
                        val isSelected = (bar.id == activeBar?.id)

                        BarColumnItem(
                            bar = bar,
                            maxChartValue = maxChartValue,
                            displayMode = selectedDisplayMode,
                            isSelected = isSelected,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = {
                                selectedBarId = bar.id
                                onBarSelected?.invoke(bar)
                            }
                        )
                    }
                }
            }

            // Legend / Reference indicators
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp, 3.dp)
                            .background(Color(0xFF3B82F6))
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Avg: $${String.format(Locale.US, "%.0f", avgMonthlySpend)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp, 3.dp)
                            .background(Color(0xFFEF4444))
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Budget: $${String.format(Locale.US, "%.0f", budgetLimit)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selectedDisplayMode == ChartDisplayMode.STATUS) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF10B981)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paid", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFF59E0B)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pending", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Interactive Tooltip / Inspection Card (Recharts style floating detail box)
            if (activeBar != null) {
                Spacer(modifier = Modifier.height(14.dp))
                RechartsTooltipCard(bar = activeBar, displayMode = selectedDisplayMode)
            }

            // Spending Habit Insights summary strip
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(12.dp))

            SpendingHabitsInsightsRow(
                trends = trends,
                avgMonthlySpend = avgMonthlySpend,
                budgetLimit = budgetLimit
            )
        }
    }
}

@Composable
fun BarColumnItem(
    bar: MonthlySpendingBarData,
    maxChartValue: Double,
    displayMode: ChartDisplayMode,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val totalHeightFraction = if (maxChartValue > 0) {
        (bar.totalAmount / maxChartValue).coerceIn(0.02, 0.95).toFloat()
    } else 0.05f

    val animatedHeight by animateFloatAsState(
        targetValue = totalHeightFraction,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "barHeightAnim"
    )

    Column(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        // Bar Column Container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (isSelected) 0.88f else 0.75f)
                    .fillMaxHeight(animatedHeight)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                            )
                        } else Modifier
                    )
            ) {
                when (displayMode) {
                    ChartDisplayMode.TOTAL -> {
                        val barBrush = if (bar.isCurrentPeriod) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF6366F1),
                                    Color(0xFF818CF8).copy(alpha = 0.6f)
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(barBrush)
                        )
                    }

                    ChartDisplayMode.STATUS -> {
                        // Stacked: Paid (green bottom) + Pending (amber top)
                        val total = if (bar.totalAmount > 0) bar.totalAmount else 1.0
                        val paidFraction = (bar.paidAmount / total).toFloat()

                        Column(modifier = Modifier.fillMaxSize()) {
                            // Pending on top
                            Box(
                                modifier = Modifier
                                    .weight(max(0.01f, 1f - paidFraction))
                                    .fillMaxWidth()
                                    .background(Color(0xFFF59E0B))
                            )
                            // Paid on bottom
                            Box(
                                modifier = Modifier
                                    .weight(max(0.01f, paidFraction))
                                    .fillMaxWidth()
                                    .background(Color(0xFF10B981))
                            )
                        }
                    }

                    ChartDisplayMode.STACKED_CATEGORY -> {
                        val categories = bar.categoryBreakdown.entries.toList()
                        if (categories.isEmpty() || bar.totalAmount <= 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                categories.forEach { entry ->
                                    val catFraction = (entry.value / bar.totalAmount).toFloat()
                                    Box(
                                        modifier = Modifier
                                            .weight(max(0.01f, catFraction))
                                            .fillMaxWidth()
                                            .background(entry.key.color)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // X-Axis Label
        Text(
            text = bar.label,
            fontSize = 11.sp,
            fontWeight = if (isSelected || bar.isCurrentPeriod) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colorScheme.primary
                    else if (bar.isCurrentPeriod) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RechartsTooltipCard(
    bar: MonthlySpendingBarData,
    displayMode: ChartDisplayMode
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recharts_tooltip_card")
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Period & Change Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = bar.fullLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (bar.isCurrentPeriod) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Current",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // MoM % change indicator
                if (bar.changePercentFromPrev != null) {
                    val isIncrease = bar.changePercentFromPrev > 0
                    val changeColor = if (isIncrease) Color(0xFFEF4444) else Color(0xFF10B981)
                    val icon = if (isIncrease) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(changeColor.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = changeColor, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f%% MoM", Math.abs(bar.changePercentFromPrev)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = changeColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Value summary metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Total Spending",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$${String.format(Locale.US, "%.2f", bar.totalAmount)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Paid / Settled",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$${String.format(Locale.US, "%.2f", bar.paidAmount)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF10B981)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Pending / Due",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$${String.format(Locale.US, "%.2f", bar.pendingAmount + bar.overdueAmount)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (bar.overdueAmount > 0) Color(0xFFEF4444) else Color(0xFFF59E0B)
                    )
                }
            }

            // Category Breakdown Chips
            if (bar.categoryBreakdown.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Top Categories in this period:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    bar.categoryBreakdown.entries.sortedByDescending { it.value }.take(4).forEach { entry ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(entry.key.color.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(entry.key.color)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${entry.key.displayName}: $${String.format(Locale.US, "%.0f", entry.value)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpendingHabitsInsightsRow(
    trends: List<MonthlySpendingBarData>,
    avgMonthlySpend: Double,
    budgetLimit: Double
) {
    val nonZeroMonths = trends.filter { it.totalAmount > 0 }
    val latestMonth = trends.lastOrNull()
    val isUnderBudget = (latestMonth?.totalAmount ?: 0.0) <= budgetLimit

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Average Burn Rate Card
        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            )
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timeline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Avg Burn Rate",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$${String.format(Locale.US, "%.0f", avgMonthlySpend)}/mo",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Budget Status Card
        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = (if (isUnderBudget) Color(0xFF10B981) else Color(0xFFEF4444)).copy(alpha = 0.1f)
            )
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isUnderBudget) Icons.Default.TrendingDown else Icons.Default.TrendingUp,
                        contentDescription = null,
                        tint = if (isUnderBudget) Color(0xFF10B981) else Color(0xFFEF4444),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isUnderBudget) "Within Budget" else "Over Budget",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnderBudget) Color(0xFF10B981) else Color(0xFFEF4444)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                val diff = Math.abs((latestMonth?.totalAmount ?: 0.0) - budgetLimit)
                Text(
                    text = "$${String.format(Locale.US, "%.0f", diff)} ${if (isUnderBudget) "saved" else "excess"}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
