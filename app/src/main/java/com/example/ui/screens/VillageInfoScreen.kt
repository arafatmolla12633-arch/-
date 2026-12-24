package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UnionProfile
import com.example.data.VillageCategory
import com.example.data.VillagePlace
import com.example.data.VillagePopulationEntry
import com.example.ui.components.AmarGramSearchBar
import com.example.ui.components.CategoryPillChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineBadge
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.convertBengaliDigitsToAscii
import com.example.ui.components.formatPhoneDisplay
import com.example.ui.components.openPhoneDialer
import com.example.ui.viewmodel.VillageInfoUiState

@Composable
fun VillageInfoScreen(
    uiState: VillageInfoUiState,
    isAdminMode: Boolean,
    onSelectCategory: (VillageCategory) -> Unit,
    onQueryChange: (String) -> Unit,
    onVillagePopQueryChange: (String) -> Unit,
    onSaveProfile: (UnionProfile) -> Unit,
    onSavePlace: (String?, String, VillageCategory, String, String, String, String) -> Unit,
    onDeletePlace: (String) -> Unit,
    onSaveVillagePop: (String?, Int, String, String, String, String) -> Unit,
    onDeleteVillagePop: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dialerUnavailableMsg = stringResource(R.string.msg_dialer_unavailable)

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Directory, 1=31 Villages, 2=Profile
    var showPlaceSheet by remember { mutableStateOf(false) }
    var editingPlace by remember { mutableStateOf<VillagePlace?>(null) }
    var showVillageSheet by remember { mutableStateOf(false) }
    var editingVillage by remember { mutableStateOf<VillagePopulationEntry?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp).align(Alignment.TopCenter)) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                val tabs = listOf("প্রতিষ্ঠান", "৩১টি গ্রাম", "পরিচিতি")
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, maxLines = 1) },
                    )
                }
            }

            when (selectedTab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        AmarGramSearchBar(uiState.searchQuery, onQueryChange, "বাজার, স্কুল, মসজিদ, আশ্রয়কেন্দ্র খুঁজুন...", "village_info_search_input")
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VillageCategory.entries) { category ->
                                CategoryPillChip(category.labelBn, uiState.selectedCategory == category, { onSelectCategory(category) }, leadingIcon = villageCategoryIcon(category))
                            }
                        }
                    }
                    if (uiState.places.isEmpty()) {
                        item { EmptyStateCard(Icons.Outlined.LocationCity, "কোনো প্রতিষ্ঠান পাওয়া যায়নি", "নিচের ‘+ তথ্য যোগ’ বাটন থেকে নতুন প্রতিষ্ঠান যুক্ত করুন।") }
                    } else {
                        items(uiState.places, key = { it.id }) { place ->
                            VillagePlaceCard(
                                place = place,
                                isAdminMode = isAdminMode,
                                onCall = { openPhoneDialer(context, it) { onShowMessage(dialerUnavailableMsg) } },
                                onEdit = { editingPlace = place; showPlaceSheet = true },
                                onDelete = { onDeletePlace(place.id) },
                            )
                        }
                    }
                }

                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        AmarGramSearchBar(uiState.villagePopSearchQuery, onVillagePopQueryChange, "গ্রামের নাম বা ক্রম দিয়ে খুঁজুন...", "village_pop_search_input")
                    }
                    item {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("গ্রামের নাম", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.6f))
                                Text("পুরুষ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
                                Text("মহিলা", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
                                Text("মোট", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                            }
                        }
                    }
                    items(uiState.villagePopulations, key = { it.id }) { v ->
                        val rowContent: @Composable () -> Unit = {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${v.serial}. ${v.name}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.6f))
                                Text(v.male, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.7f))
                                Text(v.female, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.7f))
                                Text(v.total, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                            }
                        }
                        if (isAdminMode) {
                            Surface(
                                onClick = { editingVillage = v; showVillageSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                                content = rowContent,
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                                content = rowContent,
                            )
                        }
                    }
                }

                2 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        val p = uiState.profile
                        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(p.unionName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
                                    if (isAdminMode) {
                                        IconButton(onClick = { showProfileSheet = true }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "তথ্য সম্পাদনা", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                    }
                                }
                                Text(p.locationSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f))
                            }
                        }
                    }
                    item {
                        val p = uiState.profile
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeaderRow(
                                    "মৌলিক পরিসংখ্যান",
                                    if (isAdminMode) "সম্পাদনা" else null,
                                    if (isAdminMode) ({ showProfileSheet = true }) else null,
                                )
                                InfoPairRow("মোট জনসংখ্যা", "${p.totalPopulation} (${p.maleFemaleBreakdown})")
                                InfoPairRow("মোট পরিবার / খানা", p.totalFamilies)
                                InfoPairRow("আয়তন ও জনঘনত্ব", p.areaInfo)
                                InfoPairRow("ওয়ার্ড, গ্রাম ও মৌজা", p.wardsVillagesMouzas)
                                InfoPairRow("শিক্ষার হার", p.literacyRate)
                                InfoPairRow("স্থাপনাকাল", p.establishedYear)
                                InfoPairRow("যাতায়াত ব্যবস্থা", p.transportInfo)
                                InfoPairRow("স্বাস্থ্যসেবা", p.healthNote)
                                InfoPairRow("তথ্যসূত্র", p.dataSource)
                            }
                        }
                    }
                }
            }
        }

        if (isAdminMode) {
            ExtendedFloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> { editingPlace = null; showPlaceSheet = true }
                        1 -> { editingVillage = null; showVillageSheet = true }
                        else -> showProfileSheet = true
                    }
                },
                icon = { Icon(if (selectedTab == 2) Icons.Outlined.Edit else Icons.Filled.Add, contentDescription = null) },
                text = {
                    Text(
                        when (selectedTab) {
                            0 -> "প্রতিষ্ঠান যোগ"
                            1 -> "গ্রাম যোগ"
                            else -> "তথ্য সম্পাদনা"
                        }
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp),
            )
        }
    }

    if (showPlaceSheet) {
        EditPlaceSheet(editingPlace, { showPlaceSheet = false }) { name, cat, desc, addr, hours, phone ->
            onSavePlace(editingPlace?.id, name, cat, desc, addr, hours, phone)
            showPlaceSheet = false
        }
    }
    if (showVillageSheet) {
        EditVillagePopSheet(
            initial = editingVillage,
            nextSerial = (uiState.villagePopulations.maxOfOrNull { it.serial } ?: 31) + 1,
            onDismiss = { showVillageSheet = false },
            onSave = { serial, name, male, female, total ->
                onSaveVillagePop(editingVillage?.id, serial, name, male, female, total)
                showVillageSheet = false
            },
            onDelete = editingVillage?.let { v -> { onDeleteVillagePop(v.id); showVillageSheet = false } },
        )
    }
    if (showProfileSheet) {
        EditUnionProfileSheet(uiState.profile, { showProfileSheet = false }) { updated ->
            onSaveProfile(updated)
            showProfileSheet = false
        }
    }
}

