package com.example.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CafeExpense
import com.example.data.model.ExpenseCategory
import com.example.data.model.IncomeSource
import com.example.data.model.ManualIncomeRecord
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.formatEtb
import com.example.ui.state.UiState
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.TerracottaPrimary
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun OwnerFinanceScreen(
    expensesState: UiState<List<CafeExpense>>,
    manualIncomesState: UiState<List<ManualIncomeRecord>>,
    ordersState: UiState<List<Order>>,
    isSubmitting: Boolean,
    onSaveExpense: (String?, String, ExpenseCategory, Double, String, () -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onSaveIncome: (String?, String, IncomeSource, Double, String, () -> Unit) -> Unit,
    onDeleteIncome: (String) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Expenses, 1 = Extra Income, 2 = Online Orders
    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<CafeExpense?>(null) }
    var deleteExpenseTarget by remember { mutableStateOf<CafeExpense?>(null) }

    var showIncomeDialog by remember { mutableStateOf(false) }
    var editingIncome by remember { mutableStateOf<ManualIncomeRecord?>(null) }
    var deleteIncomeTarget by remember { mutableStateOf<ManualIncomeRecord?>(null) }

    val expenses = (expensesState as? UiState.Success)?.data.orEmpty()
    val incomes = (manualIncomesState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val nonCancelledOrders = remember(orders) { orders.filter { it.parsedStatus() != OrderStatus.CANCELLED } }

    val totalExpenses = remember(expenses) { expenses.sumOf { it.amountEtb } }
    val totalManualIncome = remember(incomes) { incomes.sumOf { it.amountEtb } }
    val totalOnlineIncome = remember(nonCancelledOrders) { nonCancelledOrders.sumOf { it.totalEtb } }
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                label = { Text("Expenses (${expenses.size})") },
                modifier = Modifier.testTag("owner_finance_tab_expenses")
            )
            FilterChip(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                label = { Text("Other Income (${incomes.size})") },
                modifier = Modifier.testTag("owner_finance_tab_income")
            )
            FilterChip(
                selected = selectedSection == 2,
                onClick = { selectedSection = 2 },
                label = { Text("Online Orders (${nonCancelledOrders.size})") },
                modifier = Modifier.testTag("owner_finance_tab_orders")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedSection) {
                0 -> {
                    item {
                        FinanceSummaryBanner(
                            title = "Total Recorded Expenses",
                            total = formatEtb(totalExpenses),
                            subtitle = "${expenses.size} entries (Supplies, Rent, Salaries, Utilities)",
                            accent = CrimsonError,
                            actionLabel = "Add Expense",
                            onAction = {
                                editingExpense = null
                                showExpenseDialog = true
                            },
                            testTag = "owner_add_expense_button"
                        )
                    }
                    if (expenses.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Payments,
                                title = "No expenses yet",
                                subtitle = "Log cafe supplies, staff salaries, rent, and utilities to track true profit."
                            )
                        }
                    } else {
                        items(expenses, key = { it.id }) { exp ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = exp.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(exp.parsedCategory().label)
                                                exp.createdAt?.toDate()?.let {
                                                    append(" • ")
                                                    append(dateFmt.format(it))
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (exp.notes.isNotBlank()) {
                                            Text(
                                                text = exp.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "−${formatEtb(exp.amountEtb)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = CrimsonError
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingExpense = exp
                                            showExpenseDialog = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit expense")
                                        }
                                        IconButton(onClick = { deleteExpenseTarget = exp }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete expense",
                                                tint = CrimsonError
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        FinanceSummaryBanner(
                            title = "Walk-In & Extra Income",
                            total = formatEtb(totalManualIncome),
                            subtitle = "${incomes.size} entries (In-store, Catering, Wholesale)",
                            accent = SageSuccess,
                            actionLabel = "Add Income",
                            onAction = {
                                editingIncome = null
                                showIncomeDialog = true
                            },
                            testTag = "owner_add_income_button"
                        )
                    }
                    if (incomes.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.TrendingUp,
                                title = "No manual income yet",
                                subtitle = "Record walk-in cafe sales, catering events, or wholesale bean sales."
                            )
                        }
                    } else {
                        items(incomes, key = { it.id }) { inc ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = inc.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(inc.parsedSource().label)
                                                inc.createdAt?.toDate()?.let {
                                                    append(" • ")
                                                    append(dateFmt.format(it))
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (inc.notes.isNotBlank()) {
                                            Text(
                                                text = inc.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "+${formatEtb(inc.amountEtb)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = SageSuccess
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingIncome = inc
                                            showIncomeDialog = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit income")
                                        }
                                        IconButton(onClick = { deleteIncomeTarget = inc }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete income",
                                                tint = CrimsonError
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Surface(
                            color = SaffronGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Online Order Revenue",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatEtb(totalOnlineIncome),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SageSuccess
                                )
                                Text(
                                    text = "${nonCancelledOrders.size} active/completed orders (excluding cancelled)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (orders.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.ReceiptLong,
                                title = "No online orders yet",
                                subtitle = "Customer app orders will appear here automatically."
                            )
                        }
                    } else {
                        items(orders, key = { it.id }) { order ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${order.orderNumber} • ${order.customerName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(order.parsedPaymentMethod().displayName)
                                                append(" • ")
                                                append(order.paymentStatus.replace('_', ' '))
                                                order.createdAt?.toDate()?.let {
                                                    append(" • ")
                                                    append(dateFmt.format(it))
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OrderStatusBadge(order.parsedStatus())
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = formatEtb(order.totalEtb),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (order.parsedStatus() == OrderStatus.CANCELLED) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else SageSuccess
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        ExpenseEditorDialog(
            initial = editingExpense,
            isSubmitting = isSubmitting,
            onDismiss = { showExpenseDialog = false },
            onSave = { title, cat, amount, notes ->
                onSaveExpense(editingExpense?.id, title, cat, amount, notes) {
                    showExpenseDialog = false
                }
            }
        )
    }

    if (showIncomeDialog) {
        IncomeEditorDialog(
            initial = editingIncome,
            isSubmitting = isSubmitting,
            onDismiss = { showIncomeDialog = false },
            onSave = { title, source, amount, notes ->
                onSaveIncome(editingIncome?.id, title, source, amount, notes) {
                    showIncomeDialog = false
                }
            }
        )
    }

    deleteExpenseTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteExpenseTarget = null },
            title = { Text("Delete Expense?") },
            text = { Text("Remove \"${target.title}\" (${formatEtb(target.amountEtb)}) from your expense ledger?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(target.id)
                        deleteExpenseTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteExpenseTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteIncomeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteIncomeTarget = null },
            title = { Text("Delete Income Record?") },
            text = { Text("Remove \"${target.title}\" (${formatEtb(target.amountEtb)}) from your income ledger?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteIncome(target.id)
                        deleteIncomeTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteIncomeTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FinanceSummaryBanner(
    title: String,
    total: String,
    subtitle: String,
    accent: Color,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    Surface(
        color = accent.copy(alpha = 0.13f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(total, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = accent)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(testTag)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ExpenseEditorDialog(
    initial: CafeExpense?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, ExpenseCategory, Double, String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var amountText by remember { mutableStateOf(initial?.amountEtb?.takeIf { it > 0 }?.let { it.toLong().toString() }.orEmpty()) }
    var category by remember { mutableStateOf(initial?.parsedCategory() ?: ExpenseCategory.SUPPLIES) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Record Expense" else "Edit Expense") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Title (e.g. Green Coffee Beans)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text("Amount (ETB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { Text(it, color = CrimsonError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    val parsed = amountText.trim().toDoubleOrNull()
                    if (title.trim().isEmpty()) {
                        errorMsg = "Enter an expense title."
                    } else if (parsed == null || parsed <= 0.0) {
                        errorMsg = "Enter a valid ETB amount."
                    } else {
                        onSave(title.trim(), category, parsed, notes.trim())
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun IncomeEditorDialog(
    initial: ManualIncomeRecord?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, IncomeSource, Double, String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var amountText by remember { mutableStateOf(initial?.amountEtb?.takeIf { it > 0 }?.let { it.toLong().toString() }.orEmpty()) }
    var source by remember { mutableStateOf(initial?.parsedSource() ?: IncomeSource.WALK_IN) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Record Other Income" else "Edit Income") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Title (e.g. Daily Walk-In Sales)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text("Amount (ETB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Source", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IncomeSource.entries.forEach { src ->
                        FilterChip(
                            selected = source == src,
                            onClick = { source = src },
                            label = { Text(src.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { Text(it, color = CrimsonError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    val parsed = amountText.trim().toDoubleOrNull()
                    if (title.trim().isEmpty()) {
                        errorMsg = "Enter an income title."
                    } else if (parsed == null || parsed <= 0.0) {
                        errorMsg = "Enter a valid ETB amount."
                    } else {
                        onSave(title.trim(), source, parsed, notes.trim())
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
