package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MarketplaceOrder
import com.example.data.ProductCategory
import com.example.data.ProductListing
import com.example.data.ShopCategory
import com.example.data.ShopStall
import com.example.ui.components.AmarGramSearchBar
import com.example.ui.components.CategoryPillChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineBadge
import com.example.ui.components.ProductAsyncImage
import com.example.ui.components.copyPhoneToClipboard
import com.example.ui.components.formatPhoneDisplay
import com.example.ui.components.formatTakaBengali
import com.example.ui.components.openPhoneDialer
import com.example.ui.components.openSmsComposer
import com.example.ui.theme.LocalAmarGramColors
import com.example.ui.viewmodel.MarketplaceUiState

@Composable
fun MarketplaceScreen(
    uiState: MarketplaceUiState,
    courierFeeInside: Int,
    initialSelectedProductId: String? = null,
    onClearInitialSelected: () -> Unit = {},
    onSelectCategory: (ProductCategory) -> Unit,
    onSelectShopCategory: (ShopCategory) -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleHideSold: () -> Unit,
    onSaveShop: (String?, String, String, ShopCategory, String, String, String, String, Uri?) -> Unit,
    onDeleteShop: (String) -> Unit,
    onPostProduct: (String, String, Int, String, ProductCategory, String, String, String, String?, String?, Uri?) -> Unit,
    onToggleProductSold: (String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onPlaceOrder: (ProductListing, Int, Boolean, String, String, String, String) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dialerUnavailableMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsUnavailableMsg = stringResource(R.string.msg_sms_unavailable)
    val copiedMsg = stringResource(R.string.msg_number_copied)

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Products, 1=Shops, 2=Orders
    var activeShopId by remember { mutableStateOf<String?>(null) }
    var showPostSheet by remember { mutableStateOf(false) }
    var postTargetShop by remember { mutableStateOf<ShopStall?>(null) }
    var showShopSheet by remember { mutableStateOf(false) }
    var editingShop by remember { mutableStateOf<ShopStall?>(null) }
    var selectedProduct by remember { mutableStateOf<ProductListing?>(null) }
    var orderProduct by remember { mutableStateOf<ProductListing?>(null) }
    var pendingDeleteProduct by remember { mutableStateOf<ProductListing?>(null) }
    var pendingDeleteShop by remember { mutableStateOf<ShopStall?>(null) }

    LaunchedEffect(initialSelectedProductId, uiState.allListings) {
        val targetId = initialSelectedProductId
        if (targetId != null && selectedProduct == null) {
            uiState.allListings.firstOrNull { it.id == targetId }?.let { selectedProduct = it }
        }
    }

    val activeShop = activeShopId?.let { id -> uiState.allShops.firstOrNull { it.id == id } }
    if (activeShop != null) {
        BackHandler { activeShopId = null }
        ShopStorefrontView(
            shop = activeShop,
            products = uiState.allListings.filter { it.shopId == activeShop.id },
            onBack = { activeShopId = null },
            onEditShop = {
                editingShop = activeShop
                showShopSheet = true
            },
            onDeleteShop = { pendingDeleteShop = activeShop },
            onAddProductToShop = {
                postTargetShop = activeShop
                showPostSheet = true
            },
            onOpenProduct = { selectedProduct = it },
            onCallShop = { openPhoneDialer(context, activeShop.phoneNumber) { onShowMessage(dialerUnavailableMsg) } },
            onSmsShop = {
                openSmsComposer(context, activeShop.phoneNumber, "আসসালামু আলাইকুম, 'আমার ইউনিয়ন' অ্যাপে আপনার \"${activeShop.name}\" দোকানটি দেখে যোগাযোগ করছি।") {
                    onShowMessage(smsUnavailableMsg)
                }
            },
        )
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().widthIn(max = 960.dp).align(Alignment.TopCenter),
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    val tabs = listOf("সব পণ্য", "দোকান/স্টল", "অর্ডার (${uiState.orders.size})")
                    tabs.forEachIndexed { index, label ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.testTag("market_tab_$index"),
                        )
                    }
                }

                when (selectedTab) {
                    0 -> ProductsTabContent(
                        uiState = uiState,
                        onSelectCategory = onSelectCategory,
                        onQueryChange = onQueryChange,
                        onToggleHideSold = onToggleHideSold,
                        onOpenProduct = { selectedProduct = it },
                        onOpenShops = { selectedTab = 1 },
                        onQuickCall = { openPhoneDialer(context, it) { onShowMessage(dialerUnavailableMsg) } },
                    )
                    1 -> ShopsTabContent(
                        uiState = uiState,
                        onSelectShopCategory = onSelectShopCategory,
                        onQueryChange = onQueryChange,
                        onOpenShop = { activeShopId = it.id },
                        onCallShop = { openPhoneDialer(context, it) { onShowMessage(dialerUnavailableMsg) } },
                    )
                    2 -> OrdersTabContent(
                        orders = uiState.orders,
                        onCallSeller = { openPhoneDialer(context, it) { onShowMessage(dialerUnavailableMsg) } },
                        onDeleteOrder = onDeleteOrder,
                    )
                }
            }

            if (selectedTab != 2) {
                ExtendedFloatingActionButton(
                    onClick = {
                        if (selectedTab == 1) {
                            editingShop = null
                            showShopSheet = true
                        } else {
                            postTargetShop = null
                            showPostSheet = true
                        }
                    },
                    icon = { Icon(if (selectedTab == 1) Icons.Outlined.Storefront else Icons.Filled.Add, contentDescription = null) },
                    text = { Text(if (selectedTab == 1) "স্টল খুলুন" else "পণ্য পোস্ট") },
                    containerColor = if (selectedTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp),
                )
            }
        }
    }

    selectedProduct?.let { current ->
        val latest = uiState.allListings.firstOrNull { it.id == current.id } ?: current
        ProductDetailBottomSheet(
            product = latest,
            onDismiss = { selectedProduct = null; onClearInitialSelected() },
            onOrderClick = {
                selectedProduct = null
                onClearInitialSelected()
                orderProduct = latest
            },
            onCallSeller = { openPhoneDialer(context, latest.sellerPhone) { onShowMessage(dialerUnavailableMsg) } },
            onSmsSeller = {
                openSmsComposer(context, latest.sellerPhone, "আসসালামু আলাইকুম, 'আমার ইউনিয়ন' মার্কেটে \"${latest.title}\" (${formatTakaBengali(latest.priceTaka)}) দেখে যোগাযোগ করছি।") {
                    onShowMessage(smsUnavailableMsg)
                }
            },
            onCopyNumber = {
                copyPhoneToClipboard(context, latest.sellerName, latest.sellerPhone)
                onShowMessage("$copiedMsg: ${formatPhoneDisplay(latest.sellerPhone)}")
            },
            onOpenShop = { sId ->
                selectedTab = 1
                activeShopId = sId
            },
            onToggleSold = { onToggleProductSold(latest.id) },
            onDeleteRequest = {
                selectedProduct = null
                onClearInitialSelected()
                pendingDeleteProduct = latest
            },
        )
    }

    orderProduct?.let { prod ->
        OrderProductSheet(
            product = prod,
            courierFeeInside = courierFeeInside,
            onDismiss = { orderProduct = null },
            onConfirmOrder = { qty, useCourier, buyerName, buyerPhone, address, note ->
                onPlaceOrder(prod, qty, useCourier, buyerName, buyerPhone, address, note)
                orderProduct = null
                selectedTab = 2
            },
        )
    }

    if (showPostSheet) {
        PostProductBottomSheet(
            targetShop = postTargetShop,
            onDismiss = { showPostSheet = false },
            onSubmit = { title, desc, price, unit, cat, seller, phone, loc, shopId, shopName, uri ->
                onPostProduct(title, desc, price, unit, cat, seller, phone, loc, shopId, shopName, uri)
                showPostSheet = false
            },
        )
    }

    if (showShopSheet) {
        CreateEditShopSheet(
            initialShop = editingShop,
            onDismiss = { showShopSheet = false },
            onSave = { id, name, owner, cat, loc, phone, desc, hours, uri ->
                onSaveShop(id, name, owner, cat, loc, phone, desc, hours, uri)
                showShopSheet = false
            },
        )
    }

    pendingDeleteProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProduct = null },
            title = { Text("পণ্যটি মুছে ফেলবেন?") },
            text = { Text("“${target.title}” মার্কেটপ্লেস তালিকা থেকে মুছে ফেলা হবে।") },
            confirmButton = {
                TextButton(
                    onClick = { onDeleteProduct(target.id); pendingDeleteProduct = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteProduct = null }) { Text("বাতিল") } },
        )
    }

    pendingDeleteShop?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteShop = null },
            title = { Text("দোকানটি মুছে ফেলবেন?") },
            text = { Text("“${target.name}” স্টলটি তালিকা থেকে মুছে যাবে (পণ্যগুলো একক পোস্ট হিসেবে থাকবে)।") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteShop(target.id)
                        if (activeShopId == target.id) activeShopId = null
                        pendingDeleteShop = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteShop = null }) { Text("বাতিল") } },
        )
    }
}

