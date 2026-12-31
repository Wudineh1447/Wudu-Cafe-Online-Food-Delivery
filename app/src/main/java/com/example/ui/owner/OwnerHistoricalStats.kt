package com.example.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CafeExpense
import com.example.data.model.ManualIncomeRecord
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.UserProfile
import com.example.ui.components.formatEtb
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.TerracottaPrimary
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class OwnerDateFilter(
    val startMillis: Long? = null,
    val endMillis: Long? = null
) {
    val isActive: Boolean get() = startMillis != null

    fun shortLabel(): String {
        val start = startMillis ?: return "All Dates"
        val fmt = SimpleDateFormat("MMM d, yyyy", Locale.US)
        val end = endMillis ?: start
        val sText = fmt.format(Date(start))
        val eText = fmt.format(Date(end))
        return if (sText == eText) sText else "$sText – $eText"
    }
}

/**
 * DateRangePicker emits UTC midnight timestamps for selected calendar dates.
 * Convert the selected UTC calendar date into local start/end-of-day millis so
 * day boundaries match the user's local timezone (e.g. EAT UTC+3).
 */
private fun utcDateToLocalBoundary(utcMillis: Long, endOfDay: Boolean): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        if (endOfDay) {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        } else {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }.timeInMillis
}

fun Timestamp?.inDateFilter(filter: OwnerDateFilter): Boolean {
    if (!filter.isActive) return true
    val ms = this?.toDate()?.time ?: return false
    val start = filter.startMillis ?: return true
    val end = filter.endMillis ?: (start + 86_400_000L - 1L)
    return ms in start..end
}

data class MonthlyStatsRow(
    val key: String,
    val label: String,
    val income: Double,
    val expenses: Double,
    val orderCount: Int
)

data class TopItemStat(
    val name: String,
    val quantity: Long,
    val revenueEtb: Double
)

data class OwnerHistoricalSummary(
    val earliestDateLabel: String,
    val monthlyRows: List<MonthlyStatsRow>,
    val topItems: List<TopItemStat>,
    val cancelledCount: Int,
    val cancelledValue: Double,
    val pendingPaymentAmount: Double,
    val avgOrderValue: Double,
    val verifiedPaymentsCount: Int,
    val totalPaymentsCount: Int
)

private fun monthKeyAndLabel(ms: Long): Pair<String, String> {
    val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val labelFmt = SimpleDateFormat("MMM yyyy", Locale.US)
    val date = Date(ms)
    return keyFmt.format(date) to labelFmt.format(date)
}

fun buildOwnerHistoricalSummary(
    allOrders: List<Order>,
    allExpenses: List<CafeExpense>,
    allManualIncomes: List<ManualIncomeRecord>,
    allCustomers: List<UserProfile>,
    filteredOrders: List<Order>,
    filteredPayments: List<PaymentRecord>
): OwnerHistoricalSummary {
    val allDates = buildList {
        allOrders.mapNotNull { it.createdAt?.toDate()?.time }.forEach { add(it) }
        allExpenses.mapNotNull { it.createdAt?.toDate()?.time }.forEach { add(it) }
        allManualIncomes.mapNotNull { it.createdAt?.toDate()?.time }.forEach { add(it) }
        allCustomers.mapNotNull { it.createdAt?.toDate()?.time }.forEach { add(it) }
    }
    val earliestLabel = allDates.minOrNull()?.let { ms ->
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(ms))
    } ?: "No records yet"

    val incomeByMonth = mutableMapOf<String, Double>()
    val expenseByMonth = mutableMapOf<String, Double>()
    val ordersByMonth = mutableMapOf<String, Int>()
    val labelsByMonth = mutableMapOf<String, String>()

    allOrders.forEach { order ->
        val ms = order.createdAt?.toDate()?.time ?: return@forEach
        val (k, lbl) = monthKeyAndLabel(ms)
        labelsByMonth[k] = lbl
        ordersByMonth[k] = (ordersByMonth[k] ?: 0) + 1
        if (order.parsedStatus() != OrderStatus.CANCELLED) {
            incomeByMonth[k] = (incomeByMonth[k] ?: 0.0) + order.totalEtb
        }
    }
    allManualIncomes.forEach { inc ->
        val ms = inc.createdAt?.toDate()?.time ?: return@forEach
        val (k, lbl) = monthKeyAndLabel(ms)
        labelsByMonth[k] = lbl
        incomeByMonth[k] = (incomeByMonth[k] ?: 0.0) + inc.amountEtb
    }
    allExpenses.forEach { exp ->
        val ms = exp.createdAt?.toDate()?.time ?: return@forEach
        val (k, lbl) = monthKeyAndLabel(ms)
        labelsByMonth[k] = lbl
        expenseByMonth[k] = (expenseByMonth[k] ?: 0.0) + exp.amountEtb
    }

    val monthlyRows = labelsByMonth.keys
        .sortedDescending()
        .take(6)
        .map { key ->
            MonthlyStatsRow(
                key = key,
                label = labelsByMonth[key] ?: key,
                income = incomeByMonth[key] ?: 0.0,
                expenses = expenseByMonth[key] ?: 0.0,
                orderCount = ordersByMonth[key] ?: 0
            )
        }

    val activeOrders = filteredOrders.filter { it.parsedStatus() != OrderStatus.CANCELLED }
    val cancelledOrders = filteredOrders.filter { it.parsedStatus() == OrderStatus.CANCELLED }
    val pendingPaymentAmount = activeOrders
        .filter { it.parsedPaymentStatus() == PaymentStatus.PENDING_VERIFICATION }
        .sumOf { it.totalEtb }
    val avgOrderValue = if (activeOrders.isNotEmpty()) {
        activeOrders.sumOf { it.totalEtb } / activeOrders.size
    } else 0.0

    val itemTotals = mutableMapOf<String, Pair<Long, Double>>()
    activeOrders.forEach { order ->
        order.items.forEach { item ->
            val key = item.productName.trim().ifBlank { "Menu Item" }
            val current = itemTotals[key] ?: (0L to 0.0)
            itemTotals[key] = (current.first + item.quantity) to (current.second + item.lineTotalEtb)
        }
    }
    val topItems = itemTotals.entries
        .map { (name, pair) -> TopItemStat(name = name, quantity = pair.first, revenueEtb = pair.second) }
        .sortedByDescending { it.revenueEtb }
        .take(5)

    val verifiedPaymentsCount = filteredPayments.count { it.parsedStatus() == PaymentStatus.VERIFIED }

    return OwnerHistoricalSummary(
        earliestDateLabel = earliestLabel,
        monthlyRows = monthlyRows,
        topItems = topItems,
        cancelledCount = cancelledOrders.size,
        cancelledValue = cancelledOrders.sumOf { it.totalEtb },
        pendingPaymentAmount = pendingPaymentAmount,
        avgOrderValue = avgOrderValue,
        verifiedPaymentsCount = verifiedPaymentsCount,
        totalPaymentsCount = filteredPayments.size
    )
}

