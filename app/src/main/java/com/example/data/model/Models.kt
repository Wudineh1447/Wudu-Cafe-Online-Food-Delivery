package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    CUSTOMER("Customer"),
    ADMIN("Admin"),
    RIDER("Rider");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class AppPortal(val label: String, val subtitle: String) {
    CUSTOMER("Customer", "Order food & track delivery"),
    ADMIN("Admin", "Manage orders, menu & payments"),
    RIDER("Rider", "Pick up & deliver orders")
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PENDING("Pending", 0),
    CONFIRMED("Confirmed", 1),
    PREPARING("Preparing", 2),
    READY_FOR_PICKUP("Ready for Pickup", 3),
    OUT_FOR_DELIVERY("Out for Delivery", 4),
    DELIVERED("Delivered", 5),
    CANCELLED("Cancelled", -1);

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod(
    val displayName: String,
    val accountTitle: String,
    val accountNumber: String,
    val instructions: String
) {
    TELEBIRR(
        displayName = "Telebirr",
        accountTitle = "Personal Telebirr",
        accountNumber = "0951942426",
        instructions = "Open Telebirr App -> Send Money -> Enter 0951942426 (Personal Account) and paste your Transaction ID below."
    ),
    CBE(
        displayName = "CBE Transfer",
        accountTitle = "Personal CBE Account",
        accountNumber = "1000695827699",
        instructions = "Transfer via Commercial Bank of Ethiopia mobile banking to Personal Account 1000695827699 and enter FT Reference."
    ),
    CBE_BIRR(
        displayName = "CBE Birr",
        accountTitle = "Personal CBE Birr",
        accountNumber = "0951942426",
        instructions = "Dial *847# or open CBE Birr -> Send Money to 0951942426 (Personal Account), then enter confirmation ref."
    );

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: TELEBIRR
    }
}

enum class PaymentStatus(val label: String) {
    PENDING_VERIFICATION("Pending Verification"),
    VERIFIED("Verified"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_VERIFICATION
    }
}

enum class RiderDutyStatus(val label: String) {
    AVAILABLE("Available"),
    ON_DELIVERY("On Delivery"),
    OFFLINE("Offline");

    companion object {
        fun fromRaw(raw: String?): RiderDutyStatus =
            entries.firstOrNull { it.name == raw } ?: OFFLINE
    }
}

enum class VehicleType(val label: String) {
    MOTORCYCLE("Motorcycle"),
    BICYCLE("Bicycle"),
    ON_FOOT("On Foot");

