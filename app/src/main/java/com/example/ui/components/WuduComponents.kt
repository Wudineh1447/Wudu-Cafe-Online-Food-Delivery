package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.AppPortal
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.ui.theme.AdminIndigo
import com.example.ui.theme.CbeBirrAmber
import com.example.ui.theme.CbePurple
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SageSuccessContainer
import com.example.ui.theme.TelebirrGreen
import com.example.ui.theme.TerracottaPrimary
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.util.Locale

fun formatEtb(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }
    return "${nf.format(amount)} ETB"
}

@Composable
fun OrderStatusBadge(status: OrderStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING -> SaffronGold.copy(alpha = 0.16f) to Color(0xFF9A4D00)
        OrderStatus.CONFIRMED -> Color(0xFFDBEAFE) to Color(0xFF1E40AF)
        OrderStatus.PREPARING -> Color(0xFFFFE4D6) to Color(0xFF9A3412)
        OrderStatus.READY_FOR_PICKUP -> Color(0xFFEDE9FE) to Color(0xFF5B21B6)
        OrderStatus.OUT_FOR_DELIVERY -> RiderTeal.copy(alpha = 0.16f) to RiderTeal
        OrderStatus.DELIVERED -> SageSuccessContainer to SageSuccess
        OrderStatus.CANCELLED -> CrimsonErrorContainer to CrimsonError
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = status.label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentBadge(
    method: PaymentMethod,
    status: PaymentStatus,
    modifier: Modifier = Modifier
) {
    val methodColor = when (method) {
        PaymentMethod.TELEBIRR -> TelebirrGreen
        PaymentMethod.CBE -> CbePurple
        PaymentMethod.CBE_BIRR -> CbeBirrAmber
    }
    val statusBg = when (status) {
        PaymentStatus.VERIFIED -> SageSuccessContainer
        PaymentStatus.REJECTED -> CrimsonErrorContainer
        PaymentStatus.PENDING_VERIFICATION -> SaffronGold.copy(alpha = 0.15f)
    }
    val statusFg = when (status) {
        PaymentStatus.VERIFIED -> SageSuccess
        PaymentStatus.REJECTED -> CrimsonError
        PaymentStatus.PENDING_VERIFICATION -> Color(0xFF9A4D00)
    }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = methodColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = method.displayName,
                color = methodColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Surface(
            color = statusBg,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = status.label,
                color = statusFg,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun OrderTimelineStepper(status: OrderStatus, modifier: Modifier = Modifier) {
    if (status == OrderStatus.CANCELLED) {
        Surface(
            color = CrimsonErrorContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = "This order was cancelled.",
                color = CrimsonError,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(12.dp)
            )
        }
        return
    }

    val steps = listOf("Pending", "Confirmed", "Preparing", "Ready", "On Way", "Delivered")
    val currentStep = status.stepIndex.coerceIn(0, steps.lastIndex)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { idx, _ ->
                val done = idx <= currentStep
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (done) TerracottaPrimary else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (idx < currentStep || status == OrderStatus.DELIVERED) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (done) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (idx < steps.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (idx < currentStep) TerracottaPrimary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val fontScale = LocalConfiguration.current.fontScale
        if (fontScale >= 1.15f) {
            Text(
                text = "Step ${currentStep + 1} of ${steps.size}: ${steps[currentStep]}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                steps.forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == currentStep) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx <= currentStep) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentMethodIcon(method: PaymentMethod): ImageVector = when (method) {
    PaymentMethod.TELEBIRR -> Icons.Rounded.PhoneAndroid
    PaymentMethod.CBE -> Icons.Rounded.AccountBalance
    PaymentMethod.CBE_BIRR -> Icons.Rounded.QrCode2
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortalSwitcherSheet(
    currentPortal: AppPortal,
    currentUid: String,
    isAdminUnlocked: Boolean,
    isRiderUnlocked: Boolean,
    onSelectPortal: (AppPortal) -> Unit,
    onUnlockSelfAsRider: () -> Unit,
    onSignOut: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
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
                text = "Connected Workspaces",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Customer, Admin, and Rider portals share the same live Firestore database in real time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PortalOptionCard(
                portal = AppPortal.CUSTOMER,
                icon = Icons.Rounded.Coffee,
                accentColor = TerracottaPrimary,
                selected = currentPortal == AppPortal.CUSTOMER,
                unlocked = true,
                onClick = {
                    onSelectPortal(AppPortal.CUSTOMER)
                    onDismiss()
                }
            )

            if (isAdminUnlocked) {
                PortalOptionCard(
                    portal = AppPortal.ADMIN,
                    icon = Icons.Rounded.Storefront,
                    accentColor = AdminIndigo,
                    selected = currentPortal == AppPortal.ADMIN,
                    unlocked = true,
                    onClick = {
                        onSelectPortal(AppPortal.ADMIN)
                        onDismiss()
                    }
                )
            }

            if (isRiderUnlocked) {
                PortalOptionCard(
                    portal = AppPortal.RIDER,
                    icon = Icons.Rounded.DeliveryDining,
                    accentColor = RiderTeal,
                    selected = currentPortal == AppPortal.RIDER,
                    unlocked = true,
                    onClick = {
                        onSelectPortal(AppPortal.RIDER)
                        onDismiss()
                    }
                )
            }

            if (isAdminUnlocked && !isRiderUnlocked) {
                Button(
                    onClick = {
                        onUnlockSelfAsRider()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RiderTeal, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("activate_self_rider_button")
                ) {
                    Text("Activate Rider Mode for My Account")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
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
                            text = "Your Account UID (for connecting devices)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currentUid,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(currentUid)) }) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy account UID"
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("portal_sheet_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sign Out", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PortalOptionCard(
    portal: AppPortal,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    unlocked: Boolean,
    lockedHint: String = "",
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("portal_option_${portal.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = portal.label,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${portal.label} Portal",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (unlocked) portal.subtitle else lockedHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (!unlocked) Icons.Rounded.Lock else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = when {
                    !unlocked -> MaterialTheme.colorScheme.onSurfaceVariant
                    selected -> accentColor
                    else -> MaterialTheme.colorScheme.outline
                }
            )
        }
    }
}

private fun portalAccentColor(portal: AppPortal): Color = when (portal) {
    AppPortal.CUSTOMER -> TerracottaPrimary
    AppPortal.ADMIN -> AdminIndigo
    AppPortal.RIDER -> RiderTeal
}

private fun formatRelativeNotificationTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val diffSeconds = ((System.currentTimeMillis() - timestamp.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSeconds < 60L -> "Just now"
        diffSeconds < 3600L -> "${diffSeconds / 60L}m ago"
        diffSeconds < 86400L -> "${diffSeconds / 3600L}h ago"
        else -> "${diffSeconds / 86400L}d ago"
    }
}

@Composable
fun LiveNotificationBanner(
    notification: AppNotification?,
    onOpen: (AppNotification) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = notification != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        notification?.let { notif ->
            val portal = notif.parsedPortal()
            val accent = portalAccentColor(portal)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 10.dp,
                border = BorderStroke(1.5.dp, accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .clickable { onOpen(notif) }
                    .testTag("live_notification_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "New notification",
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${portal.label} Alert",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = notif.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = notif.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification banner",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotificationsBottomSheet(
    activePortal: AppPortal,
    isAdminUnlocked: Boolean,
    isRiderUnlocked: Boolean,
    customerNotifications: List<AppNotification>,
    adminNotifications: List<AppNotification>,
    riderNotifications: List<AppNotification>,
    onNotificationClick: (AppNotification) -> Unit,
    onMarkAllRead: (List<AppNotification>) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFilter by remember(activePortal) { mutableStateOf<AppPortal?>(activePortal) }

    val availablePortals = buildList {
        add(AppPortal.CUSTOMER)
        if (isAdminUnlocked) add(AppPortal.ADMIN)
        if (isRiderUnlocked) add(AppPortal.RIDER)
    }

    val allCombined = remember(
        customerNotifications,
        adminNotifications,
        riderNotifications,
        isAdminUnlocked,
        isRiderUnlocked
    ) {
        buildList {
            addAll(customerNotifications)
            if (isAdminUnlocked) addAll(adminNotifications)
            if (isRiderUnlocked) addAll(riderNotifications)
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
    }

    val displayed = remember(selectedFilter, allCombined, customerNotifications, adminNotifications, riderNotifications) {
        when (selectedFilter) {
            null -> allCombined
            AppPortal.CUSTOMER -> customerNotifications
            AppPortal.ADMIN -> adminNotifications
            AppPortal.RIDER -> riderNotifications
        }
    }

    val unreadDisplayed = displayed.filter { !it.read }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                    Text(
                        text = "Live Notifications",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${unreadDisplayed.size} unread in ${selectedFilter?.label ?: "All Portals"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (unreadDisplayed.isNotEmpty()) {
                    TextButton(
                        onClick = { onMarkAllRead(unreadDisplayed) },
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .testTag("mark_all_notifications_read_button")
                    ) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mark All Read", maxLines = 1, softWrap = false)
                    }
                }
            }

            if (availablePortals.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        val allUnread = allCombined.count { !it.read }
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = { selectedFilter = null },
                            label = { Text(if (allUnread > 0) "All ($allUnread)" else "All") }
                        )
                    }
                    items(availablePortals) { portal ->
                        val count = when (portal) {
                            AppPortal.CUSTOMER -> customerNotifications.count { !it.read }
                            AppPortal.ADMIN -> adminNotifications.count { !it.read }
                            AppPortal.RIDER -> riderNotifications.count { !it.read }
                        }
                        val accent = portalAccentColor(portal)
                        FilterChip(
                            selected = selectedFilter == portal,
                            onClick = { selectedFilter = portal },
                            label = { Text(if (count > 0) "${portal.label} ($count)" else portal.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            if (displayed.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Notifications,
                    title = "No notifications yet",
                    subtitle = "Real-time alerts from Customer, Admin, and Rider actions appear here."
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(displayed, key = { "${it.targetPortal}_${it.id}" }) { notif ->
                        val portal = notif.parsedPortal()
                        val accent = portalAccentColor(portal)
                        Surface(
                            color = if (notif.read) MaterialTheme.colorScheme.surface else accent.copy(alpha = 0.09f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (notif.read) 1.dp else 1.5.dp,
                                color = if (notif.read) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f) else accent.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNotificationClick(notif) }
                                .testTag("notification_item_${notif.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (portal) {
                                            AppPortal.CUSTOMER -> Icons.Rounded.Coffee
                                            AppPortal.ADMIN -> Icons.Rounded.Storefront
                                            AppPortal.RIDER -> Icons.Rounded.DeliveryDining
                                        },
                                        contentDescription = portal.label,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = accent.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = portal.label,
                                                color = accent,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = formatRelativeNotificationTime(notif.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!notif.read) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(accent)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (notif.read) FontWeight.SemiBold else FontWeight.Bold
                                    )
                                    Text(
                                        text = notif.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