@Composable
private fun ProductsTabContent(
    uiState: MarketplaceUiState,
    onSelectCategory: (ProductCategory) -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleHideSold: () -> Unit,
    onOpenProduct: (ProductListing) -> Unit,
    onOpenShops: () -> Unit,
    onQuickCall: (String) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 165.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                onClick = onOpenShops,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("অনলাইন দোকান/স্টল দেখতে চান?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${uiState.allShops.size}টি স্টল আছে • একক পণ্য বিক্রি বা পুরো দোকান খুলুন", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("দেখুন →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            AmarGramSearchBar(uiState.searchQuery, onQueryChange, "পণ্য, দোকান বা এলাকার নাম খুঁজুন...", "marketplace_search_input")
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductCategory.entries) { category ->
                    CategoryPillChip(category.labelBn, uiState.selectedCategory == category, { onSelectCategory(category) }, selectedContainerColor = MaterialTheme.colorScheme.secondary, selectedContentColor = MaterialTheme.colorScheme.onSecondary)
                }
                item {
                    CategoryPillChip("বিক্রীত লুকান", uiState.hideSold, onToggleHideSold, leadingIcon = Icons.Outlined.VisibilityOff)
                }
            }
        }
        if (uiState.listings.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyStateCard(Icons.Outlined.ShoppingBag, "কোনো পণ্য পাওয়া যায়নি", "অন্য ক্যাটাগরি নির্বাচন করুন বা নতুন পণ্য পোস্ট করুন।")
            }
        } else {
            items(uiState.listings, key = { it.id }) { product ->
                ProductGridCard(product, { onOpenProduct(product) }, { onQuickCall(product.sellerPhone) })
            }
        }
    }
}

