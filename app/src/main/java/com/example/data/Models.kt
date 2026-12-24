package com.example.data

import androidx.annotation.DrawableRes

enum class EmergencyCategory(val labelBn: String) {
    ALL("সবগুলো"),
    FIRE_SERVICE("ফায়ার সার্ভিস"),
    POLICE("পুলিশ স্টেশন"),
    HOSPITAL("হাসপাতাল"),
    AMBULANCE("অ্যাম্বুলেন্স"),
    REPRESENTATIVE("জনপ্রতিনিধি"),
    HELPLINE("জাতীয় হেল্পলাইন"),
}

data class EmergencyContact(
    val id: String,
    val name: String,
    val roleOrSubtitle: String,
    val phoneNumber: String,
    val category: EmergencyCategory,
    val location: String,
    val availability: String = "২৪ ঘণ্টা",
    val isNationalVerified: Boolean = false,
    val isCustom: Boolean = false,
    val isExampleLocal: Boolean = false,
)

enum class ProductCategory(val labelBn: String) {
    ALL("সবগুলো"),
    PRODUCE("কৃষিপণ্য"),
    FISH_MEAT("মাছ ও মাংস"),
    DAIRY_EGGS("দুগ্ধ ও ডিম"),
    HANDICRAFT("হস্তশিল্প"),
    HOUSEHOLD("গৃহস্থালি"),
    OTHER("অন্যান্য"),
}

data class ProductListing(
    val id: String,
    val title: String,
    val description: String,
    val priceTaka: Int,
    val unit: String,
    val category: ProductCategory,
    val sellerName: String,
    val sellerPhone: String,
    val sellerLocation: String,
    val postedLabel: String,
    val localImagePath: String? = null,
    @param:DrawableRes val fallbackDrawableRes: Int? = null,
    val isUserPosted: Boolean = false,
    val isSold: Boolean = false,
    val createdAtMillis: Long = 0L,
)

enum class VillageCategory(val labelBn: String) {
    ALL("সবগুলো"),
    EDUCATION("শিক্ষাপ্রতিষ্ঠান"),
    HEALTH("স্বাস্থ্যসেবা"),
    RELIGIOUS("ধর্মীয় প্রতিষ্ঠান"),
    MARKET("বাজার ও হাট"),
    FINANCE("ব্যাংক ও পোস্ট"),
    TRANSPORT("যাতায়াত ও সেবা"),
    GOVT("সরকারি অফিস"),
}

data class VillagePlace(
    val id: String,
    val name: String,
    val category: VillageCategory,
    val description: String,
    val address: String,
    val hours: String,
    val phoneNumber: String? = null,
    val isExamplePhone: Boolean = false,
)

data class VillageNotice(
    val id: String,
    val title: String,
    val body: String,
    val dateLabel: String,
    val tag: String,
    val isUrgent: Boolean = false,
)

data class VillageStat(
    val label: String,
    val value: String,
    val subLabel: String,
)
