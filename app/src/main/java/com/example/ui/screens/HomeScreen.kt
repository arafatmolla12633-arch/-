package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EmergencyCategory
import com.example.data.ProductListing
import com.example.data.VillageNotice
import com.example.data.VillageStat
import com.example.ui.components.BundleAsyncImage
import com.example.ui.components.InlineBadge
import com.example.ui.components.ProductAsyncImage
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.formatTakaBengali
import com.example.ui.components.openPhoneDialer
import com.example.ui.theme.LocalAmarGramColors
import com.example.ui.viewmodel.VillageInfoUiState

@Composable
fun HomeScreen(
    villageState: VillageInfoUiState,
    featuredProducts: List<ProductListing>,
    isAdminMode: Boolean,
    onOpenEmergency: (EmergencyCategory?) -> Unit,
    onOpenMarketplace: (String?) -> Unit,
    onOpenCourier: () -> Unit,
    onOpenVillageInfo: () -> Unit,
    onOpenSocial: (Int) -> Unit,
    onOpenAdmin: () -> Unit,
    onSaveNotice: (String?, String, String, String, String, Boolean) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extraColors = LocalAmarGramColors.current
    val dialerUnavailableMsg = stringResource(R.string.msg_dialer_unavailable)

    var showNoticeSheet by remember { mutableStateOf(false) }
    var editingNotice by remember { mutableStateOf<VillageNotice?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 840.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            UnionHeroCard(
                unionName = villageState.profile.unionName,
                subtitle = villageState.profile.locationSubtitle,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item {
            EmergencyQuickStrip(
                onCall999 = { openPhoneDialer(context, "999") { onShowMessage(dialerUnavailableMsg) } },
                onOpenEmergency = { onOpenEmergency(EmergencyCategory.ALL) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item {
            SocialCommunityHighlightCard(
                onOpenFeed = { onOpenSocial(0) },
                onOpenChat = { onOpenSocial(1) },
                onOpenProfile = { onOpenSocial(2) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(title = "প্রধান সেবাসমূহ")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickServiceCard(
                        title = "জরুরি নম্বর",
                        subtitle = "জনপ্রতিনিধি, ফায়ার, দুর্যোগ",
                        icon = Icons.Filled.Emergency,
                        accent = extraColors.emergency,
                        container = extraColors.emergencyContainer,
                        onClick = { onOpenEmergency(EmergencyCategory.ALL) },
                        modifier = Modifier.weight(1f).testTag("home_card_emergency"),
                    )
                    QuickServiceCard(
                        title = "মার্কেট ও স্টল",
                        subtitle = "পণ্য কেনাবেচা ও দোকান",
                        icon = Icons.Outlined.Storefront,
                        accent = MaterialTheme.colorScheme.secondary,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        onClick = { onOpenMarketplace(null) },
                        modifier = Modifier.weight(1f).testTag("home_card_marketplace"),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickServiceCard(
                        title = "ফাস্ট মার্কেট কুরিয়ার",
                        subtitle = "দ্রুত পার্সেল বুকিং ও রেট",
                        icon = Icons.Outlined.LocalShipping,
                        accent = MaterialTheme.colorScheme.primary,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onOpenCourier,
                        modifier = Modifier.weight(1f).testTag("home_card_courier"),
                    )
                    QuickServiceCard(
                        title = "ইউনিয়নের তথ্য",
                        subtitle = "৩১টি গ্রাম ও প্রতিষ্ঠান",
                        icon = Icons.Outlined.LocationCity,
                        accent = extraColors.hospitalAccent,
                        container = extraColors.hospitalContainer,
                        onClick = onOpenVillageInfo,
                        modifier = Modifier.weight(1f).testTag("home_card_village_info"),
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(
                    title = "এক নজরে ${villageState.profile.unionName}",
                    actionLabel = "সম্পূর্ণ তথ্য",
                    onActionClick = onOpenVillageInfo,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(villageState.stats, key = { it.id }) { stat ->
                        UnionStatCard(stat)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(
                    title = "মার্কেটপ্লেসের সাম্প্রতিক পণ্য",
                    actionLabel = "সব পণ্য",
                    onActionClick = { onOpenMarketplace(null) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(featuredProducts.take(6), key = { it.id }) { product ->
                        FeaturedProductCard(product) { onOpenMarketplace(product.id) }
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(title = "দ্রুত জরুরি শর্টকাট")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryShortcutChip("জনপ্রতিনিধি", Icons.Outlined.LocationCity, extraColors.repAccent, extraColors.repContainer, { onOpenEmergency(EmergencyCategory.REPRESENTATIVE) }, Modifier.weight(1f))
                    CategoryShortcutChip("ফায়ার", Icons.Outlined.LocalFireDepartment, extraColors.fireAccent, extraColors.fireContainer, { onOpenEmergency(EmergencyCategory.FIRE_SERVICE) }, Modifier.weight(1f))
                    CategoryShortcutChip("দুর্যোগ", Icons.Outlined.WarningAmber, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer, { onOpenEmergency(EmergencyCategory.DISASTER) }, Modifier.weight(1f))
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(
                    title = "ইউনিয়ন নোটিশ বোর্ড",
                    actionLabel = if (isAdminMode) "+ নোটিশ যোগ" else null,
                    onActionClick = if (isAdminMode) {
                        {
                            editingNotice = null
                            showNoticeSheet = true
                        }
                    } else null,
                )
                villageState.notices.forEach { notice ->
                    NoticeCard(
                        notice = notice,
                        isAdminMode = isAdminMode,
                        onEdit = { editingNotice = notice; showNoticeSheet = true },
                        onDelete = { onDeleteNotice(notice.id) },
                    )
                }
            }
        }

        item {
            Surface(
                onClick = onOpenAdmin,
                shape = RoundedCornerShape(16.dp),
                color = if (isAdminMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("home_admin_panel_btn"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAdminMode) "অ্যাডমিন প্যানেল (চালু আছে)" else "অ্যাডমিন প্যানেল",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isAdminMode) "তথ্য সম্পাদনা ও লক করতে ট্যাপ করুন" else "শুধুমাত্র অ্যাডমিন পিন দিয়ে তথ্য পরিবর্তন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showNoticeSheet) {
        EditNoticeSheet(
            initialNotice = editingNotice,
            onDismiss = { showNoticeSheet = false },
            onSave = { title, body, tag, date, urgent ->
                onSaveNotice(editingNotice?.id, title, body, tag, date, urgent)
                showNoticeSheet = false
            },
        )
    }
}

@Composable
private fun UnionHeroCard(unionName: String, subtitle: String, modifier: Modifier = Modifier) {
    val extraColors = LocalAmarGramColors.current
    Box(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).aspectRatio(16f / 9.2f),
    ) {
        BundleAsyncImage(R.drawable.img_village_hero, stringResource(R.string.cd_village_hero), Modifier.fillMaxSize())
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(extraColors.heroScrimStart, Color(0x550E2619), extraColors.heroScrimEnd))
            )
        )
        InlineBadge("আমার ইউনিয়ন", MaterialTheme.colorScheme.primary.copy(alpha = 0.9f), Color.White, Modifier.align(Alignment.TopStart).padding(16.dp))
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Text(unionName, style = MaterialTheme.typography.headlineLarge, color = Color.White, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f))
        }
    }
}

@Composable
private fun EmergencyQuickStrip(onCall999: () -> Unit, onOpenEmergency: () -> Unit, modifier: Modifier = Modifier) {
    val extraColors = LocalAmarGramColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = extraColors.emergencyContainer,
        border = BorderStroke(1.dp, extraColors.emergency.copy(alpha = 0.35f)),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = extraColors.emergency, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Filled.Emergency, contentDescription = null, tint = Color.White, modifier = Modifier.padding(10.dp).size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("জরুরি প্রয়োজন? ৯৯৯-এ কল করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = extraColors.onEmergencyContainer)
                Surface(onClick = onOpenEmergency, color = Color.Transparent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("সকল জরুরি নম্বর দেখুন", style = MaterialTheme.typography.bodySmall, color = extraColors.emergency, fontWeight = FontWeight.SemiBold)
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = extraColors.emergency, modifier = Modifier.padding(start = 2.dp).size(14.dp))
                    }
                }
            }
            Button(
                onClick = onCall999,
                colors = ButtonDefaults.buttonColors(containerColor = extraColors.emergency, contentColor = Color.White),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("৯৯৯")
            }
        }
    }
}

@Composable
private fun SocialCommunityHighlightCard(
    onOpenFeed: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onOpenFeed,
        modifier = modifier.fillMaxWidth().testTag("home_card_social"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("ইউনিয়ন সমাজ (নতুন)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("প্রোফাইল সাজান, ছবি ও অনুভূতি পোস্ট করুন এবং চ্যাট করুন", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SocialQuickMiniBtn("ছবি পোস্ট", Icons.Outlined.PhotoLibrary, onOpenFeed, Modifier.weight(1f))
                SocialQuickMiniBtn("চ্যাট", Icons.Outlined.ChatBubbleOutline, onOpenChat, Modifier.weight(1f))
                SocialQuickMiniBtn("প্রোফাইল", Icons.Outlined.Person, onOpenProfile, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SocialQuickMiniBtn(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun QuickServiceCard(title: String, subtitle: String, icon: ImageVector, accent: Color, container: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = container, modifier = Modifier.size(42.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(9.dp).size(24.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun UnionStatCard(stat: VillageStat) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    ) {
        Column(modifier = Modifier.width(130.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stat.value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            Text(stat.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(stat.subLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun FeaturedProductCard(product: ProductListing, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.width(184.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
    ) {
        Column {
            ProductAsyncImage(product.localImagePath, product.fallbackDrawableRes, product.title, Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)))
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(product.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${formatTakaBengali(product.priceTaka)} / ${product.unit}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                Text(product.shopName ?: product.sellerLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CategoryShortcutChip(label: String, icon: ImageVector, color: Color, bg: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(14.dp), color = bg) {
        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NoticeCard(notice: VillageNotice, isAdminMode: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    val extraColors = LocalAmarGramColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (notice.isUrgent) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Campaign, contentDescription = null, tint = if (notice.isUrgent) extraColors.emergency else MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                InlineBadge(
                    notice.tag,
                    if (notice.isUrgent) extraColors.emergencyContainer else MaterialTheme.colorScheme.primaryContainer,
                    if (notice.isUrgent) extraColors.emergency else MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(notice.dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isAdminMode) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "নোটিশ সম্পাদনা", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "নোটিশ মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Text(notice.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(notice.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditNoticeSheet(
    initialNotice: VillageNotice?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initialNotice?.title.orEmpty()) }
    var body by remember { mutableStateOf(initialNotice?.body.orEmpty()) }
    var tag by remember { mutableStateOf(initialNotice?.tag ?: "নোটিশ") }
    var date by remember { mutableStateOf(initialNotice?.dateLabel ?: "আজ") }
    var isUrgent by remember { mutableStateOf(initialNotice?.isUrgent ?: false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (initialNotice == null) "নতুন নোটিশ যোগ করুন" else "নোটিশ সম্পাদনা", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(title, { title = it }, label = { Text("শিরোনাম *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(body, { body = it }, label = { Text("বিস্তারিত বিবরণ *") }, minLines = 3, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(tag, { tag = it }, label = { Text("বিভাগ") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(date, { date = it }, label = { Text("তারিখ") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("জরুরি নোটিশ হিসেবে চিহ্নিত করুন", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isUrgent, onCheckedChange = { isUrgent = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(
                    onClick = { if (title.isNotBlank() && body.isNotBlank()) onSave(title, body, tag, date, isUrgent) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("সেভ করুন") }
            }
        }
    }
}
