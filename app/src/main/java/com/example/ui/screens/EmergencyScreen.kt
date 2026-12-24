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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalPolice
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EmergencyCategory
import com.example.data.EmergencyContact
import com.example.ui.components.AmarGramSearchBar
import com.example.ui.components.BundleAsyncImage
import com.example.ui.components.CategoryPillChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineBadge
import com.example.ui.components.copyPhoneToClipboard
import com.example.ui.components.formatPhoneDisplay
import com.example.ui.components.openPhoneDialer
import com.example.ui.theme.AmarGramExtendedColors
import com.example.ui.theme.LocalAmarGramColors
import com.example.ui.viewmodel.EmergencyUiState

@Composable
fun EmergencyScreen(
    uiState: EmergencyUiState,
    isAdminMode: Boolean,
    onSelectCategory: (EmergencyCategory) -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onToggleFavoriteContact: (String) -> Unit,
    onSaveContact: (
        existingId: String?,
        name: String,
        role: String,
        phone: String,
        category: EmergencyCategory,
        location: String,
        availability: String,
    ) -> Unit,
    onDeleteContact: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extraColors = LocalAmarGramColors.current
    val dialerUnavailableMsg = stringResource(R.string.msg_dialer_unavailable)
    val copiedMsg = stringResource(R.string.msg_number_copied)

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<EmergencyContact?>(null) }
    var pendingDeleteContact by remember { mutableStateOf<EmergencyContact?>(null) }

    val callAction: (String) -> Unit = { number ->
        openPhoneDialer(context, number) { onShowMessage(dialerUnavailableMsg) }
    }

    val groupedContacts = remember(uiState.contacts, uiState.selectedCategory, uiState.searchQuery) {
        if (uiState.selectedCategory == EmergencyCategory.ALL && uiState.searchQuery.isBlank()) {
            val order = listOf(
                EmergencyCategory.REPRESENTATIVE,
                EmergencyCategory.FIRE_SERVICE,
                EmergencyCategory.DISASTER,
                EmergencyCategory.HOSPITAL,
                EmergencyCategory.POLICE,
                EmergencyCategory.AMBULANCE,
                EmergencyCategory.HELPLINE,
            )
            order.mapNotNull { cat ->
                val list = uiState.contacts.filter { it.category == cat }
                if (list.isNotEmpty()) cat to list else null
            }
        } else {
            emptyList()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                EmergencyHeroBanner(
                    onCall999 = { callAction("999") },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }

            item {
                QuickNationalHotlinesRow(
                    onCallNumber = callAction,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item {
                AmarGramSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onQueryChange,
                    placeholder = "চেয়ারম্যান, মেম্বার, ফায়ার, দুর্যোগ বা নম্বর খুঁজুন...",
                    testTag = "emergency_search_input",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        CategoryPillChip(
                            label = "সেভ করা",
                            selected = uiState.showFavoritesOnly,
                            onClick = onToggleFavoritesOnly,
                            leadingIcon = if (uiState.showFavoritesOnly) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                            selectedContentColor = MaterialTheme.colorScheme.onTertiary,
                            countBadge = uiState.favoriteIds.size,
                            modifier = Modifier.testTag("emergency_filter_favorites"),
                        )
                    }
                    items(EmergencyCategory.entries) { category ->
                        val (accent, _) = categoryColors(category, extraColors)
                        CategoryPillChip(
                            label = category.labelBn,
                            selected = uiState.selectedCategory == category,
                            onClick = { onSelectCategory(category) },
                            leadingIcon = categoryIcon(category),
                            selectedContainerColor = if (category == EmergencyCategory.ALL) extraColors.emergency else accent,
                            selectedContentColor = Color.White,
                            countBadge = uiState.categoryCounts[category] ?: 0,
                            modifier = Modifier.testTag("emergency_cat_${category.name.lowercase()}"),
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isAdminMode) {
                                "অ্যাডমিন মোড চালু: পেন্সিল আইকনে ট্যাপ করে যেকোনো নম্বর বদলাতে অথবা + নতুন নম্বর যোগ করতে পারবেন।"
                            } else {
                                "৭নং ঢলুয়া ইউনিয়নের সকল জনপ্রতিনিধি ও সরকারি হটলাইন যুক্ত আছে। যেকোনো নম্বর কল ও সেভ করতে পারবেন (সম্পাদনা শুধুমাত্র অ্যাডমিন)।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            if (uiState.contacts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.PhoneInTalk,
                        title = if (uiState.showFavoritesOnly) "এখনও কোনো নম্বর সেভ করা হয়নি" else "কোনো যোগাযোগ পাওয়া যায়নি",
                        subtitle = if (uiState.showFavoritesOnly) {
                            "প্রয়োজনীয় নম্বরের তারকা (★) আইকনে ট্যাপ করে সেভ করুন।"
                        } else {
                            "অন্য শব্দ দিয়ে খুঁজুন অথবা নিচের বাটন থেকে নতুন নম্বর যোগ করুন।"
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            } else if (groupedContacts.isNotEmpty()) {
                groupedContacts.forEach { (category, list) ->
                    item(key = "header_${category.name}") {
                        CategorySectionHeader(
                            category = category,
                            count = list.size,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                        )
                    }
                    items(list, key = { it.id }) { contact ->
                        EmergencyContactCard(
                            contact = contact,
                            isAdminMode = isAdminMode,
                            isFavorite = uiState.favoriteIds.contains(contact.id),
                            onCall = { callAction(contact.phoneNumber) },
                            onCopy = {
                                copyPhoneToClipboard(context, contact.name, contact.phoneNumber)
                                onShowMessage("$copiedMsg: ${formatPhoneDisplay(contact.phoneNumber)}")
                            },
                            onToggleFavorite = { onToggleFavoriteContact(contact.id) },
                            onEdit = {
                                editingContact = contact
                                showEditorSheet = true
                            },
                            onDelete = { pendingDeleteContact = contact },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            } else {
                items(uiState.contacts, key = { it.id }) { contact ->
                    EmergencyContactCard(
                        contact = contact,
                        isAdminMode = isAdminMode,
                        isFavorite = uiState.favoriteIds.contains(contact.id),
                        onCall = { callAction(contact.phoneNumber) },
                        onCopy = {
                            copyPhoneToClipboard(context, contact.name, contact.phoneNumber)
                            onShowMessage("$copiedMsg: ${formatPhoneDisplay(contact.phoneNumber)}")
                        },
                        onToggleFavorite = { onToggleFavoriteContact(contact.id) },
                        onEdit = {
                            editingContact = contact
                            showEditorSheet = true
                        },
                        onDelete = { pendingDeleteContact = contact },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }

        if (isAdminMode) {
            ExtendedFloatingActionButton(
                onClick = {
                    editingContact = null
                    showEditorSheet = true
                },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("নতুন নম্বর") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .testTag("add_emergency_contact_fab"),
            )
        }
    }

    if (showEditorSheet) {
        AddEditEmergencyContactSheet(
            initialContact = editingContact,
            onDismiss = { showEditorSheet = false },
            onSave = { name, role, phone, category, location, availability ->
                onSaveContact(editingContact?.id, name, role, phone, category, location, availability)
                showEditorSheet = false
            },
        )
    }

    pendingDeleteContact?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteContact = null },
            title = { Text("নম্বরটি মুছে ফেলবেন?") },
            text = { Text("“${target.name}” (${formatPhoneDisplay(target.phoneNumber)}) তালিকা থেকে মুছে ফেলা হবে।") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteContact(target.id)
                        pendingDeleteContact = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = extraColors.emergency),
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteContact = null }) { Text("বাতিল") }
            },
        )
    }
}

@Composable
private fun EmergencyHeroBanner(onCall999: () -> Unit, modifier: Modifier = Modifier) {
    val extraColors = LocalAmarGramColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .aspectRatio(16f / 8.5f),
    ) {
        BundleAsyncImage(
            resId = R.drawable.img_emergency_banner,
            contentDescription = stringResource(R.string.cd_emergency_banner),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xE88E1111), Color(0xB89E1B1B), Color(0x22000000))
                    )
                )
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.fillMaxWidth(0.78f)) {
                InlineBadge(
                    text = "৭নং ঢলুয়া ইউনিয়ন • ২৪ ঘণ্টা",
                    containerColor = Color.White.copy(alpha = 0.22f),
                    contentColor = Color.White,
                    icon = Icons.Filled.Emergency,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "জরুরি যোগাযোগ",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "জনপ্রতিনিধি, ফায়ার সার্ভিস, দুর্যোগ বার্তা, স্বাস্থ্য ও পুলিশ হটলাইন",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = onCall999,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = extraColors.emergency),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier.testTag("emergency_sos_999_button"),
            ) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("৯৯৯ জরুরি কল করুন", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun QuickNationalHotlinesRow(onCallNumber: (String) -> Unit, modifier: Modifier = Modifier) {
    val extraColors = LocalAmarGramColors.current
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuickDialTile("ফায়ার", "16107", Icons.Outlined.LocalFireDepartment, extraColors.fireAccent, extraColors.fireContainer, { onCallNumber("16107") }, Modifier.weight(1f))
        QuickDialTile("দুর্যোগ", "10922", Icons.Outlined.WarningAmber, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer, { onCallNumber("10922") }, Modifier.weight(1f))
        QuickDialTile("স্বাস্থ্য", "16263", Icons.Outlined.LocalHospital, extraColors.hospitalAccent, extraColors.hospitalContainer, { onCallNumber("16263") }, Modifier.weight(1f))
        QuickDialTile("নারী/শিশু", "109", Icons.Outlined.SupportAgent, extraColors.helplineAccent, extraColors.helplineContainer, { onCallNumber("109") }, Modifier.weight(1f))
    }
}

