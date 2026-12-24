package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ProductCategory
import com.example.data.ProductListing
import com.example.ui.components.AmarGramSearchBar
import com.example.ui.components.CategoryPillChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineBadge
import com.example.ui.components.ProductAsyncImage
import com.example.ui.components.convertBengaliDigitsToAscii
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
    initialSelectedProductId: String? = null,
    onClearInitialSelected: () -> Unit = {},
    onSelectCategory: (ProductCategory) -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleHideSold: () -> Unit,
    onPostProduct: (
        title: String,
        description: String,
        priceTaka: Int,
        unit: String,
        category: ProductCategory,
        sellerName: String,
        sellerPhone: String,
        sellerLocation: String,
        pickedImageUri: Uri?,
    ) -> Unit,
    onToggleProductSold: (String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dialerUnavailableMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsUnavailableMsg = stringResource(R.string.msg_sms_unavailable)
    val copiedMsg = stringResource(R.string.msg_number_copied)

    var showPostSheet by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<ProductListing?>(null) }
    var pendingDeleteProduct by remember { mutableStateOf<ProductListing?>(null) }

    androidx.compose.runtime.LaunchedEffect(initialSelectedProductId, uiState.listings) {
        val targetId = initialSelectedProductId
        if (targetId != null && selectedProduct == null) {
            uiState.listings.firstOrNull { it.id == targetId }?.let { found ->
                selectedProduct = found
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 165.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                MarketplaceHeaderCard(
                    totalCount = uiState.totalCount,
                    userPostedCount = uiState.userPostedCount,
                    onPostClick = { showPostSheet = true },
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                AmarGramSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onQueryChange,
                    placeholder = "পণ্য, বিক্রেতা বা এলাকার নাম খুঁজুন...",
                    testTag = "marketplace_search_input",
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ProductCategory.entries) { category ->
                        CategoryPillChip(
                            label = category.labelBn,
                            selected = uiState.selectedCategory == category,
                            onClick = { onSelectCategory(category) },
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedContentColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.testTag("market_cat_${category.name.lowercase()}"),
                        )
                    }
                    item {
                        CategoryPillChip(
                            label = "বিক্রীত লুকান",
                            selected = uiState.hideSold,
                            onClick = onToggleHideSold,
                            leadingIcon = Icons.Outlined.VisibilityOff,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }

            if (uiState.listings.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Storefront,
                        title = "কোনো পণ্য পাওয়া যায়নি",
                        subtitle = "অন্য ক্যাটাগরি নির্বাচন করুন অথবা নিচের বাটন থেকে আপনার প্রথম পণ্যটি পোস্ট করুন।",
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            } else {
                items(uiState.listings, key = { it.id }) { product ->
                    ProductGridCard(
                        product = product,
                        onOpenDetail = { selectedProduct = product },
                        onQuickCall = {
                            openPhoneDialer(context, product.sellerPhone) {
                                onShowMessage(dialerUnavailableMsg)
                            }
                        },
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showPostSheet = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("পণ্য পোস্ট করুন") },
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .testTag("post_product_fab"),
        )
    }

    selectedProduct?.let { current ->
        val latest = uiState.listings.firstOrNull { it.id == current.id } ?: current
        ProductDetailBottomSheet(
            product = latest,
            onDismiss = {
                selectedProduct = null
                onClearInitialSelected()
            },
            onCallSeller = {
                openPhoneDialer(context, latest.sellerPhone) {
                    onShowMessage(dialerUnavailableMsg)
                }
            },
            onSmsSeller = {
                val msg = "আসসালামু আলাইকুম, 'আমার গ্রাম' মার্কেটপ্লেসে আপনার \"${latest.title}\" পণ্যটি (${formatTakaBengali(latest.priceTaka)}) দেখে যোগাযোগ করছি।"
                openSmsComposer(context, latest.sellerPhone, msg) {
                    onShowMessage(smsUnavailableMsg)
                }
            },
            onCopyNumber = {
                copyPhoneToClipboard(context, latest.sellerName, latest.sellerPhone)
                onShowMessage("$copiedMsg: ${formatPhoneDisplay(latest.sellerPhone)}")
            },
            onToggleSold = { onToggleProductSold(latest.id) },
            onDeleteRequest = {
                selectedProduct = null
                onClearInitialSelected()
                pendingDeleteProduct = latest
            },
        )
    }

    if (showPostSheet) {
        PostProductBottomSheet(
            onDismiss = { showPostSheet = false },
            onSubmit = { title, desc, price, unit, cat, sellerName, sellerPhone, sellerLoc, uri ->
                onPostProduct(title, desc, price, unit, cat, sellerName, sellerPhone, sellerLoc, uri)
                showPostSheet = false
            },
        )
    }

    pendingDeleteProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProduct = null },
            title = { Text("পণ্যটি মুছে ফেলবেন?") },
            text = { Text("“${target.title}” মার্কেটপ্লেস তালিকা থেকে স্থায়ীভাবে মুছে ফেলা হবে।") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProduct(target.id)
                        pendingDeleteProduct = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProduct = null }) {
                    Text("বাতিল")
                }
            },
        )
    }
}

