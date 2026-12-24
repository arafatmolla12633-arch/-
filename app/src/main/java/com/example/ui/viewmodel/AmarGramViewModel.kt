package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AmarGramRepository
import com.example.data.CourierBooking
import com.example.data.CourierProfile
import com.example.data.CourierRate
import com.example.data.DefaultVillageData
import com.example.data.EmergencyCategory
import com.example.data.EmergencyContact
import com.example.data.MarketplaceOrder
import com.example.data.ProductCategory
import com.example.data.ProductListing
import com.example.data.PostFeeling
import com.example.data.ShopCategory
import com.example.data.ShopStall
import com.example.data.SocialMessage
import com.example.data.SocialPost
import com.example.data.SocialProfile
import com.example.data.UnionProfile
import com.example.data.VillageCategory
import com.example.data.VillageNotice
import com.example.data.VillagePlace
import com.example.data.VillagePopulationEntry
import com.example.data.VillageStat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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
    val selectedShopCategory: ShopCategory = ShopCategory.ALL,
    val searchQuery: String = "",
    val hideSold: Boolean = false,
    val listings: List<ProductListing> = emptyList(),
    val allListings: List<ProductListing> = emptyList(),
    val shops: List<ShopStall> = emptyList(),
    val allShops: List<ShopStall> = emptyList(),
    val orders: List<MarketplaceOrder> = emptyList(),
    val totalCount: Int = 0,
    val userPostedCount: Int = 0,
)

data class VillageInfoUiState(
    val profile: UnionProfile = DefaultVillageData.defaultUnionProfile,
    val selectedCategory: VillageCategory = VillageCategory.ALL,
    val searchQuery: String = "",
    val villagePopSearchQuery: String = "",
    val stats: List<VillageStat> = DefaultVillageData.defaultStats,
    val places: List<VillagePlace> = DefaultVillageData.defaultVillagePlaces,
    val allPlaces: List<VillagePlace> = DefaultVillageData.defaultVillagePlaces,
    val villagePopulations: List<VillagePopulationEntry> = DefaultVillageData.defaultVillagePopulationList,
    val notices: List<VillageNotice> = DefaultVillageData.defaultNotices,
)

data class CourierUiState(
    val profile: CourierProfile = DefaultVillageData.defaultCourierProfile,
    val rates: List<CourierRate> = DefaultVillageData.defaultCourierRates,
    val bookings: List<CourierBooking> = emptyList(),
)

data class SocialUiState(
    val profiles: List<SocialProfile> = DefaultVillageData.defaultSocialProfiles,
    val currentProfile: SocialProfile = DefaultVillageData.defaultSocialProfiles.first(),
    val posts: List<SocialPost> = DefaultVillageData.defaultSocialPosts,
    val messages: List<SocialMessage> = emptyList(),
)

class AmarGramViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AmarGramRepository(application.applicationContext)

    private val _emergencyCategory = MutableStateFlow(EmergencyCategory.ALL)
    private val _emergencyQuery = MutableStateFlow("")
    private val _showFavoritesOnly = MutableStateFlow(false)

    private val _marketCategory = MutableStateFlow(ProductCategory.ALL)
    private val _shopCategory = MutableStateFlow(ShopCategory.ALL)
    private val _marketQuery = MutableStateFlow("")
    private val _hideSold = MutableStateFlow(false)

    private val _villageCategory = MutableStateFlow(VillageCategory.ALL)
    private val _villageQuery = MutableStateFlow("")
    private val _villagePopQuery = MutableStateFlow("")

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    init {
        viewModelScope.launch { repository.loadAll() }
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
                .thenByDescending { it.phoneNumber == "999" && it.isNationalVerified }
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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EmergencyUiState())

    val marketplaceState: StateFlow<MarketplaceUiState> = combine(
        combine(repository.products, repository.shops, repository.orders) { p, s, o -> Triple(p, s, o) },
        combine(_marketCategory, _shopCategory, _marketQuery, _hideSold) { mc, sc, q, hs ->
            listOf(mc, sc, q, hs)
        },
    ) { (allProducts, allShops, allOrders), filters ->
        val marketCat = filters[0] as ProductCategory
        val shopCat = filters[1] as ShopCategory
        val query = filters[2] as String
        val hideSold = filters[3] as Boolean
        val trimmed = query.trim().lowercase()

        val filteredProducts = allProducts.filter { item ->
            val matchesCat = marketCat == ProductCategory.ALL || item.category == marketCat
            val matchesSold = !hideSold || !item.isSold
            val matchesQuery = trimmed.isEmpty() ||
                item.title.lowercase().contains(trimmed) ||
                item.description.lowercase().contains(trimmed) ||
                item.sellerName.lowercase().contains(trimmed) ||
                item.sellerLocation.lowercase().contains(trimmed) ||
                (item.shopName?.lowercase()?.contains(trimmed) == true) ||
                item.category.labelBn.lowercase().contains(trimmed)
            matchesCat && matchesSold && matchesQuery
        }

        val filteredShops = allShops.filter { shop ->
            val matchesCat = shopCat == ShopCategory.ALL || shop.category == shopCat
            val matchesQuery = trimmed.isEmpty() ||
                shop.name.lowercase().contains(trimmed) ||
                shop.ownerName.lowercase().contains(trimmed) ||
                shop.marketLocation.lowercase().contains(trimmed) ||
                shop.description.lowercase().contains(trimmed) ||
                shop.category.labelBn.lowercase().contains(trimmed)
            matchesCat && matchesQuery
        }

        MarketplaceUiState(
            selectedCategory = marketCat,
            selectedShopCategory = shopCat,
            searchQuery = query,
            hideSold = hideSold,
            listings = filteredProducts,
            allListings = allProducts,
            shops = filteredShops,
            allShops = allShops,
            orders = allOrders,
            totalCount = allProducts.size,
            userPostedCount = allProducts.count { it.isUserPosted },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MarketplaceUiState())

    val villageInfoState: StateFlow<VillageInfoUiState> = combine(
        combine(
            repository.unionProfile,
            repository.villageStats,
            repository.villagePopulations,
            repository.villagePlaces,
            repository.villageNotices,
        ) { profile, stats, pops, places, notices ->
            UnionDataBundle(profile, stats, pops, places, notices)
        },
        combine(_villageCategory, _villageQuery, _villagePopQuery) { cat, q, pq ->
            Triple(cat, q, pq)
        },
    ) { bundle, (category, query, popQuery) ->
        val trimmed = query.trim().lowercase()
        val filteredPlaces = bundle.places.filter { place ->
            val matchesCat = category == VillageCategory.ALL || place.category == category
            val matchesQuery = trimmed.isEmpty() ||
                place.name.lowercase().contains(trimmed) ||
                place.description.lowercase().contains(trimmed) ||
                place.address.lowercase().contains(trimmed) ||
                place.category.labelBn.lowercase().contains(trimmed)
            matchesCat && matchesQuery
        }
        val popTrimmed = popQuery.trim().lowercase()
        val filteredPops = bundle.pops.filter { v ->
            popTrimmed.isEmpty() || v.name.lowercase().contains(popTrimmed) || v.serial.toString().contains(popTrimmed)
        }
        VillageInfoUiState(
            profile = bundle.profile,
            selectedCategory = category,
            searchQuery = query,
            villagePopSearchQuery = popQuery,
            stats = bundle.stats,
            places = filteredPlaces,
            allPlaces = bundle.places,
            villagePopulations = filteredPops,
            notices = bundle.notices,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VillageInfoUiState())

    val courierState: StateFlow<CourierUiState> = combine(
        repository.courierProfile,
        repository.courierRates,
        repository.courierBookings,
    ) { profile, rates, bookings ->
        CourierUiState(profile = profile, rates = rates, bookings = bookings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CourierUiState())

    val socialState: StateFlow<SocialUiState> = combine(
        repository.socialProfiles,
        repository.socialPosts,
        repository.socialMessages,
    ) { profiles, posts, messages ->
        val safeProfiles = profiles.ifEmpty { DefaultVillageData.defaultSocialProfiles }
        val active = safeProfiles.firstOrNull { it.isCurrentUser } ?: safeProfiles.first()
        SocialUiState(
            profiles = safeProfiles,
            currentProfile = active,
            posts = posts,
            messages = messages,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SocialUiState())

    // Union Info Actions
    fun selectVillageCategory(category: VillageCategory) { _villageCategory.value = category }
    fun updateVillageQuery(query: String) { _villageQuery.value = query }
    fun updateVillagePopQuery(query: String) { _villagePopQuery.value = query }

    fun saveUnionProfile(profile: UnionProfile) {
        viewModelScope.launch {
            repository.saveUnionProfile(profile)
            _snackbarMessage.tryEmit("ইউনিয়নের মূল তথ্য আপডেট হয়েছে")
        }
    }

    fun saveStat(existingId: String?, label: String, value: String, subLabel: String) {
        viewModelScope.launch {
            repository.upsertStat(
                VillageStat(
                    id = existingId ?: "st_${UUID.randomUUID()}",
                    label = label.trim(),
                    value = value.trim(),
                    subLabel = subLabel.trim(),
                )
            )
            _snackbarMessage.tryEmit(if (existingId == null) "নতুন তথ্য যোগ হয়েছে" else "তথ্য আপডেট হয়েছে")
        }
    }

    fun deleteStat(id: String) {
        viewModelScope.launch {
            repository.deleteStat(id)
            _snackbarMessage.tryEmit("তথ্যটি মুছে ফেলা হয়েছে")
        }
    }

    fun saveVillagePopulation(existingId: String?, serial: Int, name: String, male: String, female: String, total: String) {
        viewModelScope.launch {
            repository.upsertVillagePopulation(
                VillagePopulationEntry(
                    id = existingId ?: "v_${UUID.randomUUID()}",
                    serial = serial,
                    name = name.trim(),
                    male = male.trim().ifEmpty { "0" },
                    female = female.trim().ifEmpty { "0" },
                    total = total.trim().ifEmpty { "0" },
                )
            )
            _snackbarMessage.tryEmit(if (existingId == null) "নতুন গ্রাম যোগ হয়েছে" else "গ্রামের তথ্য আপডেট হয়েছে")
        }
    }

    fun deleteVillagePopulation(id: String) {
        viewModelScope.launch {
            repository.deleteVillagePopulation(id)
            _snackbarMessage.tryEmit("গ্রামের তথ্য মুছে ফেলা হয়েছে")
        }
    }

    fun savePlace(
        existingId: String?,
        name: String,
        category: VillageCategory,
        description: String,
        address: String,
        hours: String,
        phone: String,
    ) {
        viewModelScope.launch {
            repository.upsertPlace(
                VillagePlace(
                    id = existingId ?: "vp_${UUID.randomUUID()}",
                    name = name.trim(),
                    category = category,
                    description = description.trim(),
                    address = address.trim().ifEmpty { "৭নং ঢলুয়া ইউনিয়ন" },
                    hours = hours.trim().ifEmpty { "প্রযোজ্য সময় অনুযায়ী" },
                    phoneNumber = phone.trim().takeIf { it.isNotBlank() },
                    isCustom = true,
                )
            )
            _snackbarMessage.tryEmit(if (existingId == null) "নতুন প্রতিষ্ঠান যোগ হয়েছে" else "তথ্য আপডেট হয়েছে")
        }
    }

    fun deletePlace(id: String) {
        viewModelScope.launch {
            repository.deletePlace(id)
            _snackbarMessage.tryEmit("প্রতিষ্ঠানটি মুছে ফেলা হয়েছে")
        }
    }

    fun saveNotice(existingId: String?, title: String, body: String, tag: String, dateLabel: String, isUrgent: Boolean) {
        viewModelScope.launch {
            repository.upsertNotice(
                VillageNotice(
                    id = existingId ?: "nt_${UUID.randomUUID()}",
                    title = title.trim(),
                    body = body.trim(),
                    dateLabel = dateLabel.trim().ifEmpty { "আজ" },
                    tag = tag.trim().ifEmpty { "নোটিশ" },
                    isUrgent = isUrgent,
                )
            )
            _snackbarMessage.tryEmit(if (existingId == null) "নতুন নোটিশ প্রকাশ হয়েছে" else "নোটিশ আপডেট হয়েছে")
        }
    }

    fun deleteNotice(id: String) {
        viewModelScope.launch {
            repository.deleteNotice(id)
            _snackbarMessage.tryEmit("নোটিশটি মুছে ফেলা হয়েছে")
        }
    }

    // Emergency Actions
    fun selectEmergencyCategory(category: EmergencyCategory) { _emergencyCategory.value = category }
    fun updateEmergencyQuery(query: String) { _emergencyQuery.value = query }
    fun toggleShowFavoritesOnly() { _showFavoritesOnly.value = !_showFavoritesOnly.value }

    fun toggleFavoriteContact(contactId: String) {
        viewModelScope.launch { repository.toggleFavoriteContact(contactId) }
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
                location = location.trim().ifEmpty { "৭নং ঢলুয়া ইউনিয়ন" },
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

    // Marketplace & Shops Actions
    fun selectMarketCategory(category: ProductCategory) { _marketCategory.value = category }
    fun selectShopCategory(category: ShopCategory) { _shopCategory.value = category }
    fun updateMarketQuery(query: String) { _marketQuery.value = query }
    fun toggleHideSold() { _hideSold.value = !_hideSold.value }

    fun saveShop(
        existingId: String?,
        name: String,
        ownerName: String,
        category: ShopCategory,
        marketLocation: String,
        phoneNumber: String,
        description: String,
        openHours: String,
        pickedImageUri: Uri?,
    ) {
        viewModelScope.launch {
            repository.upsertShop(
                existingId, name, ownerName, category, marketLocation, phoneNumber, description, openHours, pickedImageUri
            )
            _snackbarMessage.tryEmit(if (existingId == null) "আপনার নতুন অনলাইন স্টল খোলা হয়েছে!" else "দোকানের তথ্য আপডেট হয়েছে")
        }
    }

    fun deleteShop(shopId: String) {
        viewModelScope.launch {
            repository.deleteShop(shopId)
            _snackbarMessage.tryEmit("দোকানটি মুছে ফেলা হয়েছে")
        }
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
        shopId: String?,
        shopName: String?,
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
                shopId = shopId,
                shopName = shopName,
                pickedImageUri = pickedImageUri,
            )
            _marketCategory.value = ProductCategory.ALL
            _snackbarMessage.tryEmit(
                if (shopName != null) "“$shopName” দোকানে পণ্যটি যোগ হয়েছে" else "আপনার পণ্য মার্কেটপ্লেসে পোস্ট হয়েছে"
            )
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

    fun placeOrder(
        product: ProductListing,
        quantity: Int,
        useFastCourier: Boolean,
        buyerName: String,
        buyerPhone: String,
        deliveryAddress: String,
        note: String,
    ) {
        viewModelScope.launch {
            val fee = if (useFastCourier) repository.courierProfile.value.insideUnionFee else 0
            repository.placeOrder(
                product = product,
                quantity = quantity,
                useFastCourier = useFastCourier,
                deliveryFeeTaka = fee,
                buyerName = buyerName,
                buyerPhone = buyerPhone,
                deliveryAddress = deliveryAddress,
                note = note,
            )
            _snackbarMessage.tryEmit(
                if (useFastCourier) {
                    "অর্ডার সম্পন্ন! ফাস্ট মার্কেট কুরিয়ার বুকিং তৈরি হয়েছে"
                } else {
                    "অর্ডার সম্পন্ন! বিক্রেতার সাথে সরাসরি যোগাযোগ করুন"
                }
            )
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            repository.deleteOrder(orderId)
            _snackbarMessage.tryEmit("অর্ডারটি মুছে ফেলা হয়েছে")
        }
    }

    // Courier Actions
    fun saveCourierProfile(profile: CourierProfile) {
        viewModelScope.launch {
            repository.saveCourierProfile(profile.copy(isConfiguredByUser = true))
            _snackbarMessage.tryEmit("ফাস্ট মার্কেট কুরিয়ার তথ্য সেভ হয়েছে")
        }
    }

    fun saveCourierRate(existingId: String?, routeName: String, deliveryTime: String, feeTaka: Int, weightNote: String) {
        viewModelScope.launch {
            repository.upsertCourierRate(
                CourierRate(
                    id = existingId ?: "cr_${UUID.randomUUID()}",
                    routeName = routeName.trim(),
                    deliveryTime = deliveryTime.trim(),
                    feeTaka = feeTaka,
                    weightNote = weightNote.trim(),
                )
            )
            _snackbarMessage.tryEmit(if (existingId == null) "নতুন কুরিয়ার রেট যোগ হয়েছে" else "রেট আপডেট হয়েছে")
        }
    }

    fun deleteCourierRate(rateId: String) {
        viewModelScope.launch {
            repository.deleteCourierRate(rateId)
            _snackbarMessage.tryEmit("রেটটি মুছে ফেলা হয়েছে")
        }
    }

    fun bookCourierParcel(
        senderName: String,
        senderPhone: String,
        senderAddress: String,
        receiverName: String,
        receiverPhone: String,
        receiverAddress: String,
        parcelDetails: String,
        weightText: String,
        codAmountTaka: Int,
        deliveryFeeTaka: Int,
        note: String,
    ) {
        viewModelScope.launch {
            val booking = repository.addCourierBooking(
                senderName, senderPhone, senderAddress,
                receiverName, receiverPhone, receiverAddress,
                parcelDetails, weightText, codAmountTaka, deliveryFeeTaka, note
            )
            _snackbarMessage.tryEmit("পার্সেল বুক হয়েছে! ট্র্যাকিং: ${booking.trackingCode}")
        }
    }

    fun advanceBookingStatus(bookingId: String) {
        viewModelScope.launch {
            repository.advanceBookingStatus(bookingId)
            _snackbarMessage.tryEmit("পার্সেলের অবস্থা আপডেট হয়েছে")
        }
    }

    fun deleteCourierBooking(bookingId: String) {
        viewModelScope.launch {
            repository.deleteCourierBooking(bookingId)
            _snackbarMessage.tryEmit("বুকিংটি মুছে ফেলা হয়েছে")
        }
    }

    // Social Community Actions (On-Device)
    fun saveSocialProfile(
        existingId: String?,
        name: String,
        villageOrWard: String,
        bio: String,
        phoneNumber: String,
        avatarUri: Uri?,
        coverUri: Uri?,
        setAsCurrent: Boolean,
    ) {
        viewModelScope.launch {
            repository.upsertSocialProfile(
                existingId = existingId,
                name = name,
                villageOrWard = villageOrWard,
                bio = bio,
                phoneNumber = phoneNumber,
                avatarUri = avatarUri,
                coverUri = coverUri,
                setAsCurrent = setAsCurrent,
            )
            _snackbarMessage.tryEmit(
                if (existingId == null) "নতুন প্রোফাইল তৈরি হয়েছে!" else "প্রোফাইল আপডেট হয়েছে!"
            )
        }
    }

    fun switchSocialProfile(profileId: String) {
        viewModelScope.launch {
            repository.switchCurrentSocialProfile(profileId)
            _snackbarMessage.tryEmit("সক্রিয় প্রোফাইল পরিবর্তন হয়েছে")
        }
    }

    fun deleteSocialProfile(profileId: String) {
        viewModelScope.launch {
            repository.deleteSocialProfile(profileId)
            _snackbarMessage.tryEmit("প্রোফাইলটি মুছে ফেলা হয়েছে")
        }
    }

    fun addSocialPost(text: String, feeling: PostFeeling, imageUri: Uri?) {
        viewModelScope.launch {
            val author = socialState.value.currentProfile
            repository.addSocialPost(author, text, feeling, imageUri)
            _snackbarMessage.tryEmit("আপনার পোস্ট প্রকাশ হয়েছে!")
        }
    }

    fun toggleLikeSocialPost(postId: String) {
        viewModelScope.launch { repository.toggleLikeSocialPost(postId) }
    }

    fun addCommentToSocialPost(postId: String, text: String) {
        viewModelScope.launch {
            val author = socialState.value.currentProfile
            repository.addCommentToSocialPost(postId, author, text)
        }
    }

    fun deleteSocialPost(postId: String) {
        viewModelScope.launch {
            repository.deleteSocialPost(postId)
            _snackbarMessage.tryEmit("পোস্টটি মুছে ফেলা হয়েছে")
        }
    }

    fun sendSocialMessage(peerId: String, text: String, imageUri: Uri?) {
        viewModelScope.launch {
            val senderId = socialState.value.currentProfile.id
            repository.sendSocialMessage(peerId, senderId, text, imageUri)
        }
    }

    fun deleteSocialMessage(messageId: String) {
        viewModelScope.launch {
            repository.deleteSocialMessage(messageId)
        }
    }

    fun showMessage(message: String) { _snackbarMessage.tryEmit(message) }
}

private data class UnionDataBundle(
    val profile: UnionProfile,
    val stats: List<VillageStat>,
    val pops: List<VillagePopulationEntry>,
    val places: List<VillagePlace>,
    val notices: List<VillageNotice>,
)
