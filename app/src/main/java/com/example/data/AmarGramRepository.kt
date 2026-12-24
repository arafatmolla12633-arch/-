package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class AmarGramRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("amar_gram_local_store", Context.MODE_PRIVATE)
    private val imageDir = File(context.filesDir, "product_images").apply { if (!exists()) mkdirs() }

    private val _emergencyContacts = MutableStateFlow<List<EmergencyContact>>(emptyList())
    val emergencyContacts: StateFlow<List<EmergencyContact>> = _emergencyContacts.asStateFlow()

    private val _favoriteContactIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteContactIds: StateFlow<Set<String>> = _favoriteContactIds.asStateFlow()

    private val _products = MutableStateFlow<List<ProductListing>>(emptyList())
    val products: StateFlow<List<ProductListing>> = _products.asStateFlow()

    val villagePlaces: List<VillagePlace> = DefaultVillageData.villagePlaces
    val villageNotices: List<VillageNotice> = DefaultVillageData.villageNotices
    val villageStats: List<VillageStat> = DefaultVillageData.stats

    suspend fun loadAll() = withContext(Dispatchers.IO) {
        val favorites = prefs.getStringSet(KEY_FAVORITE_CONTACTS, emptySet())?.toSet().orEmpty()
        _favoriteContactIds.value = favorites

        val savedContactsJson = prefs.getString(KEY_EMERGENCY_CONTACTS, null)
        _emergencyContacts.value = if (savedContactsJson.isNullOrBlank()) {
            DefaultVillageData.defaultEmergencyContacts
        } else {
            runCatching { decodeEmergencyContacts(savedContactsJson) }
                .getOrElse { DefaultVillageData.defaultEmergencyContacts }
                .ifEmpty { DefaultVillageData.defaultEmergencyContacts }
        }

        val savedProductsJson = prefs.getString(KEY_PRODUCTS, null)
        _products.value = if (savedProductsJson.isNullOrBlank()) {
            DefaultVillageData.defaultMarketplaceListings
        } else {
            runCatching { decodeProducts(savedProductsJson) }
                .getOrElse { DefaultVillageData.defaultMarketplaceListings }
        }
    }

    suspend fun toggleFavoriteContact(contactId: String) = withContext(Dispatchers.IO) {
        val updated = _favoriteContactIds.value.toMutableSet().apply {
            if (!add(contactId)) remove(contactId)
        }
        _favoriteContactIds.value = updated
        prefs.edit().putStringSet(KEY_FAVORITE_CONTACTS, updated).apply()
    }

    suspend fun upsertEmergencyContact(contact: EmergencyContact) = withContext(Dispatchers.IO) {
        val current = _emergencyContacts.value.toMutableList()
        val index = current.indexOfFirst { it.id == contact.id }
        if (index >= 0) {
            current[index] = contact
        } else {
            current.add(0, contact)
        }
        _emergencyContacts.value = current
        prefs.edit().putString(KEY_EMERGENCY_CONTACTS, encodeEmergencyContacts(current)).apply()
    }

    suspend fun deleteEmergencyContact(contactId: String) = withContext(Dispatchers.IO) {
        val updated = _emergencyContacts.value.filterNot { it.id == contactId }
        _emergencyContacts.value = updated
        prefs.edit().putString(KEY_EMERGENCY_CONTACTS, encodeEmergencyContacts(updated)).apply()
        if (_favoriteContactIds.value.contains(contactId)) {
            val favs = _favoriteContactIds.value - contactId
            _favoriteContactIds.value = favs
            prefs.edit().putStringSet(KEY_FAVORITE_CONTACTS, favs).apply()
        }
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
        pickedImageUri: Uri?,
    ): ProductListing = withContext(Dispatchers.IO) {
        val savedImagePath = pickedImageUri?.let { persistProductImage(it) }
        val newProduct = ProductListing(
            id = "prod_${UUID.randomUUID()}",
            title = title.trim(),
            description = description.trim(),
            priceTaka = priceTaka,
            unit = unit.trim().ifEmpty { "পিস" },
            category = category,
            sellerName = sellerName.trim(),
            sellerPhone = sellerPhone.trim(),
            sellerLocation = sellerLocation.trim(),
            postedLabel = "এইমাত্র",
            localImagePath = savedImagePath,
            fallbackDrawableRes = if (savedImagePath == null) defaultDrawableFor(category) else null,
            isUserPosted = true,
            isSold = false,
            createdAtMillis = System.currentTimeMillis(),
        )
        val updated = listOf(newProduct) + _products.value
        _products.value = updated
        prefs.edit().putString(KEY_PRODUCTS, encodeProducts(updated)).apply()
        newProduct
    }

    suspend fun toggleProductSold(productId: String) = withContext(Dispatchers.IO) {
        val updated = _products.value.map {
            if (it.id == productId) it.copy(isSold = !it.isSold) else it
        }
        _products.value = updated
        prefs.edit().putString(KEY_PRODUCTS, encodeProducts(updated)).apply()
    }

    suspend fun deleteProduct(productId: String) = withContext(Dispatchers.IO) {
        val target = _products.value.firstOrNull { it.id == productId }
        target?.localImagePath?.let { path ->
            runCatching { File(path).delete() }
        }
        val updated = _products.value.filterNot { it.id == productId }
        _products.value = updated
        prefs.edit().putString(KEY_PRODUCTS, encodeProducts(updated)).apply()
    }

    private fun persistProductImage(uri: Uri): String? = runCatching {
        val destFile = File(imageDir, "item_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
    }.getOrNull()

    private fun defaultDrawableFor(category: ProductCategory): Int = when (category) {
        ProductCategory.HANDICRAFT, ProductCategory.HOUSEHOLD -> com.example.R.drawable.img_market_craft
        else -> com.example.R.drawable.img_market_produce
    }

    private fun encodeEmergencyContacts(list: List<EmergencyContact>): String {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("roleOrSubtitle", c.roleOrSubtitle)
                    put("phoneNumber", c.phoneNumber)
                    put("category", c.category.name)
                    put("location", c.location)
                    put("availability", c.availability)
                    put("isNationalVerified", c.isNationalVerified)
                    put("isCustom", c.isCustom)
                    put("isExampleLocal", c.isExampleLocal)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeEmergencyContacts(raw: String): List<EmergencyContact> {
        val arr = JSONArray(raw)
        return List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val catName = obj.optString("category", EmergencyCategory.HELPLINE.name)
            val category = EmergencyCategory.entries.firstOrNull { it.name == catName }
                ?: EmergencyCategory.HELPLINE
            EmergencyContact(
                id = obj.getString("id"),
                name = obj.getString("name"),
                roleOrSubtitle = obj.optString("roleOrSubtitle", ""),
                phoneNumber = obj.getString("phoneNumber"),
                category = category,
                location = obj.optString("location", ""),
                availability = obj.optString("availability", "২৪ ঘণ্টা"),
                isNationalVerified = obj.optBoolean("isNationalVerified", false),
                isCustom = obj.optBoolean("isCustom", false),
                isExampleLocal = obj.optBoolean("isExampleLocal", false),
            )
        }
    }

    private fun encodeProducts(list: List<ProductListing>): String {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("description", p.description)
                    put("priceTaka", p.priceTaka)
                    put("unit", p.unit)
                    put("category", p.category.name)
                    put("sellerName", p.sellerName)
                    put("sellerPhone", p.sellerPhone)
                    put("sellerLocation", p.sellerLocation)
                    put("postedLabel", p.postedLabel)
                    if (p.localImagePath != null) put("localImagePath", p.localImagePath)
                    if (p.fallbackDrawableRes != null) put("fallbackDrawableRes", p.fallbackDrawableRes)
                    put("isUserPosted", p.isUserPosted)
                    put("isSold", p.isSold)
                    put("createdAtMillis", p.createdAtMillis)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeProducts(raw: String): List<ProductListing> {
        val arr = JSONArray(raw)
        return List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val catName = obj.optString("category", ProductCategory.OTHER.name)
            val category = ProductCategory.entries.firstOrNull { it.name == catName }
                ?: ProductCategory.OTHER
            val fallback = if (obj.has("fallbackDrawableRes")) {
                val resId = obj.optInt("fallbackDrawableRes", 0)
                if (resId != 0) resId else defaultDrawableFor(category)
            } else {
                null
            }
            val localPath = obj.optString("localImagePath").takeIf { it.isNotBlank() }
            ProductListing(
                id = obj.getString("id"),
                title = obj.getString("title"),
                description = obj.optString("description", ""),
                priceTaka = obj.optInt("priceTaka", 0),
                unit = obj.optString("unit", "পিস"),
                category = category,
                sellerName = obj.optString("sellerName", ""),
                sellerPhone = obj.optString("sellerPhone", ""),
                sellerLocation = obj.optString("sellerLocation", ""),
                postedLabel = obj.optString("postedLabel", ""),
                localImagePath = localPath,
                fallbackDrawableRes = fallback ?: if (localPath == null) defaultDrawableFor(category) else null,
                isUserPosted = obj.optBoolean("isUserPosted", false),
                isSold = obj.optBoolean("isSold", false),
                createdAtMillis = obj.optLong("createdAtMillis", 0L),
            )
        }
    }

    companion object {
        private const val KEY_FAVORITE_CONTACTS = "favorite_emergency_contact_ids"
        private const val KEY_EMERGENCY_CONTACTS = "emergency_contacts_v1"
        private const val KEY_PRODUCTS = "marketplace_products_v1"
    }
}
