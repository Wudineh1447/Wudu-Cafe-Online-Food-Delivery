package com.example.ui.rider

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DeliveryPersonnel
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.RiderDutyStatus
import com.example.ui.auth.BiometricAvailability
import com.example.ui.components.AppUpdateBannerCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InteractiveDeliveryMapCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.PaymentBadge
import com.example.ui.components.SecurityDisplayAndUpdateSettingsCard
import com.example.ui.components.fetchCurrentDeviceLocation
import com.example.ui.components.formatEtb
import com.example.ui.components.guessSubCityCoords
import com.example.ui.components.hasLocationPermission
import com.example.ui.components.openGoogleMapsDirections
import com.example.ui.state.UiState
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SageSuccess
import com.example.update.AppUpdateCheckState
import com.example.update.AppUpdateInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiderDashboardScreen(
    riderProfile: DeliveryPersonnel?,
    availablePickupsState: UiState<List<Order>>,
    assignedOrdersState: UiState<List<Order>>,
    biometricEnabled: Boolean = false,
    biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    useSystemFont: Boolean = true,
    updateCheckState: AppUpdateCheckState = AppUpdateCheckState.Idle,
    onToggleBiometric: (Boolean) -> Unit = {},
    onToggleSystemFont: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: (AppUpdateInfo, Boolean) -> Unit = { _, _ -> },
    onToggleDuty: (RiderDutyStatus) -> Unit,
    onPickUpOrder: (Order, Double, Double) -> Unit,
    onUpdateLiveLocation: (Order, Double, Double) -> Unit,
    onMarkDelivered: (Order) -> Unit,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    var showRiderSettingsSheet by remember { mutableStateOf(false) }

    if (riderProfile == null) {
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Rounded.DeliveryDining,
                title = "Rider profile not active",
                subtitle = "Ask the Wudu Cafe Admin to approve your account UID as a connected Rider."
            )
        }
        return
    }

    var pendingGpsAction by remember { mutableStateOf<((Double, Double) -> Unit)?>(null) }
    var gpsFeedback by remember { mutableStateOf<String?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val callback = pendingGpsAction
        pendingGpsAction = null
        if (granted && callback != null) {
            fetchCurrentDeviceLocation(
                context = context,
                onSuccess = { lat, lng ->
                    gpsFeedback = null
                    callback(lat, lng)
                },
                onError = { err ->
                    gpsFeedback = err
                    callback(0.0, 0.0)
                }
            )
        } else {
            gpsFeedback = "Enable location permission to share live delivery coordinates."
            callback?.invoke(0.0, 0.0)
        }
    }

    val runWithGps: ((Double, Double) -> Unit) -> Unit = { callback ->
        if (hasLocationPermission(context)) {
            fetchCurrentDeviceLocation(
                context = context,
                onSuccess = { lat, lng ->
                    gpsFeedback = null
                    callback(lat, lng)
                },
                onError = { err ->
                    gpsFeedback = err
                    callback(0.0, 0.0)
                }
            )
        } else {
            pendingGpsAction = callback
            locationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val pickups = (availablePickupsState as? UiState.Success)?.data.orEmpty()
    val assigned = (assignedOrdersState as? UiState.Success)?.data.orEmpty()
    val activeDeliveries = assigned.filter {
        it.parsedStatus() in listOf(OrderStatus.READY_FOR_PICKUP, OrderStatus.OUT_FOR_DELIVERY)
    }
    val completedDeliveries = assigned.filter { it.parsedStatus() == OrderStatus.DELIVERED }

    // Deduplicate Ready for Pickup orders that are already directly assigned to this rider
    val openBroadcastPickups = pickups.filter { p -> activeDeliveries.none { it.id == p.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                color = RiderTeal,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = riderProfile.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${riderProfile.parsedVehicle().label} • ${riderProfile.plateNumber}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${riderProfile.totalCompletedDeliveries}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Delivered",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showRiderSettingsSheet = true },
                                modifier = Modifier.testTag("rider_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Rider Settings",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("rider_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign Out",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RiderDutyStatus.entries.forEach { duty ->
                            val selected = riderProfile.parsedDuty() == duty
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleDuty(duty) },
                                label = { Text(duty.label, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color.White,
                                    selectedLabelColor = RiderTeal,
                                    containerColor = Color.White.copy(alpha = 0.15f),
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                    gpsFeedback?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }

        if (updateCheckState is AppUpdateCheckState.UpdateAvailable) {
            item {
                AppUpdateBannerCard(
                    updateInfo = updateCheckState.info,
                    portalName = "Rider",
                    onUpdateClick = { onDownloadUpdate(updateCheckState.info, false) }
                )
            }
        }

        // My Active Deliveries
        item {
            Text("My Active Deliveries (${activeDeliveries.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (assignedOrdersState is UiState.Loading) {
            item { CircularProgressIndicator() }
        } else if (activeDeliveries.isEmpty()) {
            item {
                Text(
                    text = "No active deliveries assigned right now. Claim a ready order below!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(activeDeliveries, key = { "active_${it.id}" }) { order ->
                RiderOrderCard(
                    order = order,
                    isClaimedByMe = true,
                    onPickUp = { runWithGps { lat, lng -> onPickUpOrder(order, lat, lng) } },
                    onShareLiveGps = { runWithGps { lat, lng -> if (lat != 0.0 || lng != 0.0) onUpdateLiveLocation(order, lat, lng) } },
                    onMarkDelivered = { onMarkDelivered(order) }
                )
            }
        }

        // Available Pickups from Kitchen
        item {
            Text("Ready for Pickup (${openBroadcastPickups.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (availablePickupsState is UiState.Loading) {
            item { CircularProgressIndicator() }
        } else if (openBroadcastPickups.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.LocalShipping,
                    title = "No kitchen orders waiting",
                    subtitle = "When Wudu Cafe marks an order Ready for Pickup, it appears here immediately."
                )
            }
        } else {
            items(openBroadcastPickups, key = { "pickup_${it.id}" }) { order ->
                RiderOrderCard(
                    order = order,
                    isClaimedByMe = false,
                    onPickUp = { runWithGps { lat, lng -> onPickUpOrder(order, lat, lng) } },
                    onShareLiveGps = {},
                    onMarkDelivered = {}
                )
            }
        }

        // Completed History
        if (completedDeliveries.isNotEmpty()) {
            item {
                Text("Completed Trips (${completedDeliveries.size})", style = MaterialTheme.typography.titleLarge)
            }
            items(completedDeliveries.take(8), key = { "done_${it.id}" }) { order ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(order.orderNumber, style = MaterialTheme.typography.titleMedium)
                            Text("${order.customerName} • ${order.deliverySubCity}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (order.customerConfirmedDelivery) {
                                Text("Customer confirmed receipt ✓", style = MaterialTheme.typography.labelSmall, color = SageSuccess)
                            }
                        }
                        OrderStatusBadge(OrderStatus.DELIVERED)
                    }
                }
            }
        }
        // Rider Settings (Fingerprint, Font Size & App Updates)
        item {
            SecurityDisplayAndUpdateSettingsCard(
                title = "Rider Settings • Security, Font & Updates",
                portalLabel = "Rider Portal",
                biometricEnabled = biometricEnabled,
                biometricAvailability = biometricAvailability,
                useSystemFont = useSystemFont,
                updateCheckState = updateCheckState,
                onToggleBiometric = onToggleBiometric,
                onToggleSystemFont = onToggleSystemFont,
                onCheckForUpdates = onCheckForUpdates,
                onDownloadUpdate = onDownloadUpdate
            )
        }
    }

    if (showRiderSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { showRiderSettingsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 16.dp)
            ) {
                SecurityDisplayAndUpdateSettingsCard(
                    title = "Rider Settings • Security, Font & Updates",
                    portalLabel = "Rider Portal",
                    biometricEnabled = biometricEnabled,
                    biometricAvailability = biometricAvailability,
                    useSystemFont = useSystemFont,
                    updateCheckState = updateCheckState,
                    onToggleBiometric = onToggleBiometric,
                    onToggleSystemFont = onToggleSystemFont,
                    onCheckForUpdates = onCheckForUpdates,
                    onDownloadUpdate = onDownloadUpdate
                )
            }
        }
    }
}

@Composable
private fun RiderOrderCard(
    order: Order,
    isClaimedByMe: Boolean,
    onPickUp: () -> Unit,
    onShareLiveGps: () -> Unit,
    onMarkDelivered: () -> Unit
) {
    val context = LocalContext.current
    val status = order.parsedStatus()
    val effectiveCoords = remember(order) {
        if (order.deliveryLat != 0.0 && order.deliveryLng != 0.0) {
            order.deliveryLat to order.deliveryLng
        } else {
            guessSubCityCoords(order.deliverySubCity)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, RiderTeal.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.padding(end = 8.dp).align(Alignment.CenterVertically)) {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(order.estimatedDeliveryLabel(), style = MaterialTheme.typography.labelSmall, color = RiderTeal, fontWeight = FontWeight.SemiBold)
                }
                OrderStatusBadge(status, modifier = Modifier.align(Alignment.CenterVertically))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = RiderTeal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${order.deliverySubCity}, ${order.deliveryStreetDetails}" +
                        if (order.deliveryLandmark.isNotBlank()) " (${order.deliveryLandmark})" else "",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }

            InteractiveDeliveryMapCard(
                deliveryLat = effectiveCoords.first,
                deliveryLng = effectiveCoords.second,
                riderLat = order.riderLat,
                riderLng = order.riderLng,
                cafeLat = order.cafeLat,
                cafeLng = order.cafeLng,
                destinationLabel = "${order.deliveryStreetDetails}, ${order.deliverySubCity}",
                locationVerifiedForRider = order.locationSharedToRider
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("${order.customerName} • ${order.customerPhone}", style = MaterialTheme.typography.bodyMedium)
            }

            if (order.notes.isNotBlank()) {
                Text("Note: ${order.notes}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            PaymentBadge(order.parsedPaymentMethod(), order.parsedPaymentStatus())
            Text(
                text = "${order.items.sumOf { it.quantity }} items • Order Value: ${formatEtb(order.totalEtb)}",
                style = MaterialTheme.typography.labelLarge
            )

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.customerPhone.trim()}"))
                        runCatching { context.startActivity(dialIntent) }
                    },
                    enabled = order.customerPhone.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rider_call_${order.id}")
                ) {
                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = {
                        openGoogleMapsDirections(
                            context = context,
                            destLat = effectiveCoords.first,
                            destLng = effectiveCoords.second,
                            fallbackAddress = "${order.deliveryStreetDetails}, ${order.deliverySubCity}"
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rider_nav_${order.id}")
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Google Maps", maxLines = 1, softWrap = false)
                }
            }

            if (status == OrderStatus.READY_FOR_PICKUP) {
                Button(
                    onClick = onPickUp,
                    colors = ButtonDefaults.buttonColors(containerColor = RiderTeal, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("rider_pickup_${order.id}")
                ) {
                    Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isClaimedByMe) "Confirm Pick Up & Start Delivery" else "Accept & Pick Up Order")
                }
            } else if (status == OrderStatus.OUT_FOR_DELIVERY) {
                OutlinedButton(
                    onClick = onShareLiveGps,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("rider_share_gps_${order.id}")
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Update My Live GPS Location")
                }
                Button(
                    onClick = onMarkDelivered,
                    colors = ButtonDefaults.buttonColors(containerColor = SageSuccess, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("rider_deliver_${order.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Mark Order Delivered")
                }
            }
        }
    }
}
