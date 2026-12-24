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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    onOpenEmergency: (EmergencyCategory?) -> Unit,
    onOpenMarketplace: (String?) -> Unit,
    onOpenVillageInfo: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extraColors = LocalAmarGramColors.current
    val dialerUnavailableMsg = stringResource(R.string.msg_dialer_unavailable)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            VillageHeroCard(
                villageName = villageState.villageName,
                villageSubtitle = villageState.villageSubtitle,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item {
            EmergencyQuickStrip(
                onCall999 = {
                    openPhoneDialer(context, "999") { onShowMessage(dialerUnavailableMsg) }
                },
                onOpenEmergency = { onOpenEmergency(EmergencyCategory.ALL) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeaderRow(title = "প্রধান সেবাসমূহ")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickServiceCard(
                        title = "জরুরি নম্বর",
                        subtitle = "ফায়ার, পুলিশ, অ্যাম্বুলেন্স",
                        icon = Icons.Filled.Emergency,
                        accent = extraColors.emergency,
                        container = extraColors.emergencyContainer,
                        onClick = { onOpenEmergency(EmergencyCategory.ALL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_card_emergency"),
                    )
                    QuickServiceCard(
                        title = "মার্কেটপ্লেস",
                        subtitle = "স্থানীয় পণ্য কেনাবেচা",
                        icon = Icons.Outlined.Storefront,
                        accent = MaterialTheme.colorScheme.secondary,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        onClick = { onOpenMarketplace(null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_card_marketplace"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickServiceCard(
                        title = "গ্রামের তথ্য",
                        subtitle = "স্কুল, ক্লিনিক, বাজার, অফিস",
                        icon = Icons.Outlined.LocationCity,
                        accent = MaterialTheme.colorScheme.primary,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onOpenVillageInfo,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_card_village_info"),
                    )
                    QuickServiceCard(
                        title = "হাসপাতাল",
                        subtitle = "স্বাস্থ্যসেবা ও ডাক্তার",
                        icon = Icons.Outlined.LocalHospital,
                        accent = extraColors.hospitalAccent,
                        container = extraColors.hospitalContainer,
                        onClick = { onOpenEmergency(EmergencyCategory.HOSPITAL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_card_hospital"),
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(
                    title = "এক নজরে আমাদের গ্রাম",
                    actionLabel = "সব তথ্য",
                    onActionClick = onOpenVillageInfo,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(villageState.stats) { stat ->
                        VillageStatCard(stat = stat)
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
                        FeaturedProductCard(
                            product = product,
                            onClick = { onOpenMarketplace(product.id) },
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeaderRow(title = "জরুরি ক্যাটাগরি শর্টকাট")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CategoryShortcutChip(
                        label = "ফায়ার",
                        icon = Icons.Outlined.LocalFireDepartment,
                        color = extraColors.fireAccent,
                        bg = extraColors.fireContainer,
                        onClick = { onOpenEmergency(EmergencyCategory.FIRE_SERVICE) },
                        modifier = Modifier.weight(1f),
                    )
                    CategoryShortcutChip(
                        label = "অ্যাম্বুলেন্স",
                        icon = Icons.Outlined.MedicalServices,
                        color = extraColors.ambulanceAccent,
                        bg = extraColors.ambulanceContainer,
                        onClick = { onOpenEmergency(EmergencyCategory.AMBULANCE) },
                        modifier = Modifier.weight(1f),
                    )
                    CategoryShortcutChip(
                        label = "জনপ্রতিনিধি",
                        icon = Icons.Outlined.LocationCity,
                        color = extraColors.repAccent,
                        bg = extraColors.repContainer,
                        onClick = { onOpenEmergency(EmergencyCategory.REPRESENTATIVE) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeaderRow(title = "গ্রামের নোটিশ বোর্ড")
                villageState.notices.forEach { notice ->
                    NoticeCard(notice = notice)
                }
            }
        }
    }
}

@Composable
private fun VillageHeroCard(
    villageName: String,
    villageSubtitle: String,
    modifier: Modifier = Modifier,
) {
    val extraColors = LocalAmarGramColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .aspectRatio(16f / 9.2f),
    ) {
        BundleAsyncImage(
            resId = R.drawable.img_village_hero,
            contentDescription = stringResource(R.string.cd_village_hero),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            extraColors.heroScrimStart,
                            Color(0x550E2619),
                            extraColors.heroScrimEnd,
                        )
                    )
                )
        )
        InlineBadge(
            text = "আমার গ্রাম",
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp),
        ) {
            Text(
                text = villageName,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = villageSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
            )
        }
    }
}

@Composable
private fun EmergencyQuickStrip(
    onCall999: () -> Unit,
    onOpenEmergency: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extraColors = LocalAmarGramColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = extraColors.emergencyContainer,
        border = BorderStroke(1.dp, extraColors.emergency.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = extraColors.emergency,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Emergency,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(24.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "জরুরি প্রয়োজন? ৯৯৯-এ কল করুন",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = extraColors.onEmergencyContainer,
                )
                Surface(
                    onClick = onOpenEmergency,
                    color = Color.Transparent,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "সকল জরুরি নম্বর দেখুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = extraColors.emergency,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = extraColors.emergency,
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .size(14.dp),
                        )
                    }
                }
            }
            Button(
                onClick = onCall999,
                colors = ButtonDefaults.buttonColors(
                    containerColor = extraColors.emergency,
                    contentColor = Color.White,
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("home_sos_call_999"),
            ) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("৯৯৯")
            }
        }
    }
}

@Composable
private fun QuickServiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = container,
                modifier = Modifier.size(42.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .padding(9.dp)
                        .size(24.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun VillageStatCard(stat: VillageStat) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier
                .width(126.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stat.value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(
                text = stat.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = stat.subLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FeaturedProductCard(
    product: ProductListing,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.width(184.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
    ) {
        Column {
            ProductAsyncImage(
                localImagePath = product.localImagePath,
                fallbackDrawableRes = product.fallbackDrawableRes,
                contentDescription = product.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
            )
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatTakaBengali(product.priceTaka)} / ${product.unit}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = product.sellerLocation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CategoryShortcutChip(
    label: String,
    icon: ImageVector,
    color: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NoticeCard(notice: VillageNotice) {
    val extraColors = LocalAmarGramColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (notice.isUrgent) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Campaign,
                    contentDescription = null,
                    tint = if (notice.isUrgent) extraColors.emergency else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                InlineBadge(
                    text = notice.tag,
                    containerColor = if (notice.isUrgent) {
                        extraColors.emergencyContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (notice.isUrgent) {
                        extraColors.emergency
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = notice.dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = notice.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = notice.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
