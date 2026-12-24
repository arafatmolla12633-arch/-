package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sms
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CourierBooking
import com.example.data.CourierBookingStatus
import com.example.data.CourierProfile
import com.example.data.CourierRate
import com.example.ui.components.CategoryPillChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineBadge
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.convertBengaliDigitsToAscii
import com.example.ui.components.copyPhoneToClipboard
import com.example.ui.components.formatPhoneDisplay
import com.example.ui.components.formatTakaBengali
import com.example.ui.components.openPhoneDialer
import com.example.ui.components.openSmsComposer
import com.example.ui.theme.DarkEmeraldContainer
import com.example.ui.theme.PaddyEmerald
import com.example.ui.viewmodel.CourierUiState

@Composable
fun CourierScreen(
    uiState: CourierUiState,
    isAdminMode: Boolean,
    onSaveProfile: (CourierProfile) -> Unit,
    onSaveRate: (String?, String, String, Int, String) -> Unit,
    onDeleteRate: (String) -> Unit,
    onBookParcel: (String, String, String, String, String, String, String, String, Int, Int, String) -> Unit,
    onAdvanceStatus: (String) -> Unit,
    onDeleteBooking: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dialerMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsMsg = stringResource(R.string.msg_sms_unavailable)
    val copiedMsg = stringResource(R.string.msg_number_copied)

    var showProfileSheet by remember { mutableStateOf(false) }
    var showRateSheet by remember { mutableStateOf(false) }
    var editingRate by remember { mutableStateOf<CourierRate?>(null) }
    var showBookingSheet by remember { mutableStateOf(false) }

    val profile = uiState.profile

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 840.dp).align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                CourierHeroCard(
                    profile = profile,
                    isAdminMode = isAdminMode,
                    onEditClick = { showProfileSheet = true },
                    onCall = {
                        if (profile.hotlinePhone.isNotBlank()) {
                            openPhoneDialer(context, profile.hotlinePhone) { onShowMessage(dialerMsg) }
                        } else if (isAdminMode) {
                            showProfileSheet = true
                        } else {
                            onShowMessage("অ্যাডমিন এখনও হটলাইন নম্বর যুক্ত করেননি")
                        }
                    },
                    onSms = {
                        if (profile.hotlinePhone.isNotBlank()) {
                            openSmsComposer(context, profile.hotlinePhone, "আসসালামু আলাইকুম, ${profile.serviceName} সম্পর্কে জানতে চাই।") {
                                onShowMessage(smsMsg)
                            }
                        } else if (isAdminMode) {
                            showProfileSheet = true
                        } else {
                            onShowMessage("অ্যাডমিন এখনও হটলাইন নম্বর যুক্ত করেননি")
                        }
                    },
                    onCopy = {
                        if (profile.hotlinePhone.isNotBlank()) {
                            copyPhoneToClipboard(context, profile.serviceName, profile.hotlinePhone)
                            onShowMessage("$copiedMsg: ${formatPhoneDisplay(profile.hotlinePhone)}")
                        }
                    },
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeeHighlightBox("ইউনিয়নের ভেতরে", formatTakaBengali(profile.insideUnionFee), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.weight(1f))
                    FeeHighlightBox("ইউনিয়নের বাইরে", formatTakaBengali(profile.outsideUnionFee), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(profile.officeAddress, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("সেবার সময়: ${profile.serviceHours}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (profile.note.isNotBlank()) {
                            Text(profile.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                SectionHeaderRow(
                    title = "কুরিয়ার রেট ও রুট",
                    actionLabel = if (isAdminMode) "+ রেট যোগ" else null,
                    onActionClick = if (isAdminMode) {
                        {
                            editingRate = null
                            showRateSheet = true
                        }
                    } else null,
                )
            }

            items(uiState.rates, key = { it.id }) { rate ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(rate.routeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${rate.deliveryTime} • ${rate.weightNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(formatTakaBengali(rate.feeTaka), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        if (isAdminMode) {
                            IconButton(onClick = { editingRate = rate; showRateSheet = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "রেট সম্পাদনা", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteRate(rate.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "রেট মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            item {
                SectionHeaderRow(title = "পার্সেল বুকিং ও অর্ডার (${uiState.bookings.size}টি)")
            }

            if (uiState.bookings.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.LocalShipping,
                        title = "এখনও কোনো পার্সেল বুকিং নেই",
                        subtitle = "নিচের ‘পার্সেল বুক’ বাটনে অথবা মার্কেটপ্লেসে অর্ডারের সময় ফাস্ট মার্কেট কুরিয়ার নির্বাচন করে বুকিং দিন।",
                    )
                }
            } else {
                items(uiState.bookings, key = { it.id }) { booking ->
                    CourierBookingCard(
                        booking = booking,
                        isAdminMode = isAdminMode,
                        onAdvanceStatus = { onAdvanceStatus(booking.id) },
                        onCopyTracking = {
                            copyPhoneToClipboard(context, "Tracking", booking.trackingCode)
                            onShowMessage("ট্র্যাকিং কোড কপি হয়েছে: ${booking.trackingCode}")
                        },
                        onCallReceiver = { openPhoneDialer(context, booking.receiverPhone) { onShowMessage(dialerMsg) } },
                        onDelete = { onDeleteBooking(booking.id) },
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showBookingSheet = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("পার্সেল বুক") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp).testTag("courier_book_fab"),
        )
    }

    if (showProfileSheet) {
        EditCourierProfileSheet(
            profile = profile,
            onDismiss = { showProfileSheet = false },
            onSave = { updated ->
                onSaveProfile(updated)
                showProfileSheet = false
            },
        )
    }

    if (showRateSheet) {
        EditCourierRateSheet(
            initialRate = editingRate,
            onDismiss = { showRateSheet = false },
            onSave = { route, time, fee, weight ->
                onSaveRate(editingRate?.id, route, time, fee, weight)
                showRateSheet = false
            },
        )
    }

    if (showBookingSheet) {
        BookCourierParcelSheet(
            defaultFee = profile.insideUnionFee,
            rates = uiState.rates,
            onDismiss = { showBookingSheet = false },
            onSubmit = { sName, sPhone, sAddr, rName, rPhone, rAddr, details, weight, cod, fee, note ->
                onBookParcel(sName, sPhone, sAddr, rName, rPhone, rAddr, details, weight, cod, fee, note)
                showBookingSheet = false
            },
        )
    }
}

@Composable
private fun CourierHeroCard(
    profile: CourierProfile,
    isAdminMode: Boolean,
    onEditClick: () -> Unit,
    onCall: () -> Unit,
    onSms: () -> Unit,
    onCopy: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(PaddyEmerald, DarkEmeraldContainer)
                )
            )
            .padding(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.2f), modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = Color.White, modifier = Modifier.padding(12.dp))
                    }
                    Column {
                        Text(profile.serviceName, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(profile.tagline, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                    }
                }
                if (isAdminMode) {
                    IconButton(onClick = onEditClick) {
                        Icon(Icons.Outlined.Edit, contentDescription = "কুরিয়ার তথ্য সম্পাদনা", tint = Color.White)
                    }
                }
            }

            if (profile.hotlinePhone.isBlank()) {
                if (isAdminMode) {
                    Button(
                        onClick = onEditClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary),
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("আপনার কুরিয়ার নম্বর ও তথ্য যোগ করুন")
                    }
                } else {
                    Text(
                        "অ্যাডমিন প্যানেল থেকে হটলাইন নম্বর শীঘ্রই যুক্ত হবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            } else {
                Text("হটলাইন: ${formatPhoneDisplay(profile.hotlinePhone)}", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCall,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("কল করুন")
                    }
                    FilledTonalButton(onClick = onSms, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("মেসেজ")
                    }
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "কপি", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeeHighlightBox(title: String, amount: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = bg) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = fg.copy(alpha = 0.85f))
            Text(amount, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = fg)
        }
    }
}

@Composable
private fun CourierBookingCard(
    booking: CourierBooking,
    isAdminMode: Boolean,
    onAdvanceStatus: () -> Unit,
    onCopyTracking: () -> Unit,
    onCallReceiver: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                InlineBadge(booking.status.labelBn, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                Surface(onClick = onCopyTracking, shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Text("ট্র্যাকিং: ${booking.trackingCode}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            Text(booking.parcelDetails, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("প্রেরক: ${booking.senderName} (${booking.senderPhone})\nপ্রাপক: ${booking.receiverName} (${booking.receiverPhone}) • ${booking.receiverAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("COD: ${formatTakaBengali(booking.codAmountTaka)} • চার্জ: ${formatTakaBengali(booking.deliveryFeeTaka)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            if (isAdminMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = onAdvanceStatus, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                        Text("পরবর্তী অবস্থা")
                    }
                    IconButton(onClick = onCallReceiver) {
                        Icon(Icons.Filled.Call, contentDescription = "প্রাপককে কল", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "বুকিং মুছুন", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditCourierProfileSheet(profile: CourierProfile, onDismiss: () -> Unit, onSave: (CourierProfile) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var serviceName by remember { mutableStateOf(profile.serviceName) }
    var tagline by remember { mutableStateOf(profile.tagline) }
    var hotline by remember { mutableStateOf(profile.hotlinePhone) }
    var secondary by remember { mutableStateOf(profile.secondaryPhone) }
    var address by remember { mutableStateOf(profile.officeAddress) }
    var hours by remember { mutableStateOf(profile.serviceHours) }
    var insideFee by remember { mutableStateOf(profile.insideUnionFee.toString()) }
    var outsideFee by remember { mutableStateOf(profile.outsideUnionFee.toString()) }
    var note by remember { mutableStateOf(profile.note) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("কুরিয়ার তথ্য সম্পাদনা", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(serviceName, { serviceName = it }, label = { Text("কুরিয়ারের নাম") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(tagline, { tagline = it }, label = { Text("স্লোগান / বিবরণ") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(hotline, { hotline = it }, label = { Text("প্রধান হটলাইন নম্বর") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(secondary, { secondary = it }, label = { Text("বিকল্প নম্বর (ঐচ্ছিক)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(address, { address = it }, label = { Text("অফিসের ঠিকানা") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(hours, { hours = it }, label = { Text("সেবার সময়সূচি") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(insideFee, { insideFee = it }, label = { Text("ভেতরে চার্জ (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(outsideFee, { outsideFee = it }, label = { Text("বাইরে চার্জ (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(note, { note = it }, label = { Text("অতিরিক্ত তথ্য / শর্তাবলি") }, minLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(
                    onClick = {
                        val inFee = convertBengaliDigitsToAscii(insideFee).filter { it.isDigit() }.toIntOrNull() ?: profile.insideUnionFee
                        val outFee = convertBengaliDigitsToAscii(outsideFee).filter { it.isDigit() }.toIntOrNull() ?: profile.outsideUnionFee
                        onSave(
                            CourierProfile(
                                serviceName = serviceName.trim().ifBlank { "ফাস্ট মার্কেট কুরিয়ার সার্ভিস" },
                                tagline = tagline.trim(),
                                hotlinePhone = hotline.trim(),
                                secondaryPhone = secondary.trim(),
                                officeAddress = address.trim(),
                                serviceHours = hours.trim(),
                                insideUnionFee = inFee,
                                outsideUnionFee = outFee,
                                note = note.trim(),
                                isConfiguredByUser = true,
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("সেভ করুন") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditCourierRateSheet(initialRate: CourierRate?, onDismiss: () -> Unit, onSave: (String, String, Int, String) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var route by remember { mutableStateOf(initialRate?.routeName.orEmpty()) }
    var time by remember { mutableStateOf(initialRate?.deliveryTime.orEmpty()) }
    var fee by remember { mutableStateOf(initialRate?.feeTaka?.toString().orEmpty()) }
    var weight by remember { mutableStateOf(initialRate?.weightNote ?: "১ কেজি পর্যন্ত") }
    var err by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (initialRate == null) "নতুন কুরিয়ার রেট" else "রেট সম্পাদনা", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(route, { route = it; err = null }, label = { Text("এলাকা / রুট *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(time, { time = it }, label = { Text("সম্ভাব্য সময়") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(fee, { fee = it; err = null }, label = { Text("চার্জ (৳) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(weight, { weight = it }, label = { Text("ওজন") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            AnimatedVisibility(visible = err != null) { Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(
                    onClick = {
                        val parsedFee = convertBengaliDigitsToAscii(fee).filter { it.isDigit() }.toIntOrNull()
                        if (route.isBlank() || parsedFee == null) err = "রুট ও সঠিক চার্জ লিখুন।"
                        else onSave(route, time.ifBlank { "আলোচনা সাপেক্ষে" }, parsedFee, weight)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("সেভ করুন") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookCourierParcelSheet(
    defaultFee: Int,
    rates: List<CourierRate>,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String, String, String, Int, Int, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sName by remember { mutableStateOf("") }
    var sPhone by remember { mutableStateOf("") }
    var sAddr by remember { mutableStateOf("") }
    var rName by remember { mutableStateOf("") }
    var rPhone by remember { mutableStateOf("") }
    var rAddr by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("১ কেজি") }
    var cod by remember { mutableStateOf("0") }
    var selectedFee by remember { mutableStateOf(defaultFee) }
    var note by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("নতুন পার্সেল বুক করুন", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (rates.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(rates) { r ->
                        CategoryPillChip("${r.routeName} (${formatTakaBengali(r.feeTaka)})", selectedFee == r.feeTaka, { selectedFee = r.feeTaka })
                    }
                }
            }
            OutlinedTextField(sName, { sName = it; err = null }, label = { Text("প্রেরকের নাম *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(sPhone, { sPhone = it; err = null }, label = { Text("প্রেরকের ফোন *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(sAddr, { sAddr = it }, label = { Text("পিকআপ এলাকা") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(rName, { rName = it; err = null }, label = { Text("প্রাপকের নাম *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(rPhone, { rPhone = it; err = null }, label = { Text("প্রাপকের ফোন *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(rAddr, { rAddr = it; err = null }, label = { Text("গন্তব্য ঠিকানা *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(details, { details = it; err = null }, label = { Text("পার্সেলের বিবরণ *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(weight, { weight = it }, label = { Text("ওজন") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(cod, { cod = it }, label = { Text("COD টাকা") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(note, { note = it }, label = { Text("নোট (ঐচ্ছিক)") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            AnimatedVisibility(visible = err != null) { Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(
                    onClick = {
                        when {
                            sName.isBlank() || sPhone.isBlank() -> err = "প্রেরকের নাম ও ফোন লিখুন।"
                            rName.isBlank() || rPhone.isBlank() || rAddr.isBlank() -> err = "প্রাপকের নাম, ফোন ও ঠিকানা লিখুন।"
                            details.isBlank() -> err = "পার্সেলের বিবরণ লিখুন।"
                            else -> onSubmit(sName, sPhone, sAddr.ifBlank { "ঢলুয়া ইউনিয়ন" }, rName, rPhone, rAddr, details, weight, convertBengaliDigitsToAscii(cod).filter { it.isDigit() }.toIntOrNull() ?: 0, selectedFee, note)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("বুকিং কনফার্ম") }
            }
        }
    }
}