@Composable
private fun InfoPairRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun VillagePlaceCard(place: VillagePlace, isAdminMode: Boolean, onCall: (String) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(42.dp)) {
                    Icon(villageCategoryIcon(place.category), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(9.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(place.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    InlineBadge(place.category.labelBn, MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isAdminMode) {
                    IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                }
            }
            Text(place.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Text(place.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Text(place.hours, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                place.phoneNumber?.let { phone ->
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(onClick = { onCall(phone) }, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.primary)) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(formatPhoneDisplay(phone), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPlaceSheet(initial: VillagePlace?, onDismiss: () -> Unit, onSave: (String, VillageCategory, String, String, String, String) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category?.takeIf { it != VillageCategory.ALL } ?: VillageCategory.GOVT) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var addr by remember { mutableStateOf(initial?.address.orEmpty()) }
    var hours by remember { mutableStateOf(initial?.hours.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phoneNumber.orEmpty()) }
    val cats = remember { VillageCategory.entries.filter { it != VillageCategory.ALL } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (initial == null) "নতুন প্রতিষ্ঠান যোগ করুন" else "প্রতিষ্ঠান সম্পাদনা", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cats) { cat -> CategoryPillChip(cat.labelBn, category == cat, { category = cat }) }
            }
            OutlinedTextField(name, { name = it }, label = { Text("নাম *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(desc, { desc = it }, label = { Text("বিস্তারিত বিবরণ") }, minLines = 3, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(addr, { addr = it }, label = { Text("ঠিকানা / এলাকা") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(hours, { hours = it }, label = { Text("সময়সূচি") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(phone, { phone = it }, label = { Text("ফোন (ঐচ্ছিক)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(onClick = { if (name.isNotBlank()) onSave(name, category, desc, addr, hours, phone) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("সেভ করুন") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditVillagePopSheet(
    initial: VillagePopulationEntry?,
    nextSerial: Int,
    onDismiss: () -> Unit,
    onSave: (Int, String, String, String, String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var serial by remember { mutableStateOf((initial?.serial ?: nextSerial).toString()) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var male by remember { mutableStateOf(initial?.male.orEmpty()) }
    var female by remember { mutableStateOf(initial?.female.orEmpty()) }
    var total by remember { mutableStateOf(initial?.total.orEmpty()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (initial == null) "নতুন গ্রাম যোগ করুন" else "গ্রামের তথ্য সম্পাদনা", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(serial, { serial = it }, label = { Text("ক্রম") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(0.4f))
                OutlinedTextField(name, { name = it }, label = { Text("গ্রামের নাম *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(male, { male = it }, label = { Text("পুরুষ") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(female, { female = it }, label = { Text("মহিলা") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(total, { total = it }, label = { Text("মোট") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onDelete != null) {
                    OutlinedButton(onClick = onDelete, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন")
                    }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val s = convertBengaliDigitsToAscii(serial).filter { it.isDigit() }.toIntOrNull() ?: nextSerial
                            onSave(s, name, male, female, total)
                        }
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
private fun EditUnionProfileSheet(profile: UnionProfile, onDismiss: () -> Unit, onSave: (UnionProfile) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(profile.unionName) }
    var subtitle by remember { mutableStateOf(profile.locationSubtitle) }
    var pop by remember { mutableStateOf(profile.totalPopulation) }
    var mf by remember { mutableStateOf(profile.maleFemaleBreakdown) }
    var families by remember { mutableStateOf(profile.totalFamilies) }
    var area by remember { mutableStateOf(profile.areaInfo) }
    var wvm by remember { mutableStateOf(profile.wardsVillagesMouzas) }
    var literacy by remember { mutableStateOf(profile.literacyRate) }
    var est by remember { mutableStateOf(profile.establishedYear) }
    var transport by remember { mutableStateOf(profile.transportInfo) }
    var health by remember { mutableStateOf(profile.healthNote) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ইউনিয়নের মূল তথ্য সম্পাদনা", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(name, { name = it }, label = { Text("ইউনিয়নের নাম") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(subtitle, { subtitle = it }, label = { Text("উপজেলা, জেলা ও বিভাগ") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(pop, { pop = it }, label = { Text("মোট জনসংখ্যা") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(mf, { mf = it }, label = { Text("পুরুষ ও নারী") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(families, { families = it }, label = { Text("মোট পরিবার") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(area, { area = it }, label = { Text("আয়তন ও জনঘনত্ব") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(wvm, { wvm = it }, label = { Text("ওয়ার্ড, গ্রাম ও মৌজা") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(literacy, { literacy = it }, label = { Text("শিক্ষার হার") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(est, { est = it }, label = { Text("স্থাপনাকাল") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(transport, { transport = it }, label = { Text("যাতায়াত ব্যবস্থা") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(health, { health = it }, label = { Text("স্বাস্থ্যসেবা তথ্য") }, minLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("বাতিল") }
                Button(
                    onClick = { onSave(profile.copy(unionName = name, locationSubtitle = subtitle, totalPopulation = pop, maleFemaleBreakdown = mf, totalFamilies = families, areaInfo = area, wardsVillagesMouzas = wvm, literacyRate = literacy, establishedYear = est, transportInfo = transport, healthNote = health)) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("সেভ করুন") }
            }
        }
    }
}

private fun villageCategoryIcon(category: VillageCategory): ImageVector = when (category) {
    VillageCategory.ALL -> Icons.Outlined.LocationCity
    VillageCategory.MARKET -> Icons.Outlined.Storefront
    VillageCategory.EDUCATION -> Icons.Outlined.School
    VillageCategory.HEALTH -> Icons.Outlined.LocalHospital
    VillageCategory.RELIGIOUS -> Icons.Outlined.Mosque
    VillageCategory.GOVT -> Icons.Outlined.AccountBalance
    VillageCategory.DISASTER -> Icons.Outlined.WarningAmber
    VillageCategory.TOURISM -> Icons.Outlined.Landscape
    VillageCategory.TRANSPORT -> Icons.Outlined.DirectionsBus
}
