package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AmarGramRepository
import com.example.data.DefaultVillageData
import com.example.data.EmergencyCategory
import com.example.data.EmergencyContact
import com.example.data.ProductCategory
import com.example.data.ProductListing
import com.example.data.VillageCategory
import com.example.data.VillageNotice
import com.example.data.VillagePlace
import com.example.data.VillageStat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class EmergencyUiState(
    val selectedCategory: EmergencyCategory = EmergencyCategory.ALL,
    val searchQuery: String = "",
    val showFavoritesOnly: Boolean = false,
    val favoriteIds: Set<String> = emptySet(),
    val contacts: List<EmergencyContact> = emptyList(),
    val totalCount: Int = 0,
    val categoryCounts: Map<EmergencyCategory, Int> = emptyMap(),
)

data class MarketplaceUiState(
    val selectedCategory: ProductCategory = ProductCategory.ALL,
    val searchQuery: String = "",
    val hideSold: Boolean = false,
    val listings: List<ProductListing> = emptyList(),
    val totalCount: Int = 0,
    val userPostedCount: Int = 0,
)

data class VillageInfoUiState(
    val villageName: String = DefaultVillageData.villageName,
    val villageSubtitle: String = DefaultVillageData.villageSubtitle,
    val selectedCategory: VillageCategory = VillageCategory.ALL,
    val searchQuery: String = "",
    val stats: List<VillageStat> = DefaultVillageData.stats,
    val places: List<VillagePlace> = DefaultVillageData.villagePlaces,
    val notices: List<VillageNotice> = DefaultVillageData.villageNotices,
)

class AmarGramViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AmarGramRepository(application.applicationContext)

    private val _emergencyCategory = MutableStateFlow(EmergencyCategory.ALL)
    private val _emergencyQuery = MutableStateFlow("")
    private val _showFavoritesOnly = MutableStateFlow(false)

    private val _marketCategory = MutableStateFlow(ProductCategory.ALL)
    private val _marketQuery = MutableStateFlow("")
    private val _hideSold = MutableStateFlow(false)

    private val _villageCategory = MutableStateFlow(VillageCategory.ALL)
    private val _villageQuery = MutableStateFlow("")

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.loadAll()
            _isLoaded.value = true
        }
    }

    val emergencyState: StateFlow<EmergencyUiState> = combine(
        repository.emergencyContacts,
        repository.favoriteContactIds,
        _emergencyCategory,
        _emergencyQuery,
        _showFavoritesOnly,
    ) { allContacts, favIds, category, query, favOnly ->
        val trimmed = query.trim().lowercase()
        val counts = EmergencyCategory.entries.associateWith { cat ->
            if (cat == EmergencyCategory.ALL) allContacts.size
            else allContacts.count { it.category == cat }
        }
        val filtered = allContacts.filter { contact ->
            val matchesCat = category == EmergencyCategory.ALL || contact.category == category
            val matchesFav = !favOnly || favIds.contains(contact.id)
            val matchesQuery = trimmed.isEmpty() ||
                contact.name.lowercase().contains(trimmed) ||
                contact.roleOrSubtitle.lowercase().contains(trimmed) ||
                contact.phoneNumber.lowercase().contains(trimmed) ||
                contact.location.lowercase().contains(trimmed) ||
                contact.category.labelBn.lowercase().contains(trimmed)
            matchesCat && matchesFav && matchesQuery
        }.sortedWith(
            compareByDescending<EmergencyContact> { favIds.contains(it.id) }
                .thenByDescending { it.phoneNumber == "999" }
                .thenByDescending { it.isNationalVerified }
        )

        EmergencyUiState(
            selectedCategory = category,
            searchQuery = query,
            showFavoritesOnly = favOnly,
            favoriteIds = favIds,
            contacts = filtered,
            totalCount = allContacts.size,
            categoryCounts = counts,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EmergencyUiState(),
    )

    val marketplaceState: StateFlow<MarketplaceUiState> = combine(
        repository.products,
        _marketCategory,
        _marketQuery,
        _hideSold,
    ) { allListings, category, query, hideSold ->
        val trimmed = query.trim().lowercase()
        val filtered = allListings.filter { item ->
            val matchesCat = category == ProductCategory.ALL || item.category == category
            val matchesSold = !hideSold || !item.isSold
            val matchesQuery = trimmed.isEmpty() ||
                item.title.lowercase().contains(trimmed) ||
                item.description.lowercase().contains(trimmed) ||
                item.sellerName.lowercase().contains(trimmed) ||
                item.sellerLocation.lowercase().contains(trimmed) ||
                item.category.labelBn.lowercase().contains(trimmed)
            matchesCat && matchesSold && matchesQuery
        }
        MarketplaceUiState(
            selectedCategory = category,
            searchQuery = query,
            hideSold = hideSold,
            listings = filtered,
            totalCount = allListings.size,
            userPostedCount = allListings.count { it.isUserPosted },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MarketplaceUiState(),
    )

    val villageInfoState: StateFlow<VillageInfoUiState> = combine(
        _villageCategory,
        _villageQuery,
    ) { category, query ->
        val trimmed = query.trim().lowercase()
        val filteredPlaces = repository.villagePlaces.filter { place ->
            val matchesCat = category == VillageCategory.ALL || place.category == category
            val matchesQuery = trimmed.isEmpty() ||
                place.name.lowercase().contains(trimmed) ||
                place.description.lowercase().contains(trimmed) ||
                place.address.lowercase().contains(trimmed) ||
                place.category.labelBn.lowercase().contains(trimmed)
            matchesCat && matchesQuery
        }
        VillageInfoUiState(
            selectedCategory = category,
            searchQuery = query,
            places = filteredPlaces,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VillageInfoUiState(),
    )

    fun selectEmergencyCategory(category: EmergencyCategory) {
        _emergencyCategory.value = category
    }

    fun updateEmergencyQuery(query: String) {
        _emergencyQuery.value = query
    }

    fun toggleShowFavoritesOnly() {
        _showFavoritesOnly.value = !_showFavoritesOnly.value
    }

    fun toggleFavoriteContact(contactId: String) {
        viewModelScope.launch {
            repository.toggleFavoriteContact(contactId)
        }
    }

    fun saveEmergencyContact(
        existingId: String?,
        name: String,
        role: String,
        phone: String,
        category: EmergencyCategory,
        location: String,
        availability: String,
    ) {
        viewModelScope.launch {
            val isNew = existingId == null
            val existing = existingId?.let { id ->
                repository.emergencyContacts.value.firstOrNull { it.id == id }
            }
            val contact = EmergencyContact(
                id = existingId ?: "em_custom_${UUID.randomUUID()}",
                name = name.trim(),
                roleOrSubtitle = role.trim(),
                phoneNumber = phone.trim(),
                category = category,
                location = location.trim().ifEmpty { "সবুজপুর গ্রাম" },
                availability = availability.trim().ifEmpty { "২৪ ঘণ্টা" },
                isNationalVerified = existing?.isNationalVerified ?: false,
                isCustom = existing?.isCustom ?: isNew,
                isExampleLocal = false,
            )
            repository.upsertEmergencyContact(contact)
            _snackbarMessage.tryEmit(
                if (isNew) "নতুন জরুরি নম্বর যোগ করা হয়েছে" else "নম্বরটি সফলভাবে আপডেট হয়েছে"
            )
        }
    }

    fun deleteEmergencyContact(contactId: String) {
        viewModelScope.launch {
            repository.deleteEmergencyContact(contactId)
            _snackbarMessage.tryEmit("যোগাযোগটি মুছে ফেলা হয়েছে")
        }
    }

    fun selectMarketCategory(category: ProductCategory) {
        _marketCategory.value = category
    }

    fun updateMarketQuery(query: String) {
        _marketQuery.value = query
    }

    fun toggleHideSold() {
        _hideSold.value = !_hideSold.value
    }

    fun postProduct(
        title: String,
        description: String,
        priceTaka: Int,
        unit: String,
        category: ProductCategory,
        sellerName: String,
        sellerPhone: String,
        sellerLocation: String,
        pickedImageUri: Uri?,
    ) {
        viewModelScope.launch {
            repository.addProduct(
                title = title,
                description = description,
                priceTaka = priceTaka,
                unit = unit,
                category = category,
                sellerName = sellerName,
                sellerPhone = sellerPhone,
                sellerLocation = sellerLocation,
                pickedImageUri = pickedImageUri,
            )
            _marketCategory.value = ProductCategory.ALL
            _snackbarMessage.tryEmit("আপনার পণ্য মার্কেটপ্লেসে পোস্ট হয়েছে")
        }
    }

    fun toggleProductSold(productId: String) {
        viewModelScope.launch {
            repository.toggleProductSold(productId)
            _snackbarMessage.tryEmit("পণ্যের অবস্থা আপডেট হয়েছে")
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
            _snackbarMessage.tryEmit("পণ্যটি মুছে ফেলা হয়েছে")
        }
    }

    fun selectVillageCategory(category: VillageCategory) {
        _villageCategory.value = category
    }

    fun updateVillageQuery(query: String) {
        _villageQuery.value = query
    }

    fun showMessage(message: String) {
        _snackbarMessage.tryEmit(message)
    }
}