@Composable
private fun QuickDialTile(
    title: String,
    number: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(number, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun CategorySectionHeader(category: EmergencyCategory, count: Int, modifier: Modifier = Modifier) {
    val extraColors = LocalAmarGramColors.current
    val (accent, container) = categoryColors(category, extraColors)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(shape = RoundedCornerShape(10.dp), color = container, modifier = Modifier.size(32.dp)) {
            Icon(categoryIcon(category), contentDescription = null, tint = accent, modifier = Modifier.padding(6.dp).size(20.dp))
        }
        Text(
            text = category.labelBn,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Text("${count}টি", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmergencyContactCard(
    contact: EmergencyContact,
    isAdminMode: Boolean,
    isFavorite: Boolean,
    onCall: () -> Unit,
    onCopy: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extraColors = LocalAmarGramColors.current
    val (accent, container) = categoryColors(contact.category, extraColors)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (contact.phoneNumber == "999" && contact.isNationalVerified) 1.5.dp else 1.dp,
            color = if (contact.phoneNumber == "999" && contact.isNationalVerified) {
                extraColors.emergency.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            },
        ),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = CircleShape, color = container, modifier = Modifier.size(46.dp)) {
                    Icon(categoryIcon(contact.category), contentDescription = null, tint = accent, modifier = Modifier.padding(11.dp).size(24.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(contact.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    if (contact.roleOrSubtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(contact.roleOrSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (contact.isNationalVerified) {
                            InlineBadge("সরকারি হটলাইন", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, icon = Icons.Outlined.Verified)
                        } else if (contact.isExampleLocal) {
                            InlineBadge("নম্বর বসান", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                        } else if (contact.noteOnly != null) {
                            InlineBadge(contact.noteOnly, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        InlineBadge(contact.availability, MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.onSurfaceVariant, icon = Icons.Outlined.Schedule)
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.cd_favorite_toggle),
                        tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (contact.location.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    Text(contact.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text(
                        text = formatPhoneDisplay(contact.phoneNumber),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.cd_copy_number), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                    if (isAdminMode) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.cd_edit_contact), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                        if (!contact.isNationalVerified) {
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_contact), tint = extraColors.emergency, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = onCall,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_call), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditEmergencyContactSheet(
    initialContact: EmergencyContact?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, EmergencyCategory, String, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initialContact?.name.orEmpty()) }
    var role by remember { mutableStateOf(initialContact?.roleOrSubtitle.orEmpty()) }
    var phone by remember { mutableStateOf(initialContact?.phoneNumber.orEmpty()) }
    var location by remember { mutableStateOf(initialContact?.location.orEmpty()) }
    var availability by remember { mutableStateOf(initialContact?.availability ?: "২৪ ঘণ্টা") }
    var selectedCategory by remember {
        mutableStateOf(initialContact?.category?.takeIf { it != EmergencyCategory.ALL } ?: EmergencyCategory.REPRESENTATIVE)
    }
    var errorText by remember { mutableStateOf<String?>(null) }
    val editableCategories = remember { EmergencyCategory.entries.filter { it != EmergencyCategory.ALL } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initialContact == null) "নতুন জরুরি নম্বর যোগ করুন" else "জরুরি নম্বর সম্পাদনা করুন",
                style = MaterialTheme.typography.headlineSmall,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(editableCategories) { cat ->
                    CategoryPillChip(cat.labelBn, selectedCategory == cat, { selectedCategory = cat }, leadingIcon = categoryIcon(cat))
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorText = null },
                label = { Text("প্রতিষ্ঠান বা ব্যক্তির নাম *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; errorText = null },
                label = { Text("ফোন নম্বর *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = role,
                onValueChange = { role = it },
                label = { Text("পদবি বা সেবার বিবরণ") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("এলাকা / ঠিকানা") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(value = availability, onValueChange = { availability = it }, label = { Text("সময়") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(0.8f))
            }
            AnimatedVisibility(visible = errorText != null) {
                Text(errorText.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(
                    onClick = {
                        val digits = phone.filter { it.isDigit() || it in '০'..'৯' }
                        when {
                            name.isBlank() -> errorText = "অনুগ্রহ করে নাম লিখুন।"
                            digits.length < 3 -> errorText = "সঠিক ফোন নম্বর লিখুন।"
                            else -> onSave(name, role, phone, selectedCategory, location, availability)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("সংরক্ষণ করুন") }
            }
        }
    }
}

private fun categoryIcon(category: EmergencyCategory): ImageVector = when (category) {
    EmergencyCategory.ALL -> Icons.Filled.Emergency
    EmergencyCategory.REPRESENTATIVE -> Icons.Outlined.AccountBalance
    EmergencyCategory.FIRE_SERVICE -> Icons.Outlined.LocalFireDepartment
    EmergencyCategory.POLICE -> Icons.Outlined.LocalPolice
    EmergencyCategory.HOSPITAL -> Icons.Outlined.LocalHospital
    EmergencyCategory.AMBULANCE -> Icons.Outlined.MedicalServices
    EmergencyCategory.DISASTER -> Icons.Outlined.WarningAmber
    EmergencyCategory.HELPLINE -> Icons.Outlined.SupportAgent
}

@Composable
private fun categoryColors(category: EmergencyCategory, extra: AmarGramExtendedColors): Pair<Color, Color> = when (category) {
    EmergencyCategory.REPRESENTATIVE -> extra.repAccent to extra.repContainer
    EmergencyCategory.FIRE_SERVICE -> extra.fireAccent to extra.fireContainer
    EmergencyCategory.POLICE -> extra.policeAccent to extra.policeContainer
    EmergencyCategory.HOSPITAL -> extra.hospitalAccent to extra.hospitalContainer
    EmergencyCategory.AMBULANCE -> extra.ambulanceAccent to extra.ambulanceContainer
    EmergencyCategory.DISASTER -> extra.fireAccent to MaterialTheme.colorScheme.tertiaryContainer
    EmergencyCategory.HELPLINE -> extra.helplineAccent to extra.helplineContainer
    EmergencyCategory.ALL -> extra.emergency to extra.emergencyContainer
}
