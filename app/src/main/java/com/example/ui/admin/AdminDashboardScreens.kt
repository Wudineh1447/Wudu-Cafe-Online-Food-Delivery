package com.example.ui.admin

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AdminBriefUiState
import com.example.data.model.CafeCategory
import com.example.data.model.CafeEmployee
import com.example.data.model.DeliveryPersonnel
import com.example.data.model.EmployeeRole
import com.example.data.model.MenuProduct
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.Promotion
import com.example.data.model.UserProfile
import com.example.data.model.VehicleType
import com.example.ui.auth.BiometricAvailability
import com.example.ui.components.AppUpdateBannerCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InteractiveDeliveryMapCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.PaymentBadge
import com.example.ui.components.ProductFoodImage
import com.example.ui.components.SecurityDisplayAndUpdateSettingsCard
import com.example.ui.components.encodeFoodPhotoFromUri
import com.example.ui.components.fetchCurrentDeviceLocation
import com.example.ui.components.formatEtb
import com.example.ui.components.guessSubCityCoords
import com.example.ui.components.hasLocationPermission
import com.example.ui.state.UiState
import com.example.ui.theme.AdminIndigo
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.TerracottaPrimary
import com.example.update.AppUpdateCheckState
import com.example.update.AppUpdateInfo
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrdersScreen(
    ordersState: UiState<List<Order>>,
    ridersState: UiState<List<DeliveryPersonnel>>,
    productsCount: Int,
    customersCount: Int,
    briefState: AdminBriefUiState,
    isSubmitting: Boolean = false,
    biometricEnabled: Boolean = false,
    biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    useSystemFont: Boolean = true,
    useBlackTheme: Boolean = false,
    updateCheckState: AppUpdateCheckState = AppUpdateCheckState.Idle,
    onToggleBiometric: (Boolean) -> Unit = {},
    onToggleSystemFont: (Boolean) -> Unit = {},
    onToggleTheme: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: (AppUpdateInfo, Boolean) -> Unit = { _, _ -> },
    onGenerateBrief: (List<Order>) -> Unit,
    onAdvanceOrder: (Order, OrderStatus, DeliveryPersonnel?) -> Unit,
    onSendLocationToRider: (Order, Double, Double, () -> Unit) -> Unit = { _, _, _, done -> done() }
) {
    var filterStatus by remember { mutableStateOf<OrderStatus?>(null) }
    var assignDialogOrder by remember { mutableStateOf<Order?>(null) }
    var mapPinOrder by remember { mutableStateOf<Order?>(null) }
    var showSalesReport by remember { mutableStateOf(false) }
    var showAdminSettingsSheet by remember { mutableStateOf(false) }

    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val riders = (ridersState as? UiState.Success)?.data.orEmpty().filter { it.approved }

    val filtered = remember(orders, filterStatus) {
        if (filterStatus == null) orders else orders.filter { it.parsedStatus() == filterStatus }
    }

    val validOrders = remember(orders) { orders.filter { it.parsedStatus() != OrderStatus.CANCELLED } }
    val totalRevenue = validOrders.sumOf { it.totalEtb }
    val pendingCount = orders.count { it.parsedStatus() == OrderStatus.PENDING }
    val kitchenCount = orders.count {
        it.parsedStatus() in listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING)
    }
    val completedCount = orders.count { it.parsedStatus() == OrderStatus.DELIVERED }
    val bestSellers = remember(validOrders) {
        validOrders.flatMap { it.items }
            .groupBy { it.productName }
            .map { (name, items) ->
                Triple(name, items.sumOf { it.quantity }, items.sumOf { it.lineTotalEtb })
            }
            .sortedByDescending { it.second }
            .take(5)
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
                if (updateCheckState is AppUpdateCheckState.UpdateAvailable) {
                    item {
                        AppUpdateBannerCard(
                            updateInfo = updateCheckState.info,
                            portalName = "Admin",
                            onUpdateClick = { onDownloadUpdate(updateCheckState.info, false) }
                        )
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { showAdminSettingsSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_orders_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Admin Settings (Fingerprint, Font & Updates)")
                    }
                }
                item {
                    val fontScale = LocalConfiguration.current.fontScale
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val useTwoCol = fontScale >= 1.2f || maxWidth < 360.dp
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (useTwoCol) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AdminKpiCard("Pending", "$pendingCount", SaffronGold, Modifier.weight(1f))
                                    AdminKpiCard("Kitchen", "$kitchenCount", TerracottaPrimary, Modifier.weight(1f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AdminKpiCard("Completed", "$completedCount", SageSuccess, Modifier.weight(1f))
                                    AdminKpiCard("Orders", "${orders.size}", AdminIndigo, Modifier.weight(1f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AdminKpiCard("Menu / Users", "$productsCount / $customersCount", RiderTeal, Modifier.weight(1f))
                                    AdminKpiCard("Sales", formatEtb(totalRevenue), SageSuccess, Modifier.weight(1f))
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AdminKpiCard("Pending", "$pendingCount", SaffronGold, Modifier.weight(1f))
                                    AdminKpiCard("Kitchen", "$kitchenCount", TerracottaPrimary, Modifier.weight(1f))
                                    AdminKpiCard("Completed", "$completedCount", SageSuccess, Modifier.weight(1f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AdminKpiCard("Orders", "${orders.size}", AdminIndigo, Modifier.weight(1f))
                                    AdminKpiCard("Menu / Users", "$productsCount / $customersCount", RiderTeal, Modifier.weight(1.1f))
                                    AdminKpiCard("Sales", formatEtb(totalRevenue), SageSuccess, Modifier.weight(1.3f))
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSalesReport = !showSalesReport }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = SageSuccess, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sales & Best-Sellers Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Icon(
                                    imageVector = if (showSalesReport) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (showSalesReport) "Collapse report" else "Expand report"
                                )
                            }
                            if (showSalesReport) {
                                Text("Payment Channels", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                PaymentMethod.entries.forEach { method ->
                                    val methodOrders = validOrders.filter { it.parsedPaymentMethod() == method }
                                    val sum = methodOrders.sumOf { it.totalEtb }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${method.displayName} (${methodOrders.size})", style = MaterialTheme.typography.bodyMedium)
                                        Text(formatEtb(sum), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (bestSellers.isNotEmpty()) {
                                    HorizontalDivider()
                                    Text("Best-Selling Products", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    bestSellers.forEachIndexed { idx, (prodName, qty, rev) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${idx + 1}. $prodName (${qty}x)", style = MaterialTheme.typography.bodyMedium)
                                            Text(formatEtb(rev), style = MaterialTheme.typography.bodyMedium, color = SageSuccess, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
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
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AdminIndigo, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Gemini Ops Brief", style = MaterialTheme.typography.titleMedium, color = AdminIndigo)
                                }
                                OutlinedButton(
                                    onClick = { onGenerateBrief(orders) },
                                    enabled = briefState !is AdminBriefUiState.Loading,
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .testTag("admin_generate_brief_button")
                                ) {
                                    Text(if (briefState is AdminBriefUiState.Idle) "Summarize" else "Refresh", maxLines = 1, softWrap = false)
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
                            onOpenMapPin = { mapPinOrder = order },
                            onCancel = { onAdvanceOrder(order, OrderStatus.CANCELLED, null) }
                        )
                    }
                }
            }
        }
    }

    if (showAdminSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { showAdminSettingsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 16.dp)
            ) {
                SecurityDisplayAndUpdateSettingsCard(
                    title = "Admin Settings • Theme, Font & Updates",
                    portalLabel = "Admin Portal",
                    biometricEnabled = biometricEnabled,
                    biometricAvailability = biometricAvailability,
                    useSystemFont = useSystemFont,
                    showThemeToggle = true,
                    useBlackTheme = useBlackTheme,
                    updateCheckState = updateCheckState,
                    onToggleBiometric = onToggleBiometric,
                    onToggleSystemFont = onToggleSystemFont,
                    onToggleTheme = onToggleTheme,
                    onCheckForUpdates = onCheckForUpdates,
                    onDownloadUpdate = onDownloadUpdate
                )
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

    mapPinOrder?.let { targetOrder ->
        AdminMapPinDialog(
            order = targetOrder,
            isSubmitting = isSubmitting,
            onDismiss = { mapPinOrder = null },
            onSendToRider = { lat, lng ->
                onSendLocationToRider(targetOrder, lat, lng) {
                    mapPinOrder = null
                }
            }
        )
    }
}

@Composable
private fun AdminMapPinDialog(
    order: Order,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSendToRider: (Double, Double) -> Unit
) {
    val context = LocalContext.current
    val initialCoords = remember(order) {
        if (order.deliveryLat != 0.0 && order.deliveryLng != 0.0) {
            order.deliveryLat to order.deliveryLng
        } else {
            guessSubCityCoords(order.deliverySubCity)
        }
    }
    var pinLat by remember(order) { mutableStateOf(initialCoords.first) }
    var pinLng by remember(order) { mutableStateOf(initialCoords.second) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentDeviceLocation(
                context = context,
                onSuccess = { lat, lng ->
                    pinLat = lat
                    pinLng = lng
                    gpsStatus = "Updated pin from GPS"
                },
                onError = { err -> gpsStatus = err }
            )
        } else {
            gpsStatus = "Location permission denied. Tap map to place pin."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delivery Pin • ${order.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${order.deliverySubCity}, ${order.deliveryStreetDetails}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                InteractiveDeliveryMapCard(
                    deliveryLat = pinLat,
                    deliveryLng = pinLng,
                    riderLat = order.riderLat,
                    riderLng = order.riderLng,
                    cafeLat = order.cafeLat,
                    cafeLng = order.cafeLng,
                    destinationLabel = "${order.customerName} (${order.deliveryStreetDetails})",
                    locationVerifiedForRider = order.locationSharedToRider,
                    editable = true,
                    onLocationPicked = { lat, lng ->
                        pinLat = lat
                        pinLng = lng
                        gpsStatus = "Custom pin set on map"
                    },
                    onRequestGps = {
                        if (hasLocationPermission(context)) {
                            fetchCurrentDeviceLocation(
                                context = context,
                                onSuccess = { lat, lng ->
                                    pinLat = lat
                                    pinLng = lng
                                    gpsStatus = "Updated pin from GPS"
                                },
                                onError = { err -> gpsStatus = err }
                            )
                        } else {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                )
                gpsStatus?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = AdminIndigo)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendToRider(pinLat, pinLng) },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = RiderTeal, contentColor = Color.White)
            ) {
                Text("Send Pin to Rider")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOrderCard(
    order: Order,
    onAdvance: (OrderStatus) -> Unit,
    onOpenMapPin: () -> Unit,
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
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.padding(end = 8.dp).align(Alignment.CenterVertically)) {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${order.customerName} • ${order.customerPhone}", style = MaterialTheme.typography.bodyMedium)
                }
                OrderStatusBadge(status, modifier = Modifier.align(Alignment.CenterVertically))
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

            if (order.customerConfirmedDelivery) {
                Surface(
                    color = SageSuccess.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Customer Confirmed Received ✓",
                        color = SageSuccess,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (status != OrderStatus.CANCELLED && status != OrderStatus.DELIVERED) {
                OutlinedButton(
                    onClick = onOpenMapPin,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("admin_map_pin_${order.id}")
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (order.locationSharedToRider) "Map Pin Sent to Rider ✓ (Edit)" else "View Map & Send Location to Rider"
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (status) {
                    OrderStatus.PENDING -> {
                        Button(
                            onClick = { onAdvance(OrderStatus.CONFIRMED) },
                            colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White),
                            modifier = Modifier.testTag("admin_confirm_${order.id}")
                        ) {
                            Text("Confirm Order", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError)
                        ) {
                            Text("Cancel", maxLines = 1, softWrap = false)
                        }
                    }
                    OrderStatus.CONFIRMED -> {
                        Button(
                            onClick = { onAdvance(OrderStatus.PREPARING) },
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Start Preparing", maxLines = 1, softWrap = false)
                        }
                    }
                    OrderStatus.PREPARING -> {
                        Button(
                            onClick = { onAdvance(OrderStatus.READY_FOR_PICKUP) },
                            colors = ButtonDefaults.buttonColors(containerColor = RiderTeal, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ready for Rider Pickup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OrderStatus.READY_FOR_PICKUP -> {
                        OutlinedButton(
                            onClick = { onAdvance(OrderStatus.READY_FOR_PICKUP) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Waiting for Rider • Reassign", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(pay.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterVertically))
                                    Text(formatEtb(pay.amountEtb), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.align(Alignment.CenterVertically))
                                }
                                PaymentBadge(pay.parsedMethod(), pStatus)
                                Text("Customer: ${pay.customerName} • Account: ${pay.payerAccount}", style = MaterialTheme.typography.bodyMedium)
                                Text("Transaction Ref: ${pay.transactionRef}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                                if (pStatus == PaymentStatus.PENDING_VERIFICATION) {
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onVerifyPayment(pay, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SageSuccess, contentColor = Color.White)
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Verify & Confirm", maxLines = 1, softWrap = false)
                                        }
                                        OutlinedButton(
                                            onClick = { onVerifyPayment(pay, false) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Reject", maxLines = 1, softWrap = false)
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
    promotionsState: UiState<List<Promotion>>,
    ridersState: UiState<List<DeliveryPersonnel>>,
    employeesState: UiState<List<CafeEmployee>> = UiState.Success(emptyList()),
    customersState: UiState<List<UserProfile>>,
    isSubmitting: Boolean,
    isSelfRider: Boolean,
    biometricEnabled: Boolean = false,
    biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    useSystemFont: Boolean = true,
    useBlackTheme: Boolean = false,
    updateCheckState: AppUpdateCheckState = AppUpdateCheckState.Idle,
    onToggleBiometric: (Boolean) -> Unit = {},
    onToggleSystemFont: (Boolean) -> Unit = {},
    onToggleTheme: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: (AppUpdateInfo, Boolean) -> Unit = { _, _ -> },
    onSeedMenu: () -> Unit,
    onCreateCategory: (String, String, () -> Unit) -> Unit,
    onSaveProduct: (String?, String, String, String, String, Double, Long, String, String, Boolean, Boolean, () -> Unit) -> Unit,
    onToggleProduct: (MenuProduct) -> Unit,
    onDeleteProduct: (MenuProduct, () -> Unit) -> Unit,
    onSavePromotion: (String, String, String, Long, Double, () -> Unit) -> Unit,
    onTogglePromotion: (Promotion) -> Unit,
    onDeletePromotion: (Promotion) -> Unit,
    onRegisterRider: (String, String, String, VehicleType, String, () -> Unit) -> Unit,
    onToggleRiderApproved: (DeliveryPersonnel) -> Unit,
    onActivateSelfRider: () -> Unit,
    onSaveEmployee: (String?, String, EmployeeRole, String, Double, Boolean, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _, done -> done() },
    onToggleEmployeeActive: (CafeEmployee) -> Unit = {},
    onDeleteEmployee: (String) -> Unit = {}
) {
    var showAddProduct by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<MenuProduct?>(null) }
    var showAddRider by remember { mutableStateOf(false) }
    var prefillRiderCustomer by remember { mutableStateOf<UserProfile?>(null) }
    var showAddCategory by remember { mutableStateOf(false) }
    var showAddPromo by remember { mutableStateOf(false) }
    var showEmployeeDialog by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<CafeEmployee?>(null) }
    var deleteEmployeeTarget by remember { mutableStateOf<CafeEmployee?>(null) }

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val promotions = (promotionsState as? UiState.Success)?.data.orEmpty()
    val riders = (ridersState as? UiState.Success)?.data.orEmpty()
    val employees = (employeesState as? UiState.Success)?.data.orEmpty()
    val activeEmployeesCount = remember(employees) { employees.count { it.active } }
    val monthlyPayrollEtb = remember(employees) { employees.filter { it.active }.sumOf { it.monthlySalaryEtb } }
    val customers = (customersState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (updateCheckState is AppUpdateCheckState.UpdateAvailable) {
            item {
                AppUpdateBannerCard(
                    updateInfo = updateCheckState.info,
                    portalName = "Admin",
                    onUpdateClick = { onDownloadUpdate(updateCheckState.info, false) }
                )
            }
        }
        item {
            SecurityDisplayAndUpdateSettingsCard(
                title = "Admin Settings • Theme, Font & Updates",
                portalLabel = "Admin Portal",
                biometricEnabled = biometricEnabled,
                biometricAvailability = biometricAvailability,
                useSystemFont = useSystemFont,
                showThemeToggle = true,
                useBlackTheme = useBlackTheme,
                updateCheckState = updateCheckState,
                onToggleBiometric = onToggleBiometric,
                onToggleSystemFont = onToggleSystemFont,
                onToggleTheme = onToggleTheme,
                onCheckForUpdates = onCheckForUpdates,
                onDownloadUpdate = onDownloadUpdate
            )
        }
        // Delivery Personnel Section
        item {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                    Text("Delivery Riders", style = MaterialTheme.typography.headlineMedium)
                    Text("Connected drivers & courier fleet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { showAddRider = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Rider", maxLines = 1, softWrap = false)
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
                    subtitle = "Register a Rider by their Account ID (copied from Customer's Account screen) or tap Make Rider in Customer Directory below."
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

        // Cafe Employees Section (hired & managed by Admin; live roster syncs automatically)
        item {
            Spacer(Modifier.height(6.dp))
            AdminEmployeesSectionHeader(
                activeCount = activeEmployeesCount,
                totalCount = employees.size,
                monthlyPayrollEtb = monthlyPayrollEtb,
                onAddEmployee = {
                    editingEmployee = null
                    showEmployeeDialog = true
                }
            )
        }
        if (employees.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Group,
                    title = "No employees recorded yet",
                    subtitle = "Add baristas, chefs, waiters, cashiers, and cleaners to track headcount and payroll."
                )
            }
        } else {
            items(employees, key = { "emp_${it.id}" }) { emp ->
                AdminEmployeeCard(
                    employee = emp,
                    onToggleActive = { onToggleEmployeeActive(emp) },
                    onEdit = {
                        editingEmployee = emp
                        showEmployeeDialog = true
                    },
                    onDelete = { deleteEmployeeTarget = emp }
                )
            }
        }

        // Promotions & Discount Codes Section
        item {
            Spacer(Modifier.height(6.dp))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                    Text("Promotions & Coupons", style = MaterialTheme.typography.headlineMedium)
                    Text("Marketing offers & discount codes", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { showAddPromo = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White),
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .testTag("admin_add_promo_button")
                ) {
                    Icon(Icons.Rounded.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Promo", maxLines = 1, softWrap = false)
                }
            }
        }

        if (promotions.isEmpty()) {
            item {
                Text(
                    text = "No promo codes yet. Add a coupon like WUDU10 to boost customer orders.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(promotions, key = { "promo_${it.id}" }) { promo ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${promo.code} • ${promo.discountPercent}% OFF", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SaffronGold)
                            Text(promo.title, style = MaterialTheme.typography.bodyMedium)
                            Text("Min order: ${formatEtb(promo.minOrderEtb)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = promo.active, onCheckedChange = { onTogglePromotion(promo) })
                        IconButton(onClick = { onDeletePromotion(promo) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete promo ${promo.code}", tint = CrimsonError)
                        }
                    }
                }
            }
        }

        // Menu Management Section
        item {
            Spacer(Modifier.height(6.dp))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                    Text("Menu Catalog", style = MaterialTheme.typography.headlineMedium)
                    Text("${categories.size} categories • ${products.size} items", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    OutlinedButton(
                        onClick = { showAddCategory = true },
                        modifier = Modifier.testTag("admin_add_category_button")
                    ) {
                        Text("+ Cat", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { showAddProduct = true },
                        enabled = categories.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White),
                        modifier = Modifier.testTag("admin_add_menu_item_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Item", maxLines = 1, softWrap = false)
                    }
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

        // Customers Directory Section
        if (customers.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Group, contentDescription = null, tint = AdminIndigo)
                    Text("Customer Directory (${customers.size})", style = MaterialTheme.typography.headlineMedium)
                }
            }
            items(customers, key = { "cust_${it.userId}" }) { customer ->
                val alreadyRider = riders.any { it.riderId == customer.userId }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(customer.displayName.ifBlank { "Wudu Guest" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = listOf(customer.phone, customer.email).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "ID: ${customer.userId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (alreadyRider) {
                            Surface(
                                color = RiderTeal.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Rider",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RiderTeal,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    prefillRiderCustomer = customer
                                    showAddRider = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("make_rider_btn_${customer.userId}")
                            ) {
                                Text("Add Rider", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEmployeeDialog) {
        AdminEmployeeEditorDialog(
            initial = editingEmployee,
            isSubmitting = isSubmitting,
            onDismiss = { showEmployeeDialog = false },
            onSave = { name, role, phone, salary, active, notes ->
                onSaveEmployee(editingEmployee?.id, name, role, phone, salary, active, notes) {
                    showEmployeeDialog = false
                    editingEmployee = null
                }
            }
        )
    }

    deleteEmployeeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteEmployeeTarget = null },
            title = { Text("Remove Employee?") },
            text = { Text("Remove ${target.name} (${target.parsedRole().label}) from the cafe staff roster?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEmployee(target.id)
                        deleteEmployeeTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { deleteEmployeeTarget = null }) { Text("Cancel") }
            }
        )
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
            },
            onDelete = if (targetProduct != null) {
                {
                    onDeleteProduct(targetProduct) {
                        showAddProduct = false
                        editingProduct = null
                    }
                }
            } else null
        )
    }

    if (showAddRider) {
        AddRiderDialog(
            initialUid = prefillRiderCustomer?.userId ?: "",
            initialName = prefillRiderCustomer?.displayName ?: "",
            initialPhone = prefillRiderCustomer?.phone ?: "",
            isSubmitting = isSubmitting,
            onDismiss = {
                showAddRider = false
                prefillRiderCustomer = null
            },
            onSave = { uid, name, phone, vehicle, plate ->
                onRegisterRider(uid, name, phone, vehicle, plate) {
                    showAddRider = false
                    prefillRiderCustomer = null
                }
            }
        )
    }

    if (showAddCategory) {
        AddCategoryDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showAddCategory = false },
            onSave = { catName, catDesc ->
                onCreateCategory(catName, catDesc) { showAddCategory = false }
            }
        )
    }

    if (showAddPromo) {
        AddPromotionDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showAddPromo = false },
            onSave = { code, title, desc, pct, minOrder ->
                onSavePromotion(code, title, desc, pct, minOrder) { showAddPromo = false }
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
    onSave: (CafeCategory, String, String, Double, Long, String, String, Boolean, Boolean) -> Unit,
    onDelete: (() -> Unit)? = null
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

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        .heightIn(min = 48.dp)
                        .testTag("upload_food_photo_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (imageBase64.isBlank()) "Upload Photo" else "Change Photo", maxLines = 1, softWrap = false)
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
                            .heightIn(min = 48.dp)
                            .testTag("remove_food_photo_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove uploaded photo", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", maxLines = 1, softWrap = false)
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

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.heightIn(min = 50.dp)
                ) {
                    Text("Cancel", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = {
                        onSave(selectedCat, name, desc, price, prep, imageKey, imageBase64, featured, active)
                    },
                    enabled = !isSubmitting && !isEncodingPhoto && name.isNotBlank() && price > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("save_menu_item_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (existingProduct == null) "Publish Item" else "Save Changes", maxLines = 1, softWrap = false)
                }
            }
            if (onDelete != null) {
                var confirmDelete by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("delete_menu_item_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Menu Item")
                }
                if (confirmDelete) {
                    AlertDialog(
                        onDismissRequest = { confirmDelete = false },
                        title = { Text("Delete ${existingProduct?.name ?: "Item"}?") },
                        text = { Text("This item will be permanently removed from the Wudu Cafe menu.") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    confirmDelete = false
                                    onDelete()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                            ) { Text("Delete") }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AddCategoryDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Menu Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name *") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, desc) },
                enabled = !isSubmitting && name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddPromotionDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, Double) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var pctText by remember { mutableStateOf("10") }
    var minText by remember { mutableStateOf("300") }

    val pct = pctText.toLongOrNull() ?: 0L
    val minOrder = minText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Promo Code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Promo Code * (e.g. WUDU15)") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Title *") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Short description") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pctText, onValueChange = { pctText = it }, label = { Text("Discount %") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minText, onValueChange = { minText = it }, label = { Text("Min ETB") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(code, title, desc, pct, minOrder) },
                enabled = !isSubmitting && code.isNotBlank() && title.isNotBlank() && pct in 1..90,
                colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White)
            ) { Text("Publish Promo") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddRiderDialog(
    initialUid: String = "",
    initialName: String = "",
    initialPhone: String = "",
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, VehicleType, String) -> Unit
) {
    var uid by remember(initialUid) { mutableStateOf(initialUid) }
    var name by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var vehicle by remember { mutableStateOf(VehicleType.MOTORCYCLE) }
    var plate by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Customer as Rider") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it },
                    label = { Text("Customer Account ID *") },
                    placeholder = { Text("Paste Account ID from Customer's Account screen") },
                    singleLine = true
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Rider Name *") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, singleLine = true)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VehicleType.entries.forEach { v ->
                        FilterChip(
                            selected = vehicle == v,
                            onClick = { vehicle = v },
                            label = { Text(v.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                OutlinedTextField(value = plate, onValueChange = { plate = it }, label = { Text("Plate / ID") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(uid, name, phone, vehicle, plate) },
                enabled = !isSubmitting && uid.isNotBlank() && name.isNotBlank() && phone.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AdminIndigo, contentColor = Color.White)
            ) {
                Text("Connect Rider")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
