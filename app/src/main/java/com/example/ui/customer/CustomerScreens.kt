package com.example.ui.customer

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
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
import com.example.data.model.WishlistItem
import com.example.ui.auth.BiometricAvailability
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InteractiveDeliveryMapCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.OrderTimelineStepper
import com.example.ui.components.PaymentBadge
import com.example.ui.components.PaymentMethodIcon
import com.example.ui.components.ProductFoodImage
import com.example.ui.components.fetchCurrentDeviceLocation
import com.example.ui.components.formatEtb
import com.example.ui.components.guessSubCityCoords
import com.example.ui.components.hasLocationPermission
import com.example.ui.state.UiState
import com.example.ui.theme.CbeBirrAmber
import com.example.ui.theme.CbePurple
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.TelebirrGreen
import com.example.ui.theme.TerracottaPrimary
import kotlin.math.roundToInt

@Composable
fun CustomerMenuScreen(
    categoriesState: UiState<List<CafeCategory>>,
    productsState: UiState<List<MenuProduct>>,
    promotionsState: UiState<List<Promotion>>,
    cartItems: List<CartItem>,
    wishlistIds: Set<String>,
    isAdmin: Boolean,
    onSeedMenu: () -> Unit,
    onAddToCart: (MenuProduct, String, Int) -> Unit,
    onBuyNow: (MenuProduct, Int, String) -> Unit,
    onToggleWishlist: (MenuProduct, Boolean) -> Unit,
    onUpdateQty: (String, String, Int) -> Unit,
    onOpenCart: () -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var selectedProductForDetail by remember { mutableStateOf<MenuProduct?>(null) }

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val promotions = (promotionsState as? UiState.Success)?.data.orEmpty()
    val featuredProducts = remember(products) {
        products.filter { it.featured || it.ratingAvg >= 4.8 }.take(6)
    }

    val filteredProducts = remember(products, searchQuery, selectedCategoryId, showFavoritesOnly, wishlistIds) {
        products.filter { prod ->
            val matchesFav = !showFavoritesOnly || prod.id in wishlistIds
            val matchesCat = selectedCategoryId == null || prod.categoryId == selectedCategoryId
            val matchesSearch = searchQuery.isBlank() ||
                prod.name.contains(searchQuery, ignoreCase = true) ||
                prod.description.contains(searchQuery, ignoreCase = true) ||
                prod.categoryName.contains(searchQuery, ignoreCase = true)
            matchesFav && matchesCat && matchesSearch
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
                        .heightIn(min = 190.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_cafe_1796496072214),
                        contentDescription = "Wudu Cafe Specialty Coffee",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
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
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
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
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    placeholder = { Text("Search buna, chechebsa, clubs, juice...") },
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
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Buna", "Chechebsa", "Chicken", "Mango", "Croissant")) { suggestion ->
                        Surface(
                            onClick = {
                                searchQuery = if (searchQuery.equals(suggestion, ignoreCase = true)) "" else suggestion
                            },
                            color = if (searchQuery.equals(suggestion, ignoreCase = true)) {
                                TerracottaPrimary.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (searchQuery.equals(suggestion, ignoreCase = true)) TerracottaPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (promotions.any { it.active }) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(promotions.filter { it.active }, key = { "promo_${it.id}" }) { promo ->
                            Surface(
                                color = SaffronGold.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(18.dp))
                                    Column {
                                        Text(
                                            text = "${promo.code} • ${promo.discountPercent}% OFF",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${promo.title} (Min ${formatEtb(promo.minOrderEtb)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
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

            if (featuredProducts.isNotEmpty() && searchQuery.isBlank() && selectedCategoryId == null && !showFavoritesOnly) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Best Sellers & Top Rated",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = "Popular picks",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(featuredProducts, key = { "feat_${it.id}" }) { feat ->
                                FeaturedShowcaseCard(
                                    product = feat,
                                    isWishlisted = feat.id in wishlistIds,
                                    onToggleWishlist = { onToggleWishlist(feat, feat.id in wishlistIds) },
                                    onOpenDetail = { selectedProductForDetail = feat },
                                    onAddQuick = { onAddToCart(feat, "", 1) }
                                )
                            }
                        }
                    }
                }
            }

            if (categories.isNotEmpty() || wishlistIds.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategoryId == null && !showFavoritesOnly,
                                onClick = {
                                    selectedCategoryId = null
                                    showFavoritesOnly = false
                                },
                                label = { Text("All Menu") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TerracottaPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = showFavoritesOnly,
                                onClick = { showFavoritesOnly = !showFavoritesOnly },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (showFavoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Favorites (${wishlistIds.size})") },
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
                                icon = if (showFavoritesOnly) Icons.Rounded.FavoriteBorder else Icons.Rounded.Coffee,
                                title = when {
                                    showFavoritesOnly -> "No saved favorites yet"
                                    products.isEmpty() -> "Wudu Cafe menu is ready to initialize"
                                    else -> "No matching dishes"
                                },
                                subtitle = when {
                                    showFavoritesOnly -> "Tap the heart icon on any food item to save it to your Wishlist."
                                    products.isEmpty() -> "Ask Admin to publish the menu or load starter dishes now."
                                    else -> "Try clearing your search or category filter."
                                },
                                actionLabel = if (products.isEmpty() && isAdmin) "Load Starter Cafe Menu" else null,
                                onAction = if (products.isEmpty() && isAdmin) onSeedMenu else null
                            )
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { product ->
                            val qtyInCart = cartItems.filter { it.product.id == product.id }.sumOf { it.quantity }
                            val saved = product.id in wishlistIds
                            MenuProductCard(
                                product = product,
                                qtyInCart = qtyInCart,
                                isWishlisted = saved,
                                onToggleWishlist = { onToggleWishlist(product, saved) },
                                onOpenDetail = { selectedProductForDetail = product },
                                onAddQuick = { onAddToCart(product, "", 1) },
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Surface(
                            color = TerracottaPrimary,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "$totalQty",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "View Bag & Checkout",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatEtb(subtotal),
                        color = SaffronGold,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }

    selectedProductForDetail?.let { product ->
        val isSaved = product.id in wishlistIds
        ProductDetailSheet(
            product = product,
            isWishlisted = isSaved,
            onToggleWishlist = { onToggleWishlist(product, isSaved) },
            onDismiss = { selectedProductForDetail = null },
            onAddToBag = { qty, notes ->
                onAddToCart(product, notes, qty)
                selectedProductForDetail = null
            },
            onBuyNow = { qty, notes ->
                selectedProductForDetail = null
                onBuyNow(product, qty, notes)
            }
        )
    }
}

@Composable
private fun FeaturedShowcaseCard(
    product: MenuProduct,
    isWishlisted: Boolean,
    onToggleWishlist: () -> Unit,
    onOpenDetail: () -> Unit,
    onAddQuick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier
            .width(172.dp)
            .clickable(onClick = onOpenDetail)
            .testTag("featured_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                ProductFoodImage(
                    imageBase64 = product.imageBase64,
                    imageKey = product.imageKey,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = SaffronGold,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "Top Pick",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Save to wishlist",
                        tint = if (isWishlisted) TerracottaPrimary else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(13.dp))
                Text("${product.ratingAvg} (${product.ratingCount})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatEtb(product.priceEtb),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    onClick = onAddQuick,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add ${product.name}",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(6.dp).size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MenuProductCard(
    product: MenuProduct,
    qtyInCart: Int,
    isWishlisted: Boolean,
    onToggleWishlist: () -> Unit,
    onOpenDetail: () -> Unit,
    onAddQuick: () -> Unit,
    onDecrementQuick: () -> Unit
) {
    val fontScale = LocalConfiguration.current.fontScale
    val thumbSize = if (fontScale >= 1.3f) 92.dp else 104.dp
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
            Box(
                modifier = Modifier
                    .size(thumbSize)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                ProductFoodImage(
                    imageBase64 = product.imageBase64,
                    imageKey = product.imageKey,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(28.dp)
                        .clickable(onClick = onToggleWishlist)
                        .testTag("wishlist_toggle_${product.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isWishlisted) "Remove from wishlist" else "Save to wishlist",
                            tint = if (isWishlisted) TerracottaPrimary else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = product.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = SaffronGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${product.ratingAvg} (${product.ratingCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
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
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                        Text(
                            text = formatEtb(product.priceEtb),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = SageSuccess,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "Fresh • ${product.prepTimeMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = SageSuccess,
                                maxLines = 1,
                                softWrap = false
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
                            Text("Add", maxLines = 1, softWrap = false)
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
    isWishlisted: Boolean,
    onToggleWishlist: () -> Unit,
    onDismiss: () -> Unit,
    onAddToBag: (Int, String) -> Unit,
    onBuyNow: (Int, String) -> Unit
) {
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    var selectedOption by remember(product.id) { mutableStateOf("Regular") }
    var customNotes by remember(product.id) { mutableStateOf("") }
    val options = listOf("Regular", "Extra Hot / Fresh", "Less Sugar", "Extra Spice / Honey")
    val combinedNotes = buildString {
        if (selectedOption != "Regular") append(selectedOption)
        if (customNotes.isNotBlank()) {
            if (isNotEmpty()) append(" • ")
            append(customNotes.trim())
        }
    }.take(120)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                ProductFoodImage(
                    imageBase64 = product.imageBase64,
                    imageKey = product.imageKey,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = if (product.active) SageSuccess else MaterialTheme.colorScheme.error,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (product.active) "Available • ${product.prepTimeMinutes} min" else "Unavailable",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    onClick = onToggleWishlist,
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isWishlisted) "Remove from wishlist" else "Add to wishlist",
                            tint = if (isWishlisted) TerracottaPrimary else Color.White
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = product.categoryName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(15.dp))
                        Text(
                            text = "${product.ratingAvg} (${product.ratingCount} ratings)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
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

            Text("Customize Preparation", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(options) { opt ->
                    FilterChip(
                        selected = selectedOption == opt,
                        onClick = { selectedOption = opt },
                        label = { Text(opt) }
                    )
                }
            }

            OutlinedTextField(
                value = customNotes,
                onValueChange = { customNotes = it.take(80) },
                label = { Text("Special preparation note (optional)") },
                placeholder = { Text("e.g., No onion, separate sauce") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Quantity Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Quantity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (quantity > 1) quantity-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = "$quantity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(onClick = { if (quantity < 20) quantity++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                        }
                    }
                }
            }

            val lineTotal = product.priceEtb * quantity
            val stackDetailButtons = LocalConfiguration.current.fontScale >= 1.15f
            if (stackDetailButtons) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAddToBag(quantity, combinedNotes) },
                        enabled = product.active,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("confirm_add_detail_button")
                    ) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Cart", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { onBuyNow(quantity, combinedNotes) },
                        enabled = product.active,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("buy_now_detail_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Buy Now • ${formatEtb(lineTotal)}", maxLines = 1, softWrap = false)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAddToBag(quantity, combinedNotes) },
                        enabled = product.active,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("confirm_add_detail_button")
                    ) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Cart", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { onBuyNow(quantity, combinedNotes) },
                        enabled = product.active,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("buy_now_detail_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Buy Now • ${formatEtb(lineTotal)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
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
        deliveryLat: Double,
        deliveryLng: Double,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        payerAccount: String,
        orderNotes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val defaultAddr = addresses.firstOrNull { it.defaultAddress } ?: addresses.firstOrNull()

    var customerName by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
    var customerPhone by remember(defaultAddr, userProfile) {
        mutableStateOf(defaultAddr?.phone?.ifBlank { userProfile?.phone ?: "" } ?: (userProfile?.phone ?: ""))
    }
    var addressLabel by remember(defaultAddr) { mutableStateOf(defaultAddr?.label ?: "Home") }
    var subCity by remember(defaultAddr) { mutableStateOf(defaultAddr?.subCity ?: "Bole") }
    var streetDetails by remember(defaultAddr) { mutableStateOf(defaultAddr?.streetDetails ?: "") }
    var landmark by remember(defaultAddr) { mutableStateOf(defaultAddr?.landmark ?: "") }

    val initialPin = remember(defaultAddr) {
        if (defaultAddr != null && (defaultAddr.latitude != 0.0 || defaultAddr.longitude != 0.0)) {
            defaultAddr.latitude to defaultAddr.longitude
        } else {
            guessSubCityCoords(defaultAddr?.subCity ?: "Bole")
        }
    }
    var deliveryLat by remember(defaultAddr) { mutableStateOf(initialPin.first) }
    var deliveryLng by remember(defaultAddr) { mutableStateOf(initialPin.second) }
    var gpsStatusMsg by remember { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentDeviceLocation(
                context = context,
                onSuccess = { lat, lng ->
                    deliveryLat = lat
                    deliveryLng = lng
                    gpsStatusMsg = "GPS delivery pin locked!"
                },
                onError = { err -> gpsStatusMsg = err }
            )
        } else {
            gpsStatusMsg = "Location permission denied. Tap the map to pin manually."
        }
    }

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
                        Text("Remove", maxLines = 1, softWrap = false)
                    }
                } else {
                    Button(
                        onClick = { onApplyPromo(promoInput) },
                        enabled = promoInput.isNotBlank()
                    ) {
                        Text("Apply", maxLines = 1, softWrap = false)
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
                                if (addr.latitude != 0.0 || addr.longitude != 0.0) {
                                    deliveryLat = addr.latitude
                                    deliveryLng = addr.longitude
                                } else {
                                    val guessed = guessSubCityCoords(addr.subCity)
                                    deliveryLat = guessed.first
                                    deliveryLng = guessed.second
                                }
                            },
                            label = { Text("${addr.label} (${addr.subCity})") }
                        )
                    }
                }
            }

            val checkoutFontScale = LocalConfiguration.current.fontScale
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackFields = checkoutFontScale >= 1.1f || maxWidth < 400.dp
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (stackFields) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("Phone *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = subCity,
                            onValueChange = { subCity = it },
                            label = { Text("Sub-City *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = addressLabel,
                            onValueChange = { addressLabel = it },
                            label = { Text("Label") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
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
                    }
                }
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

            InteractiveDeliveryMapCard(
                deliveryLat = deliveryLat,
                deliveryLng = deliveryLng,
                destinationLabel = streetDetails.ifBlank { subCity.ifBlank { "Delivery Location" } },
                editable = true,
                onLocationPicked = { lat, lng ->
                    deliveryLat = lat
                    deliveryLng = lng
                    gpsStatusMsg = "Pin placed on delivery map"
                },
                onRequestGps = {
                    if (hasLocationPermission(context)) {
                        fetchCurrentDeviceLocation(
                            context = context,
                            onSuccess = { lat, lng ->
                                deliveryLat = lat
                                deliveryLng = lng
                                gpsStatusMsg = "GPS delivery pin locked!"
                            },
                            onError = { err -> gpsStatusMsg = err }
                        )
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                }
            )
            gpsStatusMsg?.let { msg ->
                Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }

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
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                label = {
                    Text(
                        if (selectedPayment == PaymentMethod.CBE) {
                            "Your CBE Transfer Account"
                        } else {
                            "Your ${selectedPayment.displayName} Phone / Account *"
                        }
                    )
                },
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
                        deliveryLat,
                        deliveryLng,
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
                    .heightIn(min = 54.dp)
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun CustomerOrdersScreen(
    ordersState: UiState<List<Order>>,
    isSubmitting: Boolean,
    onCancelOrder: (Order) -> Unit,
    onConfirmDelivery: (Order) -> Unit,
    onReorder: (Order) -> Unit,
    onSubmitReview: (Order, Int, String, () -> Unit) -> Unit
) {
    var orderToReview by remember { mutableStateOf<Order?>(null) }
    var receiptOrder by remember { mutableStateOf<Order?>(null) }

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
                            onConfirmDelivery = { onConfirmDelivery(order) },
                            onReorder = { onReorder(order) },
                            onViewReceipt = { receiptOrder = order },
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

    receiptOrder?.let { target ->
        DigitalReceiptDialog(order = target, onDismiss = { receiptOrder = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerOrderCard(
    order: Order,
    onCancel: () -> Unit,
    onConfirmDelivery: () -> Unit,
    onReorder: () -> Unit,
    onViewReceipt: () -> Unit,
    onReviewClick: () -> Unit
) {
    val status = order.parsedStatus()
    val effectivePin = remember(order) {
        if (order.deliveryLat != 0.0 || order.deliveryLng != 0.0) {
            order.deliveryLat to order.deliveryLng
        } else {
            guessSubCityCoords(order.deliverySubCity)
        }
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.padding(end = 8.dp).align(Alignment.CenterVertically)) {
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
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OrderStatusBadge(status = status)
                    if (status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
                        Text(
                            text = order.estimatedDeliveryLabel(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            OrderTimelineStepper(status = status)

            if (status in listOf(
                    OrderStatus.CONFIRMED,
                    OrderStatus.PREPARING,
                    OrderStatus.READY_FOR_PICKUP,
                    OrderStatus.OUT_FOR_DELIVERY
                )
            ) {
                InteractiveDeliveryMapCard(
                    deliveryLat = effectivePin.first,
                    deliveryLng = effectivePin.second,
                    riderLat = order.riderLat,
                    riderLng = order.riderLng,
                    cafeLat = order.cafeLat,
                    cafeLng = order.cafeLng,
                    destinationLabel = "${order.deliveryStreetDetails}, ${order.deliverySubCity}",
                    locationVerifiedForRider = order.locationSharedToRider
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PaymentBadge(
                    method = order.parsedPaymentMethod(),
                    status = order.parsedPaymentStatus(),
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                TextButton(
                    onClick = onViewReceipt,
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Receipt", maxLines = 1, softWrap = false)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                order.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${item.quantity}x ${item.productName}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Text(
                            text = formatEtb(item.lineTotalEtb),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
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

            if (status == OrderStatus.OUT_FOR_DELIVERY || (status == OrderStatus.DELIVERED && !order.customerConfirmedDelivery)) {
                Button(
                    onClick = onConfirmDelivery,
                    colors = ButtonDefaults.buttonColors(containerColor = SageSuccess, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("customer_confirm_delivery_${order.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Confirm Received (Dersognal)", fontWeight = FontWeight.Bold)
                }
            } else if (order.customerConfirmedDelivery) {
                Surface(
                    color = SageSuccess.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = SageSuccess, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Delivery Confirmed Received ✓",
                            color = SageSuccess,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Total: ${formatEtb(order.totalEtb)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    if (status == OrderStatus.PENDING) {
                        OutlinedButton(
                            onClick = onCancel,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Cancel", maxLines = 1, softWrap = false)
                        }
                    }
                    if (status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED) {
                        OutlinedButton(onClick = onReorder) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Order Again", maxLines = 1, softWrap = false)
                        }
                    }
                    if (status == OrderStatus.DELIVERED && !order.reviewed) {
                        Button(onClick = onReviewClick) {
                            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Rate", maxLines = 1, softWrap = false)
                        }
                    }
                    if (order.reviewed) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = SageSuccess, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reviewed", color = SageSuccess, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalReceiptDialog(order: Order, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Digital Receipt • ${order.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${order.customerName} (${order.customerPhone})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Address: ${order.deliverySubCity}, ${order.deliveryStreetDetails}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                order.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.quantity}x ${item.productName}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(formatEtb(item.lineTotalEtb), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                HorizontalDivider()
                SummaryRow("Subtotal", formatEtb(order.subtotalEtb))
                SummaryRow("Delivery Fee", formatEtb(order.deliveryFeeEtb))
                if (order.discountEtb > 0) {
                    SummaryRow("Promo (${order.promoCode})", "-${formatEtb(order.discountEtb)}", SageSuccess)
                }
                SummaryRow("Total Paid", formatEtb(order.totalEtb), MaterialTheme.colorScheme.primary, bold = true)
                HorizontalDivider()
                Text(
                    text = "Method: ${order.parsedPaymentMethod().displayName} • Ref: ${order.paymentReference}",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = "Payment Status: ${order.parsedPaymentStatus().label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (order.parsedPaymentStatus().name == "VERIFIED") SageSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerAccountScreen(
    userProfile: UserProfile?,
    addressesState: UiState<List<DeliveryAddress>>,
    wishlistItems: List<WishlistItem>,
    products: List<MenuProduct>,
    notificationsState: UiState<List<AppNotification>>,
    reviewsState: UiState<List<Review>>,
    isSubmitting: Boolean,
    isPortalSwitcherVisible: Boolean = false,
    isAdmin: Boolean = false,
    isRiderUnlocked: Boolean = false,
    biometricEnabled: Boolean = false,
    biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    useSystemFont: Boolean = true,
    onToggleBiometric: (Boolean) -> Unit = {},
    onToggleSystemFont: (Boolean) -> Unit = {},
    onSwitchToRider: () -> Unit = {},
    onConnectGoogleAccount: (() -> Unit)? = null,
    onSaveAddress: (String, String, String, String, String, Boolean, Double, Double, () -> Unit) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onAddToCart: (MenuProduct) -> Unit,
    onRemoveFromWishlist: (MenuProduct) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onMarkNotificationRead: (AppNotification) -> Unit,
    onOpenPortalSwitcher: () -> Unit,
    onSignOut: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val fontScalePercent = (configuration.fontScale * 100f).roundToInt()
    val clipboard = LocalClipboardManager.current

    var showAddAddressDialog by remember { mutableStateOf(false) }
    var editName by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
    var editPhone by remember(userProfile) { mutableStateOf(userProfile?.phone ?: "") }
    var copiedAccountId by remember { mutableStateOf(false) }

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
                    val contactLine = listOfNotNull(
                        userProfile?.phone?.takeIf { it.isNotBlank() },
                        userProfile?.email?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (contactLine.isNotBlank()) {
                        Text(
                            text = contactLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD9C5B8)
                        )
                    }

                    val accountId = userProfile?.userId.orEmpty()
                    if (accountId.isNotBlank() && accountId != "guest") {
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "Account ID",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SaffronGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = accountId,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("customer_account_id_text")
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(accountId))
                                            copiedAccountId = true
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = SaffronGold),
                                        modifier = Modifier.testTag("copy_account_id_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy Account ID",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (copiedAccountId) "Copied" else "Copy ID",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Text(
                                    text = if (accountId.startsWith("local_")) {
                                        "To become a Wudu Cafe Rider, connect a Google account below so Admin can add your Account ID."
                                    } else if (!isRiderUnlocked) {
                                        "Share this Account ID with Wudu Cafe Admin if you want to become a Rider."
                                    } else {
                                        "Your Account ID is approved as a Wudu Cafe Rider."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD9C5B8)
                                )
                                if (accountId.startsWith("local_") && onConnectGoogleAccount != null) {
                                    OutlinedButton(
                                        onClick = onConnectGoogleAccount,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SaffronGold),
                                        border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 44.dp)
                                            .testTag("connect_google_for_rider_button")
                                    ) {
                                        Text("Connect Google Account for Live Rider ID")
                                    }
                                }
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isAdmin && isPortalSwitcherVisible) {
                            Button(
                                onClick = onOpenPortalSwitcher,
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_portal_button")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Switch Portal", maxLines = 1, softWrap = false)
                            }
                        } else if (isRiderUnlocked) {
                            Button(
                                onClick = onSwitchToRider,
                                colors = ButtonDefaults.buttonColors(containerColor = RiderTeal, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_to_rider_portal_button")
                            ) {
                                Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Switch to Rider Portal", maxLines = 1, softWrap = false)
                            }
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("account_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // Security & Display Settings
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Security & Display Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Fingerprint & Face Sign-In", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = when (biometricAvailability) {
                                        BiometricAvailability.AVAILABLE -> "Optional biometric lock & quick unlock"
                                        BiometricAvailability.NONE_ENROLLED -> "Enroll Fingerprint/Face in Phone Settings first"
                                        BiometricAvailability.UNAVAILABLE -> "Biometric hardware unavailable on device"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = onToggleBiometric,
                            enabled = biometricAvailability == BiometricAvailability.AVAILABLE || biometricEnabled,
                            modifier = Modifier.testTag("settings_biometric_switch")
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.FontDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Phone Font Style & Size", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Automatically follows system font & scale ($fontScalePercent%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = useSystemFont,
                            onCheckedChange = onToggleSystemFont,
                            modifier = Modifier.testTag("settings_system_font_switch")
                        )
                    }
                }
            }
        }

        // Saved Wishlist
        item {
            Text("Saved Wishlist (${wishlistItems.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (wishlistItems.isEmpty()) {
            item {
                Text(
                    text = "Tap the heart icon on any dish in the Menu to save your favorites here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(wishlistItems, key = { "wish_${it.productId}" }) { wish ->
                val matchedProduct = products.firstOrNull { it.id == wish.productId }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProductFoodImage(
                            imageBase64 = matchedProduct?.imageBase64 ?: "",
                            imageKey = matchedProduct?.imageKey ?: wish.imageKey,
                            contentDescription = wish.productName,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(wish.productName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${wish.categoryName} • ${formatEtb(matchedProduct?.priceEtb ?: wish.priceEtb)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (matchedProduct != null && matchedProduct.active) {
                            Button(
                                onClick = { onAddToCart(matchedProduct) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Add", maxLines = 1, softWrap = false)
                            }
                        }
                        IconButton(
                            onClick = {
                                val target = matchedProduct ?: MenuProduct(id = wish.productId, name = wish.productName)
                                onRemoveFromWishlist(target)
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from wishlist", tint = MaterialTheme.colorScheme.error)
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
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackProfileFields = configuration.fontScale >= 1.1f || maxWidth < 420.dp
                        if (stackProfileFields) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = editName,
                                    onValueChange = { editName = it },
                                    label = { Text("Name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = editPhone,
                                    onValueChange = { editPhone = it },
                                    label = { Text("Phone") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = editName,
                                    onValueChange = { editName = it },
                                    label = { Text("Name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = editPhone,
                                    onValueChange = { editPhone = it },
                                    label = { Text("Phone") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onUpdateProfile(editName, editPhone) },
                        enabled = editName.isNotBlank()
                    ) {
                        Text("Save Contact Info", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // Delivery Addresses
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Saved Delivery Addresses",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                TextButton(
                    onClick = { showAddAddressDialog = true },
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Address", maxLines = 1, softWrap = false)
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
            onSave = { label, subCity, street, landmark, phone, lat, lng ->
                onSaveAddress(label, subCity, street, landmark, phone, addresses.isEmpty(), lat, lng) {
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
    onSave: (String, String, String, String, String, Double, Double) -> Unit
) {
    val context = LocalContext.current
    var label by remember { mutableStateOf("Home") }
    var subCity by remember { mutableStateOf("Bole") }
    var street by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(defaultPhone) }
    val defaultCoords = remember { guessSubCityCoords("Bole") }
    var pinLat by remember { mutableStateOf(defaultCoords.first) }
    var pinLng by remember { mutableStateOf(defaultCoords.second) }
    var gpsMsg by remember { mutableStateOf<String?>(null) }

    val locLauncher = rememberLauncherForActivityResult(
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
                    gpsMsg = "GPS location pinned"
                },
                onError = { err -> gpsMsg = err }
            )
        } else {
            gpsMsg = "Location permission denied. Tap the map."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Delivery Address") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home / Office)") }, singleLine = true)
                OutlinedTextField(value = subCity, onValueChange = { subCity = it }, label = { Text("Sub-City") }, singleLine = true)
                OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street / Building *") }, singleLine = true)
                OutlinedTextField(value = landmark, onValueChange = { landmark = it }, label = { Text("Landmark") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, singleLine = true)

                InteractiveDeliveryMapCard(
                    deliveryLat = pinLat,
                    deliveryLng = pinLng,
                    destinationLabel = label,
                    editable = true,
                    onLocationPicked = { lat, lng ->
                        pinLat = lat
                        pinLng = lng
                        gpsMsg = "Custom pin set"
                    },
                    onRequestGps = {
                        if (hasLocationPermission(context)) {
                            fetchCurrentDeviceLocation(
                                context = context,
                                onSuccess = { lat, lng ->
                                    pinLat = lat
                                    pinLng = lng
                                    gpsMsg = "GPS location pinned"
                                },
                                onError = { err -> gpsMsg = err }
                            )
                        } else {
                            locLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                )
                gpsMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(label, subCity, street, landmark, phone, pinLat, pinLng) },
                enabled = !isSubmitting && label.isNotBlank() && subCity.isNotBlank() && street.isNotBlank() && phone.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
