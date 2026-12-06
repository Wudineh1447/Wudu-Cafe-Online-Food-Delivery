package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AdminBriefUiState
import com.example.data.model.CafeCategory
import com.example.data.model.DeliveryPersonnel
import com.example.data.model.MenuProduct
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.VehicleType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.PaymentBadge
import com.example.ui.components.ProductFoodImage
import com.example.ui.components.encodeFoodPhotoFromUri
import com.example.ui.components.formatEtb
import com.example.ui.state.UiState
import com.example.ui.theme.AdminIndigo
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.launch

@Composable
fun AdminOrdersScreen(
    ordersState: UiState<List<Order>>,
    ridersState: UiState<List<DeliveryPersonnel>>,
    briefState: AdminBriefUiState,
    onGenerateBrief: (List<Order>) -> Unit,
    onAdvanceOrder: (Order, OrderStatus, DeliveryPersonnel?) -> Unit
) {
    var filterStatus by remember { mutableStateOf<OrderStatus?>(null) }
    var assignDialogOrder by remember { mutableStateOf<Order?>(null) }

    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val riders = (ridersState as? UiState.Success)?.data.orEmpty().filter { it.approved }

    val filtered = remember(orders, filterStatus) {
        if (filterStatus == null) orders else orders.filter { it.parsedStatus() == filterStatus }
    }

    val totalRevenue = orders.filter { it.parsedStatus() != OrderStatus.CANCELLED }.sumOf { it.totalEtb }
    val pendingCount = orders.count { it.parsedStatus() == OrderStatus.PENDING }
    val kitchenCount = orders.count {
        it.parsedStatus() in listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING)
    }

    when (ordersState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(Icons.Rounded.ReceiptLong, "Admin stream error", ordersState.message)
        }
        is UiState.Success -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminKpiCard("Pending", "$pendingCount", SaffronGold, Modifier.weight(1f))
                        AdminKpiCard("Kitchen", "$kitchenCount", TerracottaPrimary, Modifier.weight(1f))
                        AdminKpiCard("Sales", formatEtb(totalRevenue), SageSuccess, Modifier.weight(1.3f))
                    }
                }

                item {
                    Surface(
                        color = AdminIndigo.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AdminIndigo.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AdminIndigo, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Gemini Ops Brief", style = MaterialTheme.typography.titleMedium, color = AdminIndigo)
                                }
                                OutlinedButton(
                                    onClick = { onGenerateBrief(orders) },
                                    enabled = briefState !is AdminBriefUiState.Loading,
                                    modifier = Modifier.testTag("admin_generate_brief_button")
                                ) {
                                    Text(if (briefState is AdminBriefUiState.Idle) "Summarize" else "Refresh")
                                }
                            }
                            when (briefState) {
                                is AdminBriefUiState.Idle -> Text(
                                    text = "Tap Summarize for an AI priority brief across kitchen prep, payments, and rider dispatch.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                is AdminBriefUiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Analyzing live cafe queue...", style = MaterialTheme.typography.bodyMedium)
                                }
                                is AdminBriefUiState.Streaming -> Text(briefState.text, style = MaterialTheme.typography.bodyMedium)
                                is AdminBriefUiState.Success -> Text(briefState.text, style = MaterialTheme.typography.bodyMedium)
                                is AdminBriefUiState.Error -> Text(briefState.message, color = CrimsonError, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filterStatus == null,
                                onClick = { filterStatus = null },
                                label = { Text("All (${orders.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AdminIndigo,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        listOf(
                            OrderStatus.PENDING,
                            OrderStatus.CONFIRMED,
                            OrderStatus.PREPARING,
                            OrderStatus.READY_FOR_PICKUP,
                            OrderStatus.OUT_FOR_DELIVERY,
                            OrderStatus.DELIVERED
                        ).forEach { st ->
                            item {
                                FilterChip(
                                    selected = filterStatus == st,
                                    onClick = { filterStatus = if (filterStatus == st) null else st },
                                    label = { Text(st.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AdminIndigo,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "No orders in this queue",
                            subtitle = "New Customer orders appear here automatically in real time."
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { order ->
                        AdminOrderCard(
                            order = order,
                            onAdvance = { next ->
                                if (next == OrderStatus.READY_FOR_PICKUP && riders.isNotEmpty()) {
                                    assignDialogOrder = order
                                } else {
                                    onAdvanceOrder(order, next, null)
                                }
                            },
                            onCancel = { onAdvanceOrder(order, OrderStatus.CANCELLED, null) }
                        )
                    }
                }
            }
        }
    }

    assignDialogOrder?.let { targetOrder ->
        AlertDialog(
            onDismissRequest = { assignDialogOrder = null },
            title = { Text("Dispatch ${targetOrder.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Broadcast to all approved riders or assign a specific rider:")
                    Button(
                        onClick = {
                            onAdvanceOrder(targetOrder, OrderStatus.READY_FOR_PICKUP, null)
                            assignDialogOrder = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Broadcast to All Available Riders")
                    }
                    riders.forEach { rider ->
                        OutlinedButton(
                            onClick = {
                                onAdvanceOrder(targetOrder, OrderStatus.READY_FOR_PICKUP, rider)
                                assignDialogOrder = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Assign: ${rider.name} (${rider.parsedDuty().label})")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { assignDialogOrder = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: Order,
    onAdvance: (OrderStatus) -> Unit,
    onCancel: () -> Unit
) {
    val status = order.parsedStatus()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${order.customerName} • ${order.customerPhone}", style = MaterialTheme.typography.bodyMedium)
                }
                OrderStatusBadge(status)
            }

            Text(
                text = "Deliver to: ${order.deliverySubCity}, ${order.deliveryStreetDetails}" +
                    if (order.deliveryLandmark.isNotBlank()) " (${order.deliveryLandmark})" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PaymentBadge(order.parsedPaymentMethod(), order.parsedPaymentStatus())
            Text(
                text = "Ref: ${order.paymentReference} • Total: ${formatEtb(order.totalEtb)}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                order.items.forEach { item ->
                    Text("• ${item.quantity}x ${item.productName}", style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (order.riderName.isNotBlank()) {
                Text(
                    text = "Assigned Rider: ${order.riderName} (${order.riderVehicle})",
                    style = MaterialTheme.typography.labelLarge,
                    color = RiderTeal
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (status) {
                    OrderStatus.PENDING -> {
                        Button(
                            onClick = { onAdvance(OrderStatus.CONFIRMED) },
                            colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("admin_confirm_${order.id}")
                        ) {
                            Text("Confirm Order")
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError)
                        ) {
                            Text("Cancel")
                        }
                    }
                    OrderStatus.CONFIRMED -> {
                        Button(
                            onClick = { onAdvance(OrderStatus.PREPARING) },
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Start Preparing")
                        }
                    }
                    OrderStatus.PREPARING -> {
                        Button(
                            onClick = { onAdvance(OrderStatus.READY_FOR_PICKUP) },
                            colors = ButtonDefaults.buttonColors(containerColor = RiderTeal, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Ready for Rider Pickup")
                        }
                    }
                    OrderStatus.READY_FOR_PICKUP -> {
                        OutlinedButton(
                            onClick = { onAdvance(OrderStatus.READY_FOR_PICKUP) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Waiting for Rider • Reassign")
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}

@Composable
fun AdminPaymentsScreen(
    paymentsState: UiState<List<PaymentRecord>>,
    onVerifyPayment: (PaymentRecord, Boolean) -> Unit
) {
    when (paymentsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(Icons.Rounded.Payments, "Payment stream error", paymentsState.message)
        }
        is UiState.Success -> {
            val payments = paymentsState.data
            if (payments.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Payments,
                        title = "No payments submitted yet",
                        subtitle = "Telebirr, CBE, and CBE Birr transaction proofs appear here for verification."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Payment Verification", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Confirm Telebirr, CBE, or CBE Birr receipts to auto-confirm orders",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(payments, key = { it.id }) { pay ->
                        val pStatus = pay.parsedStatus()
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(pay.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(formatEtb(pay.amountEtb), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                PaymentBadge(pay.parsedMethod(), pStatus)
                                Text("Customer: ${pay.customerName} • Account: ${pay.payerAccount}", style = MaterialTheme.typography.bodyMedium)
                                Text("Transaction Ref: ${pay.transactionRef}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                                if (pStatus == PaymentStatus.PENDING_VERIFICATION) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { onVerifyPayment(pay, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SageSuccess, contentColor = Color.White),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Verify & Confirm")
                                        }
                                        OutlinedButton(
                                            onClick = { onVerifyPayment(pay, false) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Reject")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminMenuAndRidersScreen(
    categoriesState: UiState<List<CafeCategory>>,
    productsState: UiState<List<MenuProduct>>,
    ridersState: UiState<List<DeliveryPersonnel>>,
    isSubmitting: Boolean,
    isSelfRider: Boolean,
    onSeedMenu: () -> Unit,
    onSaveProduct: (String?, String, String, String, String, Double, Long, String, String, Boolean, Boolean, () -> Unit) -> Unit,
    onToggleProduct: (MenuProduct) -> Unit,
    onRegisterRider: (String, String, String, VehicleType, String, () -> Unit) -> Unit,
    onToggleRiderApproved: (DeliveryPersonnel) -> Unit,
    onActivateSelfRider: () -> Unit
) {
    var showAddProduct by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<MenuProduct?>(null) }
    var showAddRider by remember { mutableStateOf(false) }

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val riders = (ridersState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Delivery Personnel Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Delivery Riders", style = MaterialTheme.typography.headlineMedium)
                    Text("Connected drivers & courier fleet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { showAddRider = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Rider")
                }
            }
        }

        if (!isSelfRider) {
            item {
                OutlinedButton(
                    onClick = onActivateSelfRider,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeliveryDining, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Register My Account as Rider (Test Rider Portal)")
                }
            }
        }

        if (riders.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.DeliveryDining,
                    title = "No riders registered yet",
                    subtitle = "Register a Rider by their Google Account UID (copied from their Profile) or register yourself to test delivery."
                )
            }
        } else {
            items(riders, key = { it.riderId }) { rider ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rider.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${rider.parsedVehicle().label} (${rider.plateNumber}) • ${rider.phone}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Status: ${rider.parsedDuty().label} • Trips: ${rider.totalCompletedDeliveries}",
                                style = MaterialTheme.typography.labelMedium,
                                color = RiderTeal
                            )
                        }
                        Switch(
                            checked = rider.approved,
                            onCheckedChange = { onToggleRiderApproved(rider) }
                        )
                    }
                }
            }
        }

        // Menu Management Section
        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Menu Catalog", style = MaterialTheme.typography.headlineMedium)
                    Text("Live items visible to Customers", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { showAddProduct = true },
                    enabled = categories.isNotEmpty(),
                    modifier = Modifier.testTag("admin_add_menu_item_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Item")
                }
            }
        }

        if (products.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.RestaurantMenu,
                    title = "Menu is empty",
                    subtitle = "Load the curated Wudu Cafe starter menu or add items.",
                    actionLabel = "Load Starter Menu",
                    onAction = onSeedMenu
                )
            }
        } else {
            items(products, key = { it.id }) { prod ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingProduct = prod }
                        .testTag("admin_product_card_${prod.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProductFoodImage(
                            imageBase64 = prod.imageBase64,
                            imageKey = prod.imageKey,
                            contentDescription = prod.name,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(prod.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${prod.categoryName} • ${formatEtb(prod.priceEtb)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (prod.imageBase64.isNotBlank()) "Custom food photo uploaded" else "Preset style • Tap edit to upload photo",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (prod.imageBase64.isNotBlank()) SageSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { editingProduct = prod },
                            modifier = Modifier.testTag("edit_product_${prod.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit menu item and photo",
                                tint = AdminIndigo
                            )
                        }
                        Switch(
                            checked = prod.active,
                            onCheckedChange = { onToggleProduct(prod) }
                        )
                    }
                }
            }
        }
    }

    if ((showAddProduct || editingProduct != null) && categories.isNotEmpty()) {
        val targetProduct = editingProduct
        ProductEditorSheet(
            existingProduct = targetProduct,
            categories = categories,
            isSubmitting = isSubmitting,
            onDismiss = {
                showAddProduct = false
                editingProduct = null
            },
            onSave = { cat, name, desc, price, prep, imgKey, imgBase64, featured, active ->
                onSaveProduct(
                    targetProduct?.id,
                    cat.id,
                    cat.name,
                    name,
                    desc,
                    price,
                    prep,
                    imgKey,
                    imgBase64,
                    featured,
                    active
                ) {
                    showAddProduct = false
                    editingProduct = null
                }
            }
        )
    }

    if (showAddRider) {
        AddRiderDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showAddRider = false },
            onSave = { uid, name, phone, vehicle, plate ->
                onRegisterRider(uid, name, phone, vehicle, plate) {
                    showAddRider = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    existingProduct: MenuProduct?,
    categories: List<CafeCategory>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (CafeCategory, String, String, Double, Long, String, String, Boolean, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initialCat = remember(existingProduct, categories) {
        categories.firstOrNull { it.id == existingProduct?.categoryId } ?: categories.first()
    }
    var selectedCat by remember(existingProduct) { mutableStateOf(initialCat) }
    var name by remember(existingProduct) { mutableStateOf(existingProduct?.name ?: "") }
    var desc by remember(existingProduct) { mutableStateOf(existingProduct?.description ?: "") }
    var priceText by remember(existingProduct) {
        mutableStateOf(
            if (existingProduct != null && existingProduct.priceEtb > 0) {
                if (existingProduct.priceEtb % 1.0 == 0.0) existingProduct.priceEtb.toLong().toString()
                else existingProduct.priceEtb.toString()
            } else "220"
        )
    }
    var prepText by remember(existingProduct) {
        mutableStateOf((existingProduct?.prepTimeMinutes ?: 12L).toString())
    }
    var imageKey by remember(existingProduct) { mutableStateOf(existingProduct?.imageKey ?: "coffee") }
    var imageBase64 by remember(existingProduct) { mutableStateOf(existingProduct?.imageBase64 ?: "") }
    var featured by remember(existingProduct) { mutableStateOf(existingProduct?.featured ?: true) }
    var active by remember(existingProduct) { mutableStateOf(existingProduct?.active ?: true) }
    var isEncodingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    isEncodingPhoto = true
                    photoError = null
                    encodeFoodPhotoFromUri(context, uri)
                        .onSuccess { encoded ->
                            imageBase64 = encoded
                        }
                        .onFailure { err ->
                            photoError = err.message ?: "Could not load selected photo"
                        }
                    isEncodingPhoto = false
                }
            }
        }
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingProduct == null) "Add Menu Item" else "Edit Menu Item",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            // Food photo preview + upload controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                ProductFoodImage(
                    imageBase64 = imageBase64,
                    imageKey = imageKey,
                    contentDescription = "Food photo preview",
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = if (imageBase64.isNotBlank()) SageSuccess.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (imageBase64.isNotBlank()) "Uploaded Food Photo" else "Preset: $imageKey",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (isEncodingPhoto) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("Processing photo...", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isEncodingPhoto && !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminIndigo,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("upload_food_photo_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (imageBase64.isBlank()) "Upload Photo" else "Change Photo")
                }
                if (imageBase64.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            imageBase64 = ""
                            photoError = null
                        },
                        enabled = !isEncodingPhoto && !isSubmitting,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("remove_food_photo_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove uploaded photo", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove")
                    }
                }
            }

            photoError?.let { err ->
                Text(
                    text = err,
                    color = CrimsonError,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCat.id == cat.id,
                        onClick = { selectedCat = cat },
                        label = { Text(cat.name) }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Dish / Drink Name *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_product_name_input")
            )
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("Description") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price (ETB) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = prepText,
                    onValueChange = { prepText = it },
                    label = { Text("Prep Min") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            if (imageBase64.isBlank()) {
                Text("Fallback Style (when no photo uploaded)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("coffee", "breakfast", "sandwich", "hero")) { key ->
                        FilterChip(
                            selected = imageKey == key,
                            onClick = { imageKey = key },
                            label = { Text(key) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(checked = active, onCheckedChange = { active = it })
                    Text("Visible in Menu", style = MaterialTheme.typography.bodyMedium)
                }
            }

            val price = priceText.toDoubleOrNull() ?: 0.0
            val prep = prepText.toLongOrNull() ?: 10L
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.4f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(selectedCat, name, desc, price, prep, imageKey, imageBase64, featured, active)
                    },
                    enabled = !isSubmitting && !isEncodingPhoto && name.isNotBlank() && price > 0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.6f)
                        .height(50.dp)
                        .testTag("save_menu_item_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (existingProduct == null) "Publish Item" else "Save Changes")
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AddRiderDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, VehicleType, String) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var vehicle by remember { mutableStateOf(VehicleType.MOTORCYCLE) }
    var plate by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connect New Rider") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it },
                    label = { Text("Rider Account UID *") },
                    placeholder = { Text("Paste UID from Rider's Workspace sheet") },
                    singleLine = true
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Rider Name *") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VehicleType.entries.forEach { v ->
                        FilterChip(
                            selected = vehicle == v,
                            onClick = { vehicle = v },
                            label = { Text(v.label) }
                        )
                    }
                }
                OutlinedTextField(value = plate, onValueChange = { plate = it }, label = { Text("Plate / ID") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(uid, name, phone, vehicle, plate) },
                enabled = !isSubmitting && uid.isNotBlank() && name.isNotBlank() && phone.isNotBlank()
            ) {
                Text("Connect Rider")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
