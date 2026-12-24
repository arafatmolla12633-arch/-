package com.example.data

import androidx.annotation.DrawableRes

data class UnionProfile(
    val unionName: String,
    val locationSubtitle: String,
    val totalPopulation: String,
    val maleFemaleBreakdown: String,
    val totalFamilies: String,
    val areaInfo: String,
    val wardsVillagesMouzas: String,
    val literacyRate: String,
    val establishedYear: String,
    val transportInfo: String,
    val healthNote: String,
    val dataSource: String,
)

data class VillagePopulationEntry(
    val id: String,
    val serial: Int,
    val name: String,
    val male: String,
    val female: String,
    val total: String,
)

enum class EmergencyCategory(val labelBn: String) {
    ALL("সবগুলো"),
    REPRESENTATIVE("জনপ্রতিনিধি"),
    FIRE_SERVICE("ফায়ার সার্ভিস"),
    POLICE("পুলিশ স্টেশন"),
    HOSPITAL("হাসপাতাল ও স্বাস্থ্য"),
    AMBULANCE("অ্যাম্বুলেন্স"),
    DISASTER("দুর্যোগ ও আবহাওয়া"),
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
    val noteOnly: String? = null,
)

enum class ShopCategory(val labelBn: String) {
    ALL("সব দোকান"),
    GROCERY("মুদি ও নিত্যপণ্য"),
    AGRO("কৃষি ও বীজ"),
    FASHION("পোশাক ও বস্ত্র"),
    FOOD("খাবার ও বেকারি"),
    HANDICRAFT("হস্তশিল্প ও কুটির"),
    ELECTRONICS("ইলেকট্রনিক্স"),
    PHARMACY("ফার্মেসি"),
    OTHER("অন্যান্য"),
}

data class ShopStall(
    val id: String,
    val name: String,
    val ownerName: String,
    val category: ShopCategory,
    val marketLocation: String,
    val phoneNumber: String,
    val description: String,
    val openHours: String = "সকাল ৮টা – রাত ৯টা",
    val localImagePath: String? = null,
    @param:DrawableRes val fallbackDrawableRes: Int? = null,
    val isExample: Boolean = false,
    val createdAtMillis: Long = 0L,
    val ownerUid: String = "",
)

enum class ProductCategory(val labelBn: String) {
    ALL("সবগুলো"),
    PRODUCE("কৃষিপণ্য"),
    FISH_MEAT("মাছ ও মাংস"),
    DAIRY_EGGS("দুগ্ধ ও ডিম"),
    GROCERY("মুদি পণ্য"),
    HANDICRAFT("হস্তশিল্প"),
    HOUSEHOLD("গৃহস্থালি"),
    CLOTHING("পোশাক"),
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
    val shopId: String? = null,
    val shopName: String? = null,
    val localImagePath: String? = null,
    @param:DrawableRes val fallbackDrawableRes: Int? = null,
    val isUserPosted: Boolean = false,
    val isSold: Boolean = false,
    val createdAtMillis: Long = 0L,
    val ownerUid: String = "",
)

data class MarketplaceOrder(
    val id: String,
    val productId: String,
    val productTitle: String,
    val shopName: String?,
    val sellerName: String,
    val sellerPhone: String,
    val unitPriceTaka: Int,
    val quantity: Int,
    val deliveryFeeTaka: Int,
    val totalTaka: Int,
    val useFastCourier: Boolean,
    val buyerName: String,
    val buyerPhone: String,
    val deliveryAddress: String,
    val note: String,
    val status: String,
    val createdAtLabel: String,
)

enum class VillageCategory(val labelBn: String) {
    ALL("সবগুলো"),
    MARKET("হাট ও বাজার"),
    EDUCATION("শিক্ষাপ্রতিষ্ঠান"),
    HEALTH("স্বাস্থ্যসেবা"),
    RELIGIOUS("ধর্মীয় প্রতিষ্ঠান"),
    GOVT("নাগরিক সেবা ও অফিস"),
    DISASTER("আশ্রয় ও অবকাঠামো"),
    TOURISM("ভ্রমণ ও দর্শনীয়"),
    TRANSPORT("যাতায়াত"),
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
    val isCustom: Boolean = false,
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
    val id: String,
    val label: String,
    val value: String,
    val subLabel: String,
)

data class CourierProfile(
    val serviceName: String,
    val tagline: String,
    val hotlinePhone: String,
    val secondaryPhone: String,
    val officeAddress: String,
    val serviceHours: String,
    val insideUnionFee: Int,
    val outsideUnionFee: Int,
    val note: String,
    val isConfiguredByUser: Boolean = false,
)

data class CourierRate(
    val id: String,
    val routeName: String,
    val deliveryTime: String,
    val feeTaka: Int,
    val weightNote: String,
)

enum class CourierBookingStatus(val labelBn: String) {
    BOOKED("বুকিং হয়েছে"),
    PICKED_UP("পিকআপ সম্পন্ন"),
    ON_THE_WAY("রাস্তায় আছে"),
    DELIVERED("ডেলিভারি সম্পন্ন"),
}

data class CourierBooking(
    val id: String,
    val trackingCode: String,
    val senderName: String,
    val senderPhone: String,
    val senderAddress: String,
    val receiverName: String,
    val receiverPhone: String,
    val receiverAddress: String,
    val parcelDetails: String,
    val weightText: String,
    val codAmountTaka: Int,
    val deliveryFeeTaka: Int,
    val note: String,
    val status: CourierBookingStatus,
    val createdAtLabel: String,
    val fromOrderId: String? = null,
)

enum class PostFeeling(val labelBn: String, val emoji: String) {
    NONE("অনুভূতি নেই", ""),
    HAPPY("খুশি", "😊"),
    GRATEFUL("কৃতজ্ঞ", "🙏"),
    MORNING("সুন্দর সকাল", "🌅"),
    BUSY("কাজের ব্যস্ততা", "💼"),
    NOSTALGIC("মনে পড়ছে", "💚"),
    PROUD("গর্বিত", "🌟"),
}

data class SocialProfile(
    val id: String,
    val name: String,
    val villageOrWard: String,
    val bio: String,
    val phoneNumber: String = "",
    val avatarLocalPath: String? = null,
    val coverLocalPath: String? = null,
    val isCurrentUser: Boolean = false,
)

data class SocialComment(
    val id: String,
    val authorId: String,
    val authorName: String,
    val text: String,
    val timeLabel: String,
)

data class SocialPost(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorVillage: String,
    val authorAvatarPath: String? = null,
    val text: String,
    val feeling: PostFeeling = PostFeeling.NONE,
    val localImagePath: String? = null,
    @param:DrawableRes val fallbackDrawableRes: Int? = null,
    val likeCount: Int = 0,
    val likedByMe: Boolean = false,
    val comments: List<SocialComment> = emptyList(),
    val timeLabel: String = "এইমাত্র",
    val isExample: Boolean = false,
    val createdAtMillis: Long = 0L,
)

data class SocialMessage(
    val id: String,
    val threadPeerId: String,
    val senderId: String,
    val text: String,
    val localImagePath: String? = null,
    val timeLabel: String = "এইমাত্র",
    val createdAtMillis: Long = 0L,
)

