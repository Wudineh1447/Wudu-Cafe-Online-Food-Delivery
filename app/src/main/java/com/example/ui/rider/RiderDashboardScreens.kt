package com.example.ui.rider

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DeliveryPersonnel
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.RiderDutyStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.PaymentBadge
import com.example.ui.components.formatEtb
import com.example.ui.state.UiState
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SageSuccess

@Composable
fun RiderDashboardScreen(
    riderProfile: DeliveryPersonnel?,
    availablePickupsState: UiState<List<Order>>,
    assignedOrdersState: UiState<List<Order>>,
    onToggleDuty: (RiderDutyStatus) -> Unit,
    onPickUpOrder: (Order) -> Unit,
    onMarkDelivered: (Order) -> Unit
) {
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
                        Column {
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
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RiderDutyStatus.entries.forEach { duty ->
                            val selected = riderProfile.parsedDuty() == duty
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleDuty(duty) },
                                label = { Text(duty.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color.White,
                                    selectedLabelColor = RiderTeal,
                                    containerColor = Color.White.copy(alpha = 0.15f),
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                }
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
                    onPickUp = { onPickUpOrder(order) },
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
                    onPickUp = { onPickUpOrder(order) },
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
                        Column {
                            Text(order.orderNumber, style = MaterialTheme.typography.titleMedium)
                            Text("${order.customerName} • ${order.deliverySubCity}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OrderStatusBadge(OrderStatus.DELIVERED)
                    }
                }
            }
        }
    }
}

@Composable
private fun RiderOrderCard(
    order: Order,
    isClaimedByMe: Boolean,
    onPickUp: () -> Unit,
    onMarkDelivered: () -> Unit
) {
    val status = order.parsedStatus()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, RiderTeal.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(order.orderNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OrderStatusBadge(status)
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

            Spacer(Modifier.height(2.dp))

            if (status == OrderStatus.READY_FOR_PICKUP) {
                Button(
                    onClick = onPickUp,
                    colors = ButtonDefaults.buttonColors(containerColor = RiderTeal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("rider_pickup_${order.id}")
                ) {
                    Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isClaimedByMe) "Confirm Pick Up & Start Delivery" else "Accept & Pick Up Order")
                }
            } else if (status == OrderStatus.OUT_FOR_DELIVERY) {
                Button(
                    onClick = onMarkDelivered,
                    colors = ButtonDefaults.buttonColors(containerColor = SageSuccess),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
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
