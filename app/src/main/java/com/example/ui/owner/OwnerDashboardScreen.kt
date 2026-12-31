package com.example.ui.owner

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminUserRecord
import com.example.data.model.CafeEmployee
import com.example.data.model.CafeExpense
import com.example.data.model.DeliveryPersonnel
import com.example.data.model.ExpenseCategory
import com.example.data.model.ManualIncomeRecord
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.UserProfile
import com.example.data.remote.WuduCafeRepository
import com.example.ui.components.formatEtb
import com.example.ui.state.UiState
import com.example.ui.theme.AdminIndigo
import com.example.ui.theme.CbeBirrAmber
import com.example.ui.theme.CbePurple
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.TelebirrGreen
import com.example.ui.theme.TerracottaPrimary

@Composable
fun OwnerDashboardScreen(
    ordersState: UiState<List<Order>>,
    paymentsState: UiState<List<PaymentRecord>>,
    expensesState: UiState<List<CafeExpense>>,
    manualIncomesState: UiState<List<ManualIncomeRecord>>,
    employeesState: UiState<List<CafeEmployee>>,
    adminsState: UiState<List<AdminUserRecord>>,
    isPrimaryAdminRevoked: Boolean,
    ridersState: UiState<List<DeliveryPersonnel>>,
    customersState: UiState<List<UserProfile>>,
    onOpenFinance: () -> Unit,
    onOpenStaff: () -> Unit
) {
    var selectedPeriod by remember { mutableStateOf(OwnerStatsPeriod.ALL_TIME) }

    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val allPayments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val allExpenses = (expensesState as? UiState.Success)?.data.orEmpty()
    val allManualIncomes = (manualIncomesState as? UiState.Success)?.data.orEmpty()
    val employees = (employeesState as? UiState.Success)?.data.orEmpty()
    val rawAdmins = (adminsState as? UiState.Success)?.data.orEmpty()
    val riders = (ridersState as? UiState.Success)?.data.orEmpty()
    val allCustomers = (customersState as? UiState.Success)?.data.orEmpty()
    val customersCount = allCustomers.size

    val adminCount = remember(rawAdmins, isPrimaryAdminRevoked) {
        val hasPrimary = rawAdmins.any {
            it.email.equals(WuduCafeRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        }
        if (hasPrimary || isPrimaryAdminRevoked) rawAdmins.size else rawAdmins.size + 1
    }

    val isLoading = ordersState is UiState.Loading &&
        expensesState is UiState.Loading &&
        employeesState is UiState.Loading

    val orders = remember(allOrders, selectedPeriod) {
        allOrders.filter { it.createdAt.inPeriod(selectedPeriod) }
    }
    val payments = remember(allPayments, selectedPeriod) {
        allPayments.filter { it.createdAt.inPeriod(selectedPeriod) }
    }
    val expenses = remember(allExpenses, selectedPeriod) {
        allExpenses.filter { it.createdAt.inPeriod(selectedPeriod) }
    }
    val manualIncomes = remember(allManualIncomes, selectedPeriod) {
        allManualIncomes.filter { it.createdAt.inPeriod(selectedPeriod) }
    }

    val history = remember(allOrders, allExpenses, allManualIncomes, allCustomers, orders, payments) {
        buildOwnerHistoricalSummary(
            allOrders = allOrders,
            allExpenses = allExpenses,
            allManualIncomes = allManualIncomes,
            allCustomers = allCustomers,
            filteredOrders = orders,
            filteredPayments = payments
        )
    }

    val metrics = remember(orders, expenses, manualIncomes, employees, adminCount, riders) {
        val activeOrders = orders.filter { it.parsedStatus() != OrderStatus.CANCELLED }
        val onlineIncome = activeOrders.sumOf { it.totalEtb }
        val verifiedOnlineIncome = activeOrders
            .filter { it.parsedPaymentStatus() == PaymentStatus.VERIFIED }
            .sumOf { it.totalEtb }
        val extraIncome = manualIncomes.sumOf { it.amountEtb }
        val totalIncome = onlineIncome + extraIncome
        val totalExpenses = expenses.sumOf { it.amountEtb }
        val netProfit = totalIncome - totalExpenses

        val activeEmployees = employees.count { it.active }
        val monthlyPayroll = employees.filter { it.active }.sumOf { it.monthlySalaryEtb }
        val approvedRiders = riders.count { it.approved }
        val totalHeadcount = activeEmployees + approvedRiders + adminCount

        val pendingOrders = orders.count { it.parsedStatus() == OrderStatus.PENDING }
        val activeKitchen = orders.count {
            val s = it.parsedStatus()
            s == OrderStatus.CONFIRMED || s == OrderStatus.PREPARING || s == OrderStatus.READY_FOR_PICKUP
        }
        val outForDelivery = orders.count { it.parsedStatus() == OrderStatus.OUT_FOR_DELIVERY }
        val deliveredOrders = orders.count { it.parsedStatus() == OrderStatus.DELIVERED }

        val methodTotals = PaymentMethod.entries.associateWith { method ->
            activeOrders.filter { it.parsedPaymentMethod() == method }.sumOf { it.totalEtb }
        }
        val expenseByCategory = ExpenseCategory.entries
            .map { cat -> cat to expenses.filter { it.parsedCategory() == cat }.sumOf { it.amountEtb } }
            .filter { it.second > 0.0 }
            .sortedByDescending { it.second }

        OwnerMetrics(
            totalIncome = totalIncome,
            onlineIncome = onlineIncome,
            verifiedOnlineIncome = verifiedOnlineIncome,
            extraIncome = extraIncome,
            totalExpenses = totalExpenses,
            netProfit = netProfit,
            activeEmployees = activeEmployees,
            totalEmployees = employees.size,
            monthlyPayroll = monthlyPayroll,
            adminCount = adminCount,
            approvedRiders = approvedRiders,
            totalRiders = riders.size,
            totalHeadcount = totalHeadcount,
            totalOrders = orders.size,
            pendingOrders = pendingOrders,
            activeKitchen = activeKitchen,
            outForDelivery = outForDelivery,
            deliveredOrders = deliveredOrders,
            methodTotals = methodTotals,
            expenseByCategory = expenseByCategory
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("owner_dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OwnerStatsPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SaffronGold.copy(alpha = 0.25f),
                                selectedLabelColor = SaffronGold
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("owner_period_${period.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = "History: ${history.earliestDateLabel} → Today • ${allOrders.size} all-time orders, ${allExpenses.size} expenses, ${allManualIncomes.size} other incomes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = SaffronGold)
                }
            }
        }

        // Executive Profit Banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    SaffronGold.copy(alpha = 0.22f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Net Profit (Income − Expenses)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatEtb(metrics.netProfit),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (metrics.netProfit >= 0.0) SageSuccess else CrimsonError
                                )
                            }
                            Surface(
                                color = SaffronGold.copy(alpha = 0.18f),
                                shape = CircleShape,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.TrendingUp,
                                        contentDescription = "Executive summary",
                                        tint = SaffronGold,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MiniBreakdownPill(
                                label = "Total Income",
                                value = formatEtb(metrics.totalIncome),
                                tint = SageSuccess,
                                modifier = Modifier.weight(1f)
                            )
                            MiniBreakdownPill(
                                label = "Total Expenses",
                                value = formatEtb(metrics.totalExpenses),
                                tint = CrimsonError,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = "Online Orders: ${formatEtb(metrics.onlineIncome)} (Verified ${formatEtb(metrics.verifiedOnlineIncome)} • Pending ${formatEtb(history.pendingPaymentAmount)}) • Other Income: ${formatEtb(metrics.extraIncome)} • Avg Order: ${formatEtb(history.avgOrderValue)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenFinance,
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("owner_quick_finance_button")
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Record Finance", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenStaff,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("owner_quick_staff_button")
                ) {
                    Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Manage Admins", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OwnerKpiCard(
                        title = "Active Staff",
                        value = "${metrics.activeEmployees} / ${metrics.totalEmployees}",
                        subtitle = "Monthly payroll ${formatEtb(metrics.monthlyPayroll)}",
                        icon = Icons.Rounded.Group,
                        accent = SaffronGold,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerKpiCard(
                        title = "Admins",
                        value = "${metrics.adminCount}",
                        subtitle = "Total team: ${metrics.totalHeadcount}",
                        icon = Icons.Rounded.Verified,
                        accent = AdminIndigo,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OwnerKpiCard(
                        title = "Delivery Riders",
                        value = "${metrics.approvedRiders} / ${metrics.totalRiders}",
                        subtitle = "Managed by Admins",
                        icon = Icons.Rounded.DeliveryDining,
                        accent = RiderTeal,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerKpiCard(
                        title = "Orders & Guests",
                        value = "${metrics.totalOrders}",
                        subtitle = "$customersCount registered users",
                        icon = Icons.Rounded.ReceiptLong,
                        accent = TerracottaPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Order Pipeline
        item {
            SectionCard(
                title = "Order Pipeline (${selectedPeriod.label})",
                icon = Icons.Rounded.Storefront,
                accent = TerracottaPrimary
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PipelineCountBox("Pending", metrics.pendingOrders, SaffronGold, Modifier.weight(1f))
                        PipelineCountBox("Kitchen", metrics.activeKitchen, AdminIndigo, Modifier.weight(1f))
                        PipelineCountBox("On Way", metrics.outForDelivery, RiderTeal, Modifier.weight(1f))
                        PipelineCountBox("Done", metrics.deliveredOrders, SageSuccess, Modifier.weight(1f))
                    }
                    Text(
                        text = "Cancelled: ${history.cancelledCount} (${formatEtb(history.cancelledValue)}) • Payments verified: ${history.verifiedPaymentsCount}/${history.totalPaymentsCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Monthly History (all-time up to today)
        item {
            OwnerMonthlyHistoryCard(rows = history.monthlyRows)
        }

        // Top Selling Items
        item {
            OwnerTopItemsCard(items = history.topItems, periodLabel = selectedPeriod.label)
        }

        // Payment Method Breakdown
        item {
            SectionCard(
                title = "Online Revenue by Payment Method",
                icon = Icons.Rounded.AccountBalance,
                accent = SageSuccess
            ) {
                val maxMethod = (metrics.onlineIncome).coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        val amount = metrics.methodTotals[method] ?: 0.0
                        val barColor = when (method) {
                            PaymentMethod.TELEBIRR -> TelebirrGreen
                            PaymentMethod.CBE -> CbePurple
                            PaymentMethod.CBE_BIRR -> CbeBirrAmber
                        }
                        BreakdownBarRow(
                            label = method.displayName,
                            amount = formatEtb(amount),
                            fraction = (amount / maxMethod).toFloat().coerceIn(0f, 1f),
                            color = barColor
                        )
                    }
                }
            }
        }

        // Expense Breakdown
        item {
            SectionCard(
                title = "Expense Breakdown",
                icon = Icons.Rounded.Payments,
                accent = CrimsonError
            ) {
                if (metrics.expenseByCategory.isEmpty()) {
                    Text(
                        text = "No expenses recorded yet. Tap Record Finance to log supplies, rent, salaries, or utilities.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val maxExpense = metrics.totalExpenses.coerceAtLeast(1.0)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        metrics.expenseByCategory.forEach { (category, total) ->
                            BreakdownBarRow(
                                label = category.label,
                                amount = formatEtb(total),
                                fraction = (total / maxExpense).toFloat().coerceIn(0f, 1f),
                                color = CrimsonError.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // Live Read-Only Staff Roster (hired & managed by Admins)
        item {
            SectionCard(
                title = "Hired Staff (${metrics.activeEmployees}/${metrics.totalEmployees}) • ${formatEtb(metrics.monthlyPayroll)}/mo",
                icon = Icons.Rounded.Group,
                accent = SaffronGold
            ) {
                if (employees.isEmpty()) {
                    Text(
                        text = "No employees hired yet. Employees added by your Admins appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        employees.forEach { emp ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = emp.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(emp.parsedRole().label)
                                                if (emp.phone.isNotBlank()) {
                                                    append(" • ")
                                                    append(emp.phone)
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${formatEtb(emp.monthlySalaryEtb)}/mo",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (emp.active) SageSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (emp.active) "Active" else "Inactive",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (emp.active) SageSuccess else CrimsonError
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

private data class OwnerMetrics(
    val totalIncome: Double,
    val onlineIncome: Double,
    val verifiedOnlineIncome: Double,
    val extraIncome: Double,
    val totalExpenses: Double,
    val netProfit: Double,
    val activeEmployees: Int,
    val totalEmployees: Int,
    val monthlyPayroll: Double,
    val adminCount: Int,
    val approvedRiders: Int,
    val totalRiders: Int,
    val totalHeadcount: Int,
    val totalOrders: Int,
    val pendingOrders: Int,
    val activeKitchen: Int,
    val outForDelivery: Int,
    val deliveredOrders: Int,
    val methodTotals: Map<PaymentMethod, Double>,
    val expenseByCategory: List<Pair<ExpenseCategory, Double>>
)

@Composable
private fun MiniBreakdownPill(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OwnerKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    content: @Composable () -> Unit
) {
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
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun PipelineCountBox(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BreakdownBarRow(
    label: String,
    amount: String,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = color,
            trackColor = color.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}
