package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class AmarGramRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("amar_union_dhalua_store_v2", Context.MODE_PRIVATE)
    private val imageDir = File(context.filesDir, "media_images").apply { if (!exists()) mkdirs() }

    private val _unionProfile = MutableStateFlow(DefaultVillageData.defaultUnionProfile)
    val unionProfile: StateFlow<UnionProfile> = _unionProfile.asStateFlow()

    private val _villageStats = MutableStateFlow(DefaultVillageData.defaultStats)
    val villageStats: StateFlow<List<VillageStat>> = _villageStats.asStateFlow()

    private val _villagePopulations = MutableStateFlow(DefaultVillageData.defaultVillagePopulationList)
    val villagePopulations: StateFlow<List<VillagePopulationEntry>> = _villagePopulations.asStateFlow()

    private val _villagePlaces = MutableStateFlow(DefaultVillageData.defaultVillagePlaces)
    val villagePlaces: StateFlow<List<VillagePlace>> = _villagePlaces.asStateFlow()

    private val _villageNotices = MutableStateFlow(DefaultVillageData.defaultNotices)
    val villageNotices: StateFlow<List<VillageNotice>> = _villageNotices.asStateFlow()

    private val _emergencyContacts = MutableStateFlow<List<EmergencyContact>>(emptyList())
    val emergencyContacts: StateFlow<List<EmergencyContact>> = _emergencyContacts.asStateFlow()

    private val _favoriteContactIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteContactIds: StateFlow<Set<String>> = _favoriteContactIds.asStateFlow()

    private val _shops = MutableStateFlow<List<ShopStall>>(emptyList())
    val shops: StateFlow<List<ShopStall>> = _shops.asStateFlow()

    private val _products = MutableStateFlow<List<ProductListing>>(emptyList())
    val products: StateFlow<List<ProductListing>> = _products.asStateFlow()

    private val _orders = MutableStateFlow<List<MarketplaceOrder>>(emptyList())
    val orders: StateFlow<List<MarketplaceOrder>> = _orders.asStateFlow()

    private val _courierProfile = MutableStateFlow(DefaultVillageData.defaultCourierProfile)
    val courierProfile: StateFlow<CourierProfile> = _courierProfile.asStateFlow()

    private val _courierRates = MutableStateFlow(DefaultVillageData.defaultCourierRates)
    val courierRates: StateFlow<List<CourierRate>> = _courierRates.asStateFlow()

    private val _courierBookings = MutableStateFlow<List<CourierBooking>>(emptyList())
    val courierBookings: StateFlow<List<CourierBooking>> = _courierBookings.asStateFlow()

    private val _socialProfiles = MutableStateFlow(DefaultVillageData.defaultSocialProfiles)
    val socialProfiles: StateFlow<List<SocialProfile>> = _socialProfiles.asStateFlow()

    private val _socialPosts = MutableStateFlow(DefaultVillageData.defaultSocialPosts)
    val socialPosts: StateFlow<List<SocialPost>> = _socialPosts.asStateFlow()

    private val _socialMessages = MutableStateFlow<List<SocialMessage>>(emptyList())
    val socialMessages: StateFlow<List<SocialMessage>> = _socialMessages.asStateFlow()

    suspend fun loadAll() = withContext(Dispatchers.IO) {
        _unionProfile.value = loadJsonObject(KEY_UNION_PROFILE)?.let { decodeUnionProfile(it) }
            ?: DefaultVillageData.defaultUnionProfile

        _villageStats.value = loadList(KEY_STATS, ::decodeStat)
            .ifEmpty { DefaultVillageData.defaultStats }

        _villagePopulations.value = loadList(KEY_VILLAGE_POPS, ::decodeVillagePop)
            .ifEmpty { DefaultVillageData.defaultVillagePopulationList }

        _villagePlaces.value = loadList(KEY_PLACES, ::decodePlace)
            .ifEmpty { DefaultVillageData.defaultVillagePlaces }

        _villageNotices.value = loadList(KEY_NOTICES, ::decodeNotice)
            .ifEmpty { DefaultVillageData.defaultNotices }

        _favoriteContactIds.value = prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet().orEmpty()

        _emergencyContacts.value = loadList(KEY_EMERGENCY, ::decodeEmergency)
            .ifEmpty { DefaultVillageData.defaultEmergencyContacts }

        _shops.value = if (prefs.contains(KEY_SHOPS)) {
            loadList(KEY_SHOPS, ::decodeShop)
        } else {
            DefaultVillageData.defaultShops
        }

        _products.value = if (prefs.contains(KEY_PRODUCTS)) {
            loadList(KEY_PRODUCTS, ::decodeProduct)
        } else {
            DefaultVillageData.defaultMarketplaceListings
        }

        _orders.value = loadList(KEY_ORDERS, ::decodeOrder)

        _courierProfile.value = loadJsonObject(KEY_COURIER_PROFILE)?.let { decodeCourierProfile(it) }
            ?: DefaultVillageData.defaultCourierProfile

        _courierRates.value = if (prefs.contains(KEY_COURIER_RATES)) {
            loadList(KEY_COURIER_RATES, ::decodeCourierRate)
        } else {
            DefaultVillageData.defaultCourierRates
        }

        _courierBookings.value = loadList(KEY_COURIER_BOOKINGS, ::decodeCourierBooking)

        val loadedProfiles = loadList(KEY_SOCIAL_PROFILES, ::decodeSocialProfile)
            .ifEmpty { DefaultVillageData.defaultSocialProfiles }
        val singleProfile = (loadedProfiles.firstOrNull { it.isCurrentUser } ?: loadedProfiles.first())
            .copy(isCurrentUser = true)
        _socialProfiles.value = listOf(singleProfile)
        _hasAdminPin.value = !prefs.getString(KEY_ADMIN_PIN_HASH, null).isNullOrBlank()

        _socialPosts.value = if (prefs.contains(KEY_SOCIAL_POSTS)) {
            loadList(KEY_SOCIAL_POSTS, ::decodeSocialPost)
        } else {
            DefaultVillageData.defaultSocialPosts
        }

        _socialMessages.value = loadList(KEY_SOCIAL_MESSAGES, ::decodeSocialMessage)
    }

    private val _hasAdminPin = MutableStateFlow(false)
    val hasAdminPin: StateFlow<Boolean> = _hasAdminPin.asStateFlow()

    fun setAdminPin(rawPin: String): Boolean {
        val clean = rawPin.trim()
        if (clean.length !in 4..8 || !clean.all { it.isDigit() }) return false
        val saltBytes = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
        val hashHex = sha256Hex("$saltHex:$clean")
        prefs.edit()
            .putString(KEY_ADMIN_PIN_SALT, saltHex)
            .putString(KEY_ADMIN_PIN_HASH, hashHex)
            .apply()
        _hasAdminPin.value = true
        return true
    }

    fun verifyAdminPin(rawPin: String): Boolean {
        val saltHex = prefs.getString(KEY_ADMIN_PIN_SALT, null) ?: return false
        val savedHash = prefs.getString(KEY_ADMIN_PIN_HASH, null) ?: return false
        return sha256Hex("$saltHex:${rawPin.trim()}") == savedHash
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    // Union Profile & Directory CRUD
    suspend fun saveUnionProfile(profile: UnionProfile) = withContext(Dispatchers.IO) {
        _unionProfile.value = profile
        prefs.edit().putString(KEY_UNION_PROFILE, encodeUnionProfile(profile).toString()).apply()
    }

    suspend fun upsertStat(stat: VillageStat) = withContext(Dispatchers.IO) {
        val updated = upsertInList(_villageStats.value, stat) { it.id == stat.id }
        _villageStats.value = updated
        saveList(KEY_STATS, updated, ::encodeStat)
    }

    suspend fun deleteStat(statId: String) = withContext(Dispatchers.IO) {
        val updated = _villageStats.value.filterNot { it.id == statId }
        _villageStats.value = updated
        saveList(KEY_STATS, updated, ::encodeStat)
    }

    suspend fun upsertVillagePopulation(entry: VillagePopulationEntry) = withContext(Dispatchers.IO) {
        val updated = upsertInList(_villagePopulations.value, entry, addToTop = false) { it.id == entry.id }
            .sortedBy { it.serial }
        _villagePopulations.value = updated
        saveList(KEY_VILLAGE_POPS, updated, ::encodeVillagePop)
    }

    suspend fun deleteVillagePopulation(id: String) = withContext(Dispatchers.IO) {
        val updated = _villagePopulations.value.filterNot { it.id == id }
        _villagePopulations.value = updated
        saveList(KEY_VILLAGE_POPS, updated, ::encodeVillagePop)
    }

    suspend fun upsertPlace(place: VillagePlace) = withContext(Dispatchers.IO) {
        val updated = upsertInList(_villagePlaces.value, place) { it.id == place.id }
        _villagePlaces.value = updated
        saveList(KEY_PLACES, updated, ::encodePlace)
    }

    suspend fun deletePlace(id: String) = withContext(Dispatchers.IO) {
        val updated = _villagePlaces.value.filterNot { it.id == id }
        _villagePlaces.value = updated
        saveList(KEY_PLACES, updated, ::encodePlace)
    }

    suspend fun upsertNotice(notice: VillageNotice) = withContext(Dispatchers.IO) {
        val updated = upsertInList(_villageNotices.value, notice) { it.id == notice.id }
        _villageNotices.value = updated
        saveList(KEY_NOTICES, updated, ::encodeNotice)
    }

    suspend fun deleteNotice(id: String) = withContext(Dispatchers.IO) {
        val updated = _villageNotices.value.filterNot { it.id == id }
        _villageNotices.value = updated
        saveList(KEY_NOTICES, updated, ::encodeNotice)
    }

    // Emergency Contacts CRUD
    suspend fun toggleFavoriteContact(contactId: String) = withContext(Dispatchers.IO) {
        val updated = _favoriteContactIds.value.toMutableSet().apply {
            if (!add(contactId)) remove(contactId)
        }
        _favoriteContactIds.value = updated
        prefs.edit().putStringSet(KEY_FAVORITES, updated).apply()
    }

    suspend fun upsertEmergencyContact(contact: EmergencyContact) = withContext(Dispatchers.IO) {
        val updated = upsertInList(_emergencyContacts.value, contact) { it.id == contact.id }
        _emergencyContacts.value = updated
        saveList(KEY_EMERGENCY, updated, ::encodeEmergency)
    }

    suspend fun deleteEmergencyContact(contactId: String) = withContext(Dispatchers.IO) {
        val updated = _emergencyContacts.value.filterNot { it.id == contactId }
        _emergencyContacts.value = updated
        saveList(KEY_EMERGENCY, updated, ::encodeEmergency)
        if (_favoriteContactIds.value.contains(contactId)) {
            val favs = _favoriteContactIds.value - contactId
            _favoriteContactIds.value = favs
            prefs.edit().putStringSet(KEY_FAVORITES, favs).apply()
        }
    }

    // Shops / Stalls CRUD
    suspend fun upsertShop(
        existingId: String?,
        name: String,
        ownerName: String,
        category: ShopCategory,
        marketLocation: String,
        phoneNumber: String,
        description: String,
        openHours: String,
        pickedImageUri: Uri?,
    ): ShopStall = withContext(Dispatchers.IO) {
        val existing = existingId?.let { id -> _shops.value.firstOrNull { it.id == id } }
        val imagePath = pickedImageUri?.let { persistImage(it, "shop") } ?: existing?.localImagePath
        val shop = ShopStall(
            id = existingId ?: "shop_${UUID.randomUUID()}",
            name = name.trim(),
            ownerName = ownerName.trim(),
            category = category,
            marketLocation = marketLocation.trim().ifEmpty { "৭নং ঢলুয়া ইউনিয়ন" },
            phoneNumber = phoneNumber.trim(),
            description = description.trim(),
            openHours = openHours.trim().ifEmpty { "সকাল ৮টা – রাত ৯টা" },
            localImagePath = imagePath,
            fallbackDrawableRes = if (imagePath == null) defaultShopDrawable(category) else null,
            isExample = false,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
        )
        val updated = upsertInList(_shops.value, shop) { it.id == shop.id }
        _shops.value = updated
        saveList(KEY_SHOPS, updated, ::encodeShop)

        // Sync shopName on products linked to this shop
        if (existing != null && existing.name != shop.name) {
            val syncedProducts = _products.value.map {
                if (it.shopId == shop.id) it.copy(shopName = shop.name) else it
            }
            _products.value = syncedProducts
            saveList(KEY_PRODUCTS, syncedProducts, ::encodeProduct)
        }
        shop
    }

    suspend fun deleteShop(shopId: String) = withContext(Dispatchers.IO) {
        val target = _shops.value.firstOrNull { it.id == shopId }
        target?.localImagePath?.let { runCatching { File(it).delete() } }
        val updated = _shops.value.filterNot { it.id == shopId }
        _shops.value = updated
        saveList(KEY_SHOPS, updated, ::encodeShop)

        // Keep products or unlink shopId cleanly
        val updatedProducts = _products.value.map {
            if (it.shopId == shopId) it.copy(shopId = null, shopName = null) else it
        }
        _products.value = updatedProducts
        saveList(KEY_PRODUCTS, updatedProducts, ::encodeProduct)
    }

    // Products CRUD
    suspend fun addProduct(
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
    ): ProductListing = withContext(Dispatchers.IO) {
        val savedImagePath = pickedImageUri?.let { persistImage(it, "item") }
        val newProduct = ProductListing(
            id = "prod_${UUID.randomUUID()}",
            title = title.trim(),
            description = description.trim(),
            priceTaka = priceTaka,
            unit = unit.trim().ifEmpty { "পিস" },
            category = category,
            sellerName = sellerName.trim(),
            sellerPhone = sellerPhone.trim(),
            sellerLocation = sellerLocation.trim().ifEmpty { "৭নং ঢলুয়া ইউনিয়ন" },
            postedLabel = "এইমাত্র",
            shopId = shopId,
            shopName = shopName,
            localImagePath = savedImagePath,
            fallbackDrawableRes = if (savedImagePath == null) defaultProductDrawable(category) else null,
            isUserPosted = true,
            isSold = false,
            createdAtMillis = System.currentTimeMillis(),
        )
        val updated = listOf(newProduct) + _products.value
        _products.value = updated
        saveList(KEY_PRODUCTS, updated, ::encodeProduct)
        newProduct
    }

    suspend fun toggleProductSold(productId: String) = withContext(Dispatchers.IO) {
        val updated = _products.value.map {
            if (it.id == productId) it.copy(isSold = !it.isSold) else it
        }
        _products.value = updated
        saveList(KEY_PRODUCTS, updated, ::encodeProduct)
    }

    suspend fun deleteProduct(productId: String) = withContext(Dispatchers.IO) {
        _products.value.firstOrNull { it.id == productId }?.localImagePath?.let {
            runCatching { File(it).delete() }
        }
        val updated = _products.value.filterNot { it.id == productId }
        _products.value = updated
        saveList(KEY_PRODUCTS, updated, ::encodeProduct)
    }

    // Orders & Courier Integration
    suspend fun placeOrder(
        product: ProductListing,
        quantity: Int,
        useFastCourier: Boolean,
        deliveryFeeTaka: Int,
        buyerName: String,
        buyerPhone: String,
        deliveryAddress: String,
        note: String,
    ): MarketplaceOrder = withContext(Dispatchers.IO) {
        val orderId = "ord_${UUID.randomUUID().toString().take(8)}"
        val total = (product.priceTaka * quantity) + if (useFastCourier) deliveryFeeTaka else 0
        val order = MarketplaceOrder(
            id = orderId,
            productId = product.id,
            productTitle = product.title,
            shopName = product.shopName,
            sellerName = product.sellerName,
            sellerPhone = product.sellerPhone,
            unitPriceTaka = product.priceTaka,
            quantity = quantity,
            deliveryFeeTaka = if (useFastCourier) deliveryFeeTaka else 0,
            totalTaka = total,
            useFastCourier = useFastCourier,
            buyerName = buyerName.trim(),
            buyerPhone = buyerPhone.trim(),
            deliveryAddress = deliveryAddress.trim(),
            note = note.trim(),
            status = "অর্ডার গৃহীত",
            createdAtLabel = "এইমাত্র",
        )
        val updatedOrders = listOf(order) + _orders.value
        _orders.value = updatedOrders
        saveList(KEY_ORDERS, updatedOrders, ::encodeOrder)

        if (useFastCourier) {
            val tracking = "FM-${(1000..9999).random()}"
            val booking = CourierBooking(
                id = "cb_${UUID.randomUUID()}",
                trackingCode = tracking,
                senderName = product.shopName ?: product.sellerName,
                senderPhone = product.sellerPhone,
                senderAddress = product.sellerLocation,
                receiverName = buyerName.trim(),
                receiverPhone = buyerPhone.trim(),
                receiverAddress = deliveryAddress.trim(),
                parcelDetails = "${product.title} (${quantity} ${product.unit})",
                weightText = "মার্কেট অর্ডার",
                codAmountTaka = total,
                deliveryFeeTaka = deliveryFeeTaka,
                note = note.trim(),
                status = CourierBookingStatus.BOOKED,
                createdAtLabel = "এইমাত্র",
                fromOrderId = orderId,
            )
            val updatedBookings = listOf(booking) + _courierBookings.value
            _courierBookings.value = updatedBookings
            saveList(KEY_COURIER_BOOKINGS, updatedBookings, ::encodeCourierBooking)
        }
        order
    }

    suspend fun deleteOrder(orderId: String) = withContext(Dispatchers.IO) {
        val updated = _orders.value.filterNot { it.id == orderId }
        _orders.value = updated
        saveList(KEY_ORDERS, updated, ::encodeOrder)
    }

    // Courier Profile, Rates & Bookings CRUD
    suspend fun saveCourierProfile(profile: CourierProfile) = withContext(Dispatchers.IO) {
        _courierProfile.value = profile
        prefs.edit().putString(KEY_COURIER_PROFILE, encodeCourierProfile(profile).toString()).apply()
    }

    suspend fun upsertCourierRate(rate: CourierRate) = withContext(Dispatchers.IO) {
        val updated = upsertInList(_courierRates.value, rate) { it.id == rate.id }
        _courierRates.value = updated
        saveList(KEY_COURIER_RATES, updated, ::encodeCourierRate)
    }

    suspend fun deleteCourierRate(rateId: String) = withContext(Dispatchers.IO) {
        val updated = _courierRates.value.filterNot { it.id == rateId }
        _courierRates.value = updated
        saveList(KEY_COURIER_RATES, updated, ::encodeCourierRate)
    }

    suspend fun addCourierBooking(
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
    ): CourierBooking = withContext(Dispatchers.IO) {
        val booking = CourierBooking(
            id = "cb_${UUID.randomUUID()}",
            trackingCode = "FM-${(1000..9999).random()}",
            senderName = senderName.trim(),
            senderPhone = senderPhone.trim(),
            senderAddress = senderAddress.trim(),
            receiverName = receiverName.trim(),
            receiverPhone = receiverPhone.trim(),
            receiverAddress = receiverAddress.trim(),
            parcelDetails = parcelDetails.trim(),
            weightText = weightText.trim().ifEmpty { "১ কেজি" },
            codAmountTaka = codAmountTaka,
            deliveryFeeTaka = deliveryFeeTaka,
            note = note.trim(),
            status = CourierBookingStatus.BOOKED,
            createdAtLabel = "এইমাত্র",
        )
        val updated = listOf(booking) + _courierBookings.value
        _courierBookings.value = updated
        saveList(KEY_COURIER_BOOKINGS, updated, ::encodeCourierBooking)
        booking
    }

    suspend fun advanceBookingStatus(bookingId: String) = withContext(Dispatchers.IO) {
        val entries = CourierBookingStatus.entries
        val updated = _courierBookings.value.map { b ->
            if (b.id == bookingId) {
                val nextIndex = (entries.indexOf(b.status) + 1) % entries.size
                b.copy(status = entries[nextIndex])
            } else b
        }
        _courierBookings.value = updated
        saveList(KEY_COURIER_BOOKINGS, updated, ::encodeCourierBooking)
    }

    suspend fun deleteCourierBooking(bookingId: String) = withContext(Dispatchers.IO) {
        val updated = _courierBookings.value.filterNot { it.id == bookingId }
        _courierBookings.value = updated
        saveList(KEY_COURIER_BOOKINGS, updated, ::encodeCourierBooking)
    }

    // Social Community (On-Device Profiles, Photo Posts, Comments, Chat)
    suspend fun upsertSocialProfile(
        existingId: String?,
        name: String,
        villageOrWard: String,
        bio: String,
        phoneNumber: String,
        avatarUri: Uri?,
        coverUri: Uri?,
        setAsCurrent: Boolean,
    ): SocialProfile = withContext(Dispatchers.IO) {
        val existing = _socialProfiles.value.firstOrNull()
        val profileId = existing?.id ?: "me_default"
        val newAvatar = avatarUri?.let { persistImage(it, "avatar") } ?: existing?.avatarLocalPath
        val newCover = coverUri?.let { persistImage(it, "cover") } ?: existing?.coverLocalPath
        val profile = SocialProfile(
            id = profileId,
            name = name.trim().ifBlank { "ইউনিয়ন সদস্য" },
            villageOrWard = villageOrWard.trim().ifBlank { "৭নং ঢলুয়া ইউনিয়ন" },
            bio = bio.trim(),
            phoneNumber = phoneNumber.trim(),
            avatarLocalPath = newAvatar,
            coverLocalPath = newCover,
            isCurrentUser = true,
        )
        val updated = listOf(profile)
        _socialProfiles.value = updated
        saveList(KEY_SOCIAL_PROFILES, updated, ::encodeSocialProfile)

        if (existing != null) {
            val syncedPosts = _socialPosts.value.map { post ->
                if (post.authorId == profile.id) {
                    post.copy(
                        authorName = profile.name,
                        authorVillage = profile.villageOrWard,
                        authorAvatarPath = profile.avatarLocalPath,
                    )
                } else post
            }
            _socialPosts.value = syncedPosts
            saveList(KEY_SOCIAL_POSTS, syncedPosts, ::encodeSocialPost)
        }
        profile
    }

    suspend fun switchCurrentSocialProfile(profileId: String) = withContext(Dispatchers.IO) {
        val updated = _socialProfiles.value.map { it.copy(isCurrentUser = it.id == profileId) }
        _socialProfiles.value = updated
        saveList(KEY_SOCIAL_PROFILES, updated, ::encodeSocialProfile)
    }

    suspend fun deleteSocialProfile(profileId: String) = withContext(Dispatchers.IO) {
        if (_socialProfiles.value.size <= 1) return@withContext
        val target = _socialProfiles.value.firstOrNull { it.id == profileId }
        target?.avatarLocalPath?.let { runCatching { File(it).delete() } }
        target?.coverLocalPath?.let { runCatching { File(it).delete() } }
        var updated = _socialProfiles.value.filterNot { it.id == profileId }
        if (updated.none { it.isCurrentUser }) {
            updated = updated.mapIndexed { idx, p -> p.copy(isCurrentUser = idx == 0) }
        }
        _socialProfiles.value = updated
        saveList(KEY_SOCIAL_PROFILES, updated, ::encodeSocialProfile)
    }

    suspend fun addSocialPost(
        author: SocialProfile,
        text: String,
        feeling: PostFeeling,
        imageUri: Uri?,
    ): SocialPost = withContext(Dispatchers.IO) {
        val imagePath = imageUri?.let { persistImage(it, "post") }
        val post = SocialPost(
            id = "sp_${UUID.randomUUID()}",
            authorId = author.id,
            authorName = author.name,
            authorVillage = author.villageOrWard,
            authorAvatarPath = author.avatarLocalPath,
            text = text.trim(),
            feeling = feeling,
            localImagePath = imagePath,
            fallbackDrawableRes = null,
            likeCount = 0,
            likedByMe = false,
            comments = emptyList(),
            timeLabel = "এইমাত্র",
            isExample = false,
            createdAtMillis = System.currentTimeMillis(),
        )
        val updated = listOf(post) + _socialPosts.value
        _socialPosts.value = updated
        saveList(KEY_SOCIAL_POSTS, updated, ::encodeSocialPost)
        post
    }

    suspend fun toggleLikeSocialPost(postId: String) = withContext(Dispatchers.IO) {
        val updated = _socialPosts.value.map { post ->
            if (post.id == postId) {
                val nowLiked = !post.likedByMe
                post.copy(
                    likedByMe = nowLiked,
                    likeCount = (post.likeCount + if (nowLiked) 1 else -1).coerceAtLeast(0),
                )
            } else post
        }
        _socialPosts.value = updated
        saveList(KEY_SOCIAL_POSTS, updated, ::encodeSocialPost)
    }

    suspend fun addCommentToSocialPost(postId: String, author: SocialProfile, text: String) = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@withContext
        val comment = SocialComment(
            id = "sc_${UUID.randomUUID()}",
            authorId = author.id,
            authorName = author.name,
            text = trimmed,
            timeLabel = "এইমাত্র",
        )
        val updated = _socialPosts.value.map { post ->
            if (post.id == postId) post.copy(comments = post.comments + comment) else post
        }
        _socialPosts.value = updated
        saveList(KEY_SOCIAL_POSTS, updated, ::encodeSocialPost)
    }

    suspend fun deleteSocialPost(postId: String) = withContext(Dispatchers.IO) {
        _socialPosts.value.firstOrNull { it.id == postId }?.localImagePath?.let {
            runCatching { File(it).delete() }
        }
        val updated = _socialPosts.value.filterNot { it.id == postId }
        _socialPosts.value = updated
        saveList(KEY_SOCIAL_POSTS, updated, ::encodeSocialPost)
    }

    suspend fun sendSocialMessage(
        peerId: String,
        senderId: String,
        text: String,
        imageUri: Uri?,
    ) = withContext(Dispatchers.IO) {
        val imagePath = imageUri?.let { persistImage(it, "msg") }
        if (text.isBlank() && imagePath == null) return@withContext
        val message = SocialMessage(
            id = "sm_${UUID.randomUUID()}",
            threadPeerId = peerId,
            senderId = senderId,
            text = text.trim(),
            localImagePath = imagePath,
            timeLabel = "এইমাত্র",
            createdAtMillis = System.currentTimeMillis(),
        )
        val updated = _socialMessages.value + message
        _socialMessages.value = updated
        saveList(KEY_SOCIAL_MESSAGES, updated, ::encodeSocialMessage)
    }

    suspend fun deleteSocialMessage(messageId: String) = withContext(Dispatchers.IO) {
        _socialMessages.value.firstOrNull { it.id == messageId }?.localImagePath?.let {
            runCatching { File(it).delete() }
        }
        val updated = _socialMessages.value.filterNot { it.id == messageId }
        _socialMessages.value = updated
        saveList(KEY_SOCIAL_MESSAGES, updated, ::encodeSocialMessage)
    }

    // Helpers
    private fun <T> upsertInList(
        list: List<T>,
        item: T,
        addToTop: Boolean = true,
        predicate: (T) -> Boolean,
    ): List<T> {
        val mutable = list.toMutableList()
        val idx = mutable.indexOfFirst(predicate)
        if (idx >= 0) {
            mutable[idx] = item
        } else if (addToTop) {
            mutable.add(0, item)
        } else {
            mutable.add(item)
        }
        return mutable
    }

    private fun persistImage(uri: Uri, prefix: String): String? = runCatching {
        val destFile = File(imageDir, "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output -> input.copyTo(output) }
        }
        if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
    }.getOrNull()

    private fun defaultProductDrawable(category: ProductCategory): Int = when (category) {
        ProductCategory.HANDICRAFT, ProductCategory.HOUSEHOLD, ProductCategory.CLOTHING -> R.drawable.img_market_craft
        else -> R.drawable.img_market_produce
    }

    private fun defaultShopDrawable(category: ShopCategory): Int = when (category) {
        ShopCategory.HANDICRAFT, ShopCategory.FASHION, ShopCategory.ELECTRONICS -> R.drawable.img_market_craft
        else -> R.drawable.img_market_produce
    }

    private fun loadJsonObject(key: String): JSONObject? {
        val raw = prefs.getString(key, null) ?: return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    private fun <T> loadList(key: String, decoder: (JSONObject) -> T): List<T> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i -> decoder(arr.getJSONObject(i)) }
        }.getOrDefault(emptyList())
    }

    private fun <T> saveList(key: String, items: List<T>, encoder: (T) -> JSONObject) {
        val arr = JSONArray()
        items.forEach { arr.put(encoder(it)) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    // Encoders / Decoders
    private fun encodeUnionProfile(p: UnionProfile) = JSONObject().apply {
        put("unionName", p.unionName)
        put("locationSubtitle", p.locationSubtitle)
        put("totalPopulation", p.totalPopulation)
        put("maleFemaleBreakdown", p.maleFemaleBreakdown)
        put("totalFamilies", p.totalFamilies)
        put("areaInfo", p.areaInfo)
        put("wardsVillagesMouzas", p.wardsVillagesMouzas)
        put("literacyRate", p.literacyRate)
        put("establishedYear", p.establishedYear)
        put("transportInfo", p.transportInfo)
        put("healthNote", p.healthNote)
        put("dataSource", p.dataSource)
    }

    private fun decodeUnionProfile(o: JSONObject) = UnionProfile(
        unionName = o.optString("unionName", DefaultVillageData.defaultUnionProfile.unionName),
        locationSubtitle = o.optString("locationSubtitle", DefaultVillageData.defaultUnionProfile.locationSubtitle),
        totalPopulation = o.optString("totalPopulation", DefaultVillageData.defaultUnionProfile.totalPopulation),
        maleFemaleBreakdown = o.optString("maleFemaleBreakdown", DefaultVillageData.defaultUnionProfile.maleFemaleBreakdown),
        totalFamilies = o.optString("totalFamilies", DefaultVillageData.defaultUnionProfile.totalFamilies),
        areaInfo = o.optString("areaInfo", DefaultVillageData.defaultUnionProfile.areaInfo),
        wardsVillagesMouzas = o.optString("wardsVillagesMouzas", DefaultVillageData.defaultUnionProfile.wardsVillagesMouzas),
        literacyRate = o.optString("literacyRate", DefaultVillageData.defaultUnionProfile.literacyRate),
        establishedYear = o.optString("establishedYear", DefaultVillageData.defaultUnionProfile.establishedYear),
        transportInfo = o.optString("transportInfo", DefaultVillageData.defaultUnionProfile.transportInfo),
        healthNote = o.optString("healthNote", DefaultVillageData.defaultUnionProfile.healthNote),
        dataSource = o.optString("dataSource", DefaultVillageData.defaultUnionProfile.dataSource),
    )

    private fun encodeStat(s: VillageStat) = JSONObject().apply {
        put("id", s.id); put("label", s.label); put("value", s.value); put("subLabel", s.subLabel)
    }

    private fun decodeStat(o: JSONObject) = VillageStat(
        id = o.optString("id", UUID.randomUUID().toString()),
        label = o.getString("label"),
        value = o.getString("value"),
        subLabel = o.optString("subLabel", ""),
    )

    private fun encodeVillagePop(v: VillagePopulationEntry) = JSONObject().apply {
        put("id", v.id); put("serial", v.serial); put("name", v.name)
        put("male", v.male); put("female", v.female); put("total", v.total)
    }

    private fun decodeVillagePop(o: JSONObject) = VillagePopulationEntry(
        id = o.getString("id"),
        serial = o.optInt("serial", 0),
        name = o.getString("name"),
        male = o.optString("male", "0"),
        female = o.optString("female", "0"),
        total = o.optString("total", "0"),
    )

    private fun encodePlace(p: VillagePlace) = JSONObject().apply {
        put("id", p.id); put("name", p.name); put("category", p.category.name)
        put("description", p.description); put("address", p.address); put("hours", p.hours)
        if (p.phoneNumber != null) put("phoneNumber", p.phoneNumber)
        put("isExamplePhone", p.isExamplePhone); put("isCustom", p.isCustom)
    }

    private fun decodePlace(o: JSONObject) = VillagePlace(
        id = o.getString("id"),
        name = o.getString("name"),
        category = VillageCategory.entries.firstOrNull { it.name == o.optString("category") } ?: VillageCategory.GOVT,
        description = o.optString("description", ""),
        address = o.optString("address", ""),
        hours = o.optString("hours", ""),
        phoneNumber = o.optString("phoneNumber").takeIf { it.isNotBlank() },
        isExamplePhone = o.optBoolean("isExamplePhone", false),
        isCustom = o.optBoolean("isCustom", false),
    )

    private fun encodeNotice(n: VillageNotice) = JSONObject().apply {
        put("id", n.id); put("title", n.title); put("body", n.body)
        put("dateLabel", n.dateLabel); put("tag", n.tag); put("isUrgent", n.isUrgent)
    }

    private fun decodeNotice(o: JSONObject) = VillageNotice(
        id = o.getString("id"),
        title = o.getString("title"),
        body = o.optString("body", ""),
        dateLabel = o.optString("dateLabel", ""),
        tag = o.optString("tag", "নোটিশ"),
        isUrgent = o.optBoolean("isUrgent", false),
    )

    private fun encodeEmergency(c: EmergencyContact) = JSONObject().apply {
        put("id", c.id); put("name", c.name); put("roleOrSubtitle", c.roleOrSubtitle)
        put("phoneNumber", c.phoneNumber); put("category", c.category.name)
        put("location", c.location); put("availability", c.availability)
        put("isNationalVerified", c.isNationalVerified); put("isCustom", c.isCustom)
        put("isExampleLocal", c.isExampleLocal)
        if (c.noteOnly != null) put("noteOnly", c.noteOnly)
    }

    private fun decodeEmergency(o: JSONObject) = EmergencyContact(
        id = o.getString("id"),
        name = o.getString("name"),
        roleOrSubtitle = o.optString("roleOrSubtitle", ""),
        phoneNumber = o.getString("phoneNumber"),
        category = EmergencyCategory.entries.firstOrNull { it.name == o.optString("category") } ?: EmergencyCategory.HELPLINE,
        location = o.optString("location", ""),
        availability = o.optString("availability", "২৪ ঘণ্টা"),
        isNationalVerified = o.optBoolean("isNationalVerified", false),
        isCustom = o.optBoolean("isCustom", false),
        isExampleLocal = o.optBoolean("isExampleLocal", false),
        noteOnly = o.optString("noteOnly").takeIf { it.isNotBlank() },
    )

    private fun encodeShop(s: ShopStall) = JSONObject().apply {
        put("id", s.id); put("name", s.name); put("ownerName", s.ownerName)
        put("category", s.category.name); put("marketLocation", s.marketLocation)
        put("phoneNumber", s.phoneNumber); put("description", s.description)
        put("openHours", s.openHours)
        if (s.localImagePath != null) put("localImagePath", s.localImagePath)
        if (s.fallbackDrawableRes != null) put("fallbackDrawableRes", s.fallbackDrawableRes)
        put("isExample", s.isExample); put("createdAtMillis", s.createdAtMillis)
    }

    private fun decodeShop(o: JSONObject): ShopStall {
        val cat = ShopCategory.entries.firstOrNull { it.name == o.optString("category") } ?: ShopCategory.OTHER
        val localPath = o.optString("localImagePath").takeIf { it.isNotBlank() }
        val fallback = o.optInt("fallbackDrawableRes", 0).takeIf { it != 0 }
        return ShopStall(
            id = o.getString("id"),
            name = o.getString("name"),
            ownerName = o.optString("ownerName", ""),
            category = cat,
            marketLocation = o.optString("marketLocation", ""),
            phoneNumber = o.optString("phoneNumber", ""),
            description = o.optString("description", ""),
            openHours = o.optString("openHours", ""),
            localImagePath = localPath,
            fallbackDrawableRes = fallback ?: if (localPath == null) defaultShopDrawable(cat) else null,
            isExample = o.optBoolean("isExample", false),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
        )
    }

    private fun encodeProduct(p: ProductListing) = JSONObject().apply {
        put("id", p.id); put("title", p.title); put("description", p.description)
        put("priceTaka", p.priceTaka); put("unit", p.unit); put("category", p.category.name)
        put("sellerName", p.sellerName); put("sellerPhone", p.sellerPhone)
        put("sellerLocation", p.sellerLocation); put("postedLabel", p.postedLabel)
        if (p.shopId != null) put("shopId", p.shopId)
        if (p.shopName != null) put("shopName", p.shopName)
        if (p.localImagePath != null) put("localImagePath", p.localImagePath)
        if (p.fallbackDrawableRes != null) put("fallbackDrawableRes", p.fallbackDrawableRes)
        put("isUserPosted", p.isUserPosted); put("isSold", p.isSold); put("createdAtMillis", p.createdAtMillis)
    }

    private fun decodeProduct(o: JSONObject): ProductListing {
        val cat = ProductCategory.entries.firstOrNull { it.name == o.optString("category") } ?: ProductCategory.OTHER
        val localPath = o.optString("localImagePath").takeIf { it.isNotBlank() }
        val fallback = o.optInt("fallbackDrawableRes", 0).takeIf { it != 0 }
        return ProductListing(
            id = o.getString("id"),
            title = o.getString("title"),
            description = o.optString("description", ""),
            priceTaka = o.optInt("priceTaka", 0),
            unit = o.optString("unit", "পিস"),
            category = cat,
            sellerName = o.optString("sellerName", ""),
            sellerPhone = o.optString("sellerPhone", ""),
            sellerLocation = o.optString("sellerLocation", ""),
            postedLabel = o.optString("postedLabel", ""),
            shopId = o.optString("shopId").takeIf { it.isNotBlank() },
            shopName = o.optString("shopName").takeIf { it.isNotBlank() },
            localImagePath = localPath,
            fallbackDrawableRes = fallback ?: if (localPath == null) defaultProductDrawable(cat) else null,
            isUserPosted = o.optBoolean("isUserPosted", false),
            isSold = o.optBoolean("isSold", false),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
        )
    }

    private fun encodeOrder(o: MarketplaceOrder) = JSONObject().apply {
        put("id", o.id); put("productId", o.productId); put("productTitle", o.productTitle)
        if (o.shopName != null) put("shopName", o.shopName)
        put("sellerName", o.sellerName); put("sellerPhone", o.sellerPhone)
        put("unitPriceTaka", o.unitPriceTaka); put("quantity", o.quantity)
        put("deliveryFeeTaka", o.deliveryFeeTaka); put("totalTaka", o.totalTaka)
        put("useFastCourier", o.useFastCourier); put("buyerName", o.buyerName)
        put("buyerPhone", o.buyerPhone); put("deliveryAddress", o.deliveryAddress)
        put("note", o.note); put("status", o.status); put("createdAtLabel", o.createdAtLabel)
    }

    private fun decodeOrder(o: JSONObject) = MarketplaceOrder(
        id = o.getString("id"),
        productId = o.optString("productId", ""),
        productTitle = o.getString("productTitle"),
        shopName = o.optString("shopName").takeIf { it.isNotBlank() },
        sellerName = o.optString("sellerName", ""),
        sellerPhone = o.optString("sellerPhone", ""),
        unitPriceTaka = o.optInt("unitPriceTaka", 0),
        quantity = o.optInt("quantity", 1),
        deliveryFeeTaka = o.optInt("deliveryFeeTaka", 0),
        totalTaka = o.optInt("totalTaka", 0),
        useFastCourier = o.optBoolean("useFastCourier", false),
        buyerName = o.optString("buyerName", ""),
        buyerPhone = o.optString("buyerPhone", ""),
        deliveryAddress = o.optString("deliveryAddress", ""),
        note = o.optString("note", ""),
        status = o.optString("status", "অর্ডার গৃহীত"),
        createdAtLabel = o.optString("createdAtLabel", ""),
    )

    private fun encodeCourierProfile(c: CourierProfile) = JSONObject().apply {
        put("serviceName", c.serviceName); put("tagline", c.tagline)
        put("hotlinePhone", c.hotlinePhone); put("secondaryPhone", c.secondaryPhone)
        put("officeAddress", c.officeAddress); put("serviceHours", c.serviceHours)
        put("insideUnionFee", c.insideUnionFee); put("outsideUnionFee", c.outsideUnionFee)
        put("note", c.note); put("isConfiguredByUser", c.isConfiguredByUser)
    }

    private fun decodeCourierProfile(o: JSONObject) = CourierProfile(
        serviceName = o.optString("serviceName", DefaultVillageData.defaultCourierProfile.serviceName),
        tagline = o.optString("tagline", DefaultVillageData.defaultCourierProfile.tagline),
        hotlinePhone = o.optString("hotlinePhone", ""),
        secondaryPhone = o.optString("secondaryPhone", ""),
        officeAddress = o.optString("officeAddress", DefaultVillageData.defaultCourierProfile.officeAddress),
        serviceHours = o.optString("serviceHours", DefaultVillageData.defaultCourierProfile.serviceHours),
        insideUnionFee = o.optInt("insideUnionFee", 40),
        outsideUnionFee = o.optInt("outsideUnionFee", 100),
        note = o.optString("note", DefaultVillageData.defaultCourierProfile.note),
        isConfiguredByUser = o.optBoolean("isConfiguredByUser", false),
    )

    private fun encodeCourierRate(r: CourierRate) = JSONObject().apply {
        put("id", r.id); put("routeName", r.routeName); put("deliveryTime", r.deliveryTime)
        put("feeTaka", r.feeTaka); put("weightNote", r.weightNote)
    }

    private fun decodeCourierRate(o: JSONObject) = CourierRate(
        id = o.getString("id"),
        routeName = o.getString("routeName"),
        deliveryTime = o.optString("deliveryTime", ""),
        feeTaka = o.optInt("feeTaka", 0),
        weightNote = o.optString("weightNote", ""),
    )

    private fun encodeCourierBooking(b: CourierBooking) = JSONObject().apply {
        put("id", b.id); put("trackingCode", b.trackingCode)
        put("senderName", b.senderName); put("senderPhone", b.senderPhone)
        put("senderAddress", b.senderAddress); put("receiverName", b.receiverName)
        put("receiverPhone", b.receiverPhone); put("receiverAddress", b.receiverAddress)
        put("parcelDetails", b.parcelDetails); put("weightText", b.weightText)
        put("codAmountTaka", b.codAmountTaka); put("deliveryFeeTaka", b.deliveryFeeTaka)
        put("note", b.note); put("status", b.status.name)
        put("createdAtLabel", b.createdAtLabel)
        if (b.fromOrderId != null) put("fromOrderId", b.fromOrderId)
    }

    private fun decodeCourierBooking(o: JSONObject) = CourierBooking(
        id = o.getString("id"),
        trackingCode = o.optString("trackingCode", "FM-0000"),
        senderName = o.optString("senderName", ""),
        senderPhone = o.optString("senderPhone", ""),
        senderAddress = o.optString("senderAddress", ""),
        receiverName = o.optString("receiverName", ""),
        receiverPhone = o.optString("receiverPhone", ""),
        receiverAddress = o.optString("receiverAddress", ""),
        parcelDetails = o.optString("parcelDetails", ""),
        weightText = o.optString("weightText", ""),
        codAmountTaka = o.optInt("codAmountTaka", 0),
        deliveryFeeTaka = o.optInt("deliveryFeeTaka", 0),
        note = o.optString("note", ""),
        status = CourierBookingStatus.entries.firstOrNull { it.name == o.optString("status") } ?: CourierBookingStatus.BOOKED,
        createdAtLabel = o.optString("createdAtLabel", ""),
        fromOrderId = o.optString("fromOrderId").takeIf { it.isNotBlank() },
    )

    private fun encodeSocialProfile(p: SocialProfile) = JSONObject().apply {
        put("id", p.id); put("name", p.name); put("villageOrWard", p.villageOrWard)
        put("bio", p.bio); put("phoneNumber", p.phoneNumber)
        if (p.avatarLocalPath != null) put("avatarLocalPath", p.avatarLocalPath)
        if (p.coverLocalPath != null) put("coverLocalPath", p.coverLocalPath)
        put("isCurrentUser", p.isCurrentUser)
    }

    private fun decodeSocialProfile(o: JSONObject) = SocialProfile(
        id = o.getString("id"),
        name = o.optString("name", "ইউনিয়ন সদস্য"),
        villageOrWard = o.optString("villageOrWard", "৭নং ঢলুয়া ইউনিয়ন"),
        bio = o.optString("bio", ""),
        phoneNumber = o.optString("phoneNumber", ""),
        avatarLocalPath = o.optString("avatarLocalPath").takeIf { it.isNotBlank() },
        coverLocalPath = o.optString("coverLocalPath").takeIf { it.isNotBlank() },
        isCurrentUser = o.optBoolean("isCurrentUser", false),
    )

    private fun encodeSocialPost(p: SocialPost) = JSONObject().apply {
        put("id", p.id); put("authorId", p.authorId); put("authorName", p.authorName)
        put("authorVillage", p.authorVillage)
        if (p.authorAvatarPath != null) put("authorAvatarPath", p.authorAvatarPath)
        put("text", p.text); put("feeling", p.feeling.name)
        if (p.localImagePath != null) put("localImagePath", p.localImagePath)
        if (p.fallbackDrawableRes != null) put("fallbackDrawableRes", p.fallbackDrawableRes)
        put("likeCount", p.likeCount); put("likedByMe", p.likedByMe)
        put("timeLabel", p.timeLabel); put("isExample", p.isExample)
        put("createdAtMillis", p.createdAtMillis)
        val commentsArr = JSONArray()
        p.comments.forEach { c ->
            commentsArr.put(JSONObject().apply {
                put("id", c.id); put("authorId", c.authorId); put("authorName", c.authorName)
                put("text", c.text); put("timeLabel", c.timeLabel)
            })
        }
        put("comments", commentsArr)
    }

    private fun decodeSocialPost(o: JSONObject): SocialPost {
        val commentsArr = o.optJSONArray("comments") ?: JSONArray()
        val comments = List(commentsArr.length()) { i ->
            val c = commentsArr.getJSONObject(i)
            SocialComment(
                id = c.optString("id", UUID.randomUUID().toString()),
                authorId = c.optString("authorId", ""),
                authorName = c.optString("authorName", "সদস্য"),
                text = c.optString("text", ""),
                timeLabel = c.optString("timeLabel", ""),
            )
        }
        val fallback = o.optInt("fallbackDrawableRes", 0).takeIf { it != 0 }
        return SocialPost(
            id = o.getString("id"),
            authorId = o.optString("authorId", ""),
            authorName = o.optString("authorName", "সদস্য"),
            authorVillage = o.optString("authorVillage", ""),
            authorAvatarPath = o.optString("authorAvatarPath").takeIf { it.isNotBlank() },
            text = o.optString("text", ""),
            feeling = PostFeeling.entries.firstOrNull { it.name == o.optString("feeling") } ?: PostFeeling.NONE,
            localImagePath = o.optString("localImagePath").takeIf { it.isNotBlank() },
            fallbackDrawableRes = fallback,
            likeCount = o.optInt("likeCount", 0),
            likedByMe = o.optBoolean("likedByMe", false),
            comments = comments,
            timeLabel = o.optString("timeLabel", ""),
            isExample = o.optBoolean("isExample", false),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
        )
    }

    private fun encodeSocialMessage(m: SocialMessage) = JSONObject().apply {
        put("id", m.id); put("threadPeerId", m.threadPeerId); put("senderId", m.senderId)
        put("text", m.text)
        if (m.localImagePath != null) put("localImagePath", m.localImagePath)
        put("timeLabel", m.timeLabel); put("createdAtMillis", m.createdAtMillis)
    }

    private fun decodeSocialMessage(o: JSONObject) = SocialMessage(
        id = o.getString("id"),
        threadPeerId = o.optString("threadPeerId", ""),
        senderId = o.optString("senderId", ""),
        text = o.optString("text", ""),
        localImagePath = o.optString("localImagePath").takeIf { it.isNotBlank() },
        timeLabel = o.optString("timeLabel", ""),
        createdAtMillis = o.optLong("createdAtMillis", 0L),
    )

    companion object {
        private const val KEY_UNION_PROFILE = "union_profile"
        private const val KEY_STATS = "union_stats"
        private const val KEY_VILLAGE_POPS = "village_populations"
        private const val KEY_PLACES = "union_places"
        private const val KEY_NOTICES = "union_notices"
        private const val KEY_FAVORITES = "favorite_emergency_ids"
        private const val KEY_EMERGENCY = "emergency_contacts"
        private const val KEY_SHOPS = "marketplace_shops"
        private const val KEY_PRODUCTS = "marketplace_products"
        private const val KEY_ORDERS = "marketplace_orders"
        private const val KEY_COURIER_PROFILE = "courier_profile"
        private const val KEY_COURIER_RATES = "courier_rates"
        private const val KEY_COURIER_BOOKINGS = "courier_bookings"
        private const val KEY_SOCIAL_PROFILES = "social_profiles"
        private const val KEY_SOCIAL_POSTS = "social_posts"
        private const val KEY_SOCIAL_MESSAGES = "social_messages"
        private const val KEY_ADMIN_PIN_SALT = "admin_pin_salt"
        private const val KEY_ADMIN_PIN_HASH = "admin_pin_hash"
    }
}
