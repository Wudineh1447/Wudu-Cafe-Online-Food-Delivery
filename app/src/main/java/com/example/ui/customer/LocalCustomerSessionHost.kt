package com.example.ui.customer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.WuduAiViewModel
import com.example.data.model.AppNotification
import com.example.data.model.AppPortal
import com.example.data.model.CafeCategory
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.MenuProduct
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.Promotion
import com.example.data.model.Review
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WishlistItem
import com.example.ui.auth.AppPreferences
import com.example.ui.auth.PhoneAccountRecord
import com.example.ui.auth.checkBiometricAvailability
import com.example.ui.auth.findActivity
import com.example.ui.auth.launchBiometricPrompt
import com.example.ui.components.LiveNotificationBanner
import com.example.ui.components.NotificationsBottomSheet
import com.example.ui.components.ThemeToggleCircleButton
import com.example.ui.components.WuduAiBaristaSheet
import com.example.ui.state.UiState
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.TerracottaPrimary
import com.example.update.AppUpdateCheckState
import com.example.update.AppUpdateInfo
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class LocalNavTab(val label: String, val icon: ImageVector, val badgeCount: Int = 0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalCustomerSessionHost(
    localAccount: PhoneAccountRecord?,
    isGuestMode: Boolean,
    appPrefs: AppPreferences,
    biometricEnabled: Boolean,
    onBiometricEnabledChanged: (Boolean) -> Unit,
    useSystemFont: Boolean,
    onUseSystemFontChanged: (Boolean) -> Unit,
    useBlackTheme: Boolean = false,
    onToggleTheme: (Boolean) -> Unit = {},
    updateCheckState: AppUpdateCheckState = AppUpdateCheckState.Idle,
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: (AppUpdateInfo, Boolean) -> Unit = { _, _ -> },
    onUpdateLocalProfile: (PhoneAccountRecord) -> Unit,
    onConnectGoogleAccount: (((String) -> Unit) -> Unit)? = null,
    onRequestLogin: () -> Unit,
    onRequestCreateAccount: () -> Unit = onRequestLogin,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val biometricAvailability = remember(context) { checkBiometricAvailability(context) }

    val aiViewModel: WuduAiViewModel = viewModel(
        key = "local_ai_${localAccount?.nineDigits ?: "guest"}",
        factory = viewModelFactory { initializer { WuduAiViewModel() } }
    )
    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiChatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val aiComboState by aiViewModel.comboState.collectAsStateWithLifecycle()

    val categories = remember { defaultLocalCategories() }
    val products = remember { defaultLocalProducts() }
    val promotions = remember { defaultLocalPromotions() }

    var userProfile by remember(localAccount, isGuestMode) {
        mutableStateOf(
            if (localAccount != null) {
                UserProfile(
                    id = "local_${localAccount.nineDigits}",
                    userId = "local_${localAccount.nineDigits}",
                    displayName = localAccount.fullName,
                    email = "",
                    phone = localAccount.phoneE164,
                    role = UserRole.CUSTOMER.name
                )
            } else {
                UserProfile(
                    id = "guest",
                    userId = "guest",
                    displayName = "Wudu Guest",
                    email = "",
                    phone = "",
                    role = UserRole.CUSTOMER.name
                )
            }
        )
    }

    var cartItems by remember { mutableStateOf<List<CartItem>>(emptyList()) }
    var appliedPromo by remember { mutableStateOf<Promotion?>(null) }
    var wishlistItems by remember { mutableStateOf<List<WishlistItem>>(emptyList()) }
    var addresses by remember(localAccount) {
        mutableStateOf(
            listOf(
                DeliveryAddress(
                    id = "addr_default",
                    label = "Home",
                    subCity = "Bole",
                    streetDetails = "Near Bole Medhanialem",
                    landmark = "Main Road",
                    phone = localAccount?.phoneE164 ?: "+251911223344",
                    defaultAddress = true,
                    latitude = 8.9978,
                    longitude = 38.7867
                )
            )
        )
    }
    var orders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var notifications by remember { mutableStateOf<List<AppNotification>>(emptyList()) }

    var customerTab by remember { mutableIntStateOf(0) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showCreateAccountOrderDialog by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var activeBannerNotification by remember { mutableStateOf<AppNotification?>(null) }

    BackHandler(enabled = customerTab != 0) {
        customerTab = 0
    }

    val notifySnack: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val pushLocalNotification: (String, String, String, OrderStatus) -> Unit = { title, message, orderId, status ->
        val notif = AppNotification(
            id = "notif_${System.currentTimeMillis()}",
            title = title,
            message = message,
            orderId = orderId,
            orderStatus = status.name,
            targetPortal = AppPortal.CUSTOMER.name,
            read = false,
            createdAt = Timestamp.now()
        )
        notifications = listOf(notif) + notifications
        activeBannerNotification = notif
    }

    val addToCart: (MenuProduct, String, Int) -> Unit = { product, notes, qty ->
        val cleanNotes = notes.trim()
        val idx = cartItems.indexOfFirst { it.product.id == product.id && it.notes == cleanNotes }
        cartItems = if (idx >= 0) {
            cartItems.toMutableList().apply {
                this[idx] = this[idx].copy(quantity = (this[idx].quantity + qty).coerceAtMost(25))
            }
        } else {
            cartItems + CartItem(product = product, quantity = qty.coerceIn(1, 25), notes = cleanNotes)
        }
        notifySnack("Added ${product.name} to cart")
    }

    val updateCartQty: (String, String, Int) -> Unit = { productId, notes, delta ->
        cartItems = cartItems.mapNotNull { item ->
            if (item.product.id == productId && item.notes == notes) {
                val nextQty = item.quantity + delta
                if (nextQty <= 0) null else item.copy(quantity = nextQty.coerceAtMost(25))
            } else {
                item
            }
        }
    }

    val wishlistIds = remember(wishlistItems) { wishlistItems.map { it.productId }.toSet() }
    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    val tabs = listOf(
        LocalNavTab("Menu", Icons.Rounded.Coffee, cartItems.sumOf { it.quantity }),
        LocalNavTab("Orders", Icons.Rounded.ReceiptLong, orders.count {
            it.parsedStatus() != OrderStatus.DELIVERED && it.parsedStatus() != OrderStatus.CANCELLED
        }),
        LocalNavTab("Account", Icons.Rounded.Person)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Wudu Cafe",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGuestMode) "Menu Preview" else "${userProfile.displayName} • ${userProfile.phone}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        ThemeToggleCircleButton(
                            isBlackTheme = useBlackTheme,
                            onToggle = { onToggleTheme(!useBlackTheme) }
                        )
                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier.testTag("top_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text("$unreadCount") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications"
                                )
                            }
                        }

                        if (isGuestMode) {
                            TextButton(
                                onClick = onRequestLogin,
                                modifier = Modifier.testTag("guest_login_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Log In", maxLines = 1, softWrap = false)
                            }
                        } else {
                            IconButton(
                                onClick = { showSignOutConfirm = true },
                                modifier = Modifier.testTag("top_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign out",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = customerTab == idx,
                                onClick = { customerTab = idx },
                                icon = {
                                    if (tab.badgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${tab.badgeCount}") } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = customerTab == idx,
                                onClick = { customerTab = idx },
                                icon = {
                                    if (tab.badgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${tab.badgeCount}") } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (customerTab) {
                        0 -> CustomerMenuScreen(
                            categoriesState = UiState.Success(categories),
                            productsState = UiState.Success(products),
                            promotionsState = UiState.Success(promotions),
                            cartItems = cartItems,
                            wishlistIds = wishlistIds,
                            isAdmin = false,
                            onSeedMenu = {},
                            onAddToCart = addToCart,
                            onBuyNow = { product, qty, notes ->
                                addToCart(product, notes, qty)
                                if (isGuestMode) {
                                    showCreateAccountOrderDialog = true
                                } else {
                                    showCheckoutSheet = true
                                }
                            },
                            onToggleWishlist = { product, currentlySaved ->
                                wishlistItems = if (currentlySaved) {
                                    wishlistItems.filterNot { it.productId == product.id }
                                } else {
                                    wishlistItems + WishlistItem(
                                        id = "wish_${product.id}",
                                        productId = product.id,
                                        productName = product.name,
                                        categoryName = product.categoryName,
                                        priceEtb = product.priceEtb,
                                        imageKey = product.imageKey
                                    )
                                }
                            },
                            onUpdateQty = updateCartQty,
                            onOpenCart = {
                                if (isGuestMode) {
                                    showCreateAccountOrderDialog = true
                                } else {
                                    showCheckoutSheet = true
                                }
                            },
                            onOpenAiAssistant = { showAiSheet = true }
                        )

                        1 -> CustomerOrdersScreen(
                            ordersState = UiState.Success(orders),
                            isSubmitting = false,
                            onCancelOrder = { target ->
                                orders = orders.map {
                                    if (it.id == target.id) it.copy(status = OrderStatus.CANCELLED.name) else it
                                }
                                notifySnack("Order ${target.orderNumber} cancelled")
                            },
                            onConfirmDelivery = { target ->
                                orders = orders.map {
                                    if (it.id == target.id) {
                                        it.copy(
                                            status = OrderStatus.DELIVERED.name,
                                            customerConfirmedDelivery = true
                                        )
                                    } else {
                                        it
                                    }
                                }
                                pushLocalNotification(
                                    "Delivery Confirmed",
                                    "Thank you! You confirmed receiving order ${target.orderNumber}.",
                                    target.id,
                                    OrderStatus.DELIVERED
                                )
                            },
                            onReorder = { order ->
                                order.items.forEach { oi ->
                                    products.firstOrNull { it.id == oi.productId }?.let { prod ->
                                        addToCart(prod, oi.notes, oi.quantity.toInt().coerceAtLeast(1))
                                    }
                                }
                                if (isGuestMode) {
                                    showCreateAccountOrderDialog = true
                                } else if (cartItems.isNotEmpty()) {
                                    showCheckoutSheet = true
                                }
                            },
                            onSubmitReview = { order, rating, comment, done ->
                                reviews = listOf(
                                    Review(
                                        id = "rev_${System.currentTimeMillis()}",
                                        orderId = order.id,
                                        customerId = userProfile.userId,
                                        customerName = userProfile.displayName,
                                        rating = rating.toLong(),
                                        comment = comment,
                                        createdAt = Timestamp.now()
                                    )
                                ) + reviews
                                orders = orders.map {
                                    if (it.id == order.id) it.copy(reviewed = true) else it
                                }
                                done()
                                notifySnack("Review submitted! Thank you.")
                            }
                        )

                        else -> CustomerAccountScreen(
                            userProfile = userProfile,
                            addressesState = UiState.Success(addresses),
                            wishlistItems = wishlistItems,
                            products = products,
                            notificationsState = UiState.Success(notifications),
                            reviewsState = UiState.Success(reviews),
                            isSubmitting = false,
                            isPortalSwitcherVisible = false,
                            isAdmin = false,
                            isRiderUnlocked = false,
                            biometricEnabled = biometricEnabled,
                            biometricAvailability = biometricAvailability,
                            useSystemFont = useSystemFont,
                            updateCheckState = updateCheckState,
                            onConnectGoogleAccount = if (isGuestMode || onConnectGoogleAccount == null) {
                                null
                            } else {
                                { onConnectGoogleAccount { msg -> notifySnack(msg) } }
                            },
                            onToggleBiometric = { wantEnabled ->
                                if (isGuestMode) {
                                    onRequestLogin()
                                } else if (!wantEnabled) {
                                    onBiometricEnabledChanged(false)
                                } else {
                                    val activity = context.findActivity() as? FragmentActivity
                                    if (activity != null) {
                                        launchBiometricPrompt(
                                            activity = activity,
                                            title = "Enable Fingerprint / Face Sign-In",
                                            subtitle = "Verify your biometric to enable lock & quick sign-in",
                                            onSuccess = { onBiometricEnabledChanged(true) },
                                            onError = { msg -> notifySnack(msg) }
                                        )
                                    }
                                }
                            },
                            onToggleSystemFont = onUseSystemFontChanged,
                            onCheckForUpdates = onCheckForUpdates,
                            onDownloadUpdate = onDownloadUpdate,
                            onSaveAddress = { label, sub, street, land, phone, def, lat, lng, done ->
                                val clean = DeliveryAddress(
                                    id = "addr_${System.currentTimeMillis()}",
                                    label = label.ifBlank { "Home" },
                                    subCity = sub,
                                    streetDetails = street,
                                    landmark = land,
                                    phone = phone,
                                    defaultAddress = def,
                                    latitude = lat,
                                    longitude = lng
                                )
                                addresses = (if (def) addresses.map { it.copy(defaultAddress = false) } else addresses) + clean
                                done()
                                notifySnack("Address saved")
                            },
                            onDeleteAddress = { addrId ->
                                addresses = addresses.filterNot { it.id == addrId }
                            },
                            onAddToCart = { product -> addToCart(product, "", 1) },
                            onRemoveFromWishlist = { product ->
                                wishlistItems = wishlistItems.filterNot { it.productId == product.id }
                            },
                            onUpdateProfile = { name, phone ->
                                if (localAccount != null) {
                                    val updated = appPrefs.updateActiveLocalProfile(name, phone) ?: localAccount
                                    onUpdateLocalProfile(updated)
                                    userProfile = userProfile.copy(
                                        displayName = updated.fullName,
                                        phone = updated.phoneE164
                                    )
                                } else {
                                    userProfile = userProfile.copy(
                                        displayName = name.ifBlank { userProfile.displayName },
                                        phone = phone
                                    )
                                }
                                notifySnack("Profile updated")
                            },
                            onMarkNotificationRead = { notif ->
                                notifications = notifications.map {
                                    if (it.id == notif.id) it.copy(read = true) else it
                                }
                            },
                            onOpenPortalSwitcher = {},
                            onSignOut = {
                                if (isGuestMode) onRequestLogin() else showSignOutConfirm = true
                            }
                        )
                    }

                    LiveNotificationBanner(
                        notification = activeBannerNotification,
                        onOpen = {
                            activeBannerNotification = null
                            customerTab = 1
                        },
                        onDismiss = { activeBannerNotification = null },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out?") },
            text = { Text("Sign out of Wudu Cafe on this device?") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showCreateAccountOrderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateAccountOrderDialog = false },
            title = { Text("Create Account to Order") },
            text = {
                Text(
                    "You can browse and pick items on Home, but you need to create an account before placing an order."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateAccountOrderDialog = false
                        onRequestCreateAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TerracottaPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("guest_prompt_create_account_button")
                ) {
                    Text("Create Account")
                }
            },
            dismissButton = {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            showCreateAccountOrderDialog = false
                            onRequestLogin()
                        },
                        modifier = Modifier.testTag("guest_prompt_login_button")
                    ) {
                        Text("Log In", maxLines = 1, softWrap = false)
                    }
                    TextButton(
                        onClick = { showCreateAccountOrderDialog = false },
                        modifier = Modifier.testTag("guest_prompt_cancel_button")
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                }
            }
        )
    }

    if (showCheckoutSheet && !isGuestMode && cartItems.isNotEmpty()) {
        CheckoutBottomSheet(
            cartItems = cartItems,
            promotions = promotions,
            appliedPromo = appliedPromo,
            addresses = addresses,
            userProfile = userProfile,
            isSubmitting = false,
            onUpdateQty = updateCartQty,
            onApplyPromo = { code ->
                val match = promotions.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) && it.active }
                if (match != null) {
                    appliedPromo = match
                    notifySnack("Promo ${match.code} (${match.discountPercent}% off) applied!")
                } else {
                    notifySnack("Promo code not found. Try WUDU10.")
                }
            },
            onRemovePromo = { appliedPromo = null },
            onPlaceOrder = { name, phone, label, sub, street, land, lat, lng, payMethod, payRef, payerAcc, notes ->
                if (isGuestMode) {
                    showCheckoutSheet = false
                    showCreateAccountOrderDialog = true
                    return@CheckoutBottomSheet
                }
                val subtotal = cartItems.sumOf { it.lineTotalEtb }
                val deliveryFee = 55.0
                val discount = appliedPromo?.let {
                    if (subtotal >= it.minOrderEtb) (subtotal * it.discountPercent / 100.0).roundToInt().toDouble() else 0.0
                } ?: 0.0
                val total = (subtotal + deliveryFee - discount).coerceAtLeast(deliveryFee)
                val orderNum = "WC-${(1000..9999).random()}"
                val newOrder = Order(
                    id = "ord_${System.currentTimeMillis()}",
                    orderNumber = orderNum,
                    customerId = userProfile.userId,
                    customerName = name.ifBlank { userProfile.displayName },
                    customerPhone = phone.ifBlank { userProfile.phone },
                    deliveryAddressLabel = label,
                    deliverySubCity = sub,
                    deliveryStreetDetails = street,
                    deliveryLandmark = land,
                    items = cartItems.map { ci ->
                        OrderItem(
                            productId = ci.product.id,
                            productName = ci.product.name,
                            unitPriceEtb = ci.product.priceEtb,
                            quantity = ci.quantity.toLong(),
                            lineTotalEtb = ci.lineTotalEtb,
                            notes = ci.notes
                        )
                    },
                    subtotalEtb = subtotal,
                    deliveryFeeEtb = deliveryFee,
                    discountEtb = discount,
                    promoCode = appliedPromo?.code.orEmpty(),
                    totalEtb = total,
                    paymentMethod = payMethod.name,
                    paymentReference = payRef,
                    paymentStatus = PaymentStatus.PENDING_VERIFICATION.name,
                    status = OrderStatus.CONFIRMED.name,
                    notes = notes,
                    deliveryLat = lat,
                    deliveryLng = lng,
                    createdAt = Timestamp.now()
                )
                orders = listOf(newOrder) + orders
                cartItems = emptyList()
                appliedPromo = null
                showCheckoutSheet = false
                customerTab = 1
                pushLocalNotification(
                    "Order $orderNum Confirmed",
                    "Your ${payMethod.displayName} order ($orderNum) is being prepared.",
                    newOrder.id,
                    OrderStatus.CONFIRMED
                )
            },
            onDismiss = { showCheckoutSheet = false }
        )
    }

    if (showAiSheet) {
        WuduAiBaristaSheet(
            messages = aiMessages,
            chatState = aiChatState,
            comboState = aiComboState,
            products = products,
            onSendMessage = { msg -> aiViewModel.sendBaristaMessage(msg, products) },
            onGenerateCombo = { mood -> aiViewModel.generateSmartCombo(mood, products) },
            onAddComboToBag = { comboProducts ->
                comboProducts.forEach { prod -> addToCart(prod, "AI Combo", 1) }
            },
            onClearChat = { aiViewModel.clearChat() },
            onDismiss = { showAiSheet = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            activePortal = AppPortal.CUSTOMER,
            isAdminUnlocked = false,
            isRiderUnlocked = false,
            customerNotifications = notifications,
            adminNotifications = emptyList(),
            riderNotifications = emptyList(),
            onNotificationClick = { notif ->
                notifications = notifications.map { if (it.id == notif.id) it.copy(read = true) else it }
                customerTab = 1
                showNotificationsSheet = false
            },
            onMarkAllRead = {
                notifications = notifications.map { it.copy(read = true) }
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }
}

private fun defaultLocalCategories(): List<CafeCategory> = listOf(
    CafeCategory(id = "cat_coffee", name = "Jebena & Coffee", description = "Single-origin Ethiopian Arabica brewed fresh", displayOrder = 1),
    CafeCategory(id = "cat_breakfast", name = "Breakfast", description = "Warm Ethiopian morning favorites & honey plates", displayOrder = 2),
    CafeCategory(id = "cat_grill", name = "Sandwiches & Grill", description = "House-spiced clubs, wraps & crispy sides", displayOrder = 3),
    CafeCategory(id = "cat_juice", name = "Juices & Pastries", description = "Fresh pressed mango, avocado & flaky bakes", displayOrder = 4)
)

private fun defaultLocalProducts(): List<MenuProduct> = listOf(
    MenuProduct(
        id = "prod_jebena_buna",
        categoryId = "cat_coffee",
        categoryName = "Jebena & Coffee",
        name = "Yirgacheffe Jebena Buna",
        description = "Traditional clay-pot roasted Ethiopian coffee served aromatic with rue herb.",
        priceEtb = 95.0,
        prepTimeMinutes = 8,
        imageKey = "hero",
        featured = true,
        ratingAvg = 4.9,
        ratingCount = 42
    ),
    MenuProduct(
        id = "prod_iced_macchiato",
        categoryId = "cat_coffee",
        categoryName = "Jebena & Coffee",
        name = "Wudu Caramel Macchiato",
        description = "Double-shot Ethiopian espresso layered over chilled milk and spiced honey caramel.",
        priceEtb = 185.0,
        prepTimeMinutes = 6,
        imageKey = "coffee",
        featured = true,
        ratingAvg = 4.8,
        ratingCount = 31
    ),
    MenuProduct(
        id = "prod_special_chechebsa",
        categoryId = "cat_breakfast",
        categoryName = "Breakfast",
        name = "Special Honey Chechebsa",
        description = "Crisp spiced flatbread tossed in niter kibbeh, Tigray honey, scrambled eggs & avocado.",
        priceEtb = 340.0,
        prepTimeMinutes = 15,
        imageKey = "breakfast",
        featured = true,
        ratingAvg = 4.9,
        ratingCount = 58
    ),
    MenuProduct(
        id = "prod_ful_medames",
        categoryId = "cat_breakfast",
        categoryName = "Breakfast",
        name = "Wudu Special Ful",
        description = "Slow-simmered fava beans topped with fresh tomato, chili, feta & warm bread.",
        priceEtb = 280.0,
        prepTimeMinutes = 12,
        imageKey = "breakfast",
        featured = false,
        ratingAvg = 4.7,
        ratingCount = 24
    ),
    MenuProduct(
        id = "prod_chicken_club",
        categoryId = "cat_grill",
        categoryName = "Sandwiches & Grill",
        name = "Berbere Chicken Club",
        description = "Triple-decker grilled chicken breast, fried egg, crisp greens & seasoned fries.",
        priceEtb = 460.0,
        prepTimeMinutes = 18,
        imageKey = "sandwich",
        featured = true,
        ratingAvg = 4.8,
        ratingCount = 39
    ),
    MenuProduct(
        id = "prod_mango_smoothie",
        categoryId = "cat_juice",
        categoryName = "Juices & Pastries",
        name = "Arba Minch Mango Blend",
        description = "Thick cold-pressed Ethiopian mango smoothie finished with fresh lime & mint.",
        priceEtb = 195.0,
        prepTimeMinutes = 5,
        imageKey = "sandwich",
        featured = false,
        ratingAvg = 4.9,
        ratingCount = 27
    ),
    MenuProduct(
        id = "prod_butter_croissant",
        categoryId = "cat_juice",
        categoryName = "Juices & Pastries",
        name = "Almond Butter Croissant",
        description = "Flaky golden French-style pastry baked every morning to pair with buna.",
        priceEtb = 160.0,
        prepTimeMinutes = 5,
        imageKey = "coffee",
        featured = false,
        ratingAvg = 4.7,
        ratingCount = 19
    )
)

private fun defaultLocalPromotions(): List<Promotion> = listOf(
    Promotion(
        id = "promo_wudu10",
        code = "WUDU10",
        title = "Welcome 10% Off",
        description = "Save 10% on orders 250 ETB and above",
        discountPercent = 10,
        minOrderEtb = 250.0,
        active = true
    )
)
