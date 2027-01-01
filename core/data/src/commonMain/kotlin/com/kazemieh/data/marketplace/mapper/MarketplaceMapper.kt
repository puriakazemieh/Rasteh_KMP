package com.kazemieh.data.marketplace.mapper

import com.kazemieh.domain.marketplace.City
import com.kazemieh.domain.marketplace.MarketplaceLocation
import com.kazemieh.domain.marketplace.Order
import com.kazemieh.domain.marketplace.OrderItem
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.Rasteh
import com.kazemieh.domain.marketplace.Review
import com.kazemieh.domain.marketplace.Shop
import com.kazemieh.network.marketplace.dto.response.CityResponse
import com.kazemieh.network.marketplace.dto.response.LocationResponse
import com.kazemieh.network.marketplace.dto.response.OrderResponse
import com.kazemieh.network.marketplace.dto.response.ProductResponse
import com.kazemieh.network.marketplace.dto.response.RastehResponse
import com.kazemieh.network.marketplace.dto.response.ReviewResponse
import com.kazemieh.network.marketplace.dto.response.ShopResponse

fun RastehResponse.toDomain() = Rasteh(
    id = id,
    label = label,
    colorOklch = colorOklch,
    iconKey = iconKey,
    sortOrder = sortOrder,
)

fun CityResponse.toDomain() = City(
    id = id,
    name = name,
    province = province,
)

fun LocationResponse.toDomain() = MarketplaceLocation(
    id = id,
    cityId = cityId,
    cityName = cityName,
    name = name,
    kind = kind,
    address = address,
    floorCount = floorCount,
    mapImageUrl = mapImageUrl,
    lat = lat,
    lng = lng,
)

fun ShopResponse.toDomain() = Shop(
    id = id,
    rejectionReason = rejectionReason,
    reviewedByUserId = reviewedByUserId,
    reviewedAt = reviewedAt,
    reviewRevision = reviewRevision,
    locationId = locationId,
    locationName = locationName,
    rastehId = rastehId,
    rastehLabel = rastehLabel,
    ownerUserId = ownerUserId,
    name = name,
    category = category,
    floor = floor,
    type = type,
    verified = verified,
    rating = rating,
    reviewsCount = reviewsCount,
    salesCount = salesCount,
    phone = phone,
    hasChat = hasChat,
    acceptsOffers = acceptsOffers,
    about = about,
    workingHoursJson = workingHoursJson,
    address = address,
    emoji = emoji,
    coverStyle = coverStyle,
    coverUrl = coverUrl,
    logoUrl = logoUrl,
    status = status,
)

fun ProductResponse.toDomain() = Product(
    catalogVariantId = catalogVariantId,
    specifications = specifications,
    sellerDistanceMeters = sellerDistanceMeters,
    shopLogo = shopLogo,
    shopLocation = shopLocation,
    shopRating = shopRating,
    shopReviews = shopReviews,
    hasChat = hasChat,
    acceptsOffers = acceptsOffers,
    id = id,
    shopId = shopId,
    shopName = shopName,
    shopPhone = shopPhone,
    isBuyable = isBuyable,
    name = name,
    description = description,
    price = price,
    oldPrice = oldPrice,
    discountPercent = discountPercent,
    condition = condition,
    stock = stock,
    categoryName = categoryName,
    emoji = emoji,
    imageUrl = imageUrl?.let {
        if (it.startsWith("/api/v1/offers/marketplace/")) com.kazemieh.network.common.PlatformConfig.baseUrl.trimEnd('/') + it
        else it
    },
    active = active,
    purchasable = purchasable,
)

fun ReviewResponse.toDomain() = Review(
    id = id, shopId = shopId, userId = userId, authorName = authorName,
    rating = rating, comment = comment, createdAt = createdAt,
)

fun com.kazemieh.network.marketplace.dto.response.ReportResponse.toDomain() = com.kazemieh.domain.marketplace.Report(
    id = id, userId = userId, targetType = targetType, targetId = targetId,
    reason = reason, status = status, createdAt = createdAt, decisionRevision = decisionRevision,
    decisions = decisions.map {
        com.kazemieh.domain.marketplace.ReportDecision(it.revision, it.previousStatus, it.status, it.actorUserId, it.reason, it.decidedAt)
    },
)

fun OrderResponse.toDomain() = Order(
    id = id, shopId = shopId, shopName = shopName, customerUserId = customerUserId,
    customerName = customerName, status = status, totalAmount = totalAmount, note = note,
    createdAt = createdAt,
    items = items.map { OrderItem(it.id, it.productId, it.productName, it.unitPrice, it.quantity, it.lineTotal) },
)
