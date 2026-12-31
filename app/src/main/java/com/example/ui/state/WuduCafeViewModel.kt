package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminUserRecord
import com.example.data.model.AppNotification
import com.example.data.model.AppPortal
import com.example.data.model.CafeCategory
import com.example.data.model.CafeEmployee
import com.example.data.model.CafeExpense
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.DeliveryPersonnel
import com.example.data.model.EmployeeRole
import com.example.data.model.ExpenseCategory
import com.example.data.model.IncomeSource
import com.example.data.model.ManualIncomeRecord
import com.example.data.model.MenuProduct
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.Promotion
import com.example.data.model.Review
import com.example.data.model.RiderDutyStatus
import com.example.data.model.UserProfile
import com.example.data.model.VehicleType
import com.example.data.model.WishlistItem
import com.example.data.remote.WuduCafeRepository
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class WuduCafeViewModel(
    private val repository: WuduCafeRepository,
    val currentUserId: String
) : ViewModel() {

    private val _activePortal = MutableStateFlow(AppPortal.CUSTOMER)
    val activePortal: StateFlow<AppPortal> = _activePortal.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _appliedPromo = MutableStateFlow<Promotion?>(null)
    val appliedPromo: StateFlow<Promotion?> = _appliedPromo.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val events = _events.asSharedFlow()

    private val _newNotificationAlerts = MutableSharedFlow<AppNotification>(extraBufferCapacity = 24)
    val newNotificationAlerts = _newNotificationAlerts.asSharedFlow()

    private val seenNotificationKeys = mutableSetOf<String>()
    private var initializedUserNotifs = false
    private var initializedAdminNotifs = false

    val isBootstrappedAdmin: Boolean = repository.isBootstrappedAdmin()
    val isOwner: Boolean = repository.isOwner()

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Profile error", root)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val isAdmin: StateFlow<Boolean> = repository.observeIsAdminDoc(currentUserId)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            isBootstrappedAdmin || isOwner
        )

    val riderProfile: StateFlow<DeliveryPersonnel?> = repository.observeRiderProfile(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val categories: StateFlow<UiState<List<CafeCategory>>> = isAdmin
        .flatMapLatest { admin ->
            repository.observeCategories(includeInactive = admin)
                .map<List<CafeCategory>, UiState<List<CafeCategory>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load categories")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val products: StateFlow<UiState<List<MenuProduct>>> = isAdmin
        .flatMapLatest { admin ->
            repository.observeProducts(includeInactive = admin)
                .map<List<MenuProduct>, UiState<List<MenuProduct>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load menu")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val promotions: StateFlow<UiState<List<Promotion>>> = isAdmin
        .flatMapLatest { admin ->
            repository.observePromotions(includeInactive = admin)
                .map<List<Promotion>, UiState<List<Promotion>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load promotions")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val addresses: StateFlow<UiState<List<DeliveryAddress>>> = repository.observeAddresses(currentUserId)
        .map<List<DeliveryAddress>, UiState<List<DeliveryAddress>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load addresses")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val wishlist: StateFlow<UiState<List<WishlistItem>>> = repository.observeWishlist(currentUserId)
        .map<List<WishlistItem>, UiState<List<WishlistItem>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load wishlist")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val customerOrders: StateFlow<UiState<List<Order>>> = repository.observeCustomerOrders(currentUserId)
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load orders")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val notifications: StateFlow<UiState<List<AppNotification>>> = repository.observeNotifications(currentUserId)
        .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load notifications")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val reviews: StateFlow<UiState<List<Review>>> = repository.observeReviews()
        .map<List<Review>, UiState<List<Review>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load reviews")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    // Connected Admin streams (only attached when isAdmin == true)
    val adminOrders: StateFlow<UiState<List<Order>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllOrdersForAdmin()
                .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to observe all orders")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val adminPayments: StateFlow<UiState<List<PaymentRecord>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllPaymentsForAdmin()
                .map<List<PaymentRecord>, UiState<List<PaymentRecord>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to observe payments")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val adminRiders: StateFlow<UiState<List<DeliveryPersonnel>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllRidersForAdmin()
                .map<List<DeliveryPersonnel>, UiState<List<DeliveryPersonnel>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to observe riders")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val adminNotifications: StateFlow<UiState<List<AppNotification>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAdminNotifications()
                .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to observe admin notifications")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val adminCustomers: StateFlow<UiState<List<UserProfile>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeCustomersForAdmin()
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { emit(UiState.Success(emptyList())) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val adminEmployees: StateFlow<UiState<List<CafeEmployee>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeEmployeesForAdmin()
                .map<List<CafeEmployee>, UiState<List<CafeEmployee>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load employees")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    // Owner-only executive streams (strictly attached only for verified wlakew5@gmail.com)
    val ownerAllOrders: StateFlow<UiState<List<Order>>> = if (!isOwner) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        repository.observeAllOrdersForOwner()
            .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load order history")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
    }

    val ownerAllPayments: StateFlow<UiState<List<PaymentRecord>>> = if (!isOwner) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        repository.observeAllPaymentsForOwner()
            .map<List<PaymentRecord>, UiState<List<PaymentRecord>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load payment history")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
    }

    val ownerAllCustomers: StateFlow<UiState<List<UserProfile>>> = if (!isOwner) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        repository.observeAllCustomersForOwner()
            .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load customer history")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
    }

    val ownerAdmins: StateFlow<UiState<List<AdminUserRecord>>> = if (!isOwner) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        repository.observeAllAdminsForOwner()
            .map<List<AdminUserRecord>, UiState<List<AdminUserRecord>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load admins")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
    }

    val isPrimaryAdminRevoked: StateFlow<Boolean> = if (!isOwner) {
        MutableStateFlow(false)
    } else {
        repository.observeBootstrappedAdminRevoked()
            .catch { emit(false) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)
    }

    val ownerEmployees: StateFlow<UiState<List<CafeEmployee>>> = if (!isOwner) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        repository.observeEmployeesForOwner()
            .map<List<CafeEmployee>, UiState<List<CafeEmployee>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load employees")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
    }

    val ownerExpenses: StateFlow<UiState<List<CafeExpense>>> = if (!isOwner) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        repository.observeExpensesForOwner()
            .map<List<CafeExpense>, UiState<List<CafeExpense>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load expenses")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
    }

    val ownerManualIncomes: StateFlow<UiState<List<ManualIncomeRecord>>> = if (!isOwner) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        repository.observeManualIncomesForOwner()
            .map<List<ManualIncomeRecord>, UiState<List<ManualIncomeRecord>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to load income records")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
    }

    // Connected Rider streams (only attached when riderProfile?.approved == true)
    val availablePickups: StateFlow<UiState<List<Order>>> = riderProfile
        .flatMapLatest { rider ->
            if (rider == null || !rider.approved) flowOf(UiState.Success(emptyList()))
            else repository.observeAvailablePickupsForRider(currentUserId)
                .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to observe pickups")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val riderAssignedOrders: StateFlow<UiState<List<Order>>> = riderProfile
        .flatMapLatest { rider ->
            if (rider == null || !rider.approved) flowOf(UiState.Success(emptyList()))
            else repository.observeRiderAssignedOrders(currentUserId)
                .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreError(it).message ?: "Failed to observe deliveries")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onSuccess { profile ->
                if (isBootstrappedAdmin || isOwner) {
                    repository.seedInitialCatalogIfEmpty()
                } else if (profile.parsedRole() == com.example.data.model.UserRole.RIDER) {
                    _activePortal.value = AppPortal.RIDER
                }
            }
        }
        viewModelScope.launch {
            notifications.collect { state ->
                if (state is UiState.Success) {
                    val items = state.data
                    if (!initializedUserNotifs) {
                        initializedUserNotifs = true
                        items.forEach { seenNotificationKeys.add("USER_${it.id}") }
                    } else {
                        items.filter { !it.read && seenNotificationKeys.add("USER_${it.id}") }
                            .forEach { _newNotificationAlerts.tryEmit(it) }
                    }
                }
            }
        }
        viewModelScope.launch {
            adminNotifications.collect { state ->
                if (state is UiState.Success && isAdmin.value) {
                    val items = state.data
                    if (!initializedAdminNotifs) {
                        initializedAdminNotifs = true
                        items.forEach { seenNotificationKeys.add("ADMIN_${it.id}") }
                    } else {
                        items.filter { !it.read && seenNotificationKeys.add("ADMIN_${it.id}") }
                            .forEach { _newNotificationAlerts.tryEmit(it) }
                    }
                }
            }
        }
    }

    fun syncPendingRegistration(pendingName: String, pendingPhone: String) {
        if (pendingName.isBlank() && pendingPhone.isBlank()) return
        viewModelScope.launch {
            repository.ensureUserProfile(pendingName = pendingName, pendingPhone = pendingPhone)
        }
    }

    fun switchPortal(portal: AppPortal) {
        _activePortal.value = portal
    }

    fun addToCart(product: MenuProduct, notes: String = "", quantity: Int = 1) {
        val addQty = quantity.coerceAtLeast(1)
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == product.id && it.notes == notes }
        if (index >= 0) {
            val existing = current[index]
            current[index] = existing.copy(quantity = existing.quantity + addQty)
        } else {
            current.add(CartItem(product = product, quantity = addQty, notes = notes))
        }
        _cartItems.value = current
        _events.tryEmit("Added ${addQty}x ${product.name} to bag")
    }

    fun toggleWishlist(product: MenuProduct, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleWishlist(product, currentlySaved)
                .onSuccess { saved ->
                    _events.tryEmit(if (saved) "Saved ${product.name} to Wishlist" else "Removed ${product.name} from Wishlist")
                }
                .onFailure { _events.tryEmit(it.message ?: "Could not update wishlist") }
        }
    }

    fun reorderToCart(order: Order) {
        val activeProducts = (products.value as? UiState.Success)?.data.orEmpty()
        var addedCount = 0
        order.items.forEach { orderItem ->
            val matched = activeProducts.firstOrNull { it.id == orderItem.productId && it.active }
                ?: activeProducts.firstOrNull { it.name.equals(orderItem.productName, ignoreCase = true) && it.active }
            if (matched != null) {
                addToCart(matched, orderItem.notes, orderItem.quantity.toInt().coerceAtLeast(1))
                addedCount++
            }
        }
        if (addedCount == 0) {
            _events.tryEmit("Items from this order are currently unavailable")
        } else {
            _events.tryEmit("Added $addedCount item(s) from ${order.orderNumber} to bag")
        }
    }

    fun updateCartQuantity(productId: String, notes: String, delta: Int) {
        val updated = _cartItems.value.mapNotNull { item ->
            if (item.product.id == productId && item.notes == notes) {
                val nextQty = item.quantity + delta
                if (nextQty <= 0) null else item.copy(quantity = nextQty)
            } else {
                item
            }
        }
        _cartItems.value = updated
        if (updated.isEmpty()) {
            _appliedPromo.value = null
        }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _appliedPromo.value = null
    }

    fun applyPromoCode(codeInput: String, availablePromos: List<Promotion>) {
        val clean = codeInput.trim().uppercase()
        val match = availablePromos.firstOrNull { it.active && it.code.uppercase() == clean }
        if (match == null) {
            _events.tryEmit("Promo code not found or inactive")
            return
        }
        val subtotal = _cartItems.value.sumOf { it.lineTotalEtb }
        if (subtotal < match.minOrderEtb) {
            _events.tryEmit("Minimum order ${match.minOrderEtb.toInt()} ETB required for ${match.code}")
            return
        }
        _appliedPromo.value = match
        _events.tryEmit("Applied ${match.code} (${match.discountPercent}% off)")
    }

    fun removePromo() {
        _appliedPromo.value = null
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        addressLabel: String,
        subCity: String,
        streetDetails: String,
        landmark: String,
        deliveryLat: Double,
        deliveryLng: Double,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        payerAccount: String,
        orderNotes: String,
        onSuccess: (String) -> Unit
    ) {
        val items = _cartItems.value
        if (items.isEmpty()) {
            _events.tryEmit("Your bag is empty")
            return
        }
        val subtotal = items.sumOf { it.lineTotalEtb }
        val deliveryFee = 45.0
        val promo = _appliedPromo.value
        val discount = if (promo != null && subtotal >= promo.minOrderEtb) {
            (subtotal * promo.discountPercent) / 100.0
        } else 0.0

        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.placeOrderWithPayment(
                customerName = customerName,
                customerPhone = customerPhone,
                addressLabel = addressLabel,
                subCity = subCity,
                streetDetails = streetDetails,
                landmark = landmark,
                deliveryLat = deliveryLat,
                deliveryLng = deliveryLng,
                cartItems = items,
                deliveryFeeEtb = deliveryFee,
                discountEtb = discount,
                promoCode = promo?.code ?: "",
                paymentMethod = paymentMethod,
                paymentReference = paymentReference,
                payerAccount = payerAccount,
                orderNotes = orderNotes
            )
            _isSubmitting.value = false
            result.onSuccess { orderNum ->
                clearCart()
                _events.tryEmit("Order $orderNum placed! Track live status in Orders.")
                onSuccess(orderNum)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not place order")
            }
        }
    }

    fun cancelOrder(order: Order) {
        viewModelScope.launch {
            repository.cancelPendingOrder(order)
                .onSuccess { _events.tryEmit("Order ${order.orderNumber} cancelled") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to cancel order") }
        }
    }

    fun customerConfirmDelivery(order: Order) {
        viewModelScope.launch {
            repository.customerConfirmDelivery(order)
                .onSuccess { _events.tryEmit("Confirmed receipt of ${order.orderNumber}! Rider & Admin notified.") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to confirm delivery") }
        }
    }

    fun submitReview(order: Order, rating: Int, comment: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.submitOrderReview(order, rating, comment)
                .onSuccess {
                    _events.tryEmit("Thank you for reviewing Wudu Cafe!")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Could not submit review") }
            _isSubmitting.value = false
        }
    }

    fun saveAddress(
        label: String,
        subCity: String,
        streetDetails: String,
        landmark: String,
        phone: String,
        defaultAddress: Boolean,
        latitude: Double = 0.0,
        longitude: Double = 0.0,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.saveAddress(label, subCity, streetDetails, landmark, phone, defaultAddress, latitude, longitude)
                .onSuccess {
                    _events.tryEmit("Delivery address & map pin saved")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to save address") }
            _isSubmitting.value = false
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteAddress(addressId)
                .onFailure { _events.tryEmit(it.message ?: "Failed to remove address") }
        }
    }

    fun updateProfileContact(displayName: String, phone: String) {
        viewModelScope.launch {
            repository.updateUserContact(currentUserId, displayName, phone)
                .onSuccess { _events.tryEmit("Profile updated") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to update profile") }
        }
    }

    fun markNotificationRead(notification: AppNotification) {
        viewModelScope.launch {
            repository.markNotificationRead(notification)
        }
    }

    fun markAllNotificationsRead(notificationsToMark: List<AppNotification>) {
        viewModelScope.launch {
            repository.markAllNotificationsRead(notificationsToMark)
                .onSuccess { _events.tryEmit("Notifications marked as read") }
        }
    }

    // --- ADMIN ACTIONS ---

    fun seedCatalog() {
        viewModelScope.launch {
            repository.seedInitialCatalogIfEmpty()
                .onSuccess { _events.tryEmit("Wudu Cafe menu synced") }
                .onFailure { _events.tryEmit(it.message ?: "Could not seed menu") }
        }
    }

    fun adminVerifyPayment(payment: PaymentRecord, approved: Boolean) {
        viewModelScope.launch {
            repository.adminVerifyPayment(payment, approved)
                .onSuccess {
                    _events.tryEmit(if (approved) "Payment verified & order confirmed" else "Payment rejected")
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to update payment") }
        }
    }

    fun adminAdvanceOrder(order: Order, nextStatus: OrderStatus, assignedRider: DeliveryPersonnel? = null) {
        val currentRiders = (adminRiders.value as? UiState.Success)?.data
            ?.filter { it.approved }
            ?.map { it.riderId }
            ?: emptyList()
        viewModelScope.launch {
            repository.adminAdvanceOrderStatus(
                order = order,
                newStatus = nextStatus,
                assignedRider = assignedRider,
                allApprovedRiderUids = currentRiders
            ).onSuccess {
                _events.tryEmit("Order ${order.orderNumber} -> ${nextStatus.label}")
            }.onFailure {
                _events.tryEmit(it.message ?: "Failed to update order")
            }
        }
    }

    fun adminSendLocationToRider(order: Order, lat: Double, lng: Double, onDone: () -> Unit = {}) {
        val currentRiders = (adminRiders.value as? UiState.Success)?.data
            ?.filter { it.approved }
            ?.map { it.riderId }
            ?: emptyList()
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminSendLocationToRider(order, lat, lng, currentRiders)
                .onSuccess {
                    _events.tryEmit("Verified map pin sent to Rider for ${order.orderNumber}")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Could not share map location") }
            _isSubmitting.value = false
        }
    }

    fun adminSaveProduct(
        productId: String?,
        categoryId: String,
        categoryName: String,
        name: String,
        description: String,
        priceEtb: Double,
        prepTimeMinutes: Long,
        imageKey: String,
        imageBase64: String,
        featured: Boolean,
        active: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminSaveProduct(
                productId, categoryId, categoryName, name, description,
                priceEtb, prepTimeMinutes, imageKey, imageBase64, featured, active
            ).onSuccess {
                _events.tryEmit(if (productId.isNullOrBlank()) "Menu item published" else "Menu item updated")
                onDone()
            }.onFailure {
                _events.tryEmit(it.message ?: "Failed to save item")
            }
            _isSubmitting.value = false
        }
    }

    fun adminToggleProduct(product: MenuProduct) {
        viewModelScope.launch {
            repository.adminToggleProductActive(product)
                .onSuccess { _events.tryEmit("${product.name} ${if (!product.active) "enabled" else "paused"}") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to update item") }
        }
    }

    fun adminDeleteProduct(product: MenuProduct, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminDeleteProduct(product.id)
                .onSuccess {
                    _events.tryEmit("Removed ${product.name} from menu")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to delete item") }
            _isSubmitting.value = false
        }
    }

    fun adminCreateCategory(name: String, description: String, onDone: () -> Unit) {
        val nextOrder = ((categories.value as? UiState.Success)?.data?.size ?: 0).toLong() + 1L
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminSaveCategory(name, description, nextOrder)
                .onSuccess {
                    _events.tryEmit("Category added")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to create category") }
            _isSubmitting.value = false
        }
    }

    fun adminSavePromotion(
        code: String,
        title: String,
        description: String,
        discountPercent: Long,
        minOrderEtb: Double,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminSavePromotion(code, title, description, discountPercent, minOrderEtb)
                .onSuccess {
                    _events.tryEmit("Promo code ${code.uppercase()} published")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to save promo code") }
            _isSubmitting.value = false
        }
    }

    fun adminTogglePromotion(promo: Promotion) {
        viewModelScope.launch {
            repository.adminTogglePromotionActive(promo)
                .onSuccess { _events.tryEmit("${promo.code} ${if (!promo.active) "activated" else "paused"}") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to update promotion") }
        }
    }

    fun adminDeletePromotion(promo: Promotion) {
        viewModelScope.launch {
            repository.adminDeletePromotion(promo.id)
                .onSuccess { _events.tryEmit("Deleted promo ${promo.code}") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to delete promotion") }
        }
    }

    fun adminRegisterRider(
        riderUid: String,
        name: String,
        phone: String,
        vehicleType: VehicleType,
        plateNumber: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminRegisterRider(riderUid, name, phone, vehicleType, plateNumber)
                .onSuccess {
                    _events.tryEmit("Rider registered & connected")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to register rider") }
            _isSubmitting.value = false
        }
    }

    fun adminActivateSelfAsRider() {
        val profile = userProfile.value
        val name = profile?.displayName?.ifBlank { "Wudu Express Rider" } ?: "Wudu Express Rider"
        val phone = profile?.phone?.ifBlank { "0911-00-00-00" } ?: "0911-00-00-00"
        viewModelScope.launch {
            repository.adminRegisterRider(
                riderUid = currentUserId,
                name = name,
                phone = phone,
                vehicleType = VehicleType.MOTORCYCLE,
                plateNumber = "AA-WUDU-01"
            ).onSuccess {
                _activePortal.value = AppPortal.RIDER
                _events.tryEmit("Rider Portal unlocked for your account")
            }.onFailure {
                _events.tryEmit(it.message ?: "Failed to activate Rider Portal")
            }
        }
    }

    fun adminToggleRiderApproved(rider: DeliveryPersonnel) {
        viewModelScope.launch {
            repository.adminToggleRiderApproved(rider)
                .onSuccess { _events.tryEmit("${rider.name} ${if (!rider.approved) "approved" else "suspended"}") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to update rider") }
        }
    }

    // --- RIDER ACTIONS ---

    fun riderToggleDuty(newStatus: RiderDutyStatus) {
        val rider = riderProfile.value ?: return
        viewModelScope.launch {
            repository.riderUpdateDutyStatus(rider, newStatus)
                .onSuccess { _events.tryEmit("Duty status: ${newStatus.label}") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to update duty") }
        }
    }

    fun riderPickUpOrder(order: Order, riderLat: Double = 0.0, riderLng: Double = 0.0) {
        val rider = riderProfile.value ?: return
        viewModelScope.launch {
            repository.riderPickUpOrder(order, rider, riderLat, riderLng)
                .onSuccess { _events.tryEmit("Picked up ${order.orderNumber} — Customer & Admin notified") }
                .onFailure { _events.tryEmit(it.message ?: "Could not pick up order") }
        }
    }

    fun riderUpdateLiveLocation(order: Order, lat: Double, lng: Double) {
        val rider = riderProfile.value ?: return
        viewModelScope.launch {
            repository.riderUpdateLiveLocation(order, rider, lat, lng)
                .onSuccess { _events.tryEmit("Live GPS location updated for Customer") }
                .onFailure { _events.tryEmit(it.message ?: "Could not update GPS location") }
        }
    }

    fun riderMarkDelivered(order: Order) {
        val rider = riderProfile.value ?: return
        viewModelScope.launch {
            repository.riderMarkDelivered(order, rider)
                .onSuccess { _events.tryEmit("Delivered ${order.orderNumber}!") }
                .onFailure { _events.tryEmit(it.message ?: "Could not mark delivered") }
        }
    }

    // --- OWNER-ONLY EXECUTIVE ACTIONS ---

    fun ownerHireAdmin(uid: String, email: String, displayName: String, onDone: () -> Unit) {
        if (!isOwner) return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.ownerHireAdmin(uid, email, displayName)
                .onSuccess {
                    _events.tryEmit("Admin hired: $displayName ($email)")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to hire admin") }
            _isSubmitting.value = false
        }
    }

    fun ownerRevokeAdmin(adminUid: String, email: String = "") {
        if (!isOwner) return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.ownerRevokeAdmin(adminUid, email)
                .onSuccess { _events.tryEmit("Admin removed: ${email.ifBlank { adminUid }}") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to remove admin") }
            _isSubmitting.value = false
        }
    }

    fun adminSaveEmployee(
        id: String?,
        name: String,
        role: EmployeeRole,
        phone: String,
        monthlySalaryEtb: Double,
        active: Boolean,
        notes: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminSaveEmployee(id, name, role, phone, monthlySalaryEtb, active, notes)
                .onSuccess {
                    _events.tryEmit(if (id.isNullOrBlank()) "Employee hired & recorded" else "Employee updated")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to save employee") }
            _isSubmitting.value = false
        }
    }

    fun adminToggleEmployeeActive(employee: CafeEmployee) {
        viewModelScope.launch {
            repository.adminToggleEmployeeActive(employee)
                .onSuccess {
                    _events.tryEmit("${employee.name} marked ${if (!employee.active) "active" else "inactive"}")
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to update employee status") }
        }
    }

    fun adminDeleteEmployee(employeeId: String) {
        viewModelScope.launch {
            repository.adminDeleteEmployee(employeeId)
                .onSuccess { _events.tryEmit("Employee removed") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to remove employee") }
        }
    }

    fun ownerSaveExpense(
        id: String?,
        title: String,
        category: ExpenseCategory,
        amountEtb: Double,
        notes: String,
        onDone: () -> Unit
    ) {
        if (!isOwner) return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.ownerSaveExpense(id, title, category, amountEtb, notes)
                .onSuccess {
                    _events.tryEmit(if (id.isNullOrBlank()) "Expense recorded" else "Expense updated")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to save expense") }
            _isSubmitting.value = false
        }
    }

    fun ownerDeleteExpense(expenseId: String) {
        if (!isOwner) return
        viewModelScope.launch {
            repository.ownerDeleteExpense(expenseId)
                .onSuccess { _events.tryEmit("Expense deleted") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to delete expense") }
        }
    }

    fun ownerSaveManualIncome(
        id: String?,
        title: String,
        source: IncomeSource,
        amountEtb: Double,
        notes: String,
        onDone: () -> Unit
    ) {
        if (!isOwner) return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.ownerSaveManualIncome(id, title, source, amountEtb, notes)
                .onSuccess {
                    _events.tryEmit(if (id.isNullOrBlank()) "Income recorded" else "Income updated")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to save income") }
            _isSubmitting.value = false
        }
    }

    fun ownerDeleteManualIncome(incomeId: String) {
        if (!isOwner) return
        viewModelScope.launch {
            repository.ownerDeleteManualIncome(incomeId)
                .onSuccess { _events.tryEmit("Income record deleted") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to delete income") }
        }
    }

    companion object {
        private const val TAG = "WuduCafeVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