    companion object {
        fun fromRaw(raw: String?): VehicleType =
            entries.firstOrNull { it.name == raw } ?: MOTORCYCLE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.CUSTOMER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedRole(): UserRole = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class DeliveryAddress(
    @DocumentId val id: String = "",
    val label: String = "Home",
    val subCity: String = "Bole",
    val streetDetails: String = "",
    val landmark: String = "",
    val phone: String = "",
    val defaultAddress: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryPersonnel(
    @DocumentId val id: String = "",
    val riderId: String = "",
    val name: String = "",
    val phone: String = "",
    val vehicleType: String = VehicleType.MOTORCYCLE.name,
    val plateNumber: String = "",
    val dutyStatus: String = RiderDutyStatus.AVAILABLE.name,
    val activeDeliveriesCount: Long = 0L,
    val totalCompletedDeliveries: Long = 0L,
    val approved: Boolean = true,
    val currentLat: Double = 0.0,
    val currentLng: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedDuty(): RiderDutyStatus = RiderDutyStatus.fromRaw(dutyStatus)
    fun parsedVehicle(): VehicleType = VehicleType.fromRaw(vehicleType)
}

@Keep
@IgnoreExtraProperties
data class CafeCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val displayOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenuProduct(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val name: String = "",
    val description: String = "",
    val priceEtb: Double = 0.0,
    val prepTimeMinutes: Long = 10L,
    val imageKey: String = "coffee",
    val imageBase64: String = "",
    val active: Boolean = true,
    val featured: Boolean = false,
    val ratingAvg: Double = 4.8,
    val ratingCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @DrawableRes
    fun imageDrawableRes(): Int = when (imageKey) {
        "hero" -> R.drawable.img_hero_cafe_1796496072214
        "breakfast" -> R.drawable.img_food_breakfast_1796496072489
        "coffee" -> R.drawable.img_food_coffee_1796496072739
        "sandwich" -> R.drawable.img_food_sandwich_1796496073587
        else -> R.drawable.img_food_coffee_1796496072739
    }
}

@Keep
@IgnoreExtraProperties
data class Promotion(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val discountPercent: Long = 10L,
    val minOrderEtb: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val productId: String = "",
    val productName: String = "",
    val unitPriceEtb: Double = 0.0,
    val quantity: Long = 1L,
    val lineTotalEtb: Double = 0.0,
    val notes: String = ""
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddressLabel: String = "",
    val deliverySubCity: String = "",
    val deliveryStreetDetails: String = "",
    val deliveryLandmark: String = "",
    val items: List<OrderItem> = emptyList(),
    val subtotalEtb: Double = 0.0,
    val deliveryFeeEtb: Double = 0.0,
    val discountEtb: Double = 0.0,
    val promoCode: String = "",
    val totalEtb: Double = 0.0,
    val paymentMethod: String = PaymentMethod.TELEBIRR.name,
    val paymentReference: String = "",
    val paymentStatus: String = PaymentStatus.PENDING_VERIFICATION.name,
    val status: String = OrderStatus.PENDING.name,
    val riderId: String = "",
    val riderName: String = "",
    val riderVehicle: String = "",
    val eligibleRiderUids: List<String> = emptyList(),
    val notes: String = "",
    val reviewed: Boolean = false,
    val cafeLat: Double = 9.005401,
    val cafeLng: Double = 38.763611,
    val deliveryLat: Double = 0.0,
    val deliveryLng: Double = 0.0,
    val riderLat: Double = 0.0,
    val riderLng: Double = 0.0,
    val locationSharedToRider: Boolean = false,
    val customerConfirmedDelivery: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): OrderStatus = OrderStatus.fromRaw(status)
    fun parsedPaymentMethod(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
    fun parsedPaymentStatus(): PaymentStatus = PaymentStatus.fromRaw(paymentStatus)
    fun estimatedDeliveryLabel(): String = when (parsedStatus()) {
        OrderStatus.PENDING -> "Est. 30–40 min"
        OrderStatus.CONFIRMED -> "Est. 25–35 min"
        OrderStatus.PREPARING -> "Est. 18–25 min"
        OrderStatus.READY_FOR_PICKUP -> "Est. 12–18 min"
        OrderStatus.OUT_FOR_DELIVERY -> "Arriving in 8–15 min"
        OrderStatus.DELIVERED -> "Delivered"
        OrderStatus.CANCELLED -> "Cancelled"
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val method: String = PaymentMethod.TELEBIRR.name,
    val transactionRef: String = "",
    val payerAccount: String = "",
    val amountEtb: Double = 0.0,
    val status: String = PaymentStatus.PENDING_VERIFICATION.name,
    val verifiedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedMethod(): PaymentMethod = PaymentMethod.fromRaw(method)
    fun parsedStatus(): PaymentStatus = PaymentStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val orderId: String = "",
    val orderStatus: String = OrderStatus.PENDING.name,
    val targetPortal: String = AppPortal.CUSTOMER.name,
    val eventType: String = "",
    val senderId: String = "",
    val senderRole: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun parsedPortal(): AppPortal =
        AppPortal.entries.firstOrNull { it.name == targetPortal } ?: AppPortal.CUSTOMER
}

data class CartItem(
    val product: MenuProduct,
    val quantity: Int = 1,
    val notes: String = ""
) {
    val lineTotalEtb: Double get() = product.priceEtb * quantity
}

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val categoryName: String = "",
    val priceEtb: Double = 0.0,
    val imageKey: String = "coffee",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- OWNER-ONLY EXECUTIVE MODELS ---

enum class EmployeeRole(val label: String) {
    BARISTA("Barista"),
    CHEF("Chef / Kitchen"),
    WAITER("Waiter / Server"),
    CASHIER("Cashier"),
    CLEANER("Cleaner"),
    MANAGER("Manager"),
    RIDER("Rider"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): EmployeeRole =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ExpenseCategory(val label: String) {
    SUPPLIES("Supplies & Coffee"),
    SALARY("Salaries"),
    RENT("Rent"),
    UTILITIES("Water / Power / Net"),
    MAINTENANCE("Maintenance"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class IncomeSource(val label: String) {
    WALK_IN("Walk-In Sales"),
    CATERING("Catering / Events"),
    WHOLESALE("Wholesale Beans"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): IncomeSource =
            entries.firstOrNull { it.name == raw } ?: WALK_IN
    }
}

@Keep
@IgnoreExtraProperties
data class AdminUserRecord(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val email: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CafeEmployee(
    @DocumentId val id: String = "",
    val name: String = "",
    val role: String = EmployeeRole.BARISTA.name,
    val phone: String = "",
    val monthlySalaryEtb: Double = 0.0,
    val active: Boolean = true,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedRole(): EmployeeRole = EmployeeRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class CafeExpense(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.SUPPLIES.name,
    val amountEtb: Double = 0.0,
    val notes: String = "",
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedCategory(): ExpenseCategory = ExpenseCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class ManualIncomeRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val source: String = IncomeSource.WALK_IN.name,
    val amountEtb: Double = 0.0,
    val notes: String = "",
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedSource(): IncomeSource = IncomeSource.fromRaw(source)
}