@Composable
fun OwnerDateFilterBar(
    filter: OwnerDateFilter,
    earliestDateLabel: String,
    allOrdersCount: Int,
    allExpensesCount: Int,
    allIncomesCount: Int,
    onOpenPicker: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        color = if (filter.isActive) SaffronGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (filter.isActive) SaffronGold.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenPicker)
            .testTag("owner_date_filter_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = if (filter.isActive) 4.dp else 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.DateRange,
                contentDescription = "Select date or date range",
                tint = SaffronGold,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (filter.isActive) filter.shortLabel() else "Filter by Date (All Dates)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (filter.isActive) SaffronGold else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "History: $earliestDateLabel → Today • $allOrdersCount orders, $allExpensesCount expenses, $allIncomesCount incomes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (filter.isActive) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("owner_date_filter_clear")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear date filter",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun localDateToUtcMidnight(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(Calendar.YEAR, localCal.get(Calendar.YEAR))
        set(Calendar.MONTH, localCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, localCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDateRangePickerDialog(
    initialFilter: OwnerDateFilter,
    onDismiss: () -> Unit,
    onApply: (OwnerDateFilter) -> Unit
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialFilter.startMillis?.let(::localDateToUtcMidnight),
        initialSelectedEndDateMillis = initialFilter.endMillis?.let(::localDateToUtcMidnight)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val startUtc = state.selectedStartDateMillis
                    if (startUtc != null) {
                        val endUtc = state.selectedEndDateMillis ?: startUtc
                        onApply(
                            OwnerDateFilter(
                                startMillis = utcDateToLocalBoundary(startUtc, endOfDay = false),
                                endMillis = utcDateToLocalBoundary(endUtc, endOfDay = true)
                            )
                        )
                    } else {
                        onApply(OwnerDateFilter())
                    }
                },
                modifier = Modifier.testTag("owner_date_picker_apply")
            ) {
                Text("Apply", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = { onApply(OwnerDateFilter()) },
                    modifier = Modifier.testTag("owner_date_picker_all")
                ) {
                    Text("All Dates")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text(
                    text = "Select Date or Date Range",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp, end = 24.dp)
                )
            },
            showModeToggle = true
        )
    }
}

@Composable
fun OwnerMonthlyHistoryCard(rows: List<MonthlyStatsRow>) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(20.dp))
                Text(
                    text = "Monthly History (Last 6 Months)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (rows.isEmpty()) {
                Text(
                    text = "Monthly income and expense history will appear here as orders and records come in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxAmount = rows.maxOf { maxOf(it.income, it.expenses) }.coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        val net = row.income - row.expenses
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${row.label} (${row.orderCount} orders)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Net ${formatEtb(net)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (net >= 0.0) SageSuccess else CrimsonError
                                )
                            }
                            Text(
                                text = "In: ${formatEtb(row.income)} • Out: ${formatEtb(row.expenses)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { (row.income / maxAmount).toFloat().coerceIn(0f, 1f) },
                                color = SageSuccess,
                                trackColor = SageSuccess.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            if (row.expenses > 0.0) {
                                LinearProgressIndicator(
                                    progress = { (row.expenses / maxAmount).toFloat().coerceIn(0f, 1f) },
                                    color = CrimsonError.copy(alpha = 0.85f),
                                    trackColor = CrimsonError.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerTopItemsCard(items: List<TopItemStat>, periodLabel: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = TerracottaPrimary, modifier = Modifier.size(20.dp))
                Text(
                    text = "Top Selling Items ($periodLabel)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (items.isEmpty()) {
                Text(
                    text = "No item sales recorded in this date range.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxRev = items.maxOf { it.revenueEtb }.coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEachIndexed { idx, item ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. ${item.name} (${item.quantity}x)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatEtb(item.revenueEtb),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (item.revenueEtb / maxRev).toFloat().coerceIn(0f, 1f) },
                                color = TerracottaPrimary,
                                trackColor = TerracottaPrimary.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}
