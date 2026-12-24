package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val ADMIN_EMAIL = "omor446511@gmail.com"

data class CloudChatThread(
    val id: String,
    val peerUid: String,
    val peerName: String,
    val lastMessage: String,
    val updatedAtMillis: Long,
)

class CloudSyncRepository(
    private val context: Context,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    ),
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("ব্যবহারকারী লগইন করেননি")
        }
        return uid
    }

    fun isCurrentUserEmailAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun <T> Flow<T>.handleStreamErrors(op: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exc = firestoreError ?: (error as? Exception)
            if (exc != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exc, op, path)
            }
            throw error
        }

    private fun DocumentSnapshot.tsMillis(field: String): Long =
        getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0L

    private fun DocumentSnapshot.safeInt(field: String, default: Int = 0): Int =
        (data?.get(field) as? Number)?.toInt() ?: default

    // --- Admin Role Check ---
    fun observeIsAdmin(): Flow<Boolean> = flow {
        val uid = requireUserId()
        if (isCurrentUserEmailAdmin()) {
            emit(true)
            return@flow
        }
        val path = "admins/$uid"
        emitAll(
            db.collection("admins").document(uid).snapshots()
                .map { it.exists() }
                .handleStreamErrors(OperationType.GET, path, uid)
        )
    }.catch { emit(isCurrentUserEmailAdmin()) }

    // --- Union Config ---
    fun observeUnionProfile(): Flow<UnionProfile?> = flow {
        val uid = requireUserId()
        val path = "union_config/profile"
        emitAll(
            db.document(path).snapshots().map { doc ->
                if (!doc.exists()) null
                else {
                    val d = DefaultVillageData.defaultUnionProfile
                    UnionProfile(
                        unionName = doc.getString("unionName") ?: d.unionName,
                        locationSubtitle = doc.getString("locationSubtitle") ?: d.locationSubtitle,
                        totalPopulation = doc.getString("totalPopulation") ?: d.totalPopulation,
                        maleFemaleBreakdown = doc.getString("maleFemaleBreakdown") ?: d.maleFemaleBreakdown,
                        totalFamilies = doc.getString("totalFamilies") ?: d.totalFamilies,
                        areaInfo = doc.getString("areaInfo") ?: d.areaInfo,
                        wardsVillagesMouzas = doc.getString("wardsVillagesMouzas") ?: d.wardsVillagesMouzas,
                        literacyRate = doc.getString("literacyRate") ?: d.literacyRate,
                        establishedYear = doc.getString("establishedYear") ?: d.establishedYear,
                        transportInfo = doc.getString("transportInfo") ?: d.transportInfo,
                        healthNote = doc.getString("healthNote") ?: d.healthNote,
                        dataSource = doc.getString("dataSource") ?: d.dataSource,
                    )
                }
            }.handleStreamErrors(OperationType.GET, path, uid)
        )
    }

    suspend fun saveUnionProfile(profile: UnionProfile): Result<Unit> = runSafeWrite("union_config/profile", OperationType.WRITE) {
        requireUserId()
        db.document("union_config/profile").set(
            mapOf(
                "unionName" to profile.unionName.take(120),
                "locationSubtitle" to profile.locationSubtitle.take(200),
                "totalPopulation" to profile.totalPopulation.take(80),
                "maleFemaleBreakdown" to profile.maleFemaleBreakdown.take(160),
                "totalFamilies" to profile.totalFamilies.take(80),
                "areaInfo" to profile.areaInfo.take(160),
                "wardsVillagesMouzas" to profile.wardsVillagesMouzas.take(160),
                "literacyRate" to profile.literacyRate.take(80),
                "establishedYear" to profile.establishedYear.take(80),
                "transportInfo" to profile.transportInfo.take(400),
                "healthNote" to profile.healthNote.take(500),
                "dataSource" to profile.dataSource.take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    // --- Villages ---
    fun observeVillages(): Flow<List<VillagePopulationEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("villages").orderBy("serial", Query.Direction.ASCENDING).snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        VillagePopulationEntry(
                            id = doc.id,
                            serial = doc.safeInt("serial"),
                            name = doc.getString("name").orEmpty(),
                            male = doc.getString("male") ?: "0",
                            female = doc.getString("female") ?: "0",
                            total = doc.getString("total") ?: "0",
                        )
                    }
                }.handleStreamErrors(OperationType.LIST, "villages", uid)
        )
    }

    suspend fun upsertVillage(entry: VillagePopulationEntry): Result<Unit> =
        runSafeWrite("villages/${entry.id}", OperationType.WRITE) {
            requireUserId()
            db.collection("villages").document(entry.id).set(
                mapOf(
                    "serial" to entry.serial,
                    "name" to entry.name.take(120),
                    "male" to entry.male.take(40),
                    "female" to entry.female.take(40),
                    "total" to entry.total.take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteVillage(id: String): Result<Unit> =
        runSafeWrite("villages/$id", OperationType.DELETE) {
            requireUserId()
            db.collection("villages").document(id).delete().await()
        }

    // --- Places ---
    fun observePlaces(): Flow<List<VillagePlace>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("places").snapshots().map { snap ->
                snap.documents.map { doc ->
                    val catRaw = doc.getString("category")
                    VillagePlace(
                        id = doc.id,
                        name = doc.getString("name").orEmpty(),
                        category = VillageCategory.entries.firstOrNull { it.name == catRaw } ?: VillageCategory.GOVT,
                        description = doc.getString("description").orEmpty(),
                        address = doc.getString("address").orEmpty(),
                        hours = doc.getString("hours").orEmpty(),
                        phoneNumber = doc.getString("phoneNumber"),
                        isExamplePhone = doc.getBoolean("isExamplePhone") ?: false,
                        isCustom = doc.getBoolean("isCustom") ?: false,
                    )
                }
            }.handleStreamErrors(OperationType.LIST, "places", uid)
        )
    }

    suspend fun upsertPlace(place: VillagePlace): Result<Unit> =
        runSafeWrite("places/${place.id}", OperationType.WRITE) {
            requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "name" to place.name.take(160),
                "category" to place.category.name,
                "description" to place.description.take(600),
                "address" to place.address.take(200),
                "hours" to place.hours.take(120),
                "phoneNumber" to place.phoneNumber?.take(40),
                "isExamplePhone" to place.isExamplePhone,
                "isCustom" to place.isCustom,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("places").document(place.id).set(payload).await()
        }

    suspend fun deletePlace(id: String): Result<Unit> =
        runSafeWrite("places/$id", OperationType.DELETE) {
            requireUserId()
            db.collection("places").document(id).delete().await()
        }

    // --- Notices ---
    fun observeNotices(): Flow<List<VillageNotice>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notices").orderBy("updatedAt", Query.Direction.DESCENDING).snapshots().map { snap ->
                snap.documents.map { doc ->
                    VillageNotice(
                        id = doc.id,
                        title = doc.getString("title").orEmpty(),
                        body = doc.getString("body").orEmpty(),
                        dateLabel = doc.getString("dateLabel").orEmpty(),
                        tag = doc.getString("tag") ?: "নোটিশ",
                        isUrgent = doc.getBoolean("urgent") ?: false,
                    )
                }
            }.handleStreamErrors(OperationType.LIST, "notices", uid)
        )
    }

    fun observeNoticeAlertItems(): Flow<List<com.example.notifications.NoticeSnapshotItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notices").orderBy("updatedAt", Query.Direction.DESCENDING).limit(20).snapshots().map { snap ->
                snap.documents.map { doc ->
                    com.example.notifications.NoticeSnapshotItem(
                        id = doc.id,
                        title = doc.getString("title").orEmpty(),
                        body = doc.getString("body").orEmpty(),
                        tag = doc.getString("tag") ?: "নোটিশ",
                        isUrgent = doc.getBoolean("urgent") ?: false,
                        updatedAtMillis = doc.tsMillis("updatedAt"),
                    )
                }
            }.handleStreamErrors(OperationType.LIST, "notices", uid)
        )
    }

    suspend fun upsertNotice(notice: VillageNotice): Result<Unit> =
        runSafeWrite("notices/${notice.id}", OperationType.WRITE) {
            requireUserId()
            db.collection("notices").document(notice.id).set(
                mapOf(
                    "title" to notice.title.take(200),
                    "body" to notice.body.take(2000),
                    "dateLabel" to notice.dateLabel.take(60),
                    "tag" to notice.tag.take(60),
                    "urgent" to notice.isUrgent,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteNotice(id: String): Result<Unit> =
        runSafeWrite("notices/$id", OperationType.DELETE) {
            requireUserId()
            db.collection("notices").document(id).delete().await()
        }

    // --- Emergency Contacts ---
    fun observeEmergencyContacts(): Flow<List<EmergencyContact>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("emergency_contacts").snapshots().map { snap ->
                snap.documents.map { doc ->
                    val catRaw = doc.getString("category")
                    EmergencyContact(
                        id = doc.id,
                        name = doc.getString("name").orEmpty(),
                        roleOrSubtitle = doc.getString("roleOrSubtitle").orEmpty(),
                        phoneNumber = doc.getString("phoneNumber").orEmpty(),
                        category = EmergencyCategory.entries.firstOrNull { it.name == catRaw } ?: EmergencyCategory.HELPLINE,
                        location = doc.getString("location").orEmpty(),
                        availability = doc.getString("availability") ?: "২৪ ঘণ্টা",
                        isNationalVerified = doc.getBoolean("nationalVerified") ?: false,
                        isCustom = doc.getBoolean("custom") ?: false,
                        isExampleLocal = doc.getBoolean("exampleLocal") ?: false,
                        noteOnly = doc.getString("noteOnly"),
                    )
                }
            }.handleStreamErrors(OperationType.LIST, "emergency_contacts", uid)
        )
    }

    suspend fun upsertEmergencyContact(c: EmergencyContact): Result<Unit> =
        runSafeWrite("emergency_contacts/${c.id}", OperationType.WRITE) {
            requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "name" to c.name.take(160),
                "roleOrSubtitle" to c.roleOrSubtitle.take(160),
                "phoneNumber" to c.phoneNumber.take(40),
                "category" to c.category.name,
                "location" to c.location.take(160),
                "availability" to c.availability.take(80),
                "nationalVerified" to c.isNationalVerified,
                "custom" to c.isCustom,
                "exampleLocal" to c.isExampleLocal,
                "noteOnly" to c.noteOnly?.take(200),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("emergency_contacts").document(c.id).set(payload).await()
        }

    suspend fun deleteEmergencyContact(id: String): Result<Unit> =
        runSafeWrite("emergency_contacts/$id", OperationType.DELETE) {
            requireUserId()
            db.collection("emergency_contacts").document(id).delete().await()
        }

    // --- Courier Profile, Rates & Bookings ---
    fun observeCourierProfile(): Flow<CourierProfile?> = flow {
        val uid = requireUserId()
        val path = "union_config/courier_profile"
        emitAll(
            db.document(path).snapshots().map { doc ->
                if (!doc.exists()) null
                else {
                    val d = DefaultVillageData.defaultCourierProfile
                    CourierProfile(
                        serviceName = doc.getString("serviceName") ?: d.serviceName,
                        tagline = doc.getString("tagline") ?: d.tagline,
                        hotlinePhone = doc.getString("hotlinePhone").orEmpty(),
                        secondaryPhone = doc.getString("secondaryPhone").orEmpty(),
                        officeAddress = doc.getString("officeAddress") ?: d.officeAddress,
                        serviceHours = doc.getString("serviceHours") ?: d.serviceHours,
                        insideUnionFee = doc.safeInt("insideUnionFee", d.insideUnionFee),
                        outsideUnionFee = doc.safeInt("outsideUnionFee", d.outsideUnionFee),
                        note = doc.getString("note") ?: d.note,
                        isConfiguredByUser = doc.getBoolean("configuredByUser") ?: false,
                    )
                }
            }.handleStreamErrors(OperationType.GET, path, uid)
        )
    }

    suspend fun saveCourierProfile(profile: CourierProfile): Result<Unit> =
        runSafeWrite("union_config/courier_profile", OperationType.WRITE) {
            requireUserId()
            db.document("union_config/courier_profile").set(
                mapOf(
                    "serviceName" to profile.serviceName.take(120),
                    "tagline" to profile.tagline.take(200),
                    "hotlinePhone" to profile.hotlinePhone.take(40),
                    "secondaryPhone" to profile.secondaryPhone.take(40),
                    "officeAddress" to profile.officeAddress.take(240),
                    "serviceHours" to profile.serviceHours.take(120),
                    "insideUnionFee" to profile.insideUnionFee.coerceIn(0, 50000),
                    "outsideUnionFee" to profile.outsideUnionFee.coerceIn(0, 50000),
                    "note" to profile.note.take(500),
                    "configuredByUser" to profile.isConfiguredByUser,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    fun observeCourierRates(): Flow<List<CourierRate>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("courier_rates").snapshots().map { snap ->
                snap.documents.map { doc ->
                    CourierRate(
                        id = doc.id,
                        routeName = doc.getString("routeName").orEmpty(),
                        deliveryTime = doc.getString("deliveryTime").orEmpty(),
                        feeTaka = doc.safeInt("feeTaka"),
                        weightNote = doc.getString("weightNote").orEmpty(),
                    )
                }
            }.handleStreamErrors(OperationType.LIST, "courier_rates", uid)
        )
    }

    suspend fun upsertCourierRate(rate: CourierRate): Result<Unit> =
        runSafeWrite("courier_rates/${rate.id}", OperationType.WRITE) {
            requireUserId()
            db.collection("courier_rates").document(rate.id).set(
                mapOf(
                    "routeName" to rate.routeName.take(160),
                    "deliveryTime" to rate.deliveryTime.take(80),
                    "feeTaka" to rate.feeTaka.coerceIn(0, 50000),
                    "weightNote" to rate.weightNote.take(120),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteCourierRate(id: String): Result<Unit> =
        runSafeWrite("courier_rates/$id", OperationType.DELETE) {
            requireUserId()
            db.collection("courier_rates").document(id).delete().await()
        }

    fun observeCourierBookings(isAdmin: Boolean): Flow<List<CourierBooking>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("courier_bookings").orderBy("createdAt", Query.Direction.DESCENDING)
        } else {
            db.collection("courier_bookings").whereEqualTo("creatorUid", uid)
        }
        emitAll(
            query.snapshots().map { snap ->
                snap.documents.map { doc ->
                    val stRaw = doc.getString("status")
                    CourierBooking(
                        id = doc.id,
                        trackingCode = doc.getString("trackingCode") ?: "FM-0000",
                        senderName = doc.getString("senderName").orEmpty(),
                        senderPhone = doc.getString("senderPhone").orEmpty(),
                        senderAddress = doc.getString("senderAddress").orEmpty(),
                        receiverName = doc.getString("receiverName").orEmpty(),
                        receiverPhone = doc.getString("receiverPhone").orEmpty(),
                        receiverAddress = doc.getString("receiverAddress").orEmpty(),
                        parcelDetails = doc.getString("parcelDetails").orEmpty(),
                        weightText = doc.getString("weightText").orEmpty(),
                        codAmountTaka = doc.safeInt("codAmountTaka"),
                        deliveryFeeTaka = doc.safeInt("deliveryFeeTaka"),
                        note = doc.getString("note").orEmpty(),
                        status = CourierBookingStatus.entries.firstOrNull { it.name == stRaw } ?: CourierBookingStatus.BOOKED,
                        createdAtLabel = doc.getString("createdAtLabel") ?: "অনলাইন",
                        fromOrderId = doc.getString("fromOrderId"),
                    )
                }
            }.handleStreamErrors(OperationType.LIST, "courier_bookings", uid)
        )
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
        fromOrderId: String? = null,
    ): Result<String> {
        val id = ImageBase64Util.newId("cb")
        val tracking = "FM-${(1000..9999).random()}"
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "creatorUid" to uid,
                "trackingCode" to tracking,
                "senderName" to senderName.trim().ifBlank { "প্রেরক" }.take(120),
                "senderPhone" to senderPhone.trim().take(40),
                "senderAddress" to senderAddress.trim().take(240),
                "receiverName" to receiverName.trim().ifBlank { "প্রাপক" }.take(120),
                "receiverPhone" to receiverPhone.trim().take(40),
                "receiverAddress" to receiverAddress.trim().take(240),
                "parcelDetails" to parcelDetails.trim().take(400),
                "weightText" to weightText.trim().ifBlank { "১ কেজি" }.take(60),
                "codAmountTaka" to codAmountTaka.coerceIn(0, 1000000),
                "deliveryFeeTaka" to deliveryFeeTaka.coerceIn(0, 50000),
                "note" to note.trim().take(400),
                "status" to CourierBookingStatus.BOOKED.name,
                "createdAtLabel" to "অনলাইন বুকিং",
                "fromOrderId" to fromOrderId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("courier_bookings").document(id).set(payload).await()
            Result.success(tracking)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "courier_bookings/$id")
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatus(bookingId: String, nextStatus: CourierBookingStatus): Result<Unit> =
        runSafeWrite("courier_bookings/$bookingId", OperationType.UPDATE) {
            requireUserId()
            db.collection("courier_bookings").document(bookingId).update(
                mapOf("status" to nextStatus.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun deleteCourierBooking(bookingId: String): Result<Unit> =
        runSafeWrite("courier_bookings/$bookingId", OperationType.DELETE) {
            requireUserId()
            db.collection("courier_bookings").document(bookingId).delete().await()
        }

    // --- Marketplace Shops, Products & Orders ---
    fun observeShops(): Flow<List<ShopStall>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("shops").snapshots().map { snap ->
                snap.documents.map { doc ->
                    val catRaw = doc.getString("category")
                    val cat = ShopCategory.entries.firstOrNull { it.name == catRaw } ?: ShopCategory.OTHER
                    val imgPath = ImageBase64Util.materializeToCacheFile(context, "shop_${doc.id}", doc.getString("imageBase64"))
                    ShopStall(
                        id = doc.id,
                        name = doc.getString("name").orEmpty(),
                        ownerName = doc.getString("ownerName").orEmpty(),
                        category = cat,
                        marketLocation = doc.getString("marketLocation").orEmpty(),
                        phoneNumber = doc.getString("phoneNumber").orEmpty(),
                        description = doc.getString("description").orEmpty(),
                        openHours = doc.getString("openHours") ?: "সকাল ৮টা – রাত ৯টা",
                        localImagePath = imgPath,
                        fallbackDrawableRes = if (imgPath == null) R.drawable.img_market_produce else null,
                        isExample = false,
                        createdAtMillis = doc.tsMillis("createdAt"),
                        ownerUid = doc.getString("ownerUid").orEmpty(),
                    )
                }.sortedByDescending { it.createdAtMillis }
            }.handleStreamErrors(OperationType.LIST, "shops", uid)
        )
    }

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
    ): Result<Unit> {
        val id = existingId ?: ImageBase64Util.newId("shop")
        return runSafeWrite("shops/$id", if (existingId == null) OperationType.CREATE else OperationType.UPDATE) {
            val uid = requireUserId()
            val imgBase64 = pickedImageUri?.let { ImageBase64Util.encodeUriToBase64(context, it) }
            if (existingId == null) {
                val payload = mutableMapOf<String, Any?>(
                    "ownerUid" to uid,
                    "name" to name.trim().take(120),
                    "ownerName" to ownerName.trim().take(120),
                    "category" to category.name,
                    "marketLocation" to marketLocation.trim().ifBlank { "৭নং ঢলুয়া ইউনিয়ন" }.take(160),
                    "phoneNumber" to phoneNumber.trim().take(40),
                    "description" to description.trim().take(600),
                    "openHours" to openHours.trim().ifBlank { "সকাল ৮টা – রাত ৯টা" }.take(80),
                    "imageBase64" to imgBase64,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                db.collection("shops").document(id).set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to name.trim().take(120),
                    "ownerName" to ownerName.trim().take(120),
                    "category" to category.name,
                    "marketLocation" to marketLocation.trim().ifBlank { "৭নং ঢলুয়া ইউনিয়ন" }.take(160),
                    "phoneNumber" to phoneNumber.trim().take(40),
                    "description" to description.trim().take(600),
                    "openHours" to openHours.trim().ifBlank { "সকাল ৮টা – রাত ৯টা" }.take(80),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (imgBase64 != null) updates["imageBase64"] = imgBase64
                db.collection("shops").document(id).update(updates).await()
            }
        }
    }

    suspend fun deleteShop(shopId: String): Result<Unit> =
        runSafeWrite("shops/$shopId", OperationType.DELETE) {
            requireUserId()
            db.collection("shops").document(shopId).delete().await()
        }

    fun observeProducts(): Flow<List<ProductListing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products").snapshots().map { snap ->
                snap.documents.map { doc ->
                    val catRaw = doc.getString("category")
                    val cat = ProductCategory.entries.firstOrNull { it.name == catRaw } ?: ProductCategory.OTHER
                    val imgPath = ImageBase64Util.materializeToCacheFile(context, "prod_${doc.id}", doc.getString("imageBase64"))
                    ProductListing(
                        id = doc.id,
                        title = doc.getString("title").orEmpty(),
                        description = doc.getString("description").orEmpty(),
                        priceTaka = doc.safeInt("priceTaka"),
                        unit = doc.getString("unit") ?: "পিস",
                        category = cat,
                        sellerName = doc.getString("sellerName").orEmpty(),
                        sellerPhone = doc.getString("sellerPhone").orEmpty(),
                        sellerLocation = doc.getString("sellerLocation").orEmpty(),
                        postedLabel = doc.getString("postedLabel") ?: "অনলাইন",
                        shopId = doc.getString("shopId"),
                        shopName = doc.getString("shopName"),
                        localImagePath = imgPath,
                        fallbackDrawableRes = if (imgPath == null) R.drawable.img_market_produce else null,
                        isUserPosted = doc.getString("ownerUid") == uid,
                        isSold = doc.getBoolean("sold") ?: false,
                        createdAtMillis = doc.tsMillis("createdAt"),
                        ownerUid = doc.getString("ownerUid").orEmpty(),
                    )
                }.sortedByDescending { it.createdAtMillis }
            }.handleStreamErrors(OperationType.LIST, "products", uid)
        )
    }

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
    ): Result<Unit> {
        val id = ImageBase64Util.newId("prod")
        return runSafeWrite("products/$id", OperationType.CREATE) {
            val uid = requireUserId()
            val imgBase64 = pickedImageUri?.let { ImageBase64Util.encodeUriToBase64(context, it) }
            val payload = mutableMapOf<String, Any?>(
                "ownerUid" to uid,
                "title" to title.trim().take(160),
                "description" to description.trim().take(800),
                "priceTaka" to priceTaka.coerceIn(0, 10000000),
                "unit" to unit.trim().ifBlank { "পিস" }.take(40),
                "category" to category.name,
                "sellerName" to sellerName.trim().ifBlank { "বিক্রেতা" }.take(120),
                "sellerPhone" to sellerPhone.trim().take(40),
                "sellerLocation" to sellerLocation.trim().ifBlank { "৭নং ঢলুয়া ইউনিয়ন" }.take(160),
                "postedLabel" to "অনলাইন",
                "shopId" to shopId,
                "shopName" to shopName?.take(120),
                "imageBase64" to imgBase64,
                "sold" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("products").document(id).set(payload).await()
        }
    }

    suspend fun toggleProductSold(productId: String, currentSold: Boolean): Result<Unit> =
        runSafeWrite("products/$productId", OperationType.UPDATE) {
            requireUserId()
            db.collection("products").document(productId).update(
                mapOf("sold" to !currentSold, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun deleteProduct(productId: String): Result<Unit> =
        runSafeWrite("products/$productId", OperationType.DELETE) {
            requireUserId()
            db.collection("products").document(productId).delete().await()
        }

    fun observeOrders(isAdmin: Boolean): Flow<List<MarketplaceOrder>> = flow {
        val uid = requireUserId()
        if (isAdmin) {
            emitAll(
                db.collection("orders").orderBy("createdAt", Query.Direction.DESCENDING).snapshots()
                    .map { snap -> snap.documents.map(::mapOrder) }
                    .handleStreamErrors(OperationType.LIST, "orders", uid)
            )
        } else {
            val buyerFlow = db.collection("orders").whereEqualTo("buyerUid", uid).snapshots()
                .map { snap -> snap.documents.map(::mapOrder) }
                .handleStreamErrors(OperationType.LIST, "orders", uid)
            val sellerFlow = db.collection("orders").whereEqualTo("sellerUid", uid).snapshots()
                .map { snap -> snap.documents.map(::mapOrder) }
                .handleStreamErrors(OperationType.LIST, "orders", uid)
            emitAll(
                combine(buyerFlow, sellerFlow) { b, s -> (b + s).distinctBy { it.id } }
            )
        }
    }

    private fun mapOrder(doc: DocumentSnapshot): MarketplaceOrder = MarketplaceOrder(
        id = doc.id,
        productId = doc.getString("productId").orEmpty(),
        productTitle = doc.getString("productTitle").orEmpty(),
        shopName = doc.getString("shopName"),
        sellerName = doc.getString("sellerName").orEmpty(),
        sellerPhone = doc.getString("sellerPhone").orEmpty(),
        unitPriceTaka = doc.safeInt("unitPriceTaka"),
        quantity = doc.safeInt("quantity", 1),
        deliveryFeeTaka = doc.safeInt("deliveryFeeTaka"),
        totalTaka = doc.safeInt("totalTaka"),
        useFastCourier = doc.getBoolean("useFastCourier") ?: false,
        buyerName = doc.getString("buyerName").orEmpty(),
        buyerPhone = doc.getString("buyerPhone").orEmpty(),
        deliveryAddress = doc.getString("deliveryAddress").orEmpty(),
        note = doc.getString("note").orEmpty(),
        status = doc.getString("status") ?: "অর্ডার গৃহীত",
        createdAtLabel = doc.getString("createdAtLabel") ?: "অনলাইন",
    )

    suspend fun placeOrder(
        product: ProductListing,
        quantity: Int,
        useFastCourier: Boolean,
        deliveryFeeTaka: Int,
        buyerName: String,
        buyerPhone: String,
        deliveryAddress: String,
        note: String,
    ): Result<String> {
        val id = ImageBase64Util.newId("ord")
        return try {
            val uid = requireUserId()
            val total = (product.priceTaka * quantity) + if (useFastCourier) deliveryFeeTaka else 0
            val sellerUid = product.ownerUid.ifBlank { uid }
            val payload = mutableMapOf<String, Any?>(
                "buyerUid" to uid,
                "sellerUid" to sellerUid,
                "productId" to product.id,
                "productTitle" to product.title.take(160),
                "shopName" to product.shopName?.take(120),
                "sellerName" to product.sellerName.take(120),
                "sellerPhone" to product.sellerPhone.take(40),
                "unitPriceTaka" to product.priceTaka,
                "quantity" to quantity.coerceIn(1, 10000),
                "deliveryFeeTaka" to if (useFastCourier) deliveryFeeTaka else 0,
                "totalTaka" to total,
                "useFastCourier" to useFastCourier,
                "buyerName" to buyerName.trim().take(120),
                "buyerPhone" to buyerPhone.trim().take(40),
                "deliveryAddress" to deliveryAddress.trim().take(300),
                "note" to note.trim().take(400),
                "status" to "অর্ডার গৃহীত",
                "createdAtLabel" to "এইমাত্র",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("orders").document(id).set(payload).await()
            if (useFastCourier) {
                addCourierBooking(
                    senderName = product.shopName ?: product.sellerName,
                    senderPhone = product.sellerPhone,
                    senderAddress = product.sellerLocation,
                    receiverName = buyerName,
                    receiverPhone = buyerPhone,
                    receiverAddress = deliveryAddress,
                    parcelDetails = "${product.title} ($quantity ${product.unit})",
                    weightText = "মার্কেট অর্ডার",
                    codAmountTaka = total,
                    deliveryFeeTaka = deliveryFeeTaka,
                    note = note,
                    fromOrderId = id,
                )
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "orders/$id")
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> =
        runSafeWrite("orders/$orderId", OperationType.DELETE) {
            requireUserId()
            db.collection("orders").document(orderId).delete().await()
        }

    // --- Single Profile Per UID (Public non-PII + Private PII) ---
    fun observePublicProfiles(): Flow<List<SocialProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("public_profiles").snapshots().map { snap ->
                snap.documents.map { doc ->
                    val avatarPath = ImageBase64Util.materializeToCacheFile(context, "av_${doc.id}_${doc.tsMillis("updatedAt")}", doc.getString("avatarBase64"))
                    val coverPath = ImageBase64Util.materializeToCacheFile(context, "cv_${doc.id}_${doc.tsMillis("updatedAt")}", doc.getString("coverBase64"))
                    SocialProfile(
                        id = doc.id,
                        name = doc.getString("name") ?: "ইউনিয়ন সদস্য",
                        villageOrWard = doc.getString("villageOrWard") ?: "৭নং ঢলুয়া ইউনিয়ন",
                        bio = doc.getString("bio").orEmpty(),
                        phoneNumber = "",
                        avatarLocalPath = avatarPath,
                        coverLocalPath = coverPath,
                        isCurrentUser = doc.id == uid,
                    )
                }
            }.handleStreamErrors(OperationType.LIST, "public_profiles", uid)
        )
    }

    fun observePrivateFavorites(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/private/info"
        emitAll(
            db.document(path).snapshots().map { doc ->
                @Suppress("UNCHECKED_CAST")
                (doc.get("favoriteContactIds") as? List<String>)?.toSet().orEmpty()
            }.handleStreamErrors(OperationType.GET, path, uid)
        )
    }

    suspend fun ensureMyProfileExists(): Result<Unit> = runSafeWrite("public_profiles", OperationType.CREATE) {
        val user = auth.currentUser ?: return@runSafeWrite
        val ref = db.collection("public_profiles").document(user.uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "userId" to user.uid,
                    "name" to (user.displayName?.takeIf { it.isNotBlank() } ?: "ইউনিয়ন সদস্য").take(80),
                    "villageOrWard" to "৭নং ঢলুয়া ইউনিয়ন",
                    "bio" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun saveMyProfile(
        name: String,
        villageOrWard: String,
        bio: String,
        phoneNumber: String,
        avatarUri: Uri?,
        coverUri: Uri?,
    ): Result<Unit> = runSafeWrite("public_profiles", OperationType.WRITE) {
        val uid = requireUserId()
        val ref = db.collection("public_profiles").document(uid)
        val existing = ref.get().await()
        val avatarB64 = avatarUri?.let { ImageBase64Util.encodeUriToBase64(context, it) }
        val coverB64 = coverUri?.let { ImageBase64Util.encodeUriToBase64(context, it) }
        if (!existing.exists()) {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "name" to name.trim().ifBlank { "ইউনিয়ন সদস্য" }.take(80),
                "villageOrWard" to villageOrWard.trim().ifBlank { "৭নং ঢলুয়া ইউনিয়ন" }.take(120),
                "bio" to bio.trim().take(500),
                "avatarBase64" to avatarB64,
                "coverBase64" to coverB64,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
        } else {
            val updates = mutableMapOf<String, Any>(
                "name" to name.trim().ifBlank { "ইউনিয়ন সদস্য" }.take(80),
                "villageOrWard" to villageOrWard.trim().ifBlank { "৭নং ঢলুয়া ইউনিয়ন" }.take(120),
                "bio" to bio.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (avatarB64 != null) updates["avatarBase64"] = avatarB64
            if (coverB64 != null) updates["coverBase64"] = coverB64
            ref.update(updates).await()
        }

        val privRef = db.document("users/$uid/private/info")
        val privSnap = privRef.get().await()
        if (!privSnap.exists()) {
            privRef.set(
                mapOf(
                    "userId" to uid,
                    "phoneNumber" to phoneNumber.trim().take(32),
                    "favoriteContactIds" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            privRef.update(
                mapOf(
                    "phoneNumber" to phoneNumber.trim().take(32),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun saveFavorites(favIds: Set<String>): Result<Unit> = runSafeWrite("users/private/info", OperationType.WRITE) {
        val uid = requireUserId()
        val privRef = db.document("users/$uid/private/info")
        privRef.set(
            mapOf(
                "userId" to uid,
                "favoriteContactIds" to favIds.take(200).toList(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).await()
    }

    // --- Social Community Posts, Likes & Comments ---
    fun observeSocialPosts(): Flow<List<SocialPost>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("social_posts").orderBy("createdAt", Query.Direction.DESCENDING).snapshots().map { snap ->
                snap.documents.map { doc ->
                    val feelingRaw = doc.getString("feeling")
                    val imgPath = ImageBase64Util.materializeToCacheFile(context, "post_${doc.id}", doc.getString("imageBase64"))
                    val avPath = ImageBase64Util.materializeToCacheFile(context, "pav_${doc.id}", doc.getString("authorAvatarBase64"))
                    SocialPost(
                        id = doc.id,
                        authorId = doc.getString("authorUid").orEmpty(),
                        authorName = doc.getString("authorName") ?: "ইউনিয়ন সদস্য",
                        authorVillage = doc.getString("authorVillage").orEmpty(),
                        authorAvatarPath = avPath,
                        text = doc.getString("text").orEmpty(),
                        feeling = PostFeeling.entries.firstOrNull { it.name == feelingRaw } ?: PostFeeling.NONE,
                        localImagePath = imgPath,
                        fallbackDrawableRes = null,
                        likeCount = doc.safeInt("likeCount"),
                        likedByMe = false,
                        comments = emptyList(),
                        timeLabel = doc.getString("timeLabel") ?: "অনলাইন",
                        isExample = false,
                        createdAtMillis = doc.tsMillis("createdAt"),
                    )
                }
            }.handleStreamErrors(OperationType.LIST, "social_posts", uid)
        )
    }

    fun observeComments(postId: String): Flow<List<SocialComment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("social_posts").document(postId).collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        SocialComment(
                            id = doc.id,
                            authorId = doc.getString("authorUid").orEmpty(),
                            authorName = doc.getString("authorName").orEmpty(),
                            text = doc.getString("text").orEmpty(),
                            timeLabel = doc.getString("timeLabel") ?: "অনলাইন",
                        )
                    }
                }.handleStreamErrors(OperationType.LIST, "social_posts/$postId/comments", uid)
        )
    }

    suspend fun addSocialPost(author: SocialProfile, text: String, feeling: PostFeeling, imageUri: Uri?): Result<Unit> {
        val id = ImageBase64Util.newId("sp")
        return runSafeWrite("social_posts/$id", OperationType.CREATE) {
            val uid = requireUserId()
            val imgB64 = imageUri?.let { ImageBase64Util.encodeUriToBase64(context, it) }
            val payload = mutableMapOf<String, Any?>(
                "authorUid" to uid,
                "authorName" to author.name.take(120),
                "authorVillage" to author.villageOrWard.take(120),
                "text" to text.trim().take(2000),
                "feeling" to feeling.name,
                "imageBase64" to imgB64,
                "likeCount" to 0,
                "commentCount" to 0,
                "timeLabel" to "অনলাইন",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("social_posts").document(id).set(payload).await()
        }
    }

    suspend fun toggleLikePost(postId: String): Result<Unit> = runSafeWrite("social_posts/$postId/likes", OperationType.WRITE) {
        val uid = requireUserId()
        val likeRef = db.collection("social_posts").document(postId).collection("likes").document(uid)
        val postRef = db.collection("social_posts").document(postId)
        val snap = likeRef.get().await()
        if (snap.exists()) {
            likeRef.delete().await()
            val cur = (postRef.get().await().data?.get("likeCount") as? Number)?.toInt() ?: 0
            postRef.update(mapOf("likeCount" to (cur - 1).coerceAtLeast(0), "updatedAt" to FieldValue.serverTimestamp())).await()
        } else {
            likeRef.set(mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            postRef.update(mapOf("likeCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()
        }
    }

    suspend fun addComment(postId: String, authorName: String, text: String): Result<Unit> =
        runSafeWrite("social_posts/$postId/comments", OperationType.CREATE) {
            val uid = requireUserId()
            val cid = ImageBase64Util.newId("sc")
            db.collection("social_posts").document(postId).collection("comments").document(cid).set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to authorName.take(120),
                    "text" to text.trim().take(1000),
                    "timeLabel" to "এইমাত্র",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("social_posts").document(postId).update(
                mapOf("commentCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun deleteSocialPost(postId: String): Result<Unit> =
        runSafeWrite("social_posts/$postId", OperationType.DELETE) {
            requireUserId()
            db.collection("social_posts").document(postId).delete().await()
        }

    // --- Real-Time 1-to-1 Chat ---
    fun chatThreadIdFor(uidA: String, uidB: String): String =
        listOf(uidA, uidB).sorted().joinToString("_")

    fun observeMyChatThreads(): Flow<List<CloudChatThread>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("chat_threads").whereArrayContains("memberUids", uid).snapshots().map { snap ->
                snap.documents.map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    val members = (doc.get("memberUids") as? List<String>).orEmpty()
                    @Suppress("UNCHECKED_CAST")
                    val names = (doc.get("memberNames") as? Map<String, String>).orEmpty()
                    val peerUid = members.firstOrNull { it != uid } ?: uid
                    CloudChatThread(
                        id = doc.id,
                        peerUid = peerUid,
                        peerName = names[peerUid] ?: "ইউনিয়ন সদস্য",
                        lastMessage = doc.getString("lastMessage").orEmpty(),
                        updatedAtMillis = doc.tsMillis("updatedAt"),
                    )
                }.sortedByDescending { it.updatedAtMillis }
            }.handleStreamErrors(OperationType.LIST, "chat_threads", uid)
        )
    }

    fun observeChatMessages(peerUid: String): Flow<List<SocialMessage>> = flow {
        val uid = requireUserId()
        val tid = chatThreadIdFor(uid, peerUid)
        emitAll(
            db.collection("chat_threads").document(tid).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        SocialMessage(
                            id = doc.id,
                            threadPeerId = peerUid,
                            senderId = doc.getString("senderUid").orEmpty(),
                            text = doc.getString("text").orEmpty(),
                            localImagePath = null,
                            timeLabel = doc.getString("senderName").orEmpty(),
                            createdAtMillis = doc.tsMillis("createdAt"),
                        )
                    }.sortedBy { it.createdAtMillis }
                }.handleStreamErrors(OperationType.LIST, "chat_threads/$tid/messages", uid)
        )
    }

    suspend fun sendChatMessage(peerUid: String, peerName: String, myName: String, text: String): Result<Unit> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return Result.success(Unit)
        return runSafeWrite("chat_threads", OperationType.WRITE) {
            val uid = requireUserId()
            val tid = chatThreadIdFor(uid, peerUid)
            val threadRef = db.collection("chat_threads").document(tid)
            val members = listOf(uid, peerUid).sorted()
            val existing = threadRef.get().await()
            val memberNames = mapOf(uid to myName.take(120), peerUid to peerName.take(120))
            if (!existing.exists()) {
                threadRef.set(
                    mapOf(
                        "memberUids" to members,
                        "memberNames" to memberNames,
                        "lastMessage" to trimmed.take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                threadRef.update(
                    mapOf(
                        "memberNames" to memberNames,
                        "lastMessage" to trimmed.take(500),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val mid = ImageBase64Util.newId("msg")
            threadRef.collection("messages").document(mid).set(
                mapOf(
                    "memberUids" to members,
                    "senderUid" to uid,
                    "senderName" to myName.take(120),
                    "text" to trimmed.take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    // --- Admin Seed Dhalua Union Default Data to Cloud ---
    suspend fun seedDefaultsToCloud(): Result<Unit> = runSafeWrite("seed", OperationType.WRITE) {
        requireUserId()
        saveUnionProfile(DefaultVillageData.defaultUnionProfile).getOrThrow()
        saveCourierProfile(DefaultVillageData.defaultCourierProfile).getOrThrow()
        DefaultVillageData.defaultVillagePopulationList.forEach { upsertVillage(it) }
        DefaultVillageData.defaultVillagePlaces.forEach { upsertPlace(it) }
        DefaultVillageData.defaultNotices.forEach { upsertNotice(it) }
        DefaultVillageData.defaultEmergencyContacts.forEach { upsertEmergencyContact(it) }
        DefaultVillageData.defaultCourierRates.forEach { upsertCourierRate(it) }
    }

    private suspend fun runSafeWrite(path: String, op: OperationType, block: suspend () -> Unit): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }
}