@Composable
private fun MarketplaceHeaderCard(
    totalCount: Int,
    userPostedCount: Int,
    onPostClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "গ্রামের মার্কেটপ্লেস",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${totalCount}টি পণ্য • আপনার পোস্ট ${userPostedCount}টি (ডিভাইসে সংরক্ষিত)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
            FilledTonalButton(
                onClick = onPostClick,
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = MaterialTheme.colorScheme.secondary,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "+ পোস্ট",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ProductGridCard(
    product: ProductListing,
    onOpenDetail: () -> Unit,
    onQuickCall: () -> Unit,
) {
    val extraColors = LocalAmarGramColors.current

    Surface(
        onClick = onOpenDetail,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
            ) {
                ProductAsyncImage(
                    localImagePath = product.localImagePath,
                    fallbackDrawableRes = product.fallbackDrawableRes,
                    contentDescription = product.title,
                    modifier = Modifier.fillMaxSize(),
                )
                InlineBadge(
                    text = product.category.labelBn,
                    containerColor = Color.Black.copy(alpha = 0.58f),
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                )
                if (product.isSold) {
                    InlineBadge(
                        text = "বিক্রীত",
                        containerColor = extraColors.soldBadgeBg,
                        contentColor = extraColors.soldBadgeText,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    )
                } else if (product.isUserPosted) {
                    InlineBadge(
                        text = "নতুন",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = formatTakaBengali(product.priceTaka),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (product.isSold) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
                        textDecoration = if (product.isSold) TextDecoration.LineThrough else TextDecoration.None,
                    )
                    Text(
                        text = "/ ${product.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.sellerName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = product.sellerLocation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onQuickCall,
                        modifier = Modifier.testTag("call_seller_${product.id}"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "বিক্রেতাকে কল করুন",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductDetailBottomSheet(
    product: ProductListing,
    onDismiss: () -> Unit,
    onCallSeller: () -> Unit,
    onSmsSeller: () -> Unit,
    onCopyNumber: () -> Unit,
    onToggleSold: () -> Unit,
    onDeleteRequest: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(18.dp)),
            ) {
                ProductAsyncImage(
                    localImagePath = product.localImagePath,
                    fallbackDrawableRes = product.fallbackDrawableRes,
                    contentDescription = product.title,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InlineBadge(
                    text = product.category.labelBn,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    icon = Icons.Outlined.Sell,
                )
                InlineBadge(
                    text = if (product.isSold) "বিক্রীত" else "পাওয়া যাচ্ছে",
                    containerColor = if (product.isSold) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (product.isSold) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    icon = Icons.Outlined.CheckCircle,
                )
                Text(
                    text = product.postedLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${formatTakaBengali(product.priceTaka)} / ${product.unit}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Text(
                text = product.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.sellerName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = product.sellerLocation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = formatPhoneDisplay(product.sellerPhone),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onCopyNumber) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_number),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onCallSeller,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_call_seller_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("বিক্রেতাকে কল")
                }
                FilledTonalButton(
                    onClick = onSmsSeller,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_sms_seller_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                ) {
                    Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("মেসেজ পাঠান")
                }
            }

            if (product.isUserPosted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onToggleSold,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(if (product.isSold) "বিক্রির জন্য খুলুন" else "বিক্রীত চিহ্নিত করুন")
                    }
                    OutlinedButton(
                        onClick = onDeleteRequest,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "পণ্য মুছে ফেলুন",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostProductBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        description: String,
        priceTaka: Int,
        unit: String,
        category: ProductCategory,
        sellerName: String,
        sellerPhone: String,
        sellerLocation: String,
        pickedImageUri: Uri?,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("কেজি") }
    var category by remember { mutableStateOf(ProductCategory.PRODUCE) }
    var sellerName by remember { mutableStateOf("") }
    var sellerPhone by remember { mutableStateOf("") }
    var sellerLocation by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedImageUri = uri
        }
    }

    val units = remember { listOf("কেজি", "পিস", "লিটার", "হালি", "ডজন", "সেট", "বস্তা") }
    val postableCategories = remember {
        ProductCategory.entries.filter { it != ProductCategory.ALL }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "নতুন পণ্য পোস্ট করুন",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Zero-permission Android Photo Picker slot
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("pick_product_photo_box"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                if (pickedImageUri != null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = pickedImageUri,
                            contentDescription = stringResource(R.string.cd_product_image),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "ছবি পরিবর্তন",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "পণ্যের ছবি যোগ করুন (গ্যালারি থেকে)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "ঐচ্ছিক — না দিলে সুন্দর নমুনা ছবি ব্যবহৃত হবে",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMessage = null
                },
                label = { Text("পণ্যের নাম *") },
                placeholder = { Text("যেমন: খাঁটি গরুর দুধ / দেশি মুরগির ডিম") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_title_input"),
            )

            Text(
                text = "ক্যাটাগরি",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(postableCategories) { cat ->
                    CategoryPillChip(
                        label = cat.labelBn,
                        selected = category == cat,
                        onClick = { category = cat },
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedContentColor = MaterialTheme.colorScheme.onSecondary,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        errorMessage = null
                    },
                    label = { Text("দাম (টাকা) *") },
                    placeholder = { Text("যেমন: 150") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_price_input"),
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("একক") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.9f),
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(units) { u ->
                    CategoryPillChip(
                        label = u,
                        selected = unit == u,
                        onClick = { unit = u },
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = {
                    description = it
                    errorMessage = null
                },
                label = { Text("পণ্যের বিবরণ *") },
                placeholder = { Text("পণ্যের মান, পরিমাণ এবং সংগ্রহের তথ্য লিখুন...") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_description_input"),
            )

            OutlinedTextField(
                value = sellerName,
                onValueChange = {
                    sellerName = it
                    errorMessage = null
                },
                label = { Text("বিক্রেতার নাম *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("seller_name_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = sellerPhone,
                    onValueChange = {
                        sellerPhone = it
                        errorMessage = null
                    },
                    label = { Text("মোবাইল নম্বর *") },
                    placeholder = { Text("01XXXXXXXXX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("seller_phone_input"),
                )
                OutlinedTextField(
                    value = sellerLocation,
                    onValueChange = { sellerLocation = it },
                    label = { Text("ওয়ার্ড / পাড়া") },
                    placeholder = { Text("যেমন: উত্তরপাড়া") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.9f),
                )
            }

            AnimatedVisibility(visible = errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("বাতিল")
                }
                Button(
                    onClick = {
                        val parsedPrice = convertBengaliDigitsToAscii(priceText)
                            .filter { it.isDigit() }
                            .toIntOrNull()
                        val phoneDigits = convertBengaliDigitsToAscii(sellerPhone).filter { it.isDigit() }
                        when {
                            title.isBlank() -> errorMessage = "পণ্যের নাম লিখুন।"
                            parsedPrice == null || parsedPrice <= 0 -> errorMessage = "সঠিক দাম (টাকায়) লিখুন।"
                            description.isBlank() -> errorMessage = "পণ্যের সংক্ষিপ্ত বিবরণ লিখুন।"
                            sellerName.isBlank() -> errorMessage = "বিক্রেতার নাম লিখুন।"
                            phoneDigits.length < 7 -> errorMessage = "সঠিক মোবাইল নম্বর লিখুন।"
                            else -> onSubmit(
                                title,
                                description,
                                parsedPrice,
                                unit.ifBlank { "পিস" },
                                category,
                                sellerName,
                                sellerPhone,
                                sellerLocation.ifBlank { "সবুজপুর গ্রাম" },
                                pickedImageUri,
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("submit_product_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("পোস্ট করুন")
                }
            }
        }
    }
}