@Composable
private fun ShopsTabContent(
    uiState: MarketplaceUiState,
    onSelectShopCategory: (ShopCategory) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenShop: (ShopStall) -> Unit,
    onCallShop: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            AmarGramSearchBar(uiState.searchQuery, onQueryChange, "দোকানের নাম, মালিক বা বাজার খুঁজুন...", "shop_search_input")
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ShopCategory.entries) { cat ->
                    CategoryPillChip(cat.labelBn, uiState.selectedShopCategory == cat, { onSelectShopCategory(cat) })
                }
            }
        }
        if (uiState.shops.isEmpty()) {
            item {
                EmptyStateCard(Icons.Outlined.Storefront, "কোনো দোকান পাওয়া যায়নি", "নিচের ‘স্টল খুলুন’ বাটনে ট্যাপ করে আপনার অনলাইন দোকান সাজান।")
            }
        } else {
            items(uiState.shops, key = { it.id }) { shop ->
                val count = uiState.allListings.count { it.shopId == shop.id }
                ShopCard(shop, count, { onOpenShop(shop) }, { onCallShop(shop.phoneNumber) })
            }
        }
    }
}

@Composable
private fun ShopCard(shop: ShopStall, productCount: Int, onOpen: () -> Unit, onCall: () -> Unit) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        tonalElevation = 1.dp,
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 7.5f).clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))) {
                ProductAsyncImage(shop.localImagePath, shop.fallbackDrawableRes, shop.name, Modifier.fillMaxSize())
                InlineBadge(shop.category.labelBn, Color.Black.copy(alpha = 0.6f), Color.White, Modifier.align(Alignment.TopStart).padding(10.dp))
                InlineBadge("${productCount}টি পণ্য", MaterialTheme.colorScheme.primary, Color.White, Modifier.align(Alignment.TopEnd).padding(10.dp))
            }
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(shop.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(shop.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(shop.ownerName, style = MaterialTheme.typography.labelLarge)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            Text(shop.marketLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onCall) {
                            Icon(Icons.Filled.Call, contentDescription = "দোকানদারকে কল করুন", tint = MaterialTheme.colorScheme.primary)
                        }
                        FilledTonalButton(onClick = onOpen, shape = RoundedCornerShape(12.dp)) { Text("ভিজিট করুন") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopStorefrontView(
    shop: ShopStall,
    products: List<ProductListing>,
    onBack: () -> Unit,
    onEditShop: () -> Unit,
    onDeleteShop: () -> Unit,
    onAddProductToShop: () -> Unit,
    onOpenProduct: (ProductListing) -> Unit,
    onCallShop: () -> Unit,
    onSmsShop: () -> Unit,
) {
    val context = LocalContext.current
    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 165.dp),
            modifier = Modifier.fillMaxSize().widthIn(max = 960.dp).align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                        Text(shop.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = onEditShop) {
                            Icon(Icons.Outlined.Edit, contentDescription = "দোকান সম্পাদনা")
                        }
                        IconButton(onClick = onDeleteShop) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "দোকান মুছুন", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 8f).clip(RoundedCornerShape(20.dp))) {
                        ProductAsyncImage(shop.localImagePath, shop.fallbackDrawableRes, shop.name, Modifier.fillMaxSize())
                        InlineBadge(shop.category.labelBn, MaterialTheme.colorScheme.primary, Color.White, Modifier.align(Alignment.TopStart).padding(12.dp))
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(shop.description, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("মালিক: ${shop.ownerName}", style = MaterialTheme.typography.labelLarge)
                                Text("সময়: ${shop.openHours}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("ঠিকানা: ${shop.marketLocation} • ${formatPhoneDisplay(shop.phoneNumber)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(onClick = onCallShop, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("কল করুন")
                                }
                                FilledTonalButton(onClick = onSmsShop, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                                    Text("মেসেজ পাঠান")
                                }
                            }
                        }
                    }
                    Text("দোকানের পণ্যসমূহ (${products.size}টি)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }

            if (products.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyStateCard(Icons.Outlined.ShoppingBag, "দোকানে এখনও কোনো পণ্য নেই", "নিচের ‘পণ্য যোগ করুন’ বাটন থেকে আপনার দোকানের পণ্য সাজান।")
                }
            } else {
                items(products, key = { it.id }) { product ->
                    ProductGridCard(product, { onOpenProduct(product) }, { openPhoneDialer(context, product.sellerPhone) {} })
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddProductToShop,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("দোকানে পণ্য যোগ") },
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp),
        )
    }
}

