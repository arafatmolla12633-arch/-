package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ProductCategory
import com.example.data.ProductListing
import com.example.data.ShopCategory
import com.example.data.ShopStall
import com.example.ui.components.CategoryPillChip
import com.example.ui.components.InlineBadge
import com.example.ui.components.ProductAsyncImage
import com.example.ui.components.convertBengaliDigitsToAscii
import com.example.ui.components.formatPhoneDisplay
import com.example.ui.components.formatTakaBengali

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailBottomSheet(
    product: ProductListing,
    onDismiss: () -> Unit,
    onOrderClick: () -> Unit,
    onCallSeller: () -> Unit,
    onSmsSeller: () -> Unit,
    onCopyNumber: () -> Unit,
    onOpenShop: ((String) -> Unit)?,
    onToggleSold: () -> Unit,
    onDeleteRequest: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(18.dp))) {
                ProductAsyncImage(product.localImagePath, product.fallbackDrawableRes, product.title, Modifier.fillMaxSize())
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                InlineBadge(product.category.labelBn, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, icon = Icons.Outlined.Sell)
                InlineBadge(
                    text = if (product.isSold) "বিক্রীত" else "পাওয়া যাচ্ছে",
                    containerColor = if (product.isSold) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (product.isSold) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
                    icon = Icons.Outlined.CheckCircle,
                )
            }

            product.shopName?.let { sName ->
                Surface(
                    onClick = {
                        val sId = product.shopId
                        if (sId != null && onOpenShop != null) {
                            onDismiss()
                            onOpenShop(sId)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("দোকান: $sName", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(product.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${formatTakaBengali(product.priceTaka)} / ${product.unit}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
            }

            Text(product.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (!product.isSold) {
                Button(
                    onClick = onOrderClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                ) {
                    Icon(Icons.Outlined.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("অর্ডার করুন (কিনুন)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp).size(24.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(product.sellerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            Text(product.sellerLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(formatPhoneDisplay(product.sellerPhone), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onCopyNumber) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.cd_copy_number), modifier = Modifier.size(20.dp))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onCallSeller, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("কল করুন")
                }
                FilledTonalButton(onClick = onSmsSeller, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("মেসেজ")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onToggleSold, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Text(if (product.isSold) "বিক্রির জন্য খুলুন" else "বিক্রীত চিহ্নিত করুন")
                }
                OutlinedButton(
                    onClick = onDeleteRequest,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "পণ্য মুছুন", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderProductSheet(
    product: ProductListing,
    courierFeeInside: Int,
    onDismiss: () -> Unit,
    onConfirmOrder: (quantity: Int, useCourier: Boolean, buyerName: String, buyerPhone: String, address: String, note: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quantity by remember { mutableIntStateOf(1) }
    var useFastCourier by remember { mutableStateOf(true) }
    var buyerName by remember { mutableStateOf("") }
    var buyerPhone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val subtotal = product.priceTaka * quantity
    val deliveryFee = if (useFastCourier) courierFeeInside else 0
    val total = subtotal + deliveryFee

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("পণ্য অর্ডার করুন", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(product.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)

            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("পরিমাণ (${product.unit})", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = { if (quantity > 1) quantity-- }) {
                            Icon(Icons.Filled.Remove, contentDescription = "পরিমাণ কমান")
                        }
                        Text("$quantity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { quantity++ }) {
                            Icon(Icons.Filled.Add, contentDescription = "পরিমাণ বাড়ান")
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ফাস্ট মার্কেট কুরিয়ার সার্ভিস", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("ডেলিভারি চার্জ: ${formatTakaBengali(courierFeeInside)} (কুরিয়ার প্যানেলে বুকিং যাবে)", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = useFastCourier, onCheckedChange = { useFastCourier = it })
                }
            }

            OutlinedTextField(value = buyerName, onValueChange = { buyerName = it; errorMsg = null }, label = { Text("আপনার নাম *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = buyerPhone, onValueChange = { buyerPhone = it; errorMsg = null }, label = { Text("মোবাইল নম্বর *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it; errorMsg = null }, label = { Text("গ্রাম / ডেলিভারি ঠিকানা *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("নোট (ঐচ্ছিক)") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())

            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("পণ্যের মূল্য ($quantity × ${formatTakaBengali(product.priceTaka)})", style = MaterialTheme.typography.bodySmall)
                        Text(formatTakaBengali(subtotal), style = MaterialTheme.typography.bodySmall)
                    }
                    if (useFastCourier) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("ফাস্ট মার্কেট ডেলিভারি", style = MaterialTheme.typography.bodySmall)
                            Text(formatTakaBengali(deliveryFee), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("সর্বমোট", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(formatTakaBengali(total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            AnimatedVisibility(visible = errorMsg != null) {
                Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(
                    onClick = {
                        val digits = convertBengaliDigitsToAscii(buyerPhone).filter { it.isDigit() }
                        when {
                            buyerName.isBlank() -> errorMsg = "আপনার নাম লিখুন।"
                            digits.length < 7 -> errorMsg = "সঠিক মোবাইল নম্বর লিখুন।"
                            address.isBlank() -> errorMsg = "ডেলিভারি ঠিকানা লিখুন।"
                            else -> onConfirmOrder(quantity, useFastCourier, buyerName, buyerPhone, address, note)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("অর্ডার কনফার্ম") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostProductBottomSheet(
    targetShop: ShopStall? = null,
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
        shopId: String?,
        shopName: String?,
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
    var sellerName by remember { mutableStateOf(targetShop?.ownerName.orEmpty()) }
    var sellerPhone by remember { mutableStateOf(targetShop?.phoneNumber.orEmpty()) }
    var sellerLocation by remember { mutableStateOf(targetShop?.marketLocation.orEmpty()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedImageUri = uri
    }
    val units = remember { listOf("কেজি", "পিস", "লিটার", "হালি", "ডজন", "সেট", "বস্তা") }
    val postableCategories = remember { ProductCategory.entries.filter { it != ProductCategory.ALL } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (targetShop != null) "“${targetShop.name}”-এ পণ্য যোগ করুন" else "একক পণ্য পোস্ট করুন",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                if (pickedImageUri != null) {
                    AsyncImage(model = pickedImageUri, contentDescription = stringResource(R.string.cd_product_image), modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("পণ্যের ছবি নির্বাচন করুন", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            OutlinedTextField(value = title, onValueChange = { title = it; errorMessage = null }, label = { Text("পণ্যের নাম *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(postableCategories) { cat ->
                    CategoryPillChip(cat.labelBn, category == cat, { category = cat }, selectedContainerColor = MaterialTheme.colorScheme.secondary, selectedContentColor = MaterialTheme.colorScheme.onSecondary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = priceText, onValueChange = { priceText = it; errorMessage = null }, label = { Text("দাম (টাকা) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("একক") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(0.9f))
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(units) { u -> CategoryPillChip(u, unit == u, { unit = u }) }
            }
            OutlinedTextField(value = description, onValueChange = { description = it; errorMessage = null }, label = { Text("পণ্যের বিবরণ *") }, minLines = 2, maxLines = 4, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = sellerName, onValueChange = { sellerName = it; errorMessage = null }, label = { Text("বিক্রেতার নাম *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = sellerPhone, onValueChange = { sellerPhone = it; errorMessage = null }, label = { Text("মোবাইল নম্বর *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(value = sellerLocation, onValueChange = { sellerLocation = it }, label = { Text("এলাকা / বাজার") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(0.9f))
            }
            AnimatedVisibility(visible = errorMessage != null) {
                Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(
                    onClick = {
                        val parsedPrice = convertBengaliDigitsToAscii(priceText).filter { it.isDigit() }.toIntOrNull()
                        val digits = convertBengaliDigitsToAscii(sellerPhone).filter { it.isDigit() }
                        when {
                            title.isBlank() -> errorMessage = "পণ্যের নাম লিখুন।"
                            parsedPrice == null || parsedPrice <= 0 -> errorMessage = "সঠিক দাম লিখুন।"
                            description.isBlank() -> errorMessage = "পণ্যের বিবরণ লিখুন।"
                            sellerName.isBlank() -> errorMessage = "বিক্রেতার নাম লিখুন।"
                            digits.length < 7 -> errorMessage = "সঠিক মোবাইল নম্বর লিখুন।"
                            else -> onSubmit(title, description, parsedPrice, unit.ifBlank { "পিস" }, category, sellerName, sellerPhone, sellerLocation.ifBlank { "৭নং ঢলুয়া ইউনিয়ন" }, targetShop?.id, targetShop?.name, pickedImageUri)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("পোস্ট করুন") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditShopSheet(
    initialShop: ShopStall? = null,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, ShopCategory, String, String, String, String, Uri?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf(initialShop?.name.orEmpty()) }
    var owner by remember { mutableStateOf(initialShop?.ownerName.orEmpty()) }
    var phone by remember { mutableStateOf(initialShop?.phoneNumber.orEmpty()) }
    var location by remember { mutableStateOf(initialShop?.marketLocation.orEmpty()) }
    var hours by remember { mutableStateOf(initialShop?.openHours ?: "সকাল ৮টা – রাত ৯টা") }
    var description by remember { mutableStateOf(initialShop?.description.orEmpty()) }
    var category by remember { mutableStateOf(initialShop?.category?.takeIf { it != ShopCategory.ALL } ?: ShopCategory.GROCERY) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedImageUri = uri
    }
    val shopCategories = remember { ShopCategory.entries.filter { it != ShopCategory.ALL } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initialShop == null) "নতুন অনলাইন দোকান / স্টল খুলুন" else "দোকানের তথ্য সম্পাদনা করুন",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                when {
                    pickedImageUri != null -> AsyncImage(model = pickedImageUri, contentDescription = stringResource(R.string.cd_shop_image), modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    initialShop != null -> ProductAsyncImage(initialShop.localImagePath, initialShop.fallbackDrawableRes, initialShop.name, Modifier.fillMaxSize())
                    else -> Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                        Text("দোকানের ব্যানার/ছবি দিন (ঐচ্ছিক)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            OutlinedTextField(value = name, onValueChange = { name = it; errorMsg = null }, label = { Text("দোকান / স্টলের নাম *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shopCategories) { cat ->
                    CategoryPillChip(cat.labelBn, category == cat, { category = cat })
                }
            }
            OutlinedTextField(value = owner, onValueChange = { owner = it; errorMsg = null }, label = { Text("মালিকের নাম *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = phone, onValueChange = { phone = it; errorMsg = null }, label = { Text("মোবাইল নম্বর *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("খোলার সময়") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(0.9f))
            }
            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("বাজার / ঠিকানা (যেমন: নলী বাজার)") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("দোকান সম্পর্কে বিবরণ") }, minLines = 2, maxLines = 4, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())

            AnimatedVisibility(visible = errorMsg != null) {
                Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(
                    onClick = {
                        val digits = convertBengaliDigitsToAscii(phone).filter { it.isDigit() }
                        when {
                            name.isBlank() -> errorMsg = "দোকানের নাম লিখুন।"
                            owner.isBlank() -> errorMsg = "মালিকের নাম লিখুন।"
                            digits.length < 7 -> errorMsg = "সঠিক মোবাইল নম্বর লিখুন।"
                            else -> onSave(initialShop?.id, name, owner, category, location.ifBlank { "৭নং ঢলুয়া ইউনিয়ন" }, phone, description.ifBlank { "স্থানীয় অনলাইন স্টল" }, hours, pickedImageUri)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text(if (initialShop == null) "স্টল খুলুন" else "আপডেট করুন") }
            }
        }
    }
}
