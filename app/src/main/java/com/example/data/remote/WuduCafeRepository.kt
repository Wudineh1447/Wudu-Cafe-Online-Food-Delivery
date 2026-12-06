package com.example.data.remote

import com.example.data.model.AppNotification
import com.example.data.model.AppPortal
import com.example.data.model.CafeCategory
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.DeliveryPersonnel
import com.example.data.model.MenuProduct
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.Promotion
import com.example.data.model.Review
import com.example.data.model.RiderDutyStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class WuduCafeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "wudinehlakew@gmail.com"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")

    fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun fmtEtb(amount: Double): String = "${amount.toLong()} ETB"

    private fun userNotificationPayload(
        title: String,
        message: String,
        orderId: String,
        orderStatus: String,
        targetPortal: AppPortal
    ): Map<String, Any> = mapOf(
        "title" to title.trim().take(80),
        "message" to message.trim().take(300),
        "orderId" to orderId.take(128),
        "orderStatus" to orderStatus.take(40),
        "targetPortal" to targetPortal.name,
        "read" to false,
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun adminNotificationPayload(
        title: String,
        message: String,
        orderId: String,
        orderStatus: String,
        eventType: String,
        senderId: String,
        senderRole: UserRole
    ): Map<String, Any> = mapOf(
        "title" to title.trim().take(80),
        "message" to message.trim().take(300),
        "orderId" to orderId.take(128),
        "orderStatus" to orderStatus.take(40),
        "eventType" to eventType,
        "senderId" to senderId.take(128),
        "senderRole" to senderRole.name,
        "targetPortal" to AppPortal.ADMIN.name,
        "read" to false,
        "createdAt" to FieldValue.serverTimestamp()
    )

    // --- USER PROFILE & ROLE ACCESS ---

    suspend fun ensureUserProfile(): Result<UserProfile> = try {
        val user = auth.currentUser ?: error("Not signed in")
        val uid = user.uid
        val docRef = db.collection("users").document(uid)
        val existingSnap = docRef.get().await()
        if (existingSnap.exists()) {
            val existing = existingSnap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(userId = uid, displayName = user.displayName ?: "Wudu Guest", email = user.email ?: "")
            Result.success(existing)
        } else {
            val initialRole = if (isBootstrappedAdmin()) UserRole.ADMIN.name else UserRole.CUSTOMER.name
            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "Wudu Guest").take(80)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to displayName,
                "email" to (user.email ?: "").take(120),
                "phone" to "",
                "role" to initialRole,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = docRef.get().await().toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(id = uid, userId = uid, displayName = displayName, email = user.email ?: "", role = initialRole)
            Result.success(created)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) else null
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, "users/$userId")
                }
                throw error
            }

    suspend fun updateUserContact(userId: String, displayName: String, phone: String): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId) { "Cannot update another user's profile" }
        val cleanName = displayName.trim().take(80)
        val cleanPhone = phone.trim().take(25)
        require(cleanName.isNotEmpty()) { "Display name is required" }
        db.collection("users").document(uid).update(
            mapOf(
                "displayName" to cleanName,
                "phone" to cleanPhone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
        Result.failure(e)
    }

    fun observeIsAdminDoc(userId: String): Flow<Boolean> =
        db.collection("admins").document(userId)
            .snapshots()
            .map { snap -> snap.exists() || isBootstrappedAdmin() }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(isBootstrappedAdmin())
            }

    fun observeRiderProfile(userId: String): Flow<DeliveryPersonnel?> =
        db.collection("delivery_personnel").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(DeliveryPersonnel::class.java, ServerTimestampBehavior.ESTIMATE) else null
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(null)
            }

    // --- MENU CATALOG: CATEGORIES, PRODUCTS, PROMOTIONS ---

    fun observeCategories(includeInactive: Boolean): Flow<List<CafeCategory>> {
        val query = if (includeInactive && isBootstrappedAdmin()) {
            db.collection("categories")
        } else {
            db.collection("categories").whereEqualTo("active", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(CafeCategory::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayOrder }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "categories")
                throw error
            }
    }

    fun observeProducts(includeInactive: Boolean): Flow<List<MenuProduct>> {
        val query = if (includeInactive && isBootstrappedAdmin()) {
            db.collection("products")
        } else {
            db.collection("products").whereEqualTo("active", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(MenuProduct::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<MenuProduct> { it.featured }.thenBy { it.name })
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "products")
                throw error
            }
    }

    fun observePromotions(includeInactive: Boolean): Flow<List<Promotion>> {
        val query = if (includeInactive && isBootstrappedAdmin()) {
            db.collection("promotions")
        } else {
            db.collection("promotions").whereEqualTo("active", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(Promotion::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.discountPercent }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "promotions")
                throw error
            }
    }

    suspend fun seedInitialCatalogIfEmpty(): Result<Unit> = try {
        requireUserId()
        val existingProducts = db.collection("products").whereEqualTo("active", true).limit(1).get().await()
        if (!existingProducts.isEmpty) return Result.success(Unit)

        val categories = listOf(
            "cat_coffee" to mapOf(
                "name" to "Jebena & Coffee",
                "description" to "Single-origin Ethiopian Arabica brewed fresh",
                "displayOrder" to 1L,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "cat_breakfast" to mapOf(
                "name" to "Breakfast",
                "description" to "Warm Ethiopian morning favorites & honey plates",
                "displayOrder" to 2L,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "cat_grill" to mapOf(
                "name" to "Sandwiches & Grill",
                "description" to "House-spiced clubs, wraps & crispy sides",
                "displayOrder" to 3L,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "cat_juice" to mapOf(
                "name" to "Juices & Pastries",
                "description" to "Fresh pressed mango, avocado & flaky bakes",
                "displayOrder" to 4L,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val products = listOf(
            "prod_jebena_buna" to mapOf(
                "categoryId" to "cat_coffee",
                "categoryName" to "Jebena & Coffee",
                "name" to "Yirgacheffe Jebena Buna",
                "description" to "Traditional clay-pot roasted Ethiopian coffee served aromatic with rue herb.",
                "priceEtb" to 95.0,
                "prepTimeMinutes" to 8L,
                "imageKey" to "hero",
                "active" to true,
                "featured" to true,
                "ratingAvg" to 4.9,
                "ratingCount" to 42L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "prod_iced_macchiato" to mapOf(
                "categoryId" to "cat_coffee",
                "categoryName" to "Jebena & Coffee",
                "name" to "Wudu Caramel Macchiato",
                "description" to "Double-shot Ethiopian espresso layered over chilled milk and spiced honey caramel.",
                "priceEtb" to 185.0,
                "prepTimeMinutes" to 6L,
                "imageKey" to "coffee",
                "active" to true,
                "featured" to true,
                "ratingAvg" to 4.8,
                "ratingCount" to 31L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "prod_special_chechebsa" to mapOf(
                "categoryId" to "cat_breakfast",
                "categoryName" to "Breakfast",
                "name" to "Special Honey Chechebsa",
                "description" to "Crisp spiced flatbread tossed in niter kibbeh, Tigray honey, scrambled eggs & avocado.",
                "priceEtb" to 340.0,
                "prepTimeMinutes" to 15L,
                "imageKey" to "breakfast",
                "active" to true,
                "featured" to true,
                "ratingAvg" to 4.9,
                "ratingCount" to 58L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "prod_ful_medames" to mapOf(
                "categoryId" to "cat_breakfast",
                "categoryName" to "Breakfast",
                "name" to "Wudu Special Ful",
                "description" to "Slow-simmered fava beans topped with fresh tomato, chili, feta & warm bread.",
                "priceEtb" to 280.0,
                "prepTimeMinutes" to 12L,
                "imageKey" to "breakfast",
                "active" to true,
                "featured" to false,
                "ratingAvg" to 4.7,
                "ratingCount" to 24L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "prod_chicken_club" to mapOf(
                "categoryId" to "cat_grill",
                "categoryName" to "Sandwiches & Grill",
                "name" to "Berbere Chicken Club",
                "description" to "Triple-decker grilled chicken breast, fried egg, crisp greens & seasoned fries.",
                "priceEtb" to 460.0,
                "prepTimeMinutes" to 18L,
                "imageKey" to "sandwich",
                "active" to true,
                "featured" to true,
                "ratingAvg" to 4.8,
                "ratingCount" to 39L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "prod_mango_smoothie" to mapOf(
                "categoryId" to "cat_juice",
                "categoryName" to "Juices & Pastries",
                "name" to "Arba Minch Mango Blend",
                "description" to "Thick cold-pressed Ethiopian mango smoothie finished with fresh lime & mint.",
                "priceEtb" to 195.0,
                "prepTimeMinutes" to 5L,
                "imageKey" to "sandwich",
                "active" to true,
                "featured" to false,
                "ratingAvg" to 4.9,
                "ratingCount" to 27L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "prod_butter_croissant" to mapOf(
                "categoryId" to "cat_juice",
                "categoryName" to "Juices & Pastries",
                "name" to "Almond Butter Croissant",
                "description" to "Flaky golden French-style pastry baked every morning to pair with buna.",
                "priceEtb" to 160.0,
                "prepTimeMinutes" to 5L,
                "imageKey" to "coffee",
                "active" to true,
                "featured" to false,
                "ratingAvg" to 4.7,
                "ratingCount" to 19L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val batch = db.batch()
        categories.forEach { (id, data) ->
            batch.set(db.collection("categories").document(id), data)
        }
        products.forEach { (id, data) ->
            batch.set(db.collection("products").document(id), data)
        }
        batch.set(
            db.collection("promotions").document("promo_wudu10"),
            mapOf(
                "code" to "WUDU10",
                "title" to "10% Welcome Coffeehouse Discount",
                "description" to "Enjoy 10% off orders above 250 ETB with Telebirr or CBE.",
                "discountPercent" to 10L,
                "minOrderEtb" to 250.0,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "products/seed")
        Result.failure(e)
    }

    // --- DELIVERY ADDRESSES ---

    fun observeAddresses(userId: String): Flow<List<DeliveryAddress>> =
        db.collection("users").document(userId).collection("addresses")
            .snapshots()
            .map { snap ->
                snap.toObjects(DeliveryAddress::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.defaultAddress }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$userId/addresses")
                }
                throw error
            }

    suspend fun saveAddress(
        label: String,
        subCity: String,
        streetDetails: String,
        landmark: String,
        phone: String,
        defaultAddress: Boolean
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanLabel = label.trim().take(40)
        val cleanSubCity = subCity.trim().take(60)
        val cleanStreet = streetDetails.trim().take(160)
        val cleanLandmark = landmark.trim().take(160)
        val cleanPhone = phone.trim().take(25)
        require(cleanLabel.isNotEmpty() && cleanSubCity.isNotEmpty() && cleanStreet.isNotEmpty() && cleanPhone.isNotEmpty()) {
            "Label, sub-city, street details, and phone are required."
        }
        val docRef = db.collection("users").document(uid).collection("addresses").document()
        docRef.set(
            mapOf(
                "label" to cleanLabel,
                "subCity" to cleanSubCity,
                "streetDetails" to cleanStreet,
                "landmark" to cleanLandmark,
                "phone" to cleanPhone,
                "defaultAddress" to defaultAddress,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/addresses")
        Result.failure(e)
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/addresses/$addressId")
        Result.failure(e)
    }

    // --- CUSTOMER ORDERS & PAYMENTS ---

    fun observeCustomerOrders(userId: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("customerId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "orders")
                }
                throw error
            }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        db.collection("users").document(userId).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$userId/notifications")
                }
                throw error
            }

    fun observeAdminNotifications(): Flow<List<AppNotification>> = flow {
        requireUserId()
        emitAll(
            db.collection("admin_notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "admin_notifications")
                    throw error
                }
        )
    }

    suspend fun markNotificationRead(notification: AppNotification): Result<Unit> = try {
        val uid = requireUserId()
        if (notification.id.isBlank()) return Result.success(Unit)
        val docRef = if (notification.parsedPortal() == AppPortal.ADMIN) {
            db.collection("admin_notifications").document(notification.id)
        } else {
            db.collection("users").document(uid).collection("notifications").document(notification.id)
        }
        docRef.update(mapOf("read" to true)).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notifications/${notification.id}")
        Result.failure(e)
    }

    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> = try {
        val uid = requireUserId()
        val unread = notifications.filter { !it.read && it.id.isNotBlank() }.take(400)
        if (unread.isEmpty()) return Result.success(Unit)
        val batch = db.batch()
        unread.forEach { notif ->
            val docRef = if (notif.parsedPortal() == AppPortal.ADMIN) {
                db.collection("admin_notifications").document(notif.id)
            } else {
                db.collection("users").document(uid).collection("notifications").document(notif.id)
            }
            batch.update(docRef, mapOf("read" to true))
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notifications/markAllRead")
        Result.failure(e)
    }

    suspend fun placeOrderWithPayment(
        customerName: String,
        customerPhone: String,
        addressLabel: String,
        subCity: String,
        streetDetails: String,
        landmark: String,
        cartItems: List<CartItem>,
        deliveryFeeEtb: Double,
        discountEtb: Double,
        promoCode: String,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        payerAccount: String,
        orderNotes: String
    ): Result<String> = try {
        val uid = requireUserId()
        require(cartItems.isNotEmpty()) { "Cart cannot be empty" }
        val cleanRef = paymentReference.trim().take(60)
        val cleanPayer = payerAccount.trim().take(40)
        require(cleanRef.length >= 3) { "Enter a valid ${paymentMethod.displayName} transaction reference (min 3 characters)." }
        require(cleanPayer.isNotEmpty()) { "Enter your payer phone or account number." }
        require(customerPhone.trim().isNotEmpty()) { "Phone number is required for delivery." }
        require(streetDetails.trim().isNotEmpty()) { "Delivery street details are required." }

        val subtotal = cartItems.sumOf { it.lineTotalEtb }
        val total = (subtotal + deliveryFeeEtb - discountEtb).coerceAtLeast(1.0)
        val orderNum = "WUDU-${Random.nextInt(1000, 9999)}"

        val orderRef = db.collection("orders").document()
        val paymentRef = db.collection("payments").document()

        val itemsPayload = cartItems.take(30).map { item ->
            mapOf(
                "productId" to item.product.id,
                "productName" to item.product.name.take(80),
                "unitPriceEtb" to item.product.priceEtb,
                "quantity" to item.quantity.toLong(),
                "lineTotalEtb" to item.lineTotalEtb,
                "notes" to item.notes.trim().take(120)
            )
        }

        val cleanCustomerName = customerName.trim().ifEmpty { "Wudu Guest" }.take(80)
        val totalItemCount = cartItems.sumOf { it.quantity }

        val orderPayload = mapOf(
            "orderNumber" to orderNum,
            "customerId" to uid,
            "customerName" to cleanCustomerName,
            "customerPhone" to customerPhone.trim().take(25),
            "deliveryAddressLabel" to addressLabel.trim().ifEmpty { "Delivery" }.take(40),
            "deliverySubCity" to subCity.trim().ifEmpty { "Addis Ababa" }.take(60),
            "deliveryStreetDetails" to streetDetails.trim().take(160),
            "deliveryLandmark" to landmark.trim().take(160),
            "items" to itemsPayload,
            "subtotalEtb" to subtotal,
            "deliveryFeeEtb" to deliveryFeeEtb,
            "discountEtb" to discountEtb,
            "promoCode" to promoCode.trim().take(24),
            "totalEtb" to total,
            "paymentMethod" to paymentMethod.name,
            "paymentReference" to cleanRef,
            "paymentStatus" to PaymentStatus.PENDING_VERIFICATION.name,
            "status" to OrderStatus.PENDING.name,
            "riderId" to "",
            "riderName" to "",
            "riderVehicle" to "",
            "eligibleRiderUids" to emptyList<String>(),
            "notes" to orderNotes.trim().take(300),
            "reviewed" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val paymentPayload = mapOf(
            "orderId" to orderRef.id,
            "orderNumber" to orderNum,
            "customerId" to uid,
            "customerName" to cleanCustomerName,
            "method" to paymentMethod.name,
            "transactionRef" to cleanRef,
            "payerAccount" to cleanPayer,
            "amountEtb" to total,
            "status" to PaymentStatus.PENDING_VERIFICATION.name,
            "verifiedBy" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val custNotifRef = db.collection("users").document(uid).collection("notifications").document()
        val adminNotifRef = db.collection("admin_notifications").document()
        val custNotifPayload = userNotificationPayload(
            title = "Order $orderNum Received",
            message = "We received your ${paymentMethod.displayName} payment ref ($cleanRef). Admin will confirm shortly.",
            orderId = orderRef.id,
            orderStatus = OrderStatus.PENDING.name,
            targetPortal = AppPortal.CUSTOMER
        )
        val adminNotifPayload = adminNotificationPayload(
            title = "New Order $orderNum (${fmtEtb(total)})",
            message = "$cleanCustomerName placed $totalItemCount item(s) via ${paymentMethod.displayName} (Ref: $cleanRef). Verify payment & confirm.",
            orderId = orderRef.id,
            orderStatus = OrderStatus.PENDING.name,
            eventType = "ORDER_PLACED",
            senderId = uid,
            senderRole = UserRole.CUSTOMER
        )

        val batch = db.batch()
        batch.set(orderRef, orderPayload)
        batch.set(paymentRef, paymentPayload)
        batch.set(custNotifRef, custNotifPayload)
        batch.set(adminNotifRef, adminNotifPayload)
        batch.commit().await()

        Result.success(orderNum)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "orders")
        Result.failure(e)
    }

    suspend fun cancelPendingOrder(order: Order): Result<Unit> = try {
        val uid = requireUserId()
        val batch = db.batch()
        batch.update(
            db.collection("orders").document(order.id),
            mapOf(
                "status" to OrderStatus.CANCELLED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("users").document(uid).collection("notifications").document(),
            userNotificationPayload(
                title = "Order ${order.orderNumber} Cancelled",
                message = "Your pending order ${order.orderNumber} has been cancelled.",
                orderId = order.id,
                orderStatus = OrderStatus.CANCELLED.name,
                targetPortal = AppPortal.CUSTOMER
            )
        )
        batch.set(
            db.collection("admin_notifications").document(),
            adminNotificationPayload(
                title = "Order ${order.orderNumber} Cancelled",
                message = "Customer ${order.customerName.ifBlank { "Guest" }} cancelled their pending order.",
                orderId = order.id,
                orderStatus = OrderStatus.CANCELLED.name,
                eventType = "ORDER_CANCELLED",
                senderId = uid,
                senderRole = UserRole.CUSTOMER
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun submitOrderReview(order: Order, rating: Int, comment: String): Result<Unit> = try {
        val uid = requireUserId()
        val cleanComment = comment.trim().take(400)
        require(cleanComment.isNotEmpty()) { "Please enter a brief review comment." }
        val boundedRating = rating.coerceIn(1, 5).toLong()

        val reviewRef = db.collection("reviews").document()
        val adminNotifRef = db.collection("admin_notifications").document()
        val batch = db.batch()
        batch.set(
            reviewRef,
            mapOf(
                "orderId" to order.id,
                "customerId" to uid,
                "customerName" to order.customerName.ifEmpty { "Wudu Customer" }.take(80),
                "rating" to boundedRating,
                "comment" to cleanComment,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("orders").document(order.id),
            mapOf(
                "reviewed" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            adminNotifRef,
            adminNotificationPayload(
                title = "New ${boundedRating}★ Review (${order.orderNumber})",
                message = "${order.customerName.ifBlank { "Customer" }}: $cleanComment",
                orderId = order.id,
                orderStatus = order.status,
                eventType = "REVIEW_SUBMITTED",
                senderId = uid,
                senderRole = UserRole.CUSTOMER
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "reviews")
        Result.failure(e)
    }

    fun observeReviews(): Flow<List<Review>> =
        db.collection("reviews")
            .whereGreaterThanOrEqualTo("rating", 1L)
            .snapshots()
            .map { snap ->
                snap.toObjects(Review::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "reviews")
                throw error
            }

    // --- ADMIN CONNECTED OPERATIONS ---

    fun observeAllOrdersForAdmin(): Flow<List<Order>> = flow {
        requireUserId()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "orders(admin)")
                    throw error
                }
        )
    }

    fun observeAllPaymentsForAdmin(): Flow<List<PaymentRecord>> = flow {
        requireUserId()
        emitAll(
            db.collection("payments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "payments(admin)")
                    throw error
                }
        )
    }

    fun observeAllRidersForAdmin(): Flow<List<DeliveryPersonnel>> = flow {
        requireUserId()
        emitAll(
            db.collection("delivery_personnel")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DeliveryPersonnel::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "delivery_personnel(admin)")
                    throw error
                }
        )
    }

    suspend fun adminVerifyPayment(
        payment: PaymentRecord,
        approved: Boolean
    ): Result<Unit> = try {
        val adminUid = requireUserId()
        val newPayStatus = if (approved) PaymentStatus.VERIFIED.name else PaymentStatus.REJECTED.name
        val batch = db.batch()
        batch.update(
            db.collection("payments").document(payment.id),
            mapOf(
                "status" to newPayStatus,
                "verifiedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val orderUpdates = mutableMapOf<String, Any>(
            "paymentStatus" to newPayStatus,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (approved) {
            orderUpdates["status"] = OrderStatus.CONFIRMED.name
        }
        batch.update(db.collection("orders").document(payment.orderId), orderUpdates)

        val notifRef = db.collection("users").document(payment.customerId).collection("notifications").document()
        batch.set(
            notifRef,
            userNotificationPayload(
                title = if (approved) "Payment Verified (${payment.orderNumber})" else "Payment Issue (${payment.orderNumber})",
                message = if (approved) {
                    "Your ${payment.parsedMethod().displayName} payment was verified and your order is confirmed!"
                } else {
                    "Payment ref ${payment.transactionRef} could not be verified. Please contact Wudu Cafe."
                },
                orderId = payment.orderId,
                orderStatus = if (approved) OrderStatus.CONFIRMED.name else OrderStatus.PENDING.name,
                targetPortal = AppPortal.CUSTOMER
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "payments/${payment.id}")
        Result.failure(e)
    }

    suspend fun adminAdvanceOrderStatus(
        order: Order,
        newStatus: OrderStatus,
        assignedRider: DeliveryPersonnel? = null,
        allApprovedRiderUids: List<String> = emptyList()
    ): Result<Unit> = try {
        requireUserId()
        val updates = mutableMapOf<String, Any>(
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (newStatus == OrderStatus.READY_FOR_PICKUP) {
            val pool = allApprovedRiderUids.distinct().take(50)
            updates["eligibleRiderUids"] = pool
        }
        if (assignedRider != null) {
            updates["riderId"] = assignedRider.riderId
            updates["riderName"] = assignedRider.name.take(80)
            updates["riderVehicle"] = assignedRider.parsedVehicle().label.take(40)
            if (assignedRider.riderId !in allApprovedRiderUids) {
                updates["eligibleRiderUids"] = (allApprovedRiderUids + assignedRider.riderId).distinct().take(50)
            }
        }
        if (order.paymentStatus == PaymentStatus.PENDING_VERIFICATION.name && newStatus == OrderStatus.CONFIRMED) {
            updates["paymentStatus"] = PaymentStatus.VERIFIED.name
        }

        val batch = db.batch()
        batch.update(db.collection("orders").document(order.id), updates)

        // 1. Notify Customer
        val customerNotifRef = db.collection("users").document(order.customerId).collection("notifications").document()
        batch.set(
            customerNotifRef,
            userNotificationPayload(
                title = "Order ${order.orderNumber}: ${newStatus.label}",
                message = when (newStatus) {
                    OrderStatus.CONFIRMED -> "Your order is confirmed by Wudu Cafe."
                    OrderStatus.PREPARING -> "Our kitchen & baristas are preparing your fresh order."
                    OrderStatus.READY_FOR_PICKUP -> "Your order is packed and ready for a Wudu Rider."
                    OrderStatus.OUT_FOR_DELIVERY -> "Your order is on the way!"
                    OrderStatus.DELIVERED -> "Your order has been delivered. Enjoy!"
                    OrderStatus.CANCELLED -> "Your order was cancelled by Wudu Cafe."
                    OrderStatus.PENDING -> "Order status updated."
                },
                orderId = order.id,
                orderStatus = newStatus.name,
                targetPortal = AppPortal.CUSTOMER
            )
        )

        // 2. Notify Rider(s) when dispatch happens or assigned order changes
        val itemCount = order.items.sumOf { it.quantity }
        when {
            newStatus == OrderStatus.READY_FOR_PICKUP && assignedRider != null -> {
                val riderNotifRef = db.collection("users").document(assignedRider.riderId).collection("notifications").document()
                batch.set(
                    riderNotifRef,
                    userNotificationPayload(
                        title = "Assigned Pickup: ${order.orderNumber}",
                        message = "Pick up $itemCount item(s) for ${order.customerName} -> ${order.deliverySubCity}, ${order.deliveryStreetDetails}.",
                        orderId = order.id,
                        orderStatus = newStatus.name,
                        targetPortal = AppPortal.RIDER
                    )
                )
            }
            newStatus == OrderStatus.READY_FOR_PICKUP -> {
                allApprovedRiderUids.distinct().take(50).forEach { riderUid ->
                    val riderNotifRef = db.collection("users").document(riderUid).collection("notifications").document()
                    batch.set(
                        riderNotifRef,
                        userNotificationPayload(
                            title = "New Pickup Ready: ${order.orderNumber}",
                            message = "$itemCount item(s) ready for ${order.deliverySubCity} (${fmtEtb(order.totalEtb)}). Open Rider Portal to claim!",
                            orderId = order.id,
                            orderStatus = newStatus.name,
                            targetPortal = AppPortal.RIDER
                        )
                    )
                }
            }
            newStatus == OrderStatus.CANCELLED && order.riderId.isNotBlank() -> {
                val riderNotifRef = db.collection("users").document(order.riderId).collection("notifications").document()
                batch.set(
                    riderNotifRef,
                    userNotificationPayload(
                        title = "Delivery Cancelled (${order.orderNumber})",
                        message = "Order ${order.orderNumber} was cancelled by Wudu Cafe.",
                        orderId = order.id,
                        orderStatus = newStatus.name,
                        targetPortal = AppPortal.RIDER
                    )
                )
            }
        }

        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun adminSaveProduct(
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
        active: Boolean
    ): Result<Unit> = try {
        requireUserId()
        val cleanName = name.trim().take(80)
        val cleanDesc = description.trim().take(400)
        val cleanPhoto = imageBase64.trim()
        require(cleanName.isNotEmpty() && priceEtb > 0) { "Product name and valid ETB price are required." }
        require(cleanPhoto.length <= 450_000) { "Food photo is too large; please select a smaller image." }

        if (productId.isNullOrBlank()) {
            val ref = db.collection("products").document()
            ref.set(
                mapOf(
                    "categoryId" to categoryId,
                    "categoryName" to categoryName.take(60),
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "priceEtb" to priceEtb,
                    "prepTimeMinutes" to prepTimeMinutes.coerceIn(1L, 180L),
                    "imageKey" to imageKey,
                    "imageBase64" to cleanPhoto,
                    "active" to active,
                    "featured" to featured,
                    "ratingAvg" to 4.8,
                    "ratingCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            db.collection("products").document(productId).update(
                mapOf(
                    "categoryId" to categoryId,
                    "categoryName" to categoryName.take(60),
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "priceEtb" to priceEtb,
                    "prepTimeMinutes" to prepTimeMinutes.coerceIn(1L, 180L),
                    "imageKey" to imageKey,
                    "imageBase64" to cleanPhoto,
                    "active" to active,
                    "featured" to featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "products/${productId ?: "new"}")
        Result.failure(e)
    }

    suspend fun adminToggleProductActive(product: MenuProduct): Result<Unit> = try {
        requireUserId()
        db.collection("products").document(product.id).update(
            mapOf(
                "active" to !product.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "products/${product.id}")
        Result.failure(e)
    }

    suspend fun adminRegisterRider(
        riderUid: String,
        name: String,
        phone: String,
        vehicleType: VehicleType,
        plateNumber: String
    ): Result<Unit> = try {
        requireUserId()
        val cleanUid = riderUid.trim()
        val cleanName = name.trim().take(80)
        val cleanPhone = phone.trim().take(25)
        require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid Rider UID format." }
        require(cleanName.isNotEmpty() && cleanPhone.isNotEmpty()) { "Rider name and phone are required." }

        val batch = db.batch()
        batch.set(
            db.collection("delivery_personnel").document(cleanUid),
            mapOf(
                "riderId" to cleanUid,
                "name" to cleanName,
                "phone" to cleanPhone,
                "vehicleType" to vehicleType.name,
                "plateNumber" to plateNumber.trim().take(25),
                "dutyStatus" to RiderDutyStatus.AVAILABLE.name,
                "activeDeliveriesCount" to 0L,
                "totalCompletedDeliveries" to 0L,
                "approved" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("users").document(cleanUid).collection("notifications").document(),
            userNotificationPayload(
                title = "Rider Portal Activated",
                message = "Admin connected your account as a Wudu Cafe Rider (${vehicleType.label}).",
                orderId = "",
                orderStatus = "RIDER_APPROVED",
                targetPortal = AppPortal.RIDER
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "delivery_personnel/$riderUid")
        Result.failure(e)
    }

    suspend fun adminToggleRiderApproved(rider: DeliveryPersonnel): Result<Unit> = try {
        requireUserId()
        val nextApproved = !rider.approved
        val batch = db.batch()
        batch.update(
            db.collection("delivery_personnel").document(rider.riderId),
            mapOf(
                "approved" to nextApproved,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("users").document(rider.riderId).collection("notifications").document(),
            userNotificationPayload(
                title = if (nextApproved) "Rider Access Approved" else "Rider Access Paused",
                message = if (nextApproved) {
                    "You can now receive and accept Wudu Cafe delivery pickups."
                } else {
                    "Your Wudu Cafe rider account was temporarily paused by Admin."
                },
                orderId = "",
                orderStatus = if (nextApproved) "RIDER_APPROVED" else "RIDER_PAUSED",
                targetPortal = AppPortal.RIDER
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "delivery_personnel/${rider.riderId}")
        Result.failure(e)
    }

    // --- RIDER CONNECTED OPERATIONS ---

    fun observeAvailablePickupsForRider(riderUid: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("status", OrderStatus.READY_FOR_PICKUP.name)
            .whereArrayContains("eligibleRiderUids", riderUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == riderUid) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "orders(availablePickups)")
                }
                throw error
            }

    fun observeRiderAssignedOrders(riderUid: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("riderId", riderUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == riderUid) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "orders(riderAssigned)")
                }
                throw error
            }

    suspend fun riderUpdateDutyStatus(riderProfile: DeliveryPersonnel, newDuty: RiderDutyStatus): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == riderProfile.riderId) { "Rider UID mismatch" }
        val batch = db.batch()
        batch.update(
            db.collection("delivery_personnel").document(uid),
            mapOf(
                "dutyStatus" to newDuty.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("admin_notifications").document(),
            adminNotificationPayload(
                title = "Rider ${newDuty.label}: ${riderProfile.name}",
                message = "${riderProfile.name} (${riderProfile.parsedVehicle().label}) switched duty status to ${newDuty.label}.",
                orderId = "",
                orderStatus = newDuty.name,
                eventType = "RIDER_DUTY",
                senderId = uid,
                senderRole = UserRole.RIDER
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "delivery_personnel/${riderProfile.riderId}")
        Result.failure(e)
    }

    suspend fun riderPickUpOrder(order: Order, rider: DeliveryPersonnel): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == rider.riderId) { "Rider UID mismatch" }
        val batch = db.batch()
        batch.update(
            db.collection("orders").document(order.id),
            mapOf(
                "riderId" to uid,
                "riderName" to rider.name.take(80),
                "riderVehicle" to rider.parsedVehicle().label.take(40),
                "status" to OrderStatus.OUT_FOR_DELIVERY.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("delivery_personnel").document(uid),
            mapOf(
                "dutyStatus" to RiderDutyStatus.ON_DELIVERY.name,
                "activeDeliveriesCount" to (rider.activeDeliveriesCount + 1L).coerceAtMost(50L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("users").document(order.customerId).collection("notifications").document(),
            userNotificationPayload(
                title = "Rider On The Way (${order.orderNumber})",
                message = "${rider.name} (${rider.parsedVehicle().label}) picked up your order and is heading to ${order.deliverySubCity}.",
                orderId = order.id,
                orderStatus = OrderStatus.OUT_FOR_DELIVERY.name,
                targetPortal = AppPortal.CUSTOMER
            )
        )
        batch.set(
            db.collection("admin_notifications").document(),
            adminNotificationPayload(
                title = "Rider Picked Up ${order.orderNumber}",
                message = "${rider.name} (${rider.parsedVehicle().label}) picked up ${order.orderNumber} for ${order.customerName} (${order.deliverySubCity}).",
                orderId = order.id,
                orderStatus = OrderStatus.OUT_FOR_DELIVERY.name,
                eventType = "ORDER_PICKED_UP",
                senderId = uid,
                senderRole = UserRole.RIDER
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun riderMarkDelivered(order: Order, rider: DeliveryPersonnel): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == rider.riderId) { "Rider UID mismatch" }
        val nextActive = (rider.activeDeliveriesCount - 1L).coerceAtLeast(0L)
        val nextDuty = if (nextActive > 0L) RiderDutyStatus.ON_DELIVERY.name else RiderDutyStatus.AVAILABLE.name

        val batch = db.batch()
        batch.update(
            db.collection("orders").document(order.id),
            mapOf(
                "status" to OrderStatus.DELIVERED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("delivery_personnel").document(uid),
            mapOf(
                "dutyStatus" to nextDuty,
                "activeDeliveriesCount" to nextActive,
                "totalCompletedDeliveries" to rider.totalCompletedDeliveries + 1L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("users").document(order.customerId).collection("notifications").document(),
            userNotificationPayload(
                title = "Order Delivered (${order.orderNumber})",
                message = "Your Wudu Cafe order has arrived! Tap to rate your experience.",
                orderId = order.id,
                orderStatus = OrderStatus.DELIVERED.name,
                targetPortal = AppPortal.CUSTOMER
            )
        )
        batch.set(
            db.collection("admin_notifications").document(),
            adminNotificationPayload(
                title = "Order Delivered (${order.orderNumber})",
                message = "${rider.name} completed delivery of ${order.orderNumber} to ${order.customerName}.",
                orderId = order.id,
                orderStatus = OrderStatus.DELIVERED.name,
                eventType = "ORDER_DELIVERED",
                senderId = uid,
                senderRole = UserRole.RIDER
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }
}