@Composable
private fun OrdersTabContent(
    orders: List<MarketplaceOrder>,
    onCallSeller: (String) -> Unit,
    onDeleteOrder: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (orders.isEmpty()) {
            item {
                EmptyStateCard(Icons.Outlined.ShoppingBag, "এখনও কোনো অর্ডার নেই", "যেকোনো পণ্যে ঢুকে ‘অর্ডার করুন’ বাটনে ট্যাপ করলে এখানে দেখাবে।")
            }
        } else {
            items(orders, key = { it.id }) { ord ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            InlineBadge(ord.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            if (ord.useFastCourier) {
                                InlineBadge("ফাস্ট মার্কেট কুরিয়ার", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, icon = Icons.Outlined.LocalShipping)
                            }
                        }
                        Text(ord.productTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        ord.shopName?.let { Text("দোকান: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                        Text("পরিমাণ: ${ord.quantity} • মোট: ${formatTakaBengali(ord.totalTaka)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        Text("ক্রেতা: ${ord.buyerName} (${ord.buyerPhone})\nঠিকানা: ${ord.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalButton(onClick = { onCallSeller(ord.sellerPhone) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("বিক্রেতাকে কল")
                            }
                            IconButton(onClick = { onDeleteOrder(ord.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "অর্ডার মুছুন", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductGridCard(product: ProductListing, onOpenDetail: () -> Unit, onQuickCall: () -> Unit) {
    val extraColors = LocalAmarGramColors.current
    Surface(
        onClick = onOpenDetail,
        modifier = Modifier.fillMaxWidth().testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))) {
                ProductAsyncImage(product.localImagePath, product.fallbackDrawableRes, product.title, Modifier.fillMaxSize())
                InlineBadge(product.category.labelBn, Color.Black.copy(alpha = 0.58f), Color.White, Modifier.align(Alignment.TopStart).padding(8.dp))
                if (product.isSold) {
                    InlineBadge("বিক্রীত", extraColors.soldBadgeBg, extraColors.soldBadgeText, Modifier.align(Alignment.TopEnd).padding(8.dp))
                } else if (product.shopId != null) {
                    InlineBadge("দোকান", MaterialTheme.colorScheme.primary, Color.White, Modifier.align(Alignment.TopEnd).padding(8.dp))
                }
            }
            Column(modifier = Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(product.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = formatTakaBengali(product.priceTaka),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (product.isSold) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.secondary,
                        textDecoration = if (product.isSold) TextDecoration.LineThrough else TextDecoration.None,
                    )
                    Text("/ ${product.unit}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(product.shopName ?: product.sellerName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(product.sellerLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onQuickCall) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.Call, contentDescription = "বিক্রেতাকে কল", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(8.dp).size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
