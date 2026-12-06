package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.CafeCategory
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.MenuProduct
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Promotion
import com.example.data.model.Review
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.OrderTimelineStepper
import com.example.ui.components.PaymentBadge
import com.example.ui.components.PaymentMethodIcon
import com.example.ui.components.ProductFoodImage
import com.example.ui.components.formatEtb
import com.example.ui.state.UiState
import com.example.ui.theme.CbeBirrAmber
import com.example.ui.theme.CbePurple
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.TelebirrGreen
import com.example.ui.theme.TerracottaPrimary

@Composable
fun CustomerMenuScreen(
    categoriesState: UiState<List<CafeCategory>>,
    productsState: UiState<List<MenuProduct>>,
    promotionsState: UiState<List<Promotion>>,
    cartItems: List<CartItem>,
    isAdmin: Boolean,
    onSeedMenu: () -> Unit,
    onAddToCart: (MenuProduct, String) -> Unit,
    onUpdateQty: (String, String, Int) -> Unit,
    onOpenCart: () -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedProductForDetail by remember { mutableStateOf<MenuProduct?>(null) }

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val promotions = (promotionsState as? UiState.Success)?.data.orEmpty()

    val filteredProducts = remember(products, searchQuery, selectedCategoryId) {
        products.filter { prod ->
            val matchesCat = selectedCategoryId == null || prod.categoryId == selectedCategoryId
            val matchesSearch = searchQuery.isBlank() ||
                prod.name.contains(searchQuery, ignoreCase = true) ||
                prod.description.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_cafe_1796496072214),
                        contentDescription = "Wudu Cafe Specialty Coffee",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        EspressoDark.copy(alpha = 0.88f),
                                        EspressoDark.copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        val activePromo = promotions.firstOrNull { it.active }
                        Surface(
                            color = SaffronGold,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (activePromo != null) "${activePromo.code} • ${activePromo.discountPercent}% OFF" else "FRESH ETHIOPIAN ROAST",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Wudu Cafe Kitchen",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Order fresh chechebsa, jebena buna & clubs. Pay with Telebirr, CBE, or CBE Birr.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFF3EAE0)
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search buna, chechebsa, sandwiches...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_search_input")
                )
            }

            item {
                Surface(
                    onClick = onOpenAiAssistant,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_wudu_ai_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Wudu AI",
                                tint = SaffronGold
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Ask Wudu Barista AI",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Get combo ideas, prices & Amharic/English help",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Ask",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (categories.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategoryId == null,
                                onClick = { selectedCategoryId = null },
                                label = { Text("All Menu") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TerracottaPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = {
                                    selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                                },
                                label = { Text(cat.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TerracottaPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            when (productsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Coffee,
                            title = "Could not load menu",
                            subtitle = productsState.message
                        )
                    }
                }
                is UiState.Success -> {
                    if (filteredProducts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Coffee,
                                title = if (products.isEmpty()) "Wudu Cafe menu is ready to initialize" else "No matching dishes",
                                subtitle = if (products.isEmpty()) "Ask Admin to publish the menu or load starter dishes now." else "Try clearing your search or category filter.",
                                actionLabel = if (products.isEmpty() && isAdmin) "Load Starter Cafe Menu" else null,
                                onAction = if (products.isEmpty() && isAdmin) onSeedMenu else null
                            )
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { product ->
                            val qtyInCart = cartItems.filter { it.product.id == product.id }.sumOf { it.quantity }
                            MenuProductCard(
                                product = product,
                                qtyInCart = qtyInCart,
                                onOpenDetail = { selectedProductForDetail = product },
                                onAddQuick = { onAddToCart(product, "") },
                                onDecrementQuick = {
                                    val firstNote = cartItems.firstOrNull { it.product.id == product.id }?.notes ?: ""
                                    onUpdateQty(product.id, firstNote, -1)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (cartItems.isNotEmpty()) {
            val totalQty = cartItems.sumOf { it.quantity }
            val subtotal = cartItems.sumOf { it.lineTotalEtb }
            Surface(
                color = EspressoDark,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCart)
                    .testTag("floating_cart_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = TerracottaPrimary,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "$totalQty",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "View Bag & Checkout",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = formatEtb(subtotal),
                        color = SaffronGold,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    selectedProductForDetail?.let { product ->
        ProductDetailSheet(
            product = product,
            onDismiss = { selectedProductForDetail = null },
            onAddToBag = { notes ->
                onAddToCart(product, notes)
                selectedProductForDetail = null
            }
        )
    }
}

@Composable
private fun MenuProductCard(
    product: MenuProduct,
    qtyInCart: Int,
    onOpenDetail: () -> Unit,
    onAddQuick: () -> Unit,
    onDecrementQuick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .testTag("product_card_${product.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductFoodImage(
                imageBase64 = product.imageBase64,
                imageKey = product.imageKey,
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = product.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = SaffronGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${product.ratingAvg}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = formatEtb(product.priceEtb),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${product.prepTimeMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (qtyInCart == 0) {
                        Button(
                            onClick = onAddQuick,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("add_product_${product.id}")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onDecrementQuick,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
                                }
                                Text(
                                    text = "$qtyInCart",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = onAddQuick,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductDetailSheet(
    product: MenuProduct,
    onDismiss: () -> Unit,
    onAddToBag: (String) -> Unit
) {
    var notes by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProductFoodImage(
                imageBase64 = product.imageBase64,
                imageKey = product.imageKey,
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatEtb(product.priceEtb),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = product.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(120) },
                label = { Text("Special preparation note (optional)") },
                placeholder = { Text("e.g., Less sugar, extra cardamom, spicy") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onAddToBag(notes) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_add_detail_button")
            ) {
                Text("Add to Bag • ${formatEtb(product.priceEtb)}")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutBottomSheet(
    cartItems: List<CartItem>,
    promotions: List<Promotion>,
    appliedPromo: Promotion?,
    addresses: List<DeliveryAddress>,
    userProfile: UserProfile?,
    isSubmitting: Boolean,
    onUpdateQty: (String, String, Int) -> Unit,
    onApplyPromo: (String) -> Unit,
    onRemovePromo: () -> Unit,
    onPlaceOrder: (
        customerName: String,
        customerPhone: String,
        addressLabel: String,
        subCity: String,
        streetDetails: String,
        landmark: String,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        payerAccount: String,
        orderNotes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultAddr = addresses.firstOrNull { it.defaultAddress } ?: addresses.firstOrNull()

    var customerName by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
    var customerPhone by remember(defaultAddr, userProfile) {
        mutableStateOf(defaultAddr?.phone?.ifBlank { userProfile?.phone ?: "" } ?: (userProfile?.phone ?: ""))
    }
    var addressLabel by remember(defaultAddr) { mutableStateOf(defaultAddr?.label ?: "Home") }
    var subCity by remember(defaultAddr) { mutableStateOf(defaultAddr?.subCity ?: "Bole") }
    var streetDetails by remember(defaultAddr) { mutableStateOf(defaultAddr?.streetDetails ?: "") }
    var landmark by remember(defaultAddr) { mutableStateOf(defaultAddr?.landmark ?: "") }

    var promoInput by remember { mutableStateOf("") }
    var selectedPayment by remember { mutableStateOf(PaymentMethod.TELEBIRR) }
    var payerAccount by remember(customerPhone) { mutableStateOf(customerPhone) }
    var paymentRef by remember { mutableStateOf("") }
    var orderNotes by remember { mutableStateOf("") }

    val subtotal = cartItems.sumOf { it.lineTotalEtb }
    val deliveryFee = 45.0
    val discount = if (appliedPromo != null && subtotal >= appliedPromo.minOrderEtb) {
        (subtotal * appliedPromo.discountPercent) / 100.0
    } else 0.0
    val total = (subtotal + deliveryFee - discount).coerceAtLeast(1.0)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Checkout & Payment",
                style = MaterialTheme.typography.headlineMedium
            )

            // Cart Items
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    cartItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, style = MaterialTheme.typography.titleMedium)
                                if (item.notes.isNotBlank()) {
                                    Text(
                                        text = "Note: ${item.notes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatEtb(item.lineTotalEtb),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onUpdateQty(item.product.id, item.notes, -1) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
                                }
                                Text("${item.quantity}", fontWeight = FontWeight.Bold)
                                IconButton(
                                    onClick = { onUpdateQty(item.product.id, item.notes, 1) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase")
                                }
                            }
                        }
                    }
                }
            }

            // Promo Code
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promoInput,
                    onValueChange = { promoInput = it.uppercase() },
                    label = { Text("Promo Code (e.g. WUDU10)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                if (appliedPromo != null) {
                    OutlinedButton(onClick = onRemovePromo) {
                        Text("Remove")
                    }
                } else {
                    Button(
                        onClick = { onApplyPromo(promoInput) },
                        enabled = promoInput.isNotBlank()
                    ) {
                        Text("Apply")
                    }
                }
            }

            // Delivery Details
            Text("Delivery Address", style = MaterialTheme.typography.titleMedium)
            if (addresses.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(addresses, key = { it.id }) { addr ->
                        FilterChip(
                            selected = streetDetails == addr.streetDetails && subCity == addr.subCity,
                            onClick = {
                                addressLabel = addr.label
                                subCity = addr.subCity
                                streetDetails = addr.streetDetails
                                landmark = addr.landmark
                                customerPhone = addr.phone
                            },
                            label = { Text("${addr.label} (${addr.subCity})") }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Phone *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subCity,
                    onValueChange = { subCity = it },
                    label = { Text("Sub-City *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = addressLabel,
                    onValueChange = { addressLabel = it },
                    label = { Text("Label") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.8f)
                )
            }
            OutlinedTextField(
                value = streetDetails,
                onValueChange = { streetDetails = it },
                label = { Text("Street / Building / Apartment *") },
                placeholder = { Text("e.g., Cameroon St, Atlas Bldg 3rd Floor") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_street_input")
            )
            OutlinedTextField(
                value = landmark,
                onValueChange = { landmark = it },
                label = { Text("Nearby Landmark (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Payment Method Selection (Telebirr, CBE, CBE Birr)
            Text("Ethiopian Payment Method", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    val selected = selectedPayment == method
                    val accent = when (method) {
                        PaymentMethod.TELEBIRR -> TelebirrGreen
                        PaymentMethod.CBE -> CbePurple
                        PaymentMethod.CBE_BIRR -> CbeBirrAmber
                    }
                    Surface(
                        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedPayment = method }
                            .testTag("payment_method_${method.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = PaymentMethodIcon(method),
                                contentDescription = method.displayName,
                                tint = accent
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = method.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${selectedPayment.accountTitle}: ${selectedPayment.accountNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = selectedPayment.instructions,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            OutlinedTextField(
                value = payerAccount,
                onValueChange = { payerAccount = it },
                label = { Text("Your ${selectedPayment.displayName} Phone / Account *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = paymentRef,
                onValueChange = { paymentRef = it },
                label = { Text("Transaction Reference ID *") },
                placeholder = { Text("e.g., TB9048213 or FT24109...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_payment_ref_input")
            )
            OutlinedTextField(
                value = orderNotes,
                onValueChange = { orderNotes = it.take(300) },
                label = { Text("Order / Rider Instructions (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Price Breakdown
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SummaryRow("Subtotal", formatEtb(subtotal))
                    SummaryRow("Delivery Fee", formatEtb(deliveryFee))
                    if (discount > 0.0) {
                        SummaryRow("Discount (${appliedPromo?.code})", "-${formatEtb(discount)}", SageSuccess)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SummaryRow("Total to Pay", formatEtb(total), MaterialTheme.colorScheme.primary, bold = true)
                }
            }

            Button(
                onClick = {
                    onPlaceOrder(
                        customerName,
                        customerPhone,
                        addressLabel,
                        subCity,
                        streetDetails,
                        landmark,
                        selectedPayment,
                        paymentRef,
                        payerAccount,
                        orderNotes
                    )
                },
                enabled = !isSubmitting &&
                    customerPhone.isNotBlank() &&
                    streetDetails.isNotBlank() &&
                    paymentRef.trim().length >= 3 &&
                    payerAccount.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("place_order_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Text("Place Order • ${formatEtb(total)}", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
fun CustomerOrdersScreen(
    ordersState: UiState<List<Order>>,
    isSubmitting: Boolean,
    onCancelOrder: (Order) -> Unit,
    onSubmitReview: (Order, Int, String, () -> Unit) -> Unit
) {
    var orderToReview by remember { mutableStateOf<Order?>(null) }

    when (ordersState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(Icons.Rounded.ReceiptLong, "Could not load orders", ordersState.message)
            }
        }
        is UiState.Success -> {
            val orders = ordersState.data
            if (orders.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "No orders placed yet",
                        subtitle = "Choose your favorite Ethiopian coffee or dish from the Menu to place a live order."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text(
                            text = "Live Order Tracking",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Updates sync automatically from Wudu Cafe Admin & Riders",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(orders, key = { it.id }) { order ->
                        CustomerOrderCard(
                            order = order,
                            onCancel = { onCancelOrder(order) },
                            onReviewClick = { orderToReview = order }
                        )
                    }
                }
            }
        }
    }

    orderToReview?.let { targetOrder ->
        ReviewOrderDialog(
            order = targetOrder,
            isSubmitting = isSubmitting,
            onDismiss = { orderToReview = null },
            onSubmit = { rating, comment ->
                onSubmitReview(targetOrder, rating, comment) { orderToReview = null }
            }
        )
    }
}

@Composable
private fun CustomerOrderCard(
    order: Order,
    onCancel: () -> Unit,
    onReviewClick: () -> Unit
) {
    val status = order.parsedStatus()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = order.orderNumber,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${order.deliveryAddressLabel} • ${order.deliverySubCity}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusBadge(status = status)
            }

            OrderTimelineStepper(status = status)

            PaymentBadge(
                method = order.parsedPaymentMethod(),
                status = order.parsedPaymentStatus()
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                order.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${item.quantity}x ${item.productName}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = formatEtb(item.lineTotalEtb),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (order.riderName.isNotBlank()) {
                Surface(
                    color = RiderTeal.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeliveryDining,
                            contentDescription = null,
                            tint = RiderTeal
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Rider: ${order.riderName} (${order.riderVehicle})",
                            style = MaterialTheme.typography.labelLarge,
                            color = RiderTeal
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total: ${formatEtb(order.totalEtb)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status == OrderStatus.PENDING) {
                        OutlinedButton(
                            onClick = onCancel,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Cancel")
                        }
                    }
                    if (status == OrderStatus.DELIVERED && !order.reviewed) {
                        Button(onClick = onReviewClick) {
                            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Rate Order")
                        }
                    }
                    if (order.reviewed) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = SageSuccess, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reviewed", color = SageSuccess, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewOrderDialog(
    order: Order,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate ${order.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("How was your coffee, food, and delivery speed?")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= rating) SaffronGold else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(400) },
                    label = { Text("Your review") },
                    placeholder = { Text("Fresh buna and quick delivery!") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(rating, comment) },
                enabled = !isSubmitting && comment.isNotBlank()
            ) {
                Text("Submit Review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CustomerAccountScreen(
    userProfile: UserProfile?,
    addressesState: UiState<List<DeliveryAddress>>,
    notificationsState: UiState<List<AppNotification>>,
    reviewsState: UiState<List<Review>>,
    isSubmitting: Boolean,
    onSaveAddress: (String, String, String, String, String, Boolean, () -> Unit) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onMarkNotificationRead: (AppNotification) -> Unit,
    onOpenPortalSwitcher: () -> Unit,
    onSignOut: () -> Unit
) {
    var showAddAddressDialog by remember { mutableStateOf(false) }
    var editName by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
    var editPhone by remember(userProfile) { mutableStateOf(userProfile?.phone ?: "") }

    val addresses = (addressesState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
        .filter { it.parsedPortal() == com.example.data.model.AppPortal.CUSTOMER }
    val reviews = (reviewsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                color = EspressoDark,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = userProfile?.displayName?.ifBlank { "Wudu Guest" } ?: "Wudu Guest",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = userProfile?.email ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5B8)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenPortalSwitcher,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("switch_portal_button")
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Switch Portal (Admin/Rider)")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }

        // Contact Update
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Profile & Phone", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editPhone,
                            onValueChange = { editPhone = it },
                            label = { Text("Phone") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = { onUpdateProfile(editName, editPhone) },
                        enabled = editName.isNotBlank()
                    ) {
                        Text("Save Contact Info")
                    }
                }
            }
        }

        // Delivery Addresses
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Saved Delivery Addresses", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { showAddAddressDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Address")
                }
            }
        }
        if (addresses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.LocationOn,
                    title = "No saved addresses",
                    subtitle = "Save Home or Office in Addis Ababa for faster checkout.",
                    actionLabel = "Add Delivery Address",
                    onAction = { showAddAddressDialog = true }
                )
            }
        } else {
            items(addresses, key = { it.id }) { addr ->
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
                            Text("${addr.label} • ${addr.subCity}", style = MaterialTheme.typography.titleMedium)
                            Text(addr.streetDetails, style = MaterialTheme.typography.bodyMedium)
                            if (addr.landmark.isNotBlank()) {
                                Text("Landmark: ${addr.landmark}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(addr.phone, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteAddress(addr.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete address", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Notifications
        item {
            Text("Live Order Notifications", style = MaterialTheme.typography.titleLarge)
        }
        if (notifications.isEmpty()) {
            item {
                Text("Order status alerts from Admin & Riders appear here.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(notifications.take(8), key = { it.id }) { notif ->
                Surface(
                    color = if (notif.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (!notif.read) onMarkNotificationRead(notif) }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = if (notif.read) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(notif.title, style = MaterialTheme.typography.titleMedium)
                            Text(notif.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Community Reviews
        if (reviews.isNotEmpty()) {
            item {
                Text("Recent Customer Reviews", style = MaterialTheme.typography.titleLarge)
            }
            items(reviews.take(5), key = { it.id }) { rev ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(rev.customerName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Row {
                                repeat(rev.rating.toInt().coerceIn(1, 5)) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }

    if (showAddAddressDialog) {
        AddAddressDialog(
            defaultPhone = userProfile?.phone ?: "",
            isSubmitting = isSubmitting,
            onDismiss = { showAddAddressDialog = false },
            onSave = { label, subCity, street, landmark, phone ->
                onSaveAddress(label, subCity, street, landmark, phone, addresses.isEmpty()) {
                    showAddAddressDialog = false
                }
            }
        )
    }
}

@Composable
private fun AddAddressDialog(
    defaultPhone: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var label by remember { mutableStateOf("Home") }
    var subCity by remember { mutableStateOf("Bole") }
    var street by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(defaultPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Delivery Address") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home / Office)") }, singleLine = true)
                OutlinedTextField(value = subCity, onValueChange = { subCity = it }, label = { Text("Sub-City") }, singleLine = true)
                OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street / Building *") }, singleLine = true)
                OutlinedTextField(value = landmark, onValueChange = { landmark = it }, label = { Text("Landmark") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(label, subCity, street, landmark, phone) },
                enabled = !isSubmitting && label.isNotBlank() && subCity.isNotBlank() && street.isNotBlank() && phone.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
