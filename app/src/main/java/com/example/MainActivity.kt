package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.WuduAiViewModel
import com.example.ai.configureAppCheck
import com.example.data.model.AppNotification
import com.example.data.model.AppPortal
import com.example.data.remote.WuduCafeRepository
import com.example.notifications.WuduNotificationHelper
import com.example.ui.admin.AdminMenuAndRidersScreen
import com.example.ui.admin.AdminOrdersScreen
import com.example.ui.admin.AdminPaymentsScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.LiveNotificationBanner
import com.example.ui.components.NotificationsBottomSheet
import com.example.ui.components.PortalSwitcherSheet
import com.example.ui.components.WuduAiBaristaSheet
import com.example.ui.customer.CheckoutBottomSheet
import com.example.ui.customer.CustomerAccountScreen
import com.example.ui.customer.CustomerMenuScreen
import com.example.ui.customer.CustomerOrdersScreen
import com.example.ui.rider.RiderDashboardScreen
import com.example.ui.state.UiState
import com.example.ui.state.WuduCafeViewModel
import com.example.ui.theme.AdminIndigo
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.theme.WuduCafeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var launchedTargetPortal by mutableStateOf<AppPortal?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        WuduNotificationHelper.ensureChannels(this)
        handleNotificationIntent(intent)
        enableEdgeToEdge()
        setContent {
            WuduCafeTheme {
                WuduCafeAppRoot(
                    launchedTargetPortal = launchedTargetPortal,
                    onConsumedTargetPortal = { launchedTargetPortal = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val portalName = intent?.getStringExtra(WuduNotificationHelper.EXTRA_TARGET_PORTAL) ?: return
        launchedTargetPortal = AppPortal.entries.firstOrNull { it.name == portalName }
    }
}

@Composable
fun WuduCafeAppRoot(
    launchedTargetPortal: AppPortal? = null,
    onConsumedTargetPortal: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            WuduCafeConnectedHost(
                currentUserId = uid,
                launchedTargetPortal = launchedTargetPortal,
                onConsumedTargetPortal = onConsumedTargetPortal
            )
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector, val badgeCount: Int = 0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WuduCafeConnectedHost(
    currentUserId: String,
    launchedTargetPortal: AppPortal? = null,
    onConsumedTargetPortal: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )
    LaunchedEffect(Unit) {
        WuduNotificationHelper.ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WuduNotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val viewModel: WuduCafeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WuduCafeViewModel(
                    repository = WuduCafeRepository(db, Firebase.auth),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val aiViewModel: WuduAiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { WuduAiViewModel() }
        }
    )

    val activePortal by viewModel.activePortal.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val riderProfile by viewModel.riderProfile.collectAsStateWithLifecycle()

    val categoriesState by viewModel.categories.collectAsStateWithLifecycle()
    val productsState by viewModel.products.collectAsStateWithLifecycle()
    val promotionsState by viewModel.promotions.collectAsStateWithLifecycle()
    val addressesState by viewModel.addresses.collectAsStateWithLifecycle()
    val customerOrdersState by viewModel.customerOrders.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val adminNotificationsState by viewModel.adminNotifications.collectAsStateWithLifecycle()
    val reviewsState by viewModel.reviews.collectAsStateWithLifecycle()

    val adminOrdersState by viewModel.adminOrders.collectAsStateWithLifecycle()
    val adminPaymentsState by viewModel.adminPayments.collectAsStateWithLifecycle()
    val adminRidersState by viewModel.adminRiders.collectAsStateWithLifecycle()

    val availablePickupsState by viewModel.availablePickups.collectAsStateWithLifecycle()
    val riderAssignedState by viewModel.riderAssignedOrders.collectAsStateWithLifecycle()

    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val appliedPromo by viewModel.appliedPromo.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiChatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val aiComboState by aiViewModel.comboState.collectAsStateWithLifecycle()
    val adminBriefState by aiViewModel.adminBriefState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var activeBannerNotification by remember { mutableStateOf<AppNotification?>(null) }
    LaunchedEffect(Unit) {
        viewModel.newNotificationAlerts.collect { alert ->
            WuduNotificationHelper.showNotification(context, alert)
            activeBannerNotification = alert
        }
    }
    LaunchedEffect(activeBannerNotification?.id) {
        if (activeBannerNotification != null) {
            delay(4500L)
            activeBannerNotification = null
        }
    }

    var customerTab by remember { mutableIntStateOf(0) }
    var adminTab by remember { mutableIntStateOf(0) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showPortalSheet by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(launchedTargetPortal, isAdmin, riderProfile) {
        val target = launchedTargetPortal ?: return@LaunchedEffect
        val allowed = when (target) {
            AppPortal.CUSTOMER -> true
            AppPortal.ADMIN -> isAdmin
            AppPortal.RIDER -> riderProfile?.approved == true
        }
        if (allowed) {
            viewModel.switchPortal(target)
            if (target == AppPortal.CUSTOMER) customerTab = 1
            if (target == AppPortal.ADMIN) adminTab = 0
        }
        onConsumedTargetPortal()
    }

    BackHandler(
        enabled = showNotificationsSheet || showAiSheet || showCheckoutSheet || showPortalSheet || customerTab != 0 || activePortal != AppPortal.CUSTOMER
    ) {
        when {
            showNotificationsSheet -> showNotificationsSheet = false
            showAiSheet -> showAiSheet = false
            showCheckoutSheet -> showCheckoutSheet = false
            showPortalSheet -> showPortalSheet = false
            activePortal == AppPortal.CUSTOMER && customerTab != 0 -> customerTab = 0
            activePortal != AppPortal.CUSTOMER -> viewModel.switchPortal(AppPortal.CUSTOMER)
        }
    }

    val allUserNotifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val customerNotifications = remember(allUserNotifications) {
        allUserNotifications.filter { it.parsedPortal() == AppPortal.CUSTOMER }
    }
    val riderNotifications = remember(allUserNotifications) {
        allUserNotifications.filter { it.parsedPortal() == AppPortal.RIDER }
    }
    val adminNotifications = (adminNotificationsState as? UiState.Success)?.data.orEmpty()

    val isRiderUnlocked = riderProfile?.approved == true
    val customerUnread = customerNotifications.count { !it.read }
    val adminUnread = if (isAdmin) adminNotifications.count { !it.read } else 0
    val riderUnread = if (isRiderUnlocked) riderNotifications.count { !it.read } else 0
    val totalUnreadNotifications = customerUnread + adminUnread + riderUnread

    val pendingPaymentsCount = (adminPaymentsState as? UiState.Success)?.data?.count {
        it.status == "PENDING_VERIFICATION"
    } ?: 0

    val navigateForNotification: (AppNotification) -> Unit = { notif ->
        if (!notif.read) viewModel.markNotificationRead(notif)
        val portal = notif.parsedPortal()
        when (portal) {
            AppPortal.CUSTOMER -> {
                viewModel.switchPortal(AppPortal.CUSTOMER)
                customerTab = 1
            }
            AppPortal.ADMIN -> if (isAdmin) {
                viewModel.switchPortal(AppPortal.ADMIN)
                adminTab = if (notif.eventType == "PAYMENT_SUBMITTED") 1 else 0
            }
            AppPortal.RIDER -> if (isRiderUnlocked) {
                viewModel.switchPortal(AppPortal.RIDER)
            }
        }
    }

    val tabs = when (activePortal) {
        AppPortal.CUSTOMER -> listOf(
            NavTab("Menu", Icons.Rounded.Coffee),
            NavTab("Orders", Icons.Rounded.ReceiptLong, badgeCount = customerUnread),
            NavTab("Account", Icons.Rounded.Person)
        )
        AppPortal.ADMIN -> listOf(
            NavTab("Orders", Icons.Rounded.Storefront, badgeCount = adminUnread),
            NavTab("Payments", Icons.Rounded.Payments, badgeCount = pendingPaymentsCount),
            NavTab("Menu & Fleet", Icons.Rounded.Inventory2)
        )
        AppPortal.RIDER -> listOf(
            NavTab("Deliveries", Icons.Rounded.DeliveryDining, badgeCount = riderUnread)
        )
    }

    val selectedIndex = when (activePortal) {
        AppPortal.CUSTOMER -> customerTab
        AppPortal.ADMIN -> adminTab
        AppPortal.RIDER -> 0
    }

    val portalAccent = when (activePortal) {
        AppPortal.CUSTOMER -> TerracottaPrimary
        AppPortal.ADMIN -> AdminIndigo
        AppPortal.RIDER -> RiderTeal
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .testTag("top_notifications_bell")
                        ) {
                            if (totalUnreadNotifications > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text(
                                                text = if (totalUnreadNotifications > 99) "99+" else "$totalUnreadNotifications"
                                            )
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = "Notifications",
                                        tint = portalAccent
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Wudu Cafe",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${activePortal.label} Portal",
                                style = MaterialTheme.typography.labelSmall,
                                color = portalAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    actions = {
                        Surface(
                            onClick = { showPortalSheet = true },
                            color = portalAccent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("top_portal_switcher_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Switch workspace",
                                    tint = portalAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = activePortal.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = portalAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail && tabs.size > 1) {
                    NavigationBar {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedIndex == idx,
                                onClick = {
                                    when (activePortal) {
                                        AppPortal.CUSTOMER -> customerTab = idx
                                        AppPortal.ADMIN -> adminTab = idx
                                        AppPortal.RIDER -> {}
                                    }
                                },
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
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && tabs.size > 1) {
                    NavigationRail {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedIndex == idx,
                                onClick = {
                                    when (activePortal) {
                                        AppPortal.CUSTOMER -> customerTab = idx
                                        AppPortal.ADMIN -> adminTab = idx
                                        AppPortal.RIDER -> {}
                                    }
                                },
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
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Top
                    ) {
                        when (activePortal) {
                            AppPortal.CUSTOMER -> when (customerTab) {
                                0 -> CustomerMenuScreen(
                                    categoriesState = categoriesState,
                                    productsState = productsState,
                                    promotionsState = promotionsState,
                                    cartItems = cartItems,
                                    isAdmin = isAdmin,
                                    onSeedMenu = { viewModel.seedCatalog() },
                                    onAddToCart = { product, notes -> viewModel.addToCart(product, notes) },
                                    onUpdateQty = { id, notes, delta -> viewModel.updateCartQuantity(id, notes, delta) },
                                    onOpenCart = { showCheckoutSheet = true },
                                    onOpenAiAssistant = { showAiSheet = true }
                                )
                                1 -> CustomerOrdersScreen(
                                    ordersState = customerOrdersState,
                                    isSubmitting = isSubmitting,
                                    onCancelOrder = { viewModel.cancelOrder(it) },
                                    onSubmitReview = { order, rating, comment, done ->
                                        viewModel.submitReview(order, rating, comment, done)
                                    }
                                )
                                else -> CustomerAccountScreen(
                                    userProfile = userProfile,
                                    addressesState = addressesState,
                                    notificationsState = notificationsState,
                                    reviewsState = reviewsState,
                                    isSubmitting = isSubmitting,
                                    onSaveAddress = { label, sub, street, land, phone, def, done ->
                                        viewModel.saveAddress(label, sub, street, land, phone, def, done)
                                    },
                                    onDeleteAddress = { viewModel.deleteAddress(it) },
                                    onUpdateProfile = { name, phone -> viewModel.updateProfileContact(name, phone) },
                                    onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                    onOpenPortalSwitcher = { showPortalSheet = true },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }

                            AppPortal.ADMIN -> when (adminTab) {
                                0 -> AdminOrdersScreen(
                                    ordersState = adminOrdersState,
                                    ridersState = adminRidersState,
                                    briefState = adminBriefState,
                                    onGenerateBrief = { orders -> aiViewModel.generateAdminBrief(orders) },
                                    onAdvanceOrder = { order, nextStatus, rider ->
                                        viewModel.adminAdvanceOrder(order, nextStatus, rider)
                                    }
                                )
                                1 -> AdminPaymentsScreen(
                                    paymentsState = adminPaymentsState,
                                    onVerifyPayment = { pay, approved -> viewModel.adminVerifyPayment(pay, approved) }
                                )
                                else -> AdminMenuAndRidersScreen(
                                    categoriesState = categoriesState,
                                    productsState = productsState,
                                    ridersState = adminRidersState,
                                    isSubmitting = isSubmitting,
                                    isSelfRider = riderProfile?.approved == true,
                                    onSeedMenu = { viewModel.seedCatalog() },
                                    onSaveProduct = { pid, cid, cname, name, desc, price, prep, img, imgBase64, feat, act, done ->
                                        viewModel.adminSaveProduct(pid, cid, cname, name, desc, price, prep, img, imgBase64, feat, act, done)
                                    },
                                    onToggleProduct = { viewModel.adminToggleProduct(it) },
                                    onRegisterRider = { uid, name, phone, veh, plate, done ->
                                        viewModel.adminRegisterRider(uid, name, phone, veh, plate, done)
                                    },
                                    onToggleRiderApproved = { viewModel.adminToggleRiderApproved(it) },
                                    onActivateSelfRider = { viewModel.adminActivateSelfAsRider() }
                                )
                            }

                            AppPortal.RIDER -> RiderDashboardScreen(
                                riderProfile = riderProfile,
                                availablePickupsState = availablePickupsState,
                                assignedOrdersState = riderAssignedState,
                                onToggleDuty = { viewModel.riderToggleDuty(it) },
                                onPickUpOrder = { viewModel.riderPickUpOrder(it) },
                                onMarkDelivered = { viewModel.riderMarkDelivered(it) }
                            )
                        }
                    }

                    LiveNotificationBanner(
                        notification = activeBannerNotification,
                        onOpen = { notif ->
                            activeBannerNotification = null
                            navigateForNotification(notif)
                        },
                        onDismiss = { activeBannerNotification = null },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    if (showCheckoutSheet && cartItems.isNotEmpty()) {
        val promos = (promotionsState as? UiState.Success)?.data.orEmpty()
        val addresses = (addressesState as? UiState.Success)?.data.orEmpty()
        CheckoutBottomSheet(
            cartItems = cartItems,
            promotions = promos,
            appliedPromo = appliedPromo,
            addresses = addresses,
            userProfile = userProfile,
            isSubmitting = isSubmitting,
            onUpdateQty = { id, notes, delta -> viewModel.updateCartQuantity(id, notes, delta) },
            onApplyPromo = { code -> viewModel.applyPromoCode(code, promos) },
            onRemovePromo = { viewModel.removePromo() },
            onPlaceOrder = { name, phone, label, sub, street, land, payMethod, payRef, payerAcc, notes ->
                viewModel.placeOrder(
                    customerName = name,
                    customerPhone = phone,
                    addressLabel = label,
                    subCity = sub,
                    streetDetails = street,
                    landmark = land,
                    paymentMethod = payMethod,
                    paymentReference = payRef,
                    payerAccount = payerAcc,
                    orderNotes = notes,
                    onSuccess = {
                        showCheckoutSheet = false
                        customerTab = 1 // Jump straight to live order tracking!
                    }
                )
            },
            onDismiss = { showCheckoutSheet = false }
        )
    }

    if (showPortalSheet) {
        PortalSwitcherSheet(
            currentPortal = activePortal,
            currentUid = currentUserId,
            isAdminUnlocked = isAdmin,
            isRiderUnlocked = riderProfile?.approved == true,
            onSelectPortal = { portal -> viewModel.switchPortal(portal) },
            onUnlockSelfAsRider = { viewModel.adminActivateSelfAsRider() },
            onDismiss = { showPortalSheet = false }
        )
    }

    if (showAiSheet) {
        val activeProducts = (productsState as? UiState.Success)?.data.orEmpty()
        WuduAiBaristaSheet(
            messages = aiMessages,
            chatState = aiChatState,
            comboState = aiComboState,
            products = activeProducts,
            onSendMessage = { msg -> aiViewModel.sendBaristaMessage(msg, activeProducts) },
            onGenerateCombo = { mood -> aiViewModel.generateSmartCombo(mood, activeProducts) },
            onAddComboToBag = { comboProducts ->
                comboProducts.forEach { prod -> viewModel.addToCart(prod, "AI Combo") }
            },
            onClearChat = { aiViewModel.clearChat() },
            onDismiss = { showAiSheet = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            activePortal = activePortal,
            isAdminUnlocked = isAdmin,
            isRiderUnlocked = isRiderUnlocked,
            customerNotifications = customerNotifications,
            adminNotifications = adminNotifications,
            riderNotifications = riderNotifications,
            onNotificationClick = { notif ->
                navigateForNotification(notif)
                showNotificationsSheet = false
            },
            onMarkAllRead = { list -> viewModel.markAllNotificationsRead(list) },
            onDismiss = { showNotificationsSheet = false }
        )
    }
}
