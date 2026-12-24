package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun AdminPanelScreen(
    isAdminMode: Boolean,
    currentUserEmail: String,
    isSeeding: Boolean,
    noticesCount: Int,
    emergencyCount: Int,
    villagesCount: Int,
    placesCount: Int,
    shopsCount: Int,
    productsCount: Int,
    bookingsCount: Int,
    postsCount: Int,
    onSeedDefaults: () -> Unit,
    onSignOut: () -> Unit,
    onOpenHomeNotices: () -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenVillageInfo: () -> Unit,
    onOpenCourier: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenSocial: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("অ্যাডমিন কন্ট্রোল প্যানেল", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("ক্লাউড-ভিত্তিক রিয়েল-টাইম নিয়ন্ত্রণ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (!isAdminMode) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(72.dp)) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(18.dp))
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "শুধুমাত্র অ্যাডমিনের জন্য সংরক্ষিত",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "আপনি এখন সাধারণ ব্যবহারকারী হিসেবে লগইন আছেন (${currentUserEmail.ifBlank { "অজানা ইমেইল" }})। ইউনিয়নের তথ্য, নোটিশ, জরুরি নম্বর বা কুরিয়ার রেট শুধুমাত্র অনুমোদিত অ্যাডমিন অ্যাকাউন্ট থেকে পরিবর্তন করা যাবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("admin_non_admin_signout"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("অন্য অ্যাকাউন্টে লগইন করুন")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(46.dp)) {
                                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(11.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ভেরিফায়েড অ্যাডমিন চালু", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(currentUserEmail.ifBlank { "অ্যাডমিন অ্যাকাউন্ট" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f))
                                    Text("আপনি যা পরিবর্তন করবেন, সাথে সাথে সব গ্রামবাসীর ফোনে লাইভ আপডেট হবে।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onSeedDefaults,
                                    enabled = !isSeeding,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("admin_seed_cloud_btn"),
                                ) {
                                    if (isSeeding) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    } else {
                                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isSeeding) "আপলোড হচ্ছে..." else "ডিফল্ট ডেটা আপলোড")
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("admin_signout_btn"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("লগআউট")
                                }
                            }
                        }
                    }
                }

                item { AdminManageCard("নোটিশ বোর্ড পরিচালনা", "মোট ${noticesCount}টি নোটিশ • নতুন যোগ ও সম্পাদনা", Icons.Outlined.Campaign, onOpenHomeNotices) }
                item { AdminManageCard("জরুরি নম্বর ও জনপ্রতিনিধি", "মোট ${emergencyCount}টি নম্বর • নতুন নম্বর যোগ ও পরিবর্তন", Icons.Outlined.Emergency, onOpenEmergency) }
                item { AdminManageCard("ইউনিয়ন পরিচিতি, প্রতিষ্ঠান ও গ্রাম", "${villagesCount}টি গ্রাম • ${placesCount}টি প্রতিষ্ঠান • মূল তথ্য", Icons.Outlined.LocationCity, onOpenVillageInfo) }
                item { AdminManageCard("ফাস্ট মার্কেট কুরিয়ার সার্ভিস", "অফিস তথ্য, রেট ও ${bookingsCount}টি বুকিং স্ট্যাটাস", Icons.Outlined.LocalShipping, onOpenCourier) }
                item { AdminManageCard("মার্কেটপ্লেস ও দোকান মডারেশন", "${shopsCount}টি দোকান • ${productsCount}টি পণ্য", Icons.Outlined.Storefront, onOpenMarketplace) }
                item { AdminManageCard("ইউনিয়ন সমাজ পোস্ট মডারেশন", "মোট ${postsCount}টি পোস্ট পরিচালনা", Icons.Outlined.Groups, onOpenSocial) }
            }
        }
    }
}

@Composable
private fun AdminManageCard(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
