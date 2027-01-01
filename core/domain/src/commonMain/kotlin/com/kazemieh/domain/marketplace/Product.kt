package com.kazemieh.domain.marketplace

import kotlinx.serialization.Serializable

/** کالا/آگهیِ یک فروشگاه. `purchasable` از سرور می‌آید (BUYABLE + موجودی). */
@Serializable
data class Product(
    val id: Long,
    val shopId: Long?,
    val shopName: String?,
    val shopPhone: String? = null,
    val isBuyable: Boolean = false,
    val name: String,
    val description: String?,
    val price: Double,
    val oldPrice: Double?,
    val discountPercent: Int?,
    val condition: String,
    val stock: Int,
    val categoryName: String?,
    val emoji: String?,
    val imageUrl: String?,
    val active: Boolean,
    val purchasable: Boolean,
    val catalogVariantId: Long? = null,
    val shopLogo: String? = null,
    val shopLocation: String? = null,
    val shopRating: Double? = null,
    val shopReviews: Int = 0,
    val hasChat: Boolean = true,
    val acceptsOffers: Boolean = true,
    val specifications: List<com.kazemieh.common.discovery.ComparisonSpec> = emptyList(),
    val sellerDistanceMeters: Int? = null,
)
