package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudChatThread
import com.example.data.CloudSyncRepository
import com.example.data.CourierBooking
import com.example.data.CourierBookingStatus
import com.example.data.CourierProfile
import com.example.data.CourierRate
import com.example.data.DefaultVillageData
import com.example.data.EmergencyCategory
import com.example.data.EmergencyContact
import com.example.data.MarketplaceOrder
import com.example.data.PostFeeling
import com.example.data.ProductCategory
import com.example.data.ProductListing
import com.example.data.ShopCategory
import com.example.data.ShopStall
import com.example.data.SocialComment
import com.example.data.SocialMessage
import com.example.data.SocialPost
import com.example.data.SocialProfile
import com.example.data.UnionProfile
import com.example.data.VillageCategory
import com.example.data.VillageNotice
import com.example.data.VillagePlace
import com.example.data.VillagePopulationEntry
import com.example.data.VillageStat
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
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
    val profiles: List<SocialProfile> = emptyList(),
    val currentProfile: SocialProfile = SocialProfile(
        id = "",
        name = "ইউনিয়ন সদস্য",
        villageOrWard = "৭নং ঢলুয়া ইউনিয়ন",
        bio = "",
        isCurrentUser = true,
    ),
    val posts: List<SocialPost> = emptyList(),
    val chatThreads: List<CloudChatThread> = emptyList(),
    val activeChatPeerUid: String? = null,
    val activeChatMessages: List<SocialMessage> = emptyList(),
    val activeComments: List<SocialComment> = emptyList(),
    val activeCommentPostId: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AmarGramViewModel(
    application: Application,
    val currentUserId: String,
) : ViewModel() {

    private val cloud = CloudSyncRepository(application.applicationContext)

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

    private val _activeCommentPostId = MutableStateFlow<String?>(null)
    private val _activeChatPeerUid = MutableStateFlow<String?>(null)

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    val currentUserEmail: String = Firebase.auth.currentUser?.email.orEmpty()

    private fun <T> Flow<T>.safeCloud(fallback: T): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(fallback)
        }

    val isAdminMode: StateFlow<Boolean> = cloud.observeIsAdmin()
        .safeCloud(cloud.isCurrentUserEmailAdmin())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), cloud.isCurrentUserEmailAdmin())

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private val unionProfileFlow = cloud.observeUnionProfile().safeCloud(null)
    private val villagesFlow = cloud.observeVillages().safeCloud(emptyList())
    private val placesFlow = cloud.observePlaces().safeCloud(emptyList())
    private val noticesFlow = cloud.observeNotices().safeCloud(emptyList())
    private val emergencyFlow = cloud.observeEmergencyContacts().safeCloud(emptyList())
    private val favoritesFlow = cloud.observePrivateFavorites().safeCloud(emptySet())
    private val courierProfileFlow = cloud.observeCourierProfile().safeCloud(null)
    private val courierRatesFlow = cloud.observeCourierRates().safeCloud(emptyList())
    private val shopsFlow = cloud.observeShops().safeCloud(emptyList())
    private val productsFlow = cloud.observeProducts().safeCloud(emptyList())
    private val profilesFlow = cloud.observePublicProfiles().safeCloud(emptyList())
    private val postsFlow = cloud.observeSocialPosts().safeCloud(emptyList())
    private val chatThreadsFlow = cloud.observeMyChatThreads().safeCloud(emptyList())

    private val courierBookingsFlow = isAdminMode.flatMapLatest { admin ->
        cloud.observeCourierBookings(admin).safeCloud(emptyList())
    }

    private val ordersFlow = isAdminMode.flatMapLatest { admin ->
        cloud.observeOrders(admin).safeCloud(emptyList())
    }

    private val activeCommentsFlow = _activeCommentPostId.flatMapLatest { postId ->
        if (postId.isNullOrBlank()) flowOf(emptyList())
        else cloud.observeComments(postId).safeCloud(emptyList())
    }

    private val activeChatMessagesFlow = _activeChatPeerUid.flatMapLatest { peerUid ->
        if (peerUid.isNullOrBlank()) flowOf(emptyList())
        else cloud.observeChatMessages(peerUid).safeCloud(emptyList())
    }

    private val appContext = application.applicationContext

    init {
        viewModelScope.launch {
            cloud.ensureMyProfileExists()
        }
        viewModelScope.launch {
            cloud.observeNoticeAlertItems()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                }
                .collect { items ->
                    com.example.notifications.NoticeNotificationHelper.processNotices(appContext, items)
                }
        }
    }

    private fun requireAdmin(): Boolean {
        if (!isAdminMode.value) {
            _snackbarMessage.tryEmit("এই তথ্য পরিবর্তন করার অনুমতি শুধু অ্যাডমিনের আছে")
            return false
        }
        return true
    }

    val emergencyState: StateFlow<EmergencyUiState> = combine(
        emergencyFlow,
        favoritesFlow,
        _emergencyCategory,
        _emergencyQuery,
        _showFavoritesOnly,
    ) { rawContacts, favIds, category, query, favOnly ->
        val allContacts = rawContacts.ifEmpty { DefaultVillageData.defaultEmergencyContacts }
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
        combine(productsFlow, shopsFlow, ordersFlow) { p, s, o -> Triple(p, s, o) },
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
        combine(unionProfileFlow, villagesFlow, placesFlow, noticesFlow) { profile, pops, places, notices ->
            UnionDataBundle(
                profile ?: DefaultVillageData.defaultUnionProfile,
                DefaultVillageData.defaultStats,
                pops.ifEmpty { DefaultVillageData.defaultVillagePopulationList },
                places.ifEmpty { DefaultVillageData.defaultVillagePlaces },
                notices.ifEmpty { DefaultVillageData.defaultNotices },
            )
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
        courierProfileFlow,
        courierRatesFlow,
        courierBookingsFlow,
    ) { profile, rates, bookings ->
        CourierUiState(
            profile = profile ?: DefaultVillageData.defaultCourierProfile,
            rates = rates.ifEmpty { DefaultVillageData.defaultCourierRates },
            bookings = bookings,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CourierUiState())

    val socialState: StateFlow<SocialUiState> = combine(
        combine(profilesFlow, postsFlow, chatThreadsFlow) { profs, posts, threads -> Triple(profs, posts, threads) },
        combine(_activeChatPeerUid, activeChatMessagesFlow, _activeCommentPostId, activeCommentsFlow) { peer, msgs, cid, comments ->
            ChatAndCommentBundle(peer, msgs, cid, comments)
        },
    ) { (profs, posts, threads), cc ->
        val fallbackName = Firebase.auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "ইউনিয়ন সদস্য"
        val myProfile = profs.firstOrNull { it.id == currentUserId } ?: SocialProfile(
            id = currentUserId,
            name = fallbackName,
            villageOrWard = "৭নং ঢলুয়া ইউনিয়ন",
            bio = "",
            isCurrentUser = true,
        )
        SocialUiState(
            profiles = profs,
            currentProfile = myProfile,
            posts = posts,
            chatThreads = threads,
            activeChatPeerUid = cc.peerUid,
            activeChatMessages = cc.messages,
            activeComments = cc.comments,
            activeCommentPostId = cc.commentPostId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SocialUiState())

    // Admin Cloud Seed Action
    fun seedDefaultsToCloud() {
        if (!requireAdmin() || _isSeeding.value) return
        viewModelScope.launch {
            _isSeeding.value = true
            val res = cloud.seedDefaultsToCloud()
            _isSeeding.value = false
            res.onSuccess {
                _snackbarMessage.tryEmit("৭নং ঢলুয়া ইউনিয়নের সব ডিফল্ট তথ্য সফলভাবে ক্লাউডে আপলোড হয়েছে!")
            }.onFailure {
                _snackbarMessage.tryEmit("ক্লাউডে আপলোড ব্যর্থ হয়েছে: ${it.localizedMessage ?: "আবার চেষ্টা করুন"}")
            }
        }
    }

    // Union Info Actions
    fun selectVillageCategory(category: VillageCategory) { _villageCategory.value = category }
    fun updateVillageQuery(query: String) { _villageQuery.value = query }
    fun updateVillagePopQuery(query: String) { _villagePopQuery.value = query }

    fun saveUnionProfile(profile: UnionProfile) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            cloud.saveUnionProfile(profile)
                .onSuccess { _snackbarMessage.tryEmit("ইউনিয়নের মূল তথ্য সবার ফোনে আপডেট হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("আপডেট করা যায়নি") }
        }
    }

    fun saveVillagePopulation(existingId: String?, serial: Int, name: String, male: String, female: String, total: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            val id = existingId ?: "v_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            cloud.upsertVillage(
                VillagePopulationEntry(
                    id = id,
                    serial = serial,
                    name = name.trim(),
                    male = male.trim().ifEmpty { "0" },
                    female = female.trim().ifEmpty { "0" },
                    total = total.trim().ifEmpty { "0" },
                )
            ).onSuccess {
                _snackbarMessage.tryEmit(if (existingId == null) "নতুন গ্রাম যোগ হয়েছে" else "গ্রামের তথ্য আপডেট হয়েছে")
            }.onFailure { _snackbarMessage.tryEmit("সেভ করা যায়নি") }
        }
    }

    fun deleteVillagePopulation(id: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            cloud.deleteVillage(id)
                .onSuccess { _snackbarMessage.tryEmit("গ্রামের তথ্য মুছে ফেলা হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("মুছে ফেলা যায়নি") }
        }
    }

    fun savePlace(existingId: String?, name: String, category: VillageCategory, description: String, address: String, hours: String, phone: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            val id = existingId ?: "vp_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            cloud.upsertPlace(
                VillagePlace(
                    id = id,
                    name = name.trim(),
                    category = category,
                    description = description.trim(),
                    address = address.trim().ifEmpty { "৭নং ঢলুয়া ইউনিয়ন" },
                    hours = hours.trim().ifEmpty { "প্রযোজ্য সময় অনুযায়ী" },
                    phoneNumber = phone.trim().takeIf { it.isNotBlank() },
                    isCustom = true,
                )
            ).onSuccess {
                _snackbarMessage.tryEmit(if (existingId == null) "নতুন প্রতিষ্ঠান যোগ হয়েছে" else "তথ্য আপডেট হয়েছে")
            }.onFailure { _snackbarMessage.tryEmit("সেভ করা যায়নি") }
        }
    }

    fun deletePlace(id: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            cloud.deletePlace(id)
                .onSuccess { _snackbarMessage.tryEmit("প্রতিষ্ঠানটি মুছে ফেলা হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("মুছে ফেলা যায়নি") }
        }
    }

    fun saveNotice(existingId: String?, title: String, body: String, tag: String, dateLabel: String, isUrgent: Boolean) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            val id = existingId ?: "nt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            cloud.upsertNotice(
                VillageNotice(
                    id = id,
                    title = title.trim(),
                    body = body.trim(),
                    dateLabel = dateLabel.trim().ifEmpty { "আজ" },
                    tag = tag.trim().ifEmpty { "নোটিশ" },
                    isUrgent = isUrgent,
                )
            ).onSuccess {
                _snackbarMessage.tryEmit(if (existingId == null) "নতুন নোটিশ সবার কাছে প্রকাশ হয়েছে" else "নোটিশ আপডেট হয়েছে")
            }.onFailure { _snackbarMessage.tryEmit("নোটিশ প্রকাশ করা যায়নি") }
        }
    }

    fun deleteNotice(id: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            cloud.deleteNotice(id)
                .onSuccess { _snackbarMessage.tryEmit("নোটিশটি মুছে ফেলা হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("মুছে ফেলা যায়নি") }
        }
    }

    // Emergency Actions
    fun selectEmergencyCategory(category: EmergencyCategory) { _emergencyCategory.value = category }
    fun updateEmergencyQuery(query: String) { _emergencyQuery.value = query }
    fun toggleShowFavoritesOnly() { _showFavoritesOnly.value = !_showFavoritesOnly.value }

    fun toggleFavoriteContact(contactId: String) {
        viewModelScope.launch {
            val updated = emergencyState.value.favoriteIds.toMutableSet().apply {
                if (!add(contactId)) remove(contactId)
            }
            cloud.saveFavorites(updated)
        }
    }

    fun saveEmergencyContact(existingId: String?, name: String, role: String, phone: String, category: EmergencyCategory, location: String, availability: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            val id = existingId ?: "em_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            cloud.upsertEmergencyContact(
                EmergencyContact(
                    id = id,
                    name = name.trim(),
                    roleOrSubtitle = role.trim(),
                    phoneNumber = phone.trim(),
                    category = category,
                    location = location.trim().ifEmpty { "৭নং ঢলুয়া ইউনিয়ন" },
                    availability = availability.trim().ifEmpty { "২৪ ঘণ্টা" },
                    isNationalVerified = false,
                    isCustom = existingId == null,
                    isExampleLocal = false,
                )
            ).onSuccess {
                _snackbarMessage.tryEmit(if (existingId == null) "নতুন জরুরি নম্বর সবার ফোনে যোগ হয়েছে" else "নম্বরটি আপডেট হয়েছে")
            }.onFailure { _snackbarMessage.tryEmit("সেভ করা যায়নি") }
        }
    }

    fun deleteEmergencyContact(contactId: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            cloud.deleteEmergencyContact(contactId)
                .onSuccess { _snackbarMessage.tryEmit("যোগাযোগটি মুছে ফেলা হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("মুছে ফেলা যায়নি") }
        }
    }

    // Marketplace & Shops Actions (Any signed-in user can buy & sell)
    fun selectMarketCategory(category: ProductCategory) { _marketCategory.value = category }
    fun selectShopCategory(category: ShopCategory) { _shopCategory.value = category }
    fun updateMarketQuery(query: String) { _marketQuery.value = query }
    fun toggleHideSold() { _hideSold.value = !_hideSold.value }

    fun saveShop(existingId: String?, name: String, ownerName: String, category: ShopCategory, marketLocation: String, phoneNumber: String, description: String, openHours: String, pickedImageUri: Uri?) {
        viewModelScope.launch {
            cloud.upsertShop(existingId, name, ownerName, category, marketLocation, phoneNumber, description, openHours, pickedImageUri)
                .onSuccess { _snackbarMessage.tryEmit(if (existingId == null) "আপনার অনলাইন স্টল সবার জন্য চালু হয়েছে!" else "দোকানের তথ্য আপডেট হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("দোকান সেভ করা যায়নি") }
        }
    }

    fun deleteShop(shopId: String) {
        viewModelScope.launch {
            cloud.deleteShop(shopId)
                .onSuccess { _snackbarMessage.tryEmit("দোকানটি মুছে ফেলা হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("এই দোকান মোছার অনুমতি নেই") }
        }
    }

    fun postProduct(title: String, description: String, priceTaka: Int, unit: String, category: ProductCategory, sellerName: String, sellerPhone: String, sellerLocation: String, shopId: String?, shopName: String?, pickedImageUri: Uri?) {
        viewModelScope.launch {
            cloud.addProduct(title, description, priceTaka, unit, category, sellerName, sellerPhone, sellerLocation, shopId, shopName, pickedImageUri)
                .onSuccess {
                    _marketCategory.value = ProductCategory.ALL
                    _snackbarMessage.tryEmit("আপনার পণ্য অনলাইন মার্কেটপ্লেসে পোস্ট হয়েছে!")
                }
                .onFailure { _snackbarMessage.tryEmit("পণ্য পোস্ট করা যায়নি") }
        }
    }

    fun toggleProductSold(productId: String) {
        viewModelScope.launch {
            val current = marketplaceState.value.allListings.firstOrNull { it.id == productId }?.isSold ?: false
            cloud.toggleProductSold(productId, current)
                .onSuccess { _snackbarMessage.tryEmit("পণ্যের অবস্থা আপডেট হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("শুধু নিজের পণ্য পরিবর্তন করা যাবে") }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            cloud.deleteProduct(productId)
                .onSuccess { _snackbarMessage.tryEmit("পণ্যটি মুছে ফেলা হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("এই পণ্য মোছার অনুমতি নেই") }
        }
    }

    fun placeOrder(product: ProductListing, quantity: Int, useFastCourier: Boolean, buyerName: String, buyerPhone: String, deliveryAddress: String, note: String) {
        viewModelScope.launch {
            val fee = if (useFastCourier) courierState.value.profile.insideUnionFee else 0
            cloud.placeOrder(product, quantity, useFastCourier, fee, buyerName, buyerPhone, deliveryAddress, note)
                .onSuccess {
                    _snackbarMessage.tryEmit(
                        if (useFastCourier) "অর্ডার সম্পন্ন! ফাস্ট মার্কেট কুরিয়ার বুকিং তৈরি হয়েছে"
                        else "অর্ডার সম্পন্ন! বিক্রেতার সাথে যোগাযোগ করুন"
                    )
                }
                .onFailure { _snackbarMessage.tryEmit("অর্ডার করা যায়নি, আবার চেষ্টা করুন") }
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            cloud.deleteOrder(orderId)
                .onSuccess { _snackbarMessage.tryEmit("অর্ডারটি মুছে ফেলা হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("অর্ডার মোছা যায়নি") }
        }
    }

    // Courier Actions
    fun saveCourierProfile(profile: CourierProfile) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            cloud.saveCourierProfile(profile.copy(isConfiguredByUser = true))
                .onSuccess { _snackbarMessage.tryEmit("ফাস্ট মার্কেট কুরিয়ার তথ্য আপডেট হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("আপডেট করা যায়নি") }
        }
    }

    fun saveCourierRate(existingId: String?, routeName: String, deliveryTime: String, feeTaka: Int, weightNote: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            val id = existingId ?: "cr_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            cloud.upsertCourierRate(CourierRate(id, routeName.trim(), deliveryTime.trim(), feeTaka, weightNote.trim()))
                .onSuccess { _snackbarMessage.tryEmit(if (existingId == null) "নতুন কুরিয়ার রেট যোগ হয়েছে" else "রেট আপডেট হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("সেভ করা যায়নি") }
        }
    }

    fun deleteCourierRate(rateId: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            cloud.deleteCourierRate(rateId)
                .onSuccess { _snackbarMessage.tryEmit("রেটটি মুছে ফেলা হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("মুছে ফেলা যায়নি") }
        }
    }

    fun bookCourierParcel(senderName: String, senderPhone: String, senderAddress: String, receiverName: String, receiverPhone: String, receiverAddress: String, parcelDetails: String, weightText: String, codAmountTaka: Int, deliveryFeeTaka: Int, note: String) {
        viewModelScope.launch {
            cloud.addCourierBooking(senderName, senderPhone, senderAddress, receiverName, receiverPhone, receiverAddress, parcelDetails, weightText, codAmountTaka, deliveryFeeTaka, note)
                .onSuccess { tracking -> _snackbarMessage.tryEmit("পার্সেল বুক হয়েছে! ট্র্যাকিং: $tracking") }
                .onFailure { _snackbarMessage.tryEmit("পার্সেল বুক করা যায়নি") }
        }
    }

    fun advanceBookingStatus(bookingId: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            val current = courierState.value.bookings.firstOrNull { it.id == bookingId }?.status ?: return@launch
            val entries = CourierBookingStatus.entries
            val next = entries[(entries.indexOf(current) + 1) % entries.size]
            cloud.updateBookingStatus(bookingId, next)
                .onSuccess { _snackbarMessage.tryEmit("পার্সেলের অবস্থা: ${next.labelBn}") }
                .onFailure { _snackbarMessage.tryEmit("আপডেট করা যায়নি") }
        }
    }

    fun deleteCourierBooking(bookingId: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            cloud.deleteCourierBooking(bookingId)
                .onSuccess { _snackbarMessage.tryEmit("বুকিংটি মুছে ফেলা হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("মুছে ফেলা যায়নি") }
        }
    }

    // Social Community & Real-Time Chat Actions
    fun saveSocialProfile(existingId: String?, name: String, villageOrWard: String, bio: String, phoneNumber: String, avatarUri: Uri?, coverUri: Uri?, setAsCurrent: Boolean) {
        viewModelScope.launch {
            cloud.saveMyProfile(name, villageOrWard, bio, phoneNumber, avatarUri, coverUri)
                .onSuccess { _snackbarMessage.tryEmit("আপনার প্রোফাইল অনলাইনে সেভ হয়েছে!") }
                .onFailure { _snackbarMessage.tryEmit("প্রোফাইল সেভ করা যায়নি") }
        }
    }

    fun addSocialPost(text: String, feeling: PostFeeling, imageUri: Uri?) {
        viewModelScope.launch {
            val author = socialState.value.currentProfile
            cloud.addSocialPost(author, text, feeling, imageUri)
                .onSuccess { _snackbarMessage.tryEmit("আপনার পোস্ট সবার জন্য প্রকাশ হয়েছে!") }
                .onFailure { _snackbarMessage.tryEmit("পোস্ট প্রকাশ করা যায়নি") }
        }
    }

    fun toggleLikeSocialPost(postId: String) {
        viewModelScope.launch { cloud.toggleLikePost(postId) }
    }

    fun openPostComments(postId: String?) {
        _activeCommentPostId.value = postId
    }

    fun addCommentToSocialPost(postId: String, text: String) {
        viewModelScope.launch {
            val name = socialState.value.currentProfile.name
            cloud.addComment(postId, name, text)
        }
    }

    fun deleteSocialPost(postId: String) {
        viewModelScope.launch {
            cloud.deleteSocialPost(postId)
                .onSuccess { _snackbarMessage.tryEmit("পোস্টটি মুছে ফেলা হয়েছে") }
                .onFailure { _snackbarMessage.tryEmit("এই পোস্ট মোছার অনুমতি নেই") }
        }
    }

    fun openChatWith(peerUid: String?) {
        _activeChatPeerUid.value = peerUid
    }

    fun sendChatMessage(peerUid: String, peerName: String, text: String) {
        viewModelScope.launch {
            val myName = socialState.value.currentProfile.name
            cloud.sendChatMessage(peerUid, peerName, myName, text)
                .onFailure {
                    _snackbarMessage.tryEmit("মেসেজ পাঠানো যায়নি: ${it.localizedMessage ?: "ইন্টারনেট সংযোগ পরীক্ষা করুন"}")
                }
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

private data class ChatAndCommentBundle(
    val peerUid: String?,
    val messages: List<SocialMessage>,
    val commentPostId: String?,
    val comments: List<SocialComment>,
)
